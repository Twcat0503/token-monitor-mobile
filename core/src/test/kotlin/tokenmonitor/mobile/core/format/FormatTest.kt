package tokenmonitor.mobile.core.format

import kotlin.test.Test
import kotlin.test.assertEquals

class FormatTest {
    @Test
    fun `token counts keep three significant digits`() {
        assertEquals(
            listOf("0", "999", "1K", "12.3K", "1.84M", "612M", "2.1B", "-1.5K"),
            listOf(0L, 999L, 1_000L, 12_345L, 1_842_000L, 612_400_000L, 2_100_000_000L, -1_500L).map(Compact::tokens),
        )
    }

    @Test
    fun `chinese units use 萬 and 億 without rounding the whole part`() {
        assertEquals(
            listOf("9999", "1.23萬", "184萬", "4123萬", "6.12億", "21億", "-1.5萬"),
            listOf(9_999L, 12_345L, 1_842_000L, 41_230_000L, 612_400_000L, 2_100_000_000L, -15_000L)
                .map { Compact.tokens(it, TokenUnits.Chinese) },
        )
    }

    @Test
    fun `plain amounts keep at most two decimals`() {
        assertEquals(
            listOf("12.5", "1380", "0.82", "0.13", "0"),
            listOf(12.5, 1380.0, 0.82, 0.125, 0.0).map(Compact::decimal),
        )
    }

    @Test
    fun `currencies use upstream symbols, rates and fraction digits`() {
        assertEquals("$4.12", DisplayCurrency.USD.format(4.12))
        assertEquals("NT$129.78", DisplayCurrency.TWD.format(4.12))
        assertEquals("JP¥651", DisplayCurrency.JPY.format(4.12))
        assertEquals("CHF 3.38", DisplayCurrency.CHF.format(4.12))
    }

    @Test
    fun `a valid manual rate replaces the built-in rate`() {
        assertEquals("NT$130.00", DisplayCurrency.TWD.format(4.0, override = 32.5))
        assertEquals("NT$126.00", DisplayCurrency.TWD.format(4.0, override = 0.0))
        assertEquals("NT$126.00", DisplayCurrency.TWD.format(4.0, override = Double.NaN))
    }

    @Test
    fun `unknown currency codes fall back to USD`() {
        assertEquals(DisplayCurrency.TWD, DisplayCurrency.fromCode(" twd "))
        assertEquals(DisplayCurrency.USD, DisplayCurrency.fromCode("XYZ"))
        assertEquals(DisplayCurrency.USD, DisplayCurrency.fromCode(null))
    }
}
