package com.koda.daw.project

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

class ProjectEditorTest {
    @Test
    fun newProjectIsValid() {
        val project = ProjectEditor.newProject()
        assertEquals(emptyList(), ProjectValidator.validate(project))
        assertEquals(140.0, project.tempo)
        assertEquals(1, project.instruments.size)
        assertEquals(1, project.tracks.size)
    }

    @Test
    fun addPatternAppendsClipsOneAfterAnother() {
        var project = ProjectEditor.newProject()
        val (p1, id1) = ProjectEditor.addPattern(project)
        val (p2, id2) = ProjectEditor.addPattern(p1)
        project = p2

        assertEquals("pattern-1", id1)
        assertEquals("pattern-2", id2)
        assertEquals(listOf("Pattern 1", "Pattern 2"), project.patterns.map { it.name })
        assertEquals(listOf(0.0, 4.0), project.patternClips.map { it.startBeat })
        assertEquals(listOf(4.0, 4.0), project.patternClips.map { it.lengthInBeats })
        assertEquals(emptyList(), ProjectValidator.validate(project))
    }

    @Test
    fun addPatternCreatesMissingInstrumentAndLane() {
        val bare = com.koda.daw.model.KodaProject(id = "x", name = "X")
        val (project, _) = ProjectEditor.addPattern(bare)
        assertEquals(1, project.instruments.size)
        assertEquals(1, project.tracks.size)
        assertEquals(emptyList(), ProjectValidator.validate(project))
    }

    @Test
    fun addPatternDoesNotChangeItsInput() {
        val project = ProjectEditor.newProject()
        ProjectEditor.addPattern(project)
        assertTrue(project.patterns.isEmpty())
        assertTrue(project.patternClips.isEmpty())
    }

    @Test
    fun toggleNoteAddsThenRemoves() {
        val (withPattern, id) = ProjectEditor.addPattern(ProjectEditor.newProject())
        val on = ProjectEditor.toggleNote(withPattern, id, pitch = 64, step = 4)
        val note = on.patterns[0].notes.single()
        assertEquals(64, note.pitch)
        assertEquals(1.0, note.startBeat)
        assertEquals(0.25, note.durationBeats)
        assertEquals(ProjectEditor.SYNTH_ID, note.instrumentId)
        assertEquals(emptyList(), ProjectValidator.validate(on))

        val off = ProjectEditor.toggleNote(on, id, pitch = 64, step = 4)
        assertTrue(off.patterns[0].notes.isEmpty())
    }

    @Test
    fun toggleNoteKeepsOtherNotes() {
        val (withPattern, id) = ProjectEditor.addPattern(ProjectEditor.newProject())
        var project = ProjectEditor.toggleNote(withPattern, id, 60, 0)
        project = ProjectEditor.toggleNote(project, id, 64, 0)
        project = ProjectEditor.toggleNote(project, id, 60, 8)
        project = ProjectEditor.toggleNote(project, id, 64, 0)
        assertEquals(setOf(60 to 0.0, 60 to 2.0), project.patterns[0].notes.map { it.pitch to it.startBeat }.toSet())
    }

    @Test
    fun toggleNoteIgnoresInvalidTargets() {
        val (project, id) = ProjectEditor.addPattern(ProjectEditor.newProject())
        assertSame(project, ProjectEditor.toggleNote(project, "nope", 60, 0))
        assertSame(project, ProjectEditor.toggleNote(project, id, 200, 0))
        assertSame(project, ProjectEditor.toggleNote(project, id, 60, -1))
        assertSame(project, ProjectEditor.toggleNote(project, id, 60, 16))
    }
}
