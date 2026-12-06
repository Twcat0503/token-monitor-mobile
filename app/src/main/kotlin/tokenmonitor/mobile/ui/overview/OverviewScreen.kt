package tokenmonitor.mobile.ui.overview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.model.PeriodSummary
import tokenmonitor.mobile.core.model.StatsSnapshot
import tokenmonitor.mobile.core.summary.AccountLabels
import tokenmonitor.mobile.core.summary.QuotaRow
import tokenmonitor.mobile.core.summary.QuotaSummary
import tokenmonitor.mobile.data.DisplaySettings
import tokenmonitor.mobile.ui.common.DepartureRow
import tokenmonitor.mobile.ui.common.Hairline
import tokenmonitor.mobile.ui.common.Meter
import tokenmonitor.mobile.ui.common.PageMargin
import tokenmonitor.mobile.ui.common.SectionHeading
import tokenmonitor.mobile.ui.common.SignalLine
import tokenmonitor.mobile.ui.common.boardDescription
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
import tokenmonitor.mobile.ui.common.windowName
import tokenmonitor.mobile.ui.common.withAccountTag
import tokenmonitor.mobile.ui.theme.Station
import java.time.Duration
import java.time.Instant

private object Columns {
    const val TOKEN_FIGURES = 4.3f

    /** Costs run longer than token counts (`NT$129.78`), so their strip cell gets more room. */
    const val COST_WEIGHT = 1.3f
}

@Composable
fun OverviewScreen(
    snapshot: StatsSnapshot,
    now: Instant,
    display: DisplaySettings,
    status: @Composable () -> Unit,
    onOpenDevices: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val rows = QuotaSummary.rows(snapshot, now, display.view)
    val tightest = QuotaSummary.tightest(rows)
    val devices = QuotaSummary.devices(snapshot)
    val providers = snapshot.limits?.providers.orEmpty()
    val tag = { row: QuotaRow -> AccountLabels.distinguishing(row.provider, providers, display.view) }
    LazyColumn(modifier = modifier, contentPadding = contentPadding) {
        item(key = "board") { Board(tightest, tightest?.let(tag), now, display) }
        item(key = "status") { status() }
        if (devices.stale.isNotEmpty()) {
            item(key = "stale") {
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
        }
        if (rows.isNotEmpty()) {
            item(key = "windows") { SectionHeading(stringResource(R.string.overview_windows)) }
            departures(rows, now, display, tag)
        }
        item(
            key = "today",
        ) { TodayStrip(snapshot.periods.today, display, devices.total - devices.stale.size, devices.total) }
        item(key = "periods") { EarlierPeriods(snapshot, display) }
    }
}

private fun LazyListScope.departures(
    rows: List<QuotaRow>,
    now: Instant,
    display: DisplaySettings,
    tag: (QuotaRow) -> String?,
) {
    items(rows.size, key = { "row-$it" }) { index ->
        Hairline(Modifier.padding(horizontal = PageMargin))
        DepartureRow(rows[index], now, display, showProvider = true, tag = tag(rows[index]))
    }
    item(key = "rows-end") { Hairline(Modifier.padding(horizontal = PageMargin)) }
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
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.overview_resets_label),
                style = Station.figures.inline,
                color = Station.colors.onShellMuted,
            )
            Text(resetClock, style = Station.figures.row, color = Station.colors.onShell)
        }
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
        StripCell(
            tokensText(today?.totalTokens, display.units),
            stringResource(R.string.strip_tokens_today),
            Modifier.weight(1f),
        )
        StripCell(
            moneyText(today?.costUsd, display),
            stringResource(R.string.strip_cost_today),
            Modifier.weight(Columns.COST_WEIGHT),
        )
        if (total > 0) {
            StripCell("$reporting/$total", stringResource(R.string.strip_reporting), Modifier.weight(1f))
        }
    }
}

@Composable
private fun StripCell(value: String, caption: String, modifier: Modifier) {
    Column(modifier.semantics(mergeDescendants = true) {}) {
        BasicText(
            value,
            modifier = Modifier.spokenAs(unknownSpoken(value)),
            style = Station.figures.row.copy(color = MaterialTheme.colorScheme.onSurface),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(
                minFontSize = Station.figures.inline.fontSize,
                maxFontSize = Station.figures.row.fontSize,
            ),
        )
        Text(caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun EarlierPeriods(snapshot: StatsSnapshot, display: DisplaySettings) {
    Column(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
        Hairline(Modifier.padding(horizontal = PageMargin))
        UsageRow(stringResource(R.string.period_month), snapshot.periods.month, display)
        Hairline(Modifier.padding(horizontal = PageMargin))
        UsageRow(stringResource(R.string.period_all_time), snapshot.periods.allTime, display)
        Hairline(Modifier.padding(horizontal = PageMargin))
    }
}

@Composable
private fun UsageRow(label: String, period: PeriodSummary?, display: DisplaySettings) {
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
            modifier = Modifier
                .weight(1f)
                .spokenAs(unknownSpoken(cost)),
        )
    }
}
