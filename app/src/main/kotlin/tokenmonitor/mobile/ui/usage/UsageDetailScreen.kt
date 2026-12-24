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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.model.PeriodSummary
import tokenmonitor.mobile.core.model.StatsSnapshot
import tokenmonitor.mobile.core.prefs.RankMetric
import tokenmonitor.mobile.core.summary.Attribution
import tokenmonitor.mobile.core.summary.OutputSpeed
import tokenmonitor.mobile.core.summary.RankRow
import tokenmonitor.mobile.core.summary.Rankings
import tokenmonitor.mobile.core.summary.TokenComposition
import tokenmonitor.mobile.core.summary.TokenCompositions
import tokenmonitor.mobile.core.summary.TrendKind
import tokenmonitor.mobile.data.DisplaySettings
import tokenmonitor.mobile.ui.common.Fact
import tokenmonitor.mobile.ui.common.FactGroup
import tokenmonitor.mobile.ui.common.QuietLine
import tokenmonitor.mobile.ui.common.SheetMargin
import tokenmonitor.mobile.ui.common.UNKNOWN
import tokenmonitor.mobile.ui.common.providerName
import tokenmonitor.mobile.ui.common.speedText
import tokenmonitor.mobile.ui.overview.PeriodHeading
import tokenmonitor.mobile.ui.overview.RankingEmpty

/** The detail of a tool, model, project or session, under [status], the freshness line. */
@Composable
fun UsageDetailScreen(
    page: DetailPage,
    status: @Composable () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    LazyColumn(modifier = modifier, contentPadding = contentPadding) {
        item(key = "status") { status() }
        when (page.target.kind) {
            UsageTarget.Kind.Tool, UsageTarget.Kind.Model -> rankDetail(page)
            UsageTarget.Kind.Project -> projectDetail(page)
            UsageTarget.Kind.Session -> sessionDetail(page)
            UsageTarget.Kind.Day -> dayDetail(page)
            UsageTarget.Kind.ToolTrend -> trendDetail(page, TrendKind.Tool)
            UsageTarget.Kind.ModelTrend -> trendDetail(page, TrendKind.Model)
        }
        item(key = "end") { Spacer(Modifier.height(16.dp)) }
    }
}

/**
 * The detail's title: a tool's provider name, a model's name, a project's label, a day's date. A session's title is
 * a sentence that the bar would cut, so the bar says "Session" and the page leads with the title in full.
 */
@Composable
fun usageTitle(target: UsageTarget, snapshot: StatsSnapshot?): String = when (target.kind) {
    UsageTarget.Kind.Tool, UsageTarget.Kind.ToolTrend -> providerName(target.name)

    UsageTarget.Kind.Model, UsageTarget.Kind.ModelTrend -> target.name

    UsageTarget.Kind.Project -> projectTitle(target, snapshot)

    UsageTarget.Kind.Session -> stringResource(R.string.usage_session)

    UsageTarget.Kind.Day -> dayOf(target)?.format(dateFormat(LocalConfiguration.current.locales[0], "yMMMEd"))
        ?: target.name
}

/** The project's label in the target's period, else in any period that still lists it, else its key. */
private fun projectTitle(target: UsageTarget, snapshot: StatsSnapshot?): String {
    val periods = snapshot?.periods ?: return target.name
    return listOf(Rankings.period(periods, target.period), periods.today, periods.month, periods.allTime)
        .firstOrNull { it?.projects?.containsKey(target.name) == true }
        ?.let { projectLabel(it, target.name) }
        ?: target.name
}

/**
 * One tool's or model's part of a period: its tokens, cost and share, its token composition, then the models the
 * tool ran (or the tools that ran the model), ending with what the hub could not name. Rows open the other side's
 * detail, so a model can be followed to every tool that used it.
 */
private fun LazyListScope.rankDetail(page: DetailPage) {
    val target = page.target
    val display = page.display
    val onOpen = page.onOpen
    val summary = page.summary
    val detail = detail(target, summary, display.overview.metric)
    val tool = target.kind == UsageTarget.Kind.Tool
    item(key = "heading") { PeriodHeading(stringResource(R.string.usage_tokens), target.period, page.onPeriod) }
    if (detail.tokens == null && detail.cost == null) {
        item(key = "absent") { if (detail.split) RankingEmpty() else QuietLine(stringResource(detail.unsplit)) }
    } else {
        val speed = if (tool) null else OutputSpeed.model(summary, target.name)
        tokenGroup(
            TokenGroup(
                detail.tokens,
                detail.cost,
                detail.composition,
                share = periodShare(detail.tokens, summary?.totalTokens),
                facts = listOfNotNull(
                    speed?.let { Fact(R.string.usage_output_speed, { speedText(it) }, figure = true) },
                ),
            ),
            display,
        )
        rankingList(
            RankingList(
                key = "rows",
                title = if (tool) R.string.overview_models else R.string.overview_tools,
                tool = !tool,
                unknown = if (tool) R.string.usage_models_unknown else R.string.usage_tools_unknown,
            ),
            detail.rows?.let { visible(it, display) },
            display,
        ) { other ->
            val kind = if (tool) UsageTarget.Kind.Model else UsageTarget.Kind.Tool
            onOpen(UsageTarget(kind, other, target.period))
        }
        item(key = "trend") {
            val kind = if (tool) UsageTarget.Kind.ToolTrend else UsageTarget.Kind.ModelTrend
            val open = Fact(R.string.usage_view_trends, stringResource(R.string.trends_open)) {
                onOpen(UsageTarget(kind, target.name, target.period))
            }
            FactGroup(listOf(open), Modifier.padding(top = SheetMargin))
        }
    }
}

/**
 * What the detail shows of [UsageTarget] in one period. [split] says whether the hub split the period by this kind
 * at all, so a tool missing from an unsplit period is not shown as having no usage.
 */
private class Detail(
    val tokens: Long?,
    val cost: Double?,
    val split: Boolean,
    @StringRes val unsplit: Int,
    val composition: TokenComposition?,
    val rows: List<RankRow>?,
)

private fun detail(target: UsageTarget, summary: PeriodSummary?, metric: RankMetric): Detail {
    val name = target.name
    return when (target.kind) {
        UsageTarget.Kind.Model -> Detail(
            tokens = summary?.models?.get(name),
            cost = summary?.modelCosts?.get(name),
            split = summary.splitsModels(),
            unsplit = R.string.usage_period_models_unknown,
            composition = TokenCompositions.model(summary, name),
            rows = Attribution.toolsOf(summary, name, metric),
        )

        else -> Detail(
            tokens = summary?.clients?.get(name),
            cost = summary?.clientCosts?.get(name),
            split = summary.splitsTools(),
            unsplit = R.string.usage_period_tools_unknown,
            composition = TokenCompositions.tool(summary, name),
            rows = Attribution.modelsOf(summary, name, metric),
        )
    }
}

/** Without a remainder that has no tokens and a cost that rounds to nothing, as upstream hides it. */
internal fun visible(rows: List<RankRow>, display: DisplaySettings): List<RankRow> =
    rows.filterNot { it.unattributed && (it.tokens ?: 0) == 0L && roundsToZero(it.costUsd, display) }

/** The part of the period's tokens, or unknown when either figure is. */
internal fun periodShare(tokens: Long?, periodTokens: Long?): String =
    if (tokens != null && periodTokens != null && periodTokens > 0) {
        shareText(tokens.toDouble() / periodTokens)
    } else {
        UNKNOWN
    }
