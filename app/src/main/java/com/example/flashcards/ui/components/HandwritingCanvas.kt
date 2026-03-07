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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.google.mlkit.vision.digitalink.Ink

private const val MIN_WIDTH = 2f
private const val MAX_WIDTH = 12f
private const val MAX_SPEED = 60f
private const val SMOOTHING = 0.55f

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
            drawLine(gridColor, Offset(0f, h / 2), Offset(w, h / 2), strokeWidth = 1f)
            drawLine(gridColor, Offset(w / 2, 0f), Offset(w / 2, h), strokeWidth = 1f)
            drawLine(gridColor, Offset(0f, 0f), Offset(w, h), strokeWidth = 1f)
            drawLine(gridColor, Offset(w, 0f), Offset(0f, h), strokeWidth = 1f)

            // Draw completed strokes
            for (stroke in completedStrokes) {
                drawBrushStroke(stroke, strokeColor)
            }

            // Draw current stroke
            drawBrushStroke(currentStroke.toList(), strokeColor)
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
            androidx.compose.material3.Text("\u2715")
        }
    }
}

/**
 * Draws a stroke with variable width to simulate a fountain pen / calligraphy brush.
 * Slow movements produce thick strokes, fast movements produce thin ones.
 * Width transitions are smoothed so the ink looks natural.
 */
private fun DrawScope.drawBrushStroke(points: List<Offset>, color: Color) {
    if (points.size < 2) {
        // Single point — draw a dot
        if (points.size == 1) {
            drawCircle(color, radius = (MAX_WIDTH + MIN_WIDTH) / 4f, center = points[0])
        }
        return
    }

    var prevWidth = (MAX_WIDTH + MIN_WIDTH) / 2f

    for (i in 1 until points.size) {
        val dist = (points[i] - points[i - 1]).getDistance()
        val speedFactor = (dist / MAX_SPEED).coerceIn(0f, 1f)
        val targetWidth = MAX_WIDTH - speedFactor * (MAX_WIDTH - MIN_WIDTH)
        val width = prevWidth * SMOOTHING + targetWidth * (1f - SMOOTHING)
        prevWidth = width

        drawLine(
            color = color,
            start = points[i - 1],
            end = points[i],
            strokeWidth = width,
            cap = StrokeCap.Round
        )
    }
}
