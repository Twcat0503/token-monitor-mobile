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
import tokenmonitor.mobile.core.summary.QuotaSummary
import tokenmonitor.mobile.core.surface.UsageReading
import tokenmonitor.mobile.data.DisplaySettings
import java.time.Instant
import java.time.ZoneId

internal sealed interface SummaryView {
    val tap: WidgetTap

    data class Message(val message: WidgetMessageView) : SummaryView {
        override val tap = message.tap
    }

    /**
     * [window] is the tightest window in its block, or a message there when the hub reports none. [reporting] is
     * "fresh/total" devices, null when the hub lists no devices; [staleDevices] is only ever a count.
     */
    data class Summary(
        val window: SingleWindowView,
        val today: UsageFigures,
        val reporting: String?,
        val staleDevices: Int,
        val description: String,
    ) : SummaryView {
        override val tap = WidgetTap.OpenOverview
    }
}

internal object SummaryViews {
    fun of(context: Context, data: WidgetData, now: Instant, preview: Boolean = false): SummaryView = when (data) {
        WidgetData.NotConnected -> SummaryView.Message(WidgetMessages.notConnected(context))
        WidgetData.NoSnapshot -> SummaryView.Message(WidgetMessages.noSnapshot(context))
        is WidgetData.Loaded -> summary(context, data, now, preview)
    }

    private fun summary(context: Context, data: WidgetData.Loaded, now: Instant, preview: Boolean): SummaryView {
        val freshness = Freshness.of(context, data, now, preview)
        val tightest = SingleWindowViews.of(context, data, choice = null, now = now, preview = preview)
        val window = when (tightest) {
            is SingleWindowView.Window -> tightest

            is SingleWindowView.Message -> {
                val title = context.getString(R.string.overview_no_limits_title)
                SingleWindowView.Message(title, freshness.stamp.orEmpty(), "$title. ${freshness.spoken}", tightest.tap)
            }
        }
        val today = UsageFigures.of(
            UsageReading.of(data.snapshot, data.fetchedAt, now, ZoneId.systemDefault()).today,
            data.display,
        )
        val devices = QuotaSummary.devices(data.snapshot)
        val fresh = devices.total - devices.stale.size
        val stale = devices.stale.size
        val description = listOfNotNull(
            window.description,
            TodayViews.spoken(context, R.string.widget_today_spoken, today),
            context.resources.getQuantityString(R.plurals.widget_reporting_spoken, devices.total, fresh, devices.total)
                .takeIf { devices.total > 0 },
            context.resources.getQuantityString(R.plurals.overview_stale_many, stale, stale).takeIf { stale > 0 }
                ?.let { "$it." },
        ).joinToString(" ")
        return SummaryView.Summary(
            window = window,
            today = today,
            reporting = "$fresh/${devices.total}".takeIf { devices.total > 0 },
            staleDevices = stale,
            description = description,
        )
    }
}

/** The Overview at widget scale: the tightest window over today's figures, from the saved snapshot only (ADR-0008). */
class SummaryWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override val previewSizeMode = SizeMode.Responsive(PREVIEW_SIZES)

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val frames = WidgetSource(context).frames()
        val initial = frames.first()
        provideContent {
            val frame by frames.collectAsState(initial)
            val view = remember(frame) { SummaryViews.of(context, frame.data, frame.now) }
            SummaryContent(view, tapAction(context, view.tap), RefreshControl.of(frame))
        }
    }

    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        val now = Instant.now()
        val data = WidgetData.Loaded(SampleSnapshot.create(now), fetchedAt = now, sample = false, DisplaySettings())
        val view = SummaryViews.of(context, data, now, preview = true)
        provideContent { PreviewFrame { SummaryContent(view, tapAction(context, view.tap)) } }
    }

    private companion object {
        /** 4×2 and 4×3 on a 4-column launcher. */
        val PREVIEW_SIZES = setOf(DpSize(370.dp, 210.dp), DpSize(370.dp, 320.dp))
    }
}

class SummaryReceiver : AppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SummaryWidget()
}
