package com.example.mymusic.ui.screens

import android.os.Build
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
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.mymusic.R
import com.example.mymusic.Song
import com.example.mymusic.ui.NowPlayingFace
import com.example.mymusic.ui.PlayerUiState
import com.example.mymusic.ui.RepeatMode
import com.example.mymusic.ui.ArtworkResolver

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayScreen(
    uiState: PlayerUiState,
    onBack: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onSelectFace: (NowPlayingFace) -> Unit,
    onPlayFromQueue: (Int) -> Unit
) {
    val song = uiState.currentSong
    val isPlaying = uiState.isPlaying
    var showQueue by rememberSaveable { mutableStateOf(false) }

    val rotation = remember { Animatable(0f) }
    LaunchedEffect(isPlaying, song?.id, uiState.nowPlayingFace) {
        if (isPlaying && uiState.nowPlayingFace == NowPlayingFace.CD) {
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

    val fallbackRes = ArtworkResolver.fallbackFor(song)
    val artModel: Any = ArtworkResolver.modelFor(song)
    val isFavorite = song?.let { uiState.favoriteIds.contains(it.id) } == true

    Surface(modifier = Modifier.fillMaxSize(), color = Color.Black) {
        Box(modifier = Modifier.fillMaxSize()) {
            val bgBlur = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 28.dp else 12.dp
            AsyncImage(
                model = artModel,
                contentDescription = null,
                modifier = Modifier.fillMaxSize().blur(bgBlur).alpha(0.85f),
                contentScale = ContentScale.Crop,
                fallback = painterResource(fallbackRes),
                error = painterResource(fallbackRes)
            )
            Box(
                modifier = Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.25f),
                            Color.Black.copy(alpha = 0.55f),
                            Color.Black.copy(alpha = 0.82f)
                        )
                    )
                )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Text(
                        text = "Now Playing",
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 13.sp,
                        letterSpacing = 1.2.sp,
                        fontFamily = FontFamily.SansSerif,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showQueue = true }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text("Queue", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
                    }
                }

                Spacer(Modifier.height(6.dp))
                FaceSelector(selected = uiState.nowPlayingFace, onSelect = onSelectFace)
                Spacer(Modifier.height(14.dp))

                Box(modifier = Modifier.fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
                    when (uiState.nowPlayingFace) {
                        NowPlayingFace.CASSETTE -> CassetteFace(artModel = artModel, fallbackRes = fallbackRes, isPlaying = isPlaying)
                        NowPlayingFace.CD -> CdFace(artModel = artModel, fallbackRes = fallbackRes, isPlaying = isPlaying, rotationDegrees = rotation.value)
                    }
                }

                Spacer(Modifier.height(18.dp))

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

                Spacer(Modifier.height(14.dp))
                SongProgress(positionMs = uiState.positionMs, durationMs = uiState.durationMs, onSeek = onSeek)
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(formatDuration(uiState.positionMs), color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                    Text(formatDuration(uiState.durationMs), color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                }

                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                    PlaybackControl(onClick = onToggleShuffle, icon = Icons.Default.Shuffle, contentDescription = "Shuffle", tint = if (uiState.shuffle) Color.White else Color.White.copy(alpha = 0.45f))
                    PlaybackControl(onClick = onPrevious, icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous")
                    PlayPauseButton(isPlaying = isPlaying, onToggle = onPlayPause)
                    PlaybackControl(onClick = onNext, icon = Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next")
                    PlaybackControl(onClick = { song?.let { onToggleFavorite(it.id) } }, icon = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, contentDescription = "Favorite", tint = if (isFavorite) Color(0xFFFF8FA3) else Color.White)
                }

                Spacer(Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    val repeatIcon = if (uiState.repeatMode == RepeatMode.ONE) Icons.Default.RepeatOne else Icons.Default.Repeat
                    val repeatTint = if (uiState.repeatMode == RepeatMode.OFF) Color.White.copy(alpha = 0.4f) else Color.White
                    IconButton(onClick = onCycleRepeat, modifier = Modifier.size(40.dp)) {
                        Icon(repeatIcon, contentDescription = "Repeat", tint = repeatTint, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = when (uiState.repeatMode) { RepeatMode.OFF -> "Repeat off"; RepeatMode.ALL -> "Repeat all"; RepeatMode.ONE -> "Repeat one" },
                        color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp
                    )
                }
            }
        }
    }

    if (showQueue) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(onDismissRequest = { showQueue = false }, sheetState = sheetState, containerColor = Color(0xFF17181C), contentColor = Color.White) {
            QueueSheet(queue = uiState.queue, currentIndex = uiState.currentIndex, isPlaying = uiState.isPlaying, onPlayFromQueue = { index -> onPlayFromQueue(index); showQueue = false })
        }
    }
}

@Composable
private fun FaceSelector(selected: NowPlayingFace, onSelect: (NowPlayingFace) -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(999.dp))
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FaceOption("Cassette", selected == NowPlayingFace.CASSETTE) { onSelect(NowPlayingFace.CASSETTE) }
        Spacer(Modifier.width(4.dp))
        FaceOption("CD", selected == NowPlayingFace.CD) { onSelect(NowPlayingFace.CD) }
    }
}

@Composable
private fun FaceOption(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) Color.White.copy(alpha = 0.16f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = label, color = if (selected) Color.White else Color.White.copy(alpha = 0.62f), fontSize = 12.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
    }
}

@Composable
private fun CassetteFace(artModel: Any, fallbackRes: Int, isPlaying: Boolean) {
    val leftRotation = remember { Animatable(0f) }
    val rightRotation = remember { Animatable(0f) }
    // Only the small orbiting dots/circles animate while playing; they pause in place.
    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            while (true) {
                val l = leftRotation.value % 360f
                leftRotation.snapTo(l)
                leftRotation.animateTo(l + 360f, tween(2200, easing = LinearEasing))
            }
        } else leftRotation.stop()
    }
    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            while (true) {
                val r = rightRotation.value % 360f
                rightRotation.snapTo(r)
                rightRotation.animateTo(r + 360f, tween(2200, easing = LinearEasing))
            }
        } else rightRotation.stop()
    }

    Box(
        modifier = Modifier.fillMaxSize().padding(6.dp),
        contentAlignment = Alignment.Center
    ) {
        // Static album art behind the cassette shell (completely static, no rotation).
        AsyncImage(
            model = artModel,
            contentDescription = "Album art",
            modifier = Modifier.fillMaxSize().padding(18.dp).clip(RoundedCornerShape(14.dp)).alpha(0.92f),
            contentScale = ContentScale.Crop,
            fallback = painterResource(fallbackRes),
            error = painterResource(fallbackRes)
        )
        Box(Modifier.fillMaxSize().padding(18.dp).clip(RoundedCornerShape(14.dp)).background(Color.Black.copy(alpha = 0.18f)))

        // Cassette shell frame (metallic cassette shell preserved).
        Image(painter = painterResource(R.drawable.module), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)

        // Reel window area overlay (centered) with two reels. No outer border box / no extra corner screws outside shell.
        Row(
            modifier = Modifier.align(Alignment.Center).offset(y = (-8).dp).fillMaxWidth(0.62f).aspectRatio(2.4f),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Reel(rotation = leftRotation.value)
            Reel(rotation = rightRotation.value)
        }
    }
}

@Composable
private fun Reel(rotation: Float, size: Dp = 64.dp) {
    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        // Reel/toothed circle stays static; only the small orbiting dot animates.
        Image(
            painter = painterResource(R.drawable.roller3),
            contentDescription = null,
            modifier = Modifier.fillMaxSize().alpha(0.96f)
        )
        Canvas(modifier = Modifier.fillMaxSize().graphicsLayer { rotationZ = rotation }) {
            val r = this.size.minDimension * 0.12f
            drawCircle(color = Color.White.copy(alpha = 0.9f), radius = r, center = Offset(this.size.width * 0.78f, this.size.height * 0.35f))
            drawCircle(color = Color.Black.copy(alpha = 0.35f), radius = r * 0.35f, center = Offset(this.size.width * 0.78f, this.size.height * 0.35f))
        }
        Box(modifier = Modifier.size(size * 0.28f).clip(CircleShape).background(Color(0xFF1A1B1E)).border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape))
    }
}

@Composable
private fun CdFace(artModel: Any, fallbackRes: Int, isPlaying: Boolean, rotationDegrees: Float) {
    val tonearmAngle by animateFloatAsState(
        targetValue = if (isPlaying) 24f else -8f,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "tonearm"
    )

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier.fillMaxSize(0.84f).graphicsLayer { rotationZ = rotationDegrees }.clip(CircleShape)
                .background(Color(0xFF1A1B1F)).border(2.dp, Color.White.copy(alpha = 0.12f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(model = artModel, contentDescription = "Album art", modifier = Modifier.fillMaxSize().clip(CircleShape).alpha(0.96f), contentScale = ContentScale.Crop, fallback = painterResource(fallbackRes), error = painterResource(fallbackRes))
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(brush = Brush.radialGradient(colors = listOf(Color.White.copy(alpha = 0.10f), Color.Transparent), center = Offset(size.width * 0.3f, size.height * 0.3f), radius = size.width * 0.5f))
                drawCircle(color = Color.White.copy(alpha = 0.10f), style = Stroke(width = 1.dp.toPx()), radius = size.minDimension * 0.48f)
                drawCircle(color = Color.White.copy(alpha = 0.08f), style = Stroke(width = 1.dp.toPx()), radius = size.minDimension * 0.34f)
                drawCircle(color = Color.White.copy(alpha = 0.08f), style = Stroke(width = 1.dp.toPx()), radius = size.minDimension * 0.22f)
            }
            Box(modifier = Modifier.size(64.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.25f)).border(1.dp, Color.White.copy(alpha = 0.15f), CircleShape))
            Box(modifier = Modifier.size(22.dp).clip(CircleShape).background(Color(0xFF0D0D0F)).border(2.dp, Color.White.copy(alpha = 0.75f), CircleShape))
        }

        Tonearm(angle = tonearmAngle, modifier = Modifier.align(Alignment.TopEnd).padding(top = 18.dp, end = 6.dp).size(width = 90.dp, height = 220.dp))
    }
}

@Composable
private fun Tonearm(angle: Float, modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.TopCenter) {
        Box(Modifier.size(28.dp).clip(CircleShape).background(Color(0xFFB9BCC3)).border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape))
        Box(
            Modifier.padding(top = 12.dp).size(width = 8.dp, height = 150.dp)
                .graphicsLayer { rotationZ = angle; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0f) }
        ) {
            Box(Modifier.fillMaxSize().clip(RoundedCornerShape(4.dp)).background(Brush.verticalGradient(listOf(Color(0xFFD8DADF), Color(0xFF8A8E96)))))
            Box(Modifier.align(Alignment.BottomCenter).offset(y = 6.dp).size(width = 18.dp, height = 28.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFFBFC3CA)))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongProgress(positionMs: Long, durationMs: Long, onSeek: (Long) -> Unit) {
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
fun PlaybackControl(onClick: () -> Unit, icon: ImageVector, contentDescription: String?, modifier: Modifier = Modifier, tint: Color = Color.White) {
    IconButton(onClick = onClick, modifier = modifier.size(48.dp)) {
        Icon(imageVector = icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(28.dp))
    }
}

@Composable
fun PlayPauseButton(isPlaying: Boolean, onToggle: () -> Unit) {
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

@Composable
private fun QueueSheet(queue: List<Song>, currentIndex: Int, isPlaying: Boolean, onPlayFromQueue: (Int) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp)) {
        Text("Up Next", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
        Text(text = if (queue.isEmpty()) "No tracks in queue" else "${queue.size} tracks", color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp, modifier = Modifier.padding(horizontal = 20.dp))
        Spacer(Modifier.height(8.dp))
        if (queue.isEmpty()) {
            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { Text("Play a song to build your queue.", color = Color.White.copy(alpha = 0.6f)) }
        } else {
            LazyColumn(contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
                itemsIndexed(queue, key = { index, song -> "${song.id}_$index" }) { index, song ->
                    val active = index == currentIndex
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (active) Color.White.copy(alpha = 0.10f) else Color.Transparent).clickable { onPlayFromQueue(index) }.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "${index + 1}", color = Color.White.copy(alpha = 0.45f), fontSize = 12.sp, modifier = Modifier.width(28.dp))
                        AsyncImage(
                            model = ArtworkResolver.modelFor(song),
                            contentDescription = null,
                            modifier = Modifier.size(42.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF2A2B30)),
                            contentScale = ContentScale.Crop,
                            fallback = painterResource(ArtworkResolver.fallbackFor(song)),
                            error = painterResource(ArtworkResolver.fallbackFor(song))
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(song.title, color = if (active) Color.White else Color.White.copy(alpha = 0.92f), maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 14.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal)
                            Text(song.artist.ifBlank { "Unknown Artist" }, color = Color.White.copy(alpha = 0.58f), maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp)
                        }
                        if (active) Text(if (isPlaying) "Playing" else "Paused", color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

