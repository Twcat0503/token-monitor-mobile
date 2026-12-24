package tokenmonitor.mobile.ui.overview

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.summary.QuotaRow
import tokenmonitor.mobile.data.DisplaySettings
import tokenmonitor.mobile.ui.common.CriticalMark
import tokenmonitor.mobile.ui.common.RowMeter
import tokenmonitor.mobile.ui.common.Segment
import tokenmonitor.mobile.ui.common.UNKNOWN
import tokenmonitor.mobile.ui.common.clockText
import tokenmonitor.mobile.ui.common.dayText
import tokenmonitor.mobile.ui.common.figureText
import tokenmonitor.mobile.ui.common.hasPassed
import tokenmonitor.mobile.ui.common.providerName
import tokenmonitor.mobile.ui.common.rowDescription
import tokenmonitor.mobile.ui.common.timeOfDayText
import tokenmonitor.mobile.ui.common.widestWidth
import tokenmonitor.mobile.ui.common.windowName
import tokenmonitor.mobile.ui.theme.Look
import java.time.Instant

private object RowColumns {
    val METER_WIDTH = 48.dp

    /** A compact row's meter gives up this much of its width before a name is cut. */
    val METER_LEAST = 28.dp
    val MARKER = 16.dp
    val MARKER_GAP = 4.dp
    val TAG_GAP = 6.dp
    val TAG_MAX = 120.dp
    val GAP = 12.dp

    /** The least room, in body-text ems, a compact row's name keeps before its meter gives way. */
    const val NAME_EMS = 7f

    /** A provider cut shorter than this names nothing ("Cl…"), so the line breaks instead; widgets drop it then. */
    const val PROVIDER_LETTERS = 4

    const val HALF_TURN = 180f
}

/** Inside a segment that holds one line. */
internal val LinePadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)

/**
 * Column widths shared by every row of the all-windows section, sized to its widest figure (with the critical sign
 * where a row carries it) and reset text. [names] is what each row's name and account tag take uncut.
 */
internal class WindowColumns(val figure: Dp, val reset: Dp, private val names: List<Dp>) {
    /**
     * How wide the meters of compact rows are when names, meters and nothing else share [room]. A name too long
     * even beside the shortest meter breaks into two lines, so it does not count.
     */
    fun meter(room: Dp): Dp {
        val name = names.filter { it <= room - RowColumns.METER_LEAST }.maxOrNull() ?: 0.dp
        return (room - name).coerceIn(RowColumns.METER_LEAST, RowColumns.METER_WIDTH)
    }
}

@Composable
internal fun windowColumns(
    rows: List<QuotaRow>,
    now: Instant,
    display: DisplaySettings,
    short: Boolean,
    tag: (QuotaRow) -> String? = { null },
): WindowColumns {
    val (critical, others) = rows.partition { it.isCritical }
    val marker = if (critical.isEmpty()) 0.dp else RowColumns.MARKER + RowColumns.MARKER_GAP
    val resets = rows.map { resetText(it, now, short) }
    return WindowColumns(
        figure = maxOf(
            widestWidth(others.map { figureText(it, display) }, figureStyle(), 0.dp),
            widestWidth(critical.map { figureText(it, display) }, figureStyle(), 0.dp) + marker,
        ),
        reset = widestWidth(resets, Look.figures.inline, 0.dp),
        names = if (short) rows.map { nameWidth(it, tag(it)) } else emptyList(),
    )
}

@Composable
private fun nameWidth(row: QuotaRow, tag: String?): Dp {
    val window = stringResource(R.string.window_after_provider, windowName(row.window))
    val name = providerName(row.provider.provider) + window
    val tagged = tag?.let {
        RowColumns.TAG_GAP + widestWidth(listOf(it), MaterialTheme.typography.bodyMedium, 0.dp)
            .coerceAtMost(RowColumns.TAG_MAX)
    }
    return widestWidth(listOf(name), MaterialTheme.typography.bodyLarge, 0.dp) + (tagged ?: 0.dp)
}

/**
 * One window on one line: name and account tag, a short meter, the figure, and the reset as a clock time today or a
 * weekday later. When a name needs the room, the meters of all rows get shorter alike; then the name gives way, so
 * the tag that tells accounts apart stays readable.
 */
@Composable
internal fun CompactQuotaRow(
    row: QuotaRow,
    now: Instant,
    display: DisplaySettings,
    tag: String?,
    columns: WindowColumns,
) {
    val description = rowDescription(row, now, display, showProvider = true, tag = tag)
    BoxWithConstraints {
        val nameRoom = maxWidth - columns.figure - columns.reset - RowColumns.GAP * 3
        val bodySize = with(LocalDensity.current) { MaterialTheme.typography.bodyLarge.fontSize.toDp() }
        val meter = columns.meter(nameRoom)
        val drawn = nameRoom - meter >= bodySize * RowColumns.NAME_EMS
        CompactLine(row, now, display, tag, columns, description, meter.takeIf { drawn })
    }
}

/** [meter] is its width; null when the name keeps no room for a few words beside it, as at large font sizes. */
@Suppress("LongParameterList")
@Composable
private fun CompactLine(
    row: QuotaRow,
    now: Instant,
    display: DisplaySettings,
    tag: String?,
    columns: WindowColumns,
    description: String,
    meter: Dp?,
) {
    OneLine(description) {
        NameAndTag(row, tag, Modifier.weight(1f))
        if (meter != null) {
            Box(Modifier.width(meter)) { if (row.remainingShare != null) RowMeter(row) }
        }
        Figure(row, display, columns.figure)
        Reset(row, now, columns.reset, short = true)
    }
}

/** One window as one line of text: name and tag, then the figure and reset time. */
@Composable
internal fun TextQuotaRow(row: QuotaRow, now: Instant, display: DisplaySettings, tag: String?, columns: WindowColumns) {
    OneLine(rowDescription(row, now, display, showProvider = true, tag = tag)) {
        NameAndTag(row, tag, Modifier.weight(1f))
        Figure(row, display, columns.figure)
        Reset(row, now, columns.reset, short = false)
    }
}

@Composable
private fun OneLine(description: String, content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 28.dp)
            .clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RowColumns.GAP),
        content = content,
    )
}

/**
 * Provider, window kind and account tag on one baseline, measured by priority so the line still says which
 * window of which account it is when space runs out: the tag first (capped), then the window kind, and the
 * provider, which gives way first ("Anti… · 每週 Max"). When too little of the provider would be left to name it,
 * the window kind takes a second line of its own.
 */
@Composable
private fun NameAndTag(row: QuotaRow, tag: String?, modifier: Modifier) {
    val body = MaterialTheme.typography.bodyLarge
    val provider = providerName(row.provider.provider)
    val window = windowName(row.window)
    val shortest = widestWidth(listOf(shortestName(provider)), body, 0.dp)
    Layout(
        content = {
            listOf(provider, stringResource(R.string.window_after_provider, window), window).forEach {
                Text(it, style = body, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (tag != null) {
                Text(
                    tag,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        modifier = modifier,
    ) { measurables, constraints ->
        val gap = RowColumns.TAG_GAP.roundToPx()
        var room = constraints.maxWidth
        val tagPlaceable = measurables.getOrNull(3)?.measure(
            Constraints(maxWidth = minOf(room, RowColumns.TAG_MAX.roundToPx())),
        )
        if (tagPlaceable != null) room = (room - tagPlaceable.width - gap).coerceAtLeast(0)
        val besideProvider = measurables[1].maxIntrinsicWidth(constraints.maxHeight)
        val stacked = room - besideProvider < shortest.roundToPx()
        val windowPlaceable = measurables[if (stacked) 2 else 1]
            .measure(Constraints(maxWidth = if (stacked) constraints.maxWidth else room))
        if (!stacked) room = (room - windowPlaceable.width).coerceAtLeast(0)
        val providerPlaceable = measurables[0].measure(Constraints(maxWidth = room))
        val parts = listOfNotNull(providerPlaceable, windowPlaceable.takeUnless { stacked }, tagPlaceable)
        val baseline = parts.maxOf { it[FirstBaseline] }
        val firstLine = parts.maxOf { baseline - it[FirstBaseline] + it.height }
        val height = if (stacked) firstLine + windowPlaceable.height else firstLine
        val firstWidth = parts.sumOf { it.width } + if (tagPlaceable != null) gap else 0
        val used = if (stacked) maxOf(firstWidth, windowPlaceable.width) else firstWidth
        layout(constraints.constrainWidth(used), constraints.constrainHeight(height)) {
            if (stacked) windowPlaceable.place(0, firstLine)
            var x = 0
            parts.forEach { part ->
                if (part === tagPlaceable) x += gap
                part.place(x, baseline - part[FirstBaseline])
                x += part.width
            }
        }
    }
}

private fun shortestName(provider: String): String {
    val cut = provider.take(RowColumns.PROVIDER_LETTERS) + "…"
    return if (cut.length < provider.length) cut else provider
}

/** The figure, red only together with the critical sign: the color never carries the warning alone. */
@Composable
private fun Figure(row: QuotaRow, display: DisplaySettings, width: Dp) {
    Row(
        Modifier.width(width),
        horizontalArrangement = Arrangement.spacedBy(RowColumns.MARKER_GAP, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (row.isCritical) CriticalMark(size = RowColumns.MARKER)
        Text(
            figureText(row, display),
            style = figureStyle(),
            color = if (row.isCritical) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

@Composable
private fun Reset(row: QuotaRow, now: Instant, width: Dp, short: Boolean) {
    Text(
        resetText(row, now, short),
        style = Look.figures.inline,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.End,
        maxLines = 1,
        modifier = Modifier.width(width),
    )
}

@Composable
private fun figureStyle() = Look.figures.inline.copy(fontWeight = FontWeight.Medium)

/** The last segment of a capped list: how many rows it holds, or the way back to the short list. */
@Composable
internal fun MoreSegment(count: Int, total: Int, expanded: Boolean, onToggle: () -> Unit) {
    val label = if (expanded) {
        stringResource(R.string.overview_show_less)
    } else {
        stringResource(R.string.overview_show_all, total)
    }
    val state = stringResource(if (expanded) R.string.state_expanded else R.string.state_collapsed)
    val turned by animateFloatAsState(
        if (expanded) RowColumns.HALF_TURN else 0f,
        MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "more",
    )
    Segment(
        index = count - 1,
        count = count,
        modifier = Modifier.semantics { stateDescription = state },
        onClick = onToggle,
        padding = LinePadding,
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Icon(
                painterResource(R.drawable.ic_expand_more),
                null,
                Modifier
                    .size(20.dp)
                    .rotate(turned),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

/**
 * The reset as the leading window says it: a clock time today, with its weekday within the week, a date beyond; [short]
 * keeps only the weekday or date when it is not today.
 */
@Composable
private fun resetText(row: QuotaRow, now: Instant, short: Boolean): String {
    val resetsAt = row.window.resetsAt ?: return UNKNOWN
    if (hasPassed(resetsAt, now)) return stringResource(R.string.reset_passed_short)
    if (short) dayText(LocalContext.current, resetsAt, now)?.let { return it }
    return if (short) timeOfDayText(resetsAt) else clockText(resetsAt, now)
}
