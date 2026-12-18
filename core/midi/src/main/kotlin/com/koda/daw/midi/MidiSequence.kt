package com.koda.daw.midi

/** A note with absolute start and length in MIDI ticks. [track] is the MTrk chunk index. */
data class MidiNote(
    val track: Int,
    val channel: Int,
    val note: Int,
    val velocity: Int,
    val startTick: Long,
    val durationTicks: Long
)

data class MidiTempoChange(val tick: Long, val microsPerQuarter: Int) {
    val bpm: Double get() = 60_000_000.0 / microsPerQuarter
}

data class MidiTimeSignature(val tick: Long, val numerator: Int, val denominator: Int)

/**
 * Content of a Standard MIDI File that KODA understands. Anything else
 * (controllers, pitch bend, sysex, ...) is dropped and counted in [warnings].
 */
data class MidiSequence(
    val ppq: Int,
    val notes: List<MidiNote> = emptyList(),
    val tempos: List<MidiTempoChange> = emptyList(),
    val timeSignatures: List<MidiTimeSignature> = emptyList(),
    val trackNames: Map<Int, String> = emptyMap(),
    val warnings: List<String> = emptyList()
)

class MidiParseException(message: String) : Exception(message)
