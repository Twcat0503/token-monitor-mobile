package tokenmonitor.mobile.ui.overview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.prefs.RankPeriod
import tokenmonitor.mobile.core.summary.RankRow
import tokenmonitor.mobile.data.DisplaySettings
import tokenmonitor.mobile.ui.common.HeadingWithSwitch
import tokenmonitor.mobile.ui.common.QuietLine
import tokenmonitor.mobile.ui.common.Segment
import tokenmonitor.mobile.ui.common.figureColumnWidth
import tokenmonitor.mobile.ui.common.moneyText
import tokenmonitor.mobile.ui.common.providerName
import tokenmonitor.mobile.ui.common.spokenAs
import tokenmonitor.mobile.ui.common.tokensText
import tokenmonitor.mobile.ui.common.unknownSpoken
import tokenmonitor.mobile.ui.common.widestWidth
import tokenmonitor.mobile.ui.theme.Look

private object Ranking {
    const val TOKEN_FIGURES = 4.3f
    const val COST_FIGURES = 3.6f
}

/** A section's heading with the switch for the period it shows. */
@Composable
internal fun PeriodHeading(title: String, period: RankPeriod, onPeriod: (RankPeriod) -> Unit) {
    HeadingWithSwitch(title, RankPeriod.entries, period, { periodLabel(it) }, onPeriod)
}

@Composable
internal fun periodLabel(period: RankPeriod): String = stringResource(
    when (period) {
        RankPeriod.Today -> R.string.period_today
        RankPeriod.Month -> R.string.period_month
        RankPeriod.AllTime -> R.string.period_all_time
    },
)

/**
 * The figure texts of every row in a ranking, so all rows share column widths sized to the widest. [costs] is null for
 * breakdowns the hub sends in tokens only.
 */
internal class RankColumns(val tokens: List<String>, val costs: List<String>?)

internal fun rankColumns(rows: List<RankRow>, display: DisplaySettings, showCost: Boolean = true) = RankColumns(
    tokens = rows.map { tokensText(it.tokens, display.units) },
    costs = if (showCost) rows.map { moneyText(it.costUsd, display) } else null,
)

/** Row [index]'s tokens and cost in the ranking's measured columns; [modifier] goes on each figure. */
@Composable
internal fun RankFigures(columns: RankColumns, index: Int, modifier: Modifier = Modifier) {
    val figures = Look.figures.inline
    val tokens = columns.tokens[index]
    Text(
        tokens,
        style = figures,
        textAlign = TextAlign.End,
        maxLines = 1,
        modifier = modifier
            .width(widestWidth(columns.tokens, figures, figureColumnWidth(Ranking.TOKEN_FIGURES)))
            .spokenAs(unknownSpoken(tokens)),
    )
    columns.costs?.let { costs ->
        Text(
            costs[index],
            style = figures,
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = modifier
                .width(widestWidth(costs, figures, figureColumnWidth(Ranking.COST_FIGURES)))
                .spokenAs(unknownSpoken(costs[index])),
        )
    }
}

/** Where a row stands in its list group. */
internal class GroupPlace(val index: Int, val count: Int, val modifier: Modifier = Modifier)

/**
 * One model or tool: its name (two lines at most), tokens and estimated cost in figure columns as wide as the
 * section's widest figures. Tools are hub ids such as `claude`, shown capitalized as providers are; [name]
 * replaces the shown name, such as a project's label. With [onClick] the row opens its detail; the unattributed
 * remainder is named in muted ink and opens nothing.
 */
@Composable
internal fun RankingRow(
    row: RankRow,
    place: GroupPlace,
    columns: RankColumns,
    tool: Boolean,
    name: String? = null,
    onClick: (() -> Unit)? = null,
) {
    Segment(
        index = place.index,
        count = place.count,
        modifier = place.modifier,
        onClick = onClick?.takeUnless { row.unattributed },
        onClickLabel = stringResource(R.string.action_open_detail),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                when {
                    name != null -> name
                    row.unattributed -> stringResource(R.string.usage_unattributed)
                    tool -> providerName(row.name)
                    else -> row.name
                },
                style = MaterialTheme.typography.bodyLarge,
                color = if (row.unattributed) MaterialTheme.colorScheme.onSurfaceVariant else Color.Unspecified,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            RankFigures(columns, place.index)
        }
    }
}

/** Shown when the chosen period has no models or tools: the hub sent none, which is not the same as zero. */
@Composable
internal fun RankingEmpty() = QuietLine(stringResource(R.string.overview_rank_empty))
