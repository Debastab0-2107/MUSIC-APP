package com.example.mymusic.ui.screens

import android.app.Activity
import android.content.pm.ActivityInfo
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.mymusic.Song
import com.example.mymusic.ui.ArtworkResolver
import com.example.mymusic.ui.NowPlayingFace
import com.example.mymusic.ui.PlaybackMode
import com.example.mymusic.ui.PlayerSkin
import com.example.mymusic.ui.PlayerUiState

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
    onCycleMode: () -> Unit,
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
    val context = LocalContext.current
    PortraitOnly()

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
                PlayerSkin.AMBIENT -> {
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
                PlayerSkin.MIDNIGHT -> {
                    Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF10131A), Color(0xFF090A0F), Color(0xFF050608)))))
                }
                PlayerSkin.SUNSET -> {
                    Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF3A1C2A), Color(0xFF1A1218), Color(0xFF0C0A0C)))))
                }
                PlayerSkin.OCEAN -> {
                    Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF102535), Color(0xFF0B161D), Color(0xFF060B10)))))
                }
            }

            val faceState = FaceState(
                song = song,
                artModel = artModel,
                fallbackRes = fallbackRes,
                isPlaying = isPlaying,
                positionMs = uiState.positionMs,
                durationMs = uiState.durationMs,
                favorite = isFavorite,
                mode = PlaybackMode.from(uiState.shuffle, uiState.repeatMode)
            )
            val faceActions = FaceActions(
                onPlayPause = onPlayPause,
                onNext = onNext,
                onPrevious = onPrevious,
                onSeek = onSeek,
                onToggleFavorite = { song?.let { onToggleFavorite(it.id) } },
                onCycleMode = onCycleMode,
                onBack = onBack,
                onOptions = { showMore = true }
            )

            when (uiState.nowPlayingFace) {
                // Premium faces are the whole screen; their gear opens the options.
                NowPlayingFace.TURNTABLE -> TurntableFace(faceState, faceActions, skinTint(uiState.skin), Modifier.fillMaxSize())
                NowPlayingFace.IPOD -> ClickWheelFace(faceState, faceActions, skinTint(uiState.skin), Modifier.fillMaxSize())
                NowPlayingFace.CASSETTE, NowPlayingFace.CD -> Column(
                    Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                        Column(Modifier.weight(1f).padding(start = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Now Playing", color = Color.White.copy(alpha = 0.78f), fontSize = 13.sp, letterSpacing = 1.2.sp)
                            uiState.sleepTimerLabel?.let {
                                Text("Sleep: $it", color = Color(0xFFFFD59A), fontSize = 11.sp)
                            }
                        }
                        IconButton(onClick = { showQueue = true }, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = "Queue", tint = Color.White)
                        }
                        IconButton(
                            onClick = { showMore = true },
                            modifier = Modifier.size(40.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f))
                        ) {
                            Icon(Icons.Default.MoreVert, contentDescription = "More options", tint = Color.White)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    ClassicPlayer(
                        face = uiState.nowPlayingFace,
                        state = faceState,
                        actions = faceActions,
                        onInfo = { if (song != null) showTagEdit = true },
                        onEqualizer = { showEq = true },
                        modifier = Modifier.weight(1f).fillMaxWidth()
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
        val options = buildList {
            add(SheetItem(Icons.Default.Palette, "Theme & appearance") { showTheme = true })
            add(SheetItem(Icons.Default.GraphicEq, "Equalizer") { showEq = true })
            add(SheetItem(Icons.Default.VolumeUp, "Audio settings") { openSoundSettings(context) })
            add(SheetItem(Icons.AutoMirrored.Filled.QueueMusic, "Queue") { showQueue = true })
            add(SheetItem(Icons.Default.Timer, "Sleep timer") { showSleep = true })
            if (song != null) add(SheetItem(Icons.Default.Edit, "Edit song info") { showTagEdit = true })
            if (song != null) add(SheetItem(Icons.Default.Stop, "Stop") { if (isPlaying) onPlayPause(); onSeek(0L) })
            if (song != null) add(SheetItem(Icons.Default.AddCircle, "New playlist with this song") {
                newPlaylistName = ""; showCreatePlaylistForCurrent = true
            })
        }
        SongMenuSheet(
            song = song,
            onDismiss = { showMore = false },
            onAddToPlaylist = { showPlaylistPicker = true },
            items = options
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
        SleepTimerDialog(
            activeLabel = uiState.sleepTimerLabel,
            onStart = onStartSleepTimer,
            onStartEndOfSong = onStartSleepEndOfSong,
            onCancel = onCancelSleepTimer,
            onDismiss = { showSleep = false }
        )
    }

    if (showTheme) {
        ThemeAppearanceDialog(
            uiState = uiState,
            onSetThemeMode = onSetThemeMode,
            onSelectFace = onSelectFace,
            onSetSkin = onSetSkin,
            onDismiss = { showTheme = false }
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

/** What a player face shows. */
internal class FaceState(
    val song: Song?,
    val artModel: Any,
    val fallbackRes: Int,
    val isPlaying: Boolean,
    val positionMs: Long,
    val durationMs: Long,
    val favorite: Boolean,
    val mode: PlaybackMode
)

/** What a player face can do. */
internal class FaceActions(
    val onPlayPause: () -> Unit,
    val onNext: () -> Unit,
    val onPrevious: () -> Unit,
    val onSeek: (Long) -> Unit,
    val onToggleFavorite: () -> Unit,
    val onCycleMode: () -> Unit,
    val onBack: () -> Unit,
    val onOptions: () -> Unit
)

/** Keeps the player upright while it is on screen. */
@Composable
private fun PortraitOnly() {
    val activity = LocalContext.current as? Activity
    DisposableEffect(activity) {
        val before = activity?.requestedOrientation
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        onDispose {
            // Skip while the activity is being recreated, or it would rotate back and forth.
            if (before != null && activity?.isChangingConfigurations == false) activity.requestedOrientation = before
        }
    }
}

private fun skinTint(skin: PlayerSkin): Color = when (skin) {
    PlayerSkin.AMBIENT -> Color(0xFF45474E)
    PlayerSkin.MIDNIGHT -> Color(0xFF10131A)
    PlayerSkin.SUNSET -> Color(0xFF8A3A55)
    PlayerSkin.OCEAN -> Color(0xFF1E5C80)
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
                        var menu by remember { mutableStateOf(false) }
                        IconButton(onClick = { menu = true }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Song options", tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
                        }
                        if (menu) SongMenuSheet(song = song, onDismiss = { menu = false })
                    }
                }
            }
        }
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