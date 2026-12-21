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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate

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
    onPlayFromQueue: (Int) -> Unit,
    onSetEqEnabled: (Boolean) -> Unit = {},
    onSetEqPreset: (Int) -> Unit = {},
    onSetEqBand: (Int, Int) -> Unit = { _, _ -> },
    onSetBassBoost: (Int) -> Unit = {},
    onSetReverb: (Int) -> Unit = {},
    onStartSleepTimer: (Int) -> Unit = {},
    onStartSleepEndOfSong: () -> Unit = {},
    onCancelSleepTimer: () -> Unit = {},
    onSaveTagEdit: (Long, String, String, String) -> Unit = { _, _, _, _ -> },
    onSetThemeMode: (com.example.mymusic.ui.ThemeMode) -> Unit = {},
    onSetSkin: (com.example.mymusic.ui.PlayerSkin) -> Unit = {},
    onCreatePlaylistWithSong: (String, Long) -> Unit = { _, _ -> },
    onAddToPlaylist: (Long, Long) -> Unit = { _, _ -> },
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
    var showEq by rememberSaveable { mutableStateOf(false) }
    var showSleep by rememberSaveable { mutableStateOf(false) }
    var showTheme by rememberSaveable { mutableStateOf(false) }
    var showTagEdit by rememberSaveable { mutableStateOf(false) }
    var showMore by rememberSaveable { mutableStateOf(false) }
    var showPlaylistPicker by rememberSaveable { mutableStateOf(false) }
    var showCreatePlaylistForCurrent by rememberSaveable { mutableStateOf(false) }
    var newPlaylistName by rememberSaveable { mutableStateOf("") }

    Surface(modifier = Modifier.fillMaxSize(), color = Color.Black) {
        Box(modifier = Modifier.fillMaxSize()) {
            val bgBlur = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 28.dp else 12.dp
            when (uiState.skin) {
                com.example.mymusic.ui.PlayerSkin.AMBIENT -> {
                    AsyncImage(
                        model = artModel,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize().blur(bgBlur).alpha(0.85f),
                        contentScale = ContentScale.Crop,
                        fallback = painterResource(fallbackRes),
                        error = painterResource(fallbackRes)
                    )
                    Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.25f), Color.Black.copy(alpha = 0.55f), Color.Black.copy(alpha = 0.82f)))))
                }
                com.example.mymusic.ui.PlayerSkin.MIDNIGHT -> {
                    Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF10131A), Color(0xFF090A0F), Color(0xFF050608)))))
                }
                com.example.mymusic.ui.PlayerSkin.SUNSET -> {
                    Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF3A1C2A), Color(0xFF1A1218), Color(0xFF0C0A0C)))))
                }
                com.example.mymusic.ui.PlayerSkin.OCEAN -> {
                    Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF102535), Color(0xFF0B161D), Color(0xFF060B10)))))
                }
            }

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
                    IconButton(onClick = { showMore = true }, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Default.MoreVert, contentDescription = "More options", tint = Color.White)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    val sleepLabel = uiState.sleepTimerLabel
                    if (sleepLabel != null) {
                        Text("Sleep: $sleepLabel", color = Color(0xFFFFD59A), fontSize = 11.sp, modifier = Modifier.padding(end = 10.dp))
                    }
                    Box(modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { showQueue = true }.padding(horizontal = 10.dp, vertical = 8.dp)) {
                        Text("Queue", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
                    }
                }

                Spacer(Modifier.height(6.dp))
                FaceSelector(selected = uiState.nowPlayingFace, onSelect = onSelectFace)
                Spacer(Modifier.height(14.dp))

                Box(modifier = Modifier.fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
                    when (uiState.nowPlayingFace) {
                        NowPlayingFace.CASSETTE -> CassetteFace(artModel = artModel, fallbackRes = fallbackRes, isPlaying = isPlaying)
                        NowPlayingFace.CD -> CdFace(
                            artModel = artModel,
                            fallbackRes = fallbackRes,
                            isPlaying = isPlaying,
                            rotationDegrees = rotation.value,
                            shuffle = uiState.shuffle,
                            repeatMode = uiState.repeatMode,
                            onShuffle = onToggleShuffle,
                            onRepeat = onCycleRepeat,
                            onInfo = { if (song != null) showTagEdit = true },
                            onEqualizer = { showEq = true },
                            onStop = { if (isPlaying) onPlayPause(); onSeek(0L) },
                            onPlayPause = onPlayPause
                        )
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

    if (showMore) {
        AlertDialog(
            onDismissRequest = { showMore = false },
            containerColor = Color(0xFF1D1F24),
            title = { Text("Options", color = Color.White) },
            text = {
                Column {
                    DialogAction("Edit song info / tags") { showMore = false; showTagEdit = true }
                    DialogAction("Equalizer & sound") { showMore = false; showEq = true }
                    DialogAction("Sleep timer") { showMore = false; showSleep = true }
                    DialogAction("Theme & skin") { showMore = false; showTheme = true }
                    if (song != null) {
                        DialogAction("Add to playlist") { showMore = false; showPlaylistPicker = true }
                        DialogAction("Create playlist with this song") { showMore = false; showCreatePlaylistForCurrent = true; newPlaylistName = "" }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showMore = false }) { Text("Close") } }
        )
    }

    if (showTagEdit && song != null) {
        var t by remember(song.id) { mutableStateOf(song.title) }
        var a by remember(song.id) { mutableStateOf(song.artist) }
        var al by remember(song.id) { mutableStateOf(song.albumName) }
        AlertDialog(
            onDismissRequest = { showTagEdit = false },
            containerColor = Color(0xFF1D1F24),
            title = { Text("Edit song info", color = Color.White) },
            text = {
                Column {
                    AsyncImage(model = artModel, contentDescription = "Cover", modifier = Modifier.size(96.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF2A2B30)).align(Alignment.CenterHorizontally), contentScale = ContentScale.Crop, fallback = painterResource(fallbackRes), error = painterResource(fallbackRes))
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(value = t, onValueChange = { t = it }, label = { Text("Title") }, singleLine = true, colors = dialogFieldColors())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = a, onValueChange = { a = it }, label = { Text("Artist") }, singleLine = true, colors = dialogFieldColors())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = al, onValueChange = { al = it }, label = { Text("Album") }, singleLine = true, colors = dialogFieldColors())
                    Spacer(Modifier.height(8.dp))
                    Text("Saved as a local app override (does not rewrite file tags).", color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp)
                }
            },
            confirmButton = { TextButton(onClick = { onSaveTagEdit(song.id, t, a, al); showTagEdit = false }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { showTagEdit = false }) { Text("Cancel") } }
        )
    }

    if (showSleep) {
        AlertDialog(
            onDismissRequest = { showSleep = false },
            containerColor = Color(0xFF1D1F24),
            title = { IconTitle(Icons.Default.Timer, "Sleep timer") },
            text = {
                Column {
                    Text("Pause playback automatically.", color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
                    Spacer(Modifier.height(10.dp))
                    listOf(15, 30, 45, 60).forEach { mins ->
                        DialogAction("$mins minutes") { onStartSleepTimer(mins); showSleep = false }
                    }
                    DialogAction("End of current song") { onStartSleepEndOfSong(); showSleep = false }
                    if (uiState.sleepTimerLabel != null) {
                        Spacer(Modifier.height(8.dp))
                        DialogAction("Cancel timer (${uiState.sleepTimerLabel ?: ""})") { onCancelSleepTimer(); showSleep = false }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showSleep = false }) { Text("Close") } }
        )
    }

    if (showTheme) {
        AlertDialog(
            onDismissRequest = { showTheme = false },
            containerColor = Color(0xFF1D1F24),
            title = { Text("Theme & appearance", color = Color.White) },
            text = {
                Column {
                    Text("App mode", color = Color.White.copy(alpha = 0.8f), fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    com.example.mymusic.ui.ThemeMode.entries.forEach { m ->
                        DialogAction(
                            label = m.name.lowercase().replaceFirstChar { it.uppercase() },
                            selected = uiState.themeMode == m
                        ) { onSetThemeMode(m) }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Player face", color = Color.White.copy(alpha = 0.8f), fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    DialogAction(
                        label = "Cassette / Recorder",
                        selected = uiState.nowPlayingFace == NowPlayingFace.CASSETTE
                    ) { onSelectFace(NowPlayingFace.CASSETTE) }
                    DialogAction(
                        label = "Wooden Turntable / CD",
                        selected = uiState.nowPlayingFace == NowPlayingFace.CD
                    ) { onSelectFace(NowPlayingFace.CD) }
                    Spacer(Modifier.height(10.dp))
                    Text("Background skin", color = Color.White.copy(alpha = 0.8f), fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    com.example.mymusic.ui.PlayerSkin.entries.forEach { sk ->
                        DialogAction(label = sk.label, selected = uiState.skin == sk) { onSetSkin(sk) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showTheme = false }) { Text("Done") } },
            dismissButton = {}
        )
    }

    if (showEq) {
        EqualizerSheet(
            state = uiState,
            onDismiss = { showEq = false },
            onSetEnabled = onSetEqEnabled,
            onSetPreset = onSetEqPreset,
            onSetBand = onSetEqBand,
            onSetBass = onSetBassBoost,
            onSetReverb = onSetReverb
        )
    }

    if (showPlaylistPicker && song != null) {
        AlertDialog(
            onDismissRequest = { showPlaylistPicker = false },
            containerColor = Color(0xFF1D1F24),
            title = { Text("Add to playlist", color = Color.White) },
            text = {
                Column {
                    if (uiState.playlists.isEmpty()) Text("No playlists yet. Create one from the menu.", color = Color.White.copy(alpha = 0.7f))
                    uiState.playlists.forEach { p ->
                        val contains = p.songIds.contains(song.id)
                        DialogAction(
                            label = p.name + if (contains) "  (already added)" else "",
                            selected = contains
                        ) { onAddToPlaylist(p.id, song.id); showPlaylistPicker = false }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showPlaylistPicker = false }) { Text("Close") } }
        )
    }

    if (showCreatePlaylistForCurrent && song != null) {
        AlertDialog(
            onDismissRequest = { showCreatePlaylistForCurrent = false },
            containerColor = Color(0xFF1D1F24),
            title = { Text("Create playlist", color = Color.White) },
            text = {
                OutlinedTextField(
                    value = newPlaylistName, onValueChange = { newPlaylistName = it }, singleLine = true,
                    placeholder = { Text("Playlist name") },
                    colors = dialogFieldColors()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onCreatePlaylistWithSong(newPlaylistName.trim(), song.id)
                    showCreatePlaylistForCurrent = false; newPlaylistName = ""
                }) { Text("Create & add") }
            },
            dismissButton = { TextButton(onClick = { showCreatePlaylistForCurrent = false }) { Text("Cancel") } }
        )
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
private fun SmallActionChip(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) { Text(label, color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp) }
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

/** Places a child at (x, y) with size (w, h), measured in design units of size u. */
private fun Modifier.at(u: Dp, x: Float, y: Float, w: Float, h: Float): Modifier =
    offset(x = u * x, y = u * y).size(width = u * w, height = u * h)

// ---------------------------------------------------------------- Cassette

@Composable
internal fun CassetteFace(artModel: Any, fallbackRes: Int, isPlaying: Boolean) {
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
    BoxWithConstraints(Modifier.fillMaxSize().aspectRatio(1714f / 1801f)) {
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
internal fun CdFace(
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

        // Info button.
        Box(
            Modifier.at(u, 540f, 380f, 30f, 30f).clip(CircleShape).background(dark)
                .clickable(onClickLabel = "Song info", onClick = onInfo),
            contentAlignment = Alignment.Center
        ) {
            Text("i", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif)
        }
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



@Composable
private fun DialogAction(
    label: String,
    selected: Boolean = false,
    icon: ImageVector? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .background(if (selected) Color.White.copy(alpha = 0.10f) else Color.Transparent)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        when {
            selected -> Icon(
                Icons.Default.Check,
                contentDescription = "Selected",
                tint = Color(0xFF7CFF8A),
                modifier = Modifier.size(18.dp)
            )
            icon != null -> Icon(
                icon,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.75f),
                modifier = Modifier.size(18.dp)
            )
            else -> Spacer(Modifier.size(18.dp))
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = label,
            color = if (selected) Color.White else Color.White.copy(alpha = 0.92f),
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@Composable
private fun IconTitle(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = Color(0xFFFFD59A), modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun dialogFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedLabelColor = Color.White.copy(alpha = 0.8f),
    unfocusedLabelColor = Color.White.copy(alpha = 0.6f),
    focusedBorderColor = Color.White.copy(alpha = 0.4f),
    unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
    cursorColor = Color.White,
    focusedContainerColor = Color(0xFF23252A),
    unfocusedContainerColor = Color(0xFF23252A)
)

@Composable
private fun EqualizerSheet(
    state: com.example.mymusic.ui.PlayerUiState,
    onDismiss: () -> Unit,
    onSetEnabled: (Boolean) -> Unit,
    onSetPreset: (Int) -> Unit,
    onSetBand: (Int, Int) -> Unit,
    onSetBass: (Int) -> Unit,
    onSetReverb: (Int) -> Unit
) {
    val bandCount = com.example.mymusic.player.AudioFxManager.bandCount
    val range = com.example.mymusic.player.AudioFxManager.bandLevelRange
    val freqs = com.example.mymusic.player.AudioFxManager.centerFreqsHz
    val presets = com.example.mymusic.player.AudioFxManager.presets
    val available = com.example.mymusic.player.AudioFxManager.available

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1D1F24),
        title = { IconTitle(Icons.Default.GraphicEq, "Equalizer") },
        text = {
            Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.GraphicEq, contentDescription = null, tint = Color(0xFFFFD59A), modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Enable EQ", color = Color.White, modifier = Modifier.weight(1f))
                    TextButton(onClick = { onSetEnabled(!state.eqEnabled) }) { Text(if (state.eqEnabled) "ON" else "OFF") }
                }
                if (!available) {
                    Text("Audio effects not available on this device/session yet. Play a song, then reopen.", color = Color(0xFFFFCC80), fontSize = 12.sp)
                }
                Spacer(Modifier.height(8.dp))
                Text("Presets", color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
                Spacer(Modifier.height(6.dp))
                LazyRowLike(items = listOf("Custom" to -1) + presets.mapIndexed { i, n -> n to i }, selected = state.eqPreset) { (name, idx) ->
                    val sel = state.eqPreset == idx
                    Box(Modifier.padding(end = 6.dp).clip(RoundedCornerShape(999.dp)).background(if (sel) Color.White.copy(alpha=0.18f) else Color.White.copy(alpha=0.07f)).clickable { onSetPreset(idx) }.padding(horizontal = 10.dp, vertical = 6.dp)) {
                        Text(name, color = Color.White, fontSize = 11.sp)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Bands", color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
                val count = if (bandCount > 0) bandCount else state.eqBandLevelsMb.size.coerceAtLeast(5)
                for (i in 0 until count) {
                    val level = state.eqBandLevelsMb.getOrNull(i) ?: 0
                    val label = freqs.getOrNull(i)?.let { if (it >= 1000) (it/1000).toString() + "kHz" else it.toString() + "Hz" } ?: ("Band " + (i+1))
                    Text(label + "  " + level + " mB", color = Color.White.copy(alpha=0.65f), fontSize = 11.sp)
                    Slider(
                        value = level.toFloat(),
                        onValueChange = { onSetBand(i, it.toInt()) },
                        valueRange = range.first.toFloat()..range.second.toFloat()
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text("Bass boost: " + state.bassBoost + "/1000", color = Color.White.copy(alpha=0.8f), fontSize = 13.sp)
                Slider(value = state.bassBoost.toFloat(), onValueChange = { onSetBass(it.toInt()) }, valueRange = 0f..1000f)
                Text("Reverb", color = Color.White.copy(alpha=0.8f), fontSize = 13.sp)
                val reverbs = listOf("None" to 0, "LargeHall" to 5, "MediumHall" to 4, "Plate" to 1, "MediumRoom" to 2, "LargeRoom" to 3, "SmallRoom" to 6)
                LazyRowLike(items = reverbs, selected = state.reverbPreset) { (name, v) ->
                    val sel = state.reverbPreset == v
                    Box(Modifier.padding(end = 6.dp).clip(RoundedCornerShape(999.dp)).background(if (sel) Color.White.copy(alpha=0.18f) else Color.White.copy(alpha=0.07f)).clickable { onSetReverb(v) }.padding(horizontal = 10.dp, vertical = 6.dp)) {
                        Text(name, color = Color.White, fontSize = 11.sp)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
        dismissButton = {}
    )
}

@Composable
private fun <T> LazyRowLike(items: List<T>, selected: Int, content: @Composable (T) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
    ) {
        items.forEach { content(it) }
    }
}