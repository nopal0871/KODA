package com.koda.daw.importer.midi

import com.koda.daw.midi.MidiNote
import com.koda.daw.midi.MidiSequence
import com.koda.daw.midi.MidiTempoChange
import com.koda.daw.midi.MidiTimeSignature
import com.koda.daw.midi.MidiWriter
import com.koda.daw.model.InstrumentKind
import com.koda.daw.model.KodaProject
import com.koda.daw.timeline.Timeline

class MidiExportResult(val bytes: ByteArray, val warnings: List<String>)

/**
 * Converts a KODA project into a Standard MIDI File: one MIDI track per
 * instrument, notes placed at clip start + note start. Muted clips are
 * skipped, and notes are cut at the end of their clip.
 */
object MidiExporter {
    private const val DRUM_CHANNEL = 9
    private val validDenominators = setOf(1, 2, 4, 8, 16, 32)

    fun export(project: KodaProject): MidiExportResult {
        val warnings = mutableListOf<String>()

        // Channel assignment: drums on channel 10 (index 9), others rotate over the remaining 15.
        val channels = HashMap<String, Int>()
        var melodic = 0
        for (instrument in project.instruments) {
            if (instrument.kind == InstrumentKind.DRUM) {
                channels[instrument.id] = DRUM_CHANNEL
            } else {
                val slot = melodic % 15
                channels[instrument.id] = if (slot < DRUM_CHANNEL) slot else slot + 1
                melodic++
            }
        }
        if (melodic > 15) {
            warnings.add("More than 15 melodic instruments; MIDI channels were shared.")
        }
        val trackIds = project.instruments.withIndex().associate { (index, instrument) -> instrument.id to index + 1 }
        val patterns = project.patterns.associateBy { it.id }

        val notes = mutableListOf<MidiNote>()
        var mutedClips = 0
        var missingPatterns = 0
        var missingInstruments = 0
        var invalidNotes = 0
        for (clip in project.patternClips) {
            if (clip.muted) {
                mutedClips++
                continue
            }
            val pattern = patterns[clip.patternId]
            if (pattern == null) {
                missingPatterns++
                continue
            }
            val clipEnd = clip.startBeat + clip.lengthInBeats
            for (note in pattern.notes) {
                val trackId = trackIds[note.instrumentId]
                val channel = channels[note.instrumentId]
                if (trackId == null || channel == null) {
                    missingInstruments++
                    continue
                }
                if (note.pitch !in 0..127 || !(note.startBeat >= 0.0) || !(note.durationBeats > 0.0)) {
                    invalidNotes++
                    continue
                }
                if (note.startBeat >= clip.lengthInBeats) continue
                val startBeat = clip.startBeat + note.startBeat
                val endBeat = minOf(startBeat + note.durationBeats, clipEnd)
                val startTick = Timeline.beatsToTicks(startBeat)
                val duration = Timeline.beatsToTicks(endBeat) - startTick
                if (duration <= 0L) continue
                notes.add(
                    MidiNote(trackId, channel, note.pitch, note.velocity.coerceIn(1, 127), startTick, duration)
                )
            }
        }
        if (mutedClips > 0) warnings.add("$mutedClips muted clip(s) were not exported.")
        if (missingPatterns > 0) warnings.add("$missingPatterns clip(s) referenced a missing pattern and were skipped.")
        if (missingInstruments > 0) warnings.add("$missingInstruments note(s) referenced a missing instrument and were skipped.")
        if (invalidNotes > 0) warnings.add("$invalidNotes note(s) had invalid pitch or timing and were skipped.")

        var tempo = project.tempo
        if (!(tempo > 0.0) || tempo.isInfinite()) {
            warnings.add("Invalid tempo; exported at 120 BPM.")
            tempo = 120.0
        }
        val rawMicros = Math.round(60_000_000.0 / tempo)
        val micros = rawMicros.coerceIn(1L, 0xFFFFFFL).toInt()
        if (micros.toLong() != rawMicros) warnings.add("Tempo is outside the range MIDI can represent and was clamped.")

        var numerator = project.numerator
        var denominator = project.denominator
        if (numerator !in 1..255 || denominator !in validDenominators) {
            warnings.add("Invalid time signature; exported as 4/4.")
            numerator = 4
            denominator = 4
        }

        val sequence = MidiSequence(
            ppq = Timeline.PPQ,
            notes = notes.sortedWith(compareBy({ it.startTick }, { it.note }, { it.track })),
            tempos = listOf(MidiTempoChange(0, micros)),
            timeSignatures = listOf(MidiTimeSignature(0, numerator, denominator)),
            trackNames = project.instruments.withIndex().associate { (index, instrument) -> index + 1 to instrument.name }
        )
        return MidiExportResult(MidiWriter.write(sequence), warnings)
    }
}
