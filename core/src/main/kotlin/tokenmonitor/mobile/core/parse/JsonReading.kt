package tokenmonitor.mobile.core.parse

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull
import java.time.Instant
import java.time.format.DateTimeParseException

// Field readers: a missing key or a value of the wrong JSON type reads as null, so one bad field
// never discards the rest of the payload, and absence is never turned into zero.

internal fun JsonObject.obj(key: String): JsonObject? = this[key] as? JsonObject

internal fun JsonObject.array(key: String): JsonArray? = this[key] as? JsonArray

internal fun JsonObject.string(key: String): String? = primitive(key)?.takeIf { it.isString }?.content

internal fun JsonObject.boolean(key: String): Boolean? = primitive(key)?.takeIf { !it.isString }?.booleanOrNull

internal fun JsonObject.long(key: String): Long? = primitive(key)?.asWholeNumber()

internal fun JsonObject.double(key: String): Double? = primitive(key)?.asFiniteNumber()

internal fun JsonObject.instant(key: String): Instant? = string(key)?.let { text ->
    try {
        Instant.parse(text)
    } catch (_: DateTimeParseException) {
        null
    }
}

/** A JSON object of counts; entries with a non-numeric value are skipped. */
internal fun JsonObject.longMap(key: String): Map<String, Long>? = obj(key)?.let { map ->
    buildMap { map.forEach { (name, value) -> (value as? JsonPrimitive)?.asWholeNumber()?.let { put(name, it) } } }
}

/** A JSON object of amounts; entries with a non-numeric value are skipped. */
internal fun JsonObject.doubleMap(key: String): Map<String, Double>? = obj(key)?.let { map ->
    buildMap { map.forEach { (name, value) -> (value as? JsonPrimitive)?.asFiniteNumber()?.let { put(name, it) } } }
}

/** A JSON object of objects, such as `clientModels`; entries that are not objects are skipped. */
internal fun <T> JsonObject.nested(
    key: String,
    read: JsonObject.(String) -> Map<String, T>?,
): Map<String, Map<String, T>>? =
    obj(key)?.let { outer -> buildMap { outer.keys.forEach { name -> outer.read(name)?.let { put(name, it) } } } }

internal fun <T> JsonArray.objects(transform: (JsonObject) -> T): List<T> =
    filterIsInstance<JsonObject>().map(transform)

private fun JsonObject.primitive(key: String): JsonPrimitive? = this[key] as? JsonPrimitive

private fun JsonPrimitive.asFiniteNumber(): Double? = if (isString) null else doubleOrNull?.takeIf { it.isFinite() }

/** Counts may arrive as `1234` or `1234.0`; anything with a fraction is not a count. */
private fun JsonPrimitive.asWholeNumber(): Long? = when {
    isString -> null
    else -> longOrNull ?: asFiniteNumber()?.let { number -> number.toLong().takeIf { it.toDouble() == number } }
}
