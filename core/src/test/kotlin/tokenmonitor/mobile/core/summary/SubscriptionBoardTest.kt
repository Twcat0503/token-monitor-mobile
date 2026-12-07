package tokenmonitor.mobile.core.summary

import tokenmonitor.mobile.core.format.DisplayCurrency
import tokenmonitor.mobile.core.model.ProviderLimit
import tokenmonitor.mobile.core.model.Subscription
import tokenmonitor.mobile.core.model.SubscriptionBinding
import tokenmonitor.mobile.core.sample.SampleSnapshot
import tokenmonitor.mobile.core.sample.SampleSubscriptions
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SubscriptionBoardTest {
    private val now = Instant.parse("2026-12-07T10:00:00Z")
    private val today = now.atZone(ZoneOffset.UTC).toLocalDate()
    private val snapshot = SampleSnapshot.create(now)
    private val providers = snapshot.limits?.providers.orEmpty()
    private val records = SampleSubscriptions.create(today).subscriptions

    @Test
    fun `records sit under their accounts, the unreported provider at the end, totals in Limits order`() {
        val board = board(records)
        val claude = providers.first { it.planLabel == "Max" }

        assertEquals(listOf("sample-claude-max"), board.under(claude).map { it.id })
        assertEquals(listOf("sample-cursor"), board.unbound.map { it.id })
        assertEquals(listOf("claude", "codex", "deepseek", "cursor"), board.totals.map { it.provider })
        val claudeTotal = board.totals.first()
        assertEquals(2, claudeTotal.count, "the plan that ends in 12 days is still active")
        assertEquals(120.0, claudeTotal.monthlyUsd, 1e-9)
        val usage = assertNotNull(claudeTotal.usageUsd, "the sample's claude tool ran this month")
        assertEquals(usage / 120.0, assertNotNull(claudeTotal.multiple), 1e-9)
        assertNull(board.totals.last().usageUsd, "no cursor tool in the sample")
        assertEquals(board.totals.sumOf { it.monthlyUsd }, board.monthlyUsd, 1e-9)
    }

    @Test
    fun `a hidden account takes its records out of sight and out of the totals`() {
        val work = providers.first { it.planLabel == "Pro" }
        val board = board(records) { it === work }

        assertTrue(board.placed.none { it.record.id == "sample-claude-pro" })
        assertEquals(100.0, board.totals.first { it.provider == "claude" }.monthlyUsd, 1e-9)
    }

    @Test
    fun `a provider that is not set up carries no records, and ended plans leave the totals but stay listed`() {
        val ended = record("gemini", start = today.minusMonths(3), end = today.minusDays(1))
        val board = board(listOf(ended))

        assertEquals(listOf(ended), board.unbound, "gemini is in the sample only as not set up")
        assertTrue(board.totals.isEmpty())
        assertEquals(0.0, board.monthlyUsd)
    }

    private fun board(list: List<Subscription>, hidden: (ProviderLimit) -> Boolean = { false }) =
        SubscriptionBoard.build(list, providers, hidden, snapshot.periods?.month, today, CurrencyRates())

    private fun record(provider: String, start: LocalDate, end: LocalDate?) = Subscription(
        id = "sub-$provider",
        provider = provider,
        kind = Subscription.Kind.Subscription,
        binding = SubscriptionBinding(null, null, null),
        planName = null,
        amountMinor = 2_000,
        currency = DisplayCurrency.USD,
        interval = Subscription.Interval.Month,
        intervalCount = 1,
        startDate = start,
        topUps = emptyList(),
        autoRenew = true,
        nextRenewalOverride = null,
        endDate = end,
    )
}
