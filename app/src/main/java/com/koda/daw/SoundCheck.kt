package com.koda.daw

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
    }
}

private fun noteName(note: Int): String {
    val names = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
    return names[note % 12] + (note / 12 - 1)
}
