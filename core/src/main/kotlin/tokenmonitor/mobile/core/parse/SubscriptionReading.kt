package tokenmonitor.mobile.core.parse

import kotlinx.serialization.json.JsonObject
import tokenmonitor.mobile.core.format.DisplayCurrency
import tokenmonitor.mobile.core.model.Identity
import tokenmonitor.mobile.core.model.Subscription
import tokenmonitor.mobile.core.model.SubscriptionBinding
import tokenmonitor.mobile.core.model.SubscriptionList
import tokenmonitor.mobile.core.model.TopUp
import java.time.LocalDate
import java.time.format.DateTimeParseException
import kotlin.math.roundToLong

/**
 * Reads `GET /api/subscriptions` with upstream's normalization (`normalizeSubscription` in
 * `src/shared/subscriptionDisplay.js`): a record without a provider, or without the anchor its kind needs, is
 * dropped; a repeated id keeps its first record.
 */
internal object SubscriptionReading {
    fun list(json: JsonObject): SubscriptionList {
        val seen = mutableSetOf<String>()
        val records = json.array("subscriptions")?.objects { it }.orEmpty()
            .mapIndexedNotNull { index, record -> subscription(record, index) }
            .filter { seen.add(it.id) }
        return SubscriptionList(updatedAt = json.string("updatedAt"), subscriptions = records)
    }

    private fun subscription(json: JsonObject, index: Int): Subscription? {
        val provider = json.string("provider")?.trim()?.lowercase()?.ifEmpty { null } ?: return null
        val kind = when (json.string("kind")?.trim()?.lowercase()) {
            "topup" -> Subscription.Kind.TopUp
            else -> Subscription.Kind.Subscription
        }
        val startDate = date(json.string("startDate"))
        val topUps = json.array("topUps")?.objects(::topUp)?.filterNotNull()?.sortedByDescending { it.date }.orEmpty()
        if (if (kind == Subscription.Kind.TopUp) topUps.isEmpty() else startDate == null) return null
        val binding = json.obj("binding")
        return Subscription(
            id = json.string("id")?.trim()?.ifEmpty { null } ?: "#$index",
            provider = provider,
            kind = kind,
            binding = SubscriptionBinding(
                profileName = binding?.text("profileName")?.let(::Identity),
                accountKey = binding?.text("accountKey")?.let(::Identity),
                accountEmail = binding?.text("accountEmail")?.lowercase()?.let(::Identity),
            ),
            planName = json.text("planName"),
            amountMinor = amountMinor(json),
            currency = DisplayCurrency.fromCode(json.string("currency")),
            interval = if (json.string("interval")?.trim()?.lowercase() == "year") {
                Subscription.Interval.Year
            } else {
                Subscription.Interval.Month
            },
            intervalCount = json.double("intervalCount")?.roundToLong()?.coerceIn(1L, MAX_INTERVALS)?.toInt() ?: 1,
            startDate = startDate,
            topUps = topUps,
            autoRenew = json.boolean("autoRenew") != false,
            nextRenewalOverride = date(json.string("nextRenewalOverride")),
            endDate = date(json.string("endDate")),
        )
    }

    private fun topUp(json: JsonObject): TopUp? = date(json.string("date"))?.let { TopUp(it, amountMinor(json)) }

    private fun amountMinor(json: JsonObject): Long = json.double("amountMinor")?.roundToLong()?.coerceAtLeast(0) ?: 0

    private fun JsonObject.text(key: String): String? = string(key)?.trim()?.ifEmpty { null }

    /** Only a plain `YYYY-MM-DD` calendar day that exists; anything else reads as absent. */
    private fun date(text: String?): LocalDate? {
        val trimmed = text?.trim() ?: return null
        if (!DATE.matches(trimmed)) return null
        return try {
            LocalDate.parse(trimmed)
        } catch (_: DateTimeParseException) {
            null
        }
    }

    private val DATE = Regex("""\d{4}-\d{2}-\d{2}""")
    private const val MAX_INTERVALS = 24L
}
