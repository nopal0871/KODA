package com.koda.daw

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.koda.daw.model.KodaProject
import com.koda.daw.project.ArrangementRenderer

/**
 * Plays a [KodaProject]'s Playlist on the native sequencer as a loop.
 * Call from the UI thread only. [playing] and [warning] are Compose state.
 */
object ProjectPlayback {
    /** The engine holds at most this many notes in the loop. */
    private const val ENGINE_NOTE_LIMIT = 1024

    var playing by mutableStateOf(false)
        private set

    /** Set when part of the project could not be played, null otherwise. */
    var warning by mutableStateOf<String?>(null)
        private set

    fun play(project: KodaProject) {
        if (!NativeEngine.start()) {
            warning = "Gagal membuka audio."
            return
        }
        load(project)
        NativeEngine.transportPlay()
        playing = true
    }

    /** Re-sends the project to the engine after an edit. Does nothing unless playing. */
    fun update(project: KodaProject) {
        if (playing) load(project)
    }

    fun stop() {
        NativeEngine.transportStop()
        playing = false
    }

    private fun load(project: KodaProject) {
        val arrangement = ArrangementRenderer.render(project)
        val accepted = NativeEngine.setPattern(arrangement.toFlatArray(), arrangement.lengthTicks)
        NativeEngine.setTempo(project.tempo)
        warning = if (accepted < arrangement.notes.size) {
            "Hanya $accepted dari ${arrangement.notes.size} nada yang diputar (batas $ENGINE_NOTE_LIMIT)."
        } else {
            null
        }
    }
}
