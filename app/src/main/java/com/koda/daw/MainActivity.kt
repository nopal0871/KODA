package com.koda.daw

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.koda.daw.project.ProjectEditor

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

    override fun onStop() {
        super.onStop()
        NativeEngine.allNotesOff()
        ProjectPlayback.stop()
        NativeEngine.stop()
    }
}

@Composable
private fun KodaApp() {
    var project by remember { mutableStateOf(ProjectEditor.newProject()) }
    var selectedPatternId by remember { mutableStateOf<String?>(null) }
    val playing = ProjectPlayback.playing
    var recording by remember { mutableStateOf(false) }
    var bpm by remember { mutableIntStateOf(140) }
    var showAdd by remember { mutableStateOf(false) }
    var showTools by remember { mutableStateOf(false) }
    var showControl by remember { mutableStateOf(false) }
    var activeTool by remember { mutableStateOf("Playlist") }
    var addedItems by remember { mutableStateOf(emptyList<String>()) }
    val pianoPattern = if (activeTool == "Piano Roll") project.patterns.firstOrNull { it.id == selectedPatternId } else null

    fun setBpm(value: Int) {
        bpm = value
        project = project.copy(tempo = value.toDouble())
        NativeEngine.setTempo(value.toDouble())
    }

    MaterialTheme {
        Surface(Modifier.fillMaxSize(), color = CanvasBlack) {
            Box(Modifier.fillMaxSize().navigationBarsPadding()) {
                Column(Modifier.fillMaxSize()) {
                    TimelineRuler()
                    TrackHeader()
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        if (pianoPattern != null) {
                            PianoRoll(
                                pattern = pianoPattern,
                                onToggle = { pitch, step ->
                                    project = ProjectEditor.toggleNote(project, pianoPattern.id, pitch, step)
                                    ProjectPlayback.update(project)
                                }
                            )
                        } else if (addedItems.isNotEmpty()) {
                            Column(Modifier.fillMaxWidth().padding(start = 54.dp, top = 16.dp, end = 12.dp)) {
                                addedItems.forEachIndexed { index, item ->
                                    Row(
                                        Modifier.fillMaxWidth().padding(bottom = 5.dp).height(52.dp)
                                            .background(Bar, RoundedCornerShape(2.dp))
                                            .clickable {
                                                val pattern = project.patterns.firstOrNull { it.name == item }
                                                if (pattern != null) {
                                                    selectedPatternId = pattern.id
                                                    activeTool = "Piano Roll"
                                                }
                                            },
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(item.uppercase(), color = Lime, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp))
                                        Spacer(Modifier.weight(1f))
                                        StudioIcon("more", Modifier.padding(horizontal = 12.dp).size(20.dp), Dim)
                                    }
                                }
                            }
                        } else {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                                RoundAction("plus", Modifier.padding(top = 22.dp).size(58.dp)) { showAdd = true }
                            }
                        }
                        Box(
                            Modifier.align(Alignment.CenterEnd).offset(x = 14.dp)
                                .size(width = 48.dp, height = 92.dp)
                                .background(White, RoundedCornerShape(topStart = 48.dp, bottomStart = 48.dp))
                                .clickable { showTools = !showTools },
                            contentAlignment = Alignment.CenterStart
                        ) {
                            StudioIcon(if (showTools) "chevronRight" else "chevronLeft", Modifier.padding(start = 11.dp).size(18.dp), Dim)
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
                        onPlay = { if (playing) ProjectPlayback.stop() else ProjectPlayback.play(project) },
                        onRecord = { recording = !recording },
                        onBpmDown = { setBpm((bpm - 1).coerceAtLeast(40)) },
                        onBpmUp = { setBpm((bpm + 1).coerceAtMost(300)) },
                        onControl = { showControl = !showControl },
                        onClose = { showTools = false; showControl = false }
                    )
                }

                if (showAdd) {
                    AddMenu(
                        onDismiss = { showAdd = false },
                        onAdd = { item ->
                            if (item == "Pattern") {
                                val (updated, id) = ProjectEditor.addPattern(project)
                                project = updated
                                selectedPatternId = id
                                ProjectPlayback.update(project)
                                addedItems = addedItems + updated.patterns.first { it.id == id }.name
                            } else {
                                addedItems = addedItems + item
                            }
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
                        ProjectPlayback.warning?.let { Text(it, color = Lime, fontSize = 11.sp) }
                        Spacer(Modifier.height(14.dp))
                        SoundCheck()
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
            RoundAction("play", Modifier.size(34.dp)) { }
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
            StudioIcon("track", Modifier.size(22.dp), Color(0xFF171717))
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
        DockButton("mixer", "MIX") { onControl() }
        Spacer(Modifier.width(5.dp))
        DockButton("more", "SET") { onControl() }
        Spacer(Modifier.weight(1f))
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { onRecord() }.padding(horizontal = 7.dp)) {
            Box(Modifier.size(9.dp).background(if (recording) Color.Red else White, CircleShape))
            Text("REC", color = White, fontSize = 7.sp)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 7.dp)) {
            StudioIcon("previous", Modifier.size(18.dp), White)
            Text("REV", color = White, fontSize = 7.sp)
        }
        RoundAction(if (playing) "pause" else "play", Modifier.size(42.dp), onPlay)
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StudioIcon("chevronLeft", Modifier.size(12.dp).clickable { onBpmDown() }.padding(horizontal = 2.dp), Dim)
                Text("$bpm", color = White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                StudioIcon("chevronRight", Modifier.size(12.dp).clickable { onBpmUp() }.padding(horizontal = 2.dp), Dim)
            }
            Text("BPM", color = White, fontSize = 7.sp)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { onControl() }.padding(horizontal = 7.dp)) {
            StudioIcon("more", Modifier.size(18.dp), White)
            Text("CTRL", color = White, fontSize = 7.sp)
        }
        Spacer(Modifier.weight(1f))
        Column(horizontalAlignment = Alignment.End) {
            Text("CPU", color = White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Box(Modifier.width(32.dp).height(2.dp).background(Lime))
        }
        Spacer(Modifier.width(10.dp))
        RoundAction("close", Modifier.size(38.dp), onClose)
    }
}

@Composable
private fun DockButton(symbol: String, label: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { onClick() }.padding(horizontal = 3.dp)) {
        StudioIcon(symbol, Modifier.size(20.dp), White)
        Text(label, color = Dim, fontSize = 6.sp)
    }
}

@Composable
private fun RoundAction(icon: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.background(White, CircleShape).clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        StudioIcon(icon, Modifier.size(if (icon == "plus") 27.dp else 18.dp), Color(0xFF171717))
    }
}

/** Drawn vector-style controls: avoids Android font glyphs and emoji substitution entirely. */
@Composable
private fun StudioIcon(name: String, modifier: Modifier = Modifier, tint: Color = White) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val sw = (size.minDimension * 0.10f).coerceAtLeast(1.5f)
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) {
            drawLine(tint, androidx.compose.ui.geometry.Offset(x1 * w, y1 * h),
                androidx.compose.ui.geometry.Offset(x2 * w, y2 * h), strokeWidth = sw, cap = StrokeCap.Round)
        }
        when (name) {
            "play" -> {
                val p = Path().apply {
                    moveTo(w * 0.30f, h * 0.18f)
                    lineTo(w * 0.78f, h * 0.50f)
                    lineTo(w * 0.30f, h * 0.82f)
                    close()
                }
                drawPath(p, tint)
            }
            "pause" -> {
                drawRoundRect(tint, topLeft = androidx.compose.ui.geometry.Offset(w * 0.27f, h * 0.18f),
                    size = androidx.compose.ui.geometry.Size(w * 0.16f, h * 0.64f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(sw, sw))
                drawRoundRect(tint, topLeft = androidx.compose.ui.geometry.Offset(w * 0.57f, h * 0.18f),
                    size = androidx.compose.ui.geometry.Size(w * 0.16f, h * 0.64f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(sw, sw))
            }
            "previous" -> {
                line(0.28f, 0.18f, 0.28f, 0.82f)
                val p = Path().apply {
                    moveTo(w * 0.72f, h * 0.18f); lineTo(w * 0.38f, h * 0.50f)
                    lineTo(w * 0.72f, h * 0.82f); close()
                }
                drawPath(p, tint)
            }
            "plus" -> { line(0.50f, 0.18f, 0.50f, 0.82f); line(0.18f, 0.50f, 0.82f, 0.50f) }
            "close" -> { line(0.24f, 0.24f, 0.76f, 0.76f); line(0.76f, 0.24f, 0.24f, 0.76f) }
            "chevronLeft" -> { line(0.66f, 0.18f, 0.34f, 0.50f); line(0.34f, 0.50f, 0.66f, 0.82f) }
            "chevronRight" -> { line(0.34f, 0.18f, 0.66f, 0.50f); line(0.66f, 0.50f, 0.34f, 0.82f) }
            "more" -> {
                listOf(0.22f, 0.50f, 0.78f).forEach { x ->
                    drawCircle(tint, radius = sw * 1.15f, center = androidx.compose.ui.geometry.Offset(w * x, h * 0.5f))
                }
            }
            "mixer" -> {
                line(0.18f, 0.22f, 0.82f, 0.22f); line(0.18f, 0.50f, 0.82f, 0.50f); line(0.18f, 0.78f, 0.82f, 0.78f)
                drawCircle(tint, sw * 1.8f, androidx.compose.ui.geometry.Offset(w * 0.40f, h * 0.22f))
                drawCircle(tint, sw * 1.8f, androidx.compose.ui.geometry.Offset(w * 0.68f, h * 0.50f))
                drawCircle(tint, sw * 1.8f, androidx.compose.ui.geometry.Offset(w * 0.32f, h * 0.78f))
            }
            "track" -> {
                for (i in 0..3) {
                    val x = 0.18f + i * 0.21f
                    drawRect(tint, topLeft = androidx.compose.ui.geometry.Offset(w * x, h * 0.18f),
                        size = androidx.compose.ui.geometry.Size(w * 0.11f, h * 0.64f))
                }
            }
        }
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
