package com.example.mymusic.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import android.os.Build
import com.example.mymusic.R
import com.example.mymusic.ui.PlayerViewModel
import kotlin.math.abs

@Composable
fun NowPlayScreen(
    playerViewModel: PlayerViewModel
) {
    val song by playerViewModel.currsong.collectAsState()
    val isPlaying by playerViewModel.isPlaying.collectAsState()
    var sliderPosition by remember { mutableFloatStateOf(0.35f) }

    // Rotation Animatable: spins smoothly while playing, pauses/holds angle when paused.
    val rotation = remember { Animatable(0f) }
    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            // Continue from current angle without resetting.
            while (isPlaying) {
                val start = rotation.value
                rotation.animateTo(
                    targetValue = start + 360f,
                    animationSpec = tween(durationMillis = 7000, easing = LinearEasing)
                )
            }
        } else {
            rotation.stop()
        }
    }

    // Fallback artboards when no embedded album art exists.
    val fallbackArtboards = remember {
        listOf(R.drawable.artboard_1, R.drawable.artboard_2, R.drawable.artboard_3)
    }
    val fallbackRes = remember(song?.id, song?.albumid) {
        val key = song?.albumid ?: song?.id ?: 0L
        val index = (abs(key.toInt()) % fallbackArtboards.size)
        fallbackArtboards[index]
    }

    val artModel: Any = song?.getAlbumArtUri() ?: fallbackRes

    Surface(modifier = Modifier.fillMaxSize(), color = Color.Black) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Blurred album-art background (or blurred artboard fallback).
            // RenderEffect blur is used on Android 12+; on older APIs we fall back to a softer blur radius.
            val bgBlur = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 28.dp else 12.dp
            AsyncImage(
                model = artModel,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(bgBlur)
                    .alpha(0.85f),
                contentScale = ContentScale.Crop,
                fallback = painterResource(fallbackRes),
                error = painterResource(fallbackRes)
            )

            // Dark gradient overlay for contrast/readability.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.25f),
                                Color.Black.copy(alpha = 0.55f),
                                Color.Black.copy(alpha = 0.80f)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 22.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Now Playing",
                    color = Color.White.copy(alpha = 0.75f),
                    fontSize = 13.sp,
                    letterSpacing = 1.2.sp,
                    fontFamily = FontFamily.SansSerif
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Vinyl / record visual with album art in the center.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f),
                    contentAlignment = Alignment.Center
                ) {
                    // Album art disc
                    AsyncImage(
                        model = artModel,
                        contentDescription = "Album art",
                        modifier = Modifier
                            .fillMaxSize(0.72f)
                            .graphicsLayer { rotationZ = rotation.value }
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop,
                        fallback = painterResource(fallbackRes),
                        error = painterResource(fallbackRes)
                    )

                    // Vinyl overlay frame
                    Image(
                        painter = painterResource(R.drawable.module),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Center label
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.9f))
                        )
                    }

                    // Roller accents (spin with the record for a tactile feel)
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 10.dp)
                            .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(28.dp))
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(R.drawable.roller3),
                            contentDescription = null,
                            modifier = Modifier
                                .size(44.dp)
                                .graphicsLayer { rotationZ = rotation.value }
                                .alpha(0.95f)
                        )
                        Spacer(modifier = Modifier.width(36.dp))
                        Image(
                            painter = painterResource(R.drawable.roller3),
                            contentDescription = null,
                            modifier = Modifier
                                .size(44.dp)
                                .graphicsLayer { rotationZ = rotation.value }
                                .alpha(0.95f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(26.dp))

                // Title / artist
                Text(
                    text = song?.title ?: "Unknown Title",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Serif,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = song?.artist ?: "Unknown Artist",
                    fontSize = 14.sp,
                    fontFamily = FontFamily.SansSerif,
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(18.dp))

                SongProgress(
                    value = sliderPosition,
                    onValueChange = { sliderPosition = it }
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "1:24",
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 12.sp
                    )
                    Text(
                        text = "3:58",
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 12.sp
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Controls (play/pause wired; others are visual for Module 1)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    PlaybackControl({}, icon = Icons.Default.Face, "Shuffle")
                    PlaybackControl({}, icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Previous")
                    CrossfadeIcon(
                        isPlaying = isPlaying,
                        onToggle = {
                            if (isPlaying) {
                                playerViewModel.pause()
                            } else {
                                playerViewModel.resume()
                            }
                        },
                    )
                    PlaybackControl({}, icon = Icons.AutoMirrored.Filled.KeyboardArrowRight, "Next")
                    PlaybackControl({}, icon = Icons.Default.FavoriteBorder, "Favorite")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongProgress(value: Float, onValueChange: (Float) -> Unit) {
    Slider(
        value = value,
        onValueChange = onValueChange,
        thumb = {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .shadow(4.dp, shape = CircleShape)
                    .background(Color.White, CircleShape)
            )
        },
        track = {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
            ) {
                val progress = (it.value / it.valueRange.endInclusive).coerceIn(0f, 1f)
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.25f),
                    cornerRadius = CornerRadius(50f, 50f)
                )
                drawRoundRect(
                    color = Color.White,
                    size = Size(size.width * progress, size.height),
                    cornerRadius = CornerRadius(50f, 50f)
                )
            }
        }
    )
}

@Composable
fun PlaybackControl(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier
) {
    IconButton(onClick = onClick, modifier = modifier.size(48.dp)) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(28.dp)
        )
    }
}

@Composable
fun CrossfadeIcon(
    isPlaying: Boolean,
    onToggle: () -> Unit
) {
    IconButton(
        onClick = { onToggle() },
        modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.14f))
    ) {
        Crossfade(
            targetState = isPlaying,
            animationSpec = tween(durationMillis = 120),
            label = "PlayPauseCrossfade"
        ) { playingState ->
            if (playingState) {
                Icon(
                    painter = painterResource(R.drawable.pause),
                    contentDescription = "Pause",
                    modifier = Modifier.size(34.dp),
                    tint = Color.White
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "Play",
                    modifier = Modifier.size(38.dp),
                    tint = Color.White
                )
            }
        }
    }
}

// Preview-only check
@Preview(showBackground = true)
@Composable
fun NowPlayScreenPreview() {
    // This preview uses static content; runtime uses NowPlayScreen(PlayerViewModel).
    Box(Modifier.fillMaxSize().background(Color.Black))
}
