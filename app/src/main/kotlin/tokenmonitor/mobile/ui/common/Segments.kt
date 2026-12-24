package tokenmonitor.mobile.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import tokenmonitor.mobile.R
import tokenmonitor.mobile.ui.theme.Look

private object Corners {
    val outer = 20.dp
    val inner = 4.dp

    /** A pressed or chosen segment rounds off, as Material's own lists do. */
    val active = 20.dp
}

/** Around the check in a switch's thumb. */
private val CheckMargin = 2.dp

/** Between the segments of one group. */
val SegmentGap = 2.dp

/** Inside a segment; with [SheetMargin] it puts the text on [TextEdge]. */
val SegmentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)

/** Segment [index] of a group of [count], with the gap above it and the margin beside it. */
fun Modifier.segment(index: Int): Modifier = padding(
    start = SheetMargin,
    end = SheetMargin,
    top = if (index > 0) SegmentGap else 0.dp,
)

@Composable
fun segmentShapes(index: Int, count: Int): ListItemShapes {
    val top = if (index == 0) Corners.outer else Corners.inner
    val bottom = if (index == count - 1) Corners.outer else Corners.inner
    val active = RoundedCornerShape(Corners.active)
    return ListItemDefaults.shapes(
        shape = RoundedCornerShape(top, top, bottom, bottom),
        selectedShape = active,
        pressedShape = active,
        focusedShape = active,
        hoveredShape = RoundedCornerShape(top, top, bottom, bottom),
        draggedShape = active,
    )
}

/** The shapes of two tiles side by side on top of a group. */
@Composable
fun tileShapes(first: Boolean): ListItemShapes {
    val start = if (first) Corners.outer else Corners.inner
    val end = if (first) Corners.inner else Corners.outer
    val rest = RoundedCornerShape(start, end, Corners.inner, Corners.inner)
    return segmentShapes(1, count = 3).copy(shape = rest, hoveredShape = rest)
}

@Composable
internal fun segmentColors(container: Color): ListItemColors {
    val scheme = MaterialTheme.colorScheme
    return ListItemDefaults.segmentedColors(
        containerColor = container,
        contentColor = scheme.onSurface,
        leadingContentColor = scheme.onSurfaceVariant,
        trailingContentColor = scheme.onSurfaceVariant,
        supportingContentColor = scheme.onSurfaceVariant,
        selectedContainerColor = scheme.secondaryContainer,
        selectedContentColor = scheme.onSecondaryContainer,
        selectedLeadingContentColor = scheme.onSecondaryContainer,
        selectedTrailingContentColor = scheme.onSecondaryContainer,
        selectedSupportingContentColor = scheme.onSecondaryContainer,
    )
}

/**
 * One row of a list group: Material's segmented list item in the page's tones, holding whatever [content] draws. With
 * [onClick] it opens something, which [onClickLabel] names to TalkBack.
 */
@Composable
fun Segment(
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    container: Color = Look.tones.inset,
    padding: PaddingValues = SegmentPadding,
    content: @Composable () -> Unit,
) {
    val place = modifier
        .fillMaxWidth()
        .segment(index)
    val shapes = segmentShapes(index, count)
    if (onClick == null) {
        SegmentedListItem(shapes, place, colors = segmentColors(container), contentPadding = padding, content = content)
    } else {
        SegmentedListItem(
            onClick = onClick,
            shapes = shapes,
            modifier = place.semantics { onClickLabel?.let { onClick(it, null) } },
            colors = segmentColors(container),
            contentPadding = padding,
            content = content,
        )
    }
}

/** A segment that is a single block, such as a chart with its figures. */
@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable () -> Unit) = Segment(0, 1, modifier, content = content)

/** A row of a [RowGroup], told its place and how many there are. */
typealias GroupRow = @Composable (index: Int, count: Int) -> Unit

/** Rows as one group, for groups whose rows come and go. */
@Composable
fun RowGroup(rows: List<GroupRow>, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) { rows.forEachIndexed { index, row -> row(index, rows.size) } }
}

/** A setting that opens a choice or a page, or does something: its name over what it is set to. */
@Composable
fun ValueRow(title: String, body: String?, index: Int = 0, count: Int = 1, onClick: () -> Unit) {
    SegmentedListItem(
        onClick = onClick,
        shapes = segmentShapes(index, count),
        modifier = Modifier.segment(index),
        supportingContent = body?.let { { Text(it) } },
        verticalAlignment = Alignment.CenterVertically,
        colors = segmentColors(Look.tones.inset),
        contentPadding = SegmentPadding,
    ) { Text(title) }
}

/** A setting that is on or off; the whole row switches it. */
@Composable
fun SwitchRow(
    title: String,
    body: String?,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    index: Int = 0,
    count: Int = 1,
) {
    val change = withToggleHaptics(onChange)
    val inset = Look.tones.inset
    SegmentedListItem(
        checked = checked,
        onCheckedChange = change,
        shapes = segmentShapes(index, count).let { it.copy(selectedShape = it.shape) },
        modifier = Modifier.segment(index),
        supportingContent = body?.let { { Text(it) } },
        trailingContent = { AppSwitch(checked, null) },
        verticalAlignment = Alignment.CenterVertically,
        // The switch says that it is on; a second color for the whole row would only shout it.
        colors = segmentColors(inset).copy(
            selectedContainerColor = inset,
            selectedContentColor = MaterialTheme.colorScheme.onSurface,
            selectedSupportingContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
        contentPadding = SegmentPadding,
    ) { Text(title) }
}

/**
 * One option of a choice that stays on the page; the chosen one rounds off and carries a check. [figure] stands before
 * the check.
 */
@Composable
fun OptionRow(
    selected: Boolean,
    index: Int,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    body: String? = null,
    figure: (@Composable () -> Unit)? = null,
    title: @Composable () -> Unit,
) {
    SegmentedListItem(
        selected = selected,
        onClick = onClick,
        shapes = segmentShapes(index, count),
        modifier = modifier
            .segment(index)
            .semantics { role = Role.RadioButton },
        supportingContent = body?.let { { Text(it) } },
        trailingContent = {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                figure?.invoke()
                Box(Modifier.size(24.dp)) { if (selected) Icon(painterResource(R.drawable.ic_check), null) }
            }
        },
        verticalAlignment = Alignment.CenterVertically,
        colors = segmentColors(Look.tones.inset),
        contentPadding = SegmentPadding,
        content = title,
    )
}

/** Material's switch with a check on its thumb, so that being on never rests on color alone. */
@Composable
fun AppSwitch(checked: Boolean, onChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier) {
    Switch(
        checked = checked,
        onCheckedChange = onChange?.let { withToggleHaptics(it) },
        modifier = modifier,
        thumbContent = if (checked) {
            { Icon(painterResource(R.drawable.ic_check), null, Modifier.padding(CheckMargin)) }
        } else {
            null
        },
    )
}

@Composable
private fun withToggleHaptics(onChange: (Boolean) -> Unit): (Boolean) -> Unit {
    val haptics = LocalHapticFeedback.current
    return { on ->
        haptics.performHapticFeedback(if (on) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
        onChange(on)
    }
}
