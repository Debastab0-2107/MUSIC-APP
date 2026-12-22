package com.example.mymusic.ui

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.mymusic.Song
import com.example.mymusic.player.PlaybackService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Playback owner backed by Media3 MediaController + MediaSessionService.
 * The service owns the actual ExoPlayer and system media notification.
 * Queue/shuffle/repeat are delegated to Media3 so notification controls stay in sync.
 */
class PlaybackController(
    private val context: Context,
    private val songRepo: SongRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controller: MediaController? = null
    private var tickerJob: Job? = null

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currSong = MutableStateFlow<Song?>(null)
    val currSong: StateFlow<Song?> = _currSong.asStateFlow()

    private val _queue = MutableStateFlow<List<Song>>(emptyList())
    val queue: StateFlow<List<Song>> = _queue.asStateFlow()

    private val _currentIndex = MutableStateFlow(-1)
    val currentIndex: StateFlow<Int> = _currentIndex.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val _shuffle = MutableStateFlow(false)
    val shuffle: StateFlow<Boolean> = _shuffle.asStateFlow()

    private val _repeatMode = MutableStateFlow(RepeatMode.OFF)
    val repeatMode: StateFlow<RepeatMode> = _repeatMode.asStateFlow()

    private var pendingAction: (() -> Unit)? = null
    // map mediaId -> Song for quick lookup
    private var songById: Map<Long, Song> = emptyMap()

    init {
        connect()
    }

    private fun connect() {
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener({
            runCatching {
                val c = future.get()
                controller = c
                c.addListener(playerListener)
                syncFromPlayer()
                pendingAction?.invoke()
                pendingAction = null
            }
        }, ContextCompat.getMainExecutor(context))
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _isPlaying.value = isPlaying
            if (isPlaying) startTicker() else stopTicker()
        }
        override fun onPlaybackStateChanged(playbackState: Int) { syncDuration(); syncCurrentFromPlayer() }
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) { syncCurrentFromPlayer(); syncDuration() }
        override fun onEvents(player: Player, events: Player.Events) {
            if (events.contains(Player.EVENT_POSITION_DISCONTINUITY)
                || events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION)
                || events.contains(Player.EVENT_PLAYBACK_STATE_CHANGED)
                || events.contains(Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED)
                || events.contains(Player.EVENT_REPEAT_MODE_CHANGED)
            ) {
                syncDuration(); syncCurrentFromPlayer()
                _shuffle.value = player.shuffleModeEnabled
                _repeatMode.value = when (player.repeatMode) {
                    Player.REPEAT_MODE_ONE -> RepeatMode.ONE
                    Player.REPEAT_MODE_ALL -> RepeatMode.ALL
                    else -> RepeatMode.OFF
                }
            }
        }
    }

    private fun withController(block: (MediaController) -> Unit) {
        val c = controller
        if (c != null) block(c) else { pendingAction = { controller?.let(block) }; connect() }
    }

    fun setQueue(songs: List<Song>, startIndex: Int) {
        _queue.value = songs
        songById = songs.associateBy { it.id }
        if (songs.isEmpty()) return
        val idx = startIndex.coerceIn(0, songs.lastIndex)
        val items = songs.map { it.toMediaItem(context) }
        withController { c ->
            c.setMediaItems(items, idx, 0L)
            c.prepare()
            c.play()
            applyRepeatMode(c)
            applyShuffle(c)
            startTicker()
        }
        _currentIndex.value = idx
        _currSong.value = songs[idx]
    }

    fun playSong(songId: Long, songs: List<Song>? = null) {
        val list = songs ?: _queue.value.ifEmpty { songRepo.getAllSongs() }
        val idx = list.indexOfFirst { it.id == songId }
        if (idx >= 0) {
            _queue.value = list
            songById = list.associateBy { it.id }
            setQueue(list, idx)
        } else {
            val song = songRepo.getSongById(songId) ?: return
            setQueue(listOf(song), 0)
        }
    }

    fun playAtIndex(index: Int) {
        val list = _queue.value
        if (index !in list.indices) return
        withController { c ->
            // if queue is already loaded and same size/ids, just seek to item
            if (c.mediaItemCount == list.size) {
                c.seekToDefaultPosition(index)
                c.play()
            } else {
                setQueue(list, index)
            }
        }
        _currentIndex.value = index
        _currSong.value = list[index]
    }

    fun pause() { withController { it.pause() } }

    fun resume() {
        withController { c ->
            if (c.mediaItemCount == 0) {
                val cur = _currSong.value
                if (cur != null) playSong(cur.id, _queue.value) else return@withController
            } else c.play()
        }
    }

    fun togglePlayPause() {
        val c = controller
        if (c == null) { pendingAction = { togglePlayPause() }; connect(); return }
        if (c.isPlaying) c.pause() else resume()
    }

    fun seekTo(positionMs: Long) {
        val target = positionMs.coerceIn(0L, (_durationMs.value).coerceAtLeast(0L))
        withController { it.seekTo(target) }
        _positionMs.value = target
    }

    fun refreshCurrentMetadata(song: Song) {
        // Update queue metadata (and notification) after a local tag edit, without restarting playback.
        val c = controller ?: return
        val q = _queue.value.map { if (it.id == song.id) song else it }
        _queue.value = q
        songById = q.associateBy { it.id }
        val mediaIndex = (0 until c.mediaItemCount).firstOrNull { c.getMediaItemAt(it).mediaId == song.id.toString() }
        if (mediaIndex != null) {
            val wasCurrent = c.currentMediaItemIndex == mediaIndex
            val pos = c.currentPosition
            val play = c.isPlaying
            c.replaceMediaItem(mediaIndex, song.toMediaItem(context))
            if (wasCurrent) {
                // keep position/state stable
                c.seekTo(mediaIndex, pos)
                if (play) c.play()
                _currSong.value = song
            }
        } else if (_currSong.value?.id == song.id) {
            _currSong.value = song
        }
    }

    /** Adds a song to the end of the queue without interrupting what is playing. */
    fun playLater(song: Song) {
        withController { c ->
            if (c.mediaItemCount == 0) { setQueue(listOf(song), 0); return@withController }
            if (c.currentMediaItem?.mediaId == song.id.toString()) return@withController
            songById = songById + (song.id to song)
            val list = _queue.value.toMutableList()
            val old = (0 until c.mediaItemCount).firstOrNull { c.getMediaItemAt(it).mediaId == song.id.toString() }
            list.removeAll { it.id == song.id }
            list.add(song)
            _queue.value = list
            if (old != null) c.removeMediaItem(old)
            c.addMediaItem(song.toMediaItem(context))
            syncCurrentFromPlayer()
        }
    }

    /** Takes a deleted song out of the queue. */
    fun removeSong(songId: Long) {
        _queue.value = _queue.value.filterNot { it.id == songId }
        songById = songById - songId
        withController { c ->
            for (i in c.mediaItemCount - 1 downTo 0) {
                if (c.getMediaItemAt(i).mediaId == songId.toString()) c.removeMediaItem(i)
            }
            if (c.mediaItemCount == 0) {
                _currSong.value = null
                _currentIndex.value = -1
                _positionMs.value = 0L
                _durationMs.value = 0L
            } else syncCurrentFromPlayer()
        }
    }

    fun next() {
        withController { c ->
            if (c.hasNextMediaItem()) c.seekToNextMediaItem() else if (_queue.value.isNotEmpty()) {
                // loop manual if needed
                if (_repeatMode.value == RepeatMode.ALL) c.seekToDefaultPosition(0) else c.seekToNext()
            }
            c.play()
        }
    }

    fun previous() {
        val c = controller
        val curPos = c?.currentPosition ?: _positionMs.value
        if (curPos > 3000) { seekTo(0); return }
        withController { ctrl ->
            if (ctrl.hasPreviousMediaItem()) ctrl.seekToPreviousMediaItem() else ctrl.seekTo(0)
            ctrl.play()
        }
    }

    fun toggleShuffle() {
        _shuffle.value = !_shuffle.value
        controller?.let { applyShuffle(it) }
    }

    fun cycleRepeat() {
        _repeatMode.value = when (_repeatMode.value) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        controller?.let { applyRepeatMode(it) }
    }

    private fun applyRepeatMode(c: MediaController) {
        c.repeatMode = when (_repeatMode.value) {
            RepeatMode.OFF -> Player.REPEAT_MODE_OFF
            RepeatMode.ALL -> Player.REPEAT_MODE_ALL
            RepeatMode.ONE -> Player.REPEAT_MODE_ONE
        }
    }
    private fun applyShuffle(c: MediaController) { c.shuffleModeEnabled = _shuffle.value }

    private fun syncFromPlayer() {
        val c = controller ?: return
        _isPlaying.value = c.isPlaying
        _shuffle.value = c.shuffleModeEnabled
        _repeatMode.value = when (c.repeatMode) { Player.REPEAT_MODE_ONE -> RepeatMode.ONE; Player.REPEAT_MODE_ALL -> RepeatMode.ALL; else -> RepeatMode.OFF }
        syncDuration()
        _positionMs.value = c.currentPosition.coerceAtLeast(0L)
        syncCurrentFromPlayer()
        if (c.isPlaying) startTicker()
    }

    private fun syncDuration() {
        val c = controller ?: return
        val d = c.duration
        if (d > 0 && d != C.TIME_UNSET) _durationMs.value = d
        else _currSong.value?.let { if (it.durationMs > 0) _durationMs.value = it.durationMs }
    }

    private fun syncCurrentFromPlayer() {
        val c = controller ?: return
        val mediaId = c.currentMediaItem?.mediaId?.toLongOrNull() ?: return
        val list = _queue.value
        val idx = list.indexOfFirst { it.id == mediaId }
        if (idx >= 0) { _currentIndex.value = idx; _currSong.value = list[idx] }
        else songById[mediaId]?.let { _currSong.value = it }
    }

    private fun startTicker() {
        if (tickerJob?.isActive == true) return
        tickerJob = scope.launch {
            while (isActive) {
                val c = controller
                if (c != null) {
                    _positionMs.value = c.currentPosition.coerceAtLeast(0L)
                    val d = c.duration
                    if (d > 0 && d != C.TIME_UNSET) _durationMs.value = d
                    if (!c.isPlaying) break
                }
                delay(500)
            }
        }
    }

    private fun stopTicker() { tickerJob?.cancel(); tickerJob = null }

    fun release() {
        stopTicker()
        controller?.removeListener(playerListener)
        controller?.release()
        controller = null
    }
}

enum class RepeatMode { OFF, ALL, ONE }

private fun Song.toMediaItem(context: Context): MediaItem {
    // PlaybackService reads the cover from the song file (see SongArtLoader).
    val artUri = getUri()
    val meta = MediaMetadata.Builder()
        .setTitle(title)
        .setArtist(artist)
        .setAlbumTitle(albumName)
        .setArtworkUri(artUri)
        .build()
    return MediaItem.Builder()
        .setMediaId(id.toString())
        .setUri(getUri())
        .setMediaMetadata(meta)
        .setRequestMetadata(MediaItem.RequestMetadata.Builder().setMediaUri(getUri()).build())
        .build()
}