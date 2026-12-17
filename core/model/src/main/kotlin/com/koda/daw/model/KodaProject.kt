package com.koda.daw.model

/**
 * Canonical, device-local KODA project document.
 *
 * A Playlist PatternClip references a Pattern. A Pattern owns note data for
 * multiple instruments; notes are never stored directly on an instrument track.
 */
data class KodaProject(
    val id: String,
    val name: String,
    val tempo: Double = 120.0,
    val numerator: Int = 4,
    val denominator: Int = 4,
    val tracks: List<KodaTrack> = emptyList(),
    val instruments: List<KodaInstrument> = emptyList(),
    val patterns: List<KodaPattern> = emptyList(),
    val patternClips: List<KodaPatternClip> = emptyList()
)

/**
 * Playlist lanes are arrangement lanes, not instrument ownership.
 * INSTRUMENT lanes may optionally target an instrument for a linear workflow.
 */
data class KodaTrack(
    val id: String,
    val name: String,
    val type: TrackType,
    val instrumentId: String? = null
)

enum class TrackType { INSTRUMENT, AUDIO, MIDI, AUTOMATION }

/** One sound generator/channel in the Instrument Rack. */
data class KodaInstrument(
    val id: String,
    val name: String,
    val kind: InstrumentKind = InstrumentKind.SYNTH,
    val mixerChannelId: String? = null,
    val enabled: Boolean = true,
    val state: Map<String, String> = emptyMap()
)

enum class InstrumentKind { SYNTH, SAMPLER, DRUM, EXTERNAL_MIDI }

/**
 * A Pattern is a musical container shared by any number of instruments.
 * Each PatternNote targets exactly one instrument channel.
 */
data class KodaPattern(
    val id: String,
    val name: String,
    val lengthInBeats: Double = 16.0,
    val notes: List<KodaPatternNote> = emptyList()
)

data class KodaPatternNote(
    val id: String,
    val instrumentId: String,
    val pitch: Int,
    val startBeat: Double,
    val durationBeats: Double,
    val velocity: Int = 100
)

/** A Playlist instance of a Pattern; multiple clips may reference one Pattern. */
data class KodaPatternClip(
    val id: String,
    val patternId: String,
    val trackId: String,
    val startBeat: Double,
    val lengthInBeats: Double,
    val muted: Boolean = false
)
