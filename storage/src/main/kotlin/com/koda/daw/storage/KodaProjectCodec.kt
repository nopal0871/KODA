package com.koda.daw.storage

import com.koda.daw.model.InstrumentKind
import com.koda.daw.model.KodaInstrument
import com.koda.daw.model.KodaPattern
import com.koda.daw.model.KodaPatternClip
import com.koda.daw.model.KodaPatternNote
import com.koda.daw.model.KodaProject
import com.koda.daw.model.KodaTrack
import com.koda.daw.model.TrackType

class KodaFormatException(message: String) : Exception(message)

/**
 * Reads and writes the versioned KODA project document (the JSON part of a
 * `.koda` package):
 *
 *     { "format": "koda-project", "version": 1, "project": { ... } }
 *
 * Unknown fields are ignored on read; a document with a newer version than
 * [CURRENT_VERSION] is rejected instead of being half-understood.
 */
object KodaProjectCodec {
    const val FORMAT = "koda-project"
    const val CURRENT_VERSION = 1

    /** @throws IllegalArgumentException if the project contains NaN or infinite numbers. */
    fun encode(project: KodaProject): String = Json.write(
        linkedMapOf<String, Any?>(
            "format" to FORMAT,
            "version" to CURRENT_VERSION,
            "project" to encodeProject(project)
        )
    )

    /** @throws KodaFormatException if the text is not a readable KODA project document. */
    fun decode(text: String): KodaProject {
        val root = try {
            Json.parse(text)
        } catch (e: JsonException) {
            throw KodaFormatException("Not valid JSON: ${e.message}")
        }
        val rootMap = asMap(root) ?: throw KodaFormatException("Document must be a JSON object.")
        val header = Fields(rootMap, "$")
        if (header.string("format") != FORMAT) {
            throw KodaFormatException("Not a KODA project document.")
        }
        val version = header.int("version", 0)
        if (version < 1) throw KodaFormatException("Missing or invalid document version.")
        if (version > CURRENT_VERSION) {
            throw KodaFormatException(
                "Document version $version is newer than supported version $CURRENT_VERSION."
            )
        }
        return decodeProject(header.obj("project"))
    }

    private fun encodeProject(p: KodaProject): Map<String, Any?> = linkedMapOf(
        "id" to p.id,
        "name" to p.name,
        "tempo" to p.tempo,
        "numerator" to p.numerator,
        "denominator" to p.denominator,
        "tracks" to p.tracks.map {
            linkedMapOf<String, Any?>(
                "id" to it.id,
                "name" to it.name,
                "type" to it.type.name,
                "instrumentId" to it.instrumentId
            )
        },
        "instruments" to p.instruments.map {
            linkedMapOf<String, Any?>(
                "id" to it.id,
                "name" to it.name,
                "kind" to it.kind.name,
                "mixerChannelId" to it.mixerChannelId,
                "enabled" to it.enabled,
                "state" to LinkedHashMap<String, Any?>(it.state)
            )
        },
        "patterns" to p.patterns.map { pattern ->
            linkedMapOf<String, Any?>(
                "id" to pattern.id,
                "name" to pattern.name,
                "lengthInBeats" to pattern.lengthInBeats,
                "notes" to pattern.notes.map {
                    linkedMapOf<String, Any?>(
                        "id" to it.id,
                        "instrumentId" to it.instrumentId,
                        "pitch" to it.pitch,
                        "startBeat" to it.startBeat,
                        "durationBeats" to it.durationBeats,
                        "velocity" to it.velocity
                    )
                }
            )
        },
        "patternClips" to p.patternClips.map {
            linkedMapOf<String, Any?>(
                "id" to it.id,
                "patternId" to it.patternId,
                "trackId" to it.trackId,
                "startBeat" to it.startBeat,
                "lengthInBeats" to it.lengthInBeats,
                "muted" to it.muted
            )
        }
    )

    private fun decodeProject(f: Fields): KodaProject {
        val defaults = KodaProject(id = "", name = "")
        return KodaProject(
            id = f.string("id"),
            name = f.string("name"),
            tempo = f.double("tempo", defaults.tempo),
            numerator = f.int("numerator", defaults.numerator),
            denominator = f.int("denominator", defaults.denominator),
            tracks = f.objects("tracks").map {
                KodaTrack(
                    id = it.string("id"),
                    name = it.string("name"),
                    type = it.enum("type", TrackType.values()),
                    instrumentId = it.optString("instrumentId")
                )
            },
            instruments = f.objects("instruments").map {
                KodaInstrument(
                    id = it.string("id"),
                    name = it.string("name"),
                    kind = it.enum("kind", InstrumentKind.values(), InstrumentKind.SYNTH),
                    mixerChannelId = it.optString("mixerChannelId"),
                    enabled = it.bool("enabled", true),
                    state = it.stringMap("state")
                )
            },
            patterns = f.objects("patterns").map { pattern ->
                KodaPattern(
                    id = pattern.string("id"),
                    name = pattern.string("name"),
                    lengthInBeats = pattern.double("lengthInBeats", 16.0),
                    notes = pattern.objects("notes").map {
                        KodaPatternNote(
                            id = it.string("id"),
                            instrumentId = it.string("instrumentId"),
                            pitch = it.requiredInt("pitch"),
                            startBeat = it.requiredDouble("startBeat"),
                            durationBeats = it.requiredDouble("durationBeats"),
                            velocity = it.int("velocity", 100)
                        )
                    }
                )
            },
            patternClips = f.objects("patternClips").map {
                KodaPatternClip(
                    id = it.string("id"),
                    patternId = it.string("patternId"),
                    trackId = it.string("trackId"),
                    startBeat = it.requiredDouble("startBeat"),
                    lengthInBeats = it.requiredDouble("lengthInBeats"),
                    muted = it.bool("muted", false)
                )
            }
        )
    }

    private fun asMap(value: Any?): Map<String, Any?>? {
        if (value !is Map<*, *>) return null
        val result = LinkedHashMap<String, Any?>()
        for ((k, v) in value) {
            if (k !is String) return null
            result[k] = v
        }
        return result
    }

    /** Typed access to one JSON object, with the path in every error message. */
    private class Fields(private val map: Map<String, Any?>, private val path: String) {
        private fun bad(key: String, expected: String): Nothing =
            throw KodaFormatException("$path.$key must be $expected.")

        fun string(key: String): String = map[key] as? String ?: bad(key, "a string")

        fun optString(key: String): String? = when (val v = map[key]) {
            null -> null
            is String -> v
            else -> bad(key, "a string or null")
        }

        fun double(key: String, default: Double): Double = when (val v = map[key]) {
            null -> default
            is Double -> v
            else -> bad(key, "a number")
        }

        fun requiredDouble(key: String): Double = map[key] as? Double ?: bad(key, "a number")

        fun int(key: String, default: Int): Int {
            val v = map[key] ?: return default
            return toInt(key, v)
        }

        fun requiredInt(key: String): Int = toInt(key, map[key] ?: bad(key, "an integer"))

        private fun toInt(key: String, v: Any): Int {
            if (v !is Double || v != Math.floor(v) || v < Int.MIN_VALUE || v > Int.MAX_VALUE) {
                bad(key, "an integer")
            }
            return v.toInt()
        }

        fun bool(key: String, default: Boolean): Boolean = when (val v = map[key]) {
            null -> default
            is Boolean -> v
            else -> bad(key, "true or false")
        }

        fun obj(key: String): Fields {
            val child = asMap(map[key]) ?: bad(key, "an object")
            return Fields(child, "$path.$key")
        }

        fun objects(key: String): List<Fields> {
            val v = map[key] ?: return emptyList()
            val list = v as? List<*> ?: bad(key, "an array")
            return list.mapIndexed { index, item ->
                val child = asMap(item) ?: bad("$key[$index]", "an object")
                Fields(child, "$path.$key[$index]")
            }
        }

        fun stringMap(key: String): Map<String, String> {
            val v = map[key] ?: return emptyMap()
            val child = asMap(v) ?: bad(key, "an object of strings")
            val result = LinkedHashMap<String, String>()
            for ((k, value) in child) {
                result[k] = value as? String ?: bad("$key.$k", "a string")
            }
            return result
        }

        fun <E : Enum<E>> enum(key: String, values: Array<E>, default: E? = null): E {
            val name = optString(key)
            if (name == null) return default ?: throw KodaFormatException("$path.$key is required.")
            return values.firstOrNull { it.name == name }
                ?: throw KodaFormatException("$path.$key has unknown value '$name'.")
        }
    }
}
