package com.koda.daw.project

import com.koda.daw.model.KodaInstrument
import com.koda.daw.model.KodaPattern
import com.koda.daw.model.KodaPatternClip
import com.koda.daw.model.KodaPatternNote
import com.koda.daw.model.KodaProject
import com.koda.daw.model.KodaTrack
import com.koda.daw.model.TrackType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ProjectValidatorTest {
    private fun validProject() = KodaProject(
        id = "p1",
        name = "Demo",
        tracks = listOf(KodaTrack("t1", "Lane 1", TrackType.INSTRUMENT, "i1")),
        instruments = listOf(KodaInstrument("i1", "Kick")),
        patterns = listOf(
            KodaPattern(
                id = "pat1",
                name = "Beat",
                notes = listOf(KodaPatternNote("n1", "i1", pitch = 36, startBeat = 0.0, durationBeats = 1.0))
            )
        ),
        patternClips = listOf(KodaPatternClip("c1", "pat1", "t1", startBeat = 0.0, lengthInBeats = 16.0))
    )

    @Test
    fun validProjectHasNoProblems() {
        assertEquals(emptyList(), ProjectValidator.validate(validProject()))
    }

    @Test
    fun reportsBasicHeaderProblems() {
        val problems = ProjectValidator.validate(
            validProject().copy(name = " ", tempo = 0.0, numerator = 4, denominator = 5)
        )
        assertTrue(problems.contains("Project name cannot be empty."))
        assertTrue(problems.contains("Tempo must be greater than zero."))
        assertTrue(problems.contains("Time signature is invalid."))
    }

    @Test
    fun nanTempoIsRejected() {
        val problems = ProjectValidator.validate(validProject().copy(tempo = Double.NaN))
        assertTrue(problems.contains("Tempo must be greater than zero."))
    }

    @Test
    fun reportsMissingReferences() {
        val project = validProject().copy(
            tracks = listOf(KodaTrack("t1", "Lane 1", TrackType.INSTRUMENT, "ghost")),
            patternClips = listOf(KodaPatternClip("c1", "nope", "nolane", 0.0, 4.0))
        )
        val problems = ProjectValidator.validate(project)
        assertTrue(problems.any { "missing instrument 'ghost'" in it })
        assertTrue(problems.any { "missing pattern 'nope'" in it })
        assertTrue(problems.any { "missing track 'nolane'" in it })
    }

    @Test
    fun reportsNoteProblems() {
        val badNote = KodaPatternNote("n1", "i9", pitch = 200, startBeat = -1.0, durationBeats = 0.0, velocity = 0)
        val project = validProject().copy(
            patterns = listOf(KodaPattern("pat1", "Beat", notes = listOf(badNote)))
        )
        val problems = ProjectValidator.validate(project)
        assertTrue(problems.any { "missing instrument 'i9'" in it })
        assertTrue(problems.any { "pitch 200" in it })
        assertTrue(problems.any { "velocity 0" in it })
        assertTrue(problems.any { "starts before" in it })
        assertTrue(problems.any { "duration greater than zero" in it })
    }

    @Test
    fun reportsDuplicateIds() {
        val base = validProject()
        val project = base.copy(
            instruments = base.instruments + KodaInstrument("i1", "Kick again"),
            patternClips = base.patternClips + base.patternClips
        )
        val problems = ProjectValidator.validate(project)
        assertTrue(problems.contains("Duplicate instrument id 'i1'."))
        assertTrue(problems.contains("Duplicate pattern clip id 'c1'."))
    }

    @Test
    fun reportsNonPositiveLengths() {
        val project = validProject().copy(
            patterns = listOf(KodaPattern("pat1", "Beat", lengthInBeats = 0.0)),
            patternClips = listOf(KodaPatternClip("c1", "pat1", "t1", startBeat = -2.0, lengthInBeats = 0.0))
        )
        val problems = ProjectValidator.validate(project)
        assertTrue(problems.any { "Pattern 'pat1' must have a length" in it })
        assertTrue(problems.any { "Clip 'c1' starts before" in it })
        assertTrue(problems.any { "Clip 'c1' must have a length" in it })
    }
}
