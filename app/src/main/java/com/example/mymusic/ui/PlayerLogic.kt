package com.example.mymusic.ui

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.min

/** Pure rules behind the player controls. No Android types, so they can be unit tested. */

/** The four states of the single shuffle/repeat button, in the order it cycles through them. */
enum class PlaybackMode(val label: String, val shuffle: Boolean, val repeat: RepeatMode) {
    NORMAL("Normal", false, RepeatMode.OFF),
    SHUFFLE("Shuffle", true, RepeatMode.OFF),
    REPEAT_ALL("Repeat all", false, RepeatMode.ALL),
    REPEAT_ONE("Repeat one", false, RepeatMode.ONE);

    fun next(): PlaybackMode = entries[(ordinal + 1) % entries.size]

    companion object {
        /** Repeat wins if an outside controller switched on both. */
        fun from(shuffle: Boolean, repeat: RepeatMode): PlaybackMode = when {
            repeat == RepeatMode.ONE -> REPEAT_ONE
            repeat == RepeatMode.ALL -> REPEAT_ALL
            shuffle -> SHUFFLE
            else -> NORMAL
        }
    }
}

/** The notification's shuffle button. Turning shuffle on switches repeat off. */
fun PlaybackMode.toggleShuffle(): PlaybackMode =
    if (this == PlaybackMode.SHUFFLE) PlaybackMode.NORMAL else PlaybackMode.SHUFFLE

/** The notification's repeat button: off, all, one, off. */
fun PlaybackMode.cycleRepeat(): PlaybackMode = when (this) {
    PlaybackMode.REPEAT_ALL -> PlaybackMode.REPEAT_ONE
    PlaybackMode.REPEAT_ONE -> PlaybackMode.NORMAL
    else -> PlaybackMode.REPEAT_ALL
}

/** One full turn of the record or click wheel moves the song this far. */
const val SEEK_MS_PER_TURN = 30_000L

/** Angle of a touch around a centre, in degrees. Grows clockwise on screen (y points down). */
fun touchAngle(x: Float, y: Float, centerX: Float, centerY: Float): Float =
    (atan2((y - centerY).toDouble(), (x - centerX).toDouble()) * 180.0 / PI).toFloat()

/** Shortest signed turn from one angle to another; positive is clockwise. */
fun angleDelta(from: Float, to: Float): Float {
    var d = (to - from) % 360f
    if (d > 180f) d -= 360f
    if (d < -180f) d += 360f
    return d
}

/** New position after turning by [degrees]. Stops just short of the end so a scrub never skips the song. */
fun scrubTarget(currentMs: Float, degrees: Float, durationMs: Long): Float =
    (currentMs + degrees / 360f * SEEK_MS_PER_TURN).coerceIn(0f, (durationMs - 500L).coerceAtLeast(0L).toFloat())

enum class WheelZone { VOLUME_UP, NEXT, VOLUME_DOWN, PREVIOUS, CENTER }

/** Which click-wheel control a tap landed on, or null outside the wheel. */
fun wheelZone(x: Float, y: Float, radius: Float, centerFraction: Float): WheelZone? {
    val dx = x - radius
    val dy = y - radius
    val distanceSquared = dx * dx + dy * dy
    if (distanceSquared > radius * radius) return null
    val hub = radius * centerFraction
    if (distanceSquared <= hub * hub) return WheelZone.CENTER
    val angle = touchAngle(x, y, radius, radius)
    return when {
        angle >= -135f && angle < -45f -> WheelZone.VOLUME_UP
        angle >= -45f && angle < 45f -> WheelZone.NEXT
        angle >= 45f && angle < 135f -> WheelZone.VOLUME_DOWN
        else -> WheelZone.PREVIOUS
    }
}

/**
 * Largest wheel that fits a [width] x [height] area (wheel centred at the top) while leaving
 * square buttons of side [button] in both bottom corners at least [gap] clear of it.
 */
fun wheelDiameter(width: Float, height: Float, button: Float, gap: Float): Float {
    val dx = width / 2f - button
    val c = height - button
    if (c <= 0f) return min(width, height).coerceAtLeast(0f)
    val maxRadius = (dx * dx + c * c - gap * gap) / (2f * (c + gap))
    return min(min(width, height), 2f * maxRadius).coerceAtLeast(0f)
}

/** How to edit the queue for "Play later": remove these indices (descending), then insert. */
data class PlayLaterPlan(val removeIndices: List<Int>, val insertIndex: Int)

/**
 * The song goes straight after the current one, ahead of songs already waiting, so the latest
 * request plays first. Asking for a waiting song again moves it to the front.
 * Returns null if the song is the one playing.
 */
fun planPlayLater(ids: List<String>, currentIndex: Int, songId: String): PlayLaterPlan? {
    if (currentIndex !in ids.indices || ids[currentIndex] == songId) return null
    val remove = ids.indices.filter { ids[it] == songId }.sortedDescending()
    // Removing copies that sit before the current song shifts it back, so count on what is left.
    val keep = ids.indices.filterNot { it in remove }
    return PlayLaterPlan(remove, keep.indexOf(currentIndex) + 1)
}

/** Reorders a shuffle order so that [block] plays straight after [current]. */
fun moveAfter(order: List<Int>, current: Int, block: List<Int>): List<Int> {
    if (current !in order || block.isEmpty()) return order
    val rest = order.filterNot { it in block }
    val at = rest.indexOf(current) + 1
    return rest.subList(0, at) + block + rest.subList(at, rest.size)
}