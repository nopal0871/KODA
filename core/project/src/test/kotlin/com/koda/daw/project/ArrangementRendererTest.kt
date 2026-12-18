package com.koda.daw.project

import com.koda.daw.model.KodaPatternClip
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ArrangementRendererTest {

    private fun projectWithNotes(): com.koda.daw.model.KodaProject {
        var project = ProjectEditor.newProject()
        val (p1, id1) = ProjectEditor.addPattern(project)
        val (p2, id2) = ProjectEditor.addPattern(p1)
        project = ProjectEditor.toggleNote(p2, id1, 60, 0)   // beat 0
        project = ProjectEditor.toggleNote(project, id2, 64, 4) // beat 1 of the second pattern
        return project
    }

    @Test
    fun placesNotesAtClipStartPlusNoteStart() {
        val arrangement = ArrangementRenderer.render(projectWithNotes())
        assertEquals(2, arrangement.notes.size)

        val first = arrangement.notes[0]
        assertEquals(0, first.startTick)
        assertEquals(120, first.durationTicks)  // a sixteenth = 0.25 beat = 120 ticks
        assertEquals(60, first.pitch)

        val second = arrangement.notes[1]
        assertEquals((4.0 + 1.0) * 480, second.startTick.toDouble())
        assertEquals(64, second.pitch)
    }

    @Test
    fun loopLengthIsWholeBarsOfLastClip() {
        assertEquals(2 * 4 * 480, ArrangementRenderer.render(projectWithNotes()).lengthTicks)

        val empty = ArrangementRenderer.render(ProjectEditor.newProject())
        assertEquals(4 * 480, empty.lengthTicks)  // at least one bar
        assertTrue(empty.notes.isEmpty())
    }

    @Test
    fun skipsMutedClipsAndMissingPatterns() {
        val base = projectWithNotes()
        val muted = base.copy(
            patternClips = base.patternClips.map { if (it.id == "clip-1") it.copy(muted = true) else it } +
                KodaPatternClip("ghost", "no-pattern", "lane-1", 8.0, 4.0)
        )
        val arrangement = ArrangementRenderer.render(muted)
        assertEquals(listOf(64), arrangement.notes.map { it.pitch })
        assertEquals(2 * 4 * 480, arrangement.lengthTicks)
    }

    @Test
    fun cutsNotesAtClipEnd() {
        val (withPattern, id) = ProjectEditor.addPattern(ProjectEditor.newProject())
        val project = ProjectEditor.toggleNote(withPattern, id, 60, 15) // last sixteenth
        val shortened = project.copy(
            patternClips = project.patternClips.map { it.copy(lengthInBeats = 3.9) }
        )
        val note = ArrangementRenderer.render(shortened).notes.single()
        assertEquals(60, note.pitch)
        assertEquals(3.75 * 480, note.startTick.toDouble())
        assertEquals(72, note.durationTicks) // 3.9 - 3.75 = 0.15 beat = 72 ticks
    }

    @Test
    fun flatArrayUsesEngineLayout() {
        val flat = ArrangementRenderer.render(projectWithNotes()).toFlatArray()
        assertEquals(listOf(0, 120, 60, 100), flat.slice(0..3))
        assertEquals(listOf(2400, 120, 64, 100), flat.slice(4..7))
    }
}
