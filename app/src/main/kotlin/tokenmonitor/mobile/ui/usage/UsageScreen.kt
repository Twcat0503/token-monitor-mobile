package tokenmonitor.mobile.ui.usage

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.model.PeriodSummary
import tokenmonitor.mobile.core.model.StatsSnapshot
import tokenmonitor.mobile.core.prefs.RankPeriod
import tokenmonitor.mobile.core.summary.RankRow
import tokenmonitor.mobile.core.summary.Rankings
import tokenmonitor.mobile.core.summary.TokenCompositions
import tokenmonitor.mobile.data.DisplaySettings
import tokenmonitor.mobile.ui.common.Hairline
import tokenmonitor.mobile.ui.common.PageMargin
import tokenmonitor.mobile.ui.common.SectionHeading
import tokenmonitor.mobile.ui.overview.RankingEmpty
import tokenmonitor.mobile.ui.overview.RankingHeading
import tokenmonitor.mobile.ui.overview.RankingRow
import tokenmonitor.mobile.ui.overview.rankColumns

/**
 * Where the tokens went in the chosen period: its totals and token composition, then every tool and every model,
 * each opening its detail. The period switch sits on the first heading and is remembered.
 */
@Composable
fun UsageScreen(
    snapshot: StatsSnapshot,
    display: DisplaySettings,
    status: @Composable () -> Unit,
    onPeriod: (RankPeriod) -> Unit,
    onOpen: (UsageTarget) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val period = display.usagePeriod
    val summary = Rankings.period(snapshot.periods, period)
    val metric = display.overview.metric
    LazyColumn(modifier = modifier, contentPadding = contentPadding) {
        item(key = "status") { status() }
        item(key = "heading") { RankingHeading(stringResource(R.string.usage_tokens), period, onPeriod) }
        item(key = "totals") { Totals(summary?.totalTokens, summary?.costUsd, share = null, display) }
        item(key = "composition") { CompositionBlock(TokenCompositions.period(summary), display) }
        rankingList(
            RankingList("tools", R.string.overview_tools, tool = true, R.string.usage_period_tools_unknown),
            Rankings.tools(summary, metric).takeIf { summary.splitsTools() },
            display,
        ) { onOpen(UsageTarget(UsageTarget.Kind.Tool, it, period)) }
        rankingList(
            RankingList("models", R.string.overview_models, tool = false, R.string.usage_period_models_unknown),
            Rankings.models(summary, metric).takeIf { summary.splitsModels() },
            display,
        ) { onOpen(UsageTarget(UsageTarget.Kind.Model, it, period)) }
        item(key = "end") { Spacer(Modifier.height(16.dp)) }
    }
}

/** Whether the hub split the period by tool at all; without it an empty list would wrongly read as no usage. */
internal fun PeriodSummary?.splitsTools(): Boolean = this?.clients != null || this?.clientCosts != null

/** Whether the hub split the period by model at all. */
internal fun PeriodSummary?.splitsModels(): Boolean = this?.models != null || this?.modelCosts != null

/** A list of tools or models under its own heading; [unknown] explains a null list (the hub sent no split). */
internal class RankingList(val key: String, @StringRes val title: Int, val tool: Boolean, @StringRes val unknown: Int?)

/** Every row of [rows], each opening its detail by name; the unattributed remainder opens nothing. */
internal fun LazyListScope.rankingList(
    list: RankingList,
    rows: List<RankRow>?,
    display: DisplaySettings,
    onOpen: (String) -> Unit,
) {
    val key = list.key
    item(key = "$key-heading") { SectionHeading(stringResource(list.title)) }
    when {
        rows == null -> item(key = "$key-unknown") { list.unknown?.let { Note(stringResource(it)) } }

        rows.isEmpty() -> item(key = "$key-empty") { RankingEmpty() }

        else -> {
            val columns = rankColumns(rows, display)
            items(rows.size, key = { "$key-$it" }) { index ->
                val row = rows[index]
                Hairline(Modifier.padding(horizontal = PageMargin))
                RankingRow(row, index, columns, list.tool) { onOpen(row.name) }
            }
            item(key = "$key-end") { Hairline(Modifier.padding(horizontal = PageMargin)) }
        }
    }
}
