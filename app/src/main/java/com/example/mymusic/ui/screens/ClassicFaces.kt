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
import androidx.compose.foundation.layout.wrapContentHeight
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

/** The original Cassette face, with its original layout. */
@Composable
internal fun ClassicPlayer(
    state: FaceState,
    actions: FaceActions,
    modifier: Modifier = Modifier
) {
    val song = state.song
    val isPlaying = state.isPlaying
    val artModel = state.artModel
    val fallbackRes = state.fallbackRes

    Column(
        modifier.verticalScroll(rememberScrollState()).padding(horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.fillMaxWidth().wrapContentHeight(), contentAlignment = Alignment.Center) {
            CassetteFace(artModel = artModel, fallbackRes = fallbackRes, isPlaying = isPlaying)
        }

        Spacer(Modifier.height(88.dp))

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