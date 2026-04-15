package com.example.aiml.presentation.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.aiml.camera.CameraPreview
import com.example.aiml.ml.BoundingBox

@Composable
fun LiveObjectDetectionScreen(paddingValues: PaddingValues) {
    val lifecycleOwner = LocalLifecycleOwner.current

    var boundingBoxes by remember { mutableStateOf(emptyList<BoundingBox>()) }
    var inferenceTime by remember { mutableStateOf(0L) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
    ) {
        CameraPreview(
            modifier = Modifier.fillMaxSize(),
            lifecycleOwner = lifecycleOwner,
            onDetectorInit = {},
            onResults = { boxes, time ->
                boundingBoxes = boxes
                inferenceTime = time
            },
            onEmpty = { boundingBoxes = emptyList() }
        )

        BoundingBoxOverlay(
            boxes = boundingBoxes,
            modifier = Modifier.fillMaxSize()
        )

        Text(
            text = "$inferenceTime ms",
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp)
                .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            color = Color.White,
            fontSize = 14.sp
        )
    }
}

@OptIn(ExperimentalTextApi::class)
@Composable
fun BoundingBoxOverlay(
    boxes: List<BoundingBox>,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()

    Canvas(modifier = modifier) {
        boxes.forEach { box ->
            val left = box.x1 * size.width
            val top = box.y1 * size.height
            val right = box.x2 * size.width
            val bottom = box.y2 * size.height

            // Draw bounding box
            drawRect(
                color = Color.Red,
                topLeft = Offset(left, top),
                size = Size(right - left, bottom - top),
                style = Stroke(width = 4f)
            )

            val label = "${box.className} ${(box.confidence * 100).toInt()}%"
            val textLayoutResult = textMeasurer.measure(
                AnnotatedString(label),
                style = TextStyle(fontSize = 14.sp, color = Color.White, fontWeight = FontWeight.Bold)
            )

            // Background rect behind text with padding
            val padding = 8.dp.toPx()
            val bgLeft = left
            val bgTop = top - textLayoutResult.size.height - padding
            val bgWidth = textLayoutResult.size.width + padding * 2
            val bgHeight = textLayoutResult.size.height + padding / 2

            drawRect(
                color = Color.Black.copy(alpha = 0.7f),
                topLeft = Offset(bgLeft, bgTop),
                size = Size(bgWidth, bgHeight)
            )

            // Draw text
            drawText(
                textLayoutResult,
                topLeft = Offset(bgLeft + padding, bgTop + padding / 4)
            )
        }
    }
}
