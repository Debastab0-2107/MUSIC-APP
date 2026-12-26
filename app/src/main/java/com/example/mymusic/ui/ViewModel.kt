package com.example.mymusic.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymusic.Song
import com.example.mymusic.player.AudioFxManager
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PlayerUiState(
    val songs: List<Song> = emptyList(),
    val currentSong: Song? = null,
    val isPlaying: Boolean = false,
    val queue: List<Song> = emptyList(),
    val currentIndex: Int = -1,
    val playOrder: List<Int> = emptyList(),
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffle: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val nowPlayingFace: NowPlayingFace = NowPlayingFace.CASSETTE,
    val favoriteIds: Set<Long> = emptySet(),
    val isLoading: Boolean = true,
    val sortOption: SortOption = SortOption.DATE_ADDED_DESC,
    val recentlyPlayed: List<Song> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val sleepTimerEndMs: Long? = null,
    val sleepTimerLabel: String? = null,
    val songOverrides: Map<Long, SongOverride> = emptyMap(),
    val eqEnabled: Boolean = false,
    val eqPreset: Int = -1,
    val eqBandLevelsMb: List<Int> = emptyList(),
    val bassBoost: Int = 0,
    val reverbPreset: Int = 0
)

enum class NowPlayingFace(val label: String) {
    TURNTABLE("Vintage Turntable"),
    IPOD("Classic iPod"),
    CASSETTE("Modern Cassette / Recorder"),
    DVD("DVD / Disc Player"),
    TAPE("Classic Cassette")
}

data class SongOverride(val title: String? = null, val artist: String? = null, val albumName: String? = null)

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
            songOverrides = loadOverrides(),
            eqEnabled = prefs.getBoolean(KEY_EQ_ENABLED, false),
            eqPreset = prefs.getInt(KEY_EQ_PRESET, -1),
            eqBandLevelsMb = loadEqBands(),
            bassBoost = prefs.getInt(KEY_BASS, 0),
            reverbPreset = prefs.getInt(KEY_REVERB, 0),
        )
    )
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    private val _selectedTab = MutableStateFlow(LibraryTab.SONGS)
    val selectedTab: StateFlow<LibraryTab> = _selectedTab.asStateFlow()

    // Keep convenience accessors used by existing code.
    val isPlaying = controller.isPlaying
    val currsong = controller.currSong

    private var lastHistorySongId: Long? = null

    private var restoreDone = false // CHANGED (remember last song)
    private var lastSavedPos = 0L // CHANGED (remember last song)
    private var sleepJob: Job? = null
    private var sleepEndAtMs: Long? = null
    private var sleepAtEndOfSong: Boolean = false

    init {
        observe(controller.currSong) { song ->
            val applied = song?.let { applyOverride(it) }
            _uiState.value = _uiState.value.copy(currentSong = applied)
            if (applied != null) recordHistory(applied)
            if (applied != null && restoreDone) prefs.edit().putLong(KEY_LAST_SONG, applied.id).apply()  // CHANGED (remember last song)
            // end-of-current-song sleep timer
            if (sleepAtEndOfSong && song == null) { /* handled on completion */ }
        }
        observe(controller.isPlaying) { v ->
            _uiState.value = _uiState.value.copy(isPlaying = v)
            // if we were waiting for end of song and playback stopped at end, trigger pause
            // CHANGED (remember last song): save the position when playback pauses
            if (!v && restoreDone) prefs.edit().putLong(KEY_LAST_POS, _uiState.value.positionMs).apply()
        }
        observe(controller.queue) { v ->
            _uiState.value = _uiState.value.copy(queue = v)
            // CHANGED (remember last song): save the queue
            if (v.isNotEmpty() && restoreDone) {
                prefs.edit().putString(KEY_LAST_QUEUE, gson.toJson(v.take(1000).map { it.id })).apply()
            }
        }
        observe(controller.playOrder) { v -> _uiState.value = _uiState.value.copy(playOrder = v) }
        observe(controller.currentIndex) { v -> _uiState.value = _uiState.value.copy(currentIndex = v) }
        observe(controller.positionMs) { v ->
            _uiState.value = _uiState.value.copy(positionMs = v)
            // CHANGED (remember last song): save the position every 3 seconds
            if (restoreDone && kotlin.math.abs(v - lastSavedPos) >= 3000) {
                lastSavedPos = v
                prefs.edit().putLong(KEY_LAST_POS, v).apply()
            }
        }
        observe(controller.durationMs) { v -> _uiState.value = _uiState.value.copy(durationMs = v) }
        observe(controller.shuffle) { v -> _uiState.value = _uiState.value.copy(shuffle = v) }
        observe(controller.repeatMode) { v -> _uiState.value = _uiState.value.copy(repeatMode = v) }
        // push saved EQ state to audio fx manager (will apply when session attaches)
        syncEqToManager()
        refreshSongs()
    }

    private fun <T> observe(flow: StateFlow<T>, block: (T) -> Unit) {
        viewModelScope.launch { flow.collect { block(it) } }
    }

    fun refreshSongs() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            val loaded = withContext(Dispatchers.IO) { songRepo.getAllSongs() }
            val sorted = applySort(applyOverridesToList(loaded), _uiState.value.sortOption)
            val history = resolveHistory(sorted)
            _uiState.value = _uiState.value.copy(songs = sorted, isLoading = false, recentlyPlayed = history)
            // CHANGED (remember last song): after the songs are loaded, put the last session back once.
            if (!restoreDone && sorted.isNotEmpty()) {
                restoreLastSession(sorted)
                restoreDone = true
            }
        }
    }

    // CHANGED (remember last song): NEW function. Brings back the last song, its queue and its position, paused.
    private fun restoreLastSession(all: List<Song>) {
        if (controller.currSong.value != null) return
        val lastId = prefs.getLong(KEY_LAST_SONG, -1L)
        if (lastId < 0) return
        val byId = all.associateBy { it.id }
        val ids: List<Long> = runCatching {
            val raw = prefs.getString(KEY_LAST_QUEUE, null) ?: return@runCatching emptyList<Long>()
            gson.fromJson<List<Long>>(raw, object : TypeToken<List<Long>>() {}.type) ?: emptyList()
        }.getOrDefault(emptyList())
        val queue = ids.mapNotNull { byId[it] }.ifEmpty { all }
        val idx = queue.indexOfFirst { it.id == lastId }
        if (idx < 0) return
        val pos = prefs.getLong(KEY_LAST_POS, 0L)
        lastSavedPos = pos
        controller.restoreQueue(queue, idx, pos)
    }

    fun play(songId: Long) {
        val songs = _uiState.value.songs.ifEmpty {
            val loaded = songRepo.getAllSongs()
            val sorted = applySort(applyOverridesToList(loaded), _uiState.value.sortOption)
            _uiState.value = _uiState.value.copy(songs = sorted, recentlyPlayed = resolveHistory(sorted))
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
    fun cyclePlaybackMode() = controller.cyclePlaybackMode()

    fun playLater(song: Song) = controller.playLater(song)

    /** Removes a deleted song from the library, queue, favourites, playlists and history. */
    fun onSongDeleted(songId: Long) {
        controller.removeSong(songId)
        val s = _uiState.value
        val favorites = s.favoriteIds - songId
        prefs.edit()
            .putStringSet(KEY_FAVORITES, favorites.map { it.toString() }.toSet())
            .putString(KEY_HISTORY, gson.toJson(loadHistoryIds() - songId))
            .apply()
        _uiState.value = s.copy(
            songs = s.songs.filterNot { it.id == songId },
            recentlyPlayed = s.recentlyPlayed.filterNot { it.id == songId },
            favoriteIds = favorites
        )
        savePlaylists(s.playlists.map { p -> p.copy(songIds = p.songIds.filterNot { it == songId }) })
    }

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

    /** Create a playlist and immediately include a song (used from Now Playing and the Songs list). */
    fun createPlaylistWithSong(name: String, songId: Long) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val next = _uiState.value.playlists + Playlist(name = trimmed, songIds = listOf(songId))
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

    private fun loadFace(): NowPlayingFace =
        NowPlayingFace.entries.firstOrNull { it.name == prefs.getString(KEY_FACE, null) } ?: NowPlayingFace.CASSETTE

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



    private fun applyOverride(song: Song): Song {
        val o = _uiState.value.songOverrides[song.id] ?: return song
        return song.copy(title = o.title ?: song.title, artist = o.artist ?: song.artist, albumName = o.albumName ?: song.albumName)
    }
    private fun applyOverridesToList(list: List<Song>): List<Song> = list.map { applyOverride(it) }

    fun refreshSongsPreserve() { refreshSongs() }

    // --- Sleep timer ---
    fun startSleepTimer(minutes: Int) {
        cancelSleepTimer()
        val end = System.currentTimeMillis() + minutes.coerceAtLeast(1) * 60_000L
        sleepEndAtMs = end
        sleepAtEndOfSong = false
        _uiState.value = _uiState.value.copy(sleepTimerEndMs = end, sleepTimerLabel = formatRemaining(end - System.currentTimeMillis()))
        sleepJob = viewModelScope.launch {
            while (isActive) {
                val remain = (sleepEndAtMs ?: break) - System.currentTimeMillis()
                if (remain <= 0) { controller.pause(); cancelSleepTimer(); break }
                _uiState.value = _uiState.value.copy(sleepTimerEndMs = end, sleepTimerLabel = formatRemaining(remain))
                delay(1000)
            }
        }
    }
    fun startSleepTimerEndOfSong() {
        cancelSleepTimer()
        sleepAtEndOfSong = true
        _uiState.value = _uiState.value.copy(sleepTimerEndMs = -1L, sleepTimerLabel = "End of song")
        // watch for track completion/transition
        sleepJob = viewModelScope.launch {
            var sawPlaying = false
            val startId = controller.currSong.value?.id
            while (isActive && sleepAtEndOfSong) {
                val playing = controller.isPlaying.value
                val curId = controller.currSong.value?.id
                val pos = controller.positionMs.value
                val dur = controller.durationMs.value
                if (playing) sawPlaying = true
                val ended = sawPlaying && !playing && curId == startId && dur > 0 && pos >= dur - 1500
                val changed = sawPlaying && startId != null && curId != null && curId != startId
                if (ended || changed) {
                    controller.pause(); cancelSleepTimer(); break
                }
                delay(500)
            }
        }
    }

    private fun formatRemaining(ms: Long): String {
        val total = (ms / 1000).coerceAtLeast(0)
        val m = total / 60
        val s = total % 60
        return "%d:%02d".format(m, s)
    }
    fun cancelSleepTimer() {
        sleepAtEndOfSong = false
        sleepEndAtMs = null
        sleepJob?.cancel(); sleepJob = null
        _uiState.value = _uiState.value.copy(sleepTimerEndMs = null, sleepTimerLabel = null)
    }

    // --- Tag editor (app-local overrides) ---
    fun updateSongOverride(songId: Long, title: String, artist: String, album: String) {
        val clean = SongOverride(title = title.trim().ifEmpty { null }, artist = artist.trim().ifEmpty { null }, albumName = album.trim().ifEmpty { null })
        val next = _uiState.value.songOverrides.toMutableMap()
        if (clean.title == null && clean.artist == null && clean.albumName == null) next.remove(songId) else next[songId] = clean
        _uiState.value = _uiState.value.copy(songOverrides = next)
        persistOverrides(next)
        // apply to current lists
        val songs = applyOverridesToList(_uiState.value.songs)
        val queue = applyOverridesToList(_uiState.value.queue)
        val recent = applyOverridesToList(_uiState.value.recentlyPlayed)
        val cur = _uiState.value.currentSong?.let { applyOverride(it) }
        _uiState.value = _uiState.value.copy(songs = songs, queue = queue, recentlyPlayed = recent, currentSong = cur)
        // keep active Media3 queue metadata/notification in sync
        val edited = (queue.find { it.id == songId } ?: cur)
        if (edited != null) controller.refreshCurrentMetadata(edited)
    }

    private fun persistOverrides(map: Map<Long, SongOverride>) {
        val serializable = map.mapKeys { it.key.toString() }
        prefs.edit().putString(KEY_OVERRIDES, gson.toJson(serializable)).apply()
    }
    private fun loadOverrides(): Map<Long, SongOverride> {
        val raw = prefs.getString(KEY_OVERRIDES, null) ?: return emptyMap()
        return runCatching {
            val type = object : TypeToken<Map<String, SongOverride>>() {}.type
            val m: Map<String, SongOverride> = gson.fromJson(raw, type) ?: emptyMap()
            m.mapNotNull { (k,v) -> k.toLongOrNull()?.let { it to v } }.toMap()
        }.getOrDefault(emptyMap())
    }


    // --- Equalizer ---
    fun setEqEnabled(enabled: Boolean) { _uiState.value = _uiState.value.copy(eqEnabled = enabled); prefs.edit().putBoolean(KEY_EQ_ENABLED, enabled).apply(); syncEqToManager() }
    fun setEqPreset(preset: Int) { _uiState.value = _uiState.value.copy(eqPreset = preset); prefs.edit().putInt(KEY_EQ_PRESET, preset).apply(); syncEqToManager()
        val levels = AudioFxManager.state.bandLevelsMb
        _uiState.value = _uiState.value.copy(eqBandLevelsMb = levels)
        prefs.edit().putString(KEY_EQ_BANDS, gson.toJson(levels)).apply()
    }
    fun setEqBand(band: Int, levelMb: Int) {
        // CHANGED (equalizer fix): start from the real band levels if the saved list is empty
        val list = _uiState.value.eqBandLevelsMb.ifEmpty { AudioFxManager.state.bandLevelsMb }.toMutableList(); while (list.size <= band) list.add(0); list[band] = levelMb
        _uiState.value = _uiState.value.copy(eqBandLevelsMb = list, eqPreset = -1)
        prefs.edit().putString(KEY_EQ_BANDS, gson.toJson(list)).putInt(KEY_EQ_PRESET, -1).apply(); syncEqToManager()
    }
    fun setBassBoost(value: Int) { _uiState.value = _uiState.value.copy(bassBoost = value.coerceIn(0,1000)); prefs.edit().putInt(KEY_BASS, value.coerceIn(0,1000)).apply(); syncEqToManager() }
    fun setReverbPreset(value: Int) { _uiState.value = _uiState.value.copy(reverbPreset = value); prefs.edit().putInt(KEY_REVERB, value).apply(); syncEqToManager() }
    private fun loadEqBands(): List<Int> { val raw = prefs.getString(KEY_EQ_BANDS, null) ?: return emptyList(); return runCatching { val t=object: TypeToken<List<Int>>(){}.type; (gson.fromJson(raw,t) as? List<Int>) ?: emptyList() }.getOrDefault(emptyList()) }
    private fun syncEqToManager() {
        val s = _uiState.value
        AudioFxManager.applyState(com.example.mymusic.player.EqState(enabled=s.eqEnabled, bandLevelsMb=s.eqBandLevelsMb, preset=s.eqPreset, bassBoost=s.bassBoost, reverbPreset=s.reverbPreset.toShort()))
    }

    fun refreshEqFromManager() {
        _uiState.value = _uiState.value.copy(eqBandLevelsMb = AudioFxManager.state.bandLevelsMb, eqPreset = AudioFxManager.state.preset)
    }

    override fun onCleared() {
        // CHANGED (remember last song): save the position one last time.
        if (restoreDone) prefs.edit().putLong(KEY_LAST_POS, _uiState.value.positionMs).apply()
        controller.release()
        super.onCleared()
    }

    companion object {
        private const val KEY_FACE = "now_playing_face"
        private const val KEY_FAVORITES = "favorite_song_ids"
        private const val KEY_SORT = "sort_option"
        private const val KEY_HISTORY = "recently_played_ids"
        private const val KEY_PLAYLISTS = "playlists_json"
        private const val KEY_OVERRIDES = "song_overrides_json"
        private const val KEY_EQ_ENABLED = "eq_enabled"
        private const val KEY_EQ_PRESET = "eq_preset"
        private const val KEY_EQ_BANDS = "eq_bands_json"
        private const val KEY_BASS = "eq_bass"
        private const val KEY_REVERB = "eq_reverb"

        private const val KEY_LAST_SONG = "last_song_id" // CHANGED (remember last song)

        private const val KEY_LAST_QUEUE = "last_queue_ids" // CHANGED (remember last song)

        private const val KEY_LAST_POS = "last_position_ms" // CHANGED (remember last song)
        const val HISTORY_LIMIT = 150
    }
}