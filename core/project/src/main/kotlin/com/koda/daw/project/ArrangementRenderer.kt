package com.koda.daw.project

import com.koda.daw.model.KodaProject
import com.koda.daw.timeline.Timeline

/** A note placed on the project timeline, in ticks (see [Timeline.PPQ]). */
class ScheduledNote(
    val startTick: Int,
    val durationTicks: Int,
    val pitch: Int,
    val velocity: Int
)

class Arrangement(val notes: List<ScheduledNote>, val lengthTicks: Int) {
    /** [startTick, durationTicks, pitch, velocity] repeated per note, the format the audio engine reads. */
    fun toFlatArray(): IntArray {
        val flat = IntArray(notes.size * 4)
        notes.forEachIndexed { i, n ->
            flat[i * 4] = n.startTick
            flat[i * 4 + 1] = n.durationTicks
            flat[i * 4 + 2] = n.pitch
            flat[i * 4 + 3] = n.velocity
        }
        return flat
    }
}

/**
 * Flattens the Playlist (Pattern Clips) into one list of timed notes. Muted
 * clips and clips of missing patterns are skipped; notes are cut at the end of
 * their clip. The loop length is the end of the last clip, rounded up to whole bars.
 */
object ArrangementRenderer {
    fun render(project: KodaProject): Arrangement {
        val patterns = project.patterns.associateBy { it.id }
        val notes = mutableListOf<ScheduledNote>()
        var endBeat = 0.0

        for (clip in project.patternClips) {
            if (clip.muted) continue
            val pattern = patterns[clip.patternId] ?: continue
            val clipEnd = clip.startBeat + clip.lengthInBeats
            endBeat = maxOf(endBeat, clipEnd)

            for (note in pattern.notes) {
                if (note.pitch !in 0..127 || note.startBeat >= clip.lengthInBeats) continue
                val start = clip.startBeat + note.startBeat
                val end = minOf(start + note.durationBeats, clipEnd)
                val startTick = Timeline.beatsToTicks(start)
                val duration = Timeline.beatsToTicks(end) - startTick
                if (duration <= 0L) continue
                notes.add(ScheduledNote(startTick.toInt(), duration.toInt(), note.pitch, note.velocity.coerceIn(1, 127)))
            }
        }

        val beatsPerBar = Timeline.beatsPerBar(project.numerator, project.denominator)
        val bars = maxOf(1.0, Math.ceil(endBeat / beatsPerBar))
        val lengthTicks = Timeline.beatsToTicks(bars * beatsPerBar).toInt()
        return Arrangement(notes.sortedBy { it.startTick }, lengthTicks)
    }
}
