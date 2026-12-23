package tokenmonitor.mobile.widget

import android.content.Context
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.summary.AccountLabels
import tokenmonitor.mobile.core.surface.SurfaceReading
import tokenmonitor.mobile.core.surface.WindowKey
import tokenmonitor.mobile.core.surface.WindowReading
import tokenmonitor.mobile.ui.common.UNKNOWN
import tokenmonitor.mobile.ui.common.boardDescription
import tokenmonitor.mobile.ui.common.clockText
import tokenmonitor.mobile.ui.common.percentText
import tokenmonitor.mobile.ui.common.providerName
import tokenmonitor.mobile.ui.common.shareLabel
import tokenmonitor.mobile.ui.common.shown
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
        /** The freshness stamp ([Freshness.stamp]); null in picker previews, where any time would freeze. */
        val stamp: String?,
        /** What is left of [stamp] where it does not fit. */
        val stampShort: String?,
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

        is WidgetData.Loaded -> when (val reading = reading(data, choice, now)) {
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

    private fun reading(data: WidgetData.Loaded, choice: WindowKey?, now: Instant) =
        SurfaceReading.window(data.snapshot, choice, now, data.display.view)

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
        val display = data.display
        val prefs = display.view
        val providers = data.snapshot.limits?.providers.orEmpty()
        val provider = providerName(context.resources, row.provider.provider)
        val window = windowName(context.resources, row.window.kind, row.window.label)
        val remaining = row.remainingShare.takeUnless { reading.resetPassed }
        val resetsAt = row.window.resetsAt
        val resetClock = resetsAt?.let { clockText(context, it, now) }
        val freshness = Freshness.of(context, data, now, preview)
        val critical = row.isCritical && !reading.resetPassed
        val resetLine = resetLine(context, resetClock, reading.resetPassed)
        val headline = when {
            reading.resetPassed -> context.getString(R.string.widget_reset_passed_spoken, provider, window, resetClock)

            remaining == null -> context.getString(R.string.widget_share_unknown_spoken, provider, window, resetLine)

            else -> context.getString(
                display.boardDescription(),
                provider,
                window,
                percentText(display.shown(remaining)),
                resetLine,
            )
        }
        return SingleWindowView.Window(
            identity = "$provider · $window",
            plan = AccountLabels.distinguishing(row.provider, providers, prefs, onSurface = true)
                ?: AccountLabels.plan(row.provider, prefs),
            figure = remaining?.let { percentText(display.shown(it)) } ?: UNKNOWN,
            leftLabel = context.getString(display.shareLabel()).takeIf { remaining != null },
            remaining = remaining,
            timeLeft = row.elapsedShare?.let { 1 - it }.takeUnless { reading.resetPassed },
            critical = critical,
            resetLine = resetLine,
            resetShort = resetShort(context, resetClock, reading.resetPassed),
            stamp = freshness.stamp,
            stampShort = freshness.short,
            stale = freshness.amber,
            sample = data.sample,
            description = listOfNotNull(
                headline,
                context.getString(R.string.widget_critical_spoken).takeIf { critical },
                freshness.spoken,
            ).joinToString(" "),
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
}
