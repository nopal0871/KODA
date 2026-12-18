package com.koda.daw

import com.koda.daw.model.KodaPattern
import com.koda.daw.model.KodaPatternNote

/** Two bars of 4/4: an arpeggio over C and Dm, plus a simple bass line. */
object DemoPattern {
    private val melody = listOf(
        60, 64, 67, 72, 67, 64, 67, 64,
        62, 65, 69, 74, 69, 65, 69, 65
    )

    val pattern: KodaPattern = KodaPattern(
        id = "demo",
        name = "Demo loop",
        lengthInBeats = 8.0,
        notes = melody.mapIndexed { index, pitch ->
            KodaPatternNote("m$index", "demo", pitch, index * 0.5, 0.45, 90)
        } + listOf(
            KodaPatternNote("b0", "demo", 48, 0.0, 3.8, 80),
            KodaPatternNote("b1", "demo", 50, 4.0, 3.8, 80)
        )
    )
}
