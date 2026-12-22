package com.example.mymusic.player

import android.content.Context
import android.os.Bundle
import androidx.media3.common.Player
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.example.mymusic.ui.PlaybackMode
import com.example.mymusic.ui.RepeatMode
import com.example.mymusic.ui.cycleRepeat
import com.example.mymusic.ui.toggleShuffle
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

private const val ACTION_SHUFFLE = "com.example.mymusic.SHUFFLE"
private const val ACTION_REPEAT = "com.example.mymusic.REPEAT"

/** The mode the player is really in. */
private fun Player.playbackMode(): PlaybackMode = PlaybackMode.from(
    shuffleModeEnabled,
    when (repeatMode) {
        Player.REPEAT_MODE_ONE -> RepeatMode.ONE
        Player.REPEAT_MODE_ALL -> RepeatMode.ALL
        else -> RepeatMode.OFF
    }
)

/** Shuffle and repeat buttons in the media notification and on the lock screen. */
@OptIn(androidx.media3.common.util.UnstableApi::class)
internal class ModeButtons(private val context: Context) : MediaSession.Callback {

    fun layout(player: Player): List<CommandButton> {
        val shuffle = CommandButton.Builder(
            if (player.shuffleModeEnabled) CommandButton.ICON_SHUFFLE_ON else CommandButton.ICON_SHUFFLE_OFF
        )
            .setDisplayName(if (player.shuffleModeEnabled) "Shuffle on" else "Shuffle off")
            .setSessionCommand(SessionCommand(ACTION_SHUFFLE, Bundle.EMPTY))
            .build()
        val (icon, label) = when (player.repeatMode) {
            Player.REPEAT_MODE_ONE -> CommandButton.ICON_REPEAT_ONE to "Repeat one"
            Player.REPEAT_MODE_ALL -> CommandButton.ICON_REPEAT_ALL to "Repeat all"
            else -> CommandButton.ICON_REPEAT_OFF to "Repeat off"
        }
        val repeat = CommandButton.Builder(icon)
            .setDisplayName(label)
            .setSessionCommand(SessionCommand(ACTION_REPEAT, Bundle.EMPTY))
            .build()
        return listOf(shuffle, repeat)
    }

    /** Redraws the buttons and remembers the mode whenever it changes, from any source. */
    fun follow(session: MediaSession, player: Player) {
        player.addListener(object : Player.Listener {
            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) = refresh()
            override fun onRepeatModeChanged(repeatMode: Int) = refresh()

            private fun refresh() {
                session.setCustomLayout(layout(player))
                val mode = player.playbackMode()
                // Same keys the app reads at start-up.
                context.getSharedPreferences("mymusic_prefs", Context.MODE_PRIVATE).edit()
                    .putBoolean("playback_shuffle", mode.shuffle)
                    .putString("playback_repeat", mode.repeat.name)
                    .apply()
            }
        })
    }

    override fun onConnect(session: MediaSession, controller: MediaSession.ControllerInfo): MediaSession.ConnectionResult {
        val commands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
            .add(SessionCommand(ACTION_SHUFFLE, Bundle.EMPTY))
            .add(SessionCommand(ACTION_REPEAT, Bundle.EMPTY))
            .build()
        return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
            .setAvailableSessionCommands(commands)
            .build()
    }

    override fun onCustomCommand(
        session: MediaSession,
        controller: MediaSession.ControllerInfo,
        customCommand: SessionCommand,
        args: Bundle
    ): ListenableFuture<SessionResult> {
        val player = session.player
        val mode = when (customCommand.customAction) {
            ACTION_SHUFFLE -> player.playbackMode().toggleShuffle()
            ACTION_REPEAT -> player.playbackMode().cycleRepeat()
            else -> return Futures.immediateFuture(SessionResult(SessionResult.RESULT_ERROR_NOT_SUPPORTED))
        }
        player.shuffleModeEnabled = mode.shuffle
        player.repeatMode = when (mode.repeat) {
            RepeatMode.OFF -> Player.REPEAT_MODE_OFF
            RepeatMode.ALL -> Player.REPEAT_MODE_ALL
            RepeatMode.ONE -> Player.REPEAT_MODE_ONE
        }
        return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
    }
}