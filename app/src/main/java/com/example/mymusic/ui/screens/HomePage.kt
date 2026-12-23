
package com.example.mymusic.ui.screens

import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.ui.graphics.vector.ImageVector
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults.SecondaryIndicator
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.mymusic.R
import com.example.mymusic.Song
import com.example.mymusic.ui.ArtworkResolver
import com.example.mymusic.ui.LibraryTab
import com.example.mymusic.ui.PlayerUiState
import com.example.mymusic.ui.Playlist
import com.example.mymusic.ui.PlaybackMode
import com.example.mymusic.ui.SortOption
import java.util.Locale

@Composable
fun HomeScreen(
    uiState: PlayerUiState,
    selectedTab: LibraryTab,
    onTabSelect: (LibraryTab) -> Unit,
    onSongClick: (Song, List<Song>) -> Unit,
    onSortChange: (SortOption) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onCreatePlaylistWithSong: (String, Long) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onAddToPlaylist: (Long, Long) -> Unit,
    onRemoveFromPlaylist: (Long, Long) -> Unit,
    songsInPlaylist: (Playlist) -> List<Song>
) {
    val songs = uiState.songs
    val favorites = remember(songs, uiState.favoriteIds) {
        songs.filter { uiState.favoriteIds.contains(it.id) }
    }
    val albums = remember(songs) {
        songs.groupBy { it.albumName.ifBlank { "Unknown Album" } }
    }
    val artists = remember(songs) {
        songs.groupBy { it.artist.ifBlank { "Unknown Artist" } }
    }

    var showSortMenu by remember { mutableStateOf(false) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    var addSongTarget by remember { mutableStateOf<Song?>(null) }
    var createForSong by remember { mutableStateOf<Song?>(null) }
    var newPlaylistForSongName by remember { mutableStateOf("") }
    var selectedPlaylistId by remember { mutableStateOf<Long?>(null) }

    val header = LocalHeaderTheme.current

    // Main screen background
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF191A1E),
                        Color(0xFF0F1012),
                        Color(0xFF0B0C0E)
                    )
                )
            )
    ) {

        // HEADER + SHORTCUTS WITH CONTINUOUS THEME GRADIENT
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to header.band,
                            0.35f to header.band.copy(alpha = 0.85f),
                            0.70f to header.band.copy(alpha = 0.45f),
                            1.0f to Color(0xFF0F1012)
                        )
                    )
                )
        ) {

            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 20.dp,
                        end = 20.dp,
                        top = 22.dp,
                        bottom = 12.dp
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Your Library",
                        color = header.accent,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(Modifier.height(2.dp))

                    Text(
                        text = "Local music on this device",
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 13.sp
                    )
                }

                Box {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.08f),
                        modifier = Modifier.clickable {
                            showSortMenu = true
                        }
                    ) {
                        Row(
                            Modifier.padding(
                                horizontal = 10.dp,
                                vertical = 8.dp
                            ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Sort",
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 12.sp
                            )

                            Icon(
                                Icons.Default.ArrowDropDown,
                                contentDescription = "Sort",
                                tint = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false }
                    ) {
                        SortOption.entries.forEach { opt ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        opt.label +
                                                if (opt == uiState.sortOption) "  ✓" else ""
                                    )
                                },
                                onClick = {
                                    onSortChange(opt)
                                    showSortMenu = false
                                }
                            )
                        }
                    }
                }
            }

            // Compact theme-based shortcut cards
            LibraryCards(
                onTabSelect = onTabSelect,
                themeColor = header.band
            )

            Spacer(Modifier.height(14.dp))
        }

        // CATEGORY TABS
        ScrollableTabRow(
            selectedTabIndex = LibraryTab.entries.indexOf(selectedTab),
            containerColor = Color.Transparent,
            contentColor = Color.White,
            edgePadding = 12.dp,
            indicator = { tabPositions ->
                val idx = LibraryTab.entries.indexOf(selectedTab)
                if (idx in tabPositions.indices) {
                    SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[idx]),
                        color = header.accent
                    )
                }
            },
            divider = {}
        ) {
            LibraryTab.entries.forEach { tab ->
                Tab(
                    selected = selectedTab == tab,
                    onClick = { onTabSelect(tab) },
                    text = {
                        Text(
                            tab.label,
                            color = if (selectedTab == tab)
                                header.accent
                            else
                                Color.White.copy(alpha = 0.6f),
                            maxLines = 1
                        )
                    }
                )
            }
        }

        // CONTENT
        when {
            uiState.isLoading -> {
                Box(
                    Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Color.White)
                }
            }

            songs.isEmpty() -> {
                EmptyState(
                    title = "No music found",
                    subtitle = "Add audio files to this device, then reopen the app."
                )
            }

            else -> {
                when (selectedTab) {

                    LibraryTab.SONGS -> SongList(
                        songs = songs,
                        currentSongId = uiState.currentSong?.id,
                        isPlaying = uiState.isPlaying,
                        onSongClick = { song -> onSongClick(song, songs) },
                        onAddToPlaylist = { addSongTarget = it },
                        onCreatePlaylistWithSong = { createForSong = it }
                    )

                    LibraryTab.FAVORITES -> {
                        if (favorites.isEmpty()) {
                            EmptyState(
                                "No favorites yet",
                                "Tap the heart on Now Playing to save songs here."
                            )
                        } else {
                            SongList(
                                songs = favorites,
                                currentSongId = uiState.currentSong?.id,
                                isPlaying = uiState.isPlaying,
                                onSongClick = { song ->
                                    onSongClick(song, favorites)
                                },
                                onAddToPlaylist = { addSongTarget = it },
                                onCreatePlaylistWithSong = { createForSong = it }
                            )
                        }
                    }

                    LibraryTab.ALBUMS -> GroupedList(
                        groups = albums,
                        currentSongId = uiState.currentSong?.id,
                        isPlaying = uiState.isPlaying,
                        onSongClick = { song, groupSongs ->
                            onSongClick(song, groupSongs)
                        },
                        onAddToPlaylist = { addSongTarget = it },
                        onCreatePlaylistWithSong = { createForSong = it }
                    )

                    LibraryTab.ARTISTS -> GroupedList(
                        groups = artists,
                        currentSongId = uiState.currentSong?.id,
                        isPlaying = uiState.isPlaying,
                        onSongClick = { song, groupSongs ->
                            onSongClick(song, groupSongs)
                        },
                        onAddToPlaylist = { addSongTarget = it },
                        onCreatePlaylistWithSong = { createForSong = it }
                    )

                    LibraryTab.RECENT -> {
                        val recent = uiState.recentlyPlayed

                        if (recent.isEmpty()) {
                            EmptyState(
                                "No recent plays",
                                "Songs you play will appear here (last 150)."
                            )
                        } else {
                            SongList(
                                songs = recent,
                                currentSongId = uiState.currentSong?.id,
                                isPlaying = uiState.isPlaying,
                                onSongClick = { song ->
                                    onSongClick(song, recent)
                                },
                                onAddToPlaylist = { addSongTarget = it },
                                onCreatePlaylistWithSong = { createForSong = it }
                            )
                        }
                    }

                    LibraryTab.PLAYLISTS -> PlaylistsPanel(
                        playlists = uiState.playlists,
                        selectedPlaylistId = selectedPlaylistId,
                        onSelect = {
                            selectedPlaylistId =
                                if (selectedPlaylistId == it) null else it
                        },
                        onCreate = { showCreatePlaylist = true },
                        onDelete = {
                            onDeletePlaylist(it)
                            if (selectedPlaylistId == it) {
                                selectedPlaylistId = null
                            }
                        },
                        songsInPlaylist = songsInPlaylist,
                        currentSongId = uiState.currentSong?.id,
                        isPlaying = uiState.isPlaying,
                        onSongClick = onSongClick,
                        onRemoveFromPlaylist = onRemoveFromPlaylist
                    )
                }
            }
        }
    }

    // CREATE PLAYLIST DIALOG
    if (showCreatePlaylist) {
        AlertDialog(
            onDismissRequest = {
                showCreatePlaylist = false
                newPlaylistName = ""
            },
            containerColor = Color(0xFF1D1F24),
            title = { Text("New playlist", color = Color.White) },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    singleLine = true,
                    placeholder = { Text("Playlist name") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color.White.copy(alpha = 0.4f),
                        unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                        cursorColor = Color.White,
                        focusedContainerColor = Color(0xFF23252A),
                        unfocusedContainerColor = Color(0xFF23252A)
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCreatePlaylist(newPlaylistName)
                        newPlaylistName = ""
                        showCreatePlaylist = false
                    }
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showCreatePlaylist = false
                        newPlaylistName = ""
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    // ADD TO PLAYLIST DIALOG
    if (addSongTarget != null) {
        val target = addSongTarget!!

        AlertDialog(
            onDismissRequest = { addSongTarget = null },
            containerColor = Color(0xFF1D1F24),
            title = { Text("Add to playlist", color = Color.White) },
            text = {
                if (uiState.playlists.isEmpty()) {
                    Text(
                        "No playlists yet. Create one from the Playlists tab.",
                        color = Color.White.copy(alpha = 0.75f)
                    )
                } else {
                    Column {
                        uiState.playlists.forEach { p ->
                            Text(
                                p.name,
                                color = Color.White,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onAddToPlaylist(p.id, target.id)
                                        addSongTarget = null
                                    }
                                    .padding(vertical = 10.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { addSongTarget = null }) {
                    Text("Close")
                }
            }
        )
    }

    // CREATE PLAYLIST WITH SONG DIALOG
    if (createForSong != null) {
        val song = createForSong!!

        AlertDialog(
            onDismissRequest = {
                createForSong = null
                newPlaylistForSongName = ""
            },
            containerColor = Color(0xFF1D1F24),
            title = { Text("Create playlist", color = Color.White) },
            text = {
                Column {
                    Text(
                        "A new playlist will be created with \"${song.title}\" added immediately.",
                        color = Color.White.copy(alpha = 0.75f),
                        fontSize = 12.sp
                    )

                    Spacer(Modifier.height(10.dp))

                    OutlinedTextField(
                        value = newPlaylistForSongName,
                        onValueChange = { newPlaylistForSongName = it },
                        singleLine = true,
                        placeholder = { Text("Playlist name") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color.White.copy(alpha = 0.4f),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                            cursorColor = Color.White,
                            focusedContainerColor = Color(0xFF23252A),
                            unfocusedContainerColor = Color(0xFF23252A)
                        )
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCreatePlaylistWithSong(
                            newPlaylistForSongName.trim(),
                            song.id
                        )
                        newPlaylistForSongName = ""
                        createForSong = null
                    }
                ) {
                    Text("Create & add")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        createForSong = null
                        newPlaylistForSongName = ""
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

// THEME-BASED LIBRARY SHORTCUTS
@Composable
private fun LibraryCards(
    onTabSelect: (LibraryTab) -> Unit,
    themeColor: Color
) {
    val deep = lerp(themeColor, Color.Black, 0.25f)
    val medium = themeColor
    val light = lerp(themeColor, Color.White, 0.18f)
    val lighter = lerp(themeColor, Color.White, 0.28f)

    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        LibraryCard(
            "Favourites",
            Icons.Default.Favorite,
            deep,
            medium,
            Modifier.weight(1f)
        ) {
            onTabSelect(LibraryTab.FAVORITES)
        }

        LibraryCard(
            "Playlists",
            Icons.AutoMirrored.Filled.QueueMusic,
            medium,
            light,
            Modifier.weight(1f)
        ) {
            onTabSelect(LibraryTab.PLAYLISTS)
        }

        LibraryCard(
            "Recent",
            Icons.Default.History,
            light,
            lighter,
            Modifier.weight(1f)
        ) {
            onTabSelect(LibraryTab.RECENT)
        }
    }
}

@Composable
private fun LibraryCard(
    label: String,
    icon: ImageVector,
    start: Color,
    end: Color,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(start, end)
                )
            )
            .clickable(onClick = onClick)
            .padding(
                horizontal = 11.dp,
                vertical = 9.dp
            )
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(21.dp)
        )

        Spacer(Modifier.height(5.dp))

        Text(
            label,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SongList(
    songs: List<Song>,
    currentSongId: Long?,
    isPlaying: Boolean,
    onSongClick: (Song) -> Unit,
    modifier: Modifier = Modifier,
    onAddToPlaylist: ((Song) -> Unit)? = null,
    onCreatePlaylistWithSong: ((Song) -> Unit)? = null
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
    ) {
        items(songs, key = { it.id }) { song ->
            val active = song.id == currentSongId

            SongRow(
                song = song,
                isActive = active,
                isPlaying = active && isPlaying,
                onClick = { onSongClick(song) },
                onAddToPlaylist = onAddToPlaylist?.let { cb -> { cb(song) } },
                onCreatePlaylistWithSong = onCreatePlaylistWithSong?.let { cb -> { cb(song) } }
            )
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
fun SongRow(
    song: Song,
    isActive: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onAddToPlaylist: (() -> Unit)? = null,
    onCreatePlaylistWithSong: (() -> Unit)? = null,
    onRemoveFromPlaylist: (() -> Unit)? = null
) {
    var showRowMenu by remember { mutableStateOf(false) }
    val header = LocalHeaderTheme.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (isActive) header.band.copy(alpha = 0.45f)
                else Color.Transparent
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box {
            AsyncImage(
                model = ArtworkResolver.modelFor(song),
                contentDescription = "Album art",
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF2A2B30)),
                contentScale = ContentScale.Crop,
                fallback = painterResource(ArtworkResolver.fallbackFor(song)),
                error = painterResource(ArtworkResolver.fallbackFor(song))
            )
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                color = if (isActive) header.accent
                else Color.White.copy(alpha = 0.95f),
                fontSize = 15.sp,
                fontWeight = if (isActive) FontWeight.SemiBold
                else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(3.dp))

            Text(
                text = song.artist.ifBlank { "Unknown Artist" },
                color = Color.White.copy(alpha = 0.58f),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.width(8.dp))

        Text(
            text = formatDuration(song.durationMs),
            color = Color.White.copy(alpha = 0.45f),
            fontSize = 12.sp
        )

        if (isActive) {
            Spacer(Modifier.width(8.dp))

            Text(
                text = if (isPlaying) "PLAYING" else "PAUSED",
                color = Color.White.copy(alpha = 0.75f),
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.6.sp
            )
        }

        IconButton(
            onClick = { showRowMenu = true },
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                Icons.Default.MoreVert,
                contentDescription = "Song options",
                tint = Color.White.copy(alpha = 0.7f),
                modifier = Modifier.size(18.dp)
            )
        }

        if (showRowMenu) {
            SongMenuSheet(
                song = song,
                onDismiss = { showRowMenu = false },
                onAddToPlaylist = onAddToPlaylist,
                items = listOfNotNull(
                    onCreatePlaylistWithSong?.let {
                        SheetItem(
                            Icons.Default.Add,
                            "New playlist with this song",
                            it
                        )
                    }
                )
            )
        }

        if (onRemoveFromPlaylist != null) {
            IconButton(
                onClick = onRemoveFromPlaylist,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Remove from playlist",
                    tint = Color.White.copy(alpha = 0.65f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun GroupedList(
    groups: Map<String, List<Song>>,
    currentSongId: Long?,
    isPlaying: Boolean,
    onSongClick: (Song, List<Song>) -> Unit,
    onAddToPlaylist: ((Song) -> Unit)? = null,
    onCreatePlaylistWithSong: ((Song) -> Unit)? = null
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
    ) {
        groups.entries
            .sortedBy { it.key.lowercase(Locale.getDefault()) }
            .forEach { (name, groupSongs) ->

                item(key = "header_$name") {
                    val header = LocalHeaderTheme.current

                    Text(
                        text = name,
                        color = header.accent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        header.band,
                                        header.band.copy(alpha = 0.15f)
                                    )
                                )
                            )
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }

                items(groupSongs, key = { "${name}_${it.id}" }) { song ->
                    val active = song.id == currentSongId

                    SongRow(
                        song = song,
                        isActive = active,
                        isPlaying = active && isPlaying,
                        onClick = { onSongClick(song, groupSongs) },
                        onAddToPlaylist = onAddToPlaylist?.let { cb -> { cb(song) } },
                        onCreatePlaylistWithSong = onCreatePlaylistWithSong?.let { cb -> { cb(song) } }
                    )
                }
            }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
fun MiniPlayerBar(
    song: Song?,
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
    onOpenPlayer: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (song == null) return

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .clickable(onClick = onOpenPlayer),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF1D1F24),
        tonalElevation = 2.dp,
        shadowElevation = 6.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = ArtworkResolver.modelFor(song),
                contentDescription = "Album art",
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF2A2B30)),
                contentScale = ContentScale.Crop,
                fallback = painterResource(ArtworkResolver.fallbackFor(song)),
                error = painterResource(ArtworkResolver.fallbackFor(song))
            )

            Spacer(Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    color = Color.White,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.Medium
                )

                Text(
                    text = song.artist.ifBlank { "Unknown Artist" },
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onPlayPause,
                modifier = Modifier.size(44.dp)
            ) {
                if (isPlaying) {
                    Icon(
                        painter = painterResource(R.drawable.pause),
                        contentDescription = "Pause",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Play",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyState(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Text(
                "♪",
                color = Color.White.copy(alpha = 0.35f),
                fontSize = 40.sp
            )

            Spacer(Modifier.height(12.dp))

            Text(
                title,
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(Modifier.height(6.dp))

            Text(
                subtitle,
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 13.sp,
                lineHeight = 18.sp,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }
    }
}

fun formatDuration(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val m = total / 60
    val s = total % 60
    return String.format(Locale.getDefault(), "%d:%02d", m, s)
}

@Composable
private fun PlaylistsPanel(
    playlists: List<Playlist>,
    selectedPlaylistId: Long?,
    onSelect: (Long) -> Unit,
    onCreate: () -> Unit,
    onDelete: (Long) -> Unit,
    songsInPlaylist: (Playlist) -> List<Song>,
    currentSongId: Long?,
    isPlaying: Boolean,
    onSongClick: (Song, List<Song>) -> Unit,
    onRemoveFromPlaylist: (Long, Long) -> Unit
) {
    Column(Modifier.fillMaxSize()) {

        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Your playlists",
                color = LocalHeaderTheme.current.accent,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color.White.copy(alpha = 0.1f),
                modifier = Modifier.clickable(onClick = onCreate)
            ) {
                Row(
                    Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )

                    Spacer(Modifier.width(4.dp))

                    Text(
                        "New",
                        color = Color.White,
                        fontSize = 12.sp
                    )
                }
            }
        }

        if (playlists.isEmpty()) {
            EmptyState(
                "No playlists yet",
                "Create a playlist and add songs from the Songs list (+)."
            )
            return
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(playlists, key = { it.id }) { p ->
                val selected = p.id == selectedPlaylistId

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (selected)
                        Color.White.copy(alpha = 0.18f)
                    else
                        Color.White.copy(alpha = 0.07f),
                    modifier = Modifier.clickable {
                        onSelect(p.id)
                    }
                ) {
                    Text(
                        p.name,
                        color = Color.White,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(
                            horizontal = 14.dp,
                            vertical = 9.dp
                        )
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        val selected = playlists.find {
            it.id == selectedPlaylistId
        }

        if (selected == null) {
            Box(
                Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Select a playlist to view its songs.",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 13.sp
                )
            }
        } else {
            val pSongs = songsInPlaylist(selected)

            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    pSongs.size.toString() + " songs",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = { onDelete(selected.id) }
                ) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Delete playlist",
                        tint = Color.White.copy(alpha = 0.7f)
                    )
                }
            }

            if (pSongs.isEmpty()) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "No songs in this playlist yet.",
                        color = Color.White.copy(alpha = 0.6f)
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(
                        horizontal = 12.dp,
                        vertical = 6.dp
                    )
                ) {
                    items(pSongs, key = { it.id }) { song ->
                        val active = song.id == currentSongId

                        SongRow(
                            song = song,
                            isActive = active,
                            isPlaying = active && isPlaying,
                            onClick = {
                                onSongClick(song, pSongs)
                            },
                            onRemoveFromPlaylist = {
                                onRemoveFromPlaylist(selected.id, song.id)
                            }
                        )
                    }

                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Preview(
    name = "Home Screen - Library",
    showBackground = true,
    backgroundColor = 0xFF0B0C0E,
    showSystemUi = true,
    device = "spec:width=393dp,height=852dp,dpi=440"
)
@Composable
private fun HomeScreenPreview() {

    val previewSongs = listOf(
        Song(
            id = 1L,
            title = "Midnight City",
            artist = "M83",
            albumid = 1L,
            durationMs = 240000L,
            albumName = "Hurry Up, We're Dreaming",
            dateAddedSec = 1735000000L
        ),
        Song(
            id = 2L,
            title = "Outro",
            artist = "M83",
            albumid = 1L,
            durationMs = 245000L,
            albumName = "Hurry Up, We're Dreaming",
            dateAddedSec = 1735000000L
        ),
        Song(
            id = 3L,
            title = "Instant Crush",
            artist = "Daft Punk",
            albumid = 2L,
            durationMs = 337000L,
            albumName = "Random Access Memories",
            dateAddedSec = 1735000000L
        ),
        Song(
            id = 4L,
            title = "Get Lucky",
            artist = "Daft Punk",
            albumid = 2L,
            durationMs = 369000L,
            albumName = "Random Access Memories",
            dateAddedSec = 1735000000L
        ),
        Song(
            id = 5L,
            title = "Blinding Lights",
            artist = "The Weeknd",
            albumid = 3L,
            durationMs = 200000L,
            albumName = "After Hours",
            dateAddedSec = 1735000000L
        )
    )

    val previewState = PlayerUiState(
        songs = previewSongs,
        currentSong = previewSongs[0],
        isPlaying = true,
        positionMs = 65000L,
        durationMs = 240000L,
        favoriteIds = setOf(1L, 3L),
        recentlyPlayed = previewSongs.take(3),
        playlists = emptyList(),
        sortOption = SortOption.TITLE_ASC,
        isLoading = false
    )

    HomeScreen(
        uiState = previewState,
        selectedTab = LibraryTab.SONGS,     //Tab select change as neesed for preview.
        onTabSelect = {},
        onSongClick = { _, _ -> },
        onSortChange = {},
        onCreatePlaylist = {},
        onCreatePlaylistWithSong = { _, _ -> },
        onDeletePlaylist = {},
        onAddToPlaylist = { _, _ -> },
        onRemoveFromPlaylist = { _, _ -> },
        songsInPlaylist = { emptyList() }
    )
}
