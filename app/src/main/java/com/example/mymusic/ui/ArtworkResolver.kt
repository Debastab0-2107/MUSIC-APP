package com.example.mymusic.ui

import com.example.mymusic.R
import com.example.mymusic.Song
import kotlin.math.abs

/**
 * Resolves artwork for a song. Uses embedded album art when present; otherwise
 * picks a deterministic fallback from the packaged `icons/` drawables based on
 * a stable per-track seed (id/uri) so it doesn't flicker and distributes across icons.
 */
object ArtworkResolver {
    // Fallbacks copied from project /icons into res/drawable-nodpi (see README/commit).
    private val fallbackDrawables = listOf(
        R.drawable.fallback_art_0,
        R.drawable.fallback_art_1,
        R.drawable.fallback_art_2,
        R.drawable.fallback_art_3,
        R.drawable.fallback_art_4,
        R.drawable.fallback_art_5,
        R.drawable.fallback_art_6,
        R.drawable.fallback_art_7,
        R.drawable.fallback_art_8,
    )

    fun fallbackFor(song: Song?): Int = fallbackForId(song?.id ?: 0L)

    fun fallbackForId(id: Long): Int {
        val idx = abs(id.hashCode()) % fallbackDrawables.size
        return fallbackDrawables[idx]
    }

    /** Model for Coil: album art URI when present, else a local drawable fallback. */
    fun modelFor(song: Song?): Any {
        val uri = song?.getAlbumArtUri()
        return uri ?: fallbackFor(song)
    }

    fun modelFor(songId: Long, albumId: Long?, hasAlbumArtUri: android.net.Uri?): Any {
        return hasAlbumArtUri ?: fallbackForId(songId)
    }
}
