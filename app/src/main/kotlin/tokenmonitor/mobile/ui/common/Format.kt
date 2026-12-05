package tokenmonitor.mobile.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.format.Compact
import tokenmonitor.mobile.core.format.DisplayCurrency
import tokenmonitor.mobile.core.model.LimitWindow
import tokenmonitor.mobile.data.DisplaySettings
import java.util.Locale
import kotlin.math.roundToInt

private const val PERCENT = 100

/** Shown for a value the hub did not send, so an absent value never reads as zero. */
const val UNKNOWN = "—"

/** What TalkBack says for [text] when it is the [UNKNOWN] placeholder; null for a real value. */
@Composable
fun unknownSpoken(text: String): String? = if (text == UNKNOWN) stringResource(R.string.value_unknown) else null

/** Replaces the spoken text instead of adding a description, so merged rows still read in order. */
fun Modifier.spokenAs(spoken: String?): Modifier =
    if (spoken == null) this else clearAndSetSemantics { text = AnnotatedString(spoken) }

fun percentText(share: Double): String = "${(share * PERCENT).roundToInt()}%"

fun tokensText(count: Long?): String = count?.let(Compact::tokens) ?: UNKNOWN

fun moneyText(usd: Double?, display: DisplaySettings): String =
    usd?.let { display.currency.format(it, display.rateOverride) } ?: UNKNOWN

/** Absolute window amounts: USD converts like costs, anything else (points, other money) keeps its unit. */
fun amountText(amount: Double, currency: String?, display: DisplaySettings): String = when {
    currency.equals("USD", ignoreCase = true) -> display.currency.format(amount, display.rateOverride)
    currency.isNullOrBlank() -> Compact.decimal(amount)
    else -> "${Compact.decimal(amount)} $currency"
}

/** Provider ids are lowercase slugs (`claude`, `codex`); show them capitalized. */
@Composable
fun providerName(id: String?): String =
    id?.trim()?.takeIf { it.isNotEmpty() }?.replaceFirstChar { it.titlecase(Locale.ROOT) }
        ?: stringResource(R.string.value_unknown)

@Composable
fun windowName(window: LimitWindow): String {
    val label = window.label?.trim()?.takeIf { it.isNotEmpty() }
    return when (window.kind) {
        "session" -> stringResource(R.string.window_session)
        "daily" -> stringResource(R.string.window_daily)
        "weekly" -> stringResource(R.string.window_weekly)
        "billing" -> label ?: stringResource(R.string.window_billing)
        else -> label ?: stringResource(R.string.window_other)
    }
}

@Composable
fun rateText(currency: DisplayCurrency, rate: Double): String =
    stringResource(R.string.settings_rate_value, Compact.decimal(rate), currency.name)
