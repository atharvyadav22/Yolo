package com.example.aiml.presentation.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.aiml.ml.BoundingBox
import com.example.aiml.ml.Detector

@Composable
fun ImgClassificationScreen(modifier: PaddingValues = PaddingValues()) {
    val context = LocalContext.current
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var result by remember { mutableStateOf("No Image Selected") }
    var selectedModel by remember { mutableStateOf("animals") }
    var boxes by remember { mutableStateOf<List<BoundingBox>>(emptyList()) }


    val modelFile = if (selectedModel == "animals") "animals.tflite" else "yolo.tflite"
    val labelFile = if (selectedModel == "animals") "animals.txt" else "yolo.txt"

    val detector = remember(selectedModel) {
        Detector(context, modelFile, labelFile, object : Detector.DetectorListener {
            override fun onEmptyDetect() {
                result = "No objects detected"
                boxes = emptyList()
            }

            override fun onDetect(boundingBoxes: List<BoundingBox>, time: Long) {
                boxes = boundingBoxes
                result = "Detected ${boxes.size} objects in ${time}ms"
            }
        })
    }

    LaunchedEffect(selectedModel, bitmap) {
        if (bitmap != null) {
            detector.detect(bitmap!!)
        }
    }

    val launcher = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        uri?.let {
            loadBitmapFromUri(context, it)?.let { bmp ->
                bitmap = bmp
                detector.detect(bmp)
            } ?: run { result = "Failed to load image" }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(modifier),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {

        Row(
            modifier = Modifier.padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "CUSTOM",
                modifier = Modifier
                    .background(
                        if (selectedModel == "animals") Color.Green else Color.Gray,
                        RoundedCornerShape(8.dp)
                    )
                    .padding(8.dp)
                    .clickable { selectedModel = "animals" },
                color = Color.White
            )

            Text(
                "YOLO",
                modifier = Modifier
                    .background(
                        if (selectedModel == "yolo") Color.Green else Color.Gray,
                        RoundedCornerShape(8.dp)
                    )
                    .padding(8.dp)
                    .clickable { selectedModel = "yolo" },
                color = Color.White
            )
        }

        Box(
            modifier = Modifier
                .aspectRatio(3/4f)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.LightGray)
                .clickable { launcher.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) },
            contentAlignment = Alignment.Center
        ) {
            bitmap?.let {
                AnnotatedImageView(it, boxes)
            } ?: Text("Tap to pick image", color = Color.DarkGray)
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text(result, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
fun AnnotatedImageView(bitmap: Bitmap, boxes: List<BoundingBox>) {
    Box(Modifier.fillMaxSize()) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
        BoundingBoxOverlay(modifier = Modifier.matchParentSize(), boxes = boxes)
    }
}

fun loadBitmapFromUri(context: Context, uri: Uri): Bitmap? {
    return try {
        val inputStream = context.contentResolver.openInputStream(uri)
        val bitmap = BitmapFactory.decodeStream(inputStream)
        inputStream?.close()
        bitmap?.copy(Bitmap.Config.ARGB_8888, true) // 💥 Important step
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}