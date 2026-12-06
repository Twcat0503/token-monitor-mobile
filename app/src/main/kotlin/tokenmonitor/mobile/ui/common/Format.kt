package tokenmonitor.mobile.ui.common

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.format.Compact
import tokenmonitor.mobile.core.format.DisplayCurrency
import tokenmonitor.mobile.core.format.TokenUnits
import tokenmonitor.mobile.core.model.LimitWindow
import tokenmonitor.mobile.core.summary.WindowLabels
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

fun tokensText(count: Long?, units: TokenUnits = TokenUnits.Western): String =
    count?.let { Compact.tokens(it, units) } ?: UNKNOWN

/** [short]: for a figure with no room for the full amount (`NT$5.8K`), in the token units the user chose. */
fun moneyText(usd: Double?, display: DisplaySettings, short: Boolean = false): String = usd?.let {
    if (short) {
        display.currency.formatShort(it, display.rateOverride, display.units)
    } else {
        display.currency.format(it, display.rateOverride)
    }
} ?: UNKNOWN

/** Absolute window amounts: USD converts like costs, anything else (points, other money) keeps its unit. */
fun amountText(amount: Double, currency: String?, display: DisplaySettings): String = when {
    currency.equals("USD", ignoreCase = true) -> display.currency.format(amount, display.rateOverride)
    currency.isNullOrBlank() -> Compact.decimal(amount)
    else -> "${Compact.decimal(amount)} $currency"
}

@Composable
fun providerName(id: String?): String = providerName(LocalResources.current, id)

/** Provider ids are lowercase slugs (`claude`, `codex`); show them capitalized. */
fun providerName(resources: Resources, id: String?): String =
    id?.trim()?.takeIf { it.isNotEmpty() }?.replaceFirstChar { it.titlecase(Locale.ROOT) }
        ?: resources.getString(R.string.value_unknown)

@Composable
fun windowName(window: LimitWindow): String = windowName(LocalResources.current, window)

/** The hub's own label when it names the window ("Gemini 5-hour"), otherwise the kind in the user's language. */
fun windowName(resources: Resources, window: LimitWindow): String = WindowLabels.explicit(window)
    ?: when (window.kind) {
        "session" -> resources.getString(R.string.window_session)
        "daily" -> resources.getString(R.string.window_daily)
        "weekly" -> resources.getString(R.string.window_weekly)
        "billing" -> resources.getString(R.string.window_billing)
        else -> resources.getString(R.string.window_other)
    }

@Composable
fun rateText(currency: DisplayCurrency, rate: Double): String =
    stringResource(R.string.settings_rate_value, Compact.decimal(rate), currency.name)
