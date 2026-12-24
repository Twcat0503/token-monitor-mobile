package tokenmonitor.mobile.ui.usage

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.unit.dp
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.model.History
import tokenmonitor.mobile.core.prefs.RankMetric
import tokenmonitor.mobile.core.prefs.RankPeriod
import tokenmonitor.mobile.core.summary.OutputSpeed
import tokenmonitor.mobile.core.summary.Rankings
import tokenmonitor.mobile.core.summary.SpanTotals
import tokenmonitor.mobile.core.summary.TrendRange
import tokenmonitor.mobile.core.summary.Trends
import tokenmonitor.mobile.data.DisplaySettings
import tokenmonitor.mobile.ui.HistoryState
import tokenmonitor.mobile.ui.common.FigureCell
import tokenmonitor.mobile.ui.common.HeadingWithSwitch
import tokenmonitor.mobile.ui.common.Panel
import tokenmonitor.mobile.ui.common.QuietLine
import tokenmonitor.mobile.ui.common.SectionHeading
import tokenmonitor.mobile.ui.common.Segment
import tokenmonitor.mobile.ui.common.SegmentGap
import tokenmonitor.mobile.ui.common.SegmentPadding
import tokenmonitor.mobile.ui.common.SheetMargin
import tokenmonitor.mobile.ui.common.moneyText
import tokenmonitor.mobile.ui.common.segmentColors
import tokenmonitor.mobile.ui.common.speedText
import tokenmonitor.mobile.ui.common.spokenAs
import tokenmonitor.mobile.ui.common.tileShapes
import tokenmonitor.mobile.ui.common.tokensText
import tokenmonitor.mobile.ui.common.unknownSpoken
import tokenmonitor.mobile.ui.overview.periodLabel
import tokenmonitor.mobile.ui.theme.Look
import java.text.NumberFormat

private object TrendsLayout {
    const val COST_WEIGHT = 1.3f
}

/**
 * The Trends page: the range's daily bars with its totals as the metric switch, the range's tools and models, the
 * year calendar with active days and streaks, all from the hub's History as sent, then the average output speed of
 * each period from the snapshot. History that has not arrived, or that this hub does not keep, is a sentence in
 * place of all but the speeds.
 */
internal fun LazyListScope.trendsPage(page: UsagePage, state: HistoryState, actions: TrendActions, lists: OpenLists) {
    val history = state.history
    if (history?.daily.isNullOrEmpty()) {
        item(key = "trends-note") { historyNote(state)?.let { QuietLine(it) } }
    } else {
        if (state.failure != null) item(key = "trends-stale") { QuietLine(stringResource(R.string.trends_stale)) }
        val range = RangeDays.of(history, page.display.trendRange, page.now)
        rangeChart(range, page.display, actions)
        rangeParts(range, page, lists)
        year(page, history, actions)
    }
    speeds(page)
}

private fun LazyListScope.year(page: UsagePage, history: History, actions: TrendActions) {
    val display = page.display
    val today = phoneDay(page.now)
    val end = Trends.end(history, today)
    val months = Trends.months(end)
    val activity = Trends.activity(Trends.span(history, months.first().atDay(1), end))
    val start = history.firstDay
    item(key = "year-heading") { SectionHeading(stringResource(R.string.trends_year)) }
    if (start != null && start.isAfter(months.first().atDay(1))) {
        item(key = "year-begins") {
            val locale = LocalConfiguration.current.locales[0]
            QuietLine(stringResource(R.string.trends_history_begins, start.format(dateFormat(locale, "yMMMd"))))
        }
    }
    item(key = "year-calendar") {
        Segment(0, 2) {
            YearCalendar(history, months, display.trendMetric, CalendarView(start, end, today, display), actions.onDay)
        }
    }
    item(key = "year-activity") {
        val count = NumberFormat.getIntegerInstance(LocalConfiguration.current.locales[0])
        Segment(1, 2) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                val cell = Modifier.weight(1f)
                FigureCell(count.format(activity.activeDays), stringResource(R.string.trends_active_days), cell)
                FigureCell(daysText(activity.currentStreak), stringResource(R.string.trends_current_streak), cell)
                FigureCell(daysText(activity.longestStreak), stringResource(R.string.trends_longest_streak), cell)
            }
        }
    }
}

/** Each period's average output speed, or one sentence when the hub reported none of them. */
private fun LazyListScope.speeds(page: UsagePage) {
    val periods = page.snapshot.periods
    val speeds = RankPeriod.entries.associateWith { OutputSpeed.period(Rankings.period(periods, it)) }
    item(key = "speed-heading") { SectionHeading(stringResource(R.string.trends_speed)) }
    if (speeds.values.all { it == null }) {
        item(key = "speed-unknown") { QuietLine(stringResource(R.string.trends_speed_unknown)) }
        return
    }
    item(key = "speed-cells") {
        Panel {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                speeds.forEach { (period, speed) ->
                    FigureCell(speedText(speed), periodLabel(period), Modifier.weight(1f))
                }
            }
        }
    }
    item(key = "speed-note") { QuietLine(stringResource(R.string.trends_speed_note)) }
}

@Composable
private fun daysText(days: Int): String = pluralStringResource(R.plurals.trends_days, days, days)

/** The "Daily" heading with the switch for the range. */
@Composable
internal fun RangeHeading(range: TrendRange, onRange: (TrendRange) -> Unit) {
    HeadingWithSwitch(
        stringResource(R.string.trends_daily),
        TrendRange.entries,
        range,
        { stringResource(rangeLabel(it)) },
        onRange,
    )
}

private fun rangeLabel(range: TrendRange): Int = when (range) {
    TrendRange.Week -> R.string.trends_range_week
    TrendRange.Month -> R.string.trends_range_month
    TrendRange.Quarter -> R.string.trends_range_quarter
}

/**
 * The range's tokens and cost, doubling as the switch for what the bars measure: two joined segments on top of the
 * chart's own, the chosen one in the selected tone with every corner rounded.
 */
@Composable
internal fun MetricCells(totals: SpanTotals, display: DisplaySettings, onMetric: (RankMetric) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(horizontal = SheetMargin)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(SegmentGap),
    ) {
        MetricCell(
            tokensText(totals.tokens, display.units),
            stringResource(R.string.usage_caption_tokens),
            display.trendMetric == RankMetric.Tokens,
            tileShapes(first = true),
            Modifier.weight(1f),
        ) { onMetric(RankMetric.Tokens) }
        MetricCell(
            moneyText(totals.costUsd, display),
            stringResource(R.string.usage_caption_cost),
            display.trendMetric == RankMetric.Cost,
            tileShapes(first = false),
            Modifier.weight(TrendsLayout.COST_WEIGHT),
        ) { onMetric(RankMetric.Cost) }
    }
}

@Composable
private fun MetricCell(
    value: String,
    caption: String,
    selected: Boolean,
    shapes: ListItemShapes,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val muted = if (selected) scheme.onSecondaryContainer else scheme.onSurfaceVariant
    SegmentedListItem(
        selected = selected,
        onClick = onClick,
        shapes = shapes,
        modifier = modifier.fillMaxHeight(),
        colors = segmentColors(Look.tones.inset),
        contentPadding = SegmentPadding,
    ) {
        Column {
            BasicText(
                value,
                modifier = Modifier.spokenAs(unknownSpoken(value)),
                style = Look.figures.row.copy(color = muted),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = Look.figures.inline.fontSize,
                    maxFontSize = Look.figures.row.fontSize,
                ),
            )
            Text(caption, style = MaterialTheme.typography.bodySmall, color = muted)
        }
    }
}
