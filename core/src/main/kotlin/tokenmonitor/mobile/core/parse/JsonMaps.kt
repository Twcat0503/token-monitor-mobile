package tokenmonitor.mobile.core.parse

import kotlinx.serialization.json.JsonObject

/**
 * A JSON object of objects read whole, such as `sessions`; entries that are not objects, or that [read] cannot
 * make sense of, are skipped without dropping the others.
 */
internal fun <T : Any> JsonObject.objectMap(key: String, read: (String, JsonObject) -> T?): Map<String, T>? =
    obj(key)?.let { outer ->
        buildMap {
            outer.forEach { (name, value) ->
                (value as? JsonObject)?.let { read(name, it) }?.let { put(name, it) }
            }
        }
    }
