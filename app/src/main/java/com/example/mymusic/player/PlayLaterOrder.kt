package com.example.mymusic.player

import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ShuffleOrder.DefaultShuffleOrder
import com.example.mymusic.ui.moveAfter

/** Marks a queue item that was added with "Play later". */
const val EXTRA_PLAY_LATER = "play_later"

val MediaItem.isPlayLater: Boolean
    get() = mediaMetadata.extras?.getBoolean(EXTRA_PLAY_LATER) == true

/**
 * "Play later" items sit right after the current item in the queue. That is not enough in two
 * cases, handled here: shuffle follows its own order, and repeat-one never leaves the song.
 */
@OptIn(androidx.media3.common.util.UnstableApi::class)
internal class PlayLaterOrder(private val player: ExoPlayer) : Player.Listener {

    override fun onEvents(player: Player, events: Player.Events) {
        if (events.containsAny(
                Player.EVENT_TIMELINE_CHANGED,
                Player.EVENT_MEDIA_ITEM_TRANSITION,
                Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED,
                Player.EVENT_REPEAT_MODE_CHANGED
            )
        ) {
            // A fresh random order every time shuffle is switched on.
            if (events.contains(Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED)) reshuffle()
            apply()
        }
    }

    private fun reshuffle() {
        val count = player.mediaItemCount
        val current = player.currentMediaItemIndex
        if (!player.shuffleModeEnabled || count < 2 || current !in 0 until count) return
        // Current song first, then any "Play later" songs, then everything else mixed up.
        val waiting = (current + 1 until count).takeWhile { player.getMediaItemAt(it).isPlayLater }
        val rest = (0 until count).filter { it != current && it !in waiting }.shuffled()
        val order = listOf(current) + waiting + rest
        player.setShuffleOrder(DefaultShuffleOrder(order.toIntArray(), System.nanoTime()))
    }

    override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
        if (reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM && player.hasNextMediaItem()) {
            player.seekToNextMediaItem()
            player.play()
        }
    }

    private fun apply() {
        val count = player.mediaItemCount
        val current = player.currentMediaItemIndex
        val waiting = (current + 1 until count).takeWhile { player.getMediaItemAt(it).isPlayLater }
        // With repeat-one, stop at the end of this song so we can move on to the waiting one.
        player.pauseAtEndOfMediaItems = player.repeatMode == Player.REPEAT_MODE_ONE && waiting.isNotEmpty()

        if (!player.shuffleModeEnabled || waiting.isEmpty()) return
        val timeline = player.currentTimeline
        val order = generateSequence(timeline.getFirstWindowIndex(true).takeIf { it != C.INDEX_UNSET }) { index ->
            timeline.getNextWindowIndex(index, Player.REPEAT_MODE_OFF, true).takeIf { it != C.INDEX_UNSET }
        }.toList()
        val wanted = moveAfter(order, current, waiting)
        // Setting the order raises another timeline event, which then finds nothing to change.
        if (wanted != order && wanted.size == count) {
            player.setShuffleOrder(DefaultShuffleOrder(wanted.toIntArray(), System.nanoTime()))
        }
    }
}