package com.example.flashcards.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.google.mlkit.vision.digitalink.Ink

@Composable
fun HandwritingCanvas(
    onStrokeFinished: (Ink) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val completedStrokes = remember { mutableStateListOf<List<Offset>>() }
    val currentStroke = remember { mutableStateListOf<Offset>() }

    // ML Kit Ink building state
    val inkStrokes = remember { mutableStateListOf<Ink.Stroke>() }
    val strokePoints = remember { mutableStateListOf<Ink.Point>() }

    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
    val strokeColor = MaterialTheme.colorScheme.onSurface

    Box(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            strokePoints.clear()
                            val t = System.currentTimeMillis()
                            strokePoints.add(Ink.Point.create(offset.x, offset.y, t))
                            currentStroke.clear()
                            currentStroke.add(offset)
                        },
                        onDrag = { change, _ ->
                            val t = System.currentTimeMillis()
                            strokePoints.add(
                                Ink.Point.create(change.position.x, change.position.y, t)
                            )
                            currentStroke.add(change.position)
                            change.consume()
                        },
                        onDragEnd = {
                            completedStrokes.add(currentStroke.toList())
                            currentStroke.clear()

                            // Build the ML Kit stroke
                            val builder = Ink.Stroke.builder()
                            strokePoints.forEach { builder.addPoint(it) }
                            inkStrokes.add(builder.build())
                            strokePoints.clear()

                            // Build full Ink and notify
                            val inkBuilder = Ink.builder()
                            inkStrokes.forEach { inkBuilder.addStroke(it) }
                            onStrokeFinished(inkBuilder.build())
                        }
                    )
                }
        ) {
            // Draw rice-grid guide lines
            val w = size.width
            val h = size.height

            // Horizontal center line
            drawLine(gridColor, Offset(0f, h / 2), Offset(w, h / 2), strokeWidth = 1f)
            // Vertical center line
            drawLine(gridColor, Offset(w / 2, 0f), Offset(w / 2, h), strokeWidth = 1f)
            // Diagonal lines
            drawLine(gridColor, Offset(0f, 0f), Offset(w, h), strokeWidth = 1f)
            drawLine(gridColor, Offset(w, 0f), Offset(0f, h), strokeWidth = 1f)

            val pathStroke = Stroke(
                width = 6f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )

            // Draw completed strokes
            for (stroke in completedStrokes) {
                if (stroke.size < 2) continue
                val path = Path().apply {
                    moveTo(stroke[0].x, stroke[0].y)
                    for (i in 1 until stroke.size) {
                        lineTo(stroke[i].x, stroke[i].y)
                    }
                }
                drawPath(path, color = strokeColor, style = pathStroke)
            }

            // Draw current stroke
            if (currentStroke.size >= 2) {
                val path = Path().apply {
                    moveTo(currentStroke[0].x, currentStroke[0].y)
                    for (i in 1 until currentStroke.size) {
                        lineTo(currentStroke[i].x, currentStroke[i].y)
                    }
                }
                drawPath(path, color = strokeColor, style = pathStroke)
            }
        }

        // Clear button overlay
        FilledTonalIconButton(
            onClick = {
                completedStrokes.clear()
                currentStroke.clear()
                inkStrokes.clear()
                strokePoints.clear()
                onClear()
            },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
        ) {
            // Use a simple "X" text instead of requiring a vector asset
            androidx.compose.material3.Text("✕")
        }
    }
}
