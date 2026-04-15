package com.example.aiml.presentation.components

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.util.Log
import androidx.core.graphics.scale
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel

class Classifier(
    assetManager: AssetManager,
    modelFileName: String,
    labelFileName: String,
    private val maxResults: Int = 3,
    private val confidenceThreshold: Float = 0.7f,
    private val normalizeMode: NormalizeMode = NormalizeMode.ZERO_TO_ONE
) {

    enum class NormalizeMode {
        ZERO_TO_ONE, NEGATIVE_ONE_TO_ONE, AUTO
    }

    companion object {
        private const val TAG = "Classifier"
        private const val BYTE_SIZE_PER_CHANNEL = 4
    }

    private val interpreter: Interpreter
    private val labelList: List<String>
    private val inputShape: IntArray
    private val inputDataType: DataType
    private val inputHeight: Int
    private val inputWidth: Int
    private val inputChannels: Int

    data class Recognition(val id: String, val title: String, val confidence: Float)

    init {
        val options = Interpreter.Options().apply {
            setNumThreads(4)
            setUseNNAPI(true)
        }

        interpreter = Interpreter(loadModelFile(assetManager, modelFileName), options)
        labelList = loadLabelList(assetManager, labelFileName)
        inputShape = interpreter.getInputTensor(0).shape()
        inputDataType = interpreter.getInputTensor(0).dataType()
        inputHeight = inputShape[1]
        inputWidth = inputShape[2]
        inputChannels = inputShape[3]

        Log.d(TAG, "Model input shape: ${inputShape.joinToString()}")
    }

    private fun loadModelFile(assetManager: AssetManager, modelFileName: String): MappedByteBuffer =
        assetManager.openFd(modelFileName).use { fd ->
            FileInputStream(fd.fileDescriptor).channel.map(
                FileChannel.MapMode.READ_ONLY,
                fd.startOffset,
                fd.declaredLength
            )
        }

    private fun loadLabelList(assetManager: AssetManager, labelFileName: String): List<String> =
        assetManager.open(labelFileName).bufferedReader().use { it.readLines() }

    fun recognizeImage(bitmap: Bitmap): List<Recognition> {
        val scaledBitmap = bitmap.scale(inputWidth, inputHeight, false)
        val byteBuffer = convertBitmapToByteBuffer(scaledBitmap)
        val output = Array(1) { FloatArray(labelList.size) }

        runCatching { interpreter.run(byteBuffer, output) }
            .onFailure { Log.e(TAG, "Inference failed: ${it.localizedMessage}", it) }

        return getSortedResult(output)
    }

    private fun convertBitmapToByteBuffer(bitmap: Bitmap): ByteBuffer {
        val buffer = ByteBuffer.allocateDirect(
            BYTE_SIZE_PER_CHANNEL * inputHeight * inputWidth * inputChannels
        ).apply { order(ByteOrder.nativeOrder()) }

        val pixels = IntArray(inputWidth * inputHeight)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)

        for (pixel in pixels) {
            val r = (pixel shr 16 and 0xFF).toFloat()
            val g = (pixel shr 8 and 0xFF).toFloat()
            val b = (pixel and 0xFF).toFloat()

            val normalized = when (normalizeMode) {
                NormalizeMode.ZERO_TO_ONE -> listOf(r / 255f, g / 255f, b / 255f)
                NormalizeMode.NEGATIVE_ONE_TO_ONE -> listOf((r / 127.5f) - 1f, (g / 127.5f) - 1f, (b / 127.5f) - 1f)
                NormalizeMode.AUTO -> if (inputDataType == DataType.UINT8)
                    listOf(r, g, b)
                else listOf(r / 255f, g / 255f, b / 255f)
            }

            normalized.forEach { buffer.putFloat(it) }
            if (inputChannels == 4) buffer.putFloat(if (normalizeMode == NormalizeMode.NEGATIVE_ONE_TO_ONE) 0f else 1f)
        }

        return buffer
    }

    private fun getSortedResult(labelProbArray: Array<FloatArray>): List<Recognition> =
        labelList.indices.mapNotNull { i ->
            val confidence = labelProbArray[0][i]
            if (confidence >= confidenceThreshold)
                Recognition(i.toString(), labelList[i], confidence)
            else null
        }.sortedByDescending { it.confidence }
            .take(maxResults)

    fun close() {
        interpreter.close()
        Log.d(TAG, "Interpreter resources released")
    }
}
