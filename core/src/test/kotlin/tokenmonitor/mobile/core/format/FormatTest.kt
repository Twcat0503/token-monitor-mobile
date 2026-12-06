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
    fun `short amounts keep two significant digits and move up a unit when rounding reaches it`() {
        assertEquals(
            listOf("0", "0.42", "0", "5.7", "12", "130", "1K", "5.8K", "10K", "123K", "1M", "1.4M", "2.1B", "-5.8K"),
            listOf(
                0.0, 0.42, 0.004, 5.67, 12.34, 129.78, 999.99, 5_759.2, 9_960.0, 123_456.0, 999_999.0,
                1_380_000.0, 2_100_000_000.0, -5_759.2,
            ).map { Compact.shortAmount(it, fractionDigits = 2) },
        )
    }

    @Test
    fun `short amounts in chinese units add 千 below 萬`() {
        assertEquals(
            listOf("130", "5.8千", "1萬", "1.2萬", "10萬", "1235萬", "1億"),
            listOf(129.78, 5_759.2, 9_999.0, 12_345.0, 99_960.0, 12_345_678.0, 99_999_999.0)
                .map { Compact.shortAmount(it, fractionDigits = 2, units = TokenUnits.Chinese) },
        )
    }

    @Test
    fun `short currency amounts use the currency's symbol, rate and decimals`() {
        assertEquals("NT$5.8K", DisplayCurrency.TWD.formatShort(182.83))
        assertEquals("NT$5.8千", DisplayCurrency.TWD.formatShort(182.83, units = TokenUnits.Chinese))
        assertEquals("JP¥651", DisplayCurrency.JPY.formatShort(4.12))
        assertEquals("$4.1", DisplayCurrency.USD.formatShort(4.12))
        assertEquals("NT$6.5K", DisplayCurrency.TWD.formatShort(200.0, override = 32.5))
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
