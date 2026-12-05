package tokenmonitor.mobile.widget

import android.content.Context
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.surface.SurfaceReading
import tokenmonitor.mobile.core.surface.WindowKey
import tokenmonitor.mobile.core.surface.WindowReading
import tokenmonitor.mobile.ui.common.UNKNOWN
import tokenmonitor.mobile.ui.common.clockText
import tokenmonitor.mobile.ui.common.percentText
import tokenmonitor.mobile.ui.common.providerName
import tokenmonitor.mobile.ui.common.windowName
import java.time.Instant

/** Where a tap on a widget leads. */
internal enum class WidgetTap { OpenOverview, OpenLimits, OpenApp, PickWindow }

/**
 * Every string and share the single-window widget draws, resolved before composition so the Glance layer only
 * lays things out. [description] is what TalkBack reads for the whole widget. Texts with a short form
 * ([Window.resetShort]) give the layout something to fall back on when the full one does not fit.
 */
internal sealed interface SingleWindowView {
    val description: String
    val tap: WidgetTap

    data class Message(
        val title: String,
        val body: String,
        override val description: String,
        override val tap: WidgetTap,
    ) : SingleWindowView

    data class Window(
        val identity: String,
        val plan: String?,
        val figure: String,
        val leftLabel: String?,
        val remaining: Double?,
        val timeLeft: Double?,
        val critical: Boolean,
        val resetLine: String,
        val resetShort: String,
        /** "as of" the fetch time, or the sample mark; null in picker previews, where any time would freeze. */
        val stamp: String?,
        val stale: Boolean,
        val sample: Boolean,
        override val description: String,
        override val tap: WidgetTap,
    ) : SingleWindowView
}

internal object SingleWindowViews {
    fun of(
        context: Context,
        data: WidgetData,
        choice: WindowKey?,
        now: Instant,
        preview: Boolean = false,
    ): SingleWindowView = when (data) {
        WidgetData.NotConnected -> message(
            context,
            R.string.widget_connect_title,
            R.string.widget_connect_body,
            WidgetTap.OpenApp,
        )

        WidgetData.NoSnapshot -> message(
            context,
            R.string.widget_no_data_title,
            R.string.widget_no_data_body,
            WidgetTap.OpenApp,
        )

        is WidgetData.Loaded -> when (val reading = SurfaceReading.window(data.snapshot, choice, now)) {
            WindowReading.NoLimits -> message(
                context,
                R.string.overview_no_limits_title,
                R.string.overview_no_limits_body,
                WidgetTap.OpenLimits,
            )

            WindowReading.ChosenGone -> message(
                context,
                R.string.widget_window_gone_title,
                R.string.widget_window_gone_body,
                WidgetTap.PickWindow,
            )

            is WindowReading.Shown -> window(context, data, reading, now, preview)
        }
    }

    private fun message(context: Context, title: Int, body: Int, tap: WidgetTap): SingleWindowView.Message {
        val titleText = context.getString(title)
        val bodyText = context.getString(body)
        return SingleWindowView.Message(titleText, bodyText, "$titleText. $bodyText", tap)
    }

    private fun window(
        context: Context,
        data: WidgetData.Loaded,
        reading: WindowReading.Shown,
        now: Instant,
        preview: Boolean,
    ): SingleWindowView.Window {
        val row = reading.row
        val provider = providerName(context.resources, row.provider.provider)
        val window = windowName(context.resources, row.window)
        val remaining = row.remainingShare.takeUnless { reading.resetPassed }
        val resetsAt = row.window.resetsAt
        val resetClock = resetsAt?.let { clockText(context, it, now) }
        val stale = !data.sample && SurfaceReading.isStale(data.snapshot, data.fetchedAt, now)
        val critical = row.isCritical && !reading.resetPassed
        val fetchedClock = clockText(context, data.fetchedAt, now)
        val resetLine = resetLine(context, resetClock, reading.resetPassed)
        val headline = when {
            reading.resetPassed -> context.getString(R.string.widget_reset_passed_spoken, provider, window, resetClock)

            remaining == null -> context.getString(R.string.widget_share_unknown_spoken, provider, window, resetLine)

            else -> context.getString(
                R.string.overview_board_description,
                provider,
                window,
                percentText(remaining),
                resetLine,
            )
        }
        return SingleWindowView.Window(
            identity = "$provider · $window",
            plan = row.provider.planLabel?.trim()?.takeIf { it.isNotEmpty() },
            figure = remaining?.let(::percentText) ?: UNKNOWN,
            leftLabel = context.getString(R.string.overview_left).takeIf { remaining != null },
            remaining = remaining,
            timeLeft = row.elapsedShare?.let { 1 - it }.takeUnless { reading.resetPassed },
            critical = critical,
            resetLine = resetLine,
            resetShort = resetShort(context, resetClock, reading.resetPassed),
            stamp = when {
                preview -> null
                data.sample -> context.getString(R.string.widget_sample)
                else -> context.getString(R.string.widget_as_of, fetchedClock)
            },
            stale = stale,
            sample = data.sample,
            description = describe(context, headline, data.sample, fetchedClock, critical, stale),
            tap = WidgetTap.OpenLimits,
        )
    }

    private fun resetLine(context: Context, clock: String?, passed: Boolean): String = when {
        clock == null -> context.getString(R.string.overview_no_reset)
        passed -> context.getString(R.string.widget_reset_passed, clock)
        else -> context.getString(R.string.overview_resets_at, clock)
    }

    /** What is left of [resetLine] where it does not fit: never the bare clock for a reset already behind. */
    private fun resetShort(context: Context, clock: String?, passed: Boolean): String = when {
        clock == null -> context.getString(R.string.widget_no_reset_short)
        passed -> context.getString(R.string.widget_reset_passed_short, clock)
        else -> clock
    }

    /** One sentence per fact, in reading order, so TalkBack reads the widget as the screen shows it. */
    private fun describe(
        context: Context,
        headline: String,
        sample: Boolean,
        fetchedClock: String,
        critical: Boolean,
        stale: Boolean,
    ): String = listOfNotNull(
        headline,
        context.getString(R.string.widget_critical_spoken).takeIf { critical },
        if (sample) {
            context.getString(R.string.widget_sample_spoken)
        } else {
            context.getString(R.string.status_showing_from, fetchedClock)
        },
        context.getString(R.string.widget_stale_spoken).takeIf { stale },
    ).joinToString(" ")
}
