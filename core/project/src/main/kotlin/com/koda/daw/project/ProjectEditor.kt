package com.koda.daw.project

import com.koda.daw.model.KodaInstrument
import com.koda.daw.model.KodaPattern
import com.koda.daw.model.KodaPatternClip
import com.koda.daw.model.KodaPatternNote
import com.koda.daw.model.KodaProject
import com.koda.daw.model.KodaTrack
import com.koda.daw.model.TrackType

/**
 * Editing operations on a [KodaProject]. Every function returns a new project
 * and never changes its input.
 */
object ProjectEditor {
    const val SYNTH_ID = "synth-1"
    const val LANE_ID = "lane-1"

    /** One step of the Piano Roll grid, in beats (a sixteenth note). */
    const val STEP_BEATS = 0.25
    const val STEPS_PER_PATTERN = 16
    const val PATTERN_BEATS = STEP_BEATS * STEPS_PER_PATTERN

    fun newProject(name: String = "Untitled", tempo: Double = 140.0): KodaProject = KodaProject(
        id = "project-1",
        name = name,
        tempo = tempo,
        tracks = listOf(KodaTrack(LANE_ID, "Lane 1", TrackType.INSTRUMENT, SYNTH_ID)),
        instruments = listOf(KodaInstrument(SYNTH_ID, "Synth"))
    )

    /**
     * Adds an empty Pattern and a Playlist clip for it, placed right after the
     * last clip on the first instrument lane. Returns the project and the new pattern's id.
     */
    fun addPattern(project: KodaProject): Pair<KodaProject, String> {
        var base = project
        if (base.instruments.isEmpty()) {
            base = base.copy(instruments = listOf(KodaInstrument(SYNTH_ID, "Synth")))
        }
        if (base.tracks.none { it.type == TrackType.INSTRUMENT }) {
            base = base.copy(
                tracks = base.tracks + KodaTrack(LANE_ID, "Lane 1", TrackType.INSTRUMENT, base.instruments.first().id)
            )
        }
        val lane = base.tracks.first { it.type == TrackType.INSTRUMENT }

        var n = base.patterns.size + 1
        while (base.patterns.any { it.id == "pattern-$n" } || base.patternClips.any { it.id == "clip-$n" }) n++

        val start = base.patternClips
            .filter { it.trackId == lane.id }
            .maxOfOrNull { it.startBeat + it.lengthInBeats } ?: 0.0

        val pattern = KodaPattern(id = "pattern-$n", name = "Pattern $n", lengthInBeats = PATTERN_BEATS)
        val clip = KodaPatternClip("clip-$n", pattern.id, lane.id, start, PATTERN_BEATS)
        return base.copy(
            patterns = base.patterns + pattern,
            patternClips = base.patternClips + clip
        ) to pattern.id
    }

    /**
     * Turns the note at ([pitch], [step]) on or off in the given pattern. Returns
     * the project unchanged if the pattern, pitch or step does not exist.
     */
    fun toggleNote(project: KodaProject, patternId: String, pitch: Int, step: Int): KodaProject {
        val pattern = project.patterns.firstOrNull { it.id == patternId } ?: return project
        if (pitch !in 0..127 || step < 0) return project
        val startBeat = step * STEP_BEATS
        if (startBeat >= pattern.lengthInBeats) return project
        val instrument = project.instruments.firstOrNull() ?: return project

        val noteId = "n-$pitch-$step"
        val notes = if (pattern.notes.any { it.id == noteId }) {
            pattern.notes.filterNot { it.id == noteId }
        } else {
            pattern.notes + KodaPatternNote(noteId, instrument.id, pitch, startBeat, STEP_BEATS, 100)
        }
        return project.copy(
            patterns = project.patterns.map { if (it.id == patternId) it.copy(notes = notes) else it }
        )
    }
}
