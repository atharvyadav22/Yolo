package com.example.aiml.camera

import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.example.aiml.ml.BoundingBox
import com.example.aiml.ml.Detector
import java.util.concurrent.Executors
import androidx.core.graphics.createBitmap

@Composable
fun CameraPreview(
    modifier: Modifier = Modifier,
    lifecycleOwner: LifecycleOwner,
    onDetectorInit: (Detector) -> Unit,
    onResults: (List<BoundingBox>, Long) -> Unit,
    onEmpty: () -> Unit
) {
    val context = LocalContext.current
    val previewView = remember { PreviewView(context) }
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(lifecycleOwner) {
        // Initialize Detector with listener
        val detector = Detector(context, "yolo.tflite", "yolo.txt", object : Detector.DetectorListener {
            override fun onDetect(bbs: List<BoundingBox>, time: Long) = onResults(bbs, time)
            override fun onEmptyDetect() = onEmpty()
        })
        onDetectorInit(detector)

        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)

        val cameraProviderListener = Runnable {
            val cameraProvider = cameraProviderFuture.get()

            // Preview use case setup
            val preview = Preview.Builder().build().apply {
                surfaceProvider = previewView.surfaceProvider
            }

            // ImageAnalysis use case setup with latest API style
            val imageAnalyzer = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                .build()
                .also {
                    it.setAnalyzer(cameraExecutor) { imageProxy ->
                        try {
                            val rotationDegrees = imageProxy.imageInfo.rotationDegrees
                            val buffer = imageProxy.planes[0].buffer
                            val bmp = createBitmap(imageProxy.width, imageProxy.height)
                            bmp.copyPixelsFromBuffer(buffer)

                            // Rotate bitmap if needed
                            val rotatedBitmap = Bitmap.createBitmap(
                                bmp, 0, 0, bmp.width, bmp.height,
                                Matrix().apply { postRotate(rotationDegrees.toFloat()) }, true
                            )

                            detector.detect(rotatedBitmap)
                        } catch (e: Exception) {
                            "Error Handling Rotations: + $e"
                        } finally {
                            imageProxy.close()
                        }
                    }
                }

            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(
                lifecycleOwner,
                CameraSelector.DEFAULT_BACK_CAMERA,
                preview,
                imageAnalyzer
            )
        }

        cameraProviderFuture.addListener(
            cameraProviderListener,
            ContextCompat.getMainExecutor(context)
        )

        onDispose {
            cameraExecutor.shutdown()
            cameraProviderFuture.get().unbindAll()
        }
    }

    AndroidView(factory = { previewView }, modifier = modifier)
}
