package com.koda.daw.midi

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class MidiTest {
    private fun bytes(vararg values: Int) = ByteArray(values.size) { values[it].toByte() }

    private fun chunk(tag: String, body: ByteArray): ByteArray {
        val header = tag.toByteArray(Charsets.US_ASCII) +
            bytes(body.size ushr 24, body.size ushr 16, body.size ushr 8, body.size)
        return header + body
    }

    private fun header(format: Int, tracks: Int, division: Int) =
        chunk("MThd", bytes(0, format, 0, tracks, division ushr 8, division))

    @Test
    fun parsesTempoTimeSignatureAndNote() {
        val conductor = chunk(
            "MTrk",
            bytes(
                0x00, 0xFF, 0x51, 0x03, 0x07, 0xA1, 0x20,
                0x00, 0xFF, 0x58, 0x04, 0x03, 0x02, 0x18, 0x08,
                0x00, 0xFF, 0x2F, 0x00
            )
        )
        val notes = chunk(
            "MTrk",
            bytes(
                0x00, 0x90, 0x3C, 0x64,
                0x81, 0x70, 0x80, 0x3C, 0x40, // delta 240
                0x00, 0xFF, 0x2F, 0x00
            )
        )
        val seq = MidiParser.parse(header(1, 2, 480) + conductor + notes)

        assertEquals(480, seq.ppq)
        assertEquals(listOf(MidiTempoChange(0, 500000)), seq.tempos)
        assertEquals(120.0, seq.tempos[0].bpm)
        assertEquals(listOf(MidiTimeSignature(0, 3, 4)), seq.timeSignatures)
        assertEquals(listOf(MidiNote(1, 0, 60, 100, 0, 240)), seq.notes)
        assertTrue(seq.warnings.isEmpty())
    }

    @Test
    fun handlesRunningStatusAndZeroVelocityNoteOff() {
        val track = chunk(
            "MTrk",
            bytes(
                0x00, 0x90, 0x3C, 0x64,
                0x00, 0x3E, 0x64, // running status: second note on
                0x60, 0x3C, 0x00, // 96 ticks later: velocity 0 ends 0x3C
                0x60, 0x3E, 0x00, // 96 ticks later: ends 0x3E
                0x00, 0xFF, 0x2F, 0x00
            )
        )
        val seq = MidiParser.parse(header(0, 1, 480) + track)
        assertEquals(
            listOf(
                MidiNote(0, 0, 60, 100, 0, 96),
                MidiNote(0, 0, 62, 100, 0, 192)
            ),
            seq.notes
        )
    }

    @Test
    fun closesUnmatchedNotesWithWarning() {
        val track = chunk(
            "MTrk",
            bytes(0x00, 0x90, 0x3C, 0x64, 0x78, 0xFF, 0x2F, 0x00)
        )
        val seq = MidiParser.parse(header(0, 1, 480) + track)
        assertEquals(listOf(MidiNote(0, 0, 60, 100, 0, 120)), seq.notes)
        assertTrue(seq.warnings.any { "never ended" in it })
    }

    @Test
    fun reportsSkippedEvents() {
        val track = chunk(
            "MTrk",
            bytes(0x00, 0xB0, 0x07, 0x64, 0x00, 0xC0, 0x05, 0x00, 0xFF, 0x2F, 0x00)
        )
        val seq = MidiParser.parse(header(0, 1, 96) + track)
        assertTrue(seq.warnings.any { "controller" in it })
        assertTrue(seq.warnings.any { "program change" in it })
    }

    @Test
    fun rejectsInvalidInput() {
        assertFailsWith<MidiParseException> { MidiParser.parse(bytes(1, 2, 3)) }
        assertFailsWith<MidiParseException> {
            MidiParser.parse(header(1, 1, 0xE728)) // SMPTE division
        }
        val truncated = header(0, 1, 480) + "MTrk".toByteArray() + bytes(0, 0, 0, 50, 0x00)
        assertFailsWith<MidiParseException> { MidiParser.parse(truncated) }
    }

    @Test
    fun writerRoundTripsNotesTempoAndSignature() {
        val original = MidiSequence(
            ppq = 480,
            notes = listOf(
                MidiNote(1, 0, 36, 100, 0, 480),
                MidiNote(1, 0, 36, 90, 480, 480),
                MidiNote(1, 9, 42, 70, 100_000, 120),
                MidiNote(1, 0, 64, 127, 1920, 960)
            ).sortedWith(compareBy({ it.startTick }, { it.note })),
            tempos = listOf(MidiTempoChange(0, 400000), MidiTempoChange(1920, 500000)),
            timeSignatures = listOf(MidiTimeSignature(0, 6, 8)),
            trackNames = mapOf(1 to "Drums")
        )
        val parsed = MidiParser.parse(MidiWriter.write(original))

        assertEquals(original.ppq, parsed.ppq)
        assertEquals(original.notes, parsed.notes)
        assertEquals(original.tempos, parsed.tempos)
        assertEquals(original.timeSignatures, parsed.timeSignatures)
        assertEquals("Drums", parsed.trackNames[1])
        assertTrue(parsed.warnings.isEmpty())
    }

    @Test
    fun writerRejectsInvalidNotes() {
        val bad = MidiSequence(480, notes = listOf(MidiNote(1, 0, 200, 100, 0, 10)))
        assertFailsWith<IllegalArgumentException> { MidiWriter.write(bad) }
    }
}
