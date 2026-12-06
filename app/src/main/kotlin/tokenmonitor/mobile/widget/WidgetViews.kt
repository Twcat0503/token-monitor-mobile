package tokenmonitor.mobile.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.glance.action.Action
import androidx.glance.appwidget.action.actionStartActivity
import tokenmonitor.mobile.MainActivity
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.surface.SurfaceReading
import tokenmonitor.mobile.ui.Tab
import tokenmonitor.mobile.ui.common.UNKNOWN
import tokenmonitor.mobile.ui.common.clockText
import java.time.Instant

/** A state without figures: what it says, what TalkBack reads, and where a tap leads. */
internal data class WidgetMessageView(val title: String, val body: String, val description: String, val tap: WidgetTap)

internal object WidgetMessages {
    fun notConnected(context: Context) =
        of(context, R.string.widget_connect_title, R.string.widget_connect_body, WidgetTap.OpenApp)

    fun noSnapshot(context: Context) =
        of(context, R.string.widget_no_data_title, R.string.widget_no_data_body, WidgetTap.OpenApp)

    fun noLimits(context: Context) =
        of(context, R.string.overview_no_limits_title, R.string.overview_no_limits_body, WidgetTap.OpenLimits)

    fun of(context: Context, title: Int, body: Int, tap: WidgetTap): WidgetMessageView {
        val titleText = context.getString(title)
        val bodyText = context.getString(body)
        return WidgetMessageView(titleText, bodyText, "$titleText. $bodyText", tap)
    }
}

/**
 * The "as of" stamp, the failed-refresh line or the sample mark, with what TalkBack says about it. [stamp] is null
 * in picker previews, where any time would stay frozen; [short] is what is left of it where it does not fit.
 * [amber]: the data is older than the hub's threshold or the last refresh failed, the two cases DESIGN.md gives
 * the stale amber.
 */
internal data class Freshness(
    val stamp: String?,
    val short: String?,
    val amber: Boolean,
    val failed: Boolean,
    val sample: Boolean,
    val spoken: String,
) {
    companion object {
        fun of(context: Context, data: WidgetData.Loaded, now: Instant, preview: Boolean): Freshness {
            val stale = !data.sample && SurfaceReading.isStale(data.snapshot, data.fetchedAt, now)
            val failed = !data.sample && data.failedAt != null
            val clock = clockText(context, data.fetchedAt, now)
            val stamp = when {
                preview -> null
                data.sample -> context.getString(R.string.widget_sample)
                failed -> context.getString(R.string.widget_refresh_failed, clock)
                else -> context.getString(R.string.widget_as_of, clock)
            }
            val short = when {
                stamp == null -> null
                data.sample -> stamp
                failed -> context.getString(R.string.widget_refresh_failed_short)
                else -> clock
            }
            val spoken = listOfNotNull(
                context.getString(R.string.widget_refresh_failed_spoken).takeIf { failed },
                if (data.sample) {
                    context.getString(R.string.widget_sample_spoken)
                } else {
                    context.getString(R.string.status_showing_from, clock)
                },
                context.getString(R.string.widget_stale_spoken).takeIf { stale },
            ).joinToString(" ")
            return Freshness(stamp, short, stale || failed, failed, data.sample, spoken)
        }
    }
}

/** What TalkBack says for a figure: "Unknown" for the placeholder, the figure itself otherwise. */
internal fun spokenFigure(context: Context, figure: String): String =
    if (figure == UNKNOWN) context.getString(R.string.value_unknown) else figure

internal fun tapAction(
    context: Context,
    tap: WidgetTap,
    appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID,
): Action = when (tap) {
    WidgetTap.OpenOverview -> actionStartActivity(MainActivity.intent(context, Tab.Overview))
    WidgetTap.OpenLimits -> actionStartActivity(MainActivity.intent(context, Tab.Limits))
    WidgetTap.OpenApp -> actionStartActivity(MainActivity.intent(context, tab = null))
    WidgetTap.PickWindow -> actionStartActivity(SingleWindowConfigActivity.intent(context, appWidgetId))
}
