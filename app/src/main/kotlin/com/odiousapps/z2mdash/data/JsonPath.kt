package com.odiousapps.z2mdash.data

import java.time.Instant
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlin.math.floor

/**
 * Extracts a value from a JSON MQTT payload using a simple dot path,
 * e.g. "temperature" or "state.battery" for nested objects.
 *
 * If "path" is blank the raw payload is returned as-is (trimmed) - useful for
 * topics that publish a bare value rather than a JSON object.
 * Returns null if the payload isn't valid JSON or the path doesn't resolve,
 * so the UI can show a "--" placeholder instead of crashing.
 */
object JsonPath {
    // Bounded cache of raw payload string -> parsed JsonElement. extract() re-reads the same
    // payload often (once per field, plus every second for "updated N ago" ticks), and
    // reparsing each time caused continuous GC pressure on an underpowered TV. Bounded since
    // payloads churn over a session; synchronised since both the main thread and background
    // coroutines (e.g. DeviceAutoConfigManager) call extract().
    private const val PARSE_CACHE_MAX_SIZE = 300
    private val parseCache = object : LinkedHashMap<String, JsonElement>(PARSE_CACHE_MAX_SIZE, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, JsonElement>?): Boolean =
            size > PARSE_CACHE_MAX_SIZE
    }

    fun extract(rawPayload: String, path: String): String? {
        if (path.isBlank()) return rawPayload.trim()
        return try {
            var element: JsonElement = synchronized(parseCache) {
                parseCache[rawPayload] ?: Json.parseToJsonElement(rawPayload).also { parseCache[rawPayload] = it }
            }
            for (segment in path.split(".")) {
                val obj = element as? JsonObject ?: return null
                element = obj[segment] ?: return null
            }
            when (element) {
                is JsonPrimitive -> element.contentOrNull ?: element.toString()
                else -> element.toString()
            }
        } catch (_: Exception) {
            null
        }
    }

    /** Parses an ISO-8601 timestamp (e.g. Zigbee2MQTT's "last_seen") to epoch millis, or null. */
    /**
     * Every dot path [extract] could read from [rawPayload] - leaf values of nested objects, e.g.
     * "temperature" or "state.battery" - for the add-tile screen's field suggestions. Empty when the
     * payload isn't a JSON object.
     */
    fun fieldPaths(rawPayload: String): List<String> = try {
        val root = synchronized(parseCache) {
            parseCache[rawPayload] ?: Json.parseToJsonElement(rawPayload).also { parseCache[rawPayload] = it }
        }
        val paths = mutableListOf<String>()
        fun walk(obj: JsonObject, prefix: String) {
            for ((key, value) in obj) {
                val path = if (prefix.isEmpty()) key else "$prefix.$key"
                if (value is JsonObject && value.isNotEmpty()) walk(value, path) else paths += path
            }
        }
        (root as? JsonObject)?.let { walk(it, "") }
        paths
    } catch (_: Exception) {
        emptyList()
    }

    fun parseIso8601(value: String): Long? = try {
        Instant.parse(value).toEpochMilli()
    } catch (_: Exception) {
        null
    }

    /**
     * The write-side counterpart to [extract]: returns [currentPayload] with [newValue] set at
     * [path] (creating any missing nested objects along the way), for republishing a fixed
     * preference value (e.g. an editable Sensor tile's min/max) back to its topic. A blank path
     * means the topic publishes a bare value rather than a JSON object, so [newValue] replaces it
     * outright. [newValue] is stored as a JSON number when it parses as one, else as a string.
     * [currentPayload] being null/blank/unparseable starts from an empty object rather than
     * failing, so a field can be set even before the topic has ever published anything.
     */
    fun withValueAt(currentPayload: String?, path: String, newValue: String): String {
        if (path.isBlank()) return newValue
        val root = currentPayload?.takeIf { it.isNotBlank() }?.let {
            try {
                Json.parseToJsonElement(it) as? JsonObject
            } catch (_: Exception) {
                null
            }
        } ?: JsonObject(emptyMap())
        // A whole number is written back without a trailing ".0" - JsonPrimitive(Double) always
        // serialises with a decimal point, which would otherwise turn a clean "40" into "40.0"
        // every time the value round-trips through this dialog.
        val leaf: JsonElement = newValue.toDoubleOrNull()?.let { d ->
            if (d == floor(d) && !d.isInfinite()) JsonPrimitive(d.toLong()) else JsonPrimitive(d)
        } ?: JsonPrimitive(newValue)
        val segments = path.split(".")

        fun setIn(obj: JsonObject, index: Int): JsonObject {
            val key = segments[index]
            val value = if (index == segments.lastIndex) {
                leaf
            } else {
                setIn(obj[key] as? JsonObject ?: JsonObject(emptyMap()), index + 1)
            }
            return JsonObject(obj.toMutableMap().apply { put(key, value) })
        }

        return Json.encodeToString(JsonElement.serializer(), setIn(root, 0))
    }
}
