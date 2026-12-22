package com.example.mymusic.player

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Size
import androidx.media3.common.util.BitmapLoader
import androidx.media3.session.CacheBitmapLoader
import com.example.mymusic.ui.ArtworkResolver
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import android.app.PendingIntent
import android.content.Intent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.mymusic.MainActivity
import com.example.mymusic.player.AudioFxManager

/**
 * Media3 MediaSessionService that owns playback and provides the system
 * media notification (lock screen / shade) with play/pause/prev/next/seek.
 */
@OptIn(androidx.media3.common.util.UnstableApi::class)
class PlaybackService : MediaSessionService() {
    private var player: ExoPlayer? = null
    private var mediaSession: MediaSession? = null
    private var widgetUpdater: WidgetUpdater? = null

    override fun onCreate() {
        super.onCreate()
        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()

        val exo = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()

        exo.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                AudioFxManager.attach(audioSessionId)
            }
        })
        exo.addListener(PlayLaterOrder(exo))
        // attach if already available
        if (exo.audioSessionId != 0) AudioFxManager.attach(exo.audioSessionId)

        val sessionActivityIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_PLAYER, true)
        }
        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            0,
            sessionActivityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val modeButtons = ModeButtons(applicationContext)

        mediaSession = MediaSession.Builder(this, exo)
            .setCallback(modeButtons)
            .setCustomLayout(modeButtons.layout(exo))
            .setSessionActivity(sessionActivityPendingIntent)
            .setBitmapLoader(CacheBitmapLoader(SongArtLoader(applicationContext)))
            .build()

        // Keep the notification icons and the home-screen widget in step with the player.
        mediaSession?.let { modeButtons.follow(it, exo) }
        widgetUpdater = WidgetUpdater(applicationContext, exo).also { it.start() }

        player = exo
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val p = player
        if (p == null || !p.playWhenReady || p.mediaItemCount == 0) {
            stopSelf()
        }
        // If playing, keep service alive for notification controls.
    }

    override fun onDestroy() {
        widgetUpdater?.stop()
        widgetUpdater = null
        AudioFxManager.release()
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        player = null
        super.onDestroy()
    }
}

/** Gives the notification the song's own cover, or the same default picture the app shows. */
@OptIn(androidx.media3.common.util.UnstableApi::class)
private class SongArtLoader(private val context: Context) : BitmapLoader {
    private val executor = MoreExecutors.listeningDecorator(Executors.newSingleThreadExecutor())

    override fun supportsMimeType(mimeType: String): Boolean = mimeType.startsWith("image/")

    override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> =
        executor.submit(Callable {
            requireNotNull(BitmapFactory.decodeByteArray(data, 0, data.size)) { "Bad image" }
        })

    override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> =
        executor.submit(Callable {
            runCatching { context.contentResolver.loadThumbnail(uri, Size(512, 512), null) }
                .getOrElse {
                    val id = uri.lastPathSegment?.toLongOrNull() ?: 0L
                    BitmapFactory.decodeResource(context.resources, ArtworkResolver.fallbackForId(id))
                }
        })
}