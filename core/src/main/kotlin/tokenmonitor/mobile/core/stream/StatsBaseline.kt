package tokenmonitor.mobile.core.stream

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import tokenmonitor.mobile.core.parse.array
import tokenmonitor.mobile.core.parse.long
import tokenmonitor.mobile.core.parse.obj

/** Why an event could not be used. The connection's state is then unknown, so only a new connection helps. */
enum class StreamFault {
    /** Not JSON, or without the parts its kind needs. */
    Malformed,

    /** A gap, a repeat, or an update without a revision to build on. */
    OutOfSequence,

    /** The revisions fit but the patch does not. */
    BadPatch,
}

/**
 * The `stats` document as one connection has delivered it (AGENTS.md section 5). It starts empty with every
 * connection, takes updates only in an unbroken revision chain, and is dropped at the first event that does not fit.
 */
internal class StatsBaseline {
    sealed interface Receipt {
        class Updated(val stats: JsonObject) : Receipt

        /** An event name this version does not know. */
        data object Ignored : Receipt

        data class Refused(val fault: StreamFault) : Receipt
    }

    private var stats: JsonObject? = null
    private var revision: Long? = null

    fun receive(event: String?, data: String): Receipt {
        val apply = when (event) {
            "snapshot", "stats" -> ::complete
            "delta" -> ::delta
            "freshness" -> ::freshness
            else -> return Receipt.Ignored
        }
        val receipt = parse(data)?.let(apply) ?: Receipt.Refused(StreamFault.Malformed)
        if (receipt is Receipt.Refused) hold(null, null)
        return receipt
    }

    private fun complete(json: JsonObject): Receipt =
        updated(json.obj("stats"), json.long("revision"), StreamFault.Malformed)

    private fun delta(json: JsonObject): Receipt {
        val patch = json.array("patch")
        val held = stats
        return when {
            patch == null -> Receipt.Refused(StreamFault.Malformed)
            held == null || !json.follows() -> Receipt.Refused(StreamFault.OutOfSequence)
            else -> updated(JsonPatch.apply(held, patch), json.long("revision"), StreamFault.BadPatch)
        }
    }

    private fun freshness(json: JsonObject): Receipt {
        val renewal = json.obj("stats")
        val held = stats
        return when {
            renewal == null -> Receipt.Refused(StreamFault.Malformed)
            held == null || !json.follows() -> Receipt.Refused(StreamFault.OutOfSequence)
            else -> updated(Freshness.apply(held, renewal), json.long("revision"), StreamFault.Malformed)
        }
    }

    /** Whether the event builds on exactly the revision held. Without one, only a complete event starts a chain. */
    private fun JsonObject.follows(): Boolean {
        val held = revision ?: return false
        return long("baseRevision") == held && long("revision") == held + 1
    }

    private fun updated(next: JsonElement?, nextRevision: Long?, fault: StreamFault): Receipt {
        if (next !is JsonObject) return Receipt.Refused(fault)
        hold(next, nextRevision)
        return Receipt.Updated(next)
    }

    private fun hold(next: JsonObject?, nextRevision: Long?) {
        stats = next
        revision = nextRevision
    }

    private fun parse(data: String): JsonObject? = try {
        Json.parseToJsonElement(data) as? JsonObject
    } catch (_: SerializationException) {
        null
    }
}
