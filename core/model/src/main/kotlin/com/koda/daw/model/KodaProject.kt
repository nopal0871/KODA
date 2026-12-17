package com.koda.daw.model

data class KodaProject(
    val id: String,
    val name: String,
    val tempo: Double = 120.0,
    val numerator: Int = 4,
    val denominator: Int = 4,
    val tracks: List<KodaTrack> = emptyList()
)

data class KodaTrack(
    val id: String,
    val name: String,
    val type: TrackType
)

enum class TrackType { INSTRUMENT, AUDIO, MIDI, AUTOMATION }
