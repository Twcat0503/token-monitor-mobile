package tokenmonitor.mobile.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import tokenmonitor.mobile.R

private object Rows {
    val PADDING: Dp = 12.dp
    val ROW_PADDING: Dp = 5.dp
    val COLUMN_GAP: Dp = 12.dp
    val NAME_TO_METER: Dp = 3.dp
    val ABOVE_FOOTER: Dp = 4.dp

    /** Below this the window name has no room, so figures step down to the caption size. */
    val MIN_NAME: Dp = 64.dp

    /** Glance drops every child of a Row or Column past the tenth, so rows sit in a column of their own. */
    const val MAX_ROWS = 10

    const val TAG_SEPARATOR = " · "
    const val ELLIPSIS = "…"

    /** A provider cut shorter than this ("Cl…") names nothing, so the row drops it instead. */
    const val MIN_PROVIDER_KEPT = 4
}

/**
 * The app's compact-row priority: the plan tag and the window kind keep their width and the provider gives way
 * first ("Antigra… · Gemini 5-hour", then "Session · Max"), so two windows of one provider still read apart; the
 * end is cut only when even the window kind and tag do not fit. One measured string, so no gap opens after the cut.
 */
private fun rowName(row: WindowRowView, width: Dp, fit: TextFit, context: Context): String {
    val tag = row.plan?.let { Rows.TAG_SEPARATOR + it }.orEmpty()
    val whole = context.getString(R.string.provider_window, row.provider, row.window) + tag
    if (fit.fits(whole, WidgetText.CAPTION, width)) return whole
    val rest = context.getString(R.string.window_after_provider, row.window) + tag
    return (row.provider.length - 1 downTo Rows.MIN_PROVIDER_KEPT)
        .map { row.provider.take(it).trimEnd() + Rows.ELLIPSIS + rest }
        .firstOrNull { fit.fits(it, WidgetText.CAPTION, width) }
        ?: (row.window + tag)
}

/** How many rows fit and the column widths every row shares, so times and figures line up. */
private data class RowsPlan(
    val shown: Int,
    val more: Int,
    val time: Dp,
    val figure: Dp,
    val figureSize: TextUnit,
    val middle: Dp,
    val rowHeight: Dp,
)

/**
 * The footer ("N more" left, the stamp right) takes one line whenever it has something to say; rows fill the rest.
 * The time column is as wide as its wider line, the time of day or the day under it.
 */
private fun plan(view: AllWindowsView.Rows, size: DpSize, fit: TextFit, refresh: Boolean): RowsPlan {
    val width = size.width - Rows.PADDING * 2
    val height = size.height - Rows.PADDING * 2
    val caption = fit.line(WidgetText.CAPTION)
    val time = view.rows.maxOf {
        maxOf(
            fit.width(it.time, WidgetText.CAPTION, medium = true),
            it.day?.let { day -> fit.width(day, WidgetText.CAPTION) } ?: 0.dp,
        )
    }
    val square = if (view.rows.any { it.critical }) WidgetMarks.SQUARE + WidgetSpace.MARK_GAP else 0.dp
    fun figureWidth(size: TextUnit) = view.rows.maxOf { fit.width(it.figure, size, medium = true) } + square
    val figureSize = listOf(WidgetText.STRIP, WidgetText.CAPTION).firstOrNull {
        width - time - figureWidth(it) - Rows.COLUMN_GAP * 2 >= Rows.MIN_NAME
    } ?: WidgetText.CAPTION
    val figure = figureWidth(figureSize)
    val middle = caption + Rows.NAME_TO_METER + meterHeight(WidgetMarks.ROW_METER)
    val timeColumn = caption * (if (view.rows.any { it.day != null }) 2 else 1)
    val rowHeight = maxOf(middle, timeColumn, fit.line(figureSize)) + Rows.ROW_PADDING * 2
    val footer = Rows.ABOVE_FOOTER + caption
    fun fits(rows: Int, withMore: Boolean) = rowHeight * rows + 1.dp * (rows - 1) +
        (if (withMore || refresh || view.freshness.stamp != null) footer else 0.dp) <= height
    val total = view.rows.size
    val shown = if (total <= Rows.MAX_ROWS && fits(total, withMore = false)) {
        total
    } else {
        (minOf(total - 1, Rows.MAX_ROWS) downTo 1).firstOrNull { fits(it, withMore = true) } ?: 1
    }
    return RowsPlan(
        shown,
        total - shown,
        time,
        figure,
        figureSize,
        width - time - figure - Rows.COLUMN_GAP * 2,
        rowHeight,
    )
}

/** Departure rows on paper in reset order; rows that do not fit become "N more", since widgets never scroll. */
@Composable
internal fun AllWindowsContent(view: AllWindowsView, onTap: Action, refresh: RefreshControl? = null) {
    val size = LocalSize.current
    val context = LocalContext.current
    when (view) {
        is AllWindowsView.Message -> Box(widgetRoot(WidgetColors.paper, view.message.description, onTap)) {
            SizedMessage(view.message.title, view.message.body, size, WidgetColors.ink, WidgetColors.inkMuted)
        }

        is AllWindowsView.Rows -> {
            val fit = TextFit(context)
            val plan = plan(view, size, fit, refresh != null)
            Box(widgetRoot(WidgetColors.paper, describe(context, view, plan), onTap)) {
                Column(GlanceModifier.fillMaxSize().padding(Rows.PADDING)) {
                    Column(GlanceModifier.fillMaxWidth()) {
                        view.rows.take(plan.shown).forEachIndexed { index, row ->
                            RowLine(row, rowName(row, plan.middle, fit, context), plan, index > 0)
                        }
                    }
                    if (plan.more > 0 || refresh != null || view.freshness.stamp != null) {
                        Spacer(GlanceModifier.defaultWeight())
                        Footer(view, plan, context, refresh != null)
                    }
                }
                refresh?.let { RefreshCorner(it, Alignment.BottomEnd, WidgetColors.ink, WidgetColors.inkMuted) }
            }
        }
    }
}

@Composable
private fun Footer(view: AllWindowsView.Rows, plan: RowsPlan, context: Context, refresh: Boolean) {
    Row(
        GlanceModifier.fillMaxWidth().padding(top = Rows.ABOVE_FOOTER),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (plan.more > 0) {
            Caption(
                context.resources.getQuantityString(R.plurals.widget_more, plan.more, plan.more),
                WidgetColors.inkMuted,
            )
        }
        Spacer(GlanceModifier.defaultWeight())
        view.freshness.stamp?.let { StampLine(it, view.freshness.amber, WidgetColors.inkMuted, WidgetColors.stale) }
        if (refresh) Spacer(GlanceModifier.width(refreshReserve(Rows.PADDING)))
    }
}

private fun describe(context: Context, view: AllWindowsView.Rows, plan: RowsPlan): String = listOfNotNull(
    context.getString(R.string.widget_all_name) + ".",
    *view.rows.take(plan.shown).map { it.spoken }.toTypedArray(),
    context.resources.getQuantityString(R.plurals.widget_more_spoken, plan.more, plan.more).takeIf { plan.more > 0 },
    view.freshness.spoken,
).joinToString(" ")

/** One child of the rows column: the hairline above the row (except the first) travels with it. */
@Composable
private fun RowLine(row: WindowRowView, name: String, plan: RowsPlan, hairline: Boolean) {
    Column(GlanceModifier.fillMaxWidth()) {
        if (hairline) Hairline()
        RowContent(row, name, plan)
    }
}

@Composable
private fun RowContent(row: WindowRowView, name: String, plan: RowsPlan) {
    Row(GlanceModifier.fillMaxWidth().height(plan.rowHeight).padding(vertical = Rows.ROW_PADDING)) {
        Column(GlanceModifier.width(plan.time)) {
            Text(
                row.time,
                style = widgetStyle(
                    if (row.timeMuted) WidgetColors.inkMuted else WidgetColors.ink,
                    WidgetText.CAPTION,
                    FontWeight.Medium,
                ),
                maxLines = 1,
            )
            row.day?.let { Caption(it, WidgetColors.inkMuted) }
        }
        Spacer(GlanceModifier.width(Rows.COLUMN_GAP))
        Column(GlanceModifier.width(plan.middle)) {
            Caption(name, WidgetColors.ink)
            if (row.meter) {
                Spacer(GlanceModifier.height(Rows.NAME_TO_METER))
                Meter(
                    row.remaining,
                    row.timeLeft,
                    plan.middle,
                    WidgetMarks.ROW_METER,
                    if (row.critical) WidgetColors.criticalRowMeter else WidgetColors.rowMeter,
                )
            }
        }
        Spacer(GlanceModifier.width(Rows.COLUMN_GAP))
        Row(
            GlanceModifier.width(plan.figure).fillMaxHeight(),
            horizontalAlignment = Alignment.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (row.critical) {
                Square(WidgetColors.critical, GlanceModifier.padding(top = WidgetMarks.FIGURE_SQUARE_DROP))
                Spacer(GlanceModifier.width(WidgetSpace.MARK_GAP))
            }
            Text(
                row.figure,
                style = widgetStyle(
                    if (row.critical) WidgetColors.critical else WidgetColors.ink,
                    plan.figureSize,
                    FontWeight.Medium,
                    TextAlign.End,
                ),
                maxLines = 1,
            )
        }
    }
}
