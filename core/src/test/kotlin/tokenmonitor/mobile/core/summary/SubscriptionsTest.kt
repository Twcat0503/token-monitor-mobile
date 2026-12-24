package tokenmonitor.mobile.core.summary

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import tokenmonitor.mobile.core.format.DisplayCurrency
import tokenmonitor.mobile.core.model.Subscription
import tokenmonitor.mobile.core.model.SubscriptionList
import tokenmonitor.mobile.core.parse.HubParser
import tokenmonitor.mobile.core.parse.ParseResult
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Cases ported from upstream's `tests/shared/subscriptionDisplay.test.js` at the pinned commit. */
class SubscriptionsTest {
    private val rates = CurrencyRates()

    @Test
    fun `records without a provider or the anchor their kind needs are dropped`() {
        assertEquals(0, read(record("provider" to null)).size)
        assertEquals(0, read(record("startDate" to null)).size)
        assertEquals(0, read(record("startDate" to "2026-02-30")).size)
        assertEquals(0, read(record("startDate" to "02/01/2026")).size)
        assertEquals(0, read(record("kind" to "topup")).size, "a ledger needs an entry")
        assertEquals(Subscription.Kind.Subscription, read(record("kind" to "nope")).single().kind)
    }

    @Test
    fun `fields are clamped and defaulted as upstream normalizes them`() {
        val read = read(
            record(
                "provider" to "  Codex ",
                "amountMinor" to -50,
                "interval" to "week",
                "intervalCount" to 0,
                "nextRenewalOverride" to "nope",
                "currency" to "zar",
                "autoRenew" to null,
            ),
        ).single()
        assertEquals("codex", read.provider)
        assertEquals(0L, read.amountMinor)
        assertEquals(Subscription.Interval.Month, read.interval)
        assertEquals(1, read.intervalCount)
        assertNull(read.nextRenewalOverride)
        assertEquals(DisplayCurrency.USD, read.currency, "a currency without a rate is not reinterpreted")
        assertTrue(read.autoRenew)
        assertEquals(24, read(record("intervalCount" to 99)).single().intervalCount)
        assertEquals(DisplayCurrency.HKD, read(record("currency" to "hkd")).single().currency)
    }

    @Test
    fun `a repeated id keeps its first record`() {
        val list = read(
            record("id" to "a"),
            record("id" to "a", "provider" to "claude"),
            record("id" to "b", "provider" to "claude"),
        )
        assertEquals(listOf("a", "b"), list.map { it.id })
        assertEquals("codex", list.first().provider)
    }

    @Test
    fun `renewals clamp short months but return to the anchor day`() {
        val monthly = plan("startDate" to "2026-01-31")
        listOf(
            "2026-01-31" to "2026-01-31",
            "2026-02-01" to "2026-02-28",
            "2026-03-01" to "2026-03-31",
            "2026-04-01" to "2026-04-30",
            "2026-05-01" to "2026-05-31",
            "2026-06-01" to "2026-06-30",
            "2026-07-01" to "2026-07-31",
        ).forEach { (today, renewal) ->
            assertEquals(day(renewal), Subscriptions.nextCharge(monthly, day(today)), "renewal from $today")
        }
        assertEquals(day("2026-02-01"), Subscriptions.nextCharge(plan(), day("2026-02-01")))
        assertEquals(day("2026-02-01"), Subscriptions.nextCharge(plan(), day("2026-01-15")))
    }

    @Test
    fun `yearly, leap-day and quarterly plans step from their anchor`() {
        val yearly = plan("startDate" to "2024-02-29", "interval" to "year")
        assertEquals(day("2025-02-28"), Subscriptions.nextCharge(yearly, day("2025-01-01")))
        assertEquals(day("2027-02-28"), Subscriptions.nextCharge(yearly, day("2027-01-01")))
        assertEquals(day("2028-02-29"), Subscriptions.nextCharge(yearly, day("2028-01-01")))
        val quarterly = plan("startDate" to "2026-01-15", "intervalCount" to 3)
        assertEquals(day("2026-04-15"), Subscriptions.nextCharge(quarterly, day("2026-02-01")))
        assertEquals(day("2026-07-15"), Subscriptions.nextCharge(quarterly, day("2026-04-16")))
    }

    @Test
    fun `an override wins until it passes, then the anchor does`() {
        val shifted = plan("nextRenewalOverride" to "2026-03-10")
        assertEquals(day("2026-03-10"), Subscriptions.nextCharge(shifted, day("2026-03-01")))
        assertEquals(day("2026-04-01"), Subscriptions.nextCharge(shifted, day("2026-03-11")))
    }

    @Test
    fun `days left count calendar days to the end of coverage`() {
        assertEquals(9L, Subscriptions.daysLeft(plan(), day("2026-02-20")))
        assertEquals(0L, Subscriptions.daysLeft(plan(), day("2026-03-01")))
        val cancelled = plan("autoRenew" to false, "endDate" to "2026-09-01")
        assertEquals(day("2026-09-01"), Subscriptions.coverageEnd(cancelled, day("2026-08-01")))
    }

    @Test
    fun `charges count the first one and stop at the end date`() {
        val price = 7_500L
        assertEquals(0L, Subscriptions.paidMinor(plan(), day("2026-01-31")))
        assertEquals(price, Subscriptions.paidMinor(plan(), day("2026-02-01")))
        assertEquals(price, Subscriptions.paidMinor(plan(), day("2026-02-28")))
        assertEquals(2 * price, Subscriptions.paidMinor(plan(), day("2026-03-01")))
        assertEquals(7 * price, Subscriptions.paidMinor(plan(), day("2026-08-01")))
        assertEquals(2 * price, Subscriptions.paidMinor(plan("endDate" to "2026-04-01"), day("2026-08-01")))
    }

    @Test
    fun `a plan that does not renew stops instead of rolling forward`() {
        val once = plan("startDate" to "2026-06-06", "autoRenew" to false)
        val today = day("2026-08-02")
        assertNull(Subscriptions.nextCharge(once, today))
        assertEquals(day("2026-07-06"), Subscriptions.coverageEnd(once, today))
        assertTrue(requireNotNull(Subscriptions.daysLeft(once, today)) < 0)
        assertEquals(7_500L, Subscriptions.paidMinor(once, today))
        assertEquals(false, Subscriptions.isActive(once, today))
        assertEquals(true, Subscriptions.isActive(once, day("2026-07-05")))
        assertEquals(Subscriptions.Elapsed.Months(1), Subscriptions.elapsed(once, today), "the clock stops at the end")
        val yearly = plan("startDate" to "2026-06-06", "autoRenew" to false, "interval" to "year")
        assertEquals(day("2027-06-06"), Subscriptions.coverageEnd(yearly, today))
        assertEquals(7_500L, Subscriptions.paidMinor(yearly, today))
    }

    @Test
    fun `cancelling after several renewals keeps every charge that happened`() {
        val cancelled = plan("autoRenew" to false, "endDate" to "2026-06-01")
        assertEquals(day("2026-06-01"), Subscriptions.coverageEnd(cancelled, day("2026-05-20")))
        assertEquals(4 * 7_500L, Subscriptions.paidMinor(cancelled, day("2026-05-20")))
        assertEquals(4 * 7_500L, Subscriptions.paidMinor(cancelled, day("2026-08-01")))
        assertTrue(Subscriptions.isActive(cancelled, day("2026-05-20")))
        assertEquals(false, Subscriptions.isActive(cancelled, day("2026-06-01")))
    }

    @Test
    fun `elapsed time is whole months, days in the first month, and nothing before the start`() {
        assertEquals(Subscriptions.Elapsed.Months(6), Subscriptions.elapsed(plan(), day("2026-08-01")))
        assertEquals(Subscriptions.Elapsed.Months(5), Subscriptions.elapsed(plan(), day("2026-07-31")))
        assertEquals(Subscriptions.Elapsed.Days(20), Subscriptions.elapsed(plan(), day("2026-02-21")))
        assertEquals(Subscriptions.Elapsed.NotStarted, Subscriptions.elapsed(plan(), day("2026-01-21")))
        assertNull(Subscriptions.elapsed(ledger(), day("2026-08-15")))
    }

    @Test
    fun `monthly figures fold intervals and currencies into USD`() {
        val today = day("2026-08-01")
        assertEquals(20.0, Subscriptions.monthlyUsd(plan("currency" to "USD", "amountMinor" to 2_000), today, rates))
        val yearly = plan("currency" to "USD", "amountMinor" to 24_000, "interval" to "year")
        assertEquals(20.0, Subscriptions.monthlyUsd(yearly, today, rates))
        val hkd = plan("currency" to "HKD", "amountMinor" to 7_800)
        assertEquals(10.0, Subscriptions.monthlyUsd(hkd, today, rates), 1e-9)
        val list = read(
            record("id" to "a", "currency" to "USD", "amountMinor" to 2_000),
            record("id" to "b", "currency" to "HKD", "amountMinor" to 7_800),
            record("id" to "c", "currency" to "USD", "amountMinor" to 5_000, "endDate" to "2026-05-01"),
        )
        assertEquals(30.0, Subscriptions.monthlyTotalUsd(list, today, rates), 1e-9)
        val manual = CurrencyRates(DisplayCurrency.HKD, override = 7.8 * 2)
        assertEquals(5.0, Subscriptions.monthlyUsd(hkd, today, manual), 1e-9, "the display currency's own rate")
    }

    @Test
    fun `a ledger is newest first and counts this month's top-ups`() {
        val ledger = ledger(
            "topUps" to listOf(
                "2026-07-08" to 10_000,
                "2026-08-30" to 5_000,
                "2026-08-02" to 2_500,
                "not a date" to 999,
            ),
        )
        assertEquals(listOf("2026-08-30", "2026-08-02", "2026-07-08").map(::day), ledger.topUps.map { it.date })
        assertEquals(day("2026-08-30"), TopUps.last(ledger)?.date)
        assertEquals(17_500L, TopUps.totalMinor(ledger))
        assertEquals(7_500L, TopUps.monthMinor(ledger, day("2026-08-15")))
        assertEquals(10_000L, TopUps.monthMinor(ledger, day("2026-07-15")))
        assertEquals(0L, TopUps.monthMinor(ledger, day("2026-09-15")))
        assertNull(Subscriptions.nextCharge(ledger, day("2026-08-15")))
        assertNull(Subscriptions.daysLeft(ledger, day("2026-08-15")))
        assertEquals(0L, Subscriptions.paidMinor(ledger, day("2026-08-15")))
    }

    @Test
    fun `a ledger adds this month to the monthly total, a plan its cadence`() {
        val list = read(
            record("id" to "plan", "currency" to "USD", "amountMinor" to 2_400, "interval" to "year"),
            topUpRecord("id" to "ledger", "currency" to "USD", "topUps" to listOf("2026-08-02" to 5_000)),
        )
        assertEquals(52.0, Subscriptions.monthlyTotalUsd(list, day("2026-08-15"), rates), 1e-9)
        assertEquals(2.0, Subscriptions.monthlyTotalUsd(list, day("2026-09-15"), rates), 1e-9)
    }

    @Test
    fun `burn is measured across the whole ledger`() {
        val usd = DisplayCurrency.USD
        val single = ledger("currency" to "USD", "topUps" to listOf("2026-08-01" to 20_000))
        val projection = requireNotNull(TopUps.projection(single, 150.0, usd, day("2026-08-11"), rates))
        assertEquals(5.0, projection.dailyBurn, 1e-9)
        assertEquals(30L, projection.daysLeft)
        assertEquals(day("2026-09-10"), projection.runsOut)
        val twice = ledger("currency" to "USD", "topUps" to listOf("2026-08-01" to 20_000, "2026-08-06" to 10_000))
        val both = requireNotNull(TopUps.projection(twice, 150.0, usd, day("2026-08-11"), rates))
        assertEquals(15.0, both.dailyBurn, 1e-9)
        assertEquals(10L, both.daysLeft)
        val hkd = ledger("currency" to "HKD", "topUps" to listOf("2026-08-01" to 78_000))
        val converted = requireNotNull(TopUps.projection(hkd, 50.0, usd, day("2026-08-11"), rates))
        assertEquals(5.0, converted.dailyBurn, 1e-9)
    }

    @Test
    fun `a projection stays quiet without enough to measure`() {
        val usd = DisplayCurrency.USD
        val ledger = ledger("currency" to "USD", "topUps" to listOf("2026-08-01" to 20_000))
        assertNull(TopUps.projection(ledger, null, usd, day("2026-08-11"), rates))
        assertNull(TopUps.projection(ledger, 150.0, usd, day("2026-02-01"), rates))
        assertNull(TopUps.projection(plan(), 150.0, usd, day("2026-08-11"), rates))
        val untouched = requireNotNull(TopUps.projection(ledger, 200.0, usd, day("2026-08-11"), rates))
        assertEquals(TopUps.Projection(0.0, null, null), untouched)
        // 200 as a sum of floating-point grants. Taken for spending, it would run out after the last date there is.
        val noisy = requireNotNull(TopUps.projection(ledger, 199.99999999999997, usd, day("2026-08-02"), rates))
        assertEquals(untouched, noisy)
    }

    @Test
    fun `a run-out date is only told when it can be foreseen`() {
        val usd = DisplayCurrency.USD
        val ledger = ledger("currency" to "USD", "topUps" to listOf("2026-08-01" to 20_000))
        val slow = requireNotNull(TopUps.projection(ledger, 199.99, usd, day("2026-08-11"), rates))
        assertEquals(0.001, slow.dailyBurn, 1e-9)
        assertNull(slow.runsOut)
        val overdrawn = requireNotNull(TopUps.projection(ledger, -10.0, usd, day("2026-08-11"), rates))
        assertEquals(day("2026-08-11"), overdrawn.runsOut)
    }

    private fun read(vararg records: JsonObject): List<Subscription> = assertIs<ParseResult.Success<SubscriptionList>>(
        HubParser.parseSubscriptions(
            buildJsonObject {
                put("version", 1)
                put("subscriptions", buildJsonArray { records.forEach { add(it) } })
            }.toString(),
        ),
    ).value.subscriptions

    private fun plan(vararg overrides: Pair<String, Any?>): Subscription = read(record(*overrides)).single()

    private fun ledger(vararg overrides: Pair<String, Any?>): Subscription = read(topUpRecord(*overrides)).single()

    private fun record(vararg overrides: Pair<String, Any?>): JsonObject = json(
        mapOf(
            "id" to "sub_test",
            "provider" to "codex",
            "amountMinor" to 7_500,
            "currency" to "HKD",
            "interval" to "month",
            "intervalCount" to 1,
            "startDate" to "2026-02-01",
        ) + overrides,
    )

    private fun topUpRecord(vararg overrides: Pair<String, Any?>): JsonObject = json(
        mapOf(
            "id" to "top_test",
            "provider" to "openrouter",
            "kind" to "topup",
            "currency" to "HKD",
            "topUps" to listOf("2026-07-08" to 10_000),
        ) + overrides,
    )

    private fun json(fields: Map<String, Any?>): JsonObject = buildJsonObject {
        fields.forEach { (key, value) ->
            when (value) {
                null -> Unit

                is String -> put(key, value)

                is Number -> put(key, value)

                is Boolean -> put(key, value)

                is List<*> -> put(
                    key,
                    buildJsonArray {
                        value.filterIsInstance<Pair<*, *>>().forEach { (date, amount) ->
                            add(
                                buildJsonObject {
                                    put("date", JsonPrimitive(date as String))
                                    put("amountMinor", JsonPrimitive(amount as Number))
                                },
                            )
                        }
                    },
                )

                else -> error("unsupported $value")
            }
        }
    }

    private fun day(text: String): LocalDate = LocalDate.parse(text)
}
