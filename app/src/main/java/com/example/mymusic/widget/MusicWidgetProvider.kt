package com.example.mymusic.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import androidx.media3.common.Player
import com.example.mymusic.player.WidgetUpdater

/** Receives the widget's button taps. The playback service runs in this same process. */
class MusicWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetUpdater.active?.push() ?: MusicWidget.showIdle(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action
        if (action != ACTION_PREVIOUS && action != ACTION_PLAY_PAUSE && action != ACTION_NEXT) return

        val player = WidgetUpdater.active?.player
        if (player == null || player.mediaItemCount == 0) {
            // The system closed the player. Redraw so that the next tap opens the app.
            MusicWidget.showIdle(context)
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
        const val ACTION_PREVIOUS = "com.example.mymusic.widget.PREVIOUS"
        const val ACTION_PLAY_PAUSE = "com.example.mymusic.widget.PLAY_PAUSE"
        const val ACTION_NEXT = "com.example.mymusic.widget.NEXT"
    }
}