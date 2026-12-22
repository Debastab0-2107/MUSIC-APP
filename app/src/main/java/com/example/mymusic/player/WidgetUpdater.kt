package com.example.mymusic.player

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.util.Size
import androidx.media3.common.Player
import com.example.mymusic.ui.ArtworkResolver
import com.example.mymusic.widget.MusicWidget
import com.example.mymusic.widget.WidgetState
import java.util.concurrent.Executors

/**
 * Feeds the home-screen widget from the player while the playback service is alive.
 * Redraws on every change, once a second while playing (for the progress ring), and in a few
 * quick steps when the tonearm has to move.
 */
internal class WidgetUpdater(private val context: Context, val player: Player) : Player.Listener {

    private val handler = Handler(Looper.getMainLooper())
    private val artLoader = Executors.newSingleThreadExecutor()
    private var art: Bitmap? = null
    private var artFor: String? = null
    private var arm = 0f // 0 = parked, 1 = on the record

    private val frame = object : Runnable {
        override fun run() {
            handler.removeCallbacks(this)
            val target = if (player.isPlaying) 1f else 0f
            val moving = arm != target
            arm = if (target > arm) minOf(target, arm + 0.2f) else maxOf(target, arm - 0.2f)
            val awake = (context.getSystemService(Context.POWER_SERVICE) as PowerManager).isInteractive
            if (awake || !player.isPlaying) push()
            when {
                arm != target -> handler.postDelayed(this, 60L)
                player.isPlaying || moving -> handler.postDelayed(this, 1000L)
            }
        }
    }

    fun start() {
        active = this
        player.addListener(this)
        frame.run()
    }

    fun stop() {
        active = null
        handler.removeCallbacksAndMessages(null)
        player.removeListener(this)
        artLoader.shutdown()
        MusicWidget.showIdle(context)
    }

    override fun onEvents(player: Player, events: Player.Events) {
        loadArtIfNeeded()
        handler.post(frame)
    }

    fun push() {
        val item = player.currentMediaItem
        if (item == null) {
            MusicWidget.showIdle(context)
            return
        }
        val duration = player.duration
        MusicWidget.show(
            context,
            WidgetState(
                title = item.mediaMetadata.title?.toString() ?: "Unknown title",
                artist = item.mediaMetadata.artist?.toString() ?: "Unknown artist",
                art = art,
                playing = player.isPlaying,
                progress = if (duration > 0) (player.currentPosition.toFloat() / duration).coerceIn(0f, 1f) else 0f,
                arm = arm
            )
        )
    }

    private fun loadArtIfNeeded() {
        val item = player.currentMediaItem ?: return
        if (item.mediaId == artFor) return
        artFor = item.mediaId
        art = null
        val id = item.mediaId
        val uri: Uri? = item.mediaMetadata.artworkUri ?: item.localConfiguration?.uri
        artLoader.execute {
            val loaded = runCatching { context.contentResolver.loadThumbnail(uri!!, Size(256, 256), null) }
                .getOrElse { BitmapFactory.decodeResource(context.resources, ArtworkResolver.fallbackForId(id.toLongOrNull() ?: 0L)) }
            handler.post {
                // The song may have changed again while this one was loading.
                if (artFor == id && active === this) {
                    art = loaded
                    push()
                }
            }
        }
    }

    companion object {
        /** The running updater, if the service is alive. Main thread only. */
        var active: WidgetUpdater? = null
            private set
    }
}