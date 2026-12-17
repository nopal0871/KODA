package com.koda.daw.midi

data class MidiEvent(
    val tick: Long,
    val note: Int,
    val velocity: Int,
    val duration: Long
)
