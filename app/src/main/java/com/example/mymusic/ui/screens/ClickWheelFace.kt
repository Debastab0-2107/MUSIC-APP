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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.drawscope.Stroke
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
private val ScreenInk = Color(0xFF15181E)
private const val HUB = 0.38f

@Composable
internal fun ClickWheelFace(state: FaceState, actions: FaceActions, modifier: Modifier = Modifier) {
    val scrubber = rememberScrubber(state.song?.id, state.positionMs, state.durationMs, actions.onSeek)
    val body = RoundedCornerShape(38.dp)

    // No backdrop of its own: the ambient album art shows around the device.
    Column(
        modifier
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        // Hold switch and headphone socket on the top edge.
        Row(Modifier.fillMaxWidth().padding(horizontal = 46.dp).height(7.dp), verticalAlignment = Alignment.Bottom) {
            Box(
                Modifier.size(width = 40.dp, height = 7.dp)
                    .background(Brush.verticalGradient(listOf(Color(0xFFE3E6EB), Color(0xFF6C717C))), RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
            ) {
                Box(Modifier.padding(start = 5.dp, top = 2.dp).size(width = 14.dp, height = 5.dp).background(Color(0xFFD9772B)))
            }
            Spacer(Modifier.weight(1f))
            Box(
                Modifier.size(width = 22.dp, height = 5.dp)
                    .background(Brush.verticalGradient(listOf(Color(0xFFB9BEC8), Color(0xFF4D525C))), RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
            )
        }
        Box(
            Modifier.weight(1f).fillMaxWidth()
                .shadow(24.dp, body)
                .clip(body)
                // Polished steel edge around the anodised front.
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFFF4F6F9), Color(0xFF8B919D), Color(0xFFE8EBF0), Color(0xFF555B66), Color(0xFFCDD2DA))
                    )
                )
                .padding(4.dp)
                .clip(RoundedCornerShape(34.dp))
                .brushedMetal(listOf(Color(0xFF4A5261), Color(0xFF2B313C), Color(0xFF343B48), Color(0xFF1B1F27)))
                .drawWithContent {
                    drawContent()
                    // Fine brush marks, a glossy top and a machined inner bevel.
                    var line = 0f
                    var n = 0
                    while (line < size.height) {
                        drawLine(Color.White.copy(alpha = 0.012f + (n % 5) * 0.006f), Offset(0f, line), Offset(size.width, line), 1f)
                        line += 3f
                        n++
                    }
                    drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.12f), Color.Transparent), 0f, size.height * 0.18f))
                    val inset = 3.dp.toPx()
                    drawRoundRect(
                        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.35f), Color.Black.copy(alpha = 0.6f))),
                        Offset(inset, inset), Size(size.width - inset * 2, size.height - inset * 2),
                        androidx.compose.ui.geometry.CornerRadius(31.dp.toPx()), style = Stroke(1.5.dp.toPx())
                    )
                    // One long reflection down the left side.
                    drawRect(
                        Brush.horizontalGradient(
                            0.00f to Color.White.copy(alpha = 0.14f),
                            0.06f to Color.White.copy(alpha = 0.02f),
                            0.90f to Color.Transparent,
                            1.00f to Color.Black.copy(alpha = 0.25f)
                        )
                    )
                }
        ) {
            Column(
                Modifier.fillMaxSize().padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically) {
                    BackArrow(Ink, actions.onBack)
                    Spacer(Modifier.weight(1f))
                    Spacer(Modifier.size(40.dp))
                }
                Screen(state, scrubber, actions.onSeek, Modifier.weight(0.92f).fillMaxWidth())
                // Settings: top-right corner, just below the screen.
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.End) {
                    RoundSocket(Modifier) { GearButton(Ink.copy(alpha = 0.85f), actions.onOptions) }
                }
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
                Spacer(Modifier.height(8.dp))
            }
        }
        // Connector port on the bottom edge.
        Canvas(Modifier.align(Alignment.CenterHorizontally).size(width = 84.dp, height = 7.dp)) {
            val round = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx())
            drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF6C717C), Color(0xFFD9DDE3))), cornerRadius = round)
            drawRect(Color(0xFF08090B), Offset(6.dp.toPx(), 1.dp.toPx()), Size(size.width - 12.dp.toPx(), 4.dp.toPx()))
            for (pin in 0 until 22) {
                drawRect(Color(0xFFC9A45C), Offset(9.dp.toPx() + pin * 3.dp.toPx(), 3.dp.toPx()), Size(1.dp.toPx(), 2.dp.toPx()))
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

/** A backlit colour LCD behind glass, laid out like the classic player's "Now Playing". */
@Composable
private fun Screen(state: FaceState, scrubber: Scrubber, onSeek: (Long) -> Unit, modifier: Modifier) {
    val battery = rememberBatteryPercent()
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF050506))
            .border(1.dp, Brush.verticalGradient(listOf(Color.Black, Color(0xFF7D8492))), RoundedCornerShape(12.dp))
            .padding(7.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFFFDFEFF), Color(0xFFE4E9F0))))
            .drawWithContent {
                drawContent()
                // LCD pixel rows and the shadow of the recessed glass.
                var row = 0f
                while (row < size.height) {
                    drawLine(Color.Black.copy(alpha = 0.035f), Offset(0f, row), Offset(size.width, row), 1f)
                    row += 2.dp.toPx()
                }
                drawRect(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.22f), Color.Transparent), 0f, 8.dp.toPx()))
                // Glass glare: a hard diagonal band, as on a real cover.
                val glare = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(size.width * 0.55f, 0f)
                    lineTo(0f, size.height * 0.62f)
                    close()
                }
                drawPath(glare, Color.White.copy(alpha = 0.16f))
            }
    ) {
        // Title bar.
        Row(
            Modifier.fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color(0xFFE9EDF2), Color(0xFFA9B3C2))))
                .padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                if (state.isPlaying) Icons.Default.PlayArrow else Icons.Default.Pause,
                contentDescription = null, tint = Color(0xFF1E63C8), modifier = Modifier.size(15.dp)
            )
            Text(
                "Now Playing", color = ScreenInk, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center, modifier = Modifier.weight(1f)
            )
            Battery(battery)
        }

        Box(Modifier.weight(1f).fillMaxWidth().padding(10.dp), contentAlignment = Alignment.Center) {
            AsyncImage(
                model = state.artModel,
                contentDescription = "Album art",
                modifier = Modifier.aspectRatio(1f).shadow(8.dp).clip(RoundedCornerShape(2.dp)),
                contentScale = ContentScale.Crop,
                fallback = painterResource(state.fallbackRes),
                error = painterResource(state.fallbackRes)
            )
        }

        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            MarqueeTitle(
                state.song?.title ?: "No song selected",
                TextStyle(color = ScreenInk, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            )
            Text(
                state.song?.artist ?: "Choose a song from your library",
                color = ScreenInk.copy(alpha = 0.65f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            SeekLine(scrubber.shownMs, state.durationMs, Color(0xFF2E86E6), Color(0xFFBAC2CE), onSeek)
            Row(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                Text(formatDuration(scrubber.shownMs), color = ScreenInk.copy(alpha = 0.75f), fontSize = 11.sp, modifier = Modifier.weight(1f))
                Text("-" + formatDuration(state.durationMs - scrubber.shownMs), color = ScreenInk.copy(alpha = 0.75f), fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun Battery(percent: Int) {
    Canvas(
        Modifier.size(width = 24.dp, height = 11.dp).semantics { contentDescription = "Battery $percent percent" }
    ) {
        val w = size.width - 2.dp.toPx()
        drawRect(Color.White, size = Size(w, size.height))
        drawRect(
            Brush.verticalGradient(listOf(Color(0xFF9BE36B), Color(0xFF3E9B2F))),
            size = Size(w * (percent.coerceIn(0, 100) / 100f), size.height)
        )
        drawRect(Color(0xFF4A515E), size = Size(w, size.height), style = Stroke(1.dp.toPx()))
        drawRect(Color(0xFF4A515E), Offset(w, size.height * 0.3f), Size(2.dp.toPx(), size.height * 0.4f))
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
            // Circular-brushed metal: faint spokes of light and shade.
            for (k in 0 until 180) {
                val a = Math.toRadians((k * 2).toDouble())
                val dir = Offset(kotlin.math.cos(a).toFloat(), kotlin.math.sin(a).toFloat())
                drawLine(
                    (if (k % 3 == 0) Color.White else Color.Black).copy(alpha = 0.06f),
                    center + dir * (r * (HUB + 0.07f)), center + dir * (r - 6.dp.toPx()), 1f
                )
            }
            val gloss = r - 9.dp.toPx()
            drawArc(
                Color.White.copy(alpha = 0.16f), 200f, 110f, useCenter = false,
                topLeft = center - Offset(gloss, gloss), size = Size(gloss * 2, gloss * 2),
                style = Stroke(3.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
            )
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
            // Dished centre: shaded at the top, lit at the bottom.
            drawCircle(
                Brush.verticalGradient(
                    listOf(Color.Black.copy(alpha = 0.45f), Color.Transparent, Color.White.copy(alpha = 0.16f)),
                    center.y - r * HUB * 0.82f, center.y + r * HUB * 0.82f
                ),
                r * HUB * 0.82f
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