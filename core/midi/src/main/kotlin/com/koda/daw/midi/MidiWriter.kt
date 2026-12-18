package com.koda.daw.midi

import java.io.ByteArrayOutputStream

/** Writes a [MidiSequence] as a format-1 Standard MIDI File. */
object MidiWriter {

    fun write(sequence: MidiSequence): ByteArray {
        require(sequence.ppq in 1..0x7FFF) { "ppq must be in 1..32767" }

        val trackIds = sequence.notes.map { it.track }.distinct().sorted()
        val out = ByteArrayOutputStream()
        out.write("MThd".toByteArray(Charsets.US_ASCII))
        writeInt(out, 6, 4)
        writeInt(out, 1, 2)
        writeInt(out, 1 + trackIds.size, 2)
        writeInt(out, sequence.ppq, 2)

        writeChunk(out, conductorTrack(sequence))
        for (id in trackIds) {
            writeChunk(out, noteTrack(sequence, id))
        }
        return out.toByteArray()
    }

    private class Event(val tick: Long, val order: Int, val bytes: ByteArray)

    private fun conductorTrack(sequence: MidiSequence): ByteArray {
        val events = mutableListOf<Event>()
        for (t in sequence.tempos) {
            require(t.microsPerQuarter in 1..0xFFFFFF) { "invalid tempo" }
            events.add(
                Event(
                    t.tick, 0,
                    byteArrayOf(
                        0xFF.toByte(), 0x51, 0x03,
                        (t.microsPerQuarter shr 16).toByte(),
                        (t.microsPerQuarter shr 8).toByte(),
                        t.microsPerQuarter.toByte()
                    )
                )
            )
        }
        for (s in sequence.timeSignatures) {
            require(s.numerator in 1..255) { "invalid time signature numerator" }
            val power = Integer.numberOfTrailingZeros(s.denominator)
            require(s.denominator > 0 && (s.denominator and (s.denominator - 1)) == 0 && power <= 5) {
                "time signature denominator must be 1, 2, 4, 8, 16 or 32"
            }
            events.add(
                Event(
                    s.tick, 0,
                    byteArrayOf(0xFF.toByte(), 0x58, 0x04, s.numerator.toByte(), power.toByte(), 24, 8)
                )
            )
        }
        return trackBytes(events)
    }

    private fun noteTrack(sequence: MidiSequence, trackId: Int): ByteArray {
        val events = mutableListOf<Event>()
        sequence.trackNames[trackId]?.let { name ->
            val raw = name.toByteArray(Charsets.UTF_8)
            events.add(Event(0, 0, byteArrayOf(0xFF.toByte(), 0x03) + vlq(raw.size) + raw))
        }
        for (n in sequence.notes) {
            if (n.track != trackId) continue
            require(n.channel in 0..15) { "channel out of range" }
            require(n.note in 0..127) { "note out of range" }
            require(n.velocity in 1..127) { "velocity out of range" }
            require(n.startTick >= 0 && n.durationTicks > 0) { "invalid note timing" }
            events.add(
                Event(n.startTick, 2, byteArrayOf((0x90 or n.channel).toByte(), n.note.toByte(), n.velocity.toByte()))
            )
            events.add(
                Event(
                    n.startTick + n.durationTicks, 1,
                    byteArrayOf((0x80 or n.channel).toByte(), n.note.toByte(), 0)
                )
            )
        }
        return trackBytes(events)
    }

    private fun trackBytes(events: List<Event>): ByteArray {
        val sorted = events.sortedWith(compareBy({ it.tick }, { it.order }))
        val body = ByteArrayOutputStream()
        var last = 0L
        for (event in sorted) {
            body.write(vlq(event.tick - last))
            body.write(event.bytes)
            last = event.tick
        }
        body.write(vlq(0))
        body.write(byteArrayOf(0xFF.toByte(), 0x2F, 0x00))
        return body.toByteArray()
    }

    private fun writeChunk(out: ByteArrayOutputStream, body: ByteArray) {
        out.write("MTrk".toByteArray(Charsets.US_ASCII))
        writeInt(out, body.size, 4)
        out.write(body)
    }

    private fun writeInt(out: ByteArrayOutputStream, value: Int, bytes: Int) {
        for (shift in (bytes - 1) downTo 0) out.write((value shr (shift * 8)) and 0xFF)
    }

    private fun vlq(value: Int): ByteArray = vlq(value.toLong())

    private fun vlq(value: Long): ByteArray {
        require(value in 0..0x0FFFFFFF) { "delta too large for a MIDI variable-length value" }
        val groups = ArrayList<Int>()
        var v = value
        groups.add((v and 0x7F).toInt())
        v = v shr 7
        while (v > 0) {
            groups.add(((v and 0x7F) or 0x80).toInt())
            v = v shr 7
        }
        groups.reverse()
        return ByteArray(groups.size) { groups[it].toByte() }
    }
}
