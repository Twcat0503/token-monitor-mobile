package tokenmonitor.mobile.core.stream

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import tokenmonitor.mobile.core.parse.array
import tokenmonitor.mobile.core.parse.double
import tokenmonitor.mobile.core.parse.instant
import tokenmonitor.mobile.core.parse.obj
import tokenmonitor.mobile.core.parse.string

/**
 * Merges a `freshness` event into the baseline the way the hub's own client does (docs/research/hub-api.md,
 * "`/api/stats/stream`"): newer times for what is already there, never a new device or session. Fields the app does
 * not read are renewed too, so the baseline stays the document the next patch was made for.
 */
internal object Freshness {
    fun apply(stats: JsonObject, renewal: JsonObject): JsonObject {
        val changes = LinkedHashMap<String, JsonElement>()
        if (!renewal.string("updatedAt").isNullOrEmpty()) changes["updatedAt"] = renewal.getValue("updatedAt")
        if (renewal.double("staleAfterMs") != null) changes["staleAfterMs"] = renewal.getValue("staleAfterMs")
        renewal.obj("limits")?.let { changes["limits"] = JsonObject(stats.obj("limits").orEmpty() + it) }
        stats.withActivity(renewal)?.let { changes["periods"] = it }
        stats.array("devices")?.let { changes["devices"] = devices(it, renewal.array("devices").orEmpty()) }
        return JsonObject(stats + changes)
    }

    private fun devices(held: JsonArray, renewals: List<JsonElement>): JsonArray {
        val byId = renewals.filterIsInstance<JsonObject>().associateBy { it["deviceId"] }
        return JsonArray(
            held.map { device ->
                val renewal = (device as? JsonObject)?.get("deviceId")?.let(byId::get)
                if (renewal == null) device else device(device, renewal)
            },
        )
    }

    private fun device(held: JsonObject, renewal: JsonObject): JsonObject {
        val changes = LinkedHashMap<String, JsonElement>(renewal - setOf(HEALTH_CLOCK, ACTIVITY_CLOCKS))
        held.withActivity(renewal)?.let { changes["periods"] = it }
        val health = held.obj("clientHealth")
        if (health != null && !renewal.string(HEALTH_CLOCK).isNullOrEmpty()) {
            changes["clientHealth"] = JsonObject(health + (OBSERVED_AT to renewal.getValue(HEALTH_CLOCK)))
        }
        return JsonObject(held + changes)
    }

    /** The holder's `periods` with [renewal]'s activity times, or null when it brings none for them. */
    private fun JsonObject.withActivity(renewal: JsonObject): JsonObject? {
        val periods = obj("periods") ?: return null
        val clocks = renewal.obj(ACTIVITY_CLOCKS) ?: return null
        val renewed = clocks.keys.mapNotNull { name ->
            val period = periods.obj(name)
            val sessions = period?.obj("sessions")
            val times = clocks.obj(name)
            if (sessions == null || times == null) {
                null
            } else {
                name to JsonObject(period + ("sessions" to JsonObject(sessions + activity(sessions, times))))
            }
        }
        return JsonObject(periods + renewed)
    }

    private fun activity(sessions: JsonObject, times: JsonObject): Map<String, JsonElement> = buildMap {
        times.keys.forEach { key ->
            val session = sessions.obj(key)
            val live = session?.obj("liveActivity")
            if (live != null && times.instant(key) != null) {
                val renewed = JsonObject(live + (OBSERVED_AT to times.getValue(key)))
                put(key, JsonObject(session + ("liveActivity" to renewed)))
            }
        }
    }

    private const val HEALTH_CLOCK = "clientHealthObservedAt"
    private const val ACTIVITY_CLOCKS = "sessionActivityObservedAt"
    private const val OBSERVED_AT = "observedAt"
}
