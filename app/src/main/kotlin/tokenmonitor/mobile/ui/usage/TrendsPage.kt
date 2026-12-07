package tokenmonitor.mobile.ui.usage

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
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
import tokenmonitor.mobile.ui.common.PageMargin
import tokenmonitor.mobile.ui.common.SectionHeading
import tokenmonitor.mobile.ui.common.UNKNOWN
import tokenmonitor.mobile.ui.common.connectionMessage
import tokenmonitor.mobile.ui.common.moneyText
import tokenmonitor.mobile.ui.common.spokenAs
import tokenmonitor.mobile.ui.common.tokensText
import tokenmonitor.mobile.ui.common.unknownSpoken
import tokenmonitor.mobile.ui.overview.SwitchOption
import tokenmonitor.mobile.ui.overview.periodLabel
import tokenmonitor.mobile.ui.theme.Station
import java.text.NumberFormat
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

private object TrendsLayout {
    val RULE = 2.dp
    const val COST_WEIGHT = 1.3f
    const val ONE_DECIMAL_BELOW = 10.0
}

/** Where the Trends page's switches lead; a day opens its detail. */
internal class TrendActions(
    val onRange: (TrendRange) -> Unit,
    val onMetric: (RankMetric) -> Unit,
    val onDay: (LocalDate) -> Unit,
)

/**
 * The Trends page: the range's daily bars with its totals as the metric switch, the year calendar with active
 * days and streaks, both from the hub's History as sent, then the average output speed of each period from the
 * snapshot. History that has not arrived, or that this hub does not keep, is a sentence in place of the first two.
 */
internal fun LazyListScope.trendsPage(page: UsagePage, state: HistoryState, actions: TrendActions) {
    val history = state.history
    val days = history?.daily
    val reason = state.failure
    when {
        history == null && state.unsupported -> item(key = "trends-note") {
            Note(stringResource(R.string.trends_unsupported))
        }

        history == null && reason != null && !state.loading -> item(key = "trends-note") {
            Note(stringResource(R.string.trends_failed, connectionMessage(reason)))
        }

        history == null -> item(key = "trends-note") { Note(stringResource(R.string.trends_loading)) }

        days.isNullOrEmpty() -> item(key = "trends-note") { Note(stringResource(R.string.trends_no_daily)) }

        else -> {
            if (reason != null) item(key = "trends-stale") { Note(stringResource(R.string.trends_stale)) }
            daily(page, history, actions)
            year(page, history, actions)
        }
    }
    speeds(page)
}

private fun LazyListScope.daily(page: UsagePage, history: History, actions: TrendActions) {
    val display = page.display
    val end = Trends.end(history, today(page))
    val days = Trends.days(history, display.trendRange, end)
    val totals = Trends.totals(days)
    item(key = "daily-heading") { RangeHeading(display.trendRange, actions.onRange) }
    item(key = "daily-metrics") { MetricCells(totals, display, actions.onMetric) }
    item(key = "daily-bars") {
        if (days.none { it.usage != null }) {
            Note(stringResource(R.string.trends_no_usage))
        } else {
            DailyBars(days, display.trendMetric, display, actions.onDay)
        }
    }
}

private fun LazyListScope.year(page: UsagePage, history: History, actions: TrendActions) {
    val display = page.display
    val today = today(page)
    val end = Trends.end(history, today)
    val months = Trends.months(end)
    val activity = Trends.activity(Trends.span(history, months.first().atDay(1), end))
    val start = history.firstDay
    item(key = "year-heading") { SectionHeading(stringResource(R.string.trends_year)) }
    if (start != null && start.isAfter(months.first().atDay(1))) {
        item(key = "year-begins") {
            val locale = LocalConfiguration.current.locales[0]
            Note(stringResource(R.string.trends_history_begins, start.format(dateFormat(locale, "yMMMd"))))
        }
    }
    item(key = "year-calendar") {
        YearCalendar(history, months, display.trendMetric, CalendarView(start, end, today, display), actions.onDay)
    }
    item(key = "year-activity") {
        val count = NumberFormat.getIntegerInstance(LocalConfiguration.current.locales[0])
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = PageMargin, end = PageMargin, top = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            val cell = Modifier.weight(1f)
            FigureCell(count.format(activity.activeDays), stringResource(R.string.trends_active_days), cell)
            FigureCell(daysText(activity.currentStreak), stringResource(R.string.trends_current_streak), cell)
            FigureCell(daysText(activity.longestStreak), stringResource(R.string.trends_longest_streak), cell)
        }
    }
}

/** Each period's average output speed, or one sentence when the hub reported none of them. */
private fun LazyListScope.speeds(page: UsagePage) {
    val periods = page.snapshot.periods
    val speeds = RankPeriod.entries.associateWith { OutputSpeed.period(Rankings.period(periods, it)) }
    item(key = "speed-heading") { SectionHeading(stringResource(R.string.trends_speed)) }
    if (speeds.values.all { it == null }) {
        item(key = "speed-unknown") { Note(stringResource(R.string.trends_speed_unknown)) }
        return
    }
    item(key = "speed-cells") {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = PageMargin),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            speeds.forEach { (period, speed) ->
                FigureCell(speedText(speed), periodLabel(period), Modifier.weight(1f))
            }
        }
    }
    item(key = "speed-note") { Note(stringResource(R.string.trends_speed_note)) }
}

@Composable
private fun daysText(days: Int): String = pluralStringResource(R.plurals.trends_days, days, days)

/** "52 tok/s", one decimal below ten so a slow model does not read as a round figure; unknown as a dash. */
@Composable
internal fun speedText(speed: Double?): String {
    speed ?: return UNKNOWN
    val locale = LocalConfiguration.current.locales[0]
    val figure = if (speed < TrendsLayout.ONE_DECIMAL_BELOW) {
        NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = 1 }.format(speed)
    } else {
        NumberFormat.getIntegerInstance(locale).format(speed.roundToInt())
    }
    return stringResource(R.string.trends_speed_value, figure)
}

/** The "Daily" heading with the range switch on its baseline, as the period switch sits on other headings. */
@Composable
private fun RangeHeading(range: TrendRange, onRange: (TrendRange) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = PageMargin, end = PageMargin - 8.dp, top = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.trends_daily),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        Row(Modifier.selectableGroup()) {
            TrendRange.entries.forEach { option ->
                SwitchOption(stringResource(rangeLabel(option)), option == range) { onRange(option) }
            }
        }
    }
}

private fun rangeLabel(range: TrendRange): Int = when (range) {
    TrendRange.Week -> R.string.trends_range_week
    TrendRange.Month -> R.string.trends_range_month
    TrendRange.Quarter -> R.string.trends_range_quarter
}

/**
 * The range's tokens and cost as the today strip sets them, doubling as the metric switch: the chosen figure in ink
 * over the switch's 2 dp rule, the other muted.
 */
@Composable
private fun MetricCells(totals: SpanTotals, display: DisplaySettings, onMetric: (RankMetric) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .selectableGroup()
            .padding(start = PageMargin, end = PageMargin, top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        MetricCell(
            tokensText(totals.tokens, display.units),
            stringResource(R.string.usage_caption_tokens),
            display.trendMetric == RankMetric.Tokens,
            Modifier.weight(1f),
        ) { onMetric(RankMetric.Tokens) }
        MetricCell(
            moneyText(totals.costUsd, display),
            stringResource(R.string.usage_caption_cost),
            display.trendMetric == RankMetric.Cost,
            Modifier.weight(TrendsLayout.COST_WEIGHT),
        ) { onMetric(RankMetric.Cost) }
    }
}

@Composable
private fun MetricCell(value: String, caption: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        modifier
            .heightIn(min = 48.dp)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick),
    ) {
        Column(
            Modifier
                .padding(bottom = 10.dp)
                .drawBehind {
                    if (selected) {
                        val rule = TrendsLayout.RULE.toPx()
                        drawRect(ink, Offset(0f, size.height + rule * 2), Size(size.width, rule))
                    }
                },
        ) {
            BasicText(
                value,
                modifier = Modifier.spokenAs(unknownSpoken(value)),
                style = Station.figures.row.copy(color = if (selected) ink else muted),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = Station.figures.inline.fontSize,
                    maxFontSize = Station.figures.row.fontSize,
                ),
            )
            Text(caption, style = MaterialTheme.typography.bodySmall, color = muted)
        }
    }
}

/** The phone's calendar day; History's own days may run a day ahead of it. */
private fun today(page: UsagePage): LocalDate = page.now.atZone(ZoneId.systemDefault()).toLocalDate()
