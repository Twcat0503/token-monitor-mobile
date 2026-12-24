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
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import tokenmonitor.mobile.R

private object Strip {
    /** Around the leading block, whose 20 dp corners then follow the widget's own. */
    val MARGIN: Dp = 8.dp
    val PADDING: Dp = 12.dp
    val SIDE: Dp = 20.dp
    val CELL_GAP: Dp = 16.dp
    val ABOVE_COUNT: Dp = 8.dp
    const val COST_WEIGHT = 1.3f
}

/**
 * One strip column: its figure, its full and short captions, its share of spare room, the stale mark.
 * [shortFigure] replaces [figure] only where the strip fits no full figure (`NT$5.8K`).
 */
private data class StripColumn(
    val figure: String,
    val captions: List<String>,
    val weight: Float,
    val staleMark: Boolean,
    val shortFigure: String = figure,
)

/** One strip cell: the figure, the caption that fits, and the cell's width. */
private data class StripCell(val figure: String, val caption: String, val width: Dp, val staleMark: Boolean)

private data class SummaryPlan(val band: Dp, val cells: List<StripCell>, val figure: TextUnit, val countLine: Boolean)

/**
 * Cells as wide as their widest text, the spare room shared by weight as in the app's strip: full captions and
 * the larger figure first, then short captions that still say "today", then the caption-size figure; the short
 * figures go through the same steps only once no full figure fits.
 */
private fun cells(columns: List<StripColumn>, width: Dp, fit: TextFit): Pair<List<StripCell>, TextUnit> {
    val room = width - Strip.CELL_GAP * (columns.size - 1)
    val weights = columns.sumOf { it.weight.toDouble() }.toFloat()
    for (short in listOf(false, true)) {
        for (caption in 0..1) {
            for (step in listOf(WidgetText.STRIP, WidgetText.CAPTION)) {
                val needs = columns.map {
                    val mark = if (it.staleMark) WidgetMarks.SIGN + WidgetSpace.MARK_GAP else 0.dp
                    maxOf(
                        fit.width(it.shown(short), step, medium = true) + mark,
                        fit.width(it.captions[caption], WidgetText.CAPTION),
                    )
                }
                val spare = room - needs.fold(0.dp) { sum, need -> sum + need }
                if (spare >= 0.dp) {
                    return columns.mapIndexed { index, column ->
                        StripCell(
                            column.shown(short),
                            column.captions[caption],
                            needs[index] + spare * (column.weight / weights),
                            column.staleMark,
                        )
                    } to step
                }
            }
        }
    }
    return columns.map {
        StripCell(it.shortFigure, it.captions[1], room * (it.weight / weights), it.staleMark)
    } to WidgetText.CAPTION
}

private fun StripColumn.shown(short: Boolean) = if (short) shortFigure else figure

/**
 * The strip takes the height its figures need; the count line joins it only where the band above still keeps the
 * window's identity line, since which window the figure belongs to matters more than a repeated device count.
 */
private fun plan(view: SummaryView.Summary, size: DpSize, fit: TextFit, context: Context): SummaryPlan {
    val stale = view.staleDevices > 0
    val columns = listOfNotNull(
        StripColumn(
            view.today.tokens,
            listOf(context.getString(R.string.strip_tokens_today), context.getString(R.string.widget_tokens_today)),
            1f,
            staleMark = false,
        ),
        StripColumn(
            view.today.cost,
            listOf(context.getString(R.string.strip_cost_today), context.getString(R.string.widget_cost_today)),
            Strip.COST_WEIGHT,
            staleMark = false,
            shortFigure = view.today.shortCost,
        ),
        view.reporting?.let {
            StripColumn(
                it,
                listOf(context.getString(R.string.strip_reporting), context.getString(R.string.widget_reporting)),
                1f,
                staleMark = stale,
            )
        },
    )
    val (cells, figure) = cells(columns, size.width - Strip.SIDE * 2, fit)
    val strip = Strip.MARGIN + Strip.PADDING * 2 + fit.line(figure) + fit.line(WidgetText.CAPTION)
    val count = Strip.ABOVE_COUNT + fit.line(WidgetText.CAPTION)
    val countLine = stale && size.height - strip - count >= identityPanelHeight(fit)
    return SummaryPlan(size.height - strip - (if (countLine) count else 0.dp), cells, figure, countLine)
}

@Composable
internal fun SummaryContent(view: SummaryView, onTap: Action, refresh: RefreshControl? = null) {
    val size = LocalSize.current
    val context = LocalContext.current
    when (view) {
        is SummaryView.Message -> Box(widgetRoot(WidgetColors.lead, view.message.description, onTap)) {
            SizedMessage(view.message.title, view.message.body, size, WidgetColors.lead)
        }

        is SummaryView.Summary -> {
            val plan = plan(view, size, TextFit(context), context)
            val block = DpSize(size.width - Strip.MARGIN * 2, plan.band)
            val ground = (view.window as? SingleWindowView.Window)?.ground ?: WidgetColors.lead
            Column(widgetRoot(WidgetColors.sheet, view.description, onTap)) {
                Box(GlanceModifier.padding(start = Strip.MARGIN, top = Strip.MARGIN, end = Strip.MARGIN)) {
                    Box(
                        GlanceModifier
                            .width(block.width)
                            .height(block.height)
                            .filled(R.drawable.widget_block, ground.container),
                    ) {
                        when (val window = view.window) {
                            is SingleWindowView.Window -> WindowPanel(window, block, refresh)
                            is SingleWindowView.Message -> SizedMessage(window.title, window.body, block, ground)
                        }
                    }
                }
                Column(GlanceModifier.fillMaxWidth().padding(horizontal = Strip.SIDE, vertical = Strip.PADDING)) {
                    Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                        plan.cells.forEachIndexed { index, cell ->
                            if (index > 0) Spacer(GlanceModifier.width(Strip.CELL_GAP))
                            Cell(cell, plan.figure)
                        }
                    }
                    if (plan.countLine) {
                        Spacer(GlanceModifier.height(Strip.ABOVE_COUNT))
                        StampLine(
                            context.resources.getQuantityString(
                                R.plurals.overview_stale_many,
                                view.staleDevices,
                                view.staleDevices,
                            ),
                            stale = true,
                            WidgetColors.sheet,
                        )
                    }
                }
            }
        }
    }
}

/** A strip cell; the devices cell leads its figure with the amber sign while any device has stopped reporting. */
@Composable
private fun Cell(cell: StripCell, figure: TextUnit) {
    Column(GlanceModifier.width(cell.width)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (cell.staleMark) {
                Sign(WidgetColors.sheet.amber, GlanceModifier.padding(top = WidgetMarks.FIGURE_SIGN_DROP))
                Spacer(GlanceModifier.width(WidgetSpace.MARK_GAP))
            }
            Text(cell.figure, style = widgetStyle(WidgetColors.sheet.ink, figure, FontWeight.Medium), maxLines = 1)
        }
        Caption(cell.caption, WidgetColors.sheet.muted)
    }
}
