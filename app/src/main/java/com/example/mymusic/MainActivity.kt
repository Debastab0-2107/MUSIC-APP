package com.example.mymusic

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.ui.unit.Density
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.CompositionLocalProvider
import com.example.mymusic.ui.screens.LocalSongActions
import com.example.mymusic.ui.screens.rememberSongActions
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.Modifier
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.Alignment
import com.example.mymusic.ui.screens.AlbumsScreen
import com.example.mymusic.ui.screens.ArtistsScreen
import com.example.mymusic.ui.screens.BottomDock
import com.example.mymusic.ui.screens.FavoritesScreen
import com.example.mymusic.ui.screens.FoldersScreen
import com.example.mymusic.ui.screens.HomeScreen
import com.example.mymusic.ui.screens.LibraryCallbacks
import com.example.mymusic.ui.screens.LibraryScreen
import com.example.mymusic.ui.screens.LocalBottomInset
import com.example.mymusic.ui.screens.PlaylistsScreen
import com.example.mymusic.ui.screens.RecentScreen
import com.example.mymusic.ui.screens.SelectSongsScreen
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.mymusic.ui.PlayerViewModel
import com.example.mymusic.ui.PlayerViewModelFactory
import com.example.mymusic.ui.SongRepository
import com.example.mymusic.ui.screens.LocalHeaderTheme
import com.example.mymusic.ui.screens.headerThemeFor
import com.example.mymusic.ui.screens.NowPlayScreen
import com.example.mymusic.ui.screens.SearchScreen
import com.example.mymusic.ui.screens.SettingsScreen
import com.example.mymusic.ui.theme.MyMusicTheme

class MainActivity : ComponentActivity() {
    private val playerViewModel: PlayerViewModel by viewModels {
        PlayerViewModelFactory(
            application,
            SongRepository(applicationContext)
        )
    }

    private val requestAudioPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (isGranted) {
                playerViewModel.refreshSongs()
            }
        }

    private val requestNotifPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* no-op: playback still works */ }

    private var openPlayerOnStart = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        openPlayerOnStart.value = intent?.getBooleanExtra(EXTRA_OPEN_PLAYER, false) == true
        ensureAudioPermission()
        ensureNotificationPermission()
        setContent {
            val uiState by playerViewModel.uiState.collectAsState()
            // Lay out every phone like the 448 dp wide Pixel 8 Pro: narrower screens shrink evenly.
            val density = LocalDensity.current
            val scale = (LocalConfiguration.current.screenWidthDp / 448f).coerceIn(0.85f, 1f)
            CompositionLocalProvider(
                LocalDensity provides Density(density.density * scale, density.fontScale)
            ) {
                MyMusicTheme(darkTheme = true, dynamicColor = false) {
                    MyMusicApp(
                        playerViewModel = playerViewModel,
                        openPlayerInitially = openPlayerOnStart.value,
                        onConsumedOpenPlayer = { openPlayerOnStart.value = false }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(EXTRA_OPEN_PLAYER, false)) {
            openPlayerOnStart.value = true
        }
    }

    private fun ensureAudioPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            requestAudioPermissionLauncher.launch(Manifest.permission.READ_MEDIA_AUDIO)
        } else {
            playerViewModel.refreshSongs()
        }
    }

    private fun ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                requestNotifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    companion object {
        const val EXTRA_OPEN_PLAYER = "extra_open_player"
    }
}

private object Routes {
    const val HOME = "home"
    const val LIBRARY = "library"
    const val ALBUMS = "albums"
    const val ARTISTS = "artists"
    const val FOLDERS = "folders"
    const val FAVORITES = "favorites"
    const val PLAYLISTS = "playlists"
    const val RECENT = "recent"
    const val SELECT = "select"
    const val SEARCH = "search"
    const val PLAYER = "player"
    const val SETTINGS = "settings"
}

@Composable
fun MyMusicApp(
    playerViewModel: PlayerViewModel,
    openPlayerInitially: Boolean = false,
    onConsumedOpenPlayer: () -> Unit = {}
) {
    val navCtrl = rememberNavController()
    val uiState by playerViewModel.uiState.collectAsState()
    val navBackStackEntry by navCtrl.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    LaunchedEffect(openPlayerInitially, uiState.currentSong?.id) {
        if (openPlayerInitially && uiState.currentSong != null) {
            navCtrl.navigate(Routes.PLAYER) { launchSingleTop = true }
            onConsumedOpenPlayer()
        } else if (openPlayerInitially && uiState.currentSong == null) {
            // No track yet; consume so we don't loop.
            onConsumedOpenPlayer()
        }
    }

    val showChrome = currentRoute != Routes.PLAYER && currentRoute != Routes.SELECT

    val songActions = rememberSongActions(
        onPlayLater = { playerViewModel.playLater(it) },
        onDeleted = { playerViewModel.onSongDeleted(it) },
        playlists = uiState.playlists,
        onAddToPlaylist = { pid, sid -> playerViewModel.addToPlaylist(pid, sid) },
        onCreatePlaylistWithSong = { name, sid -> playerViewModel.createPlaylistWithSong(name, sid) },
        onEditInfo = { id, title, artist, album -> playerViewModel.updateSongOverride(id, title, artist, album) }
    )

    // Which of the four dock places is lit up.
    val dockIndex = when (currentRoute) {
        Routes.LIBRARY, Routes.ALBUMS, Routes.ARTISTS, Routes.FOLDERS -> 1
        Routes.SEARCH -> 2
        Routes.SETTINGS -> 3
        else -> 0
    }

    fun go(route: String) {
        navCtrl.navigate(route) {
            popUpTo(Routes.HOME) { inclusive = false }
            launchSingleTop = true
        }
    }
    fun openPage(route: String) {
        navCtrl.navigate(route) { launchSingleTop = true }
    }
    fun openPlayer() {
        if (uiState.currentSong != null) navCtrl.navigate(Routes.PLAYER) { launchSingleTop = true }
    }

    val callbacks = LibraryCallbacks(
        onSongClick = { song, list ->
            playerViewModel.playFromList(song.id, list)
            navCtrl.navigate(Routes.PLAYER) { launchSingleTop = true }
        },
        onToggleFavorite = { playerViewModel.toggleFavorite(it) },
        onSortChange = { playerViewModel.setSort(it) },
        onCreatePlaylist = { playerViewModel.createPlaylist(it) },
        onCreatePlaylistWithSong = { name, sid -> playerViewModel.createPlaylistWithSong(name, sid) },
        onDeletePlaylist = { playerViewModel.deletePlaylist(it) },
        onAddToPlaylist = { pid, sid -> playerViewModel.addToPlaylist(pid, sid) },
        onRemoveFromPlaylist = { pid, sid -> playerViewModel.removeFromPlaylist(pid, sid) },
        songsInPlaylist = { playerViewModel.songsInPlaylist(it) },
        onSongsDeleted = { ids -> ids.forEach { playerViewModel.onSongDeleted(it) } }
    )

    // Room the floating bottom bar covers, so lists can scroll their last song above it.
    val bottomInset = 108.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    CompositionLocalProvider(
        LocalSongActions provides songActions,
        LocalHeaderTheme provides headerThemeFor(uiState.nowPlayingFace),
        LocalBottomInset provides bottomInset
    ) {
        Box(Modifier.fillMaxSize().background(Color(0xFF050506))) {
            NavHost(
                navController = navCtrl,
                startDestination = Routes.HOME,
                // Short fades: the default is 700 ms, with both pages being drawn the whole time.
                enterTransition = { fadeIn(tween(160)) },
                exitTransition = { fadeOut(tween(90)) },
                popEnterTransition = { fadeIn(tween(160)) },
                popExitTransition = { fadeOut(tween(90)) },
                modifier = if (currentRoute == Routes.PLAYER) Modifier.fillMaxSize()
                else Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)
            ) {
                composable(Routes.HOME) {
                    HomeScreen(
                        uiState = uiState,
                        cb = callbacks,
                        onOpenFavorites = { openPage(Routes.FAVORITES) },
                        onOpenPlaylists = { openPage(Routes.PLAYLISTS) },
                        onOpenRecent = { openPage(Routes.RECENT) },
                        onOpenSelect = { openPage(Routes.SELECT) }
                    )
                }
                composable(Routes.SELECT) { SelectSongsScreen(uiState, callbacks) { navCtrl.popBackStack() } }
                composable(Routes.FAVORITES) { FavoritesScreen(uiState, callbacks) { navCtrl.popBackStack() } }
                composable(Routes.PLAYLISTS) { PlaylistsScreen(uiState, callbacks) { navCtrl.popBackStack() } }
                composable(Routes.RECENT) { RecentScreen(uiState, callbacks) { navCtrl.popBackStack() } }
                composable(Routes.LIBRARY) {
                    LibraryScreen(
                        uiState = uiState,
                        cb = callbacks,
                        onBack = { go(Routes.HOME) },
                        onOpenAlbums = { openPage(Routes.ALBUMS) },
                        onOpenArtists = { openPage(Routes.ARTISTS) },
                        onOpenFolders = { openPage(Routes.FOLDERS) }
                    )
                }
                composable(Routes.ALBUMS) { AlbumsScreen(uiState, callbacks) { navCtrl.popBackStack() } }
                composable(Routes.ARTISTS) { ArtistsScreen(uiState, callbacks) { navCtrl.popBackStack() } }
                composable(Routes.FOLDERS) { FoldersScreen(uiState, callbacks) { navCtrl.popBackStack() } }
                composable(Routes.SEARCH) {
                    SearchScreen(
                        songs = uiState.songs,
                        currentSongId = uiState.currentSong?.id,
                        isPlaying = uiState.isPlaying,
                        onSongClick = { song ->
                            playerViewModel.play(song.id)
                            navCtrl.navigate(Routes.PLAYER) { launchSingleTop = true }
                        }
                    )
                }
                composable(Routes.SETTINGS) {
                    SettingsScreen(uiState = uiState, viewModel = playerViewModel)
                }
                composable(Routes.PLAYER) {
                    NowPlayScreen(
                        uiState = uiState,
                        onBack = { navCtrl.popBackStack() },
                        onPlayPause = { playerViewModel.togglePlayPause() },
                        onNext = { playerViewModel.next() },
                        onPrevious = { playerViewModel.previous() },
                        onSeek = { playerViewModel.seekTo(it) },
                        onToggleFavorite = { songId -> playerViewModel.toggleFavorite(songId) },
                        onCycleMode = { playerViewModel.cyclePlaybackMode() },
                        onSelectFace = { playerViewModel.setFace(it) },
                        onPlayFromQueue = { index -> playerViewModel.playAtQueueIndex(index) },
                        onSetEqEnabled = { playerViewModel.setEqEnabled(it) },
                        onSetEqPreset = { playerViewModel.setEqPreset(it) },
                        onSetEqBand = { b, v -> playerViewModel.setEqBand(b, v) },
                        onSetBassBoost = { playerViewModel.setBassBoost(it) },
                        onSetReverb = { playerViewModel.setReverbPreset(it) },
                        onStartSleepTimer = { playerViewModel.startSleepTimer(it) },
                        onStartSleepEndOfSong = { playerViewModel.startSleepTimerEndOfSong() },
                        onCancelSleepTimer = { playerViewModel.cancelSleepTimer() },
                        onSaveTagEdit = { id, t, a, al -> playerViewModel.updateSongOverride(id, t, a, al) },
                        onCreatePlaylistWithSong = { name, sid -> playerViewModel.createPlaylistWithSong(name, sid) },
                        onAddToPlaylist = { pid, sid -> playerViewModel.addToPlaylist(pid, sid) }
                    )
                }
            }

            // The floating bar: now-playing pill + menu, over a black fade.
            if (showChrome) {
                BottomDock(
                    song = uiState.currentSong,
                    isPlaying = uiState.isPlaying,
                    positionMs = uiState.positionMs,
                    durationMs = uiState.durationMs,
                    selectedIndex = dockIndex,
                    onPlayPause = { playerViewModel.togglePlayPause() },
                    onNext = { playerViewModel.next() },
                    onOpenPlayer = { openPlayer() },
                    onHome = { go(Routes.HOME) },
                    onLibrary = { go(Routes.LIBRARY) },
                    onSearch = { go(Routes.SEARCH) },
                    onSettings = { go(Routes.SETTINGS) },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }
}