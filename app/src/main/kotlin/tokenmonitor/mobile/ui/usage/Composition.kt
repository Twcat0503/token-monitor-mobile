package tokenmonitor.mobile.ui.usage

import androidx.annotation.StringRes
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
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
import tokenmonitor.mobile.ui.common.Fact
import tokenmonitor.mobile.ui.common.FactSegment
import tokenmonitor.mobile.ui.common.FigureCell
import tokenmonitor.mobile.ui.common.QuietLine
import tokenmonitor.mobile.ui.common.Segment
import tokenmonitor.mobile.ui.common.moneyText
import tokenmonitor.mobile.ui.common.percentText
import tokenmonitor.mobile.ui.common.spokenAs
import tokenmonitor.mobile.ui.common.tokensText
import tokenmonitor.mobile.ui.common.unknownSpoken
import tokenmonitor.mobile.ui.common.widestWidth
import tokenmonitor.mobile.ui.overview.RankingEmpty
import tokenmonitor.mobile.ui.theme.Look

private object Composition {
    const val COST_WEIGHT = 1.3f
    const val ONE_PERCENT = 0.01

    /** Least column widths, which do not grow with the text: at large sizes the names need that room more. */
    val TOKENS_MIN = 64.dp
    val SHARE_MIN = 45.dp
    val BAR = 14.dp
    val GAP = 2.dp
    val SLIVER = 4.dp
    val INNER_CORNER = 3.dp
    val MARKER = 10.dp
    val LINE = 1.dp
}

/**
 * Tokens and estimated cost on the row step, as the Overview's panel for today sets them, and [share] (already a
 * text) when the figures are one tool's or model's part of the period.
 */
@Composable
internal fun Totals(tokens: Long?, costUsd: Double?, share: String?, display: DisplaySettings) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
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

/** What a page's token group shows: its figures, what they are made of, and further [facts] about them. */
internal class TokenGroup(
    val tokens: Long?,
    val costUsd: Double?,
    val composition: TokenComposition?,
    val share: String? = null,
    val facts: List<Fact> = emptyList(),
    @param:StringRes val unsplit: Int = R.string.usage_not_split,
)

/**
 * The figures, their composition and what else belongs to them as one group. A composition the hub did not send is a
 * sentence under the group; it is never drawn as an empty bar.
 */
internal fun LazyListScope.tokenGroup(group: TokenGroup, display: DisplaySettings) {
    val split = group.composition?.takeIf { it.parts.isNotEmpty() }
    val count = 1 + group.facts.size + if (split != null) 1 else 0
    item(key = "totals") { Segment(0, count) { Totals(group.tokens, group.costUsd, group.share, display) } }
    if (split != null) item(key = "composition") { Segment(1, count) { CompositionBlock(split, display) } }
    group.facts.forEachIndexed { index, fact ->
        item(key = "fact-$index") { FactSegment(fact, count - group.facts.size + index, count) }
    }
    if (split == null) {
        item(key = "composition") {
            if (group.composition == null) QuietLine(stringResource(group.unsplit)) else RankingEmpty()
        }
    }
}

/** A share of a whole, never rounded down to a misleading 0%. */
internal fun shareText(share: Double): String =
    if (share > 0 && share < Composition.ONE_PERCENT) "<1%" else percentText(share)

/** The token composition: one bar cut into its parts, then a row per part and the cache-hit line. */
@Composable
private fun CompositionBlock(composition: TokenComposition, display: DisplaySettings) {
    Column(Modifier.fillMaxWidth()) {
        val parts = composition.parts
        CompositionBar(parts.map { it.first to it.second })
        Spacer(Modifier.height(10.dp))
        val tokens = parts.map { tokensText(it.second, display.units) }
        val shares = parts.map { shareText(it.second.toDouble() / composition.total) }
        val hit = composition.cacheHitShare?.let(::shareText)
        val figures = Look.figures.inline
        val widths = Widths(
            tokens = widestWidth(tokens, figures, Composition.TOKENS_MIN),
            share = widestWidth(shares + listOfNotNull(hit), figures, Composition.SHARE_MIN),
        )
        parts.forEachIndexed { index, (part, _) -> PartRow(part, tokens[index], shares[index], widths) }
        if (hit != null) CacheHitRow(hit, widths)
    }
}

/** Shared by every row of the block, so tokens and shares line up in columns. */
private class Widths(val tokens: Dp, val share: Dp)

/** The rows under the bar carry every figure, so the bar itself is silent to TalkBack. */
@Composable
private fun CompositionBar(segments: List<Pair<TokenPart, Long>>) {
    val colors = segments.map { partColor(it.first) }
    val outline = MaterialTheme.colorScheme.outline
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(Composition.BAR)
            .clearAndSetSemantics {},
    ) {
        val gap = Composition.GAP.toPx()
        val widths = segmentWidths(
            segments.map { it.second },
            size.width - gap * (segments.size - 1),
            minimum = Composition.SLIVER.toPx(),
        )
        var x = 0f
        segments.forEachIndexed { index, (part, _) ->
            val width = widths[index]
            val outer = CornerRadius(size.height / 2)
            val inner = CornerRadius(minOf(Composition.INNER_CORNER.toPx(), width / 2))
            val start = if (index == 0) outer else inner
            val end = if (index == segments.lastIndex) outer else inner
            val shape = Path().apply {
                addRoundRect(RoundRect(Rect(Offset(x, 0f), Size(width, size.height)), start, end, end, start))
            }
            drawPath(shape, colors[index])
            if (part == TokenPart.Unclassified) drawPath(shape, outline, style = Stroke(Composition.LINE.toPx()))
            x += width + gap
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
    val figures = Look.figures.inline
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp)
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
            .padding(vertical = 7.dp)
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
            style = Look.figures.inline,
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier.width(widths.share),
        )
    }
}

/** A part's key; the unclassified one is a hole with an outline, as it is in the bar. */
@Composable
private fun Marker(part: TokenPart) {
    val key = Modifier
        .size(Composition.MARKER)
        .background(partColor(part), CircleShape)
    Box(
        if (part == TokenPart.Unclassified) {
            key.border(Composition.LINE, MaterialTheme.colorScheme.outline, CircleShape)
        } else {
            key
        },
    )
}

/** One hue from strong to pale; the order in the bar and the rows says which is which without it. */
@Composable
private fun partColor(part: TokenPart): Color {
    val tones = Look.tones
    return when (part) {
        TokenPart.Output -> tones.ramp[0]
        TokenPart.Input -> tones.ramp[1]
        TokenPart.CacheWrite -> tones.ramp[2]
        TokenPart.CacheRead -> tones.ramp.last()
        TokenPart.Unclassified -> tones.sheet
    }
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

/** Every money figure goes through the user's currency; used to hide a remainder that rounds to nothing. */
internal fun roundsToZero(usd: Double?, display: DisplaySettings): Boolean =
    usd == null || moneyText(usd, display) == moneyText(0.0, display)
