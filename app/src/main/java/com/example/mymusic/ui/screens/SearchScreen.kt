package com.example.mymusic.ui.screens

import androidx.compose.material.icons.filled.MoreVert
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.mymusic.R
import com.example.mymusic.Song
import com.example.mymusic.ui.ArtworkResolver
import java.util.Locale

@Composable
fun SearchScreen(
    songs: List<Song>,
    currentSongId: Long?,
    isPlaying: Boolean,
    onSongClick: (Song) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    val filtered = remember(query, songs) {
        val q = query.trim().lowercase(Locale.getDefault())
        if (q.isEmpty()) songs
        else songs.filter {
            it.title.lowercase(Locale.getDefault()).contains(q) ||
                    it.artist.lowercase(Locale.getDefault()).contains(q) ||
                    it.albumName.lowercase(Locale.getDefault()).contains(q)
        }
    }

    val theme = LocalHeaderTheme.current
    val listState = rememberLazyListState()

    ThemedPage {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp)
        ) {
            PageTitle(title = "Search", subtitle = "${songs.size} songs on this device", onBack = null)

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                placeholder = { Text("Songs, artists, albums", color = Color.White.copy(alpha = 0.45f)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = theme.accent) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear search", tint = Color.White.copy(alpha = 0.8f))
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = theme.accent.copy(alpha = 0.8f),
                    unfocusedBorderColor = theme.accent.copy(alpha = 0.3f),
                    focusedContainerColor = theme.band.copy(alpha = 0.35f),
                    unfocusedContainerColor = theme.band.copy(alpha = 0.25f),
                    cursorColor = theme.accent
                )
            )

            Spacer(Modifier.height(10.dp))

            when {
                songs.isEmpty() -> EmptyState("No music found", "Add audio files to this device, then reopen the app.")
                query.isNotBlank() && filtered.isEmpty() -> EmptyState("No matches", "Try a different song, artist, or album name.")
                else -> {
                    Box(Modifier.fillMaxSize()) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(end = 8.dp, top = 4.dp, bottom = LocalBottomInset.current + 12.dp)
                        ) {
                            items(filtered, key = { it.id }) { song ->
                                val active = song.id == currentSongId
                                SearchRow(
                                    song = song,
                                    isActive = active,
                                    isPlaying = active && isPlaying,
                                    onClick = { onSongClick(song) }
                                )
                            }
                        }
                        SlickScrollbar(
                            state = listState,
                            modifier = Modifier.align(Alignment.CenterEnd),
                            label = { i -> filtered.getOrNull(i)?.title?.trim()?.firstOrNull()?.uppercaseChar()?.toString().orEmpty() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchRow(
    song: Song,
    isActive: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (isActive) LocalHeaderTheme.current.band.copy(alpha = 0.45f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = ArtworkResolver.modelFor(song),
            contentDescription = "Album art",
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF2A2B30)),
            contentScale = ContentScale.Crop,
            fallback = painterResource(ArtworkResolver.fallbackFor(song)),
            error = painterResource(ArtworkResolver.fallbackFor(song))
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                color = if (isActive) LocalHeaderTheme.current.accent else Color.White,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = listOf(song.artist.ifBlank { "Unknown Artist" }, song.albumName.ifBlank { "" })
                    .filter { it.isNotBlank() }.joinToString(" • "),
                color = Color.White.copy(alpha = 0.58f),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = if (isActive && isPlaying) "Playing" else formatDuration(song.durationMs),
            color = Color.White.copy(alpha = if (isActive) 0.8f else 0.45f),
            fontSize = 12.sp
        )
        var menu by remember { mutableStateOf(false) }
        IconButton(onClick = { menu = true }, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Default.MoreVert, contentDescription = "Song options", tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
        }
        if (menu) SongMenuSheet(song = song, onDismiss = { menu = false })
    }
}