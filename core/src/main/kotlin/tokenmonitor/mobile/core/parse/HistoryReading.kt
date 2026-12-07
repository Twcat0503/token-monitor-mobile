package tokenmonitor.mobile.core.parse

import kotlinx.serialization.json.JsonObject
import tokenmonitor.mobile.core.model.History
import tokenmonitor.mobile.core.model.HistoryBucket
import tokenmonitor.mobile.core.model.HistoryDay
import java.time.LocalDate
import java.time.format.DateTimeParseException

/** Reads `GET /api/history` (docs/research/hub-api.md); a row whose date does not parse is skipped. */
internal object HistoryReading {
    fun history(json: JsonObject): History = History(
        daily = json.array("daily")?.objects(::day)?.filterNotNull()?.sortedBy { it.date },
    )

    private fun day(json: JsonObject): HistoryDay? {
        val date = json.string("date")?.let(::date) ?: return null
        return HistoryDay(
            date = date,
            tokens = json.long("tokens"),
            costUsd = json.double("cost"),
            messages = json.long("messages"),
            activeTimeMs = json.long("activeTimeMs"),
            cacheReadTokens = json.long("cacheReadTokens"),
            cacheWriteTokens = json.long("cacheWriteTokens"),
            outputTokens = json.long("outputTokens"),
            unclassifiedTokens = json.long("unclassifiedTokens"),
            componentsExact = json.boolean("tokenComponentsAvailable"),
            clients = json.objectMap("perClient") { _, value -> bucket(value) },
            models = json.objectMap("perModel") { _, value -> bucket(value) },
            tokenLevel = json.long("tokenIntensity")?.let(::level),
            costLevel = json.long("costIntensity")?.let(::level),
        )
    }

    private fun bucket(json: JsonObject) = HistoryBucket(tokens = json.long("tokens"), costUsd = json.double("cost"))

    private fun date(text: String): LocalDate? = try {
        LocalDate.parse(text)
    } catch (_: DateTimeParseException) {
        null
    }

    private fun level(value: Long): Int? = value.takeIf { it in 0..MAX_LEVEL }?.toInt()

    private const val MAX_LEVEL = 4L
}
