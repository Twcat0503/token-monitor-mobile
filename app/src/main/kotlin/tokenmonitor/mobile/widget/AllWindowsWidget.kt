package tokenmonitor.mobile.widget

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import kotlinx.coroutines.flow.first
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.sample.SampleSnapshot
import tokenmonitor.mobile.core.summary.AccountLabels
import tokenmonitor.mobile.core.summary.Balances
import tokenmonitor.mobile.core.summary.QuotaRow
import tokenmonitor.mobile.core.summary.QuotaSummary
import tokenmonitor.mobile.data.DisplaySettings
import tokenmonitor.mobile.ui.common.FigureKind
import tokenmonitor.mobile.ui.common.UNKNOWN
import tokenmonitor.mobile.ui.common.clockText
import tokenmonitor.mobile.ui.common.dayText
import tokenmonitor.mobile.ui.common.figureKind
import tokenmonitor.mobile.ui.common.figureText
import tokenmonitor.mobile.ui.common.providerName
import tokenmonitor.mobile.ui.common.shareValue
import tokenmonitor.mobile.ui.common.timeOfDayText
import tokenmonitor.mobile.ui.common.windowName
import java.time.Instant

/** One quota window as a widget departure row, every text resolved before layout. */
internal data class WindowRowView(
    /** Reset time of day, or "—" without one. */
    val time: String,
    /** Under the time: its weekday or date when not today, or "Reset" once it has passed. */
    val day: String?,
    val timeMuted: Boolean,
    val provider: String,
    val window: String,
    /** Tells apart several accounts of one provider; never the account name itself (privacy notes). */
    val plan: String?,
    val figure: String,
    val remaining: Double?,
    val timeLeft: Double?,
    val meter: Boolean,
    val critical: Boolean,
    val spoken: String,
)

internal sealed interface AllWindowsView {
    val tap: WidgetTap

    data class Message(val message: WidgetMessageView) : AllWindowsView {
        override val tap = message.tap
    }

    data class Rows(val rows: List<WindowRowView>, val freshness: Freshness) : AllWindowsView {
        override val tap = WidgetTap.OpenLimits
    }
}

internal object AllWindowsViews {
    fun of(context: Context, data: WidgetData, now: Instant, preview: Boolean = false): AllWindowsView = when (data) {
        WidgetData.NotConnected -> AllWindowsView.Message(WidgetMessages.notConnected(context))

        WidgetData.NoSnapshot -> AllWindowsView.Message(WidgetMessages.noSnapshot(context))

        is WidgetData.Loaded -> {
            val rows = QuotaSummary.rows(data.snapshot, now, data.display.view)
            if (rows.isEmpty()) {
                AllWindowsView.Message(WidgetMessages.noLimits(context))
            } else {
                val providers = data.snapshot.limits?.providers.orEmpty()
                AllWindowsView.Rows(
                    rows.map {
                        val plan = AccountLabels.distinguishing(
                            it.provider,
                            providers,
                            data.display.view,
                            onSurface = true,
                        )
                        row(context, it, plan, data.display, now)
                    },
                    Freshness.of(context, data, now, preview),
                )
            }
        }
    }

    /**
     * Rows keep the board's rule for a reset already behind: the refill is unknown, so the figure reads "—" and
     * the meter shows only its track. [plan] tells apart several accounts of one provider; a widget never shows
     * the account name itself (privacy notes).
     */
    private fun row(
        context: Context,
        row: QuotaRow,
        plan: String?,
        display: DisplaySettings,
        now: Instant,
    ): WindowRowView {
        val resources = context.resources
        val provider = providerName(resources, row.provider.provider)
        val window = windowName(resources, row.window.kind, row.window.label)
        val resetsAt = row.window.resetsAt
        val passed = resetsAt != null && !resetsAt.isAfter(now)
        val clock = resetsAt?.let { clockText(context, it, now) }
        val figure = if (passed) UNKNOWN else figureText(row, display)
        val critical = row.isCritical && !passed
        val amount = amountSpoken(context, row, figure, display)
        val spoken = context.getString(
            R.string.widget_row_spoken,
            listOfNotNull(provider, window, plan).joinToString(" "),
            amount,
            resetSpoken(context, clock, passed),
        ) +
            if (critical) " " + context.getString(R.string.widget_critical_spoken) else ""
        return WindowRowView(
            time = resetsAt?.let { timeOfDayText(context, it) } ?: if (Balances.isMoney(row.window)) "" else UNKNOWN,
            day = dayLine(context, resetsAt, passed, now),
            timeMuted = clock == null || passed,
            provider = provider,
            window = window,
            plan = plan,
            figure = figure,
            remaining = row.remainingShare.takeUnless { passed },
            timeLeft = row.elapsedShare?.let { 1 - it }.takeUnless { passed },
            meter = row.remainingShare != null,
            critical = critical,
            spoken = spoken,
        )
    }

    private fun resetSpoken(context: Context, clock: String?, passed: Boolean): String = when {
        clock == null -> context.getString(R.string.overview_no_reset)
        passed -> context.getString(R.string.overview_reset_passed_at, clock)
        else -> context.getString(R.string.overview_resets_at, clock)
    }

    private fun dayLine(context: Context, resetsAt: Instant?, passed: Boolean, now: Instant): String? = when {
        passed -> context.getString(R.string.widget_row_reset_passed)
        else -> resetsAt?.let { dayText(context, it, now) }
    }

    private fun amountSpoken(context: Context, row: QuotaRow, figure: String, display: DisplaySettings): String = when {
        figure == UNKNOWN -> context.getString(R.string.value_unknown)

        else -> when (figureKind(row)) {
            FigureKind.Spent -> context.getString(R.string.value_spent, figure)
            FigureKind.Share -> context.getString(display.shareValue(), figure)
            FigureKind.Left -> context.getString(R.string.value_left, figure)
        }
    }
}

/** Every quota window as departure rows in reset order, drawn from the saved snapshot only (ADR-0008). */
class AllWindowsWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override val previewSizeMode = SizeMode.Responsive(PREVIEW_SIZES)

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val frames = WidgetSource(context).frames()
        val initial = frames.first()
        provideContent {
            val frame by frames.collectAsState(initial)
            val view = remember(frame) { AllWindowsViews.of(context, frame.data, frame.now) }
            AllWindowsContent(view, tapAction(context, view.tap), RefreshControl.of(frame))
        }
    }

    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        val now = Instant.now()
        val data = WidgetData.Loaded(SampleSnapshot.create(now), fetchedAt = now, sample = false, DisplaySettings())
        val view = AllWindowsViews.of(context, data, now, preview = true)
        provideContent { PreviewFrame { AllWindowsContent(view, tapAction(context, view.tap)) } }
    }

    private companion object {
        /** 4×2, 4×3 and 4×4 on a 4-column launcher. */
        val PREVIEW_SIZES = setOf(DpSize(370.dp, 210.dp), DpSize(370.dp, 320.dp), DpSize(370.dp, 430.dp))
    }
}

class AllWindowsReceiver : StationWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AllWindowsWidget()
}
