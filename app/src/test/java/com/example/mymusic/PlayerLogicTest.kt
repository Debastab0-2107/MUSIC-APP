package com.example.mymusic

import com.example.mymusic.ui.PlayLaterPlan
import com.example.mymusic.ui.PlaybackMode
import com.example.mymusic.ui.WheelZone
import com.example.mymusic.ui.angleDelta
import com.example.mymusic.ui.cycleRepeat
import com.example.mymusic.ui.toggleShuffle
import com.example.mymusic.ui.moveAfter
import com.example.mymusic.ui.planPlayLater
import com.example.mymusic.ui.scrubTarget
import com.example.mymusic.ui.touchAngle
import com.example.mymusic.ui.wheelDiameter
import com.example.mymusic.ui.wheelZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerLogicTest {
    @Test
    fun modeButtonCyclesThroughAllFourStates() {
        var mode = PlaybackMode.NORMAL
        val seen = List(5) { mode.also { mode = mode.next() } }
        assertEquals(
            listOf(PlaybackMode.NORMAL, PlaybackMode.SHUFFLE, PlaybackMode.REPEAT_ALL, PlaybackMode.REPEAT_ONE, PlaybackMode.NORMAL),
            seen
        )
        PlaybackMode.entries.forEach { assertEquals(it, PlaybackMode.from(it.shuffle, it.repeat)) }
    }

    @Test
    fun notificationButtonsStayWithinTheFourModes() {
        assertEquals(PlaybackMode.SHUFFLE, PlaybackMode.REPEAT_ONE.toggleShuffle())
        assertEquals(PlaybackMode.NORMAL, PlaybackMode.SHUFFLE.toggleShuffle())
        assertEquals(PlaybackMode.REPEAT_ALL, PlaybackMode.SHUFFLE.cycleRepeat())
        assertEquals(PlaybackMode.REPEAT_ONE, PlaybackMode.REPEAT_ALL.cycleRepeat())
        assertEquals(PlaybackMode.NORMAL, PlaybackMode.REPEAT_ONE.cycleRepeat())
    }

    @Test
    fun turningCrossesTheWrapPointWithoutJumping() {
        assertEquals(20f, angleDelta(170f, -170f), 0.001f)
        assertEquals(-20f, angleDelta(-170f, 170f), 0.001f)
        assertEquals(10f, angleDelta(-5f, 5f), 0.001f)
        // Right of centre to below centre is clockwise on screen.
        assertEquals(90f, angleDelta(touchAngle(2f, 1f, 1f, 1f), touchAngle(1f, 2f, 1f, 1f)), 0.001f)
    }

    @Test
    fun scrubStaysInsideTheSong() {
        assertEquals(40_000f, scrubTarget(10_000f, 360f, 100_000L), 0.5f)
        assertEquals(0f, scrubTarget(1_000f, -360f, 100_000L), 0.5f)
        assertEquals(99_500f, scrubTarget(99_000f, 360f, 100_000L), 0.5f)
        assertEquals(0f, scrubTarget(0f, 90f, 0L), 0.5f)
    }

    @Test
    fun wheelHasFourRegionsAndACentre() {
        assertEquals(WheelZone.CENTER, wheelZone(100f, 100f, 100f, 0.38f))
        assertEquals(WheelZone.VOLUME_UP, wheelZone(100f, 20f, 100f, 0.38f))
        assertEquals(WheelZone.NEXT, wheelZone(180f, 100f, 100f, 0.38f))
        assertEquals(WheelZone.VOLUME_DOWN, wheelZone(100f, 180f, 100f, 0.38f))
        assertEquals(WheelZone.PREVIOUS, wheelZone(20f, 100f, 100f, 0.38f))
        assertNull(wheelZone(2f, 2f, 100f, 0.38f))
    }

    @Test
    fun wheelNeverTouchesTheCornerButtons() {
        for (w in 240..520 step 7) for (h in 160..520 step 7) {
            val d = wheelDiameter(w.toFloat(), h.toFloat(), 48f, 4f)
            val r = d / 2f
            val dx = w / 2f - 48f
            val dy = (h - 48f - r).coerceAtLeast(0f)
            assertTrue("overlap at $w x $h", dx * dx + dy * dy >= r * r - 1f)
            assertTrue(d <= w && d <= h)
        }
    }

    @Test
    fun playLaterKeepsRequestOrderAndTheRestOfTheQueue() {
        fun apply(ids: MutableList<String>, waiting: MutableList<Boolean>, current: String, song: String) {
            val plan = planPlayLater(ids, waiting, ids.indexOf(current), song) ?: return
            plan.removeIndices.forEach { ids.removeAt(it); waiting.removeAt(it) }
            ids.add(plan.insertIndex, song)
            waiting.add(plan.insertIndex, true)
        }
        val ids = mutableListOf("A", "B", "C", "D")
        val waiting = mutableListOf(false, false, false, false)
        apply(ids, waiting, "A", "C")
        assertEquals(listOf("A", "C", "B", "D"), ids)
        apply(ids, waiting, "A", "D")
        assertEquals(listOf("A", "C", "D", "B"), ids)
        apply(ids, waiting, "A", "C")
        assertEquals(listOf("A", "D", "C", "B"), ids)
    }

    @Test
    fun playLaterMovesASongFromBeforeTheCurrentOne() {
        assertEquals(PlayLaterPlan(listOf(0), 2), planPlayLater(listOf("A", "B", "C", "D"), List(4) { false }, 2, "A"))
        assertNull(planPlayLater(listOf("A"), listOf(false), 0, "A"))
    }

    @Test
    fun shuffleOrderPutsWaitingSongsNext() {
        assertEquals(listOf(3, 0, 1, 2, 4), moveAfter(listOf(3, 2, 0, 4, 1), 0, listOf(1, 2)))
    }
}