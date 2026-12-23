package tokenmonitor.mobile.ui.overview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.model.PeriodSummary
import tokenmonitor.mobile.core.model.StatsSnapshot
import tokenmonitor.mobile.core.prefs.OverviewSection
import tokenmonitor.mobile.core.prefs.QuotaStyle
import tokenmonitor.mobile.core.prefs.RankPeriod
import tokenmonitor.mobile.core.summary.AccountLabels
import tokenmonitor.mobile.core.summary.DeviceHealth
import tokenmonitor.mobile.core.summary.QuotaRow
import tokenmonitor.mobile.core.summary.QuotaSummary
import tokenmonitor.mobile.core.summary.Rankings
import tokenmonitor.mobile.data.DisplaySettings
import tokenmonitor.mobile.ui.common.DepartureRow
import tokenmonitor.mobile.ui.common.FigureCell
import tokenmonitor.mobile.ui.common.Hairline
import tokenmonitor.mobile.ui.common.Meter
import tokenmonitor.mobile.ui.common.PageColumn
import tokenmonitor.mobile.ui.common.PageMargin
import tokenmonitor.mobile.ui.common.SectionHeading
import tokenmonitor.mobile.ui.common.SignalLine
import tokenmonitor.mobile.ui.common.boardDescription
import tokenmonitor.mobile.ui.common.boardPaneWidth
import tokenmonitor.mobile.ui.common.clockText
import tokenmonitor.mobile.ui.common.countdownText
import tokenmonitor.mobile.ui.common.durationText
import tokenmonitor.mobile.ui.common.figureColumnWidth
import tokenmonitor.mobile.ui.common.moneyText
import tokenmonitor.mobile.ui.common.percentText
import tokenmonitor.mobile.ui.common.providerName
import tokenmonitor.mobile.ui.common.resetDescription
import tokenmonitor.mobile.ui.common.shareLabel
import tokenmonitor.mobile.ui.common.shown
import tokenmonitor.mobile.ui.common.spokenAs
import tokenmonitor.mobile.ui.common.tokensText
import tokenmonitor.mobile.ui.common.unknownSpoken
import tokenmonitor.mobile.ui.common.widestWidth
import tokenmonitor.mobile.ui.common.windowName
import tokenmonitor.mobile.ui.common.withAccountTag
import tokenmonitor.mobile.ui.theme.Station
import tokenmonitor.mobile.ui.usage.Note
import tokenmonitor.mobile.ui.usage.UsageTarget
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
 * The Overview in the user's layout (Settings → Overview layout): the board first unless hidden, then the
 * sections in their chosen order. The freshness line always follows the board, or opens the page without it.
 * Where the window has room, the board stays put beside the list instead of scrolling away above it.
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
) {
    val layout = display.overview
    val rows = QuotaSummary.rows(snapshot, now, display.view)
    val boardRow = layout.board?.let { key -> rows.firstOrNull(key::matches) } ?: QuotaSummary.tightest(rows)
    val devices = QuotaSummary.devices(snapshot)
    val providers = snapshot.limits?.providers.orEmpty()
    val tag = { row: QuotaRow -> AccountLabels.distinguishing(row.provider, providers, display.view) }
    var expanded by rememberSaveable { mutableStateOf(emptySet<OverviewSection>()) }
    val toggle = { section: OverviewSection ->
        expanded =
            if (section in expanded) expanded - section else expanded + section
    }
    val board = @Composable { Board(boardRow, boardRow?.let(tag), now, display) }
    BoxWithConstraints(modifier) {
        val pane = if (OverviewSection.Board in layout.shown) boardPaneWidth(maxWidth) else null
        val page = OverviewPage(
            snapshot = snapshot,
            display = display,
            devices = devices,
            windows = QuotaSummary.sorted(rows, layout.sort),
            view = { section -> WindowsView(now, display, tag, section in expanded) { toggle(section) } },
            board = board.takeIf { pane == null },
            status = status,
            onOpenDevices = onOpenDevices,
            onRankPeriod = onRankPeriod,
            onOpen = onOpen,
        )
        Row {
            if (pane != null) BoardPane(pane, contentPadding.calculateBottomPadding(), board)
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

/** What the Overview's sections draw from; [board] is null where the board has its own pane beside the list. */
private class OverviewPage(
    val snapshot: StatsSnapshot,
    val display: DisplaySettings,
    val devices: DeviceHealth,
    val windows: List<QuotaRow>,
    val view: (OverviewSection) -> WindowsView,
    val board: (@Composable () -> Unit)?,
    val status: @Composable () -> Unit,
    val onOpenDevices: () -> Unit,
    val onRankPeriod: (OverviewSection, RankPeriod) -> Unit,
    val onOpen: (UsageTarget) -> Unit,
)

/** One section of the list. The freshness line always follows the board, wherever the board is drawn. */
private fun LazyListScope.section(section: OverviewSection, page: OverviewPage) {
    val devices = page.devices
    when (section) {
        OverviewSection.Board -> {
            page.board?.let { board -> item(key = "board") { board() } }
            item(key = "status") { page.status() }
        }

        OverviewSection.StaleDevices -> if (devices.stale.isNotEmpty()) {
            item(key = "stale") { StaleDevicesLine(devices, page.onOpenDevices) }
        }

        OverviewSection.Windows -> if (page.windows.isNotEmpty()) windows(page.windows, page.view(section))

        OverviewSection.Today -> item(key = "today") {
            val today = page.snapshot.periods.today
            TodayStrip(today, page.display, devices.total - devices.stale.size, devices.total)
        }

        OverviewSection.Periods -> item(key = "periods") { EarlierPeriods(page.snapshot, page.display) }

        OverviewSection.Models, OverviewSection.Tools -> {
            val view = page.view(section)
            ranking(
                section,
                page.snapshot,
                page.display,
                view.expanded,
                onToggle = view.onToggle,
                onPeriod = { page.onRankPeriod(section, it) },
                onOpen = page.onOpen,
            )
        }
    }
}

/** The board as a navy pane from the bar to the bottom edge; it scrolls only when large text outgrows it. */
@Composable
private fun BoardPane(width: Dp, bottomInset: Dp, board: @Composable () -> Unit) {
    Column(
        Modifier
            .width(width)
            .fillMaxHeight()
            .background(Station.colors.shell)
            .verticalScroll(rememberScrollState())
            .padding(bottom = bottomInset),
    ) {
        board()
    }
}

@Composable
private fun StaleDevicesLine(devices: DeviceHealth, onOpenDevices: () -> Unit) {
    val first = devices.stale.first()
    val text = if (devices.stale.size == 1) {
        val name = first.label?.value ?: stringResource(R.string.device_unnamed)
        val age = first.ageMs?.let { durationText(Duration.ofMillis(it)) }
        if (age != null) {
            stringResource(R.string.overview_stale_one, name, age)
        } else {
            pluralStringResource(R.plurals.overview_stale_many, 1, 1)
        }
    } else {
        pluralStringResource(R.plurals.overview_stale_many, devices.stale.size, devices.stale.size)
    }
    SignalLine(
        text,
        Station.colors.stale,
        onClick = onOpenDevices,
        onClickLabel = stringResource(R.string.action_open_devices),
    )
}

/** What the all-windows section needs besides its rows; the rankings share its [expanded] and [onToggle]. */
private class WindowsView(
    val now: Instant,
    val display: DisplaySettings,
    val tag: (QuotaRow) -> String?,
    val expanded: Boolean,
    val onToggle: () -> Unit,
)

/** All windows in the chosen order and style, capped at the chosen count until "Show all". */
private fun LazyListScope.windows(rows: List<QuotaRow>, view: WindowsView) {
    val layout = view.display.overview
    val limit = layout.limit(OverviewSection.Windows)
    val shown = if (limit == null || view.expanded) rows else rows.take(limit)
    item(key = "windows") { SectionHeading(stringResource(R.string.overview_windows)) }
    items(shown.size, key = { "row-$it" }) { index ->
        val row = shown[index]
        Hairline(Modifier.padding(horizontal = PageMargin))
        when (layout.style) {
            QuotaStyle.List -> DepartureRow(row, view.now, view.display, showProvider = true, tag = view.tag(row))

            QuotaStyle.Compact -> {
                val columns = windowColumns(shown, view.now, view.display, short = true)
                CompactQuotaRow(row, view.now, view.display, view.tag(row), columns)
            }

            QuotaStyle.Text -> {
                val columns = windowColumns(shown, view.now, view.display, short = false)
                TextQuotaRow(row, view.now, view.display, view.tag(row), columns)
            }
        }
    }
    item(key = "rows-end") { Hairline(Modifier.padding(horizontal = PageMargin)) }
    if (limit != null && rows.size > limit) {
        item(key = "rows-all") { ShowAllRow(rows.size, view.expanded, view.onToggle) }
    }
}

/** A models or tools ranking for the period chosen on the section itself. */
@Suppress("LongParameterList")
private fun LazyListScope.ranking(
    section: OverviewSection,
    snapshot: StatsSnapshot,
    display: DisplaySettings,
    expanded: Boolean,
    onToggle: () -> Unit,
    onPeriod: (RankPeriod) -> Unit,
    onOpen: (UsageTarget) -> Unit,
) {
    val layout = display.overview
    val period = layout.period(section)
    val summary = Rankings.period(snapshot.periods, period)
    val rows = if (section == OverviewSection.Models) {
        Rankings.models(summary, layout.metric)
    } else {
        Rankings.tools(summary, layout.metric)
    }
    val limit = layout.limit(section)
    val shown = if (limit == null || expanded) rows else rows.take(limit)
    val key = section.name
    item(key = "$key-heading") {
        val title = stringResource(
            if (section == OverviewSection.Models) R.string.overview_models else R.string.overview_tools,
        )
        RankingHeading(title, period, onPeriod)
    }
    val tool = section == OverviewSection.Tools
    if (rows.isEmpty()) {
        val split = if (tool) summary.splitsTools() else summary.splitsModels()
        val unsplit = if (tool) R.string.usage_period_tools_unknown else R.string.usage_period_models_unknown
        item(key = "$key-empty") { if (split) RankingEmpty() else Note(stringResource(unsplit)) }
        return
    }
    val columns = rankColumns(rows, display)
    val kind = if (tool) UsageTarget.Kind.Tool else UsageTarget.Kind.Model
    items(shown.size, key = { "$key-$it" }) { index ->
        val row = shown[index]
        Hairline(Modifier.padding(horizontal = PageMargin))
        RankingRow(row, index, columns, tool) { onOpen(UsageTarget(kind, row.name, period)) }
    }
    item(key = "$key-end") { Hairline(Modifier.padding(horizontal = PageMargin)) }
    if (limit != null && rows.size > limit) {
        item(key = "$key-all") { ShowAllRow(rows.size, expanded, onToggle) }
    }
}

/** The navy board: the tightest window owns it, as one figure, one meter and one reset time. */
@Composable
private fun Board(row: QuotaRow?, tag: String?, now: Instant, display: DisplaySettings) {
    val colors = Station.colors
    Column(
        Modifier
            .fillMaxWidth()
            .background(colors.shell)
            .padding(start = PageMargin, end = PageMargin, top = 4.dp, bottom = 20.dp),
    ) {
        val remaining = row?.remainingShare
        if (row == null || remaining == null) {
            Text(
                stringResource(R.string.overview_no_limits_title),
                style = MaterialTheme.typography.headlineSmall,
                color = colors.onShell,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.overview_no_limits_body),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onShellMuted,
            )
        } else {
            BoardFigures(row, tag, remaining, now, display)
        }
    }
}

@Composable
private fun BoardFigures(row: QuotaRow, tag: String?, remaining: Double, now: Instant, display: DisplaySettings) {
    val provider = providerName(row.provider.provider)
    val window = windowName(row.window)
    val resetsAt = row.window.resetsAt
    val resetClock = resetsAt?.let { clockText(it, now) }
    val countdown = resetsAt?.let { countdownText(it, now) }
    val critical = stringResource(R.string.overview_critical).takeIf { row.isCritical }
    val description = stringResource(
        display.boardDescription(),
        listOfNotNull(provider, tag).joinToString(" "),
        window,
        percentText(display.shown(remaining)),
        resetDescription(resetsAt, now),
    ) + critical?.let { " $it." }.orEmpty()
    Column(Modifier.clearAndSetSemantics { contentDescription = description }) {
        Text(
            withAccountTag(
                stringResource(R.string.provider_window, provider, window),
                tag,
                Station.colors.onShellMuted,
            ),
            style = MaterialTheme.typography.titleMedium,
            color = Station.colors.onShell,
        )
        Spacer(Modifier.height(4.dp))
        Hero(percentText(display.shown(remaining)), stringResource(display.shareLabel()))
        Spacer(Modifier.height(12.dp))
        Meter(
            remaining = remaining,
            timeLeft = row.elapsedShare?.let { 1 - it },
            track = Station.colors.shellTrack,
            fill = Station.colors.onShell,
            hand = Station.colors.hand,
            height = 10.dp,
        )
        Spacer(Modifier.height(12.dp))
        ResetLine(resetClock, countdown)
        critical?.let { CriticalMark(it) }
    }
}

@Composable
private fun Hero(figure: String, label: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            figure,
            style = Station.figures.hero,
            color = Station.colors.onShell,
            modifier = Modifier.alignByBaseline(),
        )
        Text(
            label,
            style = MaterialTheme.typography.titleMedium,
            color = Station.colors.onShellMuted,
            modifier = Modifier.alignByBaseline(),
        )
    }
}

/** The return time on the row step of the numeral ladder, so the board states what is left and when it comes back. */
@Composable
private fun ResetLine(resetClock: String?, countdown: String?) {
    if (resetClock == null) {
        Text(
            stringResource(R.string.overview_no_reset),
            style = Station.figures.inline,
            color = Station.colors.onShellMuted,
        )
        return
    }
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(
                stringResource(R.string.overview_resets_label),
                style = Station.figures.inline,
                color = Station.colors.onShellMuted,
                modifier = Modifier
                    .weight(1f)
                    .alignByBaseline(),
            )
            if (countdown != null) {
                Text(
                    countdown,
                    style = Station.figures.inline,
                    color = Station.colors.onShellMuted,
                    textAlign = TextAlign.End,
                    modifier = Modifier.alignByBaseline(),
                )
            }
        }
        Text(resetClock, style = Station.figures.row, color = Station.colors.onShell)
    }
}

@Composable
private fun CriticalMark(text: String) {
    Row(
        Modifier.padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier
                .size(8.dp)
                .background(Station.colors.hand),
        )
        Text(text, style = MaterialTheme.typography.labelLarge, color = Station.colors.onShell)
    }
}

/** Today's figures on the row step, directly under the windows, as the contract's today strip. */
@Composable
private fun TodayStrip(today: PeriodSummary?, display: DisplaySettings, reporting: Int, total: Int) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = PageMargin, vertical = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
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
                Modifier.weight(1f).spokenAs(spoken),
            )
        }
    }
}

@Composable
private fun EarlierPeriods(snapshot: StatsSnapshot, display: DisplaySettings) {
    Column(Modifier.fillMaxWidth()) {
        SectionHeading(stringResource(R.string.layout_section_periods))
        Hairline(Modifier.padding(horizontal = PageMargin))
        val periods = listOf(snapshot.periods.month, snapshot.periods.allTime)
        val costs = periods.map { moneyText(it?.costUsd, display) }
        val costWidth = widestWidth(costs, Station.figures.inline, figureColumnWidth(Columns.TOKEN_FIGURES))
        UsageRow(stringResource(R.string.period_month), snapshot.periods.month, display, costWidth)
        Hairline(Modifier.padding(horizontal = PageMargin))
        UsageRow(stringResource(R.string.period_all_time), snapshot.periods.allTime, display, costWidth)
        Hairline(Modifier.padding(horizontal = PageMargin))
    }
}

/** [costWidth] is shared by the month and all-time rows, measured from the wider amount so neither wraps. */
@Composable
private fun UsageRow(label: String, period: PeriodSummary?, display: DisplaySettings, costWidth: Dp) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = PageMargin, vertical = 14.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        val tokens = tokensText(period?.totalTokens, display.units)
        val cost = moneyText(period?.costUsd, display)
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(
            tokens,
            style = Station.figures.inline,
            textAlign = TextAlign.End,
            modifier = Modifier
                .width(figureColumnWidth(Columns.TOKEN_FIGURES))
                .spokenAs(unknownSpoken(tokens)),
        )
        Text(
            cost,
            style = Station.figures.inline,
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier
                .width(costWidth)
                .spokenAs(unknownSpoken(cost)),
        )
    }
}
