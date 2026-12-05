package tokenmonitor.mobile.core.format

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.abs

/** Short number formats for figures: token counts and plain amounts. */
object Compact {
    /** Token counts at three significant digits: `999`, `12.3K`, `1.84M`, `2.1B`. */
    fun tokens(count: Long): String {
        val magnitude = abs(count)
        val (divisor, suffix) = when {
            magnitude >= BILLION -> BILLION to "B"
            magnitude >= MILLION -> MILLION to "M"
            magnitude >= THOUSAND -> THOUSAND to "K"
            else -> return count.toString()
        }
        val scaled = BigDecimal.valueOf(count)
            .divide(BigDecimal.valueOf(divisor), MathContext(SIGNIFICANT, RoundingMode.HALF_UP))
        return scaled.stripTrailingZeros().toPlainString() + suffix
    }

    /** At most two decimals, trailing zeros dropped: `12.5`, `1380`, `0.82`. */
    fun decimal(value: Double): String =
        BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()

    private const val THOUSAND = 1_000L
    private const val MILLION = 1_000_000L
    private const val BILLION = 1_000_000_000L
    private const val SIGNIFICANT = 3
}
