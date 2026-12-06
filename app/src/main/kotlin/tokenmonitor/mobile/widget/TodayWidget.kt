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
import tokenmonitor.mobile.core.model.PeriodSummary
import tokenmonitor.mobile.core.sample.SampleSnapshot
import tokenmonitor.mobile.core.surface.UsageReading
import tokenmonitor.mobile.data.DisplaySettings
import tokenmonitor.mobile.ui.common.moneyText
import tokenmonitor.mobile.ui.common.tokensText
import java.time.Instant
import java.time.ZoneId

/**
 * A period's token total and cost as shown; "—" for what the hub did not send or a period that has ended.
 * [shortCost] replaces [cost] only where no arrangement fits the full amount, so a figure never ends in an ellipsis.
 */
internal data class UsageFigures(val tokens: String, val cost: String, val shortCost: String = cost) {
    fun shortened() = copy(cost = shortCost)

    companion object {
        fun of(period: PeriodSummary?, display: DisplaySettings) = UsageFigures(
            tokensText(period?.totalTokens, display.units),
            moneyText(period?.costUsd, display),
            moneyText(period?.costUsd, display, short = true),
        )
    }
}

internal sealed interface TodayView {
    val tap: WidgetTap

    data class Message(val message: WidgetMessageView) : TodayView {
        override val tap = message.tap
    }

    /** [dayTurned]: the snapshot is from an earlier day, so its stamp is a date that must not read as today's. */
    data class Usage(
        val today: UsageFigures,
        val month: UsageFigures,
        val freshness: Freshness,
        val todaySpoken: String,
        val monthSpoken: String,
        val dayTurned: Boolean = false,
    ) : TodayView {
        override val tap = WidgetTap.OpenOverview
    }
}

internal object TodayViews {
    fun of(context: Context, data: WidgetData, now: Instant, preview: Boolean = false): TodayView = when (data) {
        WidgetData.NotConnected -> TodayView.Message(WidgetMessages.notConnected(context))

        WidgetData.NoSnapshot -> TodayView.Message(WidgetMessages.noSnapshot(context))

        is WidgetData.Loaded -> {
            val usage = UsageReading.of(data.snapshot, data.fetchedAt, now, ZoneId.systemDefault())
            val today = UsageFigures.of(usage.today, data.display)
            val month = UsageFigures.of(usage.month, data.display)
            TodayView.Usage(
                today = today,
                month = month,
                freshness = Freshness.of(context, data, now, preview),
                todaySpoken = spoken(context, R.string.widget_today_spoken, today),
                monthSpoken = spoken(context, R.string.widget_month_spoken, month),
                dayTurned = usage.dayTurned,
            )
        }
    }

    fun spoken(context: Context, template: Int, figures: UsageFigures): String =
        context.getString(template, spokenFigure(context, figures.tokens), spokenFigure(context, figures.cost))
}

/** Today's tokens and cost, and this month's on larger sizes, from the saved snapshot only (ADR-0008). */
class TodayWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override val previewSizeMode = SizeMode.Responsive(PREVIEW_SIZES)

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val frames = WidgetSource(context).frames()
        val initial = frames.first()
        provideContent {
            val frame by frames.collectAsState(initial)
            val view = remember(frame) { TodayViews.of(context, frame.data, frame.now) }
            TodayContent(view, tapAction(context, view.tap), RefreshControl.of(frame))
        }
    }

    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        val now = Instant.now()
        val data = WidgetData.Loaded(SampleSnapshot.create(now), fetchedAt = now, sample = false, DisplaySettings())
        val view = TodayViews.of(context, data, now, preview = true)
        provideContent { PreviewFrame { TodayContent(view, tapAction(context, view.tap)) } }
    }

    private companion object {
        /** 2×1, 2×2, 4×1 and 4×2 on a 4-column launcher. */
        val PREVIEW_SIZES = setOf(
            DpSize(180.dp, 100.dp),
            DpSize(180.dp, 210.dp),
            DpSize(370.dp, 100.dp),
            DpSize(370.dp, 210.dp),
        )
    }
}

class TodayReceiver : StationWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodayWidget()
}
