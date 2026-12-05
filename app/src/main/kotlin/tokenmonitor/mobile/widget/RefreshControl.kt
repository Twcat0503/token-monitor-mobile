package tokenmonitor.mobile.widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.size
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.unit.ColorProvider
import tokenmonitor.mobile.R

/** A widget's refresh action (user-confirmed: an icon in a corner with a 48 dp target, on sizes with room). */
internal data class RefreshControl(val action: Action, val refreshing: Boolean) {
    companion object {
        /** Offered only for a saved hub snapshot: sample data and the message states have nothing to refresh. */
        fun of(frame: WidgetFrame): RefreshControl? = (frame.data as? WidgetData.Loaded)
            ?.takeUnless { it.sample }
            ?.let { RefreshControl(actionRunCallback<RefreshCallback>(), frame.refreshing) }
    }
}

private val TARGET: Dp = 48.dp
private val GLYPH: Dp = 20.dp
private val GLYPH_GAP: Dp = 4.dp

/**
 * How far content inside [padding] must keep from the widget's edge on the refresh action's side: the glyph sits
 * centred in a 48 dp target in the corner, and text stops short of it.
 */
internal fun refreshReserve(padding: Dp): Dp = (TARGET + GLYPH) / 2 + GLYPH_GAP - padding

/**
 * The refresh action in a corner of the whole widget, drawn over the content. While a refresh runs the glyph dims
 * and further taps start nothing new (the work is unique).
 */
@Composable
internal fun RefreshCorner(control: RefreshControl, alignment: Alignment, tint: ColorProvider, dimmed: ColorProvider) {
    val label = LocalContext.current.getString(
        if (control.refreshing) R.string.widget_refreshing else R.string.widget_refresh,
    )
    Box(GlanceModifier.fillMaxSize(), contentAlignment = alignment) {
        Box(
            GlanceModifier
                .size(TARGET)
                .clickable(control.action)
                .semantics { contentDescription = label },
            contentAlignment = Alignment.Center,
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_refresh),
                contentDescription = null,
                modifier = GlanceModifier.size(GLYPH),
                colorFilter = ColorFilter.tint(if (control.refreshing) dimmed else tint),
            )
        }
    }
}
