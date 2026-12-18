package com.koda.daw.storage

import com.koda.daw.model.InstrumentKind
import com.koda.daw.model.KodaInstrument
import com.koda.daw.model.KodaPattern
import com.koda.daw.model.KodaPatternClip
import com.koda.daw.model.KodaPatternNote
import com.koda.daw.model.KodaProject
import com.koda.daw.model.KodaTrack
import com.koda.daw.model.TrackType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class KodaProjectCodecTest {
    private fun sampleProject() = KodaProject(
        id = "p1",
        name = "Lagu \"Demo\"\n\\ ü 😀",
        tempo = 128.5,
        numerator = 6,
        denominator = 8,
        tracks = listOf(
            KodaTrack("t1", "Lane 1", TrackType.INSTRUMENT, "i1"),
            KodaTrack("t2", "Audio", TrackType.AUDIO)
        ),
        instruments = listOf(
            KodaInstrument(
                id = "i1",
                name = "Kick",
                kind = InstrumentKind.DRUM,
                mixerChannelId = "m1",
                enabled = false,
                state = mapOf("sample" to "kick.wav", "gain" to "0.8")
            ),
            KodaInstrument("i2", "Lead")
        ),
        patterns = listOf(
            KodaPattern(
                id = "pat1",
                name = "Beat",
                lengthInBeats = 8.0,
                notes = listOf(
                    KodaPatternNote("n1", "i1", 36, 0.0, 0.5, 90),
                    KodaPatternNote("n2", "i2", 60, 1.25, 0.75)
                )
            )
        ),
        patternClips = listOf(
            KodaPatternClip("c1", "pat1", "t1", 0.0, 8.0),
            KodaPatternClip("c2", "pat1", "t1", 8.0, 8.0, muted = true)
        )
    )

    @Test
    fun roundTripsFullProject() {
        val project = sampleProject()
        assertEquals(project, KodaProjectCodec.decode(KodaProjectCodec.encode(project)))
    }

    @Test
    fun roundTripsEmptyProject() {
        val project = KodaProject(id = "x", name = "Empty")
        assertEquals(project, KodaProjectCodec.decode(KodaProjectCodec.encode(project)))
    }

    @Test
    fun encodedDocumentCarriesFormatAndVersion() {
        val text = KodaProjectCodec.encode(sampleProject())
        assertTrue("\"format\":\"koda-project\"" in text)
        assertTrue("\"version\":1" in text)
    }

    @Test
    fun appliesDefaultsAndIgnoresUnknownFields() {
        val text = """
            {"format":"koda-project","version":1,"future":{"x":[1,2,3]},
             "project":{"id":"p","name":"N","tempo":1e2,"extra":true,
               "instruments":[{"id":"i","name":"I"}],
               "patterns":[{"id":"a","name":"A","notes":[
                  {"id":"n","instrumentId":"i","pitch":60,"startBeat":0,"durationBeats":1}]}]}}
        """.trimIndent()
        val project = KodaProjectCodec.decode(text)
        assertEquals(100.0, project.tempo)
        assertEquals(4, project.numerator)
        assertEquals(InstrumentKind.SYNTH, project.instruments[0].kind)
        assertTrue(project.instruments[0].enabled)
        assertEquals(16.0, project.patterns[0].lengthInBeats)
        assertEquals(100, project.patterns[0].notes[0].velocity)
    }

    @Test
    fun rejectsNewerVersion() {
        val text = """{"format":"koda-project","version":2,"project":{"id":"p","name":"N"}}"""
        val error = assertFailsWith<KodaFormatException> { KodaProjectCodec.decode(text) }
        assertTrue("newer" in error.message.orEmpty())
    }

    @Test
    fun rejectsWrongFormatAndMalformedJson() {
        assertFailsWith<KodaFormatException> {
            KodaProjectCodec.decode("""{"format":"other","version":1,"project":{}}""")
        }
        assertFailsWith<KodaFormatException> { KodaProjectCodec.decode("{not json") }
        assertFailsWith<KodaFormatException> { KodaProjectCodec.decode("[1,2]") }
        assertFailsWith<KodaFormatException> { KodaProjectCodec.decode("""{"a":1} extra""") }
    }

    @Test
    fun reportsFieldPathForBadValues() {
        val text = """
            {"format":"koda-project","version":1,"project":{"id":"p","name":"N",
              "tracks":[{"id":"t","name":"T","type":"NOPE"}]}}
        """.trimIndent()
        val error = assertFailsWith<KodaFormatException> { KodaProjectCodec.decode(text) }
        assertTrue("tracks[0].type" in error.message.orEmpty())

        val badInt = """
            {"format":"koda-project","version":1,"project":{"id":"p","name":"N","numerator":4.5}}
        """.trimIndent()
        assertFailsWith<KodaFormatException> { KodaProjectCodec.decode(badInt) }
    }

    @Test
    fun encodeRejectsNonFiniteNumbers() {
        val project = KodaProject(id = "p", name = "N", tempo = Double.NaN)
        assertFailsWith<IllegalArgumentException> { KodaProjectCodec.encode(project) }
    }

    @Test
    fun jsonParserHandlesEscapesAndNesting() {
        assertEquals("a\"b\\c\n\u00e9", Json.parse("\"a\\\"b\\\\c\\n\\u00e9\""))
        assertEquals(listOf<Any?>(1.0, listOf<Any?>(), null, true), Json.parse(" [1, [], null, true] "))
        assertFailsWith<JsonException> { Json.parse("[".repeat(100)) }
        assertFailsWith<JsonException> { Json.parse("[1,]") }
        assertFailsWith<JsonException> { Json.parse("\"unterminated") }
    }
}
