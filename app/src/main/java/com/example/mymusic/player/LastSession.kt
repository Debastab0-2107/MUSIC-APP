package com.example.mymusic.player

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import com.example.mymusic.Song
import com.example.mymusic.ui.SongOverride
import com.example.mymusic.ui.SongRepository
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/**
 * The last queue, song and position, so music can start again without opening the app.
 * The preference names are the same ones the app's ViewModel uses.
 */
internal object LastSession {

    class Saved(val items: List<MediaItem>, val index: Int, val positionMs: Long)

    private fun prefs(context: Context) = context.getSharedPreferences("mymusic_prefs", Context.MODE_PRIVATE)

    /** The song that would play, with any edited title or artist. Null if there is none. */
    fun lastSong(context: Context): Song? {
        val allowed = context.checkSelfPermission(Manifest.permission.READ_MEDIA_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        val id = prefs(context).getLong("last_song_id", -1L)
        if (!allowed || id < 0) return null
        val song = runCatching { SongRepository(context).getSongById(id) }.getOrNull() ?: return null
        return edited(song, overrides(context))
    }

    fun load(context: Context): Saved? {
        val last = lastSong(context) ?: return null
        val byId = SongRepository(context).getAllSongs().associateBy { it.id }
        val ids: List<Long> = runCatching {
            Gson().fromJson<List<Long>>(
                prefs(context).getString("last_queue_ids", null),
                object : TypeToken<List<Long>>() {}.type
            )
        }.getOrNull() ?: emptyList()

        val edits = overrides(context)
        var queue = ids.mapNotNull { byId[it] }.map { edited(it, edits) }
        var index = queue.indexOfFirst { it.id == last.id }
        if (index < 0) {
            queue = listOf(last)
            index = 0
        }
        return Saved(queue.map { mediaItem(it) }, index, prefs(context).getLong("last_position_ms", 0L))
    }

    fun save(context: Context, player: Player, withQueue: Boolean) {
        val id = player.currentMediaItem?.mediaId?.toLongOrNull() ?: return
        val editor = prefs(context).edit()
            .putLong("last_song_id", id)
            .putLong("last_position_ms", player.currentPosition.coerceAtLeast(0L))
        if (withQueue) {
            val ids = (0 until minOf(player.mediaItemCount, 1000))
                .mapNotNull { player.getMediaItemAt(it).mediaId.toLongOrNull() }
            editor.putString("last_queue_ids", Gson().toJson(ids))
        }
        editor.apply()
    }

    private fun overrides(context: Context): Map<String, SongOverride> = runCatching {
        Gson().fromJson<Map<String, SongOverride>>(
            prefs(context).getString("song_overrides_json", null),
            object : TypeToken<Map<String, SongOverride>>() {}.type
        )
    }.getOrNull() ?: emptyMap()

    private fun edited(song: Song, overrides: Map<String, SongOverride>): Song {
        val o = overrides[song.id.toString()] ?: return song
        return song.copy(
            title = o.title ?: song.title,
            artist = o.artist ?: song.artist,
            albumName = o.albumName ?: song.albumName
        )
    }

    private fun mediaItem(song: Song): MediaItem = MediaItem.Builder()
        .setMediaId(song.id.toString())
        .setUri(song.getUri())
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(song.title)
                .setArtist(song.artist)
                .setAlbumTitle(song.albumName)
                .setArtworkUri(song.getUri())
                .build()
        )
        .setRequestMetadata(MediaItem.RequestMetadata.Builder().setMediaUri(song.getUri()).build())
        .build()
}