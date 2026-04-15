package com.example.aiml.ml

import android.content.Context
import android.graphics.Bitmap
import android.os.SystemClock
import androidx.core.graphics.scale
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import org.tensorflow.lite.gpu.CompatibilityList
import org.tensorflow.lite.gpu.GpuDelegate
import org.tensorflow.lite.support.common.FileUtil
import org.tensorflow.lite.support.common.ops.CastOp
import org.tensorflow.lite.support.common.ops.NormalizeOp
import org.tensorflow.lite.support.image.ImageProcessor
import org.tensorflow.lite.support.image.TensorImage
import org.tensorflow.lite.support.tensorbuffer.TensorBuffer
import java.io.BufferedReader
import java.io.InputStreamReader

data class BoundingBox(
    val x1: Float, val y1: Float,
    val x2: Float, val y2: Float,
    val cx: Float, val cy: Float,
    val w: Float, val h: Float,
    val confidence: Float,
    val classIndex: Int,
    val className: String
)

class Detector(
    private val context: Context,
    private val modelPath: String,
    labelPath: String,
    private val listener: DetectorListener,
) {

    private var interpreter: Interpreter
    private val labels = mutableListOf<String>()
    private var inputWidth = 0
    private var inputHeight = 0
    private var outputChannels = 0
    private var outputElements = 0

    interface DetectorListener {
        fun onEmptyDetect()
        fun onDetect(boundingBoxes: List<BoundingBox>, inferenceTime: Long)
    }

    companion object {
        private const val CONFIDENCE_THRESHOLD = 0.5f
        private const val IOU_THRESHOLD = 0.5f
    }

    private val imageProcessor = ImageProcessor.Builder()
        .add(NormalizeOp(0f, 255f)) // Normalize 0-255 to 0-1
        .add(CastOp(DataType.FLOAT32))
        .build()

    init {
        val compatList = CompatibilityList()
        val options = Interpreter.Options().apply {
            if (compatList.isDelegateSupportedOnThisDevice) {
                addDelegate(GpuDelegate(compatList.bestOptionsForThisDevice))
            } else {
                setNumThreads(4)
            }
        }

        interpreter = Interpreter(FileUtil.loadMappedFile(context, modelPath), options)

        interpreter.getInputTensor(0).shape().let {
            inputWidth = it[1]
            inputHeight = it[2]
            if (it[1] == 3) { // Handle channel-first input shape if any
                inputWidth = it[2]
                inputHeight = it[3]
            }
        }

        interpreter.getOutputTensor(0).shape().let {
            outputChannels = it[1]
            outputElements = it[2]
        }

        // Load labels from assets
        context.assets.open(labelPath).use { input ->
            BufferedReader(InputStreamReader(input)).useLines { lines ->
                lines.filter { it.isNotBlank() }.forEach { labels.add(it) }
            }
        }
    }

    fun restart(useGpu: Boolean) {
        interpreter.close()
        val options = Interpreter.Options().apply {
            if (useGpu && CompatibilityList().isDelegateSupportedOnThisDevice) {
                addDelegate(GpuDelegate(CompatibilityList().bestOptionsForThisDevice))
            } else {
                setNumThreads(4)
            }
        }
        interpreter = Interpreter(FileUtil.loadMappedFile(context, modelPath), options)
    }


    fun close() = interpreter.close()

    fun detect(bitmap: Bitmap) {
        if (inputWidth == 0 || inputHeight == 0) return

        val startTime = SystemClock.uptimeMillis()

        val resized = bitmap.scale(inputWidth, inputHeight, false)
        val inputImage = imageProcessor.process(TensorImage(DataType.FLOAT32).apply { load(resized) })

        val output = TensorBuffer.createFixedSize(
            interpreter.getOutputTensor(0).shape(),
            DataType.FLOAT32
        )

        interpreter.run(inputImage.buffer, output.buffer)

        val boxes = parseOutput(output.floatArray)

        val inferenceTime = SystemClock.uptimeMillis() - startTime

        if (boxes.isEmpty()) listener.onEmptyDetect()
        else listener.onDetect(boxes, inferenceTime)
    }

    private fun parseOutput(output: FloatArray): List<BoundingBox> {
        val boxes = mutableListOf<BoundingBox>()

        val shape = interpreter.getOutputTensor(0).shape()
        val numBoxes: Int
        val numFeatures: Int

        // Detect layout automatically
        if (shape[1] > shape[2]) {
            // [1, 8400, 84]
            numBoxes = shape[1]
            numFeatures = shape[2]

            for (i in 0 until numBoxes) {
                val base = i * numFeatures

                val cx = output[base + 0]
                val cy = output[base + 1]
                val w = output[base + 2]
                val h = output[base + 3]

                var maxScore = 0f
                var classIdx = -1

                for (c in 4 until numFeatures) {
                    val score = output[base + c]
                    if (score > maxScore) {
                        maxScore = score
                        classIdx = c - 4
                    }
                }

                if (maxScore > CONFIDENCE_THRESHOLD) {
                    val x1 = cx - w / 2f
                    val y1 = cy - h / 2f
                    val x2 = cx + w / 2f
                    val y2 = cy + h / 2f

                    boxes.add(
                        BoundingBox(
                            x1, y1, x2, y2,
                            cx, cy, w, h,
                            maxScore,
                            classIdx,
                            labels.getOrElse(classIdx) { "unknown" }
                        )
                    )
                }
            }

        } else {
            // [1, 84, 8400]
            numFeatures = shape[1]
            numBoxes = shape[2]

            for (i in 0 until numBoxes) {

                val cx = output[0 * numBoxes + i]
                val cy = output[1 * numBoxes + i]
                val w = output[2 * numBoxes + i]
                val h = output[3 * numBoxes + i]

                var maxScore = 0f
                var classIdx = -1

                for (c in 4 until numFeatures) {
                    val score = output[c * numBoxes + i]
                    if (score > maxScore) {
                        maxScore = score
                        classIdx = c - 4
                    }
                }

                if (maxScore > CONFIDENCE_THRESHOLD) {
                    val x1 = cx - w / 2f
                    val y1 = cy - h / 2f
                    val x2 = cx + w / 2f
                    val y2 = cy + h / 2f

                    boxes.add(
                        BoundingBox(
                            x1, y1, x2, y2,
                            cx, cy, w, h,
                            maxScore,
                            classIdx,
                            labels.getOrElse(classIdx) { "unknown" }
                        )
                    )
                }
            }
        }

        return nonMaxSuppression(boxes)
    }

    private fun nonMaxSuppression(boxes: List<BoundingBox>): List<BoundingBox> {
        val sorted = boxes.sortedByDescending { it.confidence }.toMutableList()
        val selected = mutableListOf<BoundingBox>()

        while (sorted.isNotEmpty()) {
            val box = sorted.removeAt(0)
            selected.add(box)
            sorted.removeAll { calculateIoU(box, it) >= IOU_THRESHOLD }
        }

        return selected
    }

    private fun calculateIoU(box1: BoundingBox, box2: BoundingBox): Float {
        val x1 = maxOf(box1.x1, box2.x1)
        val y1 = maxOf(box1.y1, box2.y1)
        val x2 = minOf(box1.x2, box2.x2)
        val y2 = minOf(box1.y2, box2.y2)

        val interArea = maxOf(0f, x2 - x1) * maxOf(0f, y2 - y1)
        val unionArea = box1.w * box1.h + box2.w * box2.h - interArea
        return interArea / unionArea
    }

}
