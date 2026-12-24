package com.example.mymusic.ui.screens

import androidx.compose.material.icons.filled.Edit
import com.example.mymusic.ui.Playlist
import androidx.compose.runtime.remember
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.ui.graphics.lerp
import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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

/** Play later / share / delete, available to every screen. */
class SongActions(
    val playLater: (Song) -> Unit,
    val share: (Song) -> Unit,
    val delete: (Song) -> Unit,
    val playlists: List<Playlist>,
    val addToPlaylist: (Long, Long) -> Unit,
    val createPlaylistWithSong: (String, Long) -> Unit,
    val editInfo: (songId: Long, title: String, artist: String, album: String) -> Unit
)

val LocalSongActions = staticCompositionLocalOf<SongActions> { error("SongActions not provided") }

private fun shareSong(context: Context, song: Song) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "audio/*"
        putExtra(Intent.EXTRA_STREAM, song.getUri())
        putExtra(Intent.EXTRA_TITLE, song.title)
        clipData = ClipData.newRawUri(song.title, song.getUri())
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(send, "Share song"))
}

@Composable
fun rememberSongActions(
    onPlayLater: (Song) -> Unit,
    onDeleted: (Long) -> Unit,
    playlists: List<Playlist>,
    onAddToPlaylist: (Long, Long) -> Unit,
    onCreatePlaylistWithSong: (String, Long) -> Unit,
    onEditInfo: (Long, String, String, String) -> Unit
): SongActions {
    val context = LocalContext.current
    val playLater by rememberUpdatedState(onPlayLater)
    val deleted by rememberUpdatedState(onDeleted)
    val addTo by rememberUpdatedState(onAddToPlaylist)
    val createWith by rememberUpdatedState(onCreatePlaylistWithSong)
    val edit by rememberUpdatedState(onEditInfo)
    var pendingId by rememberSaveable { mutableStateOf(-1L) }

    // Android shows its own "Allow this app to delete?" box before removing the file.
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK && pendingId >= 0) {
            deleted(pendingId)
            Toast.makeText(context, "Song deleted", Toast.LENGTH_SHORT).show()
        }
        pendingId = -1L
    }

    // Remembered: a new object on every playback tick would redraw every screen and cause stutter.
    return remember(playlists) { SongActions(
        playLater = {
            playLater(it)
            Toast.makeText(context, "Will play after the current song", Toast.LENGTH_SHORT).show()
        },
        share = { shareSong(context, it) },
        playlists = playlists,
        addToPlaylist = { playlistId, songId ->
            addTo(playlistId, songId)
            Toast.makeText(context, "Added to playlist", Toast.LENGTH_SHORT).show()
        },
        createPlaylistWithSong = { name, songId -> createWith(name, songId) },
        editInfo = { id, title, artist, album ->
            edit(id, title, artist, album)
            Toast.makeText(context, "Song info updated", Toast.LENGTH_SHORT).show()
        },
        delete = { song ->
            runCatching {
                pendingId = song.id
                val request = MediaStore.createDeleteRequest(context.contentResolver, listOf(song.getUri()))
                launcher.launch(IntentSenderRequest.Builder(request.intentSender).build())
            }.onFailure {
                Toast.makeText(context, "Could not delete this song", Toast.LENGTH_SHORT).show()
            }
        }
    ) }
}

/** One entry in an options sheet. */
class SheetItem(val icon: ImageVector, val label: String, val onClick: () -> Unit)

/** Bottom sheet with the cover and a list of actions. "Add to playlist" opens the playlist list inside it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongMenuSheet(
    song: Song?,
    onDismiss: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onAddToPlaylist: (() -> Unit)? = null,
    items: List<SheetItem> = emptyList()
) {
    val actions = LocalSongActions.current
    val theme = LocalHeaderTheme.current
    var showPlaylists by remember { mutableStateOf(false) }
    var creating by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf(song?.title.orEmpty()) }
    var artist by remember { mutableStateOf(song?.artist.orEmpty()) }
    var album by remember { mutableStateOf(song?.albumName.orEmpty()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = lerp(theme.band, Color.Black, 0.65f),
        contentColor = Color.White
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .navigationBarsPadding().padding(start = 18.dp, end = 18.dp, bottom = 18.dp)
        ) {
            if (song != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(
                        model = ArtworkResolver.modelFor(song),
                        contentDescription = null,
                        modifier = Modifier.size(56.dp).clip(RoundedCornerShape(14.dp)),
                        contentScale = ContentScale.Crop,
                        fallback = painterResource(ArtworkResolver.fallbackFor(song)),
                        error = painterResource(ArtworkResolver.fallbackFor(song))
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(song.title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(song.artist.ifBlank { "Unknown Artist" }, fontSize = 13.sp, color = Color.White.copy(alpha = 0.6f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = theme.accent.copy(alpha = 0.3f))
                Spacer(Modifier.height(6.dp))
            }

            if (song != null && editing) {
                MenuRow(Icons.AutoMirrored.Filled.ArrowBack, "Edit song info") { editing = false }
                InfoField("Title", title) { title = it }
                InfoField("Artist", artist) { artist = it }
                InfoField("Album", album) { album = it }
                TextButton(
                    onClick = {
                        actions.editInfo(song.id, title, artist, album)
                        onDismiss()
                    },
                    modifier = Modifier.align(Alignment.End),
                    colors = ButtonDefaults.textButtonColors(contentColor = theme.accent)
                ) { Text("Save") }
            } else if (song != null && showPlaylists) {
                MenuRow(Icons.AutoMirrored.Filled.ArrowBack, "Add to playlist") {
                    showPlaylists = false
                    creating = false
                }
                actions.playlists.forEach { playlist ->
                    val added = song.id in playlist.songIds
                    MenuRow(
                        Icons.AutoMirrored.Filled.QueueMusic,
                        if (added) "${playlist.name}  ✓" else playlist.name
                    ) {
                        if (!added) actions.addToPlaylist(playlist.id, song.id)
                        onDismiss()
                    }
                }
                if (!creating) {
                    MenuRow(Icons.Default.Add, "New playlist") { creating = true }
                } else {
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text("Playlist name") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = theme.accent,
                            unfocusedBorderColor = theme.accent.copy(alpha = 0.5f),
                            cursorColor = theme.accent
                        )
                    )
                    TextButton(
                        enabled = newName.isNotBlank(),
                        onClick = {
                            actions.createPlaylistWithSong(newName.trim(), song.id)
                            onDismiss()
                        },
                        modifier = Modifier.align(Alignment.End),
                        colors = ButtonDefaults.textButtonColors(contentColor = theme.accent)
                    ) { Text("Create and add") }
                }
            } else {
                if (song != null) {
                    MenuRow(Icons.AutoMirrored.Filled.PlaylistPlay, "Play later") {
                        actions.playLater(song); onDismiss()
                    }
                    MenuRow(Icons.AutoMirrored.Filled.PlaylistAdd, "Add to playlist") { showPlaylists = true }
                    MenuRow(Icons.Default.Edit, "Edit song info") { editing = true }
                    MenuRow(Icons.Default.Share, "Share") { actions.share(song); onDismiss() }
                    MenuRow(Icons.Default.Delete, "Delete") { actions.delete(song); onDismiss() }
                } else {
                    Text("Options", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                }
                items.forEach { item ->
                    MenuRow(item.icon, item.label) { onDismiss(); item.onClick() }
                }
            }
        }
    }
}

@Composable
private fun InfoField(label: String, value: String, onChange: (String) -> Unit) {
    val theme = LocalHeaderTheme.current
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        singleLine = true,
        label = { Text(label) },
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedBorderColor = theme.accent,
            unfocusedBorderColor = theme.accent.copy(alpha = 0.5f),
            focusedLabelColor = theme.accent,
            unfocusedLabelColor = Color.White.copy(alpha = 0.6f),
            cursorColor = theme.accent
        )
    )
}

@Composable
private fun MenuRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    val theme = LocalHeaderTheme.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp, horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = theme.accent, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(18.dp))
        Text(label, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}