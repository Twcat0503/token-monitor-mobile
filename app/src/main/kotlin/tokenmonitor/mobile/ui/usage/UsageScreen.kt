package tokenmonitor.mobile.ui.usage

import androidx.annotation.StringRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.model.PeriodSummary
import tokenmonitor.mobile.core.model.StatsSnapshot
import tokenmonitor.mobile.core.prefs.RankMetric
import tokenmonitor.mobile.core.prefs.RankPeriod
import tokenmonitor.mobile.core.summary.RankRow
import tokenmonitor.mobile.core.summary.Rankings
import tokenmonitor.mobile.core.summary.TokenCompositions
import tokenmonitor.mobile.core.summary.TrendRange
import tokenmonitor.mobile.data.DisplaySettings
import tokenmonitor.mobile.data.UsageView
import tokenmonitor.mobile.ui.HistoryState
import tokenmonitor.mobile.ui.common.Hairline
import tokenmonitor.mobile.ui.common.PageMargin
import tokenmonitor.mobile.ui.common.SectionHeading
import tokenmonitor.mobile.ui.overview.RankingEmpty
import tokenmonitor.mobile.ui.overview.RankingHeading
import tokenmonitor.mobile.ui.overview.RankingRow
import tokenmonitor.mobile.ui.overview.SwitchOption
import tokenmonitor.mobile.ui.overview.rankColumns
import java.time.Instant

/** What the Usage tab shows and where its controls lead. */
class UsageActions(
    val onView: (UsageView) -> Unit,
    val onPeriod: (RankPeriod) -> Unit,
    val onOpen: (UsageTarget) -> Unit,
    val onRange: (TrendRange) -> Unit,
    val onMetric: (RankMetric) -> Unit,
)

/**
 * Where the tokens went, on one of four pages picked at the top: tools and models (the period's totals and token
 * composition, then every tool and model), projects, sessions, or trends by day from the hub's [history]. Rows
 * and days open their detail. The page and the period are remembered; each page keeps its own scroll position.
 */
@Composable
fun UsageScreen(
    snapshot: StatsSnapshot,
    display: DisplaySettings,
    now: Instant,
    status: @Composable () -> Unit,
    actions: UsageActions,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    history: HistoryState = HistoryState(),
) {
    val view = display.usageView
    val lists = UsageView.entries.associateWith { rememberLazyListState() }
    Column(modifier) {
        val end = contentPadding.calculateEndPadding(LocalLayoutDirection.current)
        ViewSwitch(view, actions.onView, end)
        LazyColumn(Modifier.weight(1f), state = lists.getValue(view), contentPadding = contentPadding) {
            item(key = "status") { status() }
            val page = UsagePage(snapshot, display, now, actions)
            when (view) {
                UsageView.ToolsModels -> toolsAndModels(page)

                UsageView.Projects -> projectsPage(page)

                UsageView.Sessions -> sessionsPage(page)

                UsageView.Trends -> trendsPage(
                    page,
                    history,
                    TrendActions(actions.onRange, actions.onMetric) { date ->
                        page.open(UsageTarget.Kind.Day, date.toString())
                    },
                )
            }
            item(key = "end") { Spacer(Modifier.height(16.dp)) }
        }
    }
}

/** What every page of the Usage tab draws from. */
internal class UsagePage(
    val snapshot: StatsSnapshot,
    val display: DisplaySettings,
    val now: Instant,
    val actions: UsageActions,
) {
    val period: RankPeriod get() = display.usagePeriod
    val summary: PeriodSummary? get() = Rankings.period(snapshot.periods, period)

    fun open(kind: UsageTarget.Kind, name: String) = actions.onOpen(UsageTarget(kind, name, period))
}

/**
 * The page switch: the period switch's words at the width of the page, the first on the left margin and the last
 * on the right one, over a hairline. When large text leaves no room for all four, the row scrolls sideways and
 * keeps the chosen word in view. [end] is the room beside the page column, which the hairline still crosses.
 */
@Composable
private fun ViewSwitch(view: UsageView, onView: (UsageView) -> Unit, end: Dp) {
    Column {
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .padding(end = end),
        ) {
            Row(
                Modifier
                    .horizontalScroll(rememberScrollState())
                    .widthIn(min = maxWidth)
                    .selectableGroup()
                    .padding(horizontal = PageMargin - 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                UsageView.entries.forEach { option ->
                    val chosen = option == view
                    val seen = remember { BringIntoViewRequester() }
                    LaunchedEffect(chosen) { if (chosen) seen.bringIntoView() }
                    SwitchOption(
                        stringResource(viewLabel(option)),
                        chosen,
                        Modifier.bringIntoViewRequester(seen),
                    ) { onView(option) }
                }
            }
        }
        Hairline()
    }
}

@StringRes
private fun viewLabel(view: UsageView): Int = when (view) {
    UsageView.ToolsModels -> R.string.usage_view_tools_models
    UsageView.Projects -> R.string.usage_view_projects
    UsageView.Sessions -> R.string.usage_view_sessions
    UsageView.Trends -> R.string.usage_view_trends
}

private fun LazyListScope.toolsAndModels(page: UsagePage) {
    val summary = page.summary
    val metric = page.display.overview.metric
    item(key = "heading") {
        RankingHeading(stringResource(R.string.usage_tokens), page.period, page.actions.onPeriod)
    }
    item(key = "totals") { Totals(summary?.totalTokens, summary?.costUsd, share = null, page.display) }
    item(key = "composition") { CompositionBlock(TokenCompositions.period(summary), page.display) }
    rankingList(
        RankingList("tools", R.string.overview_tools, tool = true, R.string.usage_period_tools_unknown),
        Rankings.tools(summary, metric).takeIf { summary.splitsTools() },
        page.display,
    ) { page.open(UsageTarget.Kind.Tool, it) }
    rankingList(
        RankingList("models", R.string.overview_models, tool = false, R.string.usage_period_models_unknown),
        Rankings.models(summary, metric).takeIf { summary.splitsModels() },
        page.display,
    ) { page.open(UsageTarget.Kind.Model, it) }
}

/** Whether the hub split the period by tool at all; without it an empty list would wrongly read as no usage. */
internal fun PeriodSummary?.splitsTools(): Boolean = this?.clients != null || this?.clientCosts != null

/** Whether the hub split the period by model at all. */
internal fun PeriodSummary?.splitsModels(): Boolean = this?.models != null || this?.modelCosts != null

/**
 * A list of tools, models or projects under its own heading ([title] null when the page heading names it already);
 * [unknown] explains a null list (the hub sent no split), [remainder] names the unattributed row, [label] gives a
 * row's shown name and [costs] whether the hub sends costs for this split at all; without them, [costSlot] sizes
 * the empty cost column like the page's other lists.
 */
internal class RankingList(
    val key: String,
    @StringRes val title: Int?,
    val tool: Boolean,
    @StringRes val unknown: Int?,
    @StringRes val remainder: Int = R.string.usage_unattributed,
    val label: (String) -> String? = { null },
    val costs: Boolean = true,
    val costSlot: List<String> = emptyList(),
)

/** Every row of [rows], each opening its detail by name when [onOpen] is given; the remainder opens nothing. */
internal fun LazyListScope.rankingList(
    list: RankingList,
    rows: List<RankRow>?,
    display: DisplaySettings,
    onOpen: ((String) -> Unit)? = null,
) {
    val key = list.key
    list.title?.let { title -> item(key = "$key-heading") { SectionHeading(stringResource(title)) } }
    when {
        rows == null -> item(key = "$key-unknown") { list.unknown?.let { Note(stringResource(it)) } }

        rows.isEmpty() -> item(key = "$key-empty") { RankingEmpty() }

        else -> {
            val columns = rankColumns(rows, display, list.costs, list.costSlot)
            items(rows.size, key = { "$key-$it" }) { index ->
                val row = rows[index]
                val name = if (row.unattributed) stringResource(list.remainder) else list.label(row.name)
                Hairline(Modifier.padding(horizontal = PageMargin))
                RankingRow(row, index, columns, list.tool, name, onOpen?.let { open -> { open(row.name) } })
            }
            item(key = "$key-end") { Hairline(Modifier.padding(horizontal = PageMargin)) }
        }
    }
}
