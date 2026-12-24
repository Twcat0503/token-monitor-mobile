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
    /** Around the rows, whose outer corners then follow the widget's own. */
    val MARGIN: Dp = 8.dp
    val INSET: Dp = 12.dp
    val ROW_PADDING: Dp = 5.dp
    val ROW_GAP: Dp = 2.dp

    /** What a row may take above and below of the height that is too little for another row. */
    val MAX_STRETCH: Dp = 6.dp
    val COLUMN_GAP: Dp = 8.dp
    val NAME_TO_METER: Dp = 5.dp
    val ABOVE_FOOTER: Dp = 6.dp

    /** Below this the window name has no room, so figures step down to the caption size. */
    val MIN_NAME: Dp = 64.dp

    /** Glance drops every child of a Row or Column past the tenth, so rows sit in a column of their own. */
    const val MAX_ROWS = 10

    /** Below this many caption lines of width a name says nothing, so the row drops its time. */
    const val NAME_LINES = 2.5f

    const val TAG_SEPARATOR = " · "
    const val ELLIPSIS = "…"

    /** A provider cut shorter than this ("Cl…") names nothing, so the row drops it instead. */
    const val MIN_PROVIDER_KEPT = 4

    /** What stays at least of a window name so that the tag after it can be read; one CJK character says something. */
    const val MIN_WINDOW_KEPT = 1
}

/**
 * The app's compact-row priority: the plan tag and the window kind keep their width and the provider gives way
 * first ("Antigra… · Gemini 5-hour", then "Session · Max"), so two windows of one provider still read apart. When
 * those two do not fit either, the window kind is cut ("Sess… · Max"), because without the tag the rows of two
 * accounts would be the same. One measured string, so no gap opens after the cut.
 */
private fun rowName(row: WindowRowView, width: Dp, fit: TextFit, context: Context): String {
    val tag = row.plan?.let { Rows.TAG_SEPARATOR + it }.orEmpty()
    val whole = context.getString(R.string.provider_window, row.provider, row.window) + tag
    if (fit.fits(whole, WidgetText.CAPTION, width)) return whole
    val rest = context.getString(R.string.window_after_provider, row.window) + tag
    val shorter = cuts(row.provider, Rows.MIN_PROVIDER_KEPT, rest) + (row.window + tag) +
        if (tag.isEmpty()) emptySequence() else cuts(row.window, Rows.MIN_WINDOW_KEPT, tag)
    return shorter.firstOrNull { fit.fits(it, WidgetText.CAPTION, width) } ?: (row.window + tag)
}

/** [text] cut shorter and shorter, down to [least] characters, each time with [after] behind it. */
private fun cuts(text: String, least: Int, after: String): Sequence<String> =
    (text.length - 1 downTo least).asSequence().map { text.take(it).trimEnd() + Rows.ELLIPSIS + after }

/**
 * How many rows fit and the column widths every row shares, so times and figures line up. [time] is null when large
 * text on a narrow widget leaves no room for it beside a name; the spoken text still has it.
 */
private data class RowsPlan(
    val shown: Int,
    val more: Int,
    val time: Dp?,
    val figure: Dp,
    val figureSize: TextUnit,
    val middle: Dp,
    val rowPadding: Dp,
    val rowHeight: Dp,
)

/**
 * How many rows fit under each other. The footer ("N more" left, the stamp right) takes one line whenever it has
 * something to say; rows fill the rest, and share what is too little for another row.
 */
private class RowsHeight(
    private val view: AllWindowsView.Rows,
    private val available: Dp,
    private val caption: Dp,
    private val content: Dp,
    refresh: Boolean,
) {
    private val total = view.rows.size
    private val alwaysFooter = refresh || view.freshness.stamp != null

    val shown: Int = if (total <= Rows.MAX_ROWS && spare(total) >= 0.dp) {
        total
    } else {
        (minOf(total - 1, Rows.MAX_ROWS) downTo 1).firstOrNull { spare(it) >= 0.dp } ?: 1
    }
    val more: Int = total - shown
    val stretch: Dp = (spare(shown) / (shown * 2)).coerceIn(0.dp, Rows.MAX_STRETCH)
    val row: Dp = natural(shown) + stretch * 2

    /** Only the rows that show count: a day under the time of a hidden one makes no row taller. */
    private fun natural(rows: Int): Dp {
        val timeLines = if (view.rows.take(rows).any { it.day != null }) 2 else 1
        return maxOf(content, caption * timeLines) + Rows.ROW_PADDING * 2
    }

    private fun spare(rows: Int): Dp {
        val footer = if (alwaysFooter || rows < total) Rows.ABOVE_FOOTER + caption else 0.dp
        return available - natural(rows) * rows - Rows.ROW_GAP * (rows - 1) - footer
    }
}

/**
 * The time column is as wide as its wider line, the time of day or the day under it. Only rows that show count, so a
 * long time or a sign in a hidden one takes nothing from the names; the caption size is the one most rows fit with.
 */
private fun plan(view: AllWindowsView.Rows, size: DpSize, fit: TextFit, refresh: Boolean): RowsPlan {
    val width = size.width - (Rows.MARGIN + Rows.INSET) * 2
    val caption = fit.line(WidgetText.CAPTION)
    fun heights(figure: TextUnit): RowsHeight {
        val content = maxOf(caption + Rows.NAME_TO_METER + WidgetMarks.ROW_METER, fit.line(figure))
        return RowsHeight(view, size.height - Rows.MARGIN * 2, caption, content, refresh)
    }
    val visible = view.rows.take(heights(WidgetText.CAPTION).shown)
    val time = visible.maxOf {
        maxOf(
            fit.width(it.time, WidgetText.CAPTION, medium = true),
            it.day?.let { day -> fit.width(day, WidgetText.CAPTION) } ?: 0.dp,
        )
    }
    val sign = if (visible.any { it.critical }) WidgetMarks.SIGN + WidgetSpace.MARK_GAP else 0.dp
    fun figureWidth(size: TextUnit) = visible.maxOf { fit.width(it.figure, size, medium = true) } + sign
    val figureSize = listOf(WidgetText.STRIP, WidgetText.CAPTION).firstOrNull {
        width - time - figureWidth(it) - Rows.COLUMN_GAP * 2 >= Rows.MIN_NAME
    } ?: WidgetText.CAPTION
    val figure = figureWidth(figureSize)
    val withoutTime = width - figure - Rows.COLUMN_GAP
    val withTime = withoutTime - time - Rows.COLUMN_GAP
    val showsTime = withTime >= caption * Rows.NAME_LINES
    val rows = heights(figureSize)
    return RowsPlan(
        rows.shown,
        rows.more,
        time.takeIf { showsTime },
        figure,
        figureSize,
        (if (showsTime) withTime else withoutTime).coerceAtLeast(0.dp),
        Rows.ROW_PADDING + rows.stretch,
        rows.row,
    )
}

/** The windows in reset order as one group of rows; those that do not fit become "N more": widgets never scroll. */
@Composable
internal fun AllWindowsContent(view: AllWindowsView, onTap: Action, refresh: RefreshControl? = null) {
    val size = LocalSize.current
    val context = LocalContext.current
    when (view) {
        is AllWindowsView.Message -> Box(widgetRoot(WidgetColors.sheet, view.message.description, onTap)) {
            SizedMessage(view.message.title, view.message.body, size, WidgetColors.sheet)
        }

        is AllWindowsView.Rows -> {
            val fit = TextFit(context)
            val plan = plan(view, size, fit, refresh != null)
            Box(widgetRoot(WidgetColors.sheet, describe(context, view, plan), onTap)) {
                Column(GlanceModifier.fillMaxSize().padding(Rows.MARGIN)) {
                    Column(GlanceModifier.fillMaxWidth()) {
                        view.rows.take(plan.shown).forEachIndexed { index, row ->
                            RowLine(row, rowName(row, plan.middle, fit, context), plan, index)
                        }
                    }
                    if (plan.more > 0 || refresh != null || view.freshness.stamp != null) {
                        Spacer(GlanceModifier.defaultWeight())
                        Footer(view, plan, context, refresh != null)
                    }
                }
                refresh?.let { RefreshCorner(it, Alignment.BottomEnd, WidgetColors.sheet) }
            }
        }
    }
}

@Composable
private fun Footer(view: AllWindowsView.Rows, plan: RowsPlan, context: Context, refresh: Boolean) {
    Row(
        GlanceModifier.fillMaxWidth().padding(start = Rows.INSET, top = Rows.ABOVE_FOOTER, end = Rows.INSET),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (plan.more > 0) {
            Caption(
                context.resources.getQuantityString(R.plurals.widget_more, plan.more, plan.more),
                WidgetColors.sheet.muted,
            )
        }
        Spacer(GlanceModifier.defaultWeight())
        view.freshness.stamp?.let { StampLine(it, view.freshness.amber, WidgetColors.sheet) }
        if (refresh) Spacer(GlanceModifier.width(refreshReserve(Rows.MARGIN + Rows.INSET)))
    }
}

private fun describe(context: Context, view: AllWindowsView.Rows, plan: RowsPlan): String = listOfNotNull(
    context.getString(R.string.widget_all_name) + ".",
    *view.rows.take(plan.shown).map { it.spoken }.toTypedArray(),
    context.resources.getQuantityString(R.plurals.widget_more_spoken, plan.more, plan.more).takeIf { plan.more > 0 },
    view.freshness.spoken,
).joinToString(" ")

/** One child of the rows column: the gap above the row (except the first) travels with it. */
@Composable
private fun RowLine(row: WindowRowView, name: String, plan: RowsPlan, index: Int) {
    val shape = when {
        plan.shown == 1 -> R.drawable.widget_row_single
        index == 0 -> R.drawable.widget_row_top
        index == plan.shown - 1 -> R.drawable.widget_row_bottom
        else -> R.drawable.widget_row_middle
    }
    Column(GlanceModifier.fillMaxWidth()) {
        if (index > 0) Spacer(GlanceModifier.height(Rows.ROW_GAP))
        Box(GlanceModifier.fillMaxWidth().filled(shape, WidgetColors.inset)) { RowContent(row, name, plan) }
    }
}

@Composable
private fun RowContent(row: WindowRowView, name: String, plan: RowsPlan) {
    Row(
        GlanceModifier
            .fillMaxWidth()
            .height(plan.rowHeight)
            .padding(horizontal = Rows.INSET, vertical = plan.rowPadding),
    ) {
        if (plan.time != null) {
            Column(GlanceModifier.width(plan.time)) {
                Text(
                    row.time,
                    style = widgetStyle(
                        if (row.timeMuted) WidgetColors.sheet.muted else WidgetColors.sheet.ink,
                        WidgetText.CAPTION,
                        FontWeight.Medium,
                    ),
                    maxLines = 1,
                )
                row.day?.let { Caption(it, WidgetColors.sheet.muted) }
            }
            Spacer(GlanceModifier.width(Rows.COLUMN_GAP))
        }
        Column(GlanceModifier.width(plan.middle)) {
            Caption(name, WidgetColors.sheet.ink)
            if (row.meter) {
                Spacer(GlanceModifier.height(Rows.NAME_TO_METER))
                Meter(
                    row.remaining,
                    row.timeLeft,
                    plan.middle,
                    WidgetMarks.ROW_METER,
                    if (row.critical) WidgetColors.criticalMeter else WidgetColors.sheet.meter,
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
                Sign(WidgetColors.critical, GlanceModifier.padding(top = WidgetMarks.FIGURE_SIGN_DROP))
                Spacer(GlanceModifier.width(WidgetSpace.MARK_GAP))
            }
            Text(
                row.figure,
                style = widgetStyle(
                    if (row.critical) WidgetColors.critical else WidgetColors.sheet.ink,
                    plan.figureSize,
                    FontWeight.Medium,
                    TextAlign.End,
                ),
                maxLines = 1,
            )
        }
    }
}
