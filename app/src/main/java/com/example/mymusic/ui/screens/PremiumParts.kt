package com.example.mymusic.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import kotlin.math.sin

/** Hardware details shared by the two premium faces. */

/** Brushed metal: a soft gradient covered in fine horizontal strokes. */
internal fun Modifier.brushedMetal(colors: List<Color>): Modifier = drawWithCache {
    val base = Brush.verticalGradient(colors)
    val step = 2.dp.toPx()
    val lines = (size.height / step).toInt()
    onDrawBehind {
        drawRect(base)
        for (i in 0..lines) {
            // A fixed pattern, so the grain never shimmers between frames.
            val wave = sin(i * 12.9898f)
            val color = if (wave > 0f) Color.White else Color.Black
            val start = size.width * 0.25f * sin(i * 4.137f)
            drawLine(color.copy(alpha = 0.035f + 0.03f * kotlin.math.abs(wave)), Offset(start, i * step), Offset(start + size.width, i * step), 1f)
        }
    }
}

/** A slotted chrome screw. */
@Composable
internal fun Screw(slotDegrees: Float, modifier: Modifier = Modifier) {
    Canvas(modifier.size(15.dp)) {
        val r = size.minDimension / 2f
        drawCircle(Color.Black.copy(alpha = 0.55f), r, center + Offset(0f, 1.5.dp.toPx()))
        drawCircle(Brush.linearGradient(listOf(Color(0xFFE4E5E7), Color(0xFF4C4E52))), r * 0.92f)
        drawCircle(Color(0xFF77797E), r * 0.66f)
        val a = Math.toRadians(slotDegrees.toDouble())
        val d = Offset(kotlin.math.cos(a).toFloat(), kotlin.math.sin(a).toFloat()) * (r * 0.55f)
        drawLine(Color(0xFF222326), center - d, center + d, 1.6.dp.toPx(), StrokeCap.Round)
        val e = Offset(-d.y, d.x)
        drawLine(Color(0xFF222326), center - e, center + e, 1.6.dp.toPx(), StrokeCap.Round)
    }
}

@Composable
internal fun BackArrow(tint: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick = onClick, modifier = modifier.size(40.dp)) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = tint.copy(alpha = 0.7f), modifier = Modifier.size(20.dp))
    }
}

/** The options button. It sits bottom right on both premium faces. */
@Composable
internal fun GearButton(tint: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick = onClick, modifier = modifier.size(44.dp)) {
        Icon(Icons.Default.Settings, contentDescription = "Options", tint = tint, modifier = Modifier.size(24.dp))
    }
}