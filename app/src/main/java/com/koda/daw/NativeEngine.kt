package com.koda.daw

/**
 * Bridge to the native audio engine.
 *
 * Threading: call [noteOn], [noteOff] and [allNotesOff] from ONE thread only
 * (the UI thread); the native event queue has a single producer. The same
 * goes for [setPattern], [setTempo], [transportPlay] and [transportStop]. [start] and
 * [stop] may be called from any thread.
 */
object NativeEngine {
    init { System.loadLibrary("koda_audio") }

    external fun status(): String

    /** Opens the output stream if needed. Returns false if no audio stream could be started. */
    external fun start(): Boolean
    external fun stop()

    external fun noteOn(note: Int, velocity: Int)
    external fun noteOff(note: Int)
    external fun allNotesOff()

    /**
     * Loads the loop to play. [notes] holds quadruples
     * [startTick, durationTicks, pitch, velocity] at 480 ticks per quarter note.
     * Returns how many notes were accepted (invalid or excess notes are skipped).
     * Safe to call while playing.
     */
    external fun setPattern(notes: IntArray, lengthTicks: Int): Int
    external fun setTempo(bpm: Double)
    external fun transportPlay()
    external fun transportStop()
}
