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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Bg = Color(0xFF101114)
private val Panel = Color(0xFF191B20)
private val Panel2 = Color(0xFF22252B)
private val Line = Color(0xFF30343C)
private val Muted = Color(0xFF9298A5)
private val Accent = Color(0xFFB7F36B)
private val Cyan = Color(0xFF65D6D0)
private val Purple = Color(0xFFB59BFF)
private val Orange = Color(0xFFFFB86B)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { KodaApp() }
    }
}

@Composable
private fun KodaApp() {
    var playing by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf("Playlist") }
    var bpm by remember { mutableIntStateOf(120) }
    var bars by remember { mutableIntStateOf(4) }
    var selectedInstrument by remember { mutableStateOf("Drums") }
    var enabledInstruments by remember { mutableStateOf(setOf("Drums", "Bass", "Keys", "Lead")) }

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = Bg) {
            Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                TopBar()
                TransportBar(
                    playing = playing,
                    onPlay = { playing = !playing },
                    bpm = bpm,
                    onBpmChange = { bpm = (bpm + it).coerceIn(40, 240) },
                    bars = bars,
                    onBarsChange = { bars = (bars + it).coerceIn(1, 99) }
                )
                ModeTabs(selected = selected, onSelect = { selected = it })
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when (selected) {
                        "Playlist" -> PlaylistView(bars)
                        "Piano Roll" -> PianoRollView(selectedInstrument)
                        "Rack" -> InstrumentRackView(selectedInstrument, enabledInstruments, onSelect = { selectedInstrument = it }, onToggle = { name -> enabledInstruments = if (name in enabledInstruments) enabledInstruments - name else enabledInstruments + name })
                        "Mixer" -> MixerView()
                        else -> BrowserView()
                    }
                }
                BottomBar(selected = selected, onSelect = { selected = it })
            }
        }
    }
}

@Composable
private fun TopBar() {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("KODA", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
        Spacer(Modifier.width(10.dp))
        Text("STUDIO", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Spacer(Modifier.weight(1f))
        Text("Untitled Project", color = Muted, fontSize = 12.sp)
        Spacer(Modifier.width(12.dp))
        Text("•••", color = Color.White, fontSize = 20.sp)
    }
}

@Composable
private fun TransportBar(
    playing: Boolean,
    onPlay: () -> Unit,
    bpm: Int,
    onBpmChange: (Int) -> Unit,
    bars: Int,
    onBarsChange: (Int) -> Unit
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp).background(Panel, RoundedCornerShape(16.dp)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            Modifier.size(42.dp).background(Accent, RoundedCornerShape(13.dp)).clickable { onPlay() },
            contentAlignment = Alignment.Center
        ) {
            Text(if (playing) "Ⅱ" else "▶", color = Bg, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        Column {
            Text(if (playing) "PLAYING" else "STOPPED", color = if (playing) Accent else Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Text("00:00:00", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.weight(1f))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("BPM", color = Muted, fontSize = 9.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("−", color = Muted, modifier = Modifier.clickable { onBpmChange(-1) }.padding(horizontal = 4.dp))
                Text("$bpm", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text("+", color = Accent, modifier = Modifier.clickable { onBpmChange(1) }.padding(horizontal = 4.dp))
            }
        }
        Box(Modifier.width(1.dp).height(30.dp).background(Line))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("BARS", color = Muted, fontSize = 9.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("−", color = Muted, modifier = Modifier.clickable { onBarsChange(-1) }.padding(horizontal = 3.dp))
                Text("$bars", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text("+", color = Accent, modifier = Modifier.clickable { onBarsChange(1) }.padding(horizontal = 3.dp))
            }
        }
    }
}

@Composable
private fun ModeTabs(selected: String, onSelect: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf("Playlist", "Piano Roll", "Rack", "Mixer", "Browser").forEach { item ->
            val active = selected == item
            Box(
                Modifier.background(if (active) Accent else Panel, RoundedCornerShape(10.dp))
                    .clickable { onSelect(item) }.padding(horizontal = 14.dp, vertical = 9.dp)
            ) {
                Text(item, color = if (active) Bg else Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun PlaylistView(bars: Int) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(horizontal = 18.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("ARRANGEMENT", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
            Spacer(Modifier.weight(1f))
            Text("＋ TRACK", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)) {
            Spacer(Modifier.width(82.dp))
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceBetween) {
                (1..bars.coerceAtMost(8)).forEach { Text(it.toString().padStart(2, '0'), color = Muted, fontSize = 10.sp) }
            }
        }
        val tracks = listOf(
            Triple("DRUMS", Accent, listOf(0, 1, 2, 3)),
            Triple("BASS", Cyan, listOf(0, 2)),
            Triple("KEYS", Purple, listOf(1, 2, 3)),
            Triple("AUDIO 01", Orange, listOf(0, 1))
        )
        tracks.forEachIndexed { index, track ->
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).height(62.dp)
                    .background(Panel, RoundedCornerShape(10.dp)).padding(7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.width(68.dp)) {
                    Text(track.first, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text(if (index == 3) "Audio" else "Instrument", color = Muted, fontSize = 8.sp)
                }
                Row(
                    Modifier.weight(1f).fillMaxHeight().background(Bg, RoundedCornerShape(6.dp)).padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    (0 until bars.coerceAtMost(8)).forEach { beat ->
                        Box(
                            Modifier.weight(1f).fillMaxHeight()
                                .background(if (beat in track.third) track.second.copy(alpha = 0.82f) else Panel2.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).background(Panel, RoundedCornerShape(12.dp)).padding(14.dp)) {
            Column {
                Text("QUICK TIP", color = Accent, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Text("Your arrangement starts here. Add tracks and build your song section by section.", color = Muted, fontSize = 11.sp, lineHeight = 16.sp)
            }
        }
    }
}

@Composable
private fun PianoRollView(instrumentName: String) {
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("PIANO ROLL", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Spacer(Modifier.weight(1f))
            Text(instrumentName.uppercase(), color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(12.dp))
        Column(Modifier.fillMaxWidth().weight(1f).background(Panel, RoundedCornerShape(12.dp)).padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(12) { row ->
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Box(Modifier.width(28.dp).fillMaxHeight(), contentAlignment = Alignment.Center) {
                        Text(listOf("C", "B", "A", "G", "F", "E", "D", "C", "B", "A", "G", "F")[row], color = Muted, fontSize = 9.sp)
                    }
                    repeat(8) { col ->
                        val note = (row == 2 && col in 0..1) || (row == 5 && col in 2..4) || (row == 8 && col in 5..6)
                        Box(Modifier.weight(1f).fillMaxHeight().background(if (note) Purple else Bg, RoundedCornerShape(3.dp)))
                    }
                }
            }
        }
    }
}


@Composable
private fun InstrumentRackView(
    selectedInstrument: String,
    enabledInstruments: Set<String>,
    onSelect: (String) -> Unit,
    onToggle: (String) -> Unit
) {
    val instruments = listOf(
        Triple("Drums", "Drum Sampler", Accent),
        Triple("Bass", "Bass Synth", Cyan),
        Triple("Keys", "Poly Synth", Purple),
        Triple("Lead", "Mono Synth", Orange),
        Triple("Pad", "Atmospheric Synth", Color(0xFF83A7FF))
    )
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("INSTRUMENT RACK", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Spacer(Modifier.weight(1f))
            Text("＋ ADD", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))
        Text("PATTERN 01  ·  ALL CHANNELS SHARE THIS PATTERN", color = Muted, fontSize = 9.sp)
        Spacer(Modifier.height(14.dp))
        instruments.forEach { (name, type, tint) ->
            val active = name == selectedInstrument
            val enabled = name in enabledInstruments
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    .background(if (active) Panel2 else Panel, RoundedCornerShape(12.dp))
                    .border(if (active) 1.dp else 0.dp, if (active) tint else Color.Transparent, RoundedCornerShape(12.dp))
                    .clickable { onSelect(name) }.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(38.dp).background(tint.copy(alpha = 0.16f), RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
                    Text(name.take(1).uppercase(), color = tint, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text(type, color = Muted, fontSize = 10.sp)
                }
                Text(if (enabled) "ON" else "OFF", color = if (enabled) Accent else Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { onToggle(name) }.padding(8.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("Select a channel, then open Piano Roll to edit its notes inside the shared pattern.", color = Muted, fontSize = 11.sp, lineHeight = 16.sp)
    }
}

@Composable
private fun MixerView() {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("MIXER", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("MASTER", "DRUMS", "BASS", "KEYS").forEachIndexed { i, name ->
                Column(Modifier.weight(1f).fillMaxHeight().background(Panel, RoundedCornerShape(10.dp)).padding(7.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(name, color = if (i == 0) Accent else Muted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    Box(Modifier.width(12.dp).fillMaxHeight(0.65f).background(Line, RoundedCornerShape(6.dp)), contentAlignment = Alignment.BottomCenter) {
                        Box(Modifier.fillMaxWidth().fillMaxHeight(if (i == 0) 0.82f else 0.58f).background(if (i == 0) Accent else Cyan, RoundedCornerShape(6.dp)))
                    }
                    Spacer(Modifier.weight(1f))
                    Text("0.0 dB", color = Color.White, fontSize = 9.sp)
                }
            }
        }
    }
}

@Composable
private fun BrowserView() {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("BROWSER", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Spacer(Modifier.height(12.dp))
        listOf("Projects", "Samples", "Instruments", "Presets", "Exports").forEach {
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp).background(Panel, RoundedCornerShape(10.dp)).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("▸", color = Accent, fontSize = 16.sp)
                Spacer(Modifier.width(12.dp))
                Text(it, color = Color.White, fontSize = 13.sp)
                Spacer(Modifier.weight(1f))
                Text("›", color = Muted, fontSize = 18.sp)
            }
        }
    }
}

@Composable
private fun BottomBar(selected: String, onSelect: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(Panel).border(1.dp, Line).padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        listOf("Playlist", "Piano Roll", "Rack", "Mixer", "Browser").forEach { item ->
            Column(Modifier.clickable { onSelect(item) }.padding(horizontal = 8.dp, vertical = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.width(22.dp).height(3.dp).background(if (selected == item) Accent else Color.Transparent, RoundedCornerShape(2.dp)))
                Spacer(Modifier.height(5.dp))
                Text(item, color = if (selected == item) Accent else Muted, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
