package com.koda.daw

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val KeyColor = Color(0xFFF4F4F4)
private val Accent = Color(0xFFD7FF38)
private val Muted = Color(0xFF929292)

/** Eight white keys, C4 to C5. Hold a key to hold the note. */
@Composable
fun SoundCheck(modifier: Modifier = Modifier) {
    var message by remember { mutableStateOf("Membuka audio...") }
    var demoPlaying by remember { mutableStateOf(false) }
    var tempo by remember { mutableStateOf(120) }

    LaunchedEffect(Unit) {
        message = if (NativeEngine.start()) "Audio siap. Tahan tuts untuk bunyi." else "Gagal membuka audio."
    }

    Column(modifier) {
        Text("SOUND CHECK", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(message, color = Muted, fontSize = 11.sp)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            listOf(60, 62, 64, 65, 67, 69, 71, 72).forEach { note ->
                Box(
                    Modifier
                        .weight(1f)
                        .height(72.dp)
                        .background(KeyColor, RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp))
                        .pointerInput(note) {
                            detectTapGestures(onPress = {
                                if (NativeEngine.start()) {
                                    NativeEngine.noteOn(note, 100)
                                }
                                try {
                                    tryAwaitRelease()
                                } finally {
                                    NativeEngine.noteOff(note)
                                }
                            })
                        },
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Text(noteName(note), color = Color.Black, fontSize = 9.sp)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (demoPlaying) "STOP DEMO" else "PLAY DEMO",
                color = Color.Black,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .background(Accent, RoundedCornerShape(4.dp))
                    .clickable {
                        if (demoPlaying) {
                            NativeEngine.transportStop()
                            demoPlaying = false
                        } else if (NativeEngine.start()) {
                            PatternPlayer.load(DemoPattern.pattern)
                            NativeEngine.setTempo(tempo.toDouble())
                            NativeEngine.transportPlay()
                            demoPlaying = true
                        } else {
                            message = "Gagal membuka audio."
                        }
                    }
                    .padding(horizontal = 14.dp, vertical = 9.dp)
            )
            Spacer(Modifier.weight(1f))
            Text("-", color = KeyColor, fontSize = 20.sp, modifier = Modifier.clickable {
                tempo = (tempo - 5).coerceAtLeast(40)
                NativeEngine.setTempo(tempo.toDouble())
            }.padding(horizontal = 14.dp))
            Text("$tempo BPM", color = KeyColor, fontSize = 12.sp)
            Text("+", color = KeyColor, fontSize = 20.sp, modifier = Modifier.clickable {
                tempo = (tempo + 5).coerceAtMost(240)
                NativeEngine.setTempo(tempo.toDouble())
            }.padding(horizontal = 14.dp))
        }
    }
}

private fun noteName(note: Int): String {
    val names = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
    return names[note % 12] + (note / 12 - 1)
}
