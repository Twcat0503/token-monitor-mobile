package tokenmonitor.mobile.core.format

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.abs

/** How token counts are shortened (Settings → Display). */
enum class TokenUnits {
    /** Thousands, millions and billions: `12.3K`, `1.84M`, `2.1B`. */
    Western,

    /** Chinese ten-thousands and hundred-millions: `1.23萬`, `184萬`, `21億`. */
    Chinese,
}

/** Short number formats for figures: token counts and plain amounts. */
object Compact {
    /** Token counts at three significant digits: `999`, `12.3K`, `1.84M`, `2.1B`, or `184萬` in [TokenUnits.Chinese]. */
    fun tokens(count: Long, units: TokenUnits = TokenUnits.Western): String {
        val magnitude = abs(count)
        val (divisor, suffix) = unit(magnitude, units) ?: return count.toString()
        // Never round inside the whole part: 4,123萬 stays 4123萬 instead of 4120萬.
        val wholeDigits = (magnitude / divisor).toString().length
        val scaled = BigDecimal.valueOf(count)
            .divide(BigDecimal.valueOf(divisor), MathContext(maxOf(SIGNIFICANT, wholeDigits), RoundingMode.HALF_UP))
        return scaled.stripTrailingZeros().toPlainString() + suffix
    }

    /** The divisor and suffix for [magnitude], or null when it is shown in full. */
    private fun unit(magnitude: Long, units: TokenUnits): Pair<Long, String>? = when (units) {
        TokenUnits.Western -> when {
            magnitude >= BILLION -> BILLION to "B"
            magnitude >= MILLION -> MILLION to "M"
            magnitude >= THOUSAND -> THOUSAND to "K"
            else -> null
        }

        TokenUnits.Chinese -> when {
            magnitude >= YI -> YI to "億"
            magnitude >= WAN -> WAN to "萬"
            else -> null
        }
    }

    /** At most two decimals, trailing zeros dropped: `12.5`, `1380`, `0.82`. */
    fun decimal(value: Double): String =
        BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()

    /**
     * Amounts at two significant digits, for a figure with no room for the full amount: `5.8K`, `123K`, `130`,
     * `0.42`, or `5.8千` and `1.2萬` in [TokenUnits.Chinese]. The whole part is never rounded, a value that rounds up
     * to the next unit takes it (`1K`, not `1000`), and without a unit at most [fractionDigits] decimals remain.
     */
    fun shortAmount(value: Double, fractionDigits: Int, units: TokenUnits = TokenUnits.Western): String {
        val exact = BigDecimal.valueOf(value)
        val steps = AMOUNT_STEPS.getValue(units)
        var index = steps.indexOfLast { exact.abs() >= BigDecimal.ONE.movePointRight(it.first) }.coerceAtLeast(0)
        while (true) {
            val (exponent, suffix) = steps[index]
            val rounded = roundShort(exact.movePointLeft(exponent), if (suffix.isEmpty()) fractionDigits else null)
            val next = steps.getOrNull(index + 1)
            if (next == null || rounded.abs().movePointRight(exponent) < BigDecimal.ONE.movePointRight(next.first)) {
                return rounded.stripTrailingZeros().toPlainString() + suffix
            }
            index++
        }
    }

    private fun roundShort(value: BigDecimal, maxScale: Int?): BigDecimal {
        val whole = value.abs().setScale(0, RoundingMode.DOWN)
        val wholeDigits = if (whole.signum() == 0) 0 else whole.precision()
        val rounded = value.round(MathContext(maxOf(SHORT_SIGNIFICANT, wholeDigits), RoundingMode.HALF_UP))
        return maxScale?.takeIf { rounded.scale() > it }?.let { rounded.setScale(it, RoundingMode.HALF_UP) } ?: rounded
    }

    /** Powers of ten and their suffixes, smallest first; 千 joins 萬 and 億 because money runs shorter than tokens. */
    private val AMOUNT_STEPS = mapOf(
        TokenUnits.Western to listOf(0 to "", 3 to "K", 6 to "M", 9 to "B"),
        TokenUnits.Chinese to listOf(0 to "", 3 to "千", 4 to "萬", 8 to "億"),
    )

    private const val THOUSAND = 1_000L
    private const val MILLION = 1_000_000L
    private const val BILLION = 1_000_000_000L
    private const val WAN = 10_000L
    private const val YI = 100_000_000L
    private const val SIGNIFICANT = 3
    private const val SHORT_SIGNIFICANT = 2
}
