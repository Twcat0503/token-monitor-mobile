package tokenmonitor.mobile.ui.common

import android.content.res.Resources
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalResources
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.format.Compact
import tokenmonitor.mobile.core.live.LiveFigure
import tokenmonitor.mobile.core.live.TokenRate
import tokenmonitor.mobile.data.DisplaySettings
import tokenmonitor.mobile.data.LiveIcon
import java.text.NumberFormat
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/** A speed below this keeps one decimal. */
private const val SLOW = 10.0

/** "52 tok/s", one decimal below ten so a slow model does not read as a round figure; unknown as a dash. */
@Composable
fun speedText(speed: Double?): String = speed?.let { speedText(LocalResources.current, it) } ?: UNKNOWN

private fun speedText(resources: Resources, speed: Double): String {
    val locale = resources.configuration.locales[0]
    val figure = if (speed < SLOW) {
        NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = 1 }.format(speed)
    } else {
        NumberFormat.getIntegerInstance(locale).format(speed.roundToInt())
    }
    return resources.getString(R.string.trends_speed_value, figure)
}

/** What live mode calls this figure. */
@get:StringRes
val LiveFigure.title: Int
    get() = when (this) {
        LiveFigure.QuotaLeft -> R.string.live_figure_quota
        LiveFigure.OutputSpeed -> R.string.trends_speed
        LiveFigure.TokenBurn -> R.string.live_figure_burn
    }

/** The picture of this mark. */
@get:DrawableRes
val LiveIcon.drawable: Int
    get() = when (this) {
        LiveIcon.Clock -> R.drawable.ic_schedule
        LiveIcon.Live -> R.drawable.ic_live_filled
        LiveIcon.Bolt -> R.drawable.ic_bolt_filled
        LiveIcon.Gauge -> R.drawable.ic_speed_filled
        LiveIcon.Meters -> R.drawable.ic_meters
    }

@get:StringRes
val LiveIcon.title: Int
    get() = when (this) {
        LiveIcon.Clock -> R.string.live_icon_clock
        LiveIcon.Live -> R.string.live_icon_live
        LiveIcon.Bolt -> R.string.live_icon_bolt
        LiveIcon.Gauge -> R.string.live_icon_gauge
        LiveIcon.Meters -> R.string.live_icon_meters
    }

/** The part of a token rate that live mode puts first; null when it shows quota or there is no reading. */
fun TokenRate.liveText(
    resources: Resources,
    display: DisplaySettings,
    figure: LiveFigure = display.liveFigure,
): String? = when (figure) {
    LiveFigure.QuotaLeft -> null

    LiveFigure.OutputSpeed -> outputPerSecond?.let { speedText(resources, it) }

    LiveFigure.TokenBurn -> tokensPerMinute?.roundToLong()?.let { Compact.tokens(it, display.units) }
        ?.let { resources.getString(R.string.live_burn_value, it) }
}

/** [liveText] at two digits, for the few characters of a status bar chip. */
fun TokenRate.chipText(
    resources: Resources,
    display: DisplaySettings,
    figure: LiveFigure = display.liveFigure,
): String? = when (figure) {
    LiveFigure.QuotaLeft -> null

    LiveFigure.OutputSpeed -> outputPerSecond?.let { Compact.shortAmount(it, 1, display.units) }
        ?.let { resources.getString(R.string.live_chip_speed, it) }

    LiveFigure.TokenBurn -> tokensPerMinute?.let { Compact.shortAmount(it, 0, display.units) }
        ?.let { resources.getString(R.string.live_chip_burn, it) }
}
