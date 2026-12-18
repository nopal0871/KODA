package com.koda.daw.importer.midi

import com.koda.daw.midi.MidiNote
import com.koda.daw.midi.MidiParseException
import com.koda.daw.midi.MidiParser
import com.koda.daw.midi.MidiSequence
import com.koda.daw.midi.MidiTempoChange
import com.koda.daw.midi.MidiTimeSignature
import com.koda.daw.midi.MidiWriter
import com.koda.daw.model.InstrumentKind
import com.koda.daw.model.KodaInstrument
import com.koda.daw.model.KodaPattern
import com.koda.daw.model.KodaPatternClip
import com.koda.daw.model.KodaPatternNote
import com.koda.daw.model.KodaProject
import com.koda.daw.model.KodaTrack
import com.koda.daw.model.TrackType
import com.koda.daw.project.ProjectValidator
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class MidiConversionTest {
    private fun sampleSequence() = MidiSequence(
        ppq = 480,
        notes = listOf(
            MidiNote(1, 0, 60, 100, 0, 480),
            MidiNote(1, 9, 36, 90, 480, 240)
        ),
        tempos = listOf(MidiTempoChange(0, 400000)),
        timeSignatures = listOf(MidiTimeSignature(0, 3, 4))
    )

    @Test
    fun importBuildsInstrumentsPatternAndClip() {
        val result = MidiImporter.fromSequence(sampleSequence(), "Song", "id1")
        val project = result.project

        assertEquals(150.0, project.tempo)
        assertEquals(3, project.numerator)
        assertEquals(4, project.denominator)
        assertEquals(listOf("Channel 1", "Drums"), project.instruments.map { it.name })
        assertEquals(listOf(InstrumentKind.SYNTH, InstrumentKind.DRUM), project.instruments.map { it.kind })
        assertEquals(2, project.tracks.size)
        assertEquals(1, project.patterns.size)
        assertEquals(2, project.patterns[0].notes.size)
        assertEquals(3.0, project.patterns[0].lengthInBeats) // 1.5 beats rounded up to one 3/4 bar
        assertEquals(1, project.patternClips.size)
        assertEquals(project.tracks[0].id, project.patternClips[0].trackId)
        assertEquals(emptyList(), ProjectValidator.validate(project))
        assertTrue(result.warnings.isEmpty())
    }

    @Test
    fun importConvertsTicksToBeats() {
        val sequence = MidiSequence(96, notes = listOf(MidiNote(0, 0, 64, 80, 96, 48)))
        val note = MidiImporter.fromSequence(sequence).project.patterns[0].notes[0]
        assertEquals(1.0, note.startBeat)
        assertEquals(0.5, note.durationBeats)
        assertEquals(64, note.pitch)
        assertEquals(80, note.velocity)
    }

    @Test
    fun importReportsLossyContent() {
        val sequence = MidiSequence(
            ppq = 480,
            notes = listOf(MidiNote(0, 0, 60, 100, 0, 0)),
            tempos = listOf(MidiTempoChange(0, 500000), MidiTempoChange(960, 400000)),
            timeSignatures = listOf(MidiTimeSignature(0, 4, 4), MidiTimeSignature(1920, 3, 4))
        )
        val result = MidiImporter.fromSequence(sequence)
        assertEquals(120.0, result.project.tempo)
        assertTrue(result.warnings.any { "tempo changes" in it })
        assertTrue(result.warnings.any { "time signatures" in it })
        assertTrue(result.warnings.any { "zero length" in it })
        assertTrue(result.project.patterns[0].notes[0].durationBeats > 0.0)
        assertEquals(emptyList(), ProjectValidator.validate(result.project))
    }

    @Test
    fun importUsesTrackNamesAndHandlesEmptyFile() {
        val named = MidiSequence(
            480,
            notes = listOf(MidiNote(1, 2, 60, 100, 0, 480)),
            trackNames = mapOf(1 to "Bass")
        )
        assertEquals("Bass (ch 3)", MidiImporter.fromSequence(named).project.instruments[0].name)

        val empty = MidiImporter.fromSequence(MidiSequence(480))
        assertTrue(empty.project.instruments.isEmpty())
        assertTrue(empty.warnings.any { "no notes" in it })
    }

    @Test
    fun importFromBytesRejectsGarbage() {
        assertFailsWith<MidiParseException> { MidiImporter.importMidi(byteArrayOf(1, 2, 3)) }
        val bytes = MidiWriter.write(sampleSequence())
        assertEquals(2, MidiImporter.importMidi(bytes).project.instruments.size)
    }

    private fun exportProject(): KodaProject = KodaProject(
        id = "p",
        name = "P",
        tempo = 100.0,
        tracks = listOf(KodaTrack("t1", "Lane", TrackType.INSTRUMENT, "lead")),
        instruments = listOf(
            KodaInstrument("lead", "Lead"),
            KodaInstrument("kick", "Kick", InstrumentKind.DRUM)
        ),
        patterns = listOf(
            KodaPattern(
                "pat", "Pat", 4.0,
                listOf(
                    KodaPatternNote("a", "lead", 60, 0.0, 8.0, 100), // runs past the clip end
                    KodaPatternNote("b", "lead", 62, 3.0, 1.0, 100), // starts after the clip end
                    KodaPatternNote("c", "kick", 36, 1.0, 0.5, 90),
                    KodaPatternNote("d", "ghost", 40, 0.0, 1.0, 90) // missing instrument
                )
            )
        ),
        patternClips = listOf(
            KodaPatternClip("c1", "pat", "t1", 4.0, 2.0),
            KodaPatternClip("c2", "pat", "t1", 0.0, 4.0, muted = true),
            KodaPatternClip("c3", "nope", "t1", 0.0, 4.0)
        )
    )

    @Test
    fun exportPlacesTrimsAndReportsLosses() {
        val result = MidiExporter.export(exportProject())
        val parsed = MidiParser.parse(result.bytes)

        assertEquals(480, parsed.ppq)
        assertEquals(100.0, parsed.tempos[0].bpm, 0.001)
        assertEquals(
            listOf(
                MidiNote(1, 0, 60, 100, 1920, 960), // clip at beat 4, cut to 2 beats
                MidiNote(2, 9, 36, 90, 2400, 240)   // drum on channel 10, beat 5
            ),
            parsed.notes
        )
        assertEquals("Lead", parsed.trackNames[1])
        assertTrue(result.warnings.any { "muted" in it })
        assertTrue(result.warnings.any { "missing pattern" in it })
        assertTrue(result.warnings.any { "missing instrument" in it })
    }

    @Test
    fun importThenExportKeepsNotes() {
        val original = MidiSequence(
            ppq = 96,
            notes = listOf(
                MidiNote(1, 0, 60, 100, 0, 96),
                MidiNote(1, 0, 64, 80, 96, 48),
                MidiNote(1, 9, 36, 90, 192, 24)
            ),
            tempos = listOf(MidiTempoChange(0, 500000))
        )
        val project = MidiImporter.fromSequence(original).project
        val parsed = MidiParser.parse(MidiExporter.export(project).bytes)

        fun key(ppq: Int, n: MidiNote) =
            listOf(n.channel.toDouble(), n.note.toDouble(), n.velocity.toDouble(),
                n.startTick.toDouble() / ppq, n.durationTicks.toDouble() / ppq)

        assertEquals(
            original.notes.map { key(96, it) }.sortedBy { it.toString() },
            parsed.notes.map { key(480, it) }.sortedBy { it.toString() }
        )
        assertEquals(120.0, parsed.tempos[0].bpm, 0.001)
    }
}
