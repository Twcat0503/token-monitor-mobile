package tokenmonitor.mobile.ui.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import tokenmonitor.mobile.R
import tokenmonitor.mobile.ui.theme.Station

/** The compact-window margin, which the top app bar title also uses, so every screen shares one left edge. */
val PageMargin = 16.dp

/** The top app bar on a short window: just its 48 dp targets, so a phone on its side keeps the height for figures. */
private val ShortBarHeight = 48.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StationTopBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val colors = Station.colors
    TopAppBar(
        title = {
            Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        modifier = modifier,
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.action_back))
                }
            }
        },
        actions = actions,
        expandedHeight = if (isShortWindow()) ShortBarHeight else TopAppBarDefaults.TopAppBarExpandedHeight,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = colors.shell,
            scrolledContainerColor = colors.shell,
            titleContentColor = colors.onShell,
            navigationIconContentColor = colors.onShell,
            actionIconContentColor = colors.onShell,
        ),
    )
}

/**
 * A column width measured in inline figures, so it grows with the user's font scale as the figures do.
 * Android 14+ scales large sp values less than small ones, so one large sp width would lag behind its text.
 */
@Composable
fun figureColumnWidth(figures: Float): Dp = with(
    LocalDensity.current,
) { Station.figures.inline.fontSize.toDp() } * figures

@Composable
fun Hairline(modifier: Modifier = Modifier) {
    HorizontalDivider(modifier, thickness = Dp.Hairline, color = Station.colors.hairline)
}

/**
 * A flat meter of what is left. The hand is a vertical tick at the share of the window's time that is left:
 * when the fill stops short of the hand, the quota runs out before it resets.
 */
@Composable
fun Meter(
    remaining: Double?,
    timeLeft: Double?,
    track: Color,
    fill: Color,
    hand: Color,
    modifier: Modifier = Modifier,
    height: Dp = 4.dp,
) {
    val handOverhang = height / 2 + 2.dp
    Canvas(
        modifier
            .fillMaxWidth()
            .height(height + handOverhang * 2),
    ) {
        val top = handOverhang.toPx()
        val barHeight = height.toPx()
        drawRect(track, Offset(0f, top), Size(size.width, barHeight))
        if (remaining != null) {
            drawRect(fill, Offset(0f, top), Size(size.width * remaining.toFloat(), barHeight))
        }
        if (timeLeft != null) {
            val handWidth = 2.dp.toPx()
            val x = (size.width * timeLeft.toFloat()).coerceIn(0f, size.width - handWidth)
            drawRect(hand, Offset(x, 0f), Size(handWidth, size.height))
        }
    }
}

@Composable
fun SectionHeading(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .padding(start = PageMargin, end = PageMargin, top = 28.dp, bottom = 8.dp)
            .semantics { heading() },
    )
}

/** A square signal marker and one line of text; tappable when it leads somewhere. */
@Composable
fun SignalLine(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .then(if (onClick != null) Modifier.clickable(onClickLabel = onClickLabel, onClick = onClick) else Modifier)
            .padding(horizontal = PageMargin, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier
                .size(8.dp)
                .background(color),
        )
        Text(text, style = MaterialTheme.typography.bodyMedium, color = color, modifier = Modifier.weight(1f))
    }
}

/**
 * A figure on the row step over its caption; a long figure steps down to the inline size instead of wrapping, and
 * keeps the full step's height so the captions of neighbouring cells stay level.
 */
@Composable
fun FigureCell(value: String, caption: String, modifier: Modifier = Modifier) {
    val line = lineHeight(Station.figures.row)
    Column(modifier.semantics(mergeDescendants = true) {}) {
        BasicText(
            value,
            modifier = Modifier
                .heightIn(min = line)
                .wrapContentHeight(Alignment.Bottom)
                .spokenAs(unknownSpoken(value)),
            style = Station.figures.row.copy(color = MaterialTheme.colorScheme.onSurface),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(
                minFontSize = Station.figures.inline.fontSize,
                maxFontSize = Station.figures.row.fontSize,
            ),
        )
        Text(caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun EmptyState(title: String, body: String, modifier: Modifier = Modifier, action: @Composable () -> Unit = {}) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = PageMargin, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        action()
    }
}
