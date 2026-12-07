package tokenmonitor.mobile.ui.overview

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.prefs.RankPeriod
import tokenmonitor.mobile.core.summary.RankRow
import tokenmonitor.mobile.data.DisplaySettings
import tokenmonitor.mobile.ui.common.PageMargin
import tokenmonitor.mobile.ui.common.figureColumnWidth
import tokenmonitor.mobile.ui.common.moneyText
import tokenmonitor.mobile.ui.common.providerName
import tokenmonitor.mobile.ui.common.spokenAs
import tokenmonitor.mobile.ui.common.tokensText
import tokenmonitor.mobile.ui.common.unknownSpoken
import tokenmonitor.mobile.ui.common.widestWidth
import tokenmonitor.mobile.ui.theme.Station

private object Ranking {
    const val TOKEN_FIGURES = 4.3f
    const val COST_FIGURES = 3.6f
    val RULE = 2.dp
}

/**
 * A ranking section's heading: the title on the left and the period switch on its baseline at the right. The
 * switch is three words, the chosen one in ink over a 2 dp rule, the others muted: no pills or segmented buttons.
 */
@Composable
internal fun RankingHeading(title: String, period: RankPeriod, onPeriod: (RankPeriod) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            // The options' 48 dp targets centre the title, so 14 dp here puts it where a section heading sits.
            .padding(start = PageMargin, end = PageMargin - 8.dp, top = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        Row(Modifier.selectableGroup()) {
            RankPeriod.entries.forEach { option ->
                SwitchOption(periodLabel(option), option == period) { onPeriod(option) }
            }
        }
    }
}

/** One word of a switch: in ink over a 2 dp rule when chosen, muted otherwise, on a 48 dp target. */
@Composable
internal fun SwitchOption(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val ink = MaterialTheme.colorScheme.onSurface
    Box(
        modifier
            .heightIn(min = 48.dp)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) ink else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.drawBehind {
                if (selected) {
                    val rule = Ranking.RULE.toPx()
                    drawRect(ink, Offset(0f, size.height + rule), Size(size.width, rule))
                }
            },
        )
    }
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
 * The figure texts of every row in a ranking, so all rows share column widths sized to the widest. Without
 * [showCost] the cost column is an empty slot as wide as [costs], for breakdowns the hub sends in tokens only, so
 * their tokens still line up with the lists around them.
 */
internal class RankColumns(val tokens: List<String>, val costs: List<String>, val showCost: Boolean = true)

/** [rows]' columns; without [showCost], [costSlot] holds the cost texts of the lists to line up with. */
internal fun rankColumns(
    rows: List<RankRow>,
    display: DisplaySettings,
    showCost: Boolean = true,
    costSlot: List<String> = emptyList(),
) = RankColumns(
    tokens = rows.map { tokensText(it.tokens, display.units) },
    costs = if (showCost) rows.map { moneyText(it.costUsd, display) } else costSlot,
    showCost = showCost,
)

/** Row [index]'s tokens and cost in the ranking's measured columns; [modifier] goes on each figure. */
@Composable
internal fun RankFigures(columns: RankColumns, index: Int, modifier: Modifier = Modifier) {
    val figures = Station.figures.inline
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
    val costWidth = widestWidth(columns.costs, figures, figureColumnWidth(Ranking.COST_FIGURES))
    if (columns.showCost) {
        val cost = columns.costs[index]
        Text(
            cost,
            style = figures,
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = modifier
                .width(costWidth)
                .spokenAs(unknownSpoken(cost)),
        )
    } else {
        Spacer(Modifier.width(costWidth))
    }
}

/**
 * One model or tool: its name (two lines at most), tokens and estimated cost in figure columns as wide as the
 * section's widest figures. Tools are hub ids such as `claude`, shown capitalized as providers are; [name]
 * replaces the shown name, such as a project's label. With [onClick] the row opens its detail; the unattributed
 * remainder is named in muted ink and opens nothing.
 */
@Composable
internal fun RankingRow(
    row: RankRow,
    index: Int,
    columns: RankColumns,
    tool: Boolean,
    name: String? = null,
    onClick: (() -> Unit)? = null,
) {
    val open = onClick?.takeUnless { row.unattributed }
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .then(
                if (open != null) {
                    Modifier.clickable(onClickLabel = stringResource(R.string.action_open_detail), onClick = open)
                } else {
                    Modifier
                },
            )
            .padding(horizontal = PageMargin, vertical = 12.dp)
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
        RankFigures(columns, index)
    }
}

/** Shown when the chosen period has no models or tools: the hub sent none, which is not the same as zero. */
@Composable
internal fun RankingEmpty() {
    Text(
        stringResource(R.string.overview_rank_empty),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = PageMargin, vertical = 14.dp),
    )
}
