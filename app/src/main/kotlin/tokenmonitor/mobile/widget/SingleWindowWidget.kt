package tokenmonitor.mobile.widget

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.currentState
import androidx.glance.state.PreferencesGlanceStateDefinition
import kotlinx.coroutines.flow.first
import tokenmonitor.mobile.MainActivity
import tokenmonitor.mobile.core.sample.SampleSnapshot
import tokenmonitor.mobile.core.surface.WindowKey
import tokenmonitor.mobile.data.DisplaySettings
import tokenmonitor.mobile.ui.Tab
import java.time.Instant

/**
 * One quota window: the tightest by default, or the one picked for this instance. It draws only from the saved
 * snapshot (ADR-0008) and never contacts the hub.
 */
class SingleWindowWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override val previewSizeMode = SizeMode.Responsive(PREVIEW_SIZES)

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val frames = WidgetSource(context).frames()
        val initial = frames.first()
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        provideContent {
            val frame by frames.collectAsState(initial)
            val choice = WindowKey.decode(currentState(CHOICE))
            val view = remember(frame, choice) { SingleWindowViews.of(context, frame.data, choice, frame.now) }
            SingleWindowContent(view, tapAction(context, view.tap, appWidgetId), RefreshControl.of(frame))
        }
    }

    /**
     * Picker previews: synthetic sample data without the "Sample data" mark (surface brief decision) and without
     * the "as of" stamp, whose time would stay frozen in the picker.
     */
    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        val now = Instant.now()
        val data = WidgetData.Loaded(SampleSnapshot.create(now), fetchedAt = now, sample = false, DisplaySettings())
        val view = SingleWindowViews.of(context, data, choice = null, now = now, preview = true)
        provideContent {
            PreviewFrame { SingleWindowContent(view, actionStartActivity(MainActivity.intent(context, Tab.Limits))) }
        }
    }

    companion object {
        private val CHOICE = stringPreferencesKey("window_choice")

        /** 2×1, 2×2, 4×1 and 4×2 on a 4-column launcher, as measured on the emulator. */
        private val PREVIEW_SIZES = setOf(
            DpSize(180.dp, 100.dp),
            DpSize(180.dp, 210.dp),
            DpSize(370.dp, 100.dp),
            DpSize(370.dp, 210.dp),
        )

        suspend fun choice(context: Context, appWidgetId: Int): WindowKey? {
            val id = GlanceAppWidgetManager(context).getGlanceIdBy(appWidgetId)
            return WindowKey.decode(getAppWidgetState(context, PreferencesGlanceStateDefinition, id)[CHOICE])
        }

        /** Saves the window to follow (null follows the tightest) and redraws that instance. */
        suspend fun choose(context: Context, appWidgetId: Int, key: WindowKey?) {
            val id = GlanceAppWidgetManager(context).getGlanceIdBy(appWidgetId)
            updateAppWidgetState(context, id) { prefs ->
                if (key == null) prefs.remove(CHOICE) else prefs[CHOICE] = key.encode()
            }
            SingleWindowWidget().update(context, id)
        }
    }
}

class SingleWindowReceiver : StationWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SingleWindowWidget()
}
