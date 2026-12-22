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
import kotlin.math.sin

private val Cream = Color(0xFFF3E3BD)
private val Amber = Color(0xFFFFB547)
private const val DEGREES_PER_SECOND = 360f / 7f

@Composable
internal fun TurntableFace(state: FaceState, actions: FaceActions, modifier: Modifier = Modifier) {
    val scrubber = rememberScrubber(state.song?.id, state.positionMs, state.durationMs, actions.onSeek)
    val shape = RoundedCornerShape(26.dp)

    Column(
        modifier
            .shadow(16.dp, shape)
            .clip(shape)
            .woodGrain(Color(0xFF6B4423), Color(0xFF4A2C16))
            .border(2.dp, Brush.verticalGradient(listOf(Color(0xFFB88A55), Color(0xFF2B190C))), shape)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Deck(state, scrubber, Modifier.size(min(maxWidth, maxHeight)))
        }
        Spacer(Modifier.height(8.dp))
        ControlPanel(state, actions, scrubber)
    }
}

/** The record, its platter and the tonearm, all sized from one square. */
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

    val armAngle by animateFloatAsState(
        targetValue = if (state.isPlaying) 20f else 0f,
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "tonearm"
    )

    BoxWithConstraints(modifier) {
        val side = maxWidth
        val record = side * 0.84f

        Box(
            Modifier.offset(side * 0.01f, side * 0.08f).size(side * 0.88f)
                .shadow(10.dp, CircleShape)
                .background(Brush.linearGradient(listOf(Color(0xFFBFC1C4), Color(0xFF55575B), Color(0xFF9A9CA0))), CircleShape)
        )

        // The gesture sits on a box that does not rotate, so touch angles stay true.
        Box(
            Modifier.offset(side * 0.03f, side * 0.10f).size(record)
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
                Canvas(Modifier.fillMaxSize()) {
                    val r = size.minDimension / 2f
                    drawCircle(Color(0xFF0C0C0E))
                    var groove = 0.50f
                    var i = 0
                    while (groove < 0.95f) {
                        drawCircle(Color.White.copy(alpha = if (i % 6 == 0) 0.13f else 0.05f), r * groove, style = Stroke(1f))
                        groove += 0.016f
                        i++
                    }
                    drawCircle(Color(0xFF2E2F33), r - 2.dp.toPx(), style = Stroke(3.dp.toPx()))
                    drawCircle(Color(0xFFE9CE8F), r * 0.47f)
                }
                AsyncImage(
                    model = state.artModel,
                    contentDescription = "Album art",
                    modifier = Modifier.size(record * 0.43f).clip(CircleShape)
                        .border(1.dp, Color(0xFF6B5324), CircleShape),
                    contentScale = ContentScale.Crop,
                    fallback = painterResource(state.fallbackRes),
                    error = painterResource(state.fallbackRes)
                )
            }
            // Reflections and spindle stay still while the record turns.
            Canvas(Modifier.fillMaxSize()) {
                val shine = Brush.sweepGradient(
                    0.00f to Color.Transparent,
                    0.11f to Color.White.copy(alpha = 0.13f),
                    0.23f to Color.Transparent,
                    0.50f to Color.Transparent,
                    0.61f to Color.White.copy(alpha = 0.10f),
                    0.73f to Color.Transparent,
                    1.00f to Color.Transparent
                )
                drawCircle(shine, radius = size.width * 0.36f, style = Stroke(size.width * 0.25f))
                drawCircle(Color(0xFF3A3B3F), size.width * 0.028f)
                drawCircle(Brush.linearGradient(listOf(Color.White, Color(0xFF85878C))), size.width * 0.018f)
            }
        }

        Tonearm(armAngle, Modifier.fillMaxSize())
    }
}

/** Pivot at the upper right; rotating clockwise swings the needle onto the grooves. */
@Composable
private fun Tonearm(armAngle: Float, modifier: Modifier) {
    Canvas(modifier) {
        val s = size.width
        fun p(x: Float, y: Float) = Offset(x * s, y * s)
        val pivot = p(0.89f, 0.12f)

        drawCircle(Color.Black.copy(alpha = 0.35f), 0.085f * s, pivot + Offset(0f, 0.012f * s))
        drawCircle(Brush.linearGradient(listOf(Color(0xFFE6E7EA), Color(0xFF6E7075)), pivot - Offset(0.08f * s, 0.08f * s), pivot + Offset(0.08f * s, 0.08f * s)), 0.08f * s, pivot)

        rotate(armAngle, pivot) {
            val arm = Path().apply {
                moveTo(pivot.x, pivot.y)
                cubicTo(0.93f * s, 0.34f * s, 0.95f * s, 0.52f * s, 0.91f * s, 0.69f * s)
            }
            drawPath(arm, Color(0xFF6F7278), style = Stroke(0.030f * s, cap = StrokeCap.Round))
            drawPath(arm, Color(0xFFE8E9EC), style = Stroke(0.016f * s, cap = StrokeCap.Round))
            // Counterweight and head shell.
            drawLine(Color(0xFFA9ABB0), pivot, p(0.882f, 0.035f), 0.055f * s, StrokeCap.Round)
            drawLine(Color(0xFF17181A), p(0.915f, 0.665f), p(0.895f, 0.745f), 0.055f * s, StrokeCap.Round)
            drawCircle(Color(0xFFD7D9DD), 0.008f * s, p(0.895f, 0.745f))
        }
        drawCircle(Color(0xFF34363A), 0.036f * s, pivot)
        drawCircle(Color(0xFFD7D9DD), 0.018f * s, pivot)
    }
}

/** Dark wooden panel: song details, transport keys, favorite and mode, progress. */
@Composable
private fun ControlPanel(state: FaceState, actions: FaceActions, scrubber: Scrubber) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier.fillMaxWidth()
            .clip(shape)
            .woodGrain(Color(0xFF3A2314), Color(0xFF211209))
            .border(1.dp, Color(0xFF7A5533).copy(alpha = 0.6f), shape)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        MarqueeTitle(
            state.song?.title ?: "No song selected",
            TextStyle(color = Cream, fontSize = 21.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Serif)
        )
        Text(
            state.song?.artist ?: "Choose a song from your library",
            color = Cream.copy(alpha = 0.72f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetalKey(Icons.Default.SkipPrevious, "Previous", false, actions.onPrevious, Modifier.weight(1f))
            MetalKey(
                if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                if (state.isPlaying) "Pause" else "Play",
                state.isPlaying, actions.onPlayPause, Modifier.weight(1f)
            )
            MetalKey(Icons.Default.SkipNext, "Next", false, actions.onNext, Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            FavoriteButton(state.favorite, Cream, actions.onToggleFavorite)
            ModeButton(state.mode, Cream.copy(alpha = 0.6f), Amber, actions.onCycleMode)
        }
        SeekLine(scrubber.shownMs, state.durationMs, Amber, Color.Black.copy(alpha = 0.55f), actions.onSeek)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatDuration(scrubber.shownMs), color = Cream.copy(alpha = 0.7f), fontSize = 11.sp)
            Text(formatDuration(state.durationMs), color = Cream.copy(alpha = 0.7f), fontSize = 11.sp)
        }
    }
}

/** A mechanical key. It sinks while touched, and stays down when [latched]. */
@Composable
private fun MetalKey(icon: ImageVector, label: String, latched: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val down = pressed || latched
    val travel by animateDpAsState(if (down) 4.dp else 0.dp, tween(90), label = "key")
    val shape = RoundedCornerShape(8.dp)

    Box(
        modifier.height(50.dp)
            .clickable(interaction, indication = null, onClickLabel = label, role = Role.Button, onClick = onClick)
    ) {
        // The slot the key travels in.
        Box(Modifier.fillMaxSize().background(Color(0xFF120A05), shape))
        Box(
            Modifier.fillMaxWidth().height(45.dp).offset(y = travel)
                .shadow(if (down) 1.dp else 5.dp, shape)
                .background(
                    Brush.verticalGradient(
                        if (down) listOf(Color(0xFF8E8F92), Color(0xFFB9BABD), Color(0xFF97989B))
                        else listOf(Color(0xFFF1F2F4), Color(0xFFC2C3C7), Color(0xFF8D8F94))
                    ),
                    shape
                )
                .border(1.dp, Color(0xFF5B5C60), shape)
                .drawWithCache {
                    onDrawBehind {
                        var x = 10.dp.toPx()
                        while (x < size.width - 8.dp.toPx()) {
                            drawLine(Color.Black.copy(alpha = 0.10f), Offset(x, 4.dp.toPx()), Offset(x, size.height - 4.dp.toPx()), 1f)
                            x += 5.dp.toPx()
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Box(Modifier.size(32.dp).background(Color(0xFFD5D6D9), CircleShape), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = label, tint = Color(0xFF26272A), modifier = Modifier.size(24.dp))
            }
        }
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