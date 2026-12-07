package tokenmonitor.mobile.ui.common

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.text.style.TextOverflow

object Caption {
    /** Between the parts of a caption or an untitled session's name. */
    const val SEPARATOR = " · "

    /** Lines a money part may wrap to, so an amount is never cut off at large font sizes. */
    const val MONEY_LINES = 3
}

/**
 * The caption's parts on as many lines as they need. Lines break only between parts, and a line never ends in a
 * separator: the separator is placed only when the next part fits after it, so a time such as 上午11:53 stays
 * whole. A part wider than the whole line is cut short after [partMaxLines] lines; captions whose parts carry figures
 * the reader needs let them wrap instead.
 */
@Composable
fun CaptionLine(parts: List<String>, modifier: Modifier = Modifier, partMaxLines: Int = 1) {
    val style = MaterialTheme.typography.bodySmall
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Layout(
        content = {
            parts.forEach {
                Text(it, style = style, color = color, maxLines = partMaxLines, overflow = TextOverflow.Ellipsis)
            }
            repeat(parts.size - 1) { Text(Caption.SEPARATOR, style = style, color = color, maxLines = 1) }
        },
        modifier = modifier.spokenAs(parts.joinToString(", ")),
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val texts = measurables.take(parts.size).map { it.measure(loose) }
        val separators = measurables.drop(parts.size).map { it.measure(loose) }
        val lines = mutableListOf(mutableListOf<Pair<Placeable, Int>>())
        var x = 0
        texts.forEachIndexed { index, text ->
            val separator = separators.getOrNull(index - 1)
            if (separator != null && x + separator.width + text.width <= constraints.maxWidth) {
                lines.last() += separator to x
                x += separator.width
            } else if (separator != null) {
                lines += mutableListOf<Pair<Placeable, Int>>()
                x = 0
            }
            lines.last() += text to x
            x += text.width
        }
        // Latin and CJK fallback fonts have different ascents, so a line's parts share a baseline, not a top.
        val baselines = lines.map { line -> line.maxOf { (it, _) -> it[FirstBaseline] } }
        val heights = lines.mapIndexed { i, line ->
            line.maxOf { (it, _) -> baselines[i] - it[FirstBaseline] + it.height }
        }
        val width = lines.maxOf { line -> line.maxOf { (it, px) -> px + it.width } }
        layout(width.coerceIn(constraints.minWidth, constraints.maxWidth), heights.sum()) {
            var top = 0
            lines.forEachIndexed { i, line ->
                line.forEach { (placeable, px) -> placeable.place(px, top + baselines[i] - placeable[FirstBaseline]) }
                top += heights[i]
            }
        }
    }
}
