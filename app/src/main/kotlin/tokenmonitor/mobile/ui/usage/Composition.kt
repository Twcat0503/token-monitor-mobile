package tokenmonitor.mobile.ui.usage

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.summary.TokenComposition
import tokenmonitor.mobile.core.summary.TokenPart
import tokenmonitor.mobile.data.DisplaySettings
import tokenmonitor.mobile.ui.common.FigureCell
import tokenmonitor.mobile.ui.common.Hairline
import tokenmonitor.mobile.ui.common.PageMargin
import tokenmonitor.mobile.ui.common.figureColumnWidth
import tokenmonitor.mobile.ui.common.moneyText
import tokenmonitor.mobile.ui.common.percentText
import tokenmonitor.mobile.ui.common.spokenAs
import tokenmonitor.mobile.ui.common.tokensText
import tokenmonitor.mobile.ui.common.unknownSpoken
import tokenmonitor.mobile.ui.common.widestWidth
import tokenmonitor.mobile.ui.overview.RankingEmpty
import tokenmonitor.mobile.ui.theme.Station

private object Composition {
    const val TOKEN_FIGURES = 4.3f
    const val SHARE_FIGURES = 3f
    const val COST_WEIGHT = 1.3f
    const val ONE_PERCENT = 0.01
    val BAR = 10.dp
    val GAP = 2.dp
    val MARKER = 8.dp
}

/**
 * Tokens and estimated cost on the row step, as the Overview's today strip sets them, and [share] (already a
 * text) when the figures are one tool's or model's part of the period.
 */
@Composable
internal fun Totals(tokens: Long?, costUsd: Double?, share: String?, display: DisplaySettings) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = PageMargin, end = PageMargin, top = 4.dp, bottom = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        FigureCell(
            tokensText(tokens, display.units),
            stringResource(R.string.usage_caption_tokens),
            Modifier.weight(1f),
        )
        FigureCell(
            moneyText(costUsd, display),
            stringResource(R.string.usage_caption_cost),
            Modifier.weight(Composition.COST_WEIGHT),
        )
        if (share != null) {
            FigureCell(share, stringResource(R.string.usage_caption_share), Modifier.weight(1f))
        }
    }
}

/** A share of a whole, never rounded down to a misleading 0%. */
internal fun shareText(share: Double): String =
    if (share > 0 && share < Composition.ONE_PERCENT) "<1%" else percentText(share)

/**
 * The token composition: one flat bar cut into the parts, then a row per part (marker, name, tokens, share) and
 * the cache-hit line. Absent components say so in words; they are never drawn as an empty bar.
 */
@Composable
internal fun CompositionBlock(composition: TokenComposition?, display: DisplaySettings) {
    when {
        composition == null -> Note(stringResource(R.string.usage_not_split))

        composition.parts.isEmpty() -> RankingEmpty()

        else -> Column(Modifier.fillMaxWidth()) {
            val parts = composition.parts
            CompositionBar(parts.map { partColor(it.first) to it.second })
            Spacer(Modifier.height(12.dp))
            val tokens = parts.map { tokensText(it.second, display.units) }
            val shares = parts.map { shareText(it.second.toDouble() / composition.total) }
            val hit = composition.cacheHitShare?.let(::shareText)
            val figures = Station.figures.inline
            val widths = Widths(
                tokens = widestWidth(tokens, figures, figureColumnWidth(Composition.TOKEN_FIGURES)),
                share = widestWidth(shares + listOfNotNull(hit), figures, figureColumnWidth(Composition.SHARE_FIGURES)),
            )
            parts.forEachIndexed { index, (part, _) ->
                Hairline(Modifier.padding(horizontal = PageMargin))
                PartRow(part, tokens[index], shares[index], widths)
            }
            Hairline(Modifier.padding(horizontal = PageMargin))
            if (hit != null) {
                CacheHitRow(hit, widths)
                Hairline(Modifier.padding(horizontal = PageMargin))
            }
        }
    }
}

/** Shared by every row of the block, so tokens and shares line up in columns. */
private class Widths(val tokens: Dp, val share: Dp)

/** The rows under the bar carry every figure, so the bar itself is silent to TalkBack. */
@Composable
private fun CompositionBar(segments: List<Pair<Color, Long>>) {
    Canvas(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = PageMargin)
            .height(Composition.BAR)
            .clearAndSetSemantics {},
    ) {
        val gap = Composition.GAP.toPx()
        val widths = segmentWidths(
            segments.map { it.second },
            size.width - gap * (segments.size - 1),
            minimum = Composition.GAP.toPx(),
        )
        var x = 0f
        segments.forEachIndexed { index, (color, _) ->
            drawRect(color, Offset(x, 0f), Size(widths[index], size.height))
            x += widths[index] + gap
        }
    }
}

/**
 * Segment widths in proportion to [values] over [available], each at least [minimum] so a sliver stays visible;
 * the room a sliver gains comes out of the widest segment.
 */
internal fun segmentWidths(values: List<Long>, available: Float, minimum: Float): List<Float> {
    val total = values.sum().toFloat()
    if (total <= 0f || available <= 0f) return values.map { 0f }
    val raised = values.map { maxOf(it / total * available, minimum) }
    val excess = raised.sum() - available
    if (excess <= 0f) return raised
    val widest = raised.indices.maxBy { raised[it] }
    return raised.mapIndexed { index, width -> if (index == widest) maxOf(minimum, width - excess) else width }
}

@Composable
private fun PartRow(part: TokenPart, tokens: String, share: String, widths: Widths) {
    val figures = Station.figures.inline
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = PageMargin, vertical = 12.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Marker(part)
            Text(partName(part), style = MaterialTheme.typography.bodyLarge)
        }
        Text(
            tokens,
            style = figures,
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier
                .width(widths.tokens)
                .spokenAs(unknownSpoken(tokens)),
        )
        Text(share, style = figures, textAlign = TextAlign.End, maxLines = 1, modifier = Modifier.width(widths.share))
    }
}

/** Cache reads as a share of all prompt input, its figure in the share column. */
@Composable
private fun CacheHitRow(share: String, widths: Widths) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = PageMargin, vertical = 12.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            stringResource(R.string.usage_cache_hits),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            share,
            style = Station.figures.inline,
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier.width(widths.share),
        )
    }
}

/** The 8 dp square key; the unclassified part is the empty track, so its square gets an outline to show. */
@Composable
private fun Marker(part: TokenPart) {
    val square = Modifier
        .size(Composition.MARKER)
        .background(partColor(part))
    Box(
        if (part == TokenPart.Unclassified) {
            square.border(1.dp, MaterialTheme.colorScheme.outline)
        } else {
            square
        },
    )
}

/**
 * The neutral ramp from pale grey to ink; unclassified is the meter's empty track. No hue: red and amber mean
 * other things.
 */
@Composable
private fun partColor(part: TokenPart): Color = when (part) {
    TokenPart.CacheRead -> Station.colors.paleInk
    TokenPart.CacheWrite -> MaterialTheme.colorScheme.outline
    TokenPart.Input -> MaterialTheme.colorScheme.onSurfaceVariant
    TokenPart.Output -> Station.colors.meterFill
    TokenPart.Unclassified -> Station.colors.meterTrack
}

@Composable
private fun partName(part: TokenPart): String = stringResource(
    when (part) {
        TokenPart.CacheRead -> R.string.usage_part_cache_read
        TokenPart.CacheWrite -> R.string.usage_part_cache_write
        TokenPart.Input -> R.string.usage_part_input
        TokenPart.Output -> R.string.usage_part_output
        TokenPart.Unclassified -> R.string.usage_part_unclassified
    },
)

/** A muted sentence where figures would be, for something the hub did not send. */
@Composable
internal fun Note(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = PageMargin, vertical = 14.dp),
    )
}

/** Every money figure goes through the user's currency; used to hide a remainder that rounds to nothing. */
internal fun roundsToZero(usd: Double?, display: DisplaySettings): Boolean =
    usd == null || moneyText(usd, display) == moneyText(0.0, display)
