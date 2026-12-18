package com.koda.daw

import com.koda.daw.model.KodaPattern
import com.koda.daw.timeline.Timeline

/** Sends a [KodaPattern] to the native sequencer. */
object PatternPlayer {
    /**
     * Loads the pattern as the loop to play and returns how many notes the
     * engine accepted. All instruments currently share the one built-in synth voice.
     */
    fun load(pattern: KodaPattern): Int {
        val flat = IntArray(pattern.notes.size * 4)
        pattern.notes.forEachIndexed { index, note ->
            flat[index * 4] = Timeline.beatsToTicks(note.startBeat).toInt()
            flat[index * 4 + 1] = Timeline.beatsToTicks(note.durationBeats).toInt()
            flat[index * 4 + 2] = note.pitch
            flat[index * 4 + 3] = note.velocity
        }
        val lengthTicks = Timeline.beatsToTicks(pattern.lengthInBeats).toInt()
        return NativeEngine.setPattern(flat, lengthTicks)
    }
}
