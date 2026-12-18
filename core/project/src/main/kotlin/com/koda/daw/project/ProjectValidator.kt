package com.koda.daw.project

import com.koda.daw.model.KodaProject

object ProjectValidator {
    private val validDenominators = setOf(1, 2, 4, 8, 16, 32)

    /** Returns human-readable problems; an empty list means the project is valid. */
    fun validate(project: KodaProject): List<String> = buildList {
        if (project.name.isBlank()) add("Project name cannot be empty.")
        if (!(project.tempo > 0.0) || project.tempo.isInfinite()) {
            add("Tempo must be greater than zero.")
        }
        if (project.numerator <= 0 || project.denominator !in validDenominators) {
            add("Time signature is invalid.")
        }

        addDuplicates("track", project.tracks.map { it.id })
        addDuplicates("instrument", project.instruments.map { it.id })
        addDuplicates("pattern", project.patterns.map { it.id })
        addDuplicates("pattern clip", project.patternClips.map { it.id })

        val trackIds = project.tracks.map { it.id }.toSet()
        val instrumentIds = project.instruments.map { it.id }.toSet()
        val patternsById = project.patterns.associateBy { it.id }

        for (track in project.tracks) {
            val target = track.instrumentId
            if (target != null && target !in instrumentIds) {
                add("Track '${track.id}' references missing instrument '$target'.")
            }
        }

        for (pattern in project.patterns) {
            if (!(pattern.lengthInBeats > 0.0)) {
                add("Pattern '${pattern.id}' must have a length greater than zero.")
            }
            addDuplicates("note in pattern '${pattern.id}'", pattern.notes.map { it.id })
            for (note in pattern.notes) {
                if (note.instrumentId !in instrumentIds) {
                    add("Note '${note.id}' in pattern '${pattern.id}' references missing instrument '${note.instrumentId}'.")
                }
                if (note.pitch !in 0..127) {
                    add("Note '${note.id}' pitch ${note.pitch} is outside 0..127.")
                }
                if (note.velocity !in 1..127) {
                    add("Note '${note.id}' velocity ${note.velocity} is outside 1..127.")
                }
                if (!(note.startBeat >= 0.0)) {
                    add("Note '${note.id}' starts before the beginning of the pattern.")
                }
                if (!(note.durationBeats > 0.0)) {
                    add("Note '${note.id}' must have a duration greater than zero.")
                }
            }
        }

        for (clip in project.patternClips) {
            if (clip.patternId !in patternsById) {
                add("Clip '${clip.id}' references missing pattern '${clip.patternId}'.")
            }
            if (clip.trackId !in trackIds) {
                add("Clip '${clip.id}' references missing track '${clip.trackId}'.")
            }
            if (!(clip.startBeat >= 0.0)) {
                add("Clip '${clip.id}' starts before the beginning of the project.")
            }
            if (!(clip.lengthInBeats > 0.0)) {
                add("Clip '${clip.id}' must have a length greater than zero.")
            }
        }
    }

    private fun MutableList<String>.addDuplicates(kind: String, ids: List<String>) {
        ids.groupingBy { it }.eachCount()
            .filterValues { it > 1 }
            .keys
            .forEach { add("Duplicate $kind id '$it'.") }
    }
}
