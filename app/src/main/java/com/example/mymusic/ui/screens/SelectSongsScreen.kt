package com.example.mymusic.ui.screens

import android.app.Activity
import android.content.ClipData
import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mymusic.Song
import com.example.mymusic.ui.PlayerUiState

/**
 * Pick several songs, then: add to favourites, add to a playlist, share, or delete them all at once.
 */
@Composable
fun SelectSongsScreen(uiState: PlayerUiState, cb: LibraryCallbacks, onBack: () -> Unit) {
    val context = LocalContext.current
    val theme = LocalHeaderTheme.current
    val songs = uiState.songs
    val listState = rememberLazyListState()

    var selected by remember { mutableStateOf(setOf<Long>()) }
    var showPlaylistPicker by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf(listOf<Long>()) }

    val chosen = remember(songs, selected) { songs.filter { selected.contains(it.id) } }
    val hasChoice = chosen.isNotEmpty()

    // Android shows its own "Allow this app to delete?" box before removing the files.
    val deleteLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK && pendingDelete.isNotEmpty()) {
            cb.onSongsDeleted(pendingDelete)
            Toast.makeText(context, "${pendingDelete.size} deleted", Toast.LENGTH_SHORT).show()
            selected = emptySet()
        }
        pendingDelete = emptyList()
    }

    ThemedPage {
        Column(Modifier.fillMaxSize()) {
            PageTitle(
                title = "Select songs",
                subtitle = if (hasChoice) "${chosen.size} selected" else "Tap songs to choose them",
                onBack = onBack,
                trailing = {
                    val allSelected = songs.isNotEmpty() && selected.size == songs.size
                    Box(
                        Modifier
                            .glass(RoundedCornerShape(16.dp), fill = 0.12f, borderAlpha = 0.45f)
                            .clickable { selected = if (allSelected) emptySet() else songs.map { it.id }.toSet() }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(if (allSelected) "NONE" else "ALL", color = theme.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            )

            Box(Modifier.weight(1f)) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 12.dp, end = 16.dp, top = 4.dp, bottom = 100.dp)
                ) {
                    items(songs, key = { it.id }) { song ->
                        val on = selected.contains(song.id)
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .then(
                                    if (on) Modifier.glass(RoundedCornerShape(18.dp), tint = theme.accent, fill = 0.20f, borderAlpha = 0.65f, borderTint = theme.accent)
                                    else Modifier.glass(RoundedCornerShape(18.dp), fill = 0.08f, borderAlpha = 0.32f)
                                )
                                .clickable { selected = if (on) selected - song.id else selected + song.id }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                if (on) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (on) theme.accent else Color.White.copy(alpha = 0.55f),
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Cover(song, 52.dp, 12.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    song.title, color = if (on) theme.accent else Color.White,
                                    fontSize = 15.sp, fontWeight = FontWeight.Medium,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${song.artist.ifBlank { "Unknown Artist" }} (${formatDuration(song.durationMs)})",
                                    color = Color.White.copy(alpha = 0.58f), fontSize = 12.sp,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                SlickScrollbar(
                    state = listState,
                    modifier = Modifier.align(Alignment.CenterEnd),
                    label = { i -> songs.getOrNull(i)?.title?.trim()?.firstOrNull()?.uppercaseChar()?.toString().orEmpty() }
                )
            }
        }

        // Action bar.
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            Row(
                Modifier
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .fillMaxWidth()
                    .glass(RoundedCornerShape(26.dp), fill = 0.14f, borderAlpha = 0.5f)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(vertical = 10.dp)
                    .alpha(if (hasChoice) 1f else 0.4f),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                ActionButton(Icons.Default.Favorite, "Favorite", hasChoice) {
                    val toAdd = chosen.filter { !uiState.favoriteIds.contains(it.id) }
                    toAdd.forEach { cb.onToggleFavorite(it.id) }
                    Toast.makeText(context, "${chosen.size} in favorites", Toast.LENGTH_SHORT).show()
                    selected = emptySet()
                }
                ActionButton(Icons.AutoMirrored.Filled.PlaylistAdd, "Playlist", hasChoice) { showPlaylistPicker = true }
                ActionButton(Icons.Default.Share, "Share", hasChoice) { shareMany(context, chosen) }
                ActionButton(Icons.Default.Delete, "Delete", hasChoice, danger = true) { confirmDelete = true }
            }
        }
    }

    if (showPlaylistPicker) {
        AlertDialog(
            onDismissRequest = { showPlaylistPicker = false },
            containerColor = Color(0xFF1D1F24),
            title = { Text("Add ${chosen.size} to playlist", color = Color.White) },
            text = {
                if (uiState.playlists.isEmpty()) {
                    Text("No playlists yet. Create one from the Playlist page first.", color = Color.White.copy(alpha = 0.75f))
                } else {
                    Column {
                        uiState.playlists.forEach { p ->
                            Text(
                                p.name, color = Color.White,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        chosen.forEach { cb.onAddToPlaylist(p.id, it.id) }
                                        Toast.makeText(context, "Added to ${p.name}", Toast.LENGTH_SHORT).show()
                                        showPlaylistPicker = false
                                        selected = emptySet()
                                    }
                                    .padding(vertical = 10.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showPlaylistPicker = false }) { Text("Close") } }
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = Color(0xFF1D1F24),
            title = { Text("Delete ${chosen.size} songs?", color = Color.White) },
            text = { Text("They will be removed from your phone. This can't be undone.", color = Color.White.copy(alpha = 0.75f)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    runCatching {
                        pendingDelete = chosen.map { it.id }
                        val request = MediaStore.createDeleteRequest(context.contentResolver, chosen.map { it.getUri() })
                        deleteLauncher.launch(IntentSenderRequest.Builder(request.intentSender).build())
                    }.onFailure {
                        Toast.makeText(context, "Could not delete these songs", Toast.LENGTH_SHORT).show()
                    }
                }) { Text("Delete", color = Color(0xFFFF8A8A)) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ActionButton(icon: ImageVector, label: String, enabled: Boolean, danger: Boolean = false, onClick: () -> Unit) {
    val theme = LocalHeaderTheme.current
    val tint = if (danger) Color(0xFFFF8A8A) else theme.accent
    Column(
        Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, label, tint = tint, modifier = Modifier.size(26.dp))
        Spacer(Modifier.size(3.dp))
        Text(label, color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
    }
}

private fun shareMany(context: android.content.Context, songs: List<Song>) {
    if (songs.isEmpty()) return
    val uris = ArrayList<Uri>(songs.map { it.getUri() })
    val send = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
        type = "audio/*"
        putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
        clipData = ClipData.newRawUri("Songs", uris.first()).also { clip ->
            uris.drop(1).forEach { clip.addItem(ClipData.Item(it)) }
        }
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(send, "Share songs"))
}
