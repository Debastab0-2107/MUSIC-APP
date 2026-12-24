package com.example.mymusic.ui.screens

import androidx.compose.material3.ButtonDefaults
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.mymusic.Song
import com.example.mymusic.ui.ArtworkResolver
import com.example.mymusic.ui.PlayerUiState
import com.example.mymusic.ui.Playlist
import com.example.mymusic.ui.SortOption
import java.util.Locale

/** Everything the library pages can do, bundled so it can be handed around easily. */
class LibraryCallbacks(
    val onSongClick: (Song, List<Song>) -> Unit,
    val onToggleFavorite: (Long) -> Unit,
    val onSortChange: (SortOption) -> Unit,
    val onCreatePlaylist: (String) -> Unit,
    val onCreatePlaylistWithSong: (String, Long) -> Unit,
    val onDeletePlaylist: (Long) -> Unit,
    val onAddToPlaylist: (Long, Long) -> Unit,
    val onRemoveFromPlaylist: (Long, Long) -> Unit,
    val songsInPlaylist: (Playlist) -> List<Song>,
    val onSongsDeleted: (List<Long>) -> Unit
)


/**
 * Frosted-glass look: a see-through white fill that is a little brighter at the top,
 * and a thin white edge. Pass a [tint] to colour the glass (the playing song uses the theme colour).
 */
fun Modifier.glass(
    shape: Shape,
    tint: Color = Color.White,
    fill: Float = 0.12f,
    borderAlpha: Float = 0.40f,
    borderTint: Color = Color.White
): Modifier = this
    .clip(shape)
    .background(Brush.verticalGradient(listOf(tint.copy(alpha = fill * 1.6f), tint.copy(alpha = fill * 0.55f))))
    .border(
        BorderStroke(
            1.dp,
            Brush.verticalGradient(listOf(borderTint.copy(alpha = borderAlpha), borderTint.copy(alpha = borderAlpha * 0.3f)))
        ),
        shape
    )

// ───────────────────────────── Home ─────────────────────────────

@Composable
fun HomeScreen(
    uiState: PlayerUiState,
    cb: LibraryCallbacks,
    onOpenFavorites: () -> Unit,
    onOpenPlaylists: () -> Unit,
    onOpenRecent: () -> Unit,
    onOpenSelect: () -> Unit
) {
    val songs = uiState.songs
    val favorites = remember(songs, uiState.favoriteIds) {
        songs.filter { uiState.favoriteIds.contains(it.id) }
    }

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
                headerItems = 3,
                header = {
                    item(key = "home_title") {
                        PageTitle(
                            title = "Music Library",
                            subtitle = "Local Music on Device • ${songs.size} tracks",
                            onBack = null,
                            trailing = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    SortPill(uiState.sortOption, cb.onSortChange)
                                    Spacer(Modifier.width(8.dp))
                                    GlassIconButton(Icons.Default.Checklist, "Select songs", onOpenSelect)
                                }
                            }
                        )
                    }
                    item(key = "home_cards") {
                        ShortcutCards(
                            favorites = favorites,
                            playlistCount = uiState.playlists.size,
                            recentCount = uiState.recentlyPlayed.size,
                            onFavorites = onOpenFavorites,
                            onPlaylists = onOpenPlaylists,
                            onRecent = onOpenRecent
                        )
                    }
                    item(key = "home_all") {
                        Text(
                            "All Songs",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(start = 8.dp, top = 22.dp, bottom = 8.dp)
                        )
                        if (uiState.isLoading) {
                            Hint("Loading your music…")
                        } else if (songs.isEmpty()) {
                            Hint("No music found. Add audio files to this device, then reopen the app.")
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun Hint(text: String) {
    Text(
        text,
        color = Color.White.copy(alpha = 0.55f),
        fontSize = 13.sp,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
    )
}

/** Black page with a soft glow of the theme colour at the top. */
@Composable
fun ThemedPage(content: @Composable () -> Unit) {
    val theme = LocalHeaderTheme.current
    Box(Modifier.fillMaxSize().background(Color(0xFF050506))) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(360.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(theme.band.copy(alpha = 0.55f), theme.band.copy(alpha = 0.18f), Color.Transparent)
                    )
                )
        )
        content()
    }
}

/** Big title with an optional back arrow and a right-hand extra. */
@Composable
fun PageTitle(
    title: String,
    subtitle: String,
    onBack: (() -> Unit)?,
    trailing: (@Composable () -> Unit)? = null
) {
    val theme = LocalHeaderTheme.current
    Row(
        Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White)
            }
        } else {
            Spacer(Modifier.width(8.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = Color.White.copy(alpha = 0.62f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
            Spacer(Modifier.width(8.dp))
        }
    }
}

/** Round glass button with an icon. */
@Composable
fun GlassIconButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    val theme = LocalHeaderTheme.current
    Box(
        Modifier
            .size(44.dp)
            .glass(CircleShape, tint = Color.White, fill = 0.12f, borderAlpha = 0.45f)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, description, tint = theme.accent, modifier = Modifier.size(22.dp))
    }
}

/** Sort is just a symbol now; tap it to pick the order. */
@Composable
fun SortPill(current: SortOption, onChange: (SortOption) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        GlassIconButton(Icons.AutoMirrored.Filled.Sort, "Sort") { open = true }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            SortOption.entries.forEach { opt ->
                DropdownMenuItem(
                    text = { Text(opt.label + if (opt == current) "  ✓" else "") },
                    onClick = { onChange(opt); open = false }
                )
            }
        }
    }
}

// ─────────────────────── Favourites / Playlist / Recent cards ───────────────────────

@Composable
private fun ShortcutCards(
    favorites: List<Song>,
    playlistCount: Int,
    recentCount: Int,
    onFavorites: () -> Unit,
    onPlaylists: () -> Unit,
    onRecent: () -> Unit
) {
    val theme = LocalHeaderTheme.current
    val cardShape = RoundedCornerShape(22.dp)
    val cardBrush = Brush.linearGradient(
        listOf(lerp(theme.band, Color.Black, 0.15f), lerp(theme.band, Color.Black, 0.65f))
    )

    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
        // Each column is half the width; using it as the height keeps the Favorites card square.
        val side = ((maxWidth - 10.dp) / 2).coerceAtLeast(150.dp)
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Square Favourites card with a fan of covers.
            Column(
                Modifier
                    .weight(1f)
                    .height(side)
                    .clip(cardShape)
                    .background(cardBrush)
                    .glass(cardShape, fill = 0.10f, borderAlpha = 0.45f)
                    .clickable(onClick = onFavorites)
                    .padding(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(theme.accent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Favorite, null, tint = theme.accent, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Favorites", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text("${favorites.size} songs", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.weight(1f))
                Box(Modifier.fillMaxWidth().height(70.dp), contentAlignment = Alignment.BottomCenter) {
                    val shown = favorites.take(3)
                    if (shown.isEmpty()) {
                        Icon(Icons.Default.FavoriteBorder, null, tint = theme.accent.copy(alpha = 0.35f), modifier = Modifier.size(44.dp))
                    } else {
                        val tilts = listOf(-12f, 0f, 12f)
                        val shifts = listOf((-34).dp, 0.dp, 34.dp)
                        val slots = when (shown.size) { 1 -> listOf(1); 2 -> listOf(0, 2); else -> listOf(0, 1, 2) }
                        // Side covers first, so the middle one sits on top.
                        shown.indices.sortedBy { if (slots[it] == 1) 1 else 0 }.forEach { i ->
                            val slot = slots[i]
                            Cover(
                                song = shown[i],
                                size = 54.dp,
                                corner = 10.dp,
                                modifier = Modifier
                                    .offset(x = shifts[slot])
                                    .rotate(tilts[slot])
                            )
                        }
                    }
                }
            }

            // Playlist and Recent stacked.
            Column(Modifier.weight(1f).height(side), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SmallCard(Icons.AutoMirrored.Filled.QueueMusic, "Playlist", "$playlistCount", cardBrush, Modifier.weight(1f), onPlaylists)
                SmallCard(Icons.Default.History, "Recent", "$recentCount", cardBrush, Modifier.weight(1f), onRecent)
            }
        }
    }
}

@Composable
private fun SmallCard(
    icon: ImageVector,
    label: String,
    count: String,
    brush: Brush,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val theme = LocalHeaderTheme.current
    val shape = RoundedCornerShape(22.dp)
    Row(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(brush)
            .glass(shape, fill = 0.10f, borderAlpha = 0.45f)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = theme.accent, modifier = Modifier.size(26.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(label, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(count, color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = theme.accent, modifier = Modifier.size(22.dp))
    }
}

@Composable
fun Cover(song: Song, size: androidx.compose.ui.unit.Dp, corner: androidx.compose.ui.unit.Dp, modifier: Modifier = Modifier, circle: Boolean = false) {
    AsyncImage(
        model = ArtworkResolver.modelFor(song),
        contentDescription = "Album art",
        modifier = modifier
            .size(size)
            .clip(if (circle) CircleShape else RoundedCornerShape(corner))
            .background(Color(0xFF2A2B30)),
        contentScale = ContentScale.Crop,
        fallback = painterResource(ArtworkResolver.fallbackFor(song)),
        error = painterResource(ArtworkResolver.fallbackFor(song))
    )
}

// ───────────────────────────── Song list ─────────────────────────────

/**
 * A list of songs with the slick scroll handle on the right.
 * [header] adds extra items above the songs; say how many in [headerItems] so the letter bubble is right.
 */
@Composable
fun SongList(
    songs: List<Song>,
    currentSongId: Long?,
    isPlaying: Boolean,
    favoriteIds: Set<Long>,
    cb: LibraryCallbacks,
    modifier: Modifier = Modifier,
    onAddToPlaylist: ((Song) -> Unit)? = null,
    onCreatePlaylistWithSong: ((Song) -> Unit)? = null,
    playQueue: List<Song> = songs,
    headerItems: Int = 0,
    header: (LazyListScope.() -> Unit)? = null
) {
    val listState = rememberLazyListState()
    Box(modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 12.dp, end = 16.dp, top = 4.dp,
                bottom = LocalBottomInset.current + 12.dp
            )
        ) {
            header?.invoke(this)
            items(songs, key = { it.id }) { song ->
                val active = song.id == currentSongId
                SongRow(
                    song = song,
                    isActive = active,
                    isPlaying = active && isPlaying,
                    onClick = { cb.onSongClick(song, playQueue) },
                    isFavorite = favoriteIds.contains(song.id),
                    onToggleFavorite = { cb.onToggleFavorite(song.id) },
                    onAddToPlaylist = onAddToPlaylist?.let { f -> { f(song) } },
                    onCreatePlaylistWithSong = onCreatePlaylistWithSong?.let { f -> { f(song) } }
                )
            }
        }
        SlickScrollbar(
            state = listState,
            modifier = Modifier.align(Alignment.CenterEnd),
            label = { index ->
                songs.getOrNull(index - headerItems)?.title?.trim()?.firstOrNull()
                    ?.uppercaseChar()?.toString().orEmpty()
            }
        )
    }
}

@Composable
fun SongRow(
    song: Song,
    isActive: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    onAddToPlaylist: (() -> Unit)? = null,
    onCreatePlaylistWithSong: (() -> Unit)? = null,
    onRemoveFromPlaylist: (() -> Unit)? = null
) {
    var showMenu by remember { mutableStateOf(false) }
    val theme = LocalHeaderTheme.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .then(
                if (isActive) Modifier.glass(RoundedCornerShape(18.dp), tint = theme.accent, fill = 0.20f, borderAlpha = 0.65f, borderTint = theme.accent)
                else Modifier.glass(RoundedCornerShape(18.dp), tint = Color.White, fill = 0.08f, borderAlpha = 0f)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Cover(song, 56.dp, 12.dp)
        Spacer(Modifier.width(12.dp))

        Column(Modifier.weight(1f)) {
            Text(
                song.title,
                color = if (isActive) theme.accent else Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                "${song.artist.ifBlank { "Unknown Artist" }} (${formatDuration(song.durationMs)})",
                color = Color.White.copy(alpha = 0.58f),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (isActive) {
            PlayingBars(isPlaying, theme.accent, Modifier.padding(horizontal = 6.dp).size(width = 18.dp, height = 16.dp))
        }

        if (onToggleFavorite != null) {
            IconButton(onClick = onToggleFavorite, modifier = Modifier.size(38.dp)) {
                Icon(
                    if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = if (isFavorite) theme.accent else Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        if (onRemoveFromPlaylist != null) {
            IconButton(onClick = onRemoveFromPlaylist, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Default.Delete, "Remove from playlist", tint = Color.White.copy(alpha = 0.65f), modifier = Modifier.size(20.dp))
            }
        }

        IconButton(onClick = { showMenu = true }, modifier = Modifier.size(38.dp)) {
            Icon(Icons.Default.MoreVert, "Song options", tint = Color.White.copy(alpha = 0.75f), modifier = Modifier.size(20.dp))
        }

        if (showMenu) {
            SongMenuSheet(
                song = song,
                onDismiss = { showMenu = false }
            )
        }
    }
}

// ───────────────────────────── Playlist dialogs ─────────────────────────────

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedBorderColor = Color.White.copy(alpha = 0.4f),
    unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
    cursorColor = Color.White,
    focusedContainerColor = Color(0xFF23252A),
    unfocusedContainerColor = Color(0xFF23252A)
)

/**
 * Holds the two song dialogs ("Add to playlist" and "New playlist with this song")
 * so every list page can open them with the same two functions.
 */
@Composable
fun PlaylistDialogHost(
    playlists: List<Playlist>,
    cb: LibraryCallbacks,
    content: @Composable (addTo: (Song) -> Unit, createFor: (Song) -> Unit) -> Unit
) {
    var addTarget by remember { mutableStateOf<Song?>(null) }
    var createTarget by remember { mutableStateOf<Song?>(null) }
    var newName by remember { mutableStateOf("") }

    content({ addTarget = it }, { createTarget = it })

    addTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { addTarget = null },
            containerColor = Color(0xFF1D1F24),
            title = { Text("Add to playlist", color = Color.White) },
            text = {
                if (playlists.isEmpty()) {
                    Text("No playlists yet. Create one from the Playlist page.", color = Color.White.copy(alpha = 0.75f))
                } else {
                    Column {
                        playlists.forEach { p ->
                            Text(
                                p.name,
                                color = Color.White,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { cb.onAddToPlaylist(p.id, target.id); addTarget = null }
                                    .padding(vertical = 10.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { addTarget = null }) { Text("Close") } }
        )
    }

    createTarget?.let { song ->
        AlertDialog(
            onDismissRequest = { createTarget = null; newName = "" },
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
                        value = newName,
                        onValueChange = { newName = it },
                        singleLine = true,
                        placeholder = { Text("Playlist name") },
                        colors = fieldColors()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    cb.onCreatePlaylistWithSong(newName.trim(), song.id)
                    newName = ""
                    createTarget = null
                }) { Text("Create & add") }
            },
            dismissButton = { TextButton(onClick = { createTarget = null; newName = "" }) { Text("Cancel") } }
        )
    }
}

/** Dialog that asks for a playlist name. */
@Composable
fun NewPlaylistDialog(onCreate: (String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    val theme = LocalHeaderTheme.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = lerp(theme.band, Color.Black, 0.55f),
        title = { Text("New playlist", color = Color.White) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                placeholder = { Text("Playlist name") },
                colors = fieldColors()
            )
        },
        confirmButton = { TextButton(colors = ButtonDefaults.textButtonColors(contentColor = theme.accent), onClick = { onCreate(name); onDismiss() }) { Text("Create") } },
        dismissButton = { TextButton(colors = ButtonDefaults.textButtonColors(contentColor = theme.accent), onClick = onDismiss) { Text("Cancel") } }
    )
}

// ───────────────────────────── Shared bits ─────────────────────────────

@Composable
fun EmptyState(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Text("♪", color = Color.White.copy(alpha = 0.35f), fontSize = 40.sp)
            Spacer(Modifier.height(12.dp))
            Text(title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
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