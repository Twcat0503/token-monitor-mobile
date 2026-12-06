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
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import tokenmonitor.mobile.R

private object Today {
    val PADDING: Dp = 12.dp
    val STAMP_GAP: Dp = 4.dp
    val SECTION_GAP: Dp = 8.dp
    val CELL_GAP: Dp = 16.dp

    /** Costs run longer than token counts (`NT$129.78`), so their cell gets more room, as in the app's strip. */
    const val COST_WEIGHT = 1.3f

    val BOARD_STEPS = listOf(WidgetText.COMPACT, WidgetText.STRIP)
}

private data class Cells(val tokens: Dp, val cost: Dp)

/**
 * The cells' captions and the line under them. One of the two says the figures are today's, except once the day has
 * turned: today's figures are then unknown, and the line dates the snapshot instead.
 */
private data class Labels(val tokens: String, val cost: String, val stamp: String?)

private sealed interface TodayLayout {
    /**
     * The two cells over the stamp line, and this month's figures under a hairline when [month]. [refresh]: the
     * figures leave the top-right corner free for the refresh action.
     */
    data class Board(
        val figure: TextUnit,
        val month: Boolean,
        val labels: Labels,
        val cells: Cells,
        val refresh: Boolean = false,
    ) : TodayLayout

    /** One row: the cells with full captions and the stamp at the end; for wide, short widgets. */
    data class Line(val figure: TextUnit, val labels: Labels) : TodayLayout

    /**
     * The last resort for a widget too small for captions: the two figures, whose units say what they are, over
     * one line that keeps "today" and as much of the stamp as fits.
     */
    data class Bare(val figure: TextUnit, val cells: Cells, val line: String) : TodayLayout
}

/** [refresh]: the board with this month shows the refresh action top right where today's figures leave room. */
private class TodayFit(
    val view: TodayView.Usage,
    size: DpSize,
    val fit: TextFit,
    val context: Context,
    val refresh: Boolean,
) {
    private val width = size.width - Today.PADDING * 2
    private val height = size.height - Today.PADDING * 2
    private val caption = fit.line(WidgetText.CAPTION)
    private val freshness = view.freshness

    /**
     * The stamps in the order they are tried. Once the day has turned the clock is a past date, which on its own
     * or after "Today" would date today's figures, so only the "as of" stamp names it.
     */
    private val stamps = listOfNotNull(
        freshness.stamp,
        freshness.short.takeUnless { view.dayTurned && !freshness.failed && !freshness.sample },
    ).distinct()

    /** The stamp line under short captions, which carries "Today" while the clock is still today's. */
    private val todayLines =
        if (view.dayTurned) stamps else stamps.map { context.getString(R.string.widget_today_stamp, it) }

    /** The first arrangement whose figures all fit; null when even the bare figures do not. */
    fun layout(): TodayLayout? = Today.BOARD_STEPS.firstNotNullOfOrNull { board(it, month = true) }
        ?: line(WidgetText.COMPACT)
        ?: Today.BOARD_STEPS.firstNotNullOfOrNull { board(it, month = false) }
        ?: line(WidgetText.STRIP)
        ?: board(WidgetText.CAPTION, month = false)
        ?: bare()

    /** Full captions ("Tokens today") with the plain stamp under them first; otherwise short captions. */
    private fun labelOptions(): List<Labels> {
        val full = stamps.map { full(it) }.ifEmpty { listOf(full(null)) }
        val short = todayLines.ifEmpty { listOf(context.getString(R.string.widget_today_title)) }.map {
            Labels(context.getString(R.string.widget_tokens), context.getString(R.string.widget_cost), it)
        }
        return full + short
    }

    private fun full(stamp: String?) =
        Labels(context.getString(R.string.strip_tokens_today), context.getString(R.string.strip_cost_today), stamp)

    /**
     * Each column as wide as its widest text (today's figure, its caption, this month's figure), the room left
     * shared 1 : [Today.COST_WEIGHT] as in the app's strip; null when the columns do not fit side by side.
     */
    private fun cells(figure: TextUnit, labels: Labels?, month: Boolean, staleMark: Boolean = false): Cells? {
        val mark = if (staleMark && freshness.amber) WidgetSpace.MARK_GAP + WidgetMarks.SQUARE else 0.dp
        val tokens = maxOf(
            fit.width(view.today.tokens, figure, medium = true),
            labels?.let { fit.width(it.tokens, WidgetText.CAPTION) } ?: 0.dp,
            if (month) fit.width(view.month.tokens, WidgetText.CAPTION, medium = true) else 0.dp,
        )
        val cost = maxOf(
            fit.width(view.today.cost, figure, medium = true) + mark,
            labels?.let { fit.width(it.cost, WidgetText.CAPTION) } ?: 0.dp,
            if (month) fit.width(view.month.cost, WidgetText.CAPTION, medium = true) else 0.dp,
        )
        val spare = width - Today.CELL_GAP - tokens - cost
        if (spare < 0.dp) return null
        return Cells(
            tokens + spare / (1 + Today.COST_WEIGHT),
            cost + spare * Today.COST_WEIGHT / (1 + Today.COST_WEIGHT),
        )
    }

    private fun board(figure: TextUnit, month: Boolean): TodayLayout.Board? {
        for (labels in labelOptions()) {
            val stamp = labels.stamp?.let { Today.STAMP_GAP + caption } ?: 0.dp
            val body = fit.line(figure) + caption + stamp +
                if (month) Today.SECTION_GAP * 2 + 1.dp + caption * 2 else 0.dp
            val stampFits = labels.stamp == null || stampWidth(labels.stamp, freshness.amber, fit) <= width
            val cells = cells(figure, labels, month).takeIf { body <= height && stampFits } ?: continue
            val figuresEnd = cells.tokens + Today.CELL_GAP + fit.width(view.today.cost, figure, medium = true)
            val corner = refresh && month && figuresEnd <= width - refreshReserve(Today.PADDING)
            return TodayLayout.Board(figure, month, labels, cells, corner)
        }
        return null
    }

    /** The stamp at the row's end, shortened to the bare clock before the row gives up. */
    private fun line(figure: TextUnit): TodayLayout.Line? {
        if (fit.line(figure) + caption > height) return null
        val labels = full(null)
        val tokens = maxOf(
            fit.width(view.today.tokens, figure, medium = true),
            fit.width(labels.tokens, WidgetText.CAPTION),
        )
        val cost = maxOf(fit.width(view.today.cost, figure, medium = true), fit.width(labels.cost, WidgetText.CAPTION))
        val room = width - tokens - cost - Today.CELL_GAP * 2
        if (room < 0.dp) return null
        if (freshness.stamp == null) return TodayLayout.Line(figure, labels)
        val stamp = stamps.firstOrNull { stampWidth(it, freshness.amber, fit) <= room } ?: return null
        return TodayLayout.Line(figure, labels.copy(stamp = stamp))
    }

    private fun bare(): TodayLayout.Bare? {
        val figure = listOf(WidgetText.STRIP, WidgetText.CAPTION).firstOrNull {
            fit.line(it) + caption <= height && cells(it, labels = null, month = false, staleMark = true) != null
        } ?: WidgetText.CAPTION
        val cells = cells(figure, labels = null, month = false, staleMark = true) ?: return null
        return TodayLayout.Bare(figure, cells, bareLine())
    }

    /** The bare figures in halves, cut with an ellipsis: only once the short cost does not fit either. */
    fun squeezed(): TodayLayout.Bare {
        val half = (width - Today.CELL_GAP) / 2
        return TodayLayout.Bare(WidgetText.CAPTION, Cells(half, half), bareLine())
    }

    private fun bareLine(): String {
        val texts = todayLines + context.getString(R.string.widget_today_title)
        return fit.pick(width, WidgetText.CAPTION, *texts.toTypedArray())
    }
}

/** Full figures wherever any arrangement fits them; the short cost only where none does (`NT$5.8K`). */
private fun fitted(
    view: TodayView.Usage,
    size: DpSize,
    fit: TextFit,
    context: Context,
    refresh: Boolean,
): Pair<TodayView.Usage, TodayLayout> {
    TodayFit(view, size, fit, context, refresh).layout()?.let { return view to it }
    val short = view.copy(today = view.today.shortened(), month = view.month.shortened())
    val shortFit = TodayFit(short, size, fit, context, refresh)
    return short to (shortFit.layout() ?: shortFit.squeezed())
}

/** The app's today strip at widget scale on paper; this month's figures join it where there is height. */
@Composable
internal fun TodayContent(view: TodayView, onTap: Action, refresh: RefreshControl? = null) {
    val size = LocalSize.current
    val context = LocalContext.current
    when (view) {
        is TodayView.Message -> Box(widgetRoot(WidgetColors.paper, view.message.description, onTap)) {
            SizedMessage(view.message.title, view.message.body, size, WidgetColors.ink, WidgetColors.inkMuted)
        }

        is TodayView.Usage -> {
            val (shown, layout) = fitted(view, size, TextFit(context), context, refresh != null)
            val month = layout is TodayLayout.Board && layout.month
            val description = listOfNotNull(
                view.todaySpoken,
                view.monthSpoken.takeIf { month },
                view.freshness.spoken,
            ).joinToString(" ")
            Box(widgetRoot(WidgetColors.paper, description, onTap)) {
                Box(
                    GlanceModifier.fillMaxSize().padding(Today.PADDING),
                    contentAlignment = if (month) Alignment.TopStart else Alignment.CenterStart,
                ) {
                    when (layout) {
                        is TodayLayout.Board -> Board(shown, layout, context)
                        is TodayLayout.Line -> Line(shown, layout)
                        is TodayLayout.Bare -> Bare(shown, layout)
                    }
                }
                if (refresh != null && layout is TodayLayout.Board && layout.refresh) {
                    RefreshCorner(refresh, Alignment.TopEnd, WidgetColors.ink, WidgetColors.inkMuted)
                }
            }
        }
    }
}

@Composable
private fun Board(view: TodayView.Usage, layout: TodayLayout.Board, context: Context) {
    val cells = layout.cells
    Column(GlanceModifier.fillMaxWidth()) {
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Cell(view.today.tokens, layout.labels.tokens, layout.figure, cells.tokens)
            Spacer(GlanceModifier.width(Today.CELL_GAP))
            Cell(view.today.cost, layout.labels.cost, layout.figure, cells.cost)
        }
        layout.labels.stamp?.let {
            Spacer(GlanceModifier.height(Today.STAMP_GAP))
            StampLine(it, view.freshness.amber, WidgetColors.inkMuted, WidgetColors.stale)
        }
        if (layout.month) {
            Spacer(GlanceModifier.height(Today.SECTION_GAP))
            Hairline()
            Spacer(GlanceModifier.height(Today.SECTION_GAP))
            Caption(context.getString(R.string.period_month), WidgetColors.ink)
            Row(GlanceModifier.fillMaxWidth()) {
                MonthFigure(view.month.tokens, cells.tokens)
                Spacer(GlanceModifier.width(Today.CELL_GAP))
                MonthFigure(view.month.cost, cells.cost)
            }
        }
    }
}

@Composable
private fun Line(view: TodayView.Usage, layout: TodayLayout.Line) {
    Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Cell(view.today.tokens, layout.labels.tokens, layout.figure)
        Spacer(GlanceModifier.width(Today.CELL_GAP))
        Cell(view.today.cost, layout.labels.cost, layout.figure)
        Spacer(GlanceModifier.defaultWeight())
        layout.labels.stamp?.let { StampLine(it, view.freshness.amber, WidgetColors.inkMuted, WidgetColors.stale) }
    }
}

@Composable
private fun Bare(view: TodayView.Usage, layout: TodayLayout.Bare) {
    Column(GlanceModifier.fillMaxWidth()) {
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Figure(view.today.tokens, layout.figure, GlanceModifier.width(layout.cells.tokens))
            Spacer(GlanceModifier.width(Today.CELL_GAP))
            Figure(view.today.cost, layout.figure)
            if (view.freshness.amber) {
                Spacer(GlanceModifier.width(WidgetSpace.MARK_GAP))
                Square(WidgetColors.stale, GlanceModifier.padding(top = WidgetMarks.FIGURE_SQUARE_DROP))
            }
        }
        Caption(layout.line, if (view.freshness.amber) WidgetColors.stale else WidgetColors.inkMuted)
    }
}

@Composable
private fun Cell(figure: String, caption: String, size: TextUnit, width: Dp? = null) {
    Column(if (width != null) GlanceModifier.width(width) else GlanceModifier) {
        Figure(figure, size)
        Caption(caption, WidgetColors.inkMuted)
    }
}

@Composable
private fun Figure(figure: String, size: TextUnit, modifier: GlanceModifier = GlanceModifier) {
    Text(figure, modifier = modifier, style = widgetStyle(WidgetColors.ink, size, FontWeight.Medium), maxLines = 1)
}

@Composable
private fun MonthFigure(figure: String, width: Dp) {
    Text(
        figure,
        modifier = GlanceModifier.width(width),
        style = widgetStyle(WidgetColors.ink, WidgetText.CAPTION, FontWeight.Medium),
        maxLines = 1,
    )
}
