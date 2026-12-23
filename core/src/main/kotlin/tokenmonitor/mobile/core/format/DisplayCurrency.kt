package tokenmonitor.mobile.core.format

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Display currencies for the hub's USD cost estimates. The list, symbols, fraction digits and built-in rates
 * come from upstream Token Monitor's `src/shared/currency.js` (MIT, commit 2eef652). Upstream also fetches a
 * daily rate; this app does not, because it asks nobody but the hub for figures, so a manual rate replaces it.
 */
@Suppress("MagicNumber") // The constructor arguments are the upstream table itself; names would add nothing.
enum class DisplayCurrency(val symbol: String, val builtInRate: Double, val fractionDigits: Int) {
    USD("$", 1.0, 2),
    AUD("A$", 1.44, 2),
    BRL("R$", 5.51, 2),
    CAD("CA$", 1.41, 2),
    CHF("CHF ", 0.82, 2),
    CNY("¥", 6.8, 2),
    EUR("€", 0.89, 2),
    GBP("£", 0.74, 2),
    HKD("HK$", 7.8, 2),
    INR("₹", 93.62, 2),
    JPY("JP¥", 158.0, 0),
    KRW("₩", 1380.0, 0),
    SGD("S$", 1.28, 2),
    TWD("NT$", 31.5, 2),
    ;

    /** The rate in use: a positive, finite manual override wins over the built-in rate. */
    fun rate(override: Double?): Double = override?.takeIf { it.isFinite() && it > 0 } ?: builtInRate

    /** Formats a USD amount in this currency, for example `NT$129.78` or `JP¥651`. */
    fun format(usd: Double, override: Double? = null): String {
        val amount = BigDecimal.valueOf(usd * rate(override)).setScale(fractionDigits, RoundingMode.HALF_UP)
        return symbol + amount.toPlainString()
    }

    /** [format] for a figure with no room for it: `NT$5.8K`, or `NT$5.8千` in [TokenUnits.Chinese]. */
    fun formatShort(usd: Double, override: Double? = null, units: TokenUnits = TokenUnits.Western): String =
        symbol + Compact.shortAmount(usd * rate(override), fractionDigits, units)

    companion object {
        fun fromCode(code: String?): DisplayCurrency =
            entries.firstOrNull { it.name == code?.trim()?.uppercase() } ?: USD
    }
}
