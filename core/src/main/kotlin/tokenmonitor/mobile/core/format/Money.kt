package tokenmonitor.mobile.core.format

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs

/**
 * Money in its own currency, never converted (docs/research/hub-api.md, "Credits, balances and spend"): the display
 * table's symbol and digits for a currency it knows (`HK$160.00`, `¥48.60`), the code otherwise (`ZAR 12.00`), and
 * provider points (`CREDITS`) bare, since the window's label already names the unit.
 */
object Money {
    const val POINTS = "CREDITS"
    private const val DEFAULT = "USD"
    private const val DIGITS = 2
    private val CODE = Regex("[A-Z]{3,8}")

    /** An uppercase code of 3–8 letters, or null for anything else. */
    fun code(currency: String?): String? = currency?.trim()?.uppercase()?.takeIf { CODE.matches(it) }

    /** The display currency [currency] names, or null when the table does not know it (points included). */
    fun known(currency: String?): DisplayCurrency? = code(currency)?.let { code ->
        DisplayCurrency.entries.firstOrNull { it.name == code }
    }

    /** [amount] in [currency]; an unreadable code reads as USD, as upstream's balance display does. */
    fun format(amount: Double, currency: String?): String {
        val code = code(currency) ?: DEFAULT
        val known = known(code)
        val sign = if (amount < 0) "-" else ""
        return when {
            code == POINTS -> sign + scaled(abs(amount), DIGITS)
            known != null -> sign + known.symbol + scaled(abs(amount), known.fractionDigits)
            else -> "$sign$code ${scaled(abs(amount), DIGITS)}"
        }
    }

    /** Hundredths of [currency], as subscriptions store their amounts. */
    fun formatMinor(amountMinor: Long, currency: DisplayCurrency): String =
        format(BigDecimal.valueOf(amountMinor, DIGITS).toDouble(), currency.name)

    private fun scaled(value: Double, digits: Int): String =
        BigDecimal.valueOf(value).setScale(digits, RoundingMode.HALF_UP).toPlainString()
}
