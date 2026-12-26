package com.example.mymusic.widget

import com.example.mymusic.player.PlaybackService
import com.example.mymusic.player.LastSession
import android.net.Uri
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.media3.common.Player
import com.example.mymusic.player.WidgetUpdater

/** Receives the widget's button taps. The playback service runs in this same process. */
class MusicWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetUpdater.active?.push() ?: MusicWidget.showIdle(context)
    }

    /** The widget was resized: redraw it to the new size. */
    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        WidgetUpdater.active?.push() ?: MusicWidget.showIdle(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action
        if (action != ACTION_PREVIOUS && action != ACTION_PLAY_PAUSE && action != ACTION_NEXT) return

        val player = WidgetUpdater.active?.player
        if (player == null || player.mediaItemCount == 0) {
            // The system closed the player: start it again with the last song.
            val started = LastSession.lastSong(context) != null && runCatching {
                context.startForegroundService(resumeIntent(context, action))
            }.isSuccess
            if (!started) MusicWidget.showIdle(context)
            return
        }
        when (action) {
            ACTION_PLAY_PAUSE -> if (player.isPlaying) player.pause() else resume(player)
            ACTION_NEXT -> { player.seekToNextMediaItem(); resume(player) }
            ACTION_PREVIOUS -> {
                // Same rule as in the app: restart the song first, then go back.
                if (player.currentPosition > 3000 || !player.hasPreviousMediaItem()) player.seekTo(0)
                else player.seekToPreviousMediaItem()
                resume(player)
            }
        }
    }

    private fun resume(player: Player) {
        if (player.playbackState == Player.STATE_IDLE) player.prepare()
        if (player.playbackState == Player.STATE_ENDED) player.seekTo(0)
        player.play()
    }

    companion object {
        /** Starts the playback service and tells it which button was tapped. */
        fun resumeIntent(context: Context, action: String): Intent =
            Intent(context, PlaybackService::class.java)
                .setAction(PlaybackService.ACTION_WIDGET_RESUME)
                .putExtra(PlaybackService.EXTRA_WIDGET_COMMAND, action)
                .setData(Uri.parse("mymusic://widget/$action"))   // keeps the three buttons apart

        const val ACTION_PREVIOUS = "com.example.mymusic.widget.PREVIOUS"
        const val ACTION_PLAY_PAUSE = "com.example.mymusic.widget.PLAY_PAUSE"
        const val ACTION_NEXT = "com.example.mymusic.widget.NEXT"
    }
}