package com.koda.daw.midi

/** Parses Standard MIDI Files (format 0 and 1, PPQ timing). */
object MidiParser {

    fun parse(bytes: ByteArray): MidiSequence {
        if (bytes.size < 14 || !tagAt(bytes, 0, "MThd")) {
            throw MidiParseException("Not a MIDI file: missing MThd header.")
        }
        val headerLength = u32(bytes, 4)
        if (headerLength < 6 || 8 + headerLength > bytes.size) {
            throw MidiParseException("Invalid MIDI header length.")
        }
        val format = u16(bytes, 8)
        val division = u16(bytes, 12)
        if (format > 2) throw MidiParseException("Unsupported MIDI format $format.")
        if (division and 0x8000 != 0) {
            throw MidiParseException("SMPTE time division is not supported.")
        }
        if (division == 0) throw MidiParseException("Invalid time division 0.")

        val notes = mutableListOf<MidiNote>()
        val tempos = mutableListOf<MidiTempoChange>()
        val signatures = mutableListOf<MidiTimeSignature>()
        val names = mutableMapOf<Int, String>()
        val warnings = mutableListOf<String>()
        val skipped = HashMap<String, Int>()

        var pos = (8 + headerLength).toInt()
        var trackIndex = 0
        while (pos + 8 <= bytes.size) {
            val length = u32(bytes, pos + 4)
            val start = pos + 8
            if (start + length > bytes.size) {
                throw MidiParseException("Truncated chunk at byte $pos.")
            }
            val end = (start + length).toInt()
            if (tagAt(bytes, pos, "MTrk")) {
                parseTrack(bytes, start, end, trackIndex, notes, tempos, signatures, names, warnings, skipped)
                trackIndex++
            }
            pos = end
        }

        for ((kind, count) in skipped.toSortedMap()) {
            warnings.add("Skipped $count $kind event(s); KODA does not import them yet.")
        }

        return MidiSequence(
            ppq = division,
            notes = notes.sortedWith(compareBy({ it.startTick }, { it.note }, { it.track })),
            tempos = tempos.sortedBy { it.tick },
            timeSignatures = signatures.sortedBy { it.tick },
            trackNames = names,
            warnings = warnings
        )
    }

    private class Pending(val velocity: Int, val startTick: Long)

    private fun parseTrack(
        data: ByteArray,
        start: Int,
        end: Int,
        track: Int,
        notes: MutableList<MidiNote>,
        tempos: MutableList<MidiTempoChange>,
        signatures: MutableList<MidiTimeSignature>,
        names: MutableMap<Int, String>,
        warnings: MutableList<String>,
        skipped: MutableMap<String, Int>
    ) {
        var pos = start
        var tick = 0L
        var running = -1
        val active = HashMap<Int, ArrayDeque<Pending>>()

        fun u8(): Int {
            if (pos >= end) throw MidiParseException("Unexpected end of track $track.")
            return data[pos++].toInt() and 0xFF
        }

        fun vlq(): Int {
            var value = 0
            for (i in 0 until 4) {
                val b = u8()
                value = (value shl 7) or (b and 0x7F)
                if (b and 0x80 == 0) return value
            }
            throw MidiParseException("Invalid variable-length value in track $track.")
        }

        fun skip(count: Int) {
            if (count < 0 || pos + count > end) {
                throw MidiParseException("Event overruns track $track.")
            }
            pos += count
        }

        fun skipCount(kind: String) {
            skipped[kind] = (skipped[kind] ?: 0) + 1
        }

        fun closeNote(channel: Int, note: Int, at: Long) {
            val queue = active[channel * 128 + note]
            val pending = queue?.removeFirstOrNull() ?: return
            notes.add(
                MidiNote(track, channel, note, pending.velocity, pending.startTick, maxOf(0L, at - pending.startTick))
            )
        }

        var endTick = 0L
        var sawEndOfTrack = false
        while (pos < end && !sawEndOfTrack) {
            tick += vlq()
            endTick = tick
            val first = u8()
            val status: Int
            if (first >= 0x80) {
                status = first
            } else {
                if (running < 0) throw MidiParseException("Missing status byte in track $track.")
                status = running
                pos--
            }

            when {
                status == 0xFF -> {
                    running = -1
                    val type = u8()
                    val length = vlq()
                    val metaStart = pos
                    skip(length)
                    when (type) {
                        0x2F -> sawEndOfTrack = true
                        0x03 -> names[track] = String(data, metaStart, length, Charsets.UTF_8)
                        0x51 -> if (length == 3) {
                            val micros = ((data[metaStart].toInt() and 0xFF) shl 16) or
                                ((data[metaStart + 1].toInt() and 0xFF) shl 8) or
                                (data[metaStart + 2].toInt() and 0xFF)
                            if (micros > 0) tempos.add(MidiTempoChange(tick, micros))
                        }
                        0x58 -> if (length >= 2) {
                            val power = data[metaStart + 1].toInt() and 0xFF
                            val numerator = data[metaStart].toInt() and 0xFF
                            if (numerator > 0 && power <= 5) {
                                signatures.add(MidiTimeSignature(tick, numerator, 1 shl power))
                            }
                        }
                        else -> Unit
                    }
                }
                status == 0xF0 || status == 0xF7 -> {
                    running = -1
                    skip(vlq())
                    skipCount("system exclusive")
                }
                status in 0x80..0xEF -> {
                    running = status
                    val kind = status and 0xF0
                    val channel = status and 0x0F
                    val dataLength = if (kind == 0xC0 || kind == 0xD0) 1 else 2
                    val d1 = u8()
                    val d2 = if (dataLength == 2) u8() else 0
                    when (kind) {
                        0x90 -> if (d2 == 0) {
                            closeNote(channel, d1, tick)
                        } else {
                            active.getOrPut(channel * 128 + d1) { ArrayDeque() }
                                .addLast(Pending(d2, tick))
                        }
                        0x80 -> closeNote(channel, d1, tick)
                        0xA0 -> skipCount("aftertouch")
                        0xB0 -> skipCount("controller")
                        0xC0 -> skipCount("program change")
                        0xD0 -> skipCount("channel pressure")
                        0xE0 -> skipCount("pitch bend")
                    }
                }
                else -> throw MidiParseException(
                    "Unsupported status byte 0x${status.toString(16)} in track $track."
                )
            }
        }

        var unmatched = 0
        for ((key, queue) in active) {
            for (pending in queue) {
                unmatched++
                notes.add(
                    MidiNote(
                        track, key / 128, key % 128, pending.velocity,
                        pending.startTick, maxOf(0L, endTick - pending.startTick)
                    )
                )
            }
        }
        if (unmatched > 0) {
            warnings.add("Track $track: $unmatched note(s) never ended and were closed at the end of the track.")
        }
    }

    private fun tagAt(bytes: ByteArray, offset: Int, tag: String): Boolean {
        if (offset + 4 > bytes.size) return false
        for (i in 0 until 4) {
            if (bytes[offset + i].toInt() != tag[i].code) return false
        }
        return true
    }

    private fun u16(bytes: ByteArray, offset: Int): Int =
        ((bytes[offset].toInt() and 0xFF) shl 8) or (bytes[offset + 1].toInt() and 0xFF)

    private fun u32(bytes: ByteArray, offset: Int): Long =
        (u16(bytes, offset).toLong() shl 16) or u16(bytes, offset + 2).toLong()
}
