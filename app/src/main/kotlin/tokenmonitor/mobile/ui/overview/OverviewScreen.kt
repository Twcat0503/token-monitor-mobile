package tokenmonitor.mobile.ui.overview

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.model.PeriodSummary
import tokenmonitor.mobile.core.model.StatsSnapshot
import tokenmonitor.mobile.core.prefs.OverviewSection
import tokenmonitor.mobile.core.prefs.QuotaStyle
import tokenmonitor.mobile.core.prefs.RankMetric
import tokenmonitor.mobile.core.prefs.RankPeriod
import tokenmonitor.mobile.core.summary.AccountLabels
import tokenmonitor.mobile.core.summary.DeviceHealth
import tokenmonitor.mobile.core.summary.Projects
import tokenmonitor.mobile.core.summary.QuotaRow
import tokenmonitor.mobile.core.summary.QuotaSummary
import tokenmonitor.mobile.core.summary.RankRow
import tokenmonitor.mobile.core.summary.Rankings
import tokenmonitor.mobile.core.summary.Sessions
import tokenmonitor.mobile.core.summary.TrendRange
import tokenmonitor.mobile.core.summary.Trends
import tokenmonitor.mobile.data.DisplaySettings
import tokenmonitor.mobile.ui.HistoryState
import tokenmonitor.mobile.ui.common.FigureCell
import tokenmonitor.mobile.ui.common.PageColumn
import tokenmonitor.mobile.ui.common.Panel
import tokenmonitor.mobile.ui.common.QuietLine
import tokenmonitor.mobile.ui.common.QuotaItem
import tokenmonitor.mobile.ui.common.SectionHeading
import tokenmonitor.mobile.ui.common.Segment
import tokenmonitor.mobile.ui.common.SheetMargin
import tokenmonitor.mobile.ui.common.SignalLine
import tokenmonitor.mobile.ui.common.durationText
import tokenmonitor.mobile.ui.common.figureColumnWidth
import tokenmonitor.mobile.ui.common.leadPaneWidth
import tokenmonitor.mobile.ui.common.moneyText
import tokenmonitor.mobile.ui.common.spokenAs
import tokenmonitor.mobile.ui.common.tokensText
import tokenmonitor.mobile.ui.common.unknownSpoken
import tokenmonitor.mobile.ui.common.widestWidth
import tokenmonitor.mobile.ui.theme.Look
import tokenmonitor.mobile.ui.usage.RangeBars
import tokenmonitor.mobile.ui.usage.RangeDays
import tokenmonitor.mobile.ui.usage.SessionList
import tokenmonitor.mobile.ui.usage.Totals
import tokenmonitor.mobile.ui.usage.UsageTarget
import tokenmonitor.mobile.ui.usage.historyNote
import tokenmonitor.mobile.ui.usage.projectLabel
import tokenmonitor.mobile.ui.usage.sessionList
import tokenmonitor.mobile.ui.usage.splitsModels
import tokenmonitor.mobile.ui.usage.splitsTools
import java.time.Duration
import java.time.Instant

private object Columns {
    const val TOKEN_FIGURES = 4.3f

    /** Costs run longer than token counts (`NT$129.78`), so their strip cell gets more room. */
    const val COST_WEIGHT = 1.3f
}

/**
 * The Overview in the user's layout (Settings → Overview layout): the leading window first unless hidden, then the
 * sections in their chosen order. The freshness line always follows that window, or opens the page without it. On a
 * wide sheet it stays put beside the list instead of scrolling away above it.
 */
@Composable
fun OverviewScreen(
    snapshot: StatsSnapshot,
    now: Instant,
    display: DisplaySettings,
    status: @Composable () -> Unit,
    onOpenDevices: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    onRankPeriod: (OverviewSection, RankPeriod) -> Unit = { _, _ -> },
    onOpen: (UsageTarget) -> Unit = {},
    history: HistoryState = HistoryState(),
) {
    val layout = display.overview
    val rows = QuotaSummary.rows(snapshot, now, display.view)
    // A pinned balance has no share to lead with.
    val pinned = layout.board?.let { key -> rows.firstOrNull { key.matches(it) && it.remainingShare != null } }
    val leadRow = pinned ?: QuotaSummary.tightest(rows)
    val devices = QuotaSummary.devices(snapshot)
    val providers = snapshot.limits?.providers.orEmpty()
    val tag = { row: QuotaRow -> AccountLabels.distinguishing(row.provider, providers, display.view) }
    var expanded by rememberSaveable { mutableStateOf(emptySet<OverviewSection>()) }
    val toggle = { section: OverviewSection ->
        expanded =
            if (section in expanded) expanded - section else expanded + section
    }
    val lead = @Composable { modifier: Modifier ->
        LeadWindow(leadRow, leadRow?.let(tag), now, display, modifier)
    }
    BoxWithConstraints(modifier) {
        val pane = if (OverviewSection.Board in layout.shown) leadPaneWidth(maxWidth) else null
        val page = OverviewPage(
            snapshot = snapshot,
            history = history,
            display = display,
            devices = devices,
            windows = QuotaSummary.sorted(rows, layout.sort),
            view = { section -> SectionView(now, display, tag, section in expanded) { toggle(section) } },
            lead = lead.takeIf { pane == null },
            status = status,
            onOpenDevices = onOpenDevices,
            onRankPeriod = onRankPeriod,
            onOpen = onOpen,
        )
        Row {
            if (pane != null) LeadPane(pane, contentPadding.calculateBottomPadding(), lead)
            PageColumn(contentPadding, Modifier.weight(1f)) { padding ->
                LazyColumn(contentPadding = padding) {
                    if (OverviewSection.Board !in layout.shown) item(key = "status") { status() }
                    layout.shown.forEach { section(it, page) }
                    item(key = "end") { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }
}

/** What the Overview's sections draw from; [lead] is null where the leading window has its own pane beside the list. */
private class OverviewPage(
    val snapshot: StatsSnapshot,
    val history: HistoryState,
    val display: DisplaySettings,
    val devices: DeviceHealth,
    val windows: List<QuotaRow>,
    val view: (OverviewSection) -> SectionView,
    val lead: (@Composable (Modifier) -> Unit)?,
    val status: @Composable () -> Unit,
    val onOpenDevices: () -> Unit,
    val onRankPeriod: (OverviewSection, RankPeriod) -> Unit,
    val onOpen: (UsageTarget) -> Unit,
)

/** One section of the list. The freshness line always follows the leading window, wherever that is drawn. */
private fun LazyListScope.section(section: OverviewSection, page: OverviewPage) {
    val devices = page.devices
    when (section) {
        OverviewSection.Board -> {
            page.lead?.let { lead -> item(key = "lead") { lead(Modifier.padding(horizontal = SheetMargin)) } }
            item(key = "status") { page.status() }
        }

        OverviewSection.StaleDevices -> if (devices.stale.isNotEmpty()) {
            item(key = "stale") {
                StaleDevicesLine(devices, page.snapshot, page.view(section).now, page.onOpenDevices)
            }
        }

        OverviewSection.Windows -> if (page.windows.isNotEmpty()) windows(page.windows, page.view(section))

        OverviewSection.Today -> item(key = "today") {
            val today = page.snapshot.periods.today
            TodayStrip(today, page.display, devices.total - devices.stale.size, devices.total)
        }

        OverviewSection.Periods -> item(key = "periods") { EarlierPeriods(page.snapshot, page.display) }

        OverviewSection.Models, OverviewSection.Tools, OverviewSection.Projects -> ranking(section, page)

        OverviewSection.Sessions -> sessions(page)

        OverviewSection.Week -> week(page)
    }
}

/** The leading window beside the list on a wide sheet: it fills the height and scrolls only under large text. */
@Composable
private fun LeadPane(width: Dp, bottomInset: Dp, lead: @Composable (Modifier) -> Unit) {
    Column(
        Modifier
            .width(width)
            .fillMaxHeight()
            .verticalScroll(rememberScrollState())
            .padding(start = SheetMargin, top = SheetMargin, bottom = SheetMargin + bottomInset),
    ) {
        lead(Modifier)
    }
}

@Composable
private fun StaleDevicesLine(devices: DeviceHealth, snapshot: StatsSnapshot, now: Instant, onOpenDevices: () -> Unit) {
    val first = devices.stale.first()
    val text = if (devices.stale.size == 1) {
        val name = first.label?.value ?: stringResource(R.string.device_unnamed)
        val age = QuotaSummary.lastSeen(first, snapshot)?.let { durationText(Duration.between(it, now)) }
        if (age != null) {
            stringResource(R.string.overview_stale_one, name, age)
        } else {
            pluralStringResource(R.plurals.overview_stale_many, 1, 1)
        }
    } else {
        pluralStringResource(R.plurals.overview_stale_many, devices.stale.size, devices.stale.size)
    }
    SignalLine(text, onClick = onOpenDevices, onClickLabel = stringResource(R.string.action_open_devices))
}

/** A list cut to the user's count until it is opened; the row that opens it counts as the group's last segment. */
private class Capped<T>(val all: List<T>, limit: Int?, expanded: Boolean) {
    val isCapped = limit != null && all.size > limit
    val shown = if (limit == null || expanded) all else all.take(limit)
    val segments = shown.size + if (isCapped) 1 else 0
}

/** What a section's rows need besides the data, and whether the user opened the whole list. */
private class SectionView(
    val now: Instant,
    val display: DisplaySettings,
    val tag: (QuotaRow) -> String?,
    val expanded: Boolean,
    val onToggle: () -> Unit,
)

/** All windows in the chosen order and style as one group, capped at the chosen count until "Show all". */
private fun LazyListScope.windows(rows: List<QuotaRow>, view: SectionView) {
    val layout = view.display.overview
    val list = Capped(rows, layout.limit(OverviewSection.Windows), view.expanded)
    item(key = "windows") { SectionHeading(stringResource(R.string.overview_windows)) }
    items(list.shown.size, key = { "row-$it" }) { index ->
        val row = list.shown[index]
        val tag = view.tag(row)
        when (layout.style) {
            QuotaStyle.List -> Segment(index, list.segments, Modifier.animateItem()) {
                QuotaItem(row, view.now, view.display, showProvider = true, tag = tag)
            }

            QuotaStyle.Compact -> Segment(index, list.segments, Modifier.animateItem(), padding = LinePadding) {
                val columns = windowColumns(list.shown, view.now, view.display, short = true, tag = view.tag)
                CompactQuotaRow(row, view.now, view.display, tag, columns)
            }

            QuotaStyle.Text -> Segment(index, list.segments, Modifier.animateItem(), padding = LinePadding) {
                val columns = windowColumns(list.shown, view.now, view.display, short = false)
                TextQuotaRow(row, view.now, view.display, tag, columns)
            }
        }
    }
    if (list.isCapped) item(key = "rows-all") { MoreSegment(list.segments, rows.size, view.expanded, view.onToggle) }
}

/** A ranking of models, tools or projects for the period chosen on the section itself. */
private fun LazyListScope.ranking(section: OverviewSection, page: OverviewPage) {
    val layout = page.display.overview
    val period = layout.period(section)
    val rank = RankedList.of(section, Rankings.period(page.snapshot.periods, period), layout.metric)
    val view = page.view(section)
    val key = section.name
    item(key = "$key-heading") {
        PeriodHeading(stringResource(rank.title), period) { page.onRankPeriod(section, it) }
    }
    if (rank.rows.isNullOrEmpty()) {
        item(key = "$key-empty") { if (rank.rows != null) RankingEmpty() else QuietLine(stringResource(rank.unsplit)) }
        return
    }
    val rows = rank.rows
    val list = Capped(rows, layout.limit(section), view.expanded)
    val columns = rankColumns(rows, page.display)
    items(list.shown.size, key = { "$key-$it" }) { index ->
        val row = list.shown[index]
        val name = if (row.unattributed) stringResource(rank.remainder) else rank.label(row.name)
        val place = GroupPlace(index, list.segments, Modifier.animateItem())
        RankingRow(row, place, columns, rank.kind == UsageTarget.Kind.Tool, name) {
            page.onOpen(UsageTarget(rank.kind, row.name, period))
        }
    }
    if (list.isCapped) item(key = "$key-all") { MoreSegment(list.segments, rows.size, view.expanded, view.onToggle) }
}

/** One ranking section's rows, null when the hub did not split the period by it, and the words around them. */
private class RankedList(
    val kind: UsageTarget.Kind,
    @param:StringRes val title: Int,
    @param:StringRes val unsplit: Int,
    val rows: List<RankRow>?,
    @param:StringRes val remainder: Int = R.string.usage_unattributed,
    val label: (String) -> String? = { null },
) {
    companion object {
        fun of(section: OverviewSection, summary: PeriodSummary?, metric: RankMetric): RankedList = when (section) {
            OverviewSection.Models -> RankedList(
                UsageTarget.Kind.Model,
                R.string.overview_models,
                R.string.usage_period_models_unknown,
                Rankings.models(summary, metric).takeIf { summary.splitsModels() },
            )

            OverviewSection.Projects -> RankedList(
                UsageTarget.Kind.Project,
                R.string.usage_view_projects,
                R.string.usage_period_projects_unknown,
                Projects.rows(summary, metric),
                R.string.usage_no_project,
            ) { projectLabel(summary, it) }

            else -> RankedList(
                UsageTarget.Kind.Tool,
                R.string.overview_tools,
                R.string.usage_period_tools_unknown,
                Rankings.tools(summary, metric).takeIf { summary.splitsTools() },
            )
        }
    }
}

/** The period's latest sessions; the Usage tab lists, searches and sorts all of them. */
private fun LazyListScope.sessions(page: OverviewPage) {
    val section = OverviewSection.Sessions
    val layout = page.display.overview
    val period = layout.period(section)
    val view = page.view(section)
    val groups = Sessions.groups(Rankings.period(page.snapshot.periods, period))
    item(key = "sessions-heading") {
        PeriodHeading(stringResource(R.string.usage_view_sessions), period) { page.onRankPeriod(section, it) }
    }
    val list = groups?.let { Capped(it, layout.limit(section), view.expanded) }
    val capped = list?.isCapped == true
    sessionList(
        SessionList("sessions", period, list?.shown, incomplete = false, continues = capped),
        page.display,
        view.now,
    ) { page.onOpen(UsageTarget(UsageTarget.Kind.Session, it, period)) }
    if (list != null && capped) {
        item(key = "sessions-all") { MoreSegment(list.segments, list.all.size, view.expanded, view.onToggle) }
    }
}

/** The last seven days as the Trends page draws them, in the figure the rankings use. */
private fun LazyListScope.week(page: OverviewPage) {
    val display = page.display
    val metric = display.overview.metric
    val history = page.history.history
    item(key = "week-heading") { SectionHeading(stringResource(R.string.layout_section_week)) }
    if (history?.daily.isNullOrEmpty()) {
        item(key = "week-note") { historyNote(page.history)?.let { QuietLine(it) } }
        return
    }
    item(key = "week-days") {
        val range = RangeDays.of(history, TrendRange.Week, page.view(OverviewSection.Week).now)
        val totals = Trends.totals(range.days)
        Panel {
            Column {
                Totals(totals.tokens, totals.costUsd, share = null, display)
                RangeBars(range, metric, display) { date ->
                    page.onOpen(UsageTarget(UsageTarget.Kind.Day, date.toString(), RankPeriod.Today))
                }
            }
        }
    }
}

/** Today's tokens, cost and reporting devices on the row step, in one panel. */
@Composable
private fun TodayStrip(today: PeriodSummary?, display: DisplaySettings, reporting: Int, total: Int) {
    Panel(Modifier.padding(top = 12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            FigureCell(
                tokensText(today?.totalTokens, display.units),
                stringResource(R.string.strip_tokens_today),
                Modifier.weight(1f),
            )
            FigureCell(
                moneyText(today?.costUsd, display),
                stringResource(R.string.strip_cost_today),
                Modifier.weight(Columns.COST_WEIGHT),
            )
            if (total > 0) {
                val spoken = pluralStringResource(R.plurals.widget_reporting_spoken, total, reporting, total)
                FigureCell(
                    "$reporting/$total",
                    stringResource(R.string.strip_reporting),
                    Modifier
                        .weight(1f)
                        .spokenAs(spoken),
                )
            }
        }
    }
}

@Composable
private fun EarlierPeriods(snapshot: StatsSnapshot, display: DisplaySettings) {
    Column(Modifier.fillMaxWidth()) {
        SectionHeading(stringResource(R.string.layout_section_periods))
        val periods = listOf(snapshot.periods.month, snapshot.periods.allTime)
        val costs = periods.map { moneyText(it?.costUsd, display) }
        val costWidth = widestWidth(costs, Look.figures.inline, figureColumnWidth(Columns.TOKEN_FIGURES))
        val labels = listOf(R.string.period_month, R.string.period_all_time)
        labels.forEachIndexed { index, label ->
            Segment(index, labels.size) { UsageRow(stringResource(label), periods[index], display, costWidth) }
        }
    }
}

/** [costWidth] is shared by the month and all-time rows, measured from the wider amount so neither wraps. */
@Composable
private fun UsageRow(label: String, period: PeriodSummary?, display: DisplaySettings, costWidth: Dp) {
    Row(
        Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        val tokens = tokensText(period?.totalTokens, display.units)
        val cost = moneyText(period?.costUsd, display)
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(
            tokens,
            style = Look.figures.inline,
            textAlign = TextAlign.End,
            modifier = Modifier
                .width(figureColumnWidth(Columns.TOKEN_FIGURES))
                .spokenAs(unknownSpoken(tokens)),
        )
        Text(
            cost,
            style = Look.figures.inline,
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier
                .width(costWidth)
                .spokenAs(unknownSpoken(cost)),
        )
    }
}
