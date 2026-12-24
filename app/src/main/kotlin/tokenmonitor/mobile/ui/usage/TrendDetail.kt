package tokenmonitor.mobile.ui.usage

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.model.History
import tokenmonitor.mobile.core.prefs.RankMetric
import tokenmonitor.mobile.core.summary.TrendDay
import tokenmonitor.mobile.core.summary.TrendKind
import tokenmonitor.mobile.core.summary.TrendParts
import tokenmonitor.mobile.core.summary.TrendRange
import tokenmonitor.mobile.core.summary.Trends
import tokenmonitor.mobile.data.DisplaySettings
import tokenmonitor.mobile.ui.HistoryState
import tokenmonitor.mobile.ui.common.Caption
import tokenmonitor.mobile.ui.common.Fact
import tokenmonitor.mobile.ui.common.FactGroup
import tokenmonitor.mobile.ui.common.QuietLine
import tokenmonitor.mobile.ui.common.Segment
import tokenmonitor.mobile.ui.common.SheetMargin
import tokenmonitor.mobile.ui.common.connectionMessage
import tokenmonitor.mobile.ui.common.percentText
import tokenmonitor.mobile.ui.overview.MoreSegment
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs

private object RangeParts {
    /** Rows of a range's tools or models before "Show all", as the Overview starts with. */
    const val SHOWN = 5
    const val ONE_PERCENT = 0.01
}

/** Where the switches of a chart by day lead; a day opens its detail. */
class TrendActions(
    val onRange: (TrendRange) -> Unit,
    val onMetric: (RankMetric) -> Unit,
    val onDay: (LocalDate) -> Unit,
)

/** Which of a range's lists show every row. */
internal class OpenLists(val open: Set<TrendKind>, val onToggle: (TrendKind) -> Unit)

/** Why there is no History to draw yet, or null when there is. */
@Composable
internal fun historyNote(state: HistoryState): String? {
    val reason = state.failure
    return when {
        state.history != null ->
            stringResource(R.string.trends_no_daily).takeIf { state.history.daily.isNullOrEmpty() }

        state.unsupported -> stringResource(R.string.trends_unsupported)

        reason != null && !state.loading -> stringResource(R.string.trends_failed, connectionMessage(reason))

        else -> stringResource(R.string.trends_loading)
    }
}

/** The phone's calendar day; History's own days may run a day ahead of it. */
internal fun phoneDay(now: Instant): LocalDate = now.atZone(ZoneId.systemDefault()).toLocalDate()

/** The range [display] asks for up to today, and as many days before it when History reaches that far. */
internal class RangeDays(val days: List<TrendDay>, val before: List<TrendDay>?) {
    fun only(kind: TrendKind, name: String) =
        RangeDays(TrendParts.only(days, kind, name), before?.let { TrendParts.only(it, kind, name) })

    companion object {
        fun of(history: History, range: TrendRange, now: Instant): RangeDays {
            val days = Trends.days(history, range, Trends.end(history, phoneDay(now)))
            return RangeDays(days, Trends.before(history, days))
        }
    }
}

/** The range switch, the range's tokens and cost as the metric switch, how it compares, and a bar for each day. */
internal fun LazyListScope.rangeChart(range: RangeDays, display: DisplaySettings, actions: TrendActions) {
    val metric = display.trendMetric
    item(key = "daily-heading") { RangeHeading(display.trendRange, actions.onRange) }
    item(key = "daily-metrics") { MetricCells(Trends.totals(range.days), display, actions.onMetric) }
    item(key = "daily-bars") { Segment(1, 2) { RangeBars(range, metric, display, actions.onDay) } }
}

/** How the range compares with the one before it, over a bar for each of its days. */
@Composable
internal fun RangeBars(range: RangeDays, metric: RankMetric, display: DisplaySettings, onDay: (LocalDate) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        ChangeLine(range, metric)
        if (range.days.none { it.usage != null }) {
            Text(
                stringResource(R.string.trends_no_usage),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            DailyBars(range.days, metric, display, onDay)
        }
    }
}

/** "12% more than the 30 days before", in words so that neither direction reads as good or bad. */
@Composable
private fun ChangeLine(range: RangeDays, metric: RankMetric) {
    val change = range.before?.let { Trends.change(range.days, it, metric) } ?: return
    val count = range.days.size
    val size = percentText(abs(change))
    val text = when {
        abs(change) < RangeParts.ONE_PERCENT -> stringResource(R.string.trends_change_same, count)
        change > 0 -> stringResource(R.string.trends_change_more, size, count)
        else -> stringResource(R.string.trends_change_less, size, count)
    }
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 4.dp),
    )
}

/** The range's tools, then its models, the first few until "Show all"; each opens its own days. */
internal fun LazyListScope.rangeParts(range: RangeDays, page: UsagePage, lists: OpenLists) {
    if (range.days.none { it.usage != null }) return
    val metric = page.display.trendMetric
    TrendKind.entries.forEach { kind ->
        val rows = TrendParts.parts(range.days, kind, metric)?.let { visible(it, page.display) }
        val open = kind in lists.open
        val key = "range-${kind.name}"
        val capped = rows != null && rows.size > RangeParts.SHOWN
        val shown = if (open) rows else rows?.take(RangeParts.SHOWN)
        rankingList(
            when (kind) {
                TrendKind.Tool ->
                    RankingList(key, R.string.overview_tools, tool = true, R.string.day_tools_unknown)

                TrendKind.Model ->
                    RankingList(key, R.string.overview_models, tool = false, R.string.day_models_unknown)
            },
            shown,
            page.display,
            continues = capped,
        ) { page.open(if (kind == TrendKind.Tool) UsageTarget.Kind.ToolTrend else UsageTarget.Kind.ModelTrend, it) }
        if (rows != null && shown != null && capped) {
            item(key = "$key-all") { MoreSegment(shown.size + 1, rows.size, open) { lists.onToggle(kind) } }
        }
    }
}

/** One tool's or model's days: the range chart with only its part, then its share, active days and busiest day. */
internal fun LazyListScope.trendDetail(page: DetailPage, kind: TrendKind) {
    val history = page.history.history
    if (history?.daily.isNullOrEmpty()) {
        item(key = "note") { historyNote(page.history)?.let { QuietLine(it) } }
        return
    }
    val display = page.display
    val whole = RangeDays.of(history, display.trendRange, page.now)
    val part = whole.only(kind, page.target.name)
    rangeChart(part, display, page.trends)
    if (part.days.none { it.usage != null }) return
    item(key = "facts") { TrendFacts(whole.days, part.days, display) }
    if (whole.days.any { day -> day.usage?.let { TrendParts.parts(it, kind, display.trendMetric) == null } == true }) {
        item(key = "unsplit") { QuietLine(stringResource(R.string.trends_partly_split)) }
    }
}

@Composable
private fun TrendFacts(whole: List<TrendDay>, part: List<TrendDay>, display: DisplaySettings) {
    val metric = display.trendMetric
    val locale = LocalConfiguration.current.locales[0]
    val format = remember(locale) { dateFormat(locale, "MMMEd") }
    val total = whole.sumOf { Trends.value(it.usage, metric) ?: 0.0 }
    val own = part.sumOf { Trends.value(it.usage, metric) ?: 0.0 }
    val busiest = part.maxByOrNull { Trends.value(it.usage, metric) ?: 0.0 }
    val facts = buildList {
        if (total > 0) add(Fact(R.string.trends_share, shareText(own / total), figure = true))
        val active = Trends.activity(part).activeDays
        add(Fact(R.string.trends_active_days, stringResource(R.string.usage_of, "$active", "${part.size}"), true))
        busiest?.takeIf { own > 0 }?.let {
            val figure = metricText(Trends.value(it.usage, metric) ?: 0.0, metric, display)
            add(Fact(R.string.trends_busiest, it.date.format(format) + Caption.SEPARATOR + figure, figure = true))
        }
    }
    FactGroup(facts, Modifier.padding(top = SheetMargin))
}
