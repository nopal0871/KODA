package com.koda.daw.timeline

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class TimelineTest {
    @Test
    fun beatsAndTicksRoundTrip() {
        assertEquals(480L, Timeline.beatsToTicks(1.0))
        assertEquals(240L, Timeline.beatsToTicks(0.5))
        assertEquals(2.5, Timeline.ticksToBeats(1200L))
    }

    @Test
    fun beatsPerBarFollowsTimeSignature() {
        assertEquals(4.0, Timeline.beatsPerBar(4, 4))
        assertEquals(3.0, Timeline.beatsPerBar(3, 4))
        assertEquals(3.0, Timeline.beatsPerBar(6, 8))
    }

    @Test
    fun ticksToPositionIn44() {
        // One bar = 4 * 480 = 1920 ticks.
        assertEquals(TimelinePosition(0, 0, 0), Timeline.ticksToPosition(0, 4, 4))
        assertEquals(TimelinePosition(0, 1, 100), Timeline.ticksToPosition(580, 4, 4))
        assertEquals(TimelinePosition(1, 0, 0), Timeline.ticksToPosition(1920, 4, 4))
        assertEquals(TimelinePosition(2, 3, 479), Timeline.ticksToPosition(2 * 1920 + 3 * 480 + 479, 4, 4))
    }

    @Test
    fun ticksToPositionIn68UsesEighthNoteBeats() {
        // Eighth note = 240 ticks, bar = 6 * 240 = 1440 ticks.
        assertEquals(TimelinePosition(0, 5, 239), Timeline.ticksToPosition(1439, 6, 8))
        assertEquals(TimelinePosition(1, 0, 0), Timeline.ticksToPosition(1440, 6, 8))
    }

    @Test
    fun positionRoundTrips() {
        for (ticks in listOf(0L, 1L, 479L, 480L, 1919L, 1920L, 12345L)) {
            val position = Timeline.ticksToPosition(ticks, 4, 4)
            assertEquals(ticks, Timeline.positionToTicks(position, 4, 4))
        }
    }

    @Test
    fun tempoConversions() {
        assertEquals(2.0, Timeline.beatsToSeconds(4.0, 120.0))
        assertEquals(4.0, Timeline.secondsToBeats(2.0, 120.0))
    }

    @Test
    fun invalidArgumentsAreRejected() {
        assertFailsWith<IllegalArgumentException> { Timeline.ticksToPosition(-1, 4, 4) }
        assertFailsWith<IllegalArgumentException> { Timeline.ticksToPosition(0, 0, 4) }
        assertFailsWith<IllegalArgumentException> { Timeline.beatsToSeconds(1.0, 0.0) }
    }
}
