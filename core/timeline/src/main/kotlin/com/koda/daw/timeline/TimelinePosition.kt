package com.koda.daw.timeline

/**
 * Musical position. [bar] and [beat] are zero-based; [tick] is the offset
 * inside the beat, in the range 0 until [Timeline.PPQ].
 */
data class TimelinePosition(val bar: Long, val beat: Int, val tick: Int)

/** Conversions between beats (quarter notes), ticks, bars and seconds. */
object Timeline {
    /** Pulses per quarter note. */
    const val PPQ: Int = 480

    fun beatsToTicks(beats: Double): Long = Math.round(beats * PPQ)

    fun ticksToBeats(ticks: Long): Double = ticks.toDouble() / PPQ

    /** Length of one bar, in quarter-note beats. */
    fun beatsPerBar(numerator: Int, denominator: Int): Double {
        require(numerator > 0) { "numerator must be positive" }
        require(denominator > 0) { "denominator must be positive" }
        return numerator * 4.0 / denominator
    }

    /**
     * Converts an absolute tick to a bar/beat/tick position. A "beat" here is
     * one denominator-note (e.g. an eighth note in 6/8).
     */
    fun ticksToPosition(ticks: Long, numerator: Int, denominator: Int): TimelinePosition {
        require(ticks >= 0) { "ticks must not be negative" }
        require(numerator > 0) { "numerator must be positive" }
        require(denominator > 0) { "denominator must be positive" }
        val ticksPerBeat = PPQ * 4L / denominator
        require(ticksPerBeat > 0) { "denominator too large for PPQ" }
        val ticksPerBar = ticksPerBeat * numerator
        val bar = ticks / ticksPerBar
        val inBar = ticks % ticksPerBar
        return TimelinePosition(
            bar = bar,
            beat = (inBar / ticksPerBeat).toInt(),
            tick = (inBar % ticksPerBeat).toInt()
        )
    }

    fun positionToTicks(position: TimelinePosition, numerator: Int, denominator: Int): Long {
        require(numerator > 0) { "numerator must be positive" }
        require(denominator > 0) { "denominator must be positive" }
        val ticksPerBeat = PPQ * 4L / denominator
        require(ticksPerBeat > 0) { "denominator too large for PPQ" }
        return (position.bar * numerator + position.beat) * ticksPerBeat + position.tick
    }

    fun beatsToSeconds(beats: Double, tempoBpm: Double): Double {
        require(tempoBpm > 0.0) { "tempo must be positive" }
        return beats * 60.0 / tempoBpm
    }

    fun secondsToBeats(seconds: Double, tempoBpm: Double): Double {
        require(tempoBpm > 0.0) { "tempo must be positive" }
        return seconds * tempoBpm / 60.0
    }
}
