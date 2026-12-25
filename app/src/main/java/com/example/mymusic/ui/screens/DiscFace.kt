package com.example.mymusic.ui.screens

import androidx.compose.ui.text.style.TextAlign
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import com.example.mymusic.Song
import com.example.mymusic.ui.PlaybackMode
import kotlin.math.abs
import kotlin.math.sin

// Everything is drawn on a 488 x 417 grid (plus 6 for the top tab) and scaled to fit.
private const val TOP = 6f
private const val GRID_W = 488f
private const val GRID_H = 423f

private val Lamp = Color(0xFF8FE3B0)
private val Ink = Color(0xFF2B2D31)

// Disc window and disc geometry on the grid.
private const val WIN_X = 67f
private const val WIN_Y = 169f
private const val WIN_W = 359f
private const val WIN_H = 216f
private const val DISC_CX = 245f
private const val DISC_CY = 232f
private const val DISC_R = 168f

private const val IN_Y = 232f      // disc centre while playing (inside the tray)
private const val HALF_Y = 460f    // disc centre while paused: bigger number = disc comes out further

// Where the middle of the player sits, as a share of the space between the header and the song title.
// 0.40 = 40% of the way down. Lower number = player higher up, bigger number = lower down.
private const val PLAYER_CENTER = 0.34f

private fun windowPath() = Path().apply {
    addRoundRect(RoundRect(WIN_X, WIN_Y, WIN_X + WIN_W, WIN_Y + WIN_H, 12f, 12f))
}

@Composable
private fun DvdPlayer(
    songId: Long?,
    artModel: Any,
    fallbackRes: Int,
    isPlaying: Boolean,
    positionMs: Long,
    onPlayPause: () -> Unit,
    onStop: () -> Unit,
    onMenu: () -> Unit,
    onMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "bars")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
        label = "phase"
    )
    val status = if (isPlaying) "PLAY" else "PAUSE"
    val time = formatDuration(positionMs)

    // The disc turns while music plays and stays where it is when paused.
    val spin = rememberSpin(isPlaying, 90f)

    // 0 = inside the player (playing), 0.5 = slid part-way out (paused), 1 = far below, out of sight.
    var discId by remember { mutableStateOf<Long?>(null) }
    var discArt by remember { mutableStateOf<Any>(artModel) }
    var discFallback by remember { mutableStateOf(fallbackRes) }
    val slide = remember { Animatable(1f) }

    LaunchedEffect(songId, isPlaying) {
        if (songId != discId) {
            // The old disc drops away, then the new one is swapped in and rises from the bottom.
            if (discId != null) slide.animateTo(1f, tween(450, easing = FastOutSlowInEasing))
            discArt = artModel
            discFallback = fallbackRes
            discId = songId
        }
        if (songId != null) {
            slide.animateTo(if (isPlaying) 0f else 0.5f, tween(750, easing = FastOutSlowInEasing))
        } else {
            slide.animateTo(1f, tween(450, easing = FastOutSlowInEasing))
        }
    }

    BoxWithConstraints(modifier) {
        // The player sits at the top; the room under it is where the disc comes out.
        val u = minOf(maxWidth / GRID_W, maxHeight / (GRID_H + 250f))
        val pw = u * GRID_W
        val ph = u * GRID_H
        val left = (maxWidth - pw) / 2
        val topPad = (maxHeight * PLAYER_CENTER - ph / 2).coerceAtLeast(0.dp)
        // Disc centre when it is completely below this area.
        val outY = (maxHeight - topPad) / u - TOP + DISC_R + 12f

        // 1. Dark tray behind the disc.
        Canvas(Modifier.offset(left, topPad).size(pw, ph)) { drawWindowBack() }

        // 2. The disc. It is cut off at the bottom of this area, so it comes up from behind
        //    the song title and progress bar, and it goes behind the metal front of the player.
        Box(Modifier.fillMaxSize().clipToBounds()) {
            Box(
                Modifier
                    .offset {
                        val s = slide.value
                        val cy = if (s <= 0.5f) IN_Y + (HALF_Y - IN_Y) * (s / 0.5f)
                        else HALF_Y + (outY - HALF_Y) * ((s - 0.5f) / 0.5f)
                        IntOffset(
                            (left + u * (DISC_CX - DISC_R)).roundToPx(),
                            (topPad + u * (TOP + cy - DISC_R)).roundToPx()
                        )
                    }
                    .requiredSize(u * (DISC_R * 2))
                    .shadow(8.dp, CircleShape)
            ) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationZ = spin.floatValue }
                        .clip(CircleShape)
                        .background(Color(0xFFB9BCC4))
                ) {
                    AsyncImage(
                        model = discArt,
                        contentDescription = "Album art",
                        modifier = Modifier.fillMaxSize().padding(u * 5f).clip(CircleShape),
                        contentScale = ContentScale.Crop,
                        fallback = painterResource(discFallback),
                        error = painterResource(discFallback)
                    )
                    Canvas(Modifier.fillMaxSize()) { drawDiscPrint() }
                }
                // The reflection stays still while the disc turns.
                Canvas(Modifier.fillMaxSize()) { drawDiscShine() }
            }
        }

        // 3. Metal front with the tray opening, drawn over the disc.
        Box(Modifier.offset(left, topPad).size(pw, ph)) {
            Canvas(Modifier.fillMaxSize()) {
                drawDvdBase(isPlaying, status, time, if (isPlaying) phase else -1f)
                drawDvdOverlay()
            }
            Hit(u, 429f, 64f, 36f, 20f, "Stop", onStop)
            Hit(u, 391f, 112f, 34f, 20f, "Play") { if (!isPlaying) onPlayPause() }
            Hit(u, 429f, 112f, 36f, 20f, "Pause") { if (isPlaying) onPlayPause() }
            Hit(u, 24f, 64f, 36f, 20f, "Menu", onMenu)
            Hit(u, 24f, 113f, 36f, 16f, "Playback mode", onMode)
        }
    }
}

/** The whole DVD screen: header, player, title, progress and the transport buttons. */
@Composable
internal fun DiscFace(
    state: FaceState,
    actions: FaceActions,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
            BackArrow(Color.White, actions.onBack)
            Text(
                text = "NOW PLAYING",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 18.sp,
                letterSpacing = 2.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            GearButton(Color.White, actions.onOptions)
        }

        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            DvdPlayer(
                artModel = state.artModel,
                fallbackRes = state.fallbackRes,
                songId = state.song?.id,
                isPlaying = state.isPlaying,
                positionMs = state.positionMs,
                onPlayPause = actions.onPlayPause,
                onStop = {
                    if (state.isPlaying) actions.onPlayPause()
                    actions.onSeek(0L)
                },
                onMenu = actions.onOptions,
                onMode = actions.onCycleMode,
                modifier = Modifier.fillMaxSize()
            )
        }

        MarqueeTitle(
            state.song?.title ?: "No song selected",
            TextStyle(color = Color.White, fontSize = 29.sp, fontWeight = FontWeight.SemiBold)
        )
        Text(
            text = state.song?.artist ?: "Choose a song from your library",
            color = Color.White.copy(alpha = 0.65f),
            fontSize =15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        SeekLine(
            state.positionMs, state.durationMs, Color(0xFF8FEEB4), Color.White.copy(alpha = 0.18f), actions.onSeek,
            sparkling = state.isPlaying
        )
        Row(Modifier.fillMaxWidth()) {
            Text(formatDuration(state.positionMs), color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp, modifier = Modifier.weight(1f))
            Text(formatDuration(state.durationMs), color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
        }

        Row(
            Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 96.dp) /* bigger bottom = title and buttons sit higher */,
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ModeButton(state.mode, Color.White.copy(alpha = 0.6f), Lamp, actions.onCycleMode)
            MetalRound(Icons.Default.SkipPrevious, "Previous", 52, actions.onPrevious)
            MetalRound(
                if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                if (state.isPlaying) "Pause" else "Play",
                66,
                actions.onPlayPause
            )
            MetalRound(Icons.Default.SkipNext, "Next", 52, actions.onNext)
            FavoriteButton(state.favorite, Color.White, actions.onToggleFavorite)
        }
    }
}

@Composable
private fun MetalRound(icon: ImageVector, label: String, size: Int, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .shadow(5.dp, CircleShape)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(Color(0xFFD5D7DA), Color(0xFF777A80))))
            .padding(2.dp)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(Color(0xFFB8BBC0), Color(0xFF55585E))))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = label, tint = Color(0xFF17181B), modifier = Modifier.size((size / 2).dp))
    }
}

@Composable
private fun Hit(u: Dp, x: Float, y: Float, w: Float, h: Float, label: String, onClick: () -> Unit) {
    val pad = 3f
    Box(
        Modifier.offset(u * (x - pad), u * (y - pad + TOP))
            .size(u * (w + pad * 2), u * (h + pad * 2))
            .clip(RoundedCornerShape(u * 4f))
            .clickable(onClickLabel = label, onClick = onClick)
    )
}

// ------------------------------------------------------------------ drawing

private fun DrawScope.drawDvdBase(playing: Boolean, status: String, time: String, phase: Float) {
    scale(size.width / GRID_W, Offset.Zero) {
        translate(0f, TOP) {
            // Brushed-metal body, with the tray opening cut out so the disc shows through.
            val body = Path().also {
                it.op(
                    Path().apply { addRoundRect(RoundRect(0f, 0f, 488f, 417f, 18f, 18f)) },
                    windowPath(),
                    PathOperation.Difference
                )
            }
            drawPath(
                body,
                Brush.verticalGradient(
                    listOf(Color(0xFFD2D4D8), Color(0xFF9DA1A8), Color(0xFFC0C3C8), Color(0xFF8E9299)),
                    0f, 417f
                )
            )
            clipPath(body) {
                for (i in 0 until 60) {
                    val y = 4f + i * 6.8f
                    drawLine(
                        if (i % 2 == 0) Color.White.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.035f),
                        Offset(6f, y), Offset(482f, y), 1f
                    )
                }
            }
            drawRoundRect(Color(0xFF4A4D53), Offset.Zero, Size(488f, 417f), CornerRadius(18f), style = Stroke(2.5f))
            drawRoundRect(Color.White.copy(alpha = 0.55f), Offset(2f, 2f), Size(484f, 413f), CornerRadius(16f), style = Stroke(1.2f))

            // Split between the control panel and the tray.
            drawLine(Color(0xFF5A5D63), Offset(0f, 150f), Offset(488f, 150f), 2f)
            drawLine(Color.White.copy(alpha = 0.6f), Offset(0f, 152f), Offset(488f, 152f), 1.2f)

            // Top "DVD" tab and bottom tab.
            drawRoundRect(
                Brush.verticalGradient(listOf(Color(0xFFE6E8EB), Color(0xFF9A9EA5)), -5f, 23f),
                Offset(122f, -5f), Size(245f, 28f), CornerRadius(6f)
            )
            drawRoundRect(Color(0xFF4F5258), Offset(122f, -5f), Size(245f, 28f), CornerRadius(6f), style = Stroke(1f))
            dvdText("DVD", 244.5f, 15f, 16f, Ink)
            drawRoundRect(
                Brush.verticalGradient(listOf(Color(0xFFD9DBDF), Color(0xFF8E9299)), 404f, 418f),
                Offset(172f, 404f), Size(145f, 14f), CornerRadius(5f)
            )

            // LCD.
            drawRoundRect(Color(0xFF0B0C0E), Offset(78f, 45f), Size(262f, 97f), CornerRadius(10f))
            drawRoundRect(Color(0xFF4A4D53), Offset(80f, 47f), Size(258f, 93f), CornerRadius(8f), style = Stroke(1.5f))
            drawRoundRect(
                Brush.verticalGradient(listOf(Color(0xFF0C2218), Color(0xFF031007)), 52f, 135f),
                Offset(86f, 52f), Size(246f, 83f), CornerRadius(5f)
            )
            dvdText(status, 98f, 92f, 30f, Lamp, Paint.Align.LEFT)
            dvdText(time, 98f, 128f, 30f, Lamp.copy(alpha = 0.9f), Paint.Align.LEFT)
            dvdText("DOLBY", 256f, 66f, 8f, Lamp.copy(alpha = 0.75f))
            dvdText("DIGITAL", 256f, 75f, 6f, Lamp.copy(alpha = 0.6f))
            dvdText("DVD", 312f, 71f, 13f, Lamp.copy(alpha = 0.8f), italic = true)
            dvdText("VIDEO", 312f, 79f, 5.5f, Lamp.copy(alpha = 0.6f))
            for (i in 0 until 12) {
                val h = if (phase < 0f) 4f + ((i * 5) % 4) * 2f
                else 4f + 22f * abs(sin(phase * 6.2832f + i * 1.7f))
                val x = 232f + i * 7.4f
                drawRect(Lamp, Offset(x, 132f - h), Size(5.2f, h))
                drawRect(Color(0xFFD6FFE4), Offset(x, 132f - h), Size(5.2f, 2f))
            }

            // Speaker grille and power light.
            for (i in 0 until 12) {
                val y = 63f + i * 4.2f
                drawLine(Color.Black.copy(alpha = 0.7f), Offset(354f, y), Offset(375f, y), 1.8f)
            }
            if (playing) drawCircle(Lamp.copy(alpha = 0.35f), 9f, Offset(365f, 125f))
            drawCircle(if (playing) Color(0xFF6BF59A) else Color(0xFF24503A), 4.5f, Offset(365f, 125f))
            drawCircle(Color.White.copy(alpha = 0.5f), 1.4f, Offset(363.8f, 123.8f))

            // Right-hand buttons.
            dvdText("STOP", 446f, 56f, 7f, Ink)
            dvdText("PLAY", 408f, 103f, 7f, Ink)
            dvdText("PAUSE", 447f, 103f, 7f, Ink)
            ledDash(Color(0xFFD9473F), 408f, 59f)
            metalButton(391f, 64f, 34f, 20f)
            metalButton(429f, 64f, 36f, 20f)
            drawRect(Ink, Offset(443f, 70f), Size(8f, 8f))
            metalButton(391f, 112f, 34f, 20f)
            metalButton(429f, 112f, 36f, 20f)
            Path().apply {
                moveTo(405f, 117f); lineTo(413f, 122f); lineTo(405f, 127f); close()
            }.let { drawPath(it, Ink) }
            drawRect(Ink, Offset(443f, 117f), Size(3f, 10f))
            drawRect(Ink, Offset(449f, 117f), Size(3f, 10f))

            // Left-hand buttons: song info and equalizer.
            dvdText("MENU", 42f, 56f, 7f, Ink)
            metalButton(24f, 64f, 36f, 20f)
            Path().apply {
                moveTo(36f, 75f); lineTo(48f, 75f); lineTo(42f, 68f); close()
            }.let { drawPath(it, Ink) }
            drawRect(Ink, Offset(36f, 77f), Size(12f, 3f))
            dvdText("MODE", 42f, 106f, 7f, Ink)
            metalButton(24f, 113f, 36f, 16f)
            for (k in -1..1) {
                drawLine(Ink, Offset(42f + k * 6f, 117f), Offset(42f + k * 6f, 126f), 1.4f)
                drawCircle(Ink, 2f, Offset(42f + k * 6f, 121f + k * 2f))
            }

            // Left knob.
            val knob = Offset(35f, 192f)
            drawCircle(Color.Black.copy(alpha = 0.45f), 21f, knob + Offset(0f, 2f))
            drawCircle(
                Brush.linearGradient(listOf(Color(0xFFE9EAEC), Color(0xFF6E7279)), knob - Offset(18f, 18f), knob + Offset(18f, 18f)),
                19f, knob
            )
            drawCircle(Color(0xFF3A3C41), 11f, knob)
            drawCircle(Color(0xFFBFC1C5), 4.5f, knob)

            // Headphone socket.
            val ph = Offset(35f, 331f)
            drawArc(Ink, 180f, 180f, false, Offset(ph.x - 8f, ph.y - 9f), Size(16f, 16f), style = Stroke(2.2f, cap = StrokeCap.Round))
            drawRoundRect(Ink, Offset(ph.x - 10f, ph.y - 1.5f), Size(4f, 8f), CornerRadius(1.5f))
            drawRoundRect(Ink, Offset(ph.x + 6f, ph.y - 1.5f), Size(4f, 8f), CornerRadius(1.5f))
            drawCircle(Color(0xFF1C1D20), 9f, Offset(35f, 357f))
            drawCircle(Color(0xFFB8963F), 7f, Offset(35f, 357f), style = Stroke(2f))
            drawCircle(Color.Black, 4f, Offset(35f, 357f))

            // Slider on the right.
            drawRoundRect(Color(0xFF1B1D21), Offset(450f, 183f), Size(6f, 187f), CornerRadius(3f))
            drawRoundRect(Color.White.copy(alpha = 0.35f), Offset(456.5f, 183f), Size(1.2f, 187f), CornerRadius(1f))
            drawRoundRect(
                Brush.verticalGradient(listOf(Color(0xFFE6E8EB), Color(0xFF8A8E95)), 269f, 283f),
                Offset(442f, 269f), Size(24f, 14f), CornerRadius(3f)
            )
            drawLine(Ink, Offset(444f, 276f), Offset(464f, 276f), 1.4f)

            // Screws.
            listOf(
                22f to 23f, 467f to 23f, 22f to 394f, 467f to 394f, 23f to 259f, 465f to 259f
            ).forEachIndexed { i, (x, y) -> dvdScrew(Offset(x, y), 5.5f, i * 37f) }
        }
    }
}

private fun DrawScope.drawWindowBack() {
    scale(size.width / GRID_W, Offset.Zero) {
        translate(0f, TOP) {
            drawPath(
                windowPath(),
                Brush.verticalGradient(listOf(Color(0xFF2C2F34), Color(0xFF0B0C0E)), WIN_Y, WIN_Y + WIN_H)
            )
        }
    }
}

private fun DrawScope.drawDiscShine() {
    val r = size.minDimension / 2f
    drawCircle(
        Brush.sweepGradient(
            0.00f to Color.Transparent,
            0.10f to Color.White.copy(alpha = 0.20f),
            0.20f to Color.Transparent,
            0.45f to Color.Transparent,
            0.52f to Color(0x2680E0FF),
            0.60f to Color.White.copy(alpha = 0.16f),
            0.70f to Color.Transparent,
            1.00f to Color.Transparent
        ),
        r
    )
}

private fun DrawScope.drawDvdOverlay() {
    scale(size.width / GRID_W, Offset.Zero) {
        translate(0f, TOP) {
            val window = Path().apply {
                addRoundRect(RoundRect(WIN_X, WIN_Y, WIN_X + WIN_W, WIN_Y + WIN_H, 12f, 12f))
            }
            clipPath(window) {
                // Shadow under the top lip of the window.
                drawRect(
                    Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.6f), Color.Transparent), WIN_Y, WIN_Y + 46f),
                    Offset(WIN_X, WIN_Y), Size(WIN_W, 46f)
                )
                // Glass.
                Path().apply {
                    moveTo(WIN_X, WIN_Y); lineTo(250f, WIN_Y); lineTo(130f, WIN_Y + WIN_H); lineTo(WIN_X, WIN_Y + WIN_H); close()
                }.let { drawPath(it, Color.White.copy(alpha = 0.05f)) }
                // Corner bolts.
                drawCircle(Color(0xFF15161A), 4.5f, Offset(80f, 372f))
                drawCircle(Color(0xFF15161A), 4.5f, Offset(413f, 372f))
            }
            drawRoundRect(Color(0xFF1B1D21), Offset(WIN_X - 2f, WIN_Y - 2f), Size(WIN_W + 4f, WIN_H + 4f), CornerRadius(14f), style = Stroke(5f))
            drawRoundRect(Color(0xFFD5D8DD).copy(alpha = 0.75f), Offset(WIN_X - 4.5f, WIN_Y - 4.5f), Size(WIN_W + 9f, WIN_H + 9f), CornerRadius(16f), style = Stroke(1.4f))
        }
    }
}

private fun DrawScope.drawDiscPrint() {
    val r = size.minDimension / 2f
    val c = center
    drawCircle(Color(0xFFE7E9EE), r - 1f, c, style = Stroke(r * 0.025f))
    for (i in 1..9) {
        drawCircle(Color.White.copy(alpha = 0.08f + (i % 2) * 0.03f), r * (0.30f + i * 0.07f), c, style = Stroke(r * 0.004f))
    }
    // Clear ring and silver hub.
    drawCircle(Color.White.copy(alpha = 0.16f), r * 0.30f, c)
    drawCircle(Color(0xFFBFC4CC), r * 0.20f, c)
    drawCircle(Color.White.copy(alpha = 0.85f), r * 0.20f, c, style = Stroke(r * 0.012f))
    drawCircle(Color(0xFF777D86), r * 0.13f, c, style = Stroke(r * 0.02f))
    drawCircle(Color(0xFF101114), r * 0.06f, c)
    drawCircle(Color.White.copy(alpha = 0.5f), r * 0.03f, c)
    // Small mark so the spin is visible.
    drawRoundRect(Color.White.copy(alpha = 0.85f), Offset(c.x + r * 0.50f, c.y - r * 0.04f), Size(r * 0.22f, r * 0.08f), CornerRadius(r * 0.02f))
}

private fun DrawScope.metalButton(x: Float, y: Float, w: Float, h: Float) {
    drawRoundRect(Color.Black.copy(alpha = 0.35f), Offset(x, y + 1.5f), Size(w, h), CornerRadius(3f))
    drawRoundRect(
        Brush.verticalGradient(listOf(Color(0xFFE3E4E6), Color(0xFF9A9EA4)), y, y + h),
        Offset(x, y), Size(w, h), CornerRadius(3f)
    )
    drawRoundRect(Color(0xFF4F5258), Offset(x, y), Size(w, h), CornerRadius(3f), style = Stroke(1f))
}

private fun DrawScope.ledDash(color: Color, cx: Float, cy: Float) {
    drawRoundRect(color, Offset(cx - 5f, cy - 1.5f), Size(10f, 3f), CornerRadius(1.5f))
}

private fun DrawScope.dvdScrew(at: Offset, r: Float, degrees: Float) {
    drawCircle(Color.Black.copy(alpha = 0.4f), r * 1.15f, at)
    drawCircle(
        Brush.linearGradient(listOf(Color(0xFFEDEEF0), Color(0xFF55585E)), at - Offset(r, r), at + Offset(r, r)),
        r, at
    )
    rotate(degrees, at) {
        drawLine(Color(0xFF222326), at - Offset(r * 0.65f, 0f), at + Offset(r * 0.65f, 0f), r * 0.3f)
    }
}

private fun DrawScope.dvdText(
    text: String,
    x: Float,
    y: Float,
    px: Float,
    color: Color,
    align: Paint.Align = Paint.Align.CENTER,
    italic: Boolean = false
) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color.toArgb()
        textSize = px
        textAlign = align
        typeface = Typeface.create(Typeface.MONOSPACE, if (italic) Typeface.BOLD_ITALIC else Typeface.BOLD)
    }
    drawIntoCanvas { it.nativeCanvas.drawText(text, x, y, paint) }
}

@Preview(
    name = "DVD Player Preview",
    showBackground = true,
    backgroundColor = 0xFF17181C,
    showSystemUi = true,
    device = "spec:width=393dp,height=852dp,dpi=440"
)
@Composable
private fun DiscFacePreview() {
    val previewState = FaceState(
        song = Song(
            id = 1L,
            title = "Midnight City",
            artist = "M83",
            albumid = 1L,
            durationMs = 240000L,
            albumName = "Hurry Up, We're Dreaming",
            dateAddedSec = 1735000000L
        ),
        artModel = "",
        fallbackRes = android.R.drawable.ic_media_play,
        isPlaying = true,
        positionMs = 65000L,
        durationMs = 240000L,
        favorite = true,
        mode = PlaybackMode.NORMAL
    )

    val previewActions = FaceActions(
        onBack = {},
        onCycleMode = {},
        onToggleFavorite = {},
        onOptions = {},
        onPrevious = {},
        onNext = {},
        onPlayPause = {},
        onSeek = {}
    )

    DiscFace(
        state = previewState,
        actions = previewActions
    )
}