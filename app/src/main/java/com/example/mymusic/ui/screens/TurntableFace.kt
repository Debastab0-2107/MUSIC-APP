package com.example.mymusic.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import kotlin.math.sin

private val Cream = Color(0xFFF3E3BD)
private val Amber = Color(0xFFFFB547)
private const val DEGREES_PER_SECOND = 360f / 7f

@Composable
internal fun TurntableFace(state: FaceState, actions: FaceActions, tint: Color, modifier: Modifier = Modifier) {
    val scrubber = rememberScrubber(state.song?.id, state.positionMs, state.durationMs, actions.onSeek)
    // Dark brushed aluminium, faintly coloured by the background skin.
    fun metal(base: Long) = lerp(Color(base), tint, 0.16f)

    Column(modifier.background(Color(0xFF17181A))) {
        Box(
            Modifier.weight(1f).fillMaxWidth()
                .brushedMetal(listOf(metal(0xFF55575B), metal(0xFF2B2C2F), metal(0xFF3A3B3F), metal(0xFF1D1E20)))
        ) {
            Deck(state, scrubber, Modifier.fillMaxSize().statusBarsPadding())
            BackArrow(Color.White, actions.onBack, Modifier.align(Alignment.TopStart).statusBarsPadding())
            Screw(20f, Modifier.align(Alignment.BottomStart).padding(14.dp))
            Screw(75f, Modifier.align(Alignment.BottomEnd).padding(14.dp))
        }
        // Polished strip between the deck and the cabinet.
        Box(
            Modifier.fillMaxWidth().height(7.dp)
                .background(Brush.verticalGradient(listOf(Color(0xFFF1F2F3), Color(0xFF9B9DA1), Color(0xFF45464A))))
        )
        ControlPanel(state, actions, scrubber)
    }
}

/** An oversized record that runs off both edges, with its platter and tonearm. */
@Composable
private fun Deck(state: FaceState, scrubber: Scrubber, modifier: Modifier) {
    // Kept across pauses, so the record carries on from where it stopped.
    var angle by rememberSaveable { mutableFloatStateOf(0f) }
    val spinning = state.isPlaying && !scrubber.dragging
    LaunchedEffect(spinning) {
        if (!spinning) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            angle = (angle + (now - last) / 1_000_000_000f * DEGREES_PER_SECOND) % 360f
            last = now
        }
    }

    // 0 = needle on the grooves; negative = swung out and lifted.
    val armAngle by animateFloatAsState(
        targetValue = if (state.isPlaying) 0f else -11f,
        animationSpec = tween(800, easing = FastOutSlowInEasing),
        label = "tonearm"
    )

    BoxWithConstraints(modifier.clipToBounds(), contentAlignment = Alignment.Center) {
        val record = min(maxWidth * 1.12f, maxHeight * 0.96f)
        val title = state.song?.title ?: ""
        val artist = state.song?.artist ?: ""

        // Platter with a polished rim.
        Canvas(Modifier.requiredSize(record * 1.05f)) {
            val r = size.minDimension / 2f
            drawCircle(Color.Black.copy(alpha = 0.45f), r, center + Offset(0f, 6.dp.toPx()))
            drawCircle(Brush.linearGradient(listOf(Color(0xFFF2F3F5), Color(0xFF3E4044), Color(0xFFB9BBBF), Color(0xFF2A2B2E))), r * 0.985f)
            drawCircle(Color(0xFF141517), r * 0.958f)
        }

        // The gesture sits on a box that does not rotate, so touch angles stay true.
        Box(
            Modifier.requiredSize(record)
                .pointerInput(scrubber) {
                    detectRotaryGesture(
                        deadZone = 0.16f,
                        onTurn = { angle = (angle + it) % 360f; scrubber.turn(it) },
                        onTurnEnd = scrubber::release
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier.fillMaxSize().graphicsLayer { rotationZ = angle }.clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Canvas(Modifier.fillMaxSize()) { drawGrooves() }
                Canvas(Modifier.fillMaxSize()) { drawLabelPaper(artist.ifBlank { title }) }
                AsyncImage(
                    model = state.artModel,
                    contentDescription = "Album art",
                    modifier = Modifier.size(record * 0.27f).clip(CircleShape)
                        .border(2.dp, Color(0xFF8A6B37), CircleShape),
                    contentScale = ContentScale.Crop,
                    fallback = painterResource(state.fallbackRes),
                    error = painterResource(state.fallbackRes)
                )
            }
            // Reflections and spindle stay still while the record turns.
            Canvas(Modifier.fillMaxSize()) {
                val warm = Color(0xFFFFE2B8)
                val shine = Brush.sweepGradient(
                    0.00f to Color.Transparent,
                    0.12f to Color.White.copy(alpha = 0.08f),
                    0.17f to warm.copy(alpha = 0.22f),
                    0.23f to Color.Transparent,
                    0.55f to Color.Transparent,
                    0.64f to Color.White.copy(alpha = 0.07f),
                    0.68f to warm.copy(alpha = 0.20f),
                    0.76f to Color.Transparent,
                    1.00f to Color.Transparent
                )
                drawCircle(shine, radius = size.width * 0.345f, style = Stroke(size.width * 0.29f))
                val r = size.width * 0.022f
                drawCircle(Color.Black.copy(alpha = 0.35f), r * 1.5f, center + Offset(r * 0.4f, r * 0.7f))
                drawCircle(Brush.radialGradient(listOf(Color.White, Color(0xFF6E7075), Color(0xFF1E1F22)), center - Offset(r * 0.35f, r * 0.35f), r * 1.4f), r)
            }
        }

        Tonearm(armAngle, record, Modifier.fillMaxSize())
    }
}

private fun DrawScope.drawGrooves() {
    val r = size.minDimension / 2f
    drawCircle(Color(0xFF0A0A0B))
    var ring = 0.40f
    var i = 0
    while (ring < 0.955f) {
        val alpha = when {
            i % 23 == 0 -> 0.17f // gap between tracks
            i % 5 == 0 -> 0.09f
            else -> 0.04f
        }
        drawCircle(Color.White.copy(alpha = alpha), r * ring, style = Stroke(1f))
        ring += 0.0085f
        i++
    }
    drawCircle(Color(0xFF242528), r * 0.975f, style = Stroke(r * 0.03f))
    drawCircle(Color.White.copy(alpha = 0.28f), r - 1.5.dp.toPx(), style = Stroke(1.dp.toPx()))
}

/** Cream paper label with printed rings and curved lettering around the album art. */
private fun DrawScope.drawLabelPaper(heading: String) {
    val r = size.minDimension / 2f
    val label = r * 0.42f
    drawCircle(Brush.radialGradient(listOf(Color(0xFFF7E9C4), Color(0xFFE6CF9A)), center, label), label)
    drawCircle(Color(0xFF8A6B37), label * 0.95f, style = Stroke(1.5.dp.toPx()))
    drawCircle(Color(0xFF8A6B37).copy(alpha = 0.5f), label * 0.90f, style = Stroke(1f))

    val paint = android.graphics.Paint().apply {
        isAntiAlias = true
        color = 0xFF2B2113.toInt()
        textAlign = android.graphics.Paint.Align.CENTER
        typeface = android.graphics.Typeface.create(android.graphics.Typeface.SERIF, android.graphics.Typeface.BOLD)
        textSize = label * 0.12f
    }
    val arc = label * 0.73f
    val box = android.graphics.RectF(center.x - arc, center.y - arc, center.x + arc, center.y + arc)
    // Only a short form fits on the arc; the full title scrolls on the panel below.
    val top = android.graphics.Path().apply { addArc(box, 180f, 180f) }
    drawContext.canvas.nativeCanvas.drawTextOnPath(heading.uppercase().take(26), top, 0f, 0f, paint)
    paint.textSize = label * 0.09f
    val bottom = android.graphics.Path().apply { addArc(box, 180f, -180f) }
    drawContext.canvas.nativeCanvas.drawTextOnPath("33\u2153 RPM  \u2022  STEREO", bottom, 0f, label * 0.06f, paint)
}

/**
 * Pivot assembly, counterweight, S-shaped tube and head shell. At angle 0 the needle rests on
 * the grooves of a centred record of diameter [record].
 */
@Composable
private fun Tonearm(armAngle: Float, record: Dp, modifier: Modifier) {
    Canvas(modifier) {
        val radius = record.toPx() / 2f
        val unit = minOf(size.width, size.height)
        val pivot = Offset(size.width - unit * 0.12f, unit * 0.13f)
        val needle = center + Offset(radius * 0.60f, radius * 0.28f)
        val along = needle - pivot
        val length = along.getDistance()
        val u = along / length
        val n = Offset(-u.y, u.x)
        fun at(forward: Float, side: Float) = pivot + u * (length * forward) + n * (length * side)

        // Fixed base: stacked chrome discs with their little screws.
        val base = unit * 0.11f
        drawCircle(Color.Black.copy(alpha = 0.4f), base, pivot + Offset(0f, base * 0.12f))
        drawCircle(Brush.linearGradient(listOf(Color(0xFFD9DADD), Color(0xFF414347)), pivot - Offset(base, base), pivot + Offset(base, base)), base * 0.95f, pivot)
        drawCircle(Color(0xFF1C1D20), base * 0.76f, pivot)
        drawCircle(Brush.linearGradient(listOf(Color(0xFF8B8D92), Color(0xFF2E3033)), pivot - Offset(base, base), pivot + Offset(base, base)), base * 0.66f, pivot)
        for (deg in listOf(20.0, 140.0, 260.0)) {
            val a = Math.toRadians(deg)
            drawCircle(Color(0xFFCBCDD1), base * 0.07f, pivot + Offset(kotlin.math.cos(a).toFloat(), kotlin.math.sin(a).toFloat()) * (base * 0.84f))
        }

        rotate(armAngle, pivot) {
            val tube = Path().apply {
                val start = at(-0.02f, 0f)
                val c1 = at(0.30f, -0.10f)
                val c2 = at(0.55f, -0.16f)
                val mid = at(0.72f, -0.08f)
                val c3 = at(0.80f, -0.04f)
                val end = at(0.86f, 0f)
                moveTo(start.x, start.y)
                cubicTo(c1.x, c1.y, c2.x, c2.y, mid.x, mid.y)
                quadraticBezierTo(c3.x, c3.y, end.x, end.y)
            }
            // The shadow falls further away while the arm is lifted.
            val lift = 8.dp.toPx() - armAngle * 1.2f
            translate(-lift * 0.5f, lift) {
                drawPath(tube, Color.Black.copy(alpha = 0.35f), style = Stroke(unit * 0.028f, cap = StrokeCap.Round))
            }
            drawPath(tube, Color(0xFF55585E), style = Stroke(unit * 0.028f, cap = StrokeCap.Round))
            drawPath(tube, Color(0xFFC9CBD0), style = Stroke(unit * 0.018f, cap = StrokeCap.Round))
            drawPath(tube, Color.White.copy(alpha = 0.85f), style = Stroke(unit * 0.005f, cap = StrokeCap.Round))

            // Counterweight behind the pivot, with knurled bands.
            drawLine(Color(0xFF9EA0A5), pivot, at(-0.17f, 0f), unit * 0.022f, StrokeCap.Round)
            drawLine(Color(0xFF3C3E42), at(-0.09f, 0f), at(-0.17f, 0f), unit * 0.062f)
            for (k in 0..5) {
                val f = -0.098f - k * 0.013f
                drawLine(Color(0xFFD5D7DB), at(f, -0.031f * unit / length), at(f, 0.031f * unit / length), 1.5f)
            }

            // Collar, then the drilled head shell, stylus and finger lift.
            drawLine(Color(0xFF75777C), at(0.84f, 0f), at(0.89f, 0f), unit * 0.042f)
            drawLine(Color(0xFFBFC1C6), at(0.89f, 0f), at(1.02f, 0f), unit * 0.070f)
            drawLine(Color(0xFFE6E7EA), at(0.895f, -0.012f), at(1.015f, -0.012f), unit * 0.014f)
            for (k in 0..2) drawCircle(Color(0xFF2A2B2F), unit * 0.009f, at(0.92f + k * 0.035f, 0.008f))
            drawLine(Color(0xFFD5D7DB), at(0.98f, -0.02f), at(0.99f, -0.12f), unit * 0.008f, StrokeCap.Round)
            drawCircle(Color(0xFF17181A), unit * 0.008f, at(1.035f, 0f))
        }

        // Gimbal cap on top of the arm.
        drawCircle(Brush.radialGradient(listOf(Color.White, Color(0xFF6B6D72)), pivot - Offset(base * 0.1f, base * 0.1f), base * 0.45f), base * 0.32f, pivot)
        drawCircle(Color(0xFF2A2B2F), base * 0.09f, pivot)
    }
}

/** Walnut cabinet: favorite, key bank and mode; song details; tuning scale; options. */
@Composable
private fun ControlPanel(state: FaceState, actions: FaceActions, scrubber: Scrubber) {
    Column(
        Modifier.fillMaxWidth()
            .woodGrain(Color(0xFF4A2314), Color(0xFF2A120A))
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            FavoriteButton(state.favorite, Cream, actions.onToggleFavorite)
            Column(Modifier.weight(1f).padding(horizontal = 4.dp)) {
                // Engraved symbols above each key.
                Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp)) {
                    Engraving(Icons.Default.SkipPrevious, Modifier.weight(1f))
                    Engraving(if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, Modifier.weight(1.5f))
                    Engraving(Icons.Default.SkipNext, Modifier.weight(1f))
                }
                // Chrome housing around the three keys.
                Row(
                    Modifier.fillMaxWidth()
                        .shadow(8.dp, RoundedCornerShape(10.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFFD9DADD), Color(0xFF7D7F84), Color(0xFFC3C5C9))), RoundedCornerShape(10.dp))
                        .padding(5.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    MetalKey("Previous", false, actions.onPrevious, Modifier.weight(1f))
                    MetalKey(if (state.isPlaying) "Pause" else "Play", state.isPlaying, actions.onPlayPause, Modifier.weight(1.5f))
                    MetalKey("Next", false, actions.onNext, Modifier.weight(1f))
                }
            }
            ModeButton(state.mode, Cream.copy(alpha = 0.6f), Amber, actions.onCycleMode)
        }
        Spacer(Modifier.height(10.dp))
        MarqueeTitle(
            state.song?.title?.uppercase() ?: "NO SONG SELECTED",
            TextStyle(color = Cream, fontSize = 20.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
        )
        Text(
            state.song?.artist ?: "Choose a song from your library",
            color = Cream.copy(alpha = 0.75f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            for (mark in 0..10) {
                Text("$mark", color = Cream.copy(alpha = 0.65f), fontSize = 10.sp)
                if (mark < 10) Text("\u00b7\u00b7\u00b7", color = Cream.copy(alpha = 0.35f), fontSize = 10.sp)
            }
        }
        TuningSlot(scrubber.shownMs, state.durationMs, actions.onSeek)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(formatDuration(scrubber.shownMs), color = Cream.copy(alpha = 0.75f), fontSize = 12.sp)
            Spacer(Modifier.weight(1f))
            Text(formatDuration(state.durationMs), color = Cream.copy(alpha = 0.75f), fontSize = 12.sp)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            GearButton(Cream.copy(alpha = 0.8f), actions.onOptions)
        }
    }
}

@Composable
private fun Engraving(icon: ImageVector, modifier: Modifier) {
    Box(modifier.height(22.dp), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = Cream.copy(alpha = 0.8f), modifier = Modifier.size(20.dp))
    }
}

/** A recessed radio-dial slot with an amber lamp marking the position. Tap or drag to seek. */
@Composable
private fun TuningSlot(positionMs: Long, durationMs: Long, onSeek: (Long) -> Unit) {
    Box(contentAlignment = Alignment.Center) {
        Box(
            Modifier.fillMaxWidth().height(12.dp)
                .background(Color(0xFF0C0705), CircleShape)
                .border(1.5.dp, Brush.verticalGradient(listOf(Color(0xFF55575B), Color(0xFFD9DADD))), CircleShape)
        )
        SeekLine(positionMs, durationMs, Amber, Color.Transparent, onSeek, Modifier.padding(horizontal = 6.dp))
    }
}

/** A ribbed mechanical key. It sinks while touched, and stays down when [latched]. */
@Composable
private fun MetalKey(label: String, latched: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val down = pressed || latched
    val travel by animateDpAsState(if (down) 4.dp else 0.dp, tween(90), label = "key")
    val shape = RoundedCornerShape(4.dp)

    Box(
        modifier.height(46.dp)
            .background(Color(0xFF15100D), shape)
            .semantics { contentDescription = label }
            .clickable(interaction, indication = null, onClickLabel = label, role = Role.Button, onClick = onClick)
    ) {
        Box(
            Modifier.fillMaxWidth().height(41.dp).offset(y = travel)
                .shadow(if (down) 1.dp else 5.dp, shape)
                .background(
                    Brush.verticalGradient(
                        if (down) listOf(Color(0xFF77797D), Color(0xFFB4B6BA), Color(0xFF909296))
                        else listOf(Color(0xFFFAFAFB), Color(0xFFC5C7CB), Color(0xFF85878C))
                    ),
                    shape
                )
                .border(1.dp, Color(0xFF4B4D51), shape)
                .drawWithCache {
                    onDrawBehind {
                        var y = 7.dp.toPx()
                        while (y < size.height - 5.dp.toPx()) {
                            val from = 7.dp.toPx()
                            val to = size.width - from
                            drawLine(Color.Black.copy(alpha = 0.28f), Offset(from, y), Offset(to, y), 1.dp.toPx())
                            drawLine(Color.White.copy(alpha = 0.55f), Offset(from, y + 1.dp.toPx()), Offset(to, y + 1.dp.toPx()), 1.dp.toPx())
                            y += 4.dp.toPx()
                        }
                    }
                }
        )
    }
}

/** Wood drawn with a gradient and wavy grain lines. */
private fun Modifier.woodGrain(light: Color, dark: Color): Modifier = drawWithCache {
    val base = Brush.horizontalGradient(listOf(dark, light, dark, light, dark))
    val step = 7.dp.toPx()
    val grain = List((size.height / step).toInt() + 1) { i ->
        Path().apply {
            val y = i * step
            moveTo(0f, y)
            for (j in 1..12) {
                lineTo(size.width * j / 12f, y + sin(i * 1.7f + j * 0.6f) * step * 0.45f)
            }
        }
    }
    onDrawBehind {
        drawRect(base)
        grain.forEachIndexed { i, path ->
            drawPath(path, Color.Black.copy(alpha = if (i % 3 == 0) 0.22f else 0.10f), style = Stroke((1 + i % 2).dp.toPx()))
        }
    }
}