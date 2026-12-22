package com.example.mymusic.ui.screens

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
    val delete: (Song) -> Unit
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
fun rememberSongActions(onPlayLater: (Song) -> Unit, onDeleted: (Long) -> Unit): SongActions {
    val context = LocalContext.current
    val playLater by rememberUpdatedState(onPlayLater)
    val deleted by rememberUpdatedState(onDeleted)
    var pendingId by rememberSaveable { mutableStateOf(-1L) }

    // Android shows its own "Allow this app to delete?" box before removing the file.
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK && pendingId >= 0) {
            deleted(pendingId)
            Toast.makeText(context, "Song deleted", Toast.LENGTH_SHORT).show()
        }
        pendingId = -1L
    }

    return SongActions(
        playLater = {
            playLater(it)
            Toast.makeText(context, "Will play after the current song", Toast.LENGTH_SHORT).show()
        },
        share = { shareSong(context, it) },
        delete = { song ->
            runCatching {
                pendingId = song.id
                val request = MediaStore.createDeleteRequest(context.contentResolver, listOf(song.getUri()))
                launcher.launch(IntentSenderRequest.Builder(request.intentSender).build())
            }.onFailure {
                Toast.makeText(context, "Could not delete this song", Toast.LENGTH_SHORT).show()
            }
        }
    )
}

/** One entry in an options sheet. */
class SheetItem(val icon: ImageVector, val label: String, val onClick: () -> Unit)

/** Bottom sheet with the cover, quick buttons and a list of actions. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongMenuSheet(
    song: Song?,
    onDismiss: () -> Unit,
    onAddToPlaylist: (() -> Unit)? = null,
    items: List<SheetItem> = emptyList()
) {
    val actions = LocalSongActions.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF17181C),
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
                        modifier = Modifier.size(62.dp).clip(RoundedCornerShape(14.dp)),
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
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickButton(Icons.AutoMirrored.Filled.QueueMusic, "Play later", Color(0xFF8AB4FF), Modifier.weight(1f)) {
                        actions.playLater(song); onDismiss()
                    }
                    QuickButton(Icons.Default.Share, "Share", Color(0xFF7FE0B0), Modifier.weight(1f)) {
                        actions.share(song); onDismiss()
                    }
                    if (onAddToPlaylist != null) {
                        QuickButton(Icons.AutoMirrored.Filled.PlaylistAdd, "Playlist", Color(0xFFFFD59A), Modifier.weight(1f)) {
                            onDismiss(); onAddToPlaylist()
                        }
                    }
                    QuickButton(Icons.Default.Delete, "Delete", Color(0xFFFF8A8A), Modifier.weight(1f)) {
                        actions.delete(song); onDismiss()
                    }
                }
            } else {
                Text("Options", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            }
            if (items.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
                Spacer(Modifier.height(8.dp))
                items.forEach { item ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                            .clickable { onDismiss(); item.onClick() }
                            .padding(vertical = 9.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier.size(38.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.08f)),
                            contentAlignment = Alignment.Center
                        ) { Icon(item.icon, contentDescription = null, modifier = Modifier.size(20.dp)) }
                        Spacer(Modifier.width(14.dp))
                        Text(item.label, fontSize = 15.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickButton(icon: ImageVector, label: String, tint: Color, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.07f))
            .clickable(onClick = onClick).padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(6.dp))
        Text(label, fontSize = 11.sp, color = Color.White.copy(alpha = 0.85f), maxLines = 1)
    }
}