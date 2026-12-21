package com.example.mymusic.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymusic.Song
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PlayerUiState(
    val songs: List<Song> = emptyList(),
    val currentSong: Song? = null,
    val isPlaying: Boolean = false,
    val queue: List<Song> = emptyList(),
    val currentIndex: Int = -1,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffle: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val nowPlayingFace: NowPlayingFace = NowPlayingFace.CASSETTE,
    val favoriteIds: Set<Long> = emptySet(),
    val isLoading: Boolean = true,
    val sortOption: SortOption = SortOption.DATE_ADDED_DESC,
    val recentlyPlayed: List<Song> = emptyList(),
    val playlists: List<Playlist> = emptyList()
)

enum class NowPlayingFace { CASSETTE, CD }

enum class LibraryTab(val label: String) { SONGS("Songs"), ALBUMS("Albums"), ARTISTS("Artists"), FAVORITES("Favorites"), RECENT("Recently Played"), PLAYLISTS("Playlists") }

enum class SortOption(val label: String) {
    DATE_ADDED_DESC("Date added (newest)"),
    DATE_ADDED_ASC("Date added (oldest)"),
    TITLE_ASC("A-Z"),
    TITLE_DESC("Z-A")
}

data class Playlist(
    val id: Long = System.currentTimeMillis(),
    val name: String,
    val songIds: List<Long> = emptyList()
)

class PlayerViewModel(
    application: Application,
    private val songRepo: SongRepository
) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("mymusic_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()
    private val controller = PlaybackController(application.applicationContext, songRepo)

    private val _uiState = MutableStateFlow(
        PlayerUiState(
            nowPlayingFace = loadFace(),
            favoriteIds = loadFavorites(),
            sortOption = loadSort(),
            playlists = loadPlaylists(),
        )
    )
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    private val _selectedTab = MutableStateFlow(LibraryTab.SONGS)
    val selectedTab: StateFlow<LibraryTab> = _selectedTab.asStateFlow()

    // Keep convenience accessors used by existing code.
    val isPlaying = controller.isPlaying
    val currsong = controller.currSong

    private var lastHistorySongId: Long? = null

    init {
        observe(controller.currSong) { song ->
            _uiState.value = _uiState.value.copy(currentSong = song)
            if (song != null) recordHistory(song)
        }
        observe(controller.isPlaying) { v -> _uiState.value = _uiState.value.copy(isPlaying = v) }
        observe(controller.queue) { v -> _uiState.value = _uiState.value.copy(queue = v) }
        observe(controller.currentIndex) { v -> _uiState.value = _uiState.value.copy(currentIndex = v) }
        observe(controller.positionMs) { v -> _uiState.value = _uiState.value.copy(positionMs = v) }
        observe(controller.durationMs) { v -> _uiState.value = _uiState.value.copy(durationMs = v) }
        observe(controller.shuffle) { v -> _uiState.value = _uiState.value.copy(shuffle = v) }
        observe(controller.repeatMode) { v -> _uiState.value = _uiState.value.copy(repeatMode = v) }
        refreshSongs()
    }

    private fun <T> observe(flow: StateFlow<T>, block: (T) -> Unit) {
        viewModelScope.launch { flow.collect { block(it) } }
    }

    fun refreshSongs() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            val loaded = withContext(Dispatchers.IO) { songRepo.getAllSongs() }
            val sorted = applySort(loaded, _uiState.value.sortOption)
            val history = resolveHistory(sorted)
            _uiState.value = _uiState.value.copy(songs = sorted, isLoading = false, recentlyPlayed = history)
        }
    }

    fun play(songId: Long) {
        val songs = _uiState.value.songs.ifEmpty {
            val loaded = songRepo.getAllSongs()
            val sorted = applySort(loaded, _uiState.value.sortOption)
            _uiState.value = _uiState.value.copy(songs = sorted)
            sorted
        }
        controller.playSong(songId, songs)
    }

    fun playFromList(songId: Long, list: List<Song>) {
        if (list.isEmpty()) return
        val idx = list.indexOfFirst { it.id == songId }.let { if (it >= 0) it else 0 }
        controller.setQueue(list, idx)
    }

    fun playAtQueueIndex(index: Int) = controller.playAtIndex(index)
    fun pause() = controller.pause()
    fun resume() = controller.resume()
    fun togglePlayPause() = controller.togglePlayPause()
    fun next() = controller.next()
    fun previous() = controller.previous()
    fun seekTo(positionMs: Long) = controller.seekTo(positionMs)
    fun toggleShuffle() = controller.toggleShuffle()
    fun cycleRepeat() = controller.cycleRepeat()

    fun setFace(face: NowPlayingFace) {
        _uiState.value = _uiState.value.copy(nowPlayingFace = face)
        prefs.edit().putString(KEY_FACE, face.name).apply()
    }

    fun toggleFavorite(songId: Long) {
        val next = _uiState.value.favoriteIds.toMutableSet().also {
            if (!it.add(songId)) it.remove(songId)
        }
        _uiState.value = _uiState.value.copy(favoriteIds = next)
        prefs.edit().putStringSet(KEY_FAVORITES, next.map { it.toString() }.toSet()).apply()
    }

    fun isFavorite(songId: Long): Boolean = _uiState.value.favoriteIds.contains(songId)

    fun selectTab(tab: LibraryTab) { _selectedTab.value = tab }

    fun setSort(option: SortOption) {
        val sorted = applySort(_uiState.value.songs, option)
        _uiState.value = _uiState.value.copy(sortOption = option, songs = sorted)
        prefs.edit().putString(KEY_SORT, option.name).apply()
    }

    fun songsForTab(tab: LibraryTab): List<Song> {
        val s = _uiState.value
        return when (tab) {
            LibraryTab.SONGS -> s.songs
            LibraryTab.FAVORITES -> s.songs.filter { s.favoriteIds.contains(it.id) }
            LibraryTab.RECENT -> s.recentlyPlayed
            else -> s.songs
        }
    }

    // --- Recently played (cap 150, dedup, most-recent-first) ---
    private fun recordHistory(song: Song) {
        if (lastHistorySongId == song.id) return
        lastHistorySongId = song.id
        val ids = loadHistoryIds().toMutableList()
        ids.remove(song.id)
        ids.add(0, song.id)
        val capped = ids.take(HISTORY_LIMIT)
        prefs.edit().putString(KEY_HISTORY, gson.toJson(capped)).apply()
        _uiState.value = _uiState.value.copy(recentlyPlayed = resolveHistory(_uiState.value.songs, capped))
    }

    private fun loadHistoryIds(): List<Long> {
        val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        return runCatching {
            val type = object : TypeToken<List<Long>>() {}.type
            (gson.fromJson(raw, type) as? List<Long>) ?: emptyList()
        }.getOrDefault(emptyList())
    }

    private fun resolveHistory(allSongs: List<Song>, ids: List<Long> = loadHistoryIds()): List<Song> {
        if (ids.isEmpty() || allSongs.isEmpty()) return emptyList()
        val byId = allSongs.associateBy { it.id }
        return ids.mapNotNull { byId[it] }
    }

    // --- Playlists ---
    fun createPlaylist(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val next = _uiState.value.playlists + Playlist(name = trimmed)
        savePlaylists(next)
    }

    fun deletePlaylist(playlistId: Long) {
        savePlaylists(_uiState.value.playlists.filterNot { it.id == playlistId })
    }

    fun renamePlaylist(playlistId: Long, name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        savePlaylists(_uiState.value.playlists.map { if (it.id == playlistId) it.copy(name = trimmed) else it })
    }

    fun addToPlaylist(playlistId: Long, songId: Long) {
        savePlaylists(_uiState.value.playlists.map { p ->
            if (p.id == playlistId && !p.songIds.contains(songId)) p.copy(songIds = p.songIds + songId) else p
        })
    }

    fun removeFromPlaylist(playlistId: Long, songId: Long) {
        savePlaylists(_uiState.value.playlists.map { p ->
            if (p.id == playlistId) p.copy(songIds = p.songIds.filterNot { it == songId }) else p
        })
    }

    fun songsInPlaylist(playlist: Playlist): List<Song> {
        val byId = _uiState.value.songs.associateBy { it.id }
        return playlist.songIds.mapNotNull { byId[it] }
    }

    private fun savePlaylists(list: List<Playlist>) {
        _uiState.value = _uiState.value.copy(playlists = list)
        prefs.edit().putString(KEY_PLAYLISTS, gson.toJson(list)).apply()
    }

    private fun loadPlaylists(): List<Playlist> {
        val raw = prefs.getString(KEY_PLAYLISTS, null) ?: return emptyList()
        return runCatching {
            val type = object : TypeToken<List<Playlist>>() {}.type
            (gson.fromJson(raw, type) as? List<Playlist>) ?: emptyList()
        }.getOrDefault(emptyList())
    }

    private fun loadFace(): NowPlayingFace {
        val raw = prefs.getString(KEY_FACE, NowPlayingFace.CASSETTE.name) ?: NowPlayingFace.CASSETTE.name
        return runCatching { NowPlayingFace.valueOf(raw) }.getOrDefault(NowPlayingFace.CASSETTE)
    }

    private fun loadFavorites(): Set<Long> {
        val raw = prefs.getStringSet(KEY_FAVORITES, emptySet()) ?: emptySet()
        return raw.mapNotNull { it.toLongOrNull() }.toSet()
    }

    private fun loadSort(): SortOption {
        val raw = prefs.getString(KEY_SORT, SortOption.DATE_ADDED_DESC.name) ?: SortOption.DATE_ADDED_DESC.name
        return runCatching { SortOption.valueOf(raw) }.getOrDefault(SortOption.DATE_ADDED_DESC)
    }

    private fun applySort(songs: List<Song>, option: SortOption): List<Song> = when (option) {
        SortOption.DATE_ADDED_DESC -> songs.sortedByDescending { it.dateAddedSec }
        SortOption.DATE_ADDED_ASC -> songs.sortedBy { it.dateAddedSec }
        SortOption.TITLE_ASC -> songs.sortedBy { it.title.lowercase() }
        SortOption.TITLE_DESC -> songs.sortedByDescending { it.title.lowercase() }
    }

    override fun onCleared() {
        controller.release()
        super.onCleared()
    }

    companion object {
        private const val KEY_FACE = "now_playing_face"
        private const val KEY_FAVORITES = "favorite_song_ids"
        private const val KEY_SORT = "sort_option"
        private const val KEY_HISTORY = "recently_played_ids"
        private const val KEY_PLAYLISTS = "playlists_json"
        const val HISTORY_LIMIT = 150
    }
}
