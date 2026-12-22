package com.example.mymusic.ui.screens

import android.content.Context
import android.media.AudioManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.mymusic.ui.WheelZone
import com.example.mymusic.ui.wheelDiameter
import com.example.mymusic.ui.wheelZone

private val Ink = Color(0xFFEDF1F7)
private val Lcd = Color(0xFF7FB6FF)
private const val HUB = 0.38f

@Composable
internal fun ClickWheelFace(state: FaceState, actions: FaceActions, tint: Color, modifier: Modifier = Modifier) {
    val scrubber = rememberScrubber(state.song?.id, state.positionMs, state.durationMs, actions.onSeek)
    val shape = RoundedCornerShape(34.dp)
    // Anodised metal, lightly tinted by the chosen background skin.
    fun metal(base: Long) = lerp(Color(base), tint, 0.18f)

    Column(
        modifier
            .shadow(16.dp, shape)
            .background(
                Brush.linearGradient(listOf(metal(0xFF6A6D74), metal(0xFF34363C), metal(0xFF4B4E55), metal(0xFF222429))),
                shape
            )
            .border(1.5.dp, Brush.verticalGradient(listOf(Color(0xFFB9BDC6), Color(0xFF222429))), shape)
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Screen(state, scrubber, actions.onSeek, Modifier.weight(1.1f).fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val diameter = wheelDiameter(maxWidth.value, maxHeight.value, 48f, 4f).dp
            ClickWheel(state, actions, scrubber, Modifier.size(diameter).align(Alignment.TopCenter))
            FavoriteButton(state.favorite, Ink, actions.onToggleFavorite, Modifier.align(Alignment.BottomStart))
            ModeButton(state.mode, Ink.copy(alpha = 0.6f), Lcd, actions.onCycleMode, Modifier.align(Alignment.BottomEnd))
        }
    }
}

@Composable
private fun Screen(state: FaceState, scrubber: Scrubber, onSeek: (Long) -> Unit, modifier: Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.Black)
            .padding(5.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF15202E), Color(0xFF080C13))))
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(12.dp))
            .drawWithContent {
                drawContent()
                // Glass glare across the top corner.
                drawRect(
                    Brush.linearGradient(
                        listOf(Color.White.copy(alpha = 0.09f), Color.Transparent),
                        Offset.Zero, Offset(size.width * 0.6f, size.height * 0.5f)
                    ),
                    size = Size(size.width, size.height)
                )
            }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            AsyncImage(
                model = state.artModel,
                contentDescription = "Album art",
                modifier = Modifier.aspectRatio(1f).clip(RoundedCornerShape(6.dp)),
                contentScale = ContentScale.Crop,
                fallback = painterResource(state.fallbackRes),
                error = painterResource(state.fallbackRes)
            )
        }
        Spacer(Modifier.height(8.dp))
        MarqueeTitle(
            state.song?.title ?: "No song selected",
            TextStyle(color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        )
        Text(
            state.song?.artist ?: "Choose a song from your library",
            color = Ink.copy(alpha = 0.65f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
        )
        SeekLine(scrubber.shownMs, state.durationMs, Lcd, Color.White.copy(alpha = 0.14f), onSeek)
        Row(Modifier.fillMaxWidth()) {
            Text(formatDuration(scrubber.shownMs), color = Ink.copy(alpha = 0.7f), fontSize = 11.sp, modifier = Modifier.weight(1f))
            Text(formatDuration(state.durationMs), color = Ink.copy(alpha = 0.7f), fontSize = 11.sp)
        }
    }
}

/** Tap the four edges or the centre; circle a finger around the ring to seek. */
@Composable
private fun ClickWheel(state: FaceState, actions: FaceActions, scrubber: Scrubber, modifier: Modifier) {
    val context = LocalContext.current
    val audio = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    fun volume(direction: Int) {
        // The phone's media volume, with the system slider as confirmation.
        audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI)
    }
    fun perform(zone: WheelZone) {
        when (zone) {
            WheelZone.VOLUME_UP -> volume(AudioManager.ADJUST_RAISE)
            WheelZone.VOLUME_DOWN -> volume(AudioManager.ADJUST_LOWER)
            WheelZone.PREVIOUS -> actions.onPrevious()
            WheelZone.NEXT -> actions.onNext()
            WheelZone.CENTER -> actions.onPlayPause()
        }
    }
    val latestPerform by rememberUpdatedState<(WheelZone) -> Unit> { perform(it) }
    var pressed by remember { mutableStateOf<WheelZone?>(null) }

    Box(
        modifier.pointerInput(scrubber) {
            val radius = { minOf(size.width, size.height) / 2f }
            detectRotaryGesture(
                deadZone = HUB,
                onPress = { p -> pressed = p?.let { wheelZone(it.x, it.y, radius(), HUB) } },
                onTap = { p -> wheelZone(p.x, p.y, radius(), HUB)?.let { latestPerform(it) } },
                onTurn = scrubber::turn,
                onTurnEnd = scrubber::release
            )
        }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f
            drawCircle(Color.Black.copy(alpha = 0.35f), r, center + Offset(0f, 2.dp.toPx()))
            drawCircle(Brush.verticalGradient(listOf(Color(0xFFF4F4F2), Color(0xFFC9CACD))), r - 2.dp.toPx())
            drawCircle(Color(0xFF85878C), r - 2.dp.toPx(), style = Stroke(1.dp.toPx()))
            val start = when (pressed) {
                WheelZone.VOLUME_UP -> -135f
                WheelZone.NEXT -> -45f
                WheelZone.VOLUME_DOWN -> 45f
                WheelZone.PREVIOUS -> 135f
                else -> null
            }
            if (start != null) drawArc(Color.Black.copy(alpha = 0.13f), start, 90f, useCenter = true)
            val hubDown = pressed == WheelZone.CENTER
            drawCircle(Color(0xFF8E9095), r * HUB + 1.5.dp.toPx())
            drawCircle(
                Brush.verticalGradient(
                    if (hubDown) listOf(Color(0xFF9C9EA3), Color(0xFFC4C5C9))
                    else listOf(Color(0xFF8B8E95), Color(0xFF4B4E55)),
                    center.y - r * HUB, center.y + r * HUB
                ),
                r * HUB
            )
        }
        WheelKey(Icons.Default.Add, "Volume up", Modifier.align(Alignment.TopCenter)) { perform(WheelZone.VOLUME_UP) }
        WheelKey(Icons.Default.Remove, "Volume down", Modifier.align(Alignment.BottomCenter)) { perform(WheelZone.VOLUME_DOWN) }
        WheelKey(Icons.Default.SkipPrevious, "Previous", Modifier.align(Alignment.CenterStart)) { perform(WheelZone.PREVIOUS) }
        WheelKey(Icons.Default.SkipNext, "Next", Modifier.align(Alignment.CenterEnd)) { perform(WheelZone.NEXT) }
        WheelKey(
            if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
            if (state.isPlaying) "Pause" else "Play",
            Modifier.align(Alignment.Center), Color.White
        ) { perform(WheelZone.CENTER) }
    }
}

/** The icon for one wheel region. Touches are handled by the wheel; this serves screen readers. */
@Composable
private fun WheelKey(
    icon: ImageVector,
    label: String,
    modifier: Modifier,
    tint: Color = Color(0xFF3A3C42),
    action: () -> Unit
) {
    Box(
        modifier.size(48.dp).semantics(mergeDescendants = true) {
            role = Role.Button
            contentDescription = label
            onClick { action(); true }
        },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(28.dp))
    }
}