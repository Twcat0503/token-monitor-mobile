package tokenmonitor.mobile.core.summary

import tokenmonitor.mobile.core.format.DisplayCurrency
import tokenmonitor.mobile.core.format.Money
import tokenmonitor.mobile.core.model.LimitWindow
import tokenmonitor.mobile.core.model.ProviderBalance
import tokenmonitor.mobile.core.model.ProviderLimit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Cases ported from upstream's `tests/shared/limitBalanceDisplay.test.js` at the pinned commit. */
class BalancesTest {
    @Test
    fun `the credits amount prefers the window, then the balance`() {
        assertEquals(12.5, Balances.creditsAmount(provider(amount = 9.0), credits(remaining = 12.5)))
        assertEquals(4.0, Balances.creditsAmount(provider(amount = 4.0), credits()))
        assertNull(Balances.creditsAmount(provider(), credits()))
        assertEquals(0.0, Balances.creditsAmount(provider(amount = 0.0), credits()))
    }

    @Test
    fun `the currency falls back through window, balance, then USD`() {
        assertEquals("CNY", Balances.currency(provider(currency = "USD"), credits(currency = "CNY")))
        assertEquals("CNY", Balances.currency(provider(currency = "cny"), credits()))
        assertEquals("USD", Balances.currency(provider(), credits()))
        assertEquals("USD", Balances.currency(provider(currency = "CNY"), credits(currency = "!!")))
    }

    @Test
    fun `a balance meter is derived from this month's spend only where the hub sends none`() {
        assertEquals(0.4, Balances.derivedShare(provider(amount = 4.0, monthSpend = 6.0), credits()))
        assertEquals(1.0, Balances.derivedShare(provider(amount = 4.0), credits()), "untouched reads full")
        assertEquals(0.0, Balances.derivedShare(provider(amount = 0.0, monthSpend = 6.0), credits()))
        assertEquals(0.0, Balances.derivedShare(provider(amount = -2.0), credits()), "overdrawn is empty")
        assertNull(Balances.derivedShare(provider(), credits()), "no amount, no meter")
        assertNull(Balances.derivedShare(provider(amount = 4.0), credits(showMeter = false)))
        assertNull(Balances.derivedShare(provider(amount = 4.0), credits().copy(usedPercent = 77.0)))
        assertNull(Balances.derivedShare(provider(amount = 4.0), credits().copy(metric = "spend")))
    }

    @Test
    fun `a spend window is the metric, or the label older hubs keep`() {
        assertTrue(Balances.isSpend(credits().copy(metric = "spend")))
        assertTrue(Balances.isSpend(credits().copy(metric = null, label = "Usage credits")))
        assertFalse(Balances.isSpend(credits().copy(metric = null, label = "Credits")))
        assertFalse(Balances.isSpend(credits().copy(metric = null, kind = "weekly", label = "Usage credits")))
        assertTrue(Balances.isMoney(credits()))
    }

    @Test
    fun `spends are listed in period order, skipping the ones not sent`() {
        val balance = ProviderBalance(1.0, "CNY", 1.2, null, 31.4, 151.4, null)
        assertEquals(
            listOf(
                Balances.SpendPeriod.Today to 1.2,
                Balances.SpendPeriod.Month to 31.4,
                Balances.SpendPeriod.AllTime to 151.4,
            ),
            Balances.spends(balance),
        )
        assertEquals(emptyList(), Balances.spends(null))
    }

    @Test
    fun `money keeps its own currency and points stay bare`() {
        assertEquals("$12.50", Money.format(12.5, "USD"))
        assertEquals("¥48.60", Money.format(48.6, "cny"))
        assertEquals("JP¥1500", Money.format(1500.0, "JPY"))
        assertEquals("680.00", Money.format(680.0, "CREDITS"))
        assertEquals("ZAR 12.00", Money.format(12.0, "ZAR"))
        assertEquals("$3.00", Money.format(3.0, "!!"))
        assertEquals("-$5.00", Money.format(-5.0, "USD"))
        assertEquals("HK$160.00", Money.formatMinor(16_000, DisplayCurrency.HKD))
    }

    private fun provider(amount: Double? = null, currency: String? = null, monthSpend: Double? = null) = ProviderLimit(
        provider = "deepseek",
        accountKey = null,
        planLabel = null,
        status = ProviderLimit.STATUS_OK,
        stale = false,
        updatedAt = null,
        windows = null,
        balance = ProviderBalance(amount, currency, null, null, monthSpend, null, null),
    )

    private fun credits(remaining: Double? = null, currency: String? = null, showMeter: Boolean? = null) = LimitWindow(
        kind = "billing",
        label = "Credits",
        metric = "credits",
        usedPercent = null,
        remainingPercent = null,
        used = null,
        limit = null,
        remaining = remaining,
        currency = currency,
        showMeter = showMeter,
        additional = null,
        resetsAt = null,
        windowMinutes = null,
    )
}
