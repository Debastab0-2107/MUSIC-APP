package com.example.mymusic.ui.screens

import kotlin.math.PI
import kotlin.math.sin
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.example.mymusic.ui.PlaybackMode
import com.example.mymusic.ui.angleDelta
import com.example.mymusic.ui.scrubTarget
import com.example.mymusic.ui.touchAngle
import kotlin.math.hypot

/** A title that is never cut off: it scrolls in a loop when it does not fit. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MarqueeTitle(text: String, style: TextStyle, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        key(text) {
            Text(
                text = text,
                style = style,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.basicMarquee(
                    iterations = Int.MAX_VALUE,
                    initialDelayMillis = 1500,
                    repeatDelayMillis = 1500
                )
            )
        }
    }
}

/** Turns rotary drags into seeking. Holds the position under the finger while dragging. */
@Stable
internal class Scrubber {
    var positionMs = 0L
    var durationMs = 0L
    var onSeek: (Long) -> Unit = {}

    var targetMs by mutableStateOf<Float?>(null)
        private set
    private var lastSeekAt = 0L

    val dragging: Boolean get() = targetMs != null
    val shownMs: Long get() = targetMs?.toLong() ?: positionMs

    fun turn(degrees: Float) {
        if (durationMs <= 0L) return
        val target = scrubTarget(targetMs ?: positionMs.toFloat(), degrees, durationMs)
        targetMs = target
        // Seek often enough to hear it, without flooding the player.
        val now = System.currentTimeMillis()
        if (now - lastSeekAt >= 120L) {
            lastSeekAt = now
            onSeek(target.toLong())
        }
    }

    fun release() {
        targetMs?.let { onSeek(it.toLong()) }
        targetMs = null
    }
}

/** A new scrubber per song, so a drag can never carry over to the next track. */
@Composable
internal fun rememberScrubber(songId: Long?, positionMs: Long, durationMs: Long, onSeek: (Long) -> Unit): Scrubber {
    val latestSeek by rememberUpdatedState(onSeek)
    val scrubber = remember(songId) { Scrubber() }
    scrubber.positionMs = positionMs
    scrubber.durationMs = durationMs
    scrubber.onSeek = { latestSeek(it) }
    return scrubber
}

/**
 * Tells turns apart from taps on a round control. A finger that stays put is a tap; once it
 * moves past the touch slop it is a turn, and never also a tap.
 */
internal suspend fun PointerInputScope.detectRotaryGesture(
    deadZone: Float,
    onPress: (Offset?) -> Unit = {},
    onTap: (Offset) -> Unit = {},
    onTurn: (Float) -> Unit,
    onTurnEnd: () -> Unit
) {
    awaitEachGesture {
        val down = awaitFirstDown()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = minOf(cx, cy)
        fun distance(p: Offset) = hypot(p.x - cx, p.y - cy)
        if (distance(down.position) > radius) return@awaitEachGesture
        down.consume()
        onPress(down.position)

        val canTurn = distance(down.position) > radius * deadZone
        var turning = false
        var lastAngle: Float? = null
        try {
            while (true) {
                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) {
                    change.consume()
                    if (!turning) onTap(change.position)
                    break
                }
                val p = change.position
                if (!turning && canTurn && (p - down.position).getDistance() > viewConfiguration.touchSlop) {
                    turning = true
                    onPress(null)
                }
                if (turning) {
                    change.consume()
                    // Near the centre tiny movements swing the angle wildly, so ignore them.
                    if (distance(p) > radius * deadZone) {
                        val angle = touchAngle(p.x, p.y, cx, cy)
                        lastAngle?.let { onTurn(angleDelta(it, angle)) }
                        lastAngle = angle
                    } else {
                        lastAngle = null
                    }
                }
            }
        } finally {
            onPress(null)
            if (turning) onTurnEnd()
        }
    }
}

/** Slim lit progress line. Tap or drag to seek. */
@Composable
internal fun SeekLine(
    positionMs: Long,
    durationMs: Long,
    color: Color,
    trackColor: Color,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
    sparkling: Boolean = false
) {
    // Runs only while sparkling; the value is read while drawing, so nothing is rebuilt each frame.
    val twinkle = remember { Animatable(0f) }
    LaunchedEffect(sparkling) {
        if (sparkling) {
            twinkle.snapTo(0f)
            twinkle.animateTo(1f, infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart))
        }
    }
    val latestSeek by rememberUpdatedState(onSeek)
    val duration by rememberUpdatedState(durationMs)
    var drag by remember { mutableStateOf<Float?>(null) }
    val fraction = drag ?: if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f

    Canvas(
        modifier
            .fillMaxWidth()
            .height(24.dp)
            .semantics {
                contentDescription = "Song position"
                progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
                setProgress { latestSeek((it.coerceIn(0f, 1f) * duration).toLong()); true }
            }
            .pointerInput(Unit) {
                detectTapGestures { latestSeek((it.x / size.width).coerceIn(0f, 1f).times(duration).toLong()) }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { drag = (it.x / size.width).coerceIn(0f, 1f) },
                    onDragEnd = { drag?.let { f -> latestSeek((f * duration).toLong()) }; drag = null },
                    onDragCancel = { drag = null }
                ) { change, _ ->
                    change.consume()
                    drag = (change.position.x / size.width).coerceIn(0f, 1f)
                }
            }
    ) {
        val y = size.height / 2f
        val end = Offset(size.width * fraction, y)
        drawLine(trackColor, Offset(0f, y), Offset(size.width, y), 3.dp.toPx(), StrokeCap.Round)
        drawLine(color.copy(alpha = 0.25f), Offset(0f, y), end, 7.dp.toPx(), StrokeCap.Round)
        drawLine(color, Offset(0f, y), end, 3.dp.toPx(), StrokeCap.Round)
        drawCircle(color, 5.dp.toPx(), end)

        if (sparkling) {
            val t = twinkle.value

            // A four-point star with a bright centre.
            fun star(center: Offset, radius: Float, alpha: Float) {
                val thin = 1.2.dp.toPx()
                drawLine(Color.White.copy(alpha = alpha), Offset(center.x - radius, center.y), Offset(center.x + radius, center.y), thin, StrokeCap.Round)
                drawLine(Color.White.copy(alpha = alpha), Offset(center.x, center.y - radius), Offset(center.x, center.y + radius), thin, StrokeCap.Round)
                drawCircle(color.copy(alpha = alpha * 0.45f), radius * 0.6f, center)
            }

            // Stars twinkle one after another along the played part.
            for (i in 0 until 18) {
                val x = size.width * ((i * 0.618f) % 1f)
                if (x > end.x) continue
                val pulse = sin((t + i * 0.37f) % 1f * PI.toFloat())
                val dy = ((i * 7) % 11 - 5) * 1.3f
                star(Offset(x, y + dy.dp.toPx()), 4.5.dp.toPx() * pulse, pulse * pulse)
            }

            // A bigger glint on the knob.
            val glint = 0.6f + 0.4f * sin(t * 2f * PI.toFloat())
            drawCircle(color.copy(alpha = 0.3f * glint), 11.dp.toPx(), end)
            star(end, 10.dp.toPx() * glint, glint)
        }
    }
}

@Composable
internal fun FavoriteButton(favorite: Boolean, tint: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick = onClick, modifier = modifier.size(48.dp)) {
        Icon(
            if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
            contentDescription = if (favorite) "Remove from favorites" else "Add to favorites",
            tint = if (favorite) Color(0xFFE8647C) else tint,
            modifier = Modifier.size(24.dp)
        )
    }
}

/** The one shuffle/repeat button. A dot underneath shows that a mode is on. */
@Composable
internal fun ModeButton(mode: PlaybackMode, tint: Color, active: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val icon = when (mode) {
        PlaybackMode.NORMAL -> Icons.AutoMirrored.Filled.PlaylistPlay
        PlaybackMode.SHUFFLE -> Icons.Default.Shuffle
        PlaybackMode.REPEAT_ALL -> Icons.Default.Repeat
        PlaybackMode.REPEAT_ONE -> Icons.Default.RepeatOne
    }
    val on = mode != PlaybackMode.NORMAL
    IconButton(onClick = onClick, modifier = modifier.size(48.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = "Playback mode: ${mode.label}", tint = if (on) active else tint, modifier = Modifier.size(24.dp))
            Box(Modifier.size(4.dp).background(if (on) active else Color.Transparent, CircleShape))
        }
    }
}