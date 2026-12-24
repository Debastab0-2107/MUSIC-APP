package com.example.mymusic.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mymusic.Song
import com.example.mymusic.ui.PlayerUiState
import java.util.Locale

/** One album, artist or folder with its songs. */
class SongGroup(val key: String, val name: String, val subtitle: String, val songs: List<Song>)

private fun cardBrush(band: Color) =
    Brush.linearGradient(listOf(lerp(band, Color.Black, 0.15f), lerp(band, Color.Black, 0.65f)))

private fun songsLabel(n: Int) = if (n == 1) "1 song" else "$n songs"

private fun albumGroups(songs: List<Song>): List<SongGroup> =
    songs.groupBy { it.albumName.ifBlank { "Unknown Album" } }
        .map { (name, list) -> SongGroup("album_$name", name, songsLabel(list.size), list) }
        .sortedBy { it.name.lowercase(Locale.getDefault()) }

private fun artistGroups(songs: List<Song>): List<SongGroup> =
    songs.groupBy { it.artist.ifBlank { "Unknown Artist" } }
        .map { (name, list) -> SongGroup("artist_$name", name, songsLabel(list.size), list) }
        .sortedBy { it.name.lowercase(Locale.getDefault()) }

private fun folderGroups(songs: List<Song>): List<SongGroup> =
    songs.groupBy { it.folder.trim().trimEnd('/') }
        .map { (path, list) ->
            val leaf = path.substringAfterLast('/').ifBlank { "Other" }
            SongGroup("folder_$path", leaf, if (path.isBlank()) songsLabel(list.size) else "$path • ${songsLabel(list.size)}", list)
        }
        .sortedBy { it.name.lowercase(Locale.getDefault()) }

// ───────────────────────────── Library page ─────────────────────────────

@Composable
fun LibraryScreen(
    uiState: PlayerUiState,
    cb: LibraryCallbacks,
    onBack: () -> Unit,
    onOpenAlbums: () -> Unit,
    onOpenArtists: () -> Unit,
    onOpenFolders: () -> Unit
) {
    val songs = uiState.songs
    val albums = remember(songs) { albumGroups(songs) }
    val artists = remember(songs) { artistGroups(songs) }
    val folders = remember(songs) { folderGroups(songs) }

    ThemedPage {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp)
        ) {
            PageTitle(
                title = "Library",
                subtitle = "Browse Local Music • ${songs.size} tracks",
                onBack = onBack,
                trailing = { SortPill(uiState.sortOption, cb.onSortChange) }
            )

            SectionCard(
                icon = Icons.Default.Album,
                title = "Albums",
                subtitle = "${albums.size} albums • ${songs.size} tracks",
                covers = albums.mapNotNull { it.songs.firstOrNull() }.take(4),
                circle = false,
                onClick = onOpenAlbums
            )
            Spacer(Modifier.height(12.dp))
            SectionCard(
                icon = Icons.Default.Mic,
                title = "Artists",
                subtitle = "${artists.size} artists • ${songs.size} tracks",
                covers = artists.mapNotNull { it.songs.firstOrNull() }.take(3),
                circle = true,
                onClick = onOpenArtists
            )
            Spacer(Modifier.height(12.dp))
            SectionCard(
                icon = Icons.Default.Folder,
                title = "Folders",
                subtitle = "${folders.size} folders",
                covers = emptyList(),
                circle = false,
                onClick = onOpenFolders
            )

            Spacer(Modifier.height(LocalBottomInset.current + 12.dp))
        }
    }
}

@Composable
private fun SectionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    covers: List<Song>,
    circle: Boolean,
    onClick: () -> Unit
) {
    val theme = LocalHeaderTheme.current
    val shape = RoundedCornerShape(24.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(cardBrush(theme.band))
            .border(BorderStroke(1.dp, theme.accent.copy(alpha = 0.35f)), shape)
            .clickable(onClick = onClick)
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(52.dp).clip(RoundedCornerShape(16.dp))
                    .background(theme.accent.copy(alpha = 0.16f))
                    .border(BorderStroke(1.dp, theme.accent.copy(alpha = 0.4f)), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = theme.accent, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                if (subtitle.isNotEmpty()) {
                    Text(subtitle, color = Color.White.copy(alpha = 0.65f), fontSize = 13.sp)
                }
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = theme.accent, modifier = Modifier.size(26.dp))
        }
        if (covers.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Row(Modifier.padding(start = 4.dp)) {
                covers.forEachIndexed { i, song ->
                    Cover(
                        song = song,
                        size = if (circle) 46.dp else 52.dp,
                        corner = 10.dp,
                        circle = circle,
                        modifier = Modifier
                            .offset(x = (-12 * i).dp)
                            .border(BorderStroke(2.dp, Color.Black.copy(alpha = 0.6f)), if (circle) CircleShape else RoundedCornerShape(10.dp))
                    )
                }
            }
        }
    }
}

// ───────────────────────────── Albums / Artists / Folders ─────────────────────────────

@Composable
fun AlbumsScreen(uiState: PlayerUiState, cb: LibraryCallbacks, onBack: () -> Unit) {
    val groups = remember(uiState.songs) { albumGroups(uiState.songs) }
    GroupPage("Albums", "${groups.size} albums", groups, false, Icons.Default.Album, uiState, cb, onBack)
}

@Composable
fun ArtistsScreen(uiState: PlayerUiState, cb: LibraryCallbacks, onBack: () -> Unit) {
    val groups = remember(uiState.songs) { artistGroups(uiState.songs) }
    GroupPage("Artists", "${groups.size} artists", groups, true, Icons.Default.Mic, uiState, cb, onBack)
}

@Composable
fun FoldersScreen(uiState: PlayerUiState, cb: LibraryCallbacks, onBack: () -> Unit) {
    val groups = remember(uiState.songs) { folderGroups(uiState.songs) }
    GroupPage("Folders", "${groups.size} folders", groups, false, Icons.Default.Folder, uiState, cb, onBack)
}

private sealed interface GRow
private class GHeader(val group: SongGroup) : GRow
private class GTrack(val group: SongGroup, val song: Song) : GRow

/**
 * A list of albums, artists or folders. Tap one and its songs open right below it.
 * Tap again to close. Only one stays open at a time.
 */
@Composable
private fun GroupPage(
    title: String,
    subtitle: String,
    groups: List<SongGroup>,
    circle: Boolean,
    icon: ImageVector,
    uiState: PlayerUiState,
    cb: LibraryCallbacks,
    onBack: () -> Unit
) {
    var openKey by rememberSaveable { mutableStateOf<String?>(null) }
    val rows = remember(groups, openKey) {
        buildList<GRow> {
            groups.forEach { g ->
                add(GHeader(g))
                if (g.key == openKey) g.songs.forEach { add(GTrack(g, it)) }
            }
        }
    }
    val listState = rememberLazyListState()

    PlaylistDialogHost(uiState.playlists, cb) { addTo, createFor ->
        ThemedPage {
            Box(Modifier.fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 12.dp, end = 16.dp, top = 4.dp,
                        bottom = LocalBottomInset.current + 12.dp
                    )
                ) {
                    item(key = "page_title") {
                        PageTitle(title, subtitle, onBack, trailing = { SortPill(uiState.sortOption, cb.onSortChange) })
                    }
                    if (groups.isEmpty()) {
                        item(key = "empty") {
                            Text("Nothing here yet.", color = Color.White.copy(alpha = 0.55f), modifier = Modifier.padding(16.dp))
                        }
                    }
                    items(
                        rows,
                        key = { r ->
                            when (r) {
                                is GHeader -> "h_${r.group.key}"
                                is GTrack -> "t_${r.group.key}_${r.song.id}"
                            }
                        }
                    ) { row ->
                        when (row) {
                            is GHeader -> GroupHeader(
                                group = row.group,
                                open = row.group.key == openKey,
                                circle = circle,
                                icon = icon,
                                onClick = { openKey = if (openKey == row.group.key) null else row.group.key }
                            )
                            is GTrack -> {
                                val active = row.song.id == uiState.currentSong?.id
                                Box(Modifier.padding(start = 10.dp)) {
                                    SongRow(
                                        song = row.song,
                                        isActive = active,
                                        isPlaying = active && uiState.isPlaying,
                                        onClick = { cb.onSongClick(row.song, row.group.songs) },
                                        isFavorite = uiState.favoriteIds.contains(row.song.id),
                                        onToggleFavorite = { cb.onToggleFavorite(row.song.id) },
                                        onAddToPlaylist = { addTo(row.song) },
                                        onCreatePlaylistWithSong = { createFor(row.song) }
                                    )
                                }
                            }
                        }
                    }
                }
                SlickScrollbar(
                    state = listState,
                    modifier = Modifier.align(Alignment.CenterEnd),
                    label = { index ->
                        val r = rows.getOrNull(index - 1)
                        val name = when (r) {
                            is GHeader -> r.group.name
                            is GTrack -> r.group.name
                            null -> ""
                        }
                        name.trim().firstOrNull()?.uppercaseChar()?.toString().orEmpty()
                    }
                )
            }
        }
    }
}

@Composable
private fun GroupHeader(
    group: SongGroup,
    open: Boolean,
    circle: Boolean,
    icon: ImageVector,
    onClick: () -> Unit
) {
    val theme = LocalHeaderTheme.current
    val shape = RoundedCornerShape(20.dp)
    val turn by animateFloatAsState(if (open) 180f else 0f, label = "chevron")

    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(shape)
            .background(if (open) theme.band.copy(alpha = 0.55f) else theme.band.copy(alpha = 0.28f))
            .border(BorderStroke(1.dp, theme.accent.copy(alpha = if (open) 0.55f else 0.22f)), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val first = group.songs.firstOrNull()
        if (first != null && icon != Icons.Default.Folder) {
            Cover(first, 54.dp, 12.dp, circle = circle)
        } else {
            Box(
                Modifier.size(54.dp).clip(RoundedCornerShape(14.dp)).background(theme.accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) { Icon(icon, null, tint = theme.accent, modifier = Modifier.size(28.dp)) }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                group.name, color = if (open) theme.accent else Color.White,
                fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(
                group.subtitle, color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            Icons.Default.KeyboardArrowDown, if (open) "Close" else "Open",
            tint = theme.accent, modifier = Modifier.size(28.dp).rotate(turn)
        )
    }
}

// ───────────────────────────── Favourites and Recent ─────────────────────────────

@Composable
fun FavoritesScreen(uiState: PlayerUiState, cb: LibraryCallbacks, onBack: () -> Unit) {
    val favorites = remember(uiState.songs, uiState.favoriteIds) {
        uiState.songs.filter { uiState.favoriteIds.contains(it.id) }
    }
    SongListPage(
        title = "Favorites",
        subtitle = "${favorites.size} songs",
        songs = favorites,
        emptyText = "No favorites yet. Tap the heart on any song to save it here.",
        uiState = uiState, cb = cb, onBack = onBack
    )
}

@Composable
fun RecentScreen(uiState: PlayerUiState, cb: LibraryCallbacks, onBack: () -> Unit) {
    SongListPage(
        title = "Recent",
        subtitle = "${uiState.recentlyPlayed.size} songs",
        songs = uiState.recentlyPlayed,
        emptyText = "Songs you play will appear here (last 150).",
        uiState = uiState, cb = cb, onBack = onBack
    )
}

@Composable
private fun SongListPage(
    title: String,
    subtitle: String,
    songs: List<Song>,
    emptyText: String,
    uiState: PlayerUiState,
    cb: LibraryCallbacks,
    onBack: () -> Unit
) {
    PlaylistDialogHost(uiState.playlists, cb) { addTo, createFor ->
        ThemedPage {
            SongList(
                songs = songs,
                currentSongId = uiState.currentSong?.id,
                isPlaying = uiState.isPlaying,
                favoriteIds = uiState.favoriteIds,
                cb = cb,
                onAddToPlaylist = addTo,
                onCreatePlaylistWithSong = createFor,
                headerItems = 1,
                header = {
                    item(key = "page_title") {
                        PageTitle(title, subtitle, onBack)
                        if (songs.isEmpty()) {
                            Text(emptyText, color = Color.White.copy(alpha = 0.55f), fontSize = 13.sp, modifier = Modifier.padding(16.dp))
                        }
                    }
                }
            )
        }
    }
}

// ───────────────────────────── Playlists ─────────────────────────────

@Composable
fun PlaylistsScreen(uiState: PlayerUiState, cb: LibraryCallbacks, onBack: () -> Unit) {
    val theme = LocalHeaderTheme.current
    var openId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    ThemedPage {
        Box(Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 12.dp, end = 16.dp, top = 4.dp,
                    bottom = LocalBottomInset.current + 12.dp
                )
            ) {
                item(key = "page_title") {
                    PageTitle(
                        "Playlists", "${uiState.playlists.size} playlists", onBack,
                        trailing = {
                            Row(
                                Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(theme.accent.copy(alpha = 0.20f))
                                    .border(BorderStroke(1.dp, theme.accent.copy(alpha = 0.5f)), RoundedCornerShape(16.dp))
                                    .clickable { showCreate = true }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Add, null, tint = theme.accent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("NEW", color = theme.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    )
                    if (uiState.playlists.isEmpty()) {
                        Text(
                            "No playlists yet. Tap NEW to make one, then add songs from any song's ⋮ menu.",
                            color = Color.White.copy(alpha = 0.55f), fontSize = 13.sp, modifier = Modifier.padding(16.dp)
                        )
                    }
                }

                uiState.playlists.forEach { p ->
                    val open = p.id == openId
                    val pSongs = if (open) cb.songsInPlaylist(p) else emptyList()
                    val group = SongGroup("pl_${p.id}", p.name, songsLabel(p.songIds.size), if (open) pSongs else emptyList())

                    item(key = "p_${p.id}") {
                        GroupHeader(
                            group = group,
                            open = open,
                            circle = false,
                            icon = Icons.AutoMirrored.Filled.QueueMusic,
                            onClick = { openId = if (open) null else p.id }
                        )
                    }
                    if (open) {
                        if (pSongs.isEmpty()) {
                            item(key = "e_${p.id}") {
                                Text("No songs in this playlist yet.", color = Color.White.copy(alpha = 0.55f), modifier = Modifier.padding(start = 20.dp, top = 8.dp, bottom = 8.dp))
                            }
                        }
                        items(pSongs, key = { "s_${p.id}_${it.id}" }) { song ->
                            val active = song.id == uiState.currentSong?.id
                            Box(Modifier.padding(start = 10.dp)) {
                                SongRow(
                                    song = song,
                                    isActive = active,
                                    isPlaying = active && uiState.isPlaying,
                                    onClick = { cb.onSongClick(song, pSongs) },
                                    isFavorite = uiState.favoriteIds.contains(song.id),
                                    onToggleFavorite = { cb.onToggleFavorite(song.id) },
                                    onRemoveFromPlaylist = { cb.onRemoveFromPlaylist(p.id, song.id) }
                                )
                            }
                        }
                        item(key = "d_${p.id}") {
                            Row(
                                Modifier
                                    .padding(start = 10.dp, top = 6.dp, bottom = 10.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFFFF6B6B).copy(alpha = 0.14f))
                                    .clickable { cb.onDeletePlaylist(p.id); openId = null }
                                    .padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Delete, null, tint = Color(0xFFFF8A8A), modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Delete playlist", color = Color(0xFFFF8A8A), fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
            SlickScrollbar(listState, Modifier.align(Alignment.CenterEnd)) { "" }
        }
    }

    if (showCreate) {
        NewPlaylistDialog(onCreate = { cb.onCreatePlaylist(it) }, onDismiss = { showCreate = false })
    }
}
