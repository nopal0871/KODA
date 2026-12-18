package com.koda.daw

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.koda.daw.model.KodaPattern
import com.koda.daw.project.ProjectEditor

private val RollLime = Color(0xFFD7FF38)
private val RollGrid = Color(0xFF292929)
private val RollDim = Color(0xFF929292)
private val BlackKeyRow = Color(0xFF151515)
private val WhiteKeyRow = Color(0xFF1C1C1C)
private val BeatShade = Color(0xFF232323)
private val BlackKeys = setOf(1, 3, 6, 8, 10)
private val NoteNames = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")

/**
 * Step grid for one pattern: 16 sixteenth-note columns, two octaves (C4 to B5).
 * Tap a cell to toggle its note; holding a cell previews the pitch.
 */
@Composable
fun PianoRoll(
    pattern: KodaPattern,
    onToggle: (pitch: Int, step: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val active = remember(pattern) {
        pattern.notes.map { it.pitch to Math.round(it.startBeat / ProjectEditor.STEP_BEATS).toInt() }.toSet()
    }

    Column(modifier.fillMaxSize()) {
        Text(
            "${pattern.name.uppercase()}  -  PIANO ROLL",
            color = RollLime,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 8.dp)
        )
        Box(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
            Column(Modifier.horizontalScroll(rememberScrollState())) {
                for (pitch in 83 downTo 60) {
                    val black = pitch % 12 in BlackKeys
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            NoteNames[pitch % 12] + (pitch / 12 - 1),
                            color = if (black) RollDim else Color(0xFFF4F4F4),
                            fontSize = 8.sp,
                            modifier = Modifier.width(34.dp).padding(start = 6.dp)
                        )
                        for (step in 0 until ProjectEditor.STEPS_PER_PATTERN) {
                            RollCell(
                                active = (pitch to step) in active,
                                black = black,
                                shaded = (step / 4) % 2 == 0,
                                pitch = pitch,
                                step = step,
                                onToggle = onToggle
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RollCell(
    active: Boolean,
    black: Boolean,
    shaded: Boolean,
    pitch: Int,
    step: Int,
    onToggle: (Int, Int) -> Unit
) {
    val currentToggle by rememberUpdatedState(onToggle)
    val background = when {
        active -> RollLime
        black -> BlackKeyRow
        shaded -> BeatShade
        else -> WhiteKeyRow
    }
    Box(
        Modifier
            .size(width = 20.dp, height = 22.dp)
            .background(background)
            .border(0.5.dp, RollGrid)
            .pointerInput(pitch, step) {
                detectTapGestures(
                    onPress = {
                        if (NativeEngine.start()) NativeEngine.noteOn(pitch, 100)
                        try {
                            tryAwaitRelease()
                        } finally {
                            NativeEngine.noteOff(pitch)
                        }
                    },
                    onTap = { currentToggle(pitch, step) }
                )
            }
    )
}
