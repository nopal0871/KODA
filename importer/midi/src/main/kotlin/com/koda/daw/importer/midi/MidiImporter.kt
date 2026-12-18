package com.koda.daw.importer.midi

import com.koda.daw.midi.MidiParseException
import com.koda.daw.midi.MidiParser
import com.koda.daw.midi.MidiSequence
import com.koda.daw.model.InstrumentKind
import com.koda.daw.model.KodaInstrument
import com.koda.daw.model.KodaPattern
import com.koda.daw.model.KodaPatternClip
import com.koda.daw.model.KodaPatternNote
import com.koda.daw.model.KodaProject
import com.koda.daw.model.KodaTrack
import com.koda.daw.model.TrackType
import com.koda.daw.timeline.Timeline

class MidiImportResult(val project: KodaProject, val warnings: List<String>)

/**
 * Converts a Standard MIDI File into a KODA project: one instrument and one
 * playlist lane per (MIDI track, channel) that has notes, a single shared
 * Pattern holding every note, and one Pattern Clip that plays it.
 */
object MidiImporter {
    private const val DRUM_CHANNEL = 9

    /** @throws MidiParseException if the bytes are not a supported MIDI file. */
    fun importMidi(
        bytes: ByteArray,
        projectName: String = "Imported MIDI",
        projectId: String = "midi-import"
    ): MidiImportResult = fromSequence(MidiParser.parse(bytes), projectName, projectId)

    fun fromSequence(
        sequence: MidiSequence,
        projectName: String = "Imported MIDI",
        projectId: String = "midi-import"
    ): MidiImportResult {
        val warnings = sequence.warnings.toMutableList()
        val ppq = sequence.ppq.toDouble()

        val tempo = sequence.tempos.firstOrNull()?.bpm ?: 120.0
        if (sequence.tempos.size > 1) {
            warnings.add(
                "MIDI has ${sequence.tempos.size} tempo changes; only the first ($tempo BPM) was imported."
            )
        }
        val signature = sequence.timeSignatures.firstOrNull()
        val numerator = signature?.numerator ?: 4
        val denominator = signature?.denominator ?: 4
        if (sequence.timeSignatures.size > 1) {
            warnings.add(
                "MIDI has ${sequence.timeSignatures.size} time signatures; only the first ($numerator/$denominator) was imported."
            )
        }

        val base = KodaProject(
            id = projectId,
            name = projectName,
            tempo = tempo,
            numerator = numerator,
            denominator = denominator
        )
        if (sequence.notes.isEmpty()) {
            warnings.add("MIDI file contains no notes.")
            return MidiImportResult(base, warnings)
        }

        val groups = sequence.notes
            .groupBy { it.track to it.channel }
            .toSortedMap(compareBy<Pair<Int, Int>>({ it.first }, { it.second }))

        val instruments = mutableListOf<KodaInstrument>()
        val lanes = mutableListOf<KodaTrack>()
        for (key in groups.keys) {
            val (track, channel) = key
            val id = "inst-$track-$channel"
            val trackName = sequence.trackNames[track]?.takeIf { it.isNotBlank() }
            val name = when {
                trackName != null -> "$trackName (ch ${channel + 1})"
                channel == DRUM_CHANNEL -> "Drums"
                else -> "Channel ${channel + 1}"
            }
            instruments.add(
                KodaInstrument(
                    id = id,
                    name = name,
                    kind = if (channel == DRUM_CHANNEL) InstrumentKind.DRUM else InstrumentKind.SYNTH
                )
            )
            lanes.add(KodaTrack("lane-$track-$channel", name, TrackType.INSTRUMENT, id))
        }

        var zeroLength = 0
        var maxEndBeats = 0.0
        val patternNotes = mutableListOf<KodaPatternNote>()
        for (note in sequence.notes) {
            val durationTicks = if (note.durationTicks <= 0L) {
                zeroLength++
                1L
            } else {
                note.durationTicks
            }
            val start = note.startTick / ppq
            val duration = durationTicks / ppq
            maxEndBeats = maxOf(maxEndBeats, start + duration)
            patternNotes.add(
                KodaPatternNote(
                    id = "note-${patternNotes.size + 1}",
                    instrumentId = "inst-${note.track}-${note.channel}",
                    pitch = note.note,
                    startBeat = start,
                    durationBeats = duration,
                    velocity = note.velocity
                )
            )
        }
        if (zeroLength > 0) {
            warnings.add("$zeroLength note(s) had zero length and were given the shortest possible length.")
        }

        val beatsPerBar = Timeline.beatsPerBar(numerator, denominator)
        val length = maxOf(1.0, Math.ceil(maxEndBeats / beatsPerBar)) * beatsPerBar

        val project = base.copy(
            tracks = lanes,
            instruments = instruments,
            patterns = listOf(KodaPattern("pattern-1", "Imported MIDI", length, patternNotes)),
            patternClips = listOf(KodaPatternClip("clip-1", "pattern-1", lanes.first().id, 0.0, length))
        )
        return MidiImportResult(project, warnings)
    }
}
