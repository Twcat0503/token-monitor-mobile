package tokenmonitor.mobile.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import tokenmonitor.mobile.ui.theme.Look

private object Group {
    val GAP = 2.dp
    val HEIGHT = 36.dp
    val INNER = CornerSize(6.dp)
    val OUTER = CornerSize(50)
    val PRESSED = RoundedCornerShape(6.dp)
    val PADDING = 14.dp
    val FILL_PADDING = 4.dp
}

/**
 * A choice of a few short words, one always chosen: Material's connected button group. The chosen one turns into a
 * pill, so it differs in shape as well as in color. [fill] shares the whole width between the options by the room
 * their words need, so that large text cuts none while they fit together.
 */
@Composable
fun <T> ConnectedSwitch(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    fill: Boolean = false,
) {
    val haptics = LocalHapticFeedback.current
    val scheme = MaterialTheme.colorScheme
    val style = MaterialTheme.typography.labelLarge
    val padding = if (fill) Group.FILL_PADDING else Group.PADDING
    Row(modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(Group.GAP)) {
        options.forEachIndexed { index, option ->
            val text = label(option)
            val need = widestWidth(listOf(text), style, 0.dp) + padding * 2
            ToggleButton(
                checked = option == selected,
                onCheckedChange = {
                    if (option != selected) {
                        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        onSelect(option)
                    }
                },
                modifier = (if (fill) Modifier.weight(need.value) else Modifier)
                    .heightIn(min = Group.HEIGHT)
                    .semantics { role = Role.RadioButton },
                shapes = shapes(index, options.lastIndex),
                colors = ToggleButtonDefaults.colors(
                    containerColor = Look.tones.inset,
                    contentColor = scheme.onSurfaceVariant,
                    checkedContainerColor = scheme.secondary,
                    checkedContentColor = scheme.onSecondary,
                ),
                contentPadding = PaddingValues(horizontal = padding, vertical = 6.dp),
            ) {
                Text(text, style = style, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

private fun shapes(index: Int, last: Int): ToggleButtonShapes {
    val start = if (index == 0) Group.OUTER else Group.INNER
    val end = if (index == last) Group.OUTER else Group.INNER
    return ToggleButtonShapes(
        shape = RoundedCornerShape(topStart = start, bottomStart = start, topEnd = end, bottomEnd = end),
        pressedShape = Group.PRESSED,
        checkedShape = CircleShape,
    )
}

/**
 * A section's heading with its switch at the end of the same line, or under it at full width when large text or a
 * long language leaves no room for both.
 */
@Composable
fun <T> HeadingWithSwitch(
    title: String,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val heading = @Composable {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() },
        )
    }
    val switch = @Composable { fill: Boolean ->
        ConnectedSwitch(options, selected, label, onSelect, Modifier, fill)
    }
    SubcomposeLayout(
        modifier
            .fillMaxWidth()
            // The switch's 48 dp targets are taller than the heading, so this is 6 dp less than a heading's own gaps.
            .padding(start = SheetMargin, end = SheetMargin, top = SectionGap - 6.dp, bottom = HeadingGap - 6.dp),
    ) { constraints ->
        val width = constraints.maxWidth
        val indent = (TextEdge - SheetMargin).roundToPx()
        val name = subcompose("heading", heading).map { it.measure(Constraints(maxWidth = width - indent)) }.first()
        val room = width - indent - name.width - SheetMargin.roundToPx()
        val inline = subcompose("inline") { switch(false) }.first()
        if (inline.maxIntrinsicWidth(Constraints.Infinity) <= room) {
            val placed = inline.measure(Constraints(maxWidth = room))
            val height = maxOf(name.height, placed.height)
            layout(width, height) {
                name.placeRelative(indent, (height - name.height) / 2)
                placed.placeRelative(width - placed.width, (height - placed.height) / 2)
            }
        } else {
            val placed = subcompose("below") { switch(true) }.first().measure(Constraints.fixedWidth(width))
            layout(width, name.height + placed.height) {
                name.placeRelative(indent, 0)
                placed.placeRelative(0, name.height)
            }
        }
    }
}
