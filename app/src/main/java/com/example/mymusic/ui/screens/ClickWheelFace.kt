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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.Arrangement
import com.example.mymusic.ui.WheelZone
import com.example.mymusic.ui.wheelDiameter
import com.example.mymusic.ui.wheelZone

private val Ink = Color(0xFFEDF1F7)
private val Lcd = Color(0xFF7FB6FF)
private const val HUB = 0.38f

@Composable
internal fun ClickWheelFace(state: FaceState, actions: FaceActions, tint: Color, modifier: Modifier = Modifier) {
    val scrubber = rememberScrubber(state.song?.id, state.positionMs, state.durationMs, actions.onSeek)
    // Slate anodised metal, lightly tinted by the chosen background skin.
    fun metal(base: Long) = lerp(Color(base), tint, 0.18f)
    val body = RoundedCornerShape(30.dp)

    Box(modifier.background(Color(0xFF0B0C0E))) {
        Column(
            Modifier.fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(6.dp)
                .shadow(16.dp, body)
                .clip(body)
                .brushedMetal(listOf(metal(0xFF4C5668), metal(0xFF2F3745), metal(0xFF3A4252), metal(0xFF222833)))
                .border(2.dp, Brush.linearGradient(listOf(Color(0xFFC3CBDA), Color(0xFF2A303C), Color(0xFF6E788C))), body)
                .padding(horizontal = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically) {
                BackArrow(Ink, actions.onBack)
                Spacer(Modifier.weight(1f))
                // Speaker slot.
                Box(Modifier.size(width = 54.dp, height = 5.dp).background(Color(0xFF14171D), CircleShape))
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.size(40.dp))
            }
            Screen(state, scrubber, actions.onSeek, Modifier.weight(1.05f).fillMaxWidth())
            Spacer(Modifier.height(16.dp))
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val diameter = wheelDiameter(maxWidth.value, maxHeight.value, 52f, 4f).dp
                ClickWheel(state, actions, scrubber, Modifier.size(diameter).align(Alignment.TopCenter))
                RoundSocket(Modifier.align(Alignment.BottomStart)) {
                    FavoriteButton(state.favorite, Ink, actions.onToggleFavorite)
                }
                RoundSocket(Modifier.align(Alignment.BottomEnd)) {
                    ModeButton(state.mode, Ink.copy(alpha = 0.7f), Lcd, actions.onCycleMode)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                GearButton(Ink.copy(alpha = 0.75f), actions.onOptions)
            }
        }
    }
}

/** A raised black button seat for the two corner controls. */
@Composable
private fun RoundSocket(modifier: Modifier, content: @Composable () -> Unit) {
    Box(
        modifier.size(52.dp)
            .shadow(6.dp, CircleShape)
            .background(Brush.verticalGradient(listOf(Color(0xFF3A3F49), Color(0xFF15181E))), CircleShape)
            .border(1.dp, Brush.verticalGradient(listOf(Color(0xFF8E98AB), Color(0xFF0E1015))), CircleShape),
        contentAlignment = Alignment.Center
    ) { content() }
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
            drawCircle(Color.Black.copy(alpha = 0.45f), r, center + Offset(0f, 3.dp.toPx()))
            drawCircle(Brush.linearGradient(listOf(Color(0xFF99A2B4), Color(0xFF161A21), Color(0xFF5B6372))), r - 1.dp.toPx())
            drawCircle(Brush.sweepGradient(listOf(Color(0xFF23252A), Color(0xFF54575F), Color(0xFF1B1D21), Color(0xFF4A4D55), Color(0xFF23252A))), r - 4.dp.toPx())
            // Fine machined rings.
            var ring = r * (HUB + 0.06f)
            var i = 0
            while (ring < r - 6.dp.toPx()) {
                drawCircle((if (i % 2 == 0) Color.White else Color.Black).copy(alpha = 0.07f), ring, style = Stroke(1f))
                ring += 2.dp.toPx()
                i++
            }
            val start = when (pressed) {
                WheelZone.VOLUME_UP -> -135f
                WheelZone.NEXT -> -45f
                WheelZone.VOLUME_DOWN -> 45f
                WheelZone.PREVIOUS -> 135f
                else -> null
            }
            if (start != null) drawArc(Color.Black.copy(alpha = 0.35f), start, 90f, useCenter = true)
            val hubDown = pressed == WheelZone.CENTER
            drawCircle(Color(0xFF07080A), r * HUB + 4.dp.toPx())
            drawCircle(Color(0xFF8A92A3), r * HUB + 1.5.dp.toPx())
            drawCircle(
                Brush.verticalGradient(
                    if (hubDown) listOf(Color(0xFF121317), Color(0xFF2B2E35))
                    else listOf(Color(0xFF474B54), Color(0xFF191B20)),
                    center.y - r * HUB, center.y + r * HUB
                ),
                r * HUB
            )
        }
        WheelKey(Icons.Default.Add, "VOLUME", "Volume up", Modifier.align(Alignment.TopCenter).padding(top = 8.dp), captionFirst = true) { perform(WheelZone.VOLUME_UP) }
        WheelKey(Icons.Default.Remove, "VOLUME", "Volume down", Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp)) { perform(WheelZone.VOLUME_DOWN) }
        WheelKey(Icons.Default.SkipPrevious, "PREV", "Previous", Modifier.align(Alignment.CenterStart).padding(start = 8.dp)) { perform(WheelZone.PREVIOUS) }
        WheelKey(Icons.Default.SkipNext, "NEXT", "Next", Modifier.align(Alignment.CenterEnd).padding(end = 8.dp)) { perform(WheelZone.NEXT) }
        WheelKey(
            if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
            if (state.isPlaying) "PAUSE" else "PLAY",
            if (state.isPlaying) "Pause" else "Play",
            Modifier.align(Alignment.Center)
        ) { perform(WheelZone.CENTER) }
    }
}

/** Icon and printed caption for one wheel region. Touches are handled by the wheel. */
@Composable
private fun WheelKey(
    icon: ImageVector,
    caption: String,
    label: String,
    modifier: Modifier,
    captionFirst: Boolean = false,
    action: () -> Unit
) {
    Column(
        modifier.semantics(mergeDescendants = true) {
            role = Role.Button
            contentDescription = label
            onClick { action(); true }
        },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val text = @Composable { Text(caption, color = Ink.copy(alpha = 0.7f), fontSize = 9.sp, letterSpacing = 1.sp) }
        if (captionFirst) text()
        Icon(icon, contentDescription = null, tint = Ink, modifier = Modifier.size(26.dp))
        if (!captionFirst) text()
    }
}