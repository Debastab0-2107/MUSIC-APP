package com.example.mymusic.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.mymusic.R
import com.example.mymusic.Song
import com.example.mymusic.ui.NowPlayingFace
import com.example.mymusic.ui.RepeatMode

/** The original Cassette and CD faces, with their original layout. */
@Composable
internal fun ClassicPlayer(
    face: NowPlayingFace,
    state: FaceState,
    actions: FaceActions,
    onInfo: () -> Unit,
    onEqualizer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val song = state.song
    val isPlaying = state.isPlaying
    val artModel = state.artModel
    val fallbackRes = state.fallbackRes

    val rotation = remember { Animatable(0f) }
    LaunchedEffect(isPlaying, song?.id, face) {
        if (isPlaying && face == NowPlayingFace.CD) {
            while (true) {
                val start = rotation.value % 360f
                rotation.snapTo(start)
                rotation.animateTo(
                    targetValue = start + 360f,
                    animationSpec = tween(durationMillis = 7000, easing = LinearEasing)
                )
            }
        } else {
            rotation.stop()
        }
    }

    Column(
        modifier.verticalScroll(rememberScrollState()).padding(horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(1.12f), contentAlignment = Alignment.Center) {
            when (face) {
                NowPlayingFace.CASSETTE -> CassetteFace(artModel = artModel, fallbackRes = fallbackRes, isPlaying = isPlaying)
                else -> CdFace(
                    artModel = artModel,
                    fallbackRes = fallbackRes,
                    isPlaying = isPlaying,
                    rotationDegrees = rotation.value,
                    shuffle = state.mode.shuffle,
                    repeatMode = state.mode.repeat,
                    onShuffle = actions.onCycleMode,
                    onRepeat = actions.onCycleMode,
                    onInfo = onInfo,
                    onEqualizer = onEqualizer,
                    onStop = { if (isPlaying) actions.onPlayPause(); actions.onSeek(0L) },
                    onPlayPause = actions.onPlayPause
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Text(
            text = song?.title ?: "No song selected",
            fontSize = 24.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Serif,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = song?.artist ?: "Choose a song from your library",
            fontSize = 14.sp,
            fontFamily = FontFamily.SansSerif,
            color = Color.White.copy(alpha = 0.72f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(4.dp))
        SongProgress(positionMs = state.positionMs, durationMs = state.durationMs, onSeek = actions.onSeek)
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatDuration(state.positionMs), color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
            Text(formatDuration(state.durationMs), color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
        }

        Spacer(Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
            ModeButton(state.mode, Color.White.copy(alpha = 0.45f), Color.White, actions.onCycleMode)
            PlaybackControl(onClick = actions.onPrevious, icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous")
            PlayPauseButton(isPlaying = isPlaying, onToggle = actions.onPlayPause)
            PlaybackControl(onClick = actions.onNext, icon = Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next")
            PlaybackControl(onClick = actions.onToggleFavorite, icon = if (state.favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, contentDescription = "Favorite", tint = if (state.favorite) Color(0xFFFF8FA3) else Color.White)
        }

        Spacer(Modifier.height(4.dp))
        // The same single mode button as above, spelled out.
        Text(
            text = state.mode.label,
            color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp,
            modifier = Modifier.clickable(onClick = actions.onCycleMode).padding(8.dp)
        )
    }
}

/** Places a child at (x, y) with size (w, h), measured in design units of size u. */
private fun Modifier.at(u: Dp, x: Float, y: Float, w: Float, h: Float): Modifier =
    offset(x = u * x, y = u * y).size(width = u * w, height = u * h)

// ---------------------------------------------------------------- Cassette

@Composable
private fun CassetteFace(artModel: Any, fallbackRes: Int, isPlaying: Boolean) {
    val rotation = remember { Animatable(0f) }
    LaunchedEffect(isPlaying) {
        // Cancelled automatically on pause; the reels stay where they stopped.
        if (isPlaying) {
            while (true) {
                val start = rotation.value % 360f
                rotation.snapTo(start)
                rotation.animateTo(start + 360f, tween(2600, easing = LinearEasing))
            }
        }
    }

    // Same proportions as module.png (1714 x 1801), so the fractions below line up with the shell.
    BoxWithConstraints(Modifier.fillMaxHeight().aspectRatio(1714f / 1801f, matchHeightConstraintsFirst = true)) {
        val w = maxWidth
        val h = maxHeight

        // Static album art behind the shell window.
        AsyncImage(
            model = artModel,
            contentDescription = "Album art",
            modifier = Modifier.offset(w * 0.12f, h * 0.125f).size(w * 0.76f, h * 0.57f),
            contentScale = ContentScale.Crop,
            fallback = painterResource(fallbackRes),
            error = painterResource(fallbackRes)
        )

        // Black see-through strip the reels sit on.
        Box(
            Modifier.offset(w * 0.205f, h * 0.43f).size(w * 0.59f, h * 0.20f)
                .clip(RoundedCornerShape(999.dp))
                .background(Color.Black.copy(alpha = 0.55f))
        )

        Image(
            painter = painterResource(R.drawable.module),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.FillBounds
        )

        val reel = w * 0.21f
        val top = h * 0.53f - reel / 2
        Reel(rotation.value, reel, Modifier.offset(w * 0.31f - reel / 2, top))
        Reel(rotation.value, reel, Modifier.offset(w * 0.69f - reel / 2, top))
    }
}

@Composable
private fun Reel(rotation: Float, diameter: Dp, modifier: Modifier) {
    Box(modifier.size(diameter), contentAlignment = Alignment.Center) {
        // Black disc so the pale teeth of roller3 stand out.
        Box(Modifier.size(diameter * 0.80f).clip(CircleShape).background(Color(0xFF0A0A0C)))
        Image(
            painter = painterResource(R.drawable.roller3),
            contentDescription = null,
            modifier = Modifier.fillMaxSize().graphicsLayer { rotationZ = rotation }
        )
        Box(Modifier.size(diameter * 0.22f).clip(CircleShape).background(Color(0xFF96989E)))
    }
}

// ---------------------------------------------------------------- Turntable

@Composable
private fun CdFace(
    artModel: Any,
    fallbackRes: Int,
    isPlaying: Boolean,
    rotationDegrees: Float,
    shuffle: Boolean,
    repeatMode: RepeatMode,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit,
    onInfo: () -> Unit,
    onEqualizer: () -> Unit,
    onStop: () -> Unit,
    onPlayPause: () -> Unit
) {
    // 0 = resting beside the record, 33 = needle on the outer grooves.
    val armAngle by animateFloatAsState(
        targetValue = if (isPlaying) 33f else 0f,
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "tonearm"
    )

    // Design grid: 668 x 486.
    BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(668f / 486f)) {
        val u = maxWidth / 668f

        // Wooden plinth and cream deck.
        Box(
            Modifier.fillMaxSize()
                .shadow(14.dp, RoundedCornerShape(u * 30f))
                .background(
                    Brush.verticalGradient(listOf(Color(0xFFC9964A), Color(0xFF9A6A2A), Color(0xFF6E4718))),
                    RoundedCornerShape(u * 30f)
                )
                .border(u * 3f, Color(0xFFE3BC70), RoundedCornerShape(u * 30f))
        )
        Box(
            Modifier.at(u, 18f, 14f, 632f, 454f)
                .clip(RoundedCornerShape(u * 22f))
                .background(Brush.verticalGradient(listOf(Color(0xFFF4F1EC), Color(0xFFE2DDD6))))
                .border(u * 2f, Color.White.copy(alpha = 0.8f), RoundedCornerShape(u * 22f))
        )

        // Top-left puck.
        Canvas(Modifier.at(u, 51f, 39f, 54f, 54f)) {
            drawCircle(Color(0xFF2B2C2E))
            drawCircle(Color(0xFF55575B), radius = size.width * 0.36f)
            drawCircle(Color(0xFF111214), radius = size.width * 0.12f)
        }

        // Platter recess.
        Box(
            Modifier.at(u, 66f, 35f, 400f, 400f)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(Color(0xFFAFABA5), Color(0xFFF8F6F2))))
        )

        // Spinning record with the album art as its label.
        Box(
            Modifier.at(u, 80f, 49f, 372f, 372f)
                .graphicsLayer { rotationZ = rotationDegrees }
                .clip(CircleShape)
                .background(Color(0xFF0E0E10)),
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                for (i in 0 until 16) {
                    drawCircle(
                        color = Color.White.copy(alpha = if (i % 4 == 0) 0.11f else 0.05f),
                        radius = r * (0.50f + i * 0.031f),
                        style = Stroke(1.dp.toPx())
                    )
                }
            }
            AsyncImage(
                model = artModel,
                contentDescription = "Album art",
                modifier = Modifier.size(u * 172f).clip(CircleShape)
                    .border(u * 4f, Color(0xFFE6C98A), CircleShape),
                contentScale = ContentScale.Crop,
                fallback = painterResource(fallbackRes),
                error = painterResource(fallbackRes)
            )
            Box(Modifier.size(u * 20f).clip(CircleShape).background(Color(0xFFF5F2EC)))
        }

        // Light reflection stays still while the record turns.
        Canvas(Modifier.at(u, 80f, 49f, 372f, 372f)) {
            val shine = Brush.sweepGradient(
                0.00f to Color.Transparent,
                0.12f to Color.White.copy(alpha = 0.10f),
                0.24f to Color.Transparent,
                0.50f to Color.Transparent,
                0.62f to Color.White.copy(alpha = 0.10f),
                0.74f to Color.Transparent,
                1.00f to Color.Transparent
            )
            drawCircle(shine, radius = size.width * 0.36f, style = Stroke(size.width * 0.25f))
        }

        // Power light, bottom left.
        Box(
            Modifier.at(u, 46f, 396f, 48f, 26f)
                .clip(RoundedCornerShape(u * 5f))
                .background(Color(0xFF3A3A3C))
        ) {
            Box(
                Modifier.at(u, 7f, 7f, 34f, 12f)
                    .background(if (isPlaying) Color(0xFFE0A32E) else Color(0xFF6B5324))
            )
        }

        // Pitch slider.
        Box(
            Modifier.at(u, 609f, 198f, 14f, 54f)
                .clip(RoundedCornerShape(u * 6f))
                .background(Color(0xFF6F706F))
        )
        Box(Modifier.at(u, 609f, 200f, 14f, 14f).clip(CircleShape).background(Color(0xFFF0EEEA)))

        // Tonearm: pivot cup, then the S-shaped arm and head rotating around it.
        Canvas(Modifier.fillMaxSize()) {
            val s = size.width / 668f
            fun p(x: Float, y: Float) = Offset(x * s, y * s)
            val pivot = p(551f, 70f)

            drawCircle(Color(0xFFD9D6D0), radius = 44f * s, center = pivot)
            drawCircle(Color(0xFF5E6062), radius = 38f * s, center = pivot)

            rotate(armAngle, pivot) {
                val arm = Path().apply {
                    moveTo(545f * s, 65f * s)
                    cubicTo(575f * s, 118f * s, 590f * s, 160f * s, 586f * s, 205f * s)
                    cubicTo(584f * s, 232f * s, 572f * s, 260f * s, 567f * s, 280f * s)
                }
                drawPath(arm, Color(0xFF8D9095), style = Stroke(15f * s, cap = StrokeCap.Round))
                drawPath(arm, Color(0xFFECEDEF), style = Stroke(9f * s, cap = StrokeCap.Round))
                rotate(14f, p(565f, 290f)) {
                    drawRoundRect(Color(0xFF17181A), p(548f, 270f), Size(34f * s, 40f * s), CornerRadius(5f * s))
                    drawRect(Color(0xFFB9BBC0), p(553f, 310f), Size(24f * s, 12f * s))
                }
            }
            drawCircle(Color(0xFFC9CBCF), radius = 17f * s, center = pivot)
        }

        // Button panel.
        Box(
            Modifier.at(u, 523f, 330f, 112f, 128f)
                .clip(RoundedCornerShape(u * 12f))
                .background(Color(0xFFD8D5CF))
                .border(u * 2f, Color(0xFFB4B0A9), RoundedCornerShape(u * 12f))
        )
        val grey = Color(0xFF9C9B98)
        val dark = Color(0xFF2A2A2C)
        DeckButton(u, 535f, 341f, 37f, 28f, grey, if (shuffle) Color(0xFF8CFF98) else dark,
            Icons.Default.Shuffle, "Shuffle", onShuffle)
        DeckButton(u, 586f, 341f, 37f, 28f, grey,
            if (repeatMode == RepeatMode.OFF) dark else Color(0xFF8CFF98),
            if (repeatMode == RepeatMode.ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
            "Repeat", onRepeat)

        DeckButton(u, 540f, 380f, 30f, 30f, dark, Color.White, Icons.Default.Info, "Song info", onInfo, CircleShape)
        DeckButton(u, 590f, 380f, 30f, 30f, dark, Color.White, Icons.Default.Tune, "Equalizer", onEqualizer, CircleShape)

        DeckButton(u, 535f, 423f, 37f, 24f, Color(0xFFD9454B), Color.White, Icons.Default.Stop, "Stop", onStop)
        DeckButton(u, 586f, 423f, 37f, 24f, Color(0xFF3F97D9), Color.White,
            if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
            if (isPlaying) "Pause" else "Play", onPlayPause)
    }
}

@Composable
private fun DeckButton(
    u: Dp,
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    background: Color,
    tint: Color,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(u * 6f)
) {
    Box(
        Modifier.at(u, x, y, w, h).clip(shape).background(background).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(u * 22f))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SongProgress(positionMs: Long, durationMs: Long, onSeek: (Long) -> Unit) {
    val duration = durationMs.coerceAtLeast(0L)
    var scrubbing by remember { mutableStateOf(false) }
    var scrubPosition by remember { mutableFloatStateOf(0f) }
    val actual = if (duration > 0) (positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f) else 0f
    val sliderValue = if (scrubbing) scrubPosition else actual

    Slider(
        value = sliderValue,
        onValueChange = { scrubbing = true; scrubPosition = it },
        onValueChangeFinished = { scrubbing = false; onSeek((scrubPosition * duration.toFloat()).toLong()) },
        modifier = Modifier.fillMaxWidth(),
        thumb = { Box(modifier = Modifier.size(18.dp).shadow(4.dp, CircleShape).background(Color.White, CircleShape)) },
        track = { sliderState ->
            val fraction = ((sliderState.value - sliderState.valueRange.start) / (sliderState.valueRange.endInclusive - sliderState.valueRange.start).coerceAtLeast(0.0001f)).coerceIn(0f, 1f)
            Canvas(modifier = Modifier.fillMaxWidth().height(5.dp)) {
                drawRoundRect(color = Color.White.copy(alpha = 0.25f), cornerRadius = CornerRadius(50f, 50f))
                drawRoundRect(color = Color.White, size = Size(size.width * fraction, size.height), cornerRadius = CornerRadius(50f, 50f))
            }
        }
    )
}

@Composable
private fun PlaybackControl(onClick: () -> Unit, icon: ImageVector, contentDescription: String?, modifier: Modifier = Modifier, tint: Color = Color.White) {
    IconButton(onClick = onClick, modifier = modifier.size(48.dp)) {
        Icon(imageVector = icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(28.dp))
    }
}

@Composable
private fun PlayPauseButton(isPlaying: Boolean, onToggle: () -> Unit) {
    IconButton(onClick = onToggle, modifier = Modifier.size(72.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f))) {
        Crossfade(targetState = isPlaying, animationSpec = tween(120), label = "playPause") { playing ->
            if (playing) {
                Icon(painter = painterResource(R.drawable.pause), contentDescription = "Pause", modifier = Modifier.size(34.dp), tint = Color.White)
            } else {
                Icon(imageVector = Icons.Default.PlayArrow, contentDescription = "Play", modifier = Modifier.size(38.dp), tint = Color.White)
            }
        }
    }
}