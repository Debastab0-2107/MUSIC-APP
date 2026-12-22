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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.foundation.layout.width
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
        val record = min(maxWidth * 1.06f, maxHeight * 0.86f)
        // Sit the platter just below the top edge, leaving a clear band above the wooden panel.
        val lift = ((maxHeight - record * 1.05f) / 2 - 6.dp).coerceAtLeast(0.dp)
        val title = state.song?.title ?: ""
        val artist = state.song?.artist ?: ""

        // Platter with a polished rim.
        Canvas(Modifier.offset(y = -lift).requiredSize(record * 1.05f)) {
            val r = size.minDimension / 2f
            drawCircle(Color.Black.copy(alpha = 0.45f), r, center + Offset(0f, 6.dp.toPx()))
            drawCircle(Brush.linearGradient(listOf(Color(0xFFF2F3F5), Color(0xFF3E4044), Color(0xFFB9BBBF), Color(0xFF2A2B2E))), r * 0.985f)
            drawCircle(Color(0xFF141517), r * 0.958f)
            // Strobe dots around the platter edge.
            val dot = r * 0.0065f
            for (k in 0 until 120) {
                val a = Math.toRadians((k * 3).toDouble())
                val p = center + Offset(kotlin.math.cos(a).toFloat(), kotlin.math.sin(a).toFloat()) * (r * 0.972f)
                drawCircle(Color.Black.copy(alpha = 0.65f), dot * 1.35f, p)
                drawCircle(Color(0xFFD8DADD), dot, p)
            }
        }

        // The gesture sits on a box that does not rotate, so touch angles stay true.
        Box(
            Modifier.offset(y = -lift).requiredSize(record)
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
                Canvas(Modifier.fillMaxSize()) { drawLabelPaper(artist.takeUnless { it.isBlank() || it == "<unknown>" } ?: title) }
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

        Tonearm(armAngle, record, Modifier.fillMaxSize().offset(y = -lift))
        DeckControls(state.isPlaying, Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(46.dp))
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
 * Arm rest, pivot housing, weighted S-shaped arm and cartridge. At angle 0 the needle rests on
 * the grooves of a centred record of diameter [record].
 */
@Composable
private fun Tonearm(armAngle: Float, record: Dp, modifier: Modifier) {
    Canvas(modifier) {
        val radius = record.toPx() / 2f
        val unit = minOf(size.width, size.height)
        val pivot = Offset(size.width - unit * 0.135f, unit * 0.145f)
        val needle = center + Offset(radius * 0.60f, radius * 0.28f)
        val along = needle - pivot
        val length = along.getDistance()
        val u = along / length
        val n = Offset(-u.y, u.x)
        fun at(forward: Float, side: Float) = pivot + u * (length * forward) + n * (length * side)
        fun polar(degrees: Double, distance: Float): Offset {
            val a = Math.toRadians(degrees)
            return pivot + Offset(kotlin.math.cos(a).toFloat(), kotlin.math.sin(a).toFloat()) * distance
        }
        fun chrome(from: Offset, to: Offset) =
            Brush.linearGradient(listOf(Color(0xFFF7F8F9), Color(0xFF8C8F95), Color(0xFFD9DBDF), Color(0xFF45474C)), from, to)
        /** A turned metal cylinder lying along the arm: bright on one side, dark on the other. */
        fun cylinder(from: Float, to: Float, halfWidth: Float, ribs: Int) {
            val h = halfWidth / length
            val path = Path().apply {
                listOf(at(from, -h), at(to, -h), at(to, h), at(from, h)).forEachIndexed { i, p ->
                    if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
                }
                close()
            }
            drawPath(path, chrome(at(from, -h), at(from, h)))
            for (k in 1..ribs) {
                val f = from + (to - from) * k / (ribs + 1)
                drawLine(Color.Black.copy(alpha = 0.45f), at(f, -h), at(f, h), 1.2f)
            }
            drawPath(path, Color(0xFF2B2D31), style = Stroke(1f))
        }

        // Raised mounting plate.
        val base = unit * 0.12f
        drawCircle(Color.Black.copy(alpha = 0.45f), base, pivot + Offset(0f, base * 0.14f))
        drawCircle(chrome(pivot - Offset(base, base), pivot + Offset(base, base)), base * 0.96f, pivot)
        drawCircle(Color(0xFF191A1D), base * 0.80f, pivot)
        for (k in 0 until 36) {
            drawLine(Color.White.copy(alpha = 0.35f), polar(k * 10.0, base * 0.67f), polar(k * 10.0, base * 0.76f), 1f)
        }
        drawCircle(chrome(pivot + Offset(base, -base), pivot - Offset(base, -base)), base * 0.62f, pivot)
        // Anti-skate dial and cue lever.
        val dial = polar(152.0, base * 1.12f)
        drawCircle(Color.Black.copy(alpha = 0.4f), base * 0.19f, dial + Offset(0f, 3f))
        drawCircle(chrome(dial - Offset(base * 0.18f, base * 0.18f), dial + Offset(base * 0.18f, base * 0.18f)), base * 0.17f, dial)
        drawLine(Color(0xFF222326), dial, dial + Offset(-base * 0.09f, -base * 0.09f), 2.dp.toPx(), StrokeCap.Round)
        val lever = polar(118.0, base * 1.35f)
        drawLine(Color(0xFF9B9EA4), polar(118.0, base * 0.8f), lever, unit * 0.012f, StrokeCap.Round)
        drawCircle(Color(0xFF151619), unit * 0.017f, lever)
        drawCircle(Color.White.copy(alpha = 0.35f), unit * 0.005f, lever - Offset(unit * 0.005f, unit * 0.005f))
        // Rest post the arm parks beside.
        val rest = polar(73.0, base * 2.05f)
        drawCircle(Color.Black.copy(alpha = 0.4f), unit * 0.030f, rest + Offset(0f, 4f))
        drawCircle(chrome(rest - Offset(unit * 0.03f, unit * 0.03f), rest + Offset(unit * 0.03f, unit * 0.03f)), unit * 0.026f, rest)
        drawCircle(Color(0xFF1B1C1F), unit * 0.012f, rest)

        rotate(armAngle, pivot) {
            val tube = Path().apply {
                val start = at(-0.02f, 0f)
                val c1 = at(0.30f, -0.10f)
                val c2 = at(0.55f, -0.16f)
                val mid = at(0.72f, -0.08f)
                val c3 = at(0.80f, -0.035f)
                val end = at(0.87f, 0f)
                moveTo(start.x, start.y)
                cubicTo(c1.x, c1.y, c2.x, c2.y, mid.x, mid.y)
                quadraticBezierTo(c3.x, c3.y, end.x, end.y)
            }
            // The shadow falls further away while the arm is lifted.
            val lift = 9.dp.toPx() - armAngle * 1.4f
            translate(-lift * 0.6f, lift) {
                drawPath(tube, Color.Black.copy(alpha = 0.20f), style = Stroke(unit * 0.040f, cap = StrokeCap.Round))
                drawPath(tube, Color.Black.copy(alpha = 0.25f), style = Stroke(unit * 0.022f, cap = StrokeCap.Round))
                drawLine(Color.Black.copy(alpha = 0.30f), at(0.89f, 0f), at(1.02f, 0f), unit * 0.07f)
            }
            drawPath(tube, Color(0xFF3F4247), style = Stroke(unit * 0.027f, cap = StrokeCap.Round))
            drawPath(tube, Color(0xFFA9ACB2), style = Stroke(unit * 0.020f, cap = StrokeCap.Round))
            drawPath(tube, Color(0xFFDDDFE3), style = Stroke(unit * 0.012f, cap = StrokeCap.Round))
            drawPath(tube, Color.White, style = Stroke(unit * 0.004f, cap = StrokeCap.Round))

            // Stub, two-part counterweight and its scale ring.
            cylinder(-0.11f, -0.01f, unit * 0.012f, 0)
            cylinder(-0.20f, -0.09f, unit * 0.038f, 6)
            cylinder(-0.225f, -0.20f, unit * 0.028f, 1)

            // Locking collar.
            cylinder(0.855f, 0.895f, unit * 0.022f, 3)
            // Head shell: tapered, with two screws, cartridge, leads and finger lift.
            val shell = Path().apply {
                val points = listOf(at(0.89f, -0.042f), at(1.005f, -0.066f), at(1.03f, -0.04f), at(1.03f, 0.04f), at(1.005f, 0.066f), at(0.89f, 0.042f))
                points.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }
                close()
            }
            drawPath(shell, chrome(at(0.95f, -0.07f), at(0.95f, 0.07f)))
            drawPath(shell, Color(0xFF34363B), style = Stroke(1.5f))
            drawLine(Color(0xFF17181B), at(0.975f, 0f), at(1.04f, 0f), unit * 0.040f)
            drawLine(Color(0xFFB8323A), at(1.022f, 0f), at(1.04f, 0f), unit * 0.040f)
            for (side in listOf(-0.028f, 0.028f)) {
                drawCircle(Color(0xFF55575C), unit * 0.009f, at(0.945f, side))
                drawCircle(Color(0xFFEDEEF0), unit * 0.004f, at(0.945f, side))
            }
            drawLine(Color(0xFFD94B4B), at(0.895f, -0.012f), at(0.93f, -0.022f), 1.5.dp.toPx())
            drawLine(Color(0xFF4B8BD9), at(0.895f, 0.012f), at(0.93f, 0.022f), 1.5.dp.toPx())
            val fingerLift = Path().apply {
                val from = at(0.96f, -0.055f)
                val bend = at(0.975f, -0.14f)
                val tip = at(1.02f, -0.15f)
                moveTo(from.x, from.y)
                quadraticBezierTo(bend.x, bend.y, tip.x, tip.y)
            }
            drawPath(fingerLift, Color(0xFFDDDFE3), style = Stroke(unit * 0.009f, cap = StrokeCap.Round))
            drawCircle(Color.White, unit * 0.005f, at(1.047f, 0f))
        }

        // Gimbal yoke and cap, above the arm.
        drawCircle(Color(0xFF26282C), base * 0.36f, pivot, style = Stroke(base * 0.13f))
        drawCircle(chrome(pivot - Offset(base * 0.3f, base * 0.3f), pivot + Offset(base * 0.3f, base * 0.3f)), base * 0.29f, pivot)
        drawCircle(Color(0xFF2A2B2F), base * 0.08f, pivot)
        for (deg in listOf(0.0, 180.0)) drawCircle(Color(0xFFCBCDD1), base * 0.07f, polar(deg, base * 0.36f))
    }
}

/** Power knob with its lamp and the speed keys, in the band under the record. */
@Composable
private fun DeckControls(isPlaying: Boolean, modifier: Modifier) {
    Canvas(modifier) {
        val y = size.height * 0.55f
        val knob = Offset(58.dp.toPx(), y)
        val r = 13.dp.toPx()
        drawCircle(Color.Black.copy(alpha = 0.45f), r, knob + Offset(0f, 3.dp.toPx()))
        drawCircle(Brush.linearGradient(listOf(Color(0xFFF1F2F4), Color(0xFF55575C)), knob - Offset(r, r), knob + Offset(r, r)), r, knob)
        drawCircle(Color(0xFF2B2C30), r * 0.62f, knob)
        val turn = if (isPlaying) Offset(r * 0.42f, -r * 0.42f) else Offset(-r * 0.42f, -r * 0.42f)
        drawLine(Color.White, knob, knob + turn, 2.dp.toPx(), StrokeCap.Round)
        val lamp = knob + Offset(24.dp.toPx(), 0f)
        if (isPlaying) drawCircle(Color(0xFFFFB547).copy(alpha = 0.3f), 7.dp.toPx(), lamp)
        drawCircle(if (isPlaying) Color(0xFFFFB547) else Color(0xFF5C4520), 3.5.dp.toPx(), lamp)

        val paint = android.graphics.Paint().apply {
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
            textSize = 9.dp.toPx()
            color = 0xFFD8DADD.toInt()
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        val keyWidth = 28.dp.toPx()
        val keyHeight = 16.dp.toPx()
        listOf("33", "45").forEachIndexed { i, speed ->
            val left = size.width - 58.dp.toPx() - keyWidth * (2 - i) - 6.dp.toPx() * (1 - i)
            val top = Offset(left, y - keyHeight / 2)
            drawRoundRect(Color.Black.copy(alpha = 0.5f), top + Offset(0f, 2.dp.toPx()), Size(keyWidth, keyHeight), CornerRadius(3.dp.toPx()))
            drawRoundRect(if (i == 0) Color(0xFF17181B) else Color(0xFF45474C), top, Size(keyWidth, keyHeight), CornerRadius(3.dp.toPx()))
            drawContext.canvas.nativeCanvas.drawText(speed, left + keyWidth / 2, y + 3.dp.toPx(), paint)
        }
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
            Spacer(Modifier.width(6.dp))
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