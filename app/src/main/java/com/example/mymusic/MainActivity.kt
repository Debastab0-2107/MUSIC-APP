package com.example.mymusic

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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.mymusic.ui.PlayerViewModel
import com.example.mymusic.ui.PlayerViewModelFactory
import com.example.mymusic.ui.SongRepository
import com.example.mymusic.ui.screens.HomeScreen
import com.example.mymusic.ui.screens.MiniPlayerBar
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
            val dark = when (uiState.themeMode) {
                com.example.mymusic.ui.ThemeMode.DARK -> true
                com.example.mymusic.ui.ThemeMode.LIGHT -> false
                com.example.mymusic.ui.ThemeMode.SYSTEM -> androidx.compose.foundation.isSystemInDarkTheme()
            }
            MyMusicTheme(darkTheme = dark, dynamicColor = false) {
                MyMusicApp(
                    playerViewModel = playerViewModel,
                    openPlayerInitially = openPlayerOnStart.value,
                    onConsumedOpenPlayer = { openPlayerOnStart.value = false }
                )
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
    const val LIBRARY = "library"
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

    val showChrome = currentRoute != Routes.PLAYER

    val songActions = rememberSongActions(
        onPlayLater = { playerViewModel.playLater(it) },
        onDeleted = { playerViewModel.onSongDeleted(it) }
    )

    CompositionLocalProvider(LocalSongActions provides songActions) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color(0xFF0F1012),
            bottomBar = {
                if (showChrome) {
                    Column {
                        MiniPlayerBar(
                            song = uiState.currentSong,
                            isPlaying = uiState.isPlaying,
                            onPlayPause = { playerViewModel.togglePlayPause() },
                            onOpenPlayer = {
                                if (uiState.currentSong != null) {
                                    navCtrl.navigate(Routes.PLAYER) { launchSingleTop = true }
                                }
                            }
                        )
                        NavigationBar(
                            containerColor = Color(0xFF141518),
                            tonalElevation = 0.dp
                        ) {
                            NavigationBarItem(
                                selected = currentRoute == Routes.LIBRARY,
                                onClick = {
                                    navCtrl.navigate(Routes.LIBRARY) {
                                        popUpTo(navCtrl.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(Icons.Default.Home, contentDescription = "Library") },
                                label = { Text("Library") },
                                colors = navColors()
                            )
                            NavigationBarItem(
                                selected = currentRoute == Routes.SEARCH,
                                onClick = {
                                    navCtrl.navigate(Routes.SEARCH) {
                                        popUpTo(navCtrl.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                                label = { Text("Search") },
                                colors = navColors()
                            )
                            NavigationBarItem(
                                selected = currentRoute == Routes.SETTINGS,
                                onClick = {
                                    navCtrl.navigate(Routes.SETTINGS) {
                                        popUpTo(navCtrl.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                                label = { Text("Settings") },
                                colors = navColors()
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navCtrl,
                startDestination = Routes.LIBRARY,
                modifier = Modifier.padding(innerPadding)
            ) {
                composable(Routes.LIBRARY) {
                    HomeScreen(
                        uiState = uiState,
                        selectedTab = playerViewModel.selectedTab.collectAsState().value,
                        onTabSelect = { playerViewModel.selectTab(it) },
                        onSongClick = { song, list ->
                            playerViewModel.playFromList(song.id, list)
                            navCtrl.navigate(Routes.PLAYER) { launchSingleTop = true }
                        },
                        onSortChange = { playerViewModel.setSort(it) },
                        onCreatePlaylist = { playerViewModel.createPlaylist(it) },
                        onCreatePlaylistWithSong = { name, sid -> playerViewModel.createPlaylistWithSong(name, sid) },
                        onDeletePlaylist = { playerViewModel.deletePlaylist(it) },
                        onAddToPlaylist = { pid, sid -> playerViewModel.addToPlaylist(pid, sid) },
                        onRemoveFromPlaylist = { pid, sid -> playerViewModel.removeFromPlaylist(pid, sid) },
                        songsInPlaylist = { playerViewModel.songsInPlaylist(it) }
                    )
                }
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
                        onSetThemeMode = { playerViewModel.setThemeMode(it) },
                        onSetSkin = { playerViewModel.setSkin(it) },
                        onCreatePlaylistWithSong = { name, sid -> playerViewModel.createPlaylistWithSong(name, sid) },
                        onAddToPlaylist = { pid, sid -> playerViewModel.addToPlaylist(pid, sid) }
                    )
                }
            }
        }
    }
}

@Composable
private fun navColors() = NavigationBarItemDefaults.colors(
    selectedIconColor = Color.White,
    selectedTextColor = Color.White,
    indicatorColor = Color(0xFF2A2C31),
    unselectedIconColor = Color(0xFF9A9DA3),
    unselectedTextColor = Color(0xFF9A9DA3)
)