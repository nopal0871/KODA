package com.koda.daw

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val CanvasBlack = Color(0xFF101010)
private val Bar = Color(0xFF202020)
private val Grid = Color(0xFF292929)
private val White = Color(0xFFF4F4F4)
private val Dim = Color(0xFF929292)
private val Lime = Color(0xFFD7FF38)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { KodaApp() }
    }
}

@Composable
private fun KodaApp() {
    var playing by remember { mutableStateOf(false) }
    var recording by remember { mutableStateOf(false) }
    var bpm by remember { mutableIntStateOf(140) }
    var showAdd by remember { mutableStateOf(false) }
    var showTools by remember { mutableStateOf(false) }
    var showControl by remember { mutableStateOf(false) }
    var activeTool by remember { mutableStateOf("Playlist") }
    var addedItems by remember { mutableStateOf(emptyList<String>()) }

    MaterialTheme {
        Surface(Modifier.fillMaxSize(), color = CanvasBlack) {
            Box(Modifier.fillMaxSize().navigationBarsPadding()) {
                Column(Modifier.fillMaxSize()) {
                    TimelineRuler()
                    TrackHeader()
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        if (addedItems.isNotEmpty()) {
                            Column(Modifier.fillMaxWidth().padding(start = 54.dp, top = 16.dp, end = 12.dp)) {
                                addedItems.forEachIndexed { index, item ->
                                    Row(
                                        Modifier.fillMaxWidth().padding(bottom = 5.dp).height(52.dp)
                                            .background(Bar, RoundedCornerShape(2.dp)),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(item.uppercase(), color = Lime, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp))
                                        Spacer(Modifier.weight(1f))
                                        Text("⋯", color = Dim, fontSize = 20.sp, modifier = Modifier.padding(horizontal = 12.dp))
                                    }
                                }
                            }
                        } else {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                                RoundAction("+", Modifier.padding(top = 22.dp).size(58.dp)) { showAdd = true }
                            }
                        }
                        Box(
                            Modifier.align(Alignment.CenterEnd).offset(x = 14.dp)
                                .size(width = 48.dp, height = 92.dp)
                                .background(White, RoundedCornerShape(topStart = 48.dp, bottomStart = 48.dp))
                                .clickable { showTools = !showTools },
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(if (showTools) "›" else "‹", color = Dim, fontSize = 30.sp, modifier = Modifier.padding(start = 11.dp))
                        }
                        if (showTools) {
                            Column(
                                Modifier.align(Alignment.CenterEnd).padding(end = 42.dp)
                                    .width(174.dp).background(Bar, RoundedCornerShape(8.dp))
                                    .border(1.dp, Grid, RoundedCornerShape(8.dp)).padding(8.dp)
                            ) {
                                listOf("Playlist", "Piano Roll", "Instrument Rack", "Mixer", "Browser").forEach { tool ->
                                    Text(
                                        tool,
                                        color = if (activeTool == tool) Lime else White,
                                        fontSize = 12.sp,
                                        modifier = Modifier.fillMaxWidth().clickable {
                                            activeTool = tool
                                            showTools = false
                                        }.padding(horizontal = 10.dp, vertical = 13.dp)
                                    )
                                }
                            }
                        }
                    }
                    TransportDock(
                        playing = playing,
                        recording = recording,
                        bpm = bpm,
                        onPlay = { playing = !playing },
                        onRecord = { recording = !recording },
                        onBpmDown = { bpm = (bpm - 1).coerceAtLeast(40) },
                        onBpmUp = { bpm = (bpm + 1).coerceAtMost(300) },
                        onControl = { showControl = !showControl },
                        onClose = { showTools = false; showControl = false }
                    )
                }

                if (showAdd) {
                    AddMenu(
                        onDismiss = { showAdd = false },
                        onAdd = { item ->
                            addedItems = addedItems + item
                            showAdd = false
                        }
                    )
                }
                if (showControl) {
                    Column(
                        Modifier.align(Alignment.BottomCenter).padding(bottom = 62.dp)
                            .fillMaxWidth().background(Bar).padding(16.dp)
                    ) {
                        Text("PROJECT CONTROL", color = Lime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(10.dp))
                        Text("Tempo: $bpm BPM", color = White, fontSize = 13.sp)
                        Text("Workspace: $activeTool", color = Dim, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineRuler() {
    Row(Modifier.fillMaxWidth().height(34.dp).background(Color(0xFF171717))) {
        Box(Modifier.width(48.dp).fillMaxHeight(), contentAlignment = Alignment.Center) {
            RoundAction("▶", Modifier.size(34.dp)) { }
        }
        Row(
            Modifier.weight(1f).fillMaxHeight().horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(32) { index ->
                Column(
                    Modifier.width(42.dp).fillMaxHeight(),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.Top
                ) {
                    Box(Modifier.width(1.dp).height(if (index % 4 == 0) 17.dp else 9.dp).background(Dim))
                    if (index % 4 == 0) {
                        Text((index / 4 + 1).toString(), color = Dim, fontSize = 8.sp, modifier = Modifier.padding(start = 3.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackHeader() {
    Row(Modifier.fillMaxWidth().height(54.dp).background(Color(0xFF181818))) {
        Box(Modifier.width(48.dp).fillMaxHeight().background(Lime), contentAlignment = Alignment.Center) {
            Text("▥", color = Color(0xFF171717), fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        Row(Modifier.weight(1f).fillMaxHeight()) {
            repeat(24) {
                Box(Modifier.weight(1f).fillMaxHeight().border(width = 0.5.dp, color = Color(0xFF252525)))
            }
        }
    }
}

@Composable
private fun TransportDock(
    playing: Boolean,
    recording: Boolean,
    bpm: Int,
    onPlay: () -> Unit,
    onRecord: () -> Unit,
    onBpmDown: () -> Unit,
    onBpmUp: () -> Unit,
    onControl: () -> Unit,
    onClose: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().height(54.dp).background(Bar).padding(horizontal = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DockButton("☷", "MIX") { onControl() }
        Spacer(Modifier.width(5.dp))
        DockButton("⚙", "SET") { onControl() }
        Spacer(Modifier.weight(1f))
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { onRecord() }.padding(horizontal = 7.dp)) {
            Box(Modifier.size(9.dp).background(if (recording) Color.Red else White, CircleShape))
            Text("REC", color = White, fontSize = 7.sp)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 7.dp)) {
            Text("◀|", color = White, fontSize = 17.sp)
            Text("REV", color = White, fontSize = 7.sp)
        }
        RoundAction(if (playing) "Ⅱ" else "▶", Modifier.size(42.dp), onPlay)
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("‹", color = Dim, modifier = Modifier.clickable { onBpmDown() }.padding(horizontal = 3.dp))
                Text("$bpm", color = White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Text("›", color = Dim, modifier = Modifier.clickable { onBpmUp() }.padding(horizontal = 3.dp))
            }
            Text("BPM", color = White, fontSize = 7.sp)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { onControl() }.padding(horizontal = 7.dp)) {
            Text("•••", color = White, fontSize = 16.sp)
            Text("CTRL", color = White, fontSize = 7.sp)
        }
        Spacer(Modifier.weight(1f))
        Column(horizontalAlignment = Alignment.End) {
            Text("CPU", color = White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Box(Modifier.width(32.dp).height(2.dp).background(Lime))
        }
        Spacer(Modifier.width(10.dp))
        RoundAction("×", Modifier.size(38.dp), onClose)
    }
}

@Composable
private fun DockButton(symbol: String, label: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { onClick() }.padding(horizontal = 3.dp)) {
        Text(symbol, color = White, fontSize = 20.sp, textAlign = TextAlign.Center)
        Text(label, color = Dim, fontSize = 6.sp)
    }
}

@Composable
private fun RoundAction(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.background(White, CircleShape).clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Color(0xFF171717), fontSize = if (label == "+") 36.sp else 19.sp, fontWeight = FontWeight.Light)
    }
}

@Composable
private fun AddMenu(onDismiss: () -> Unit, onAdd: (String) -> Unit) {
    Box(
        Modifier.fillMaxSize().background(Color(0x99000000)).clickable { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier.width(230.dp).background(Color(0xFF242424), RoundedCornerShape(8.dp))
                .border(1.dp, Color(0xFF414141), RoundedCornerShape(8.dp)).padding(14.dp)
                .clickable { },
        ) {
            Text("ADD TO WORKSPACE", color = Lime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            listOf("Pattern", "Audio Clip", "Automation").forEach { item ->
                Text(item, color = White, fontSize = 14.sp, modifier = Modifier.fillMaxWidth().clickable { onAdd(item) }.padding(vertical = 13.dp))
            }
            Text("CANCEL", color = Dim, fontSize = 10.sp, modifier = Modifier.align(Alignment.End).clickable { onDismiss() }.padding(8.dp))
        }
    }
}
