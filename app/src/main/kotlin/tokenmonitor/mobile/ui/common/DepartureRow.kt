package tokenmonitor.mobile.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.summary.QuotaRow
import tokenmonitor.mobile.data.DisplaySettings
import tokenmonitor.mobile.ui.theme.Station
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

private object Columns {
    const val TIME_FIGURES = 5.6f
    const val LONGEST_DAYS = 28
    const val LONGEST_HOURS = 23
    const val LONGEST_MINUTES = 59
    const val WIDEST_CLOCK_HOUR = 12
}

/**
 * One quota window as a departure-board row: reset time and countdown first, then what it is, then what is
 * left. The time column is sized in figures so it widens with the user's font scale instead of wrapping.
 * [tag] tells the row apart from the same window of another account ([withAccountTag]).
 */
@Composable
fun DepartureRow(
    row: QuotaRow,
    now: Instant,
    display: DisplaySettings,
    showProvider: Boolean,
    modifier: Modifier = Modifier,
    tag: String? = null,
) {
    val critical = row.isCritical
    val colors = Station.colors
    val description = rowDescription(row, now, display, showProvider, tag)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = PageMargin, vertical = 14.dp)
            .clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.Top,
    ) {
        ResetColumn(row, now, Modifier.width(timeColumnWidth()))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val name = windowName(row.window)
            val provider = providerName(row.provider.provider)
            Text(
                text = withAccountTag(
                    if (showProvider) stringResource(R.string.provider_window, provider, name) else name,
                    tag,
                    MaterialTheme.colorScheme.onSurfaceVariant,
                ),
                style = MaterialTheme.typography.bodyLarge,
            )
            if (!showProvider) DetailLine(row)
            if (row.remainingShare != null) {
                Meter(
                    remaining = row.remainingShare,
                    timeLeft = row.elapsedShare?.let { 1 - it },
                    track = colors.meterTrack,
                    fill = if (critical) colors.critical else colors.meterFill,
                    hand = if (critical) colors.critical else MaterialTheme.colorScheme.outline,
                )
            }
        }
        Row(
            Modifier.widthIn(min = 56.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (critical) {
                Box(
                    Modifier
                        .size(8.dp)
                        .background(colors.critical),
                )
            }
            Text(
                text = figureText(row, display),
                style = Station.figures.row,
                color = if (critical) colors.critical else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.End,
            )
        }
    }
}

/**
 * Wide enough for the longest reset time and countdown in the user's language and font size, measured instead
 * of fixed: Chinese countdowns ("23 小時 59 分") are wider than the figure count that fits English, and a
 * wrapped countdown breaks the row's rhythm. Never narrower than [Columns.TIME_FIGURES] figures.
 */
@Composable
private fun timeColumnWidth(): Dp {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val inline = Station.figures.inline
    val noon = LocalDate.now().atTime(Columns.WIDEST_CLOCK_HOUR, Columns.LONGEST_MINUTES)
        .atZone(ZoneId.systemDefault()).toInstant()
    val samples = listOf(
        timeOfDayText(noon) to inline.copy(fontWeight = FontWeight.Medium),
        stringResource(R.string.duration_days_hours, Columns.LONGEST_DAYS, Columns.LONGEST_HOURS) to inline,
        stringResource(R.string.duration_hours_minutes, Columns.LONGEST_HOURS, Columns.LONGEST_MINUTES) to inline,
    )
    val minimum = figureColumnWidth(Columns.TIME_FIGURES)
    return remember(samples, density) {
        val widest = samples.maxOf { (text, style) -> measurer.measure(text, style, maxLines = 1).size.width }
        maxOf(with(density) { widest.toDp() }, minimum)
    }
}

@Composable
private fun ResetColumn(row: QuotaRow, now: Instant, modifier: Modifier) {
    val resetsAt = row.window.resetsAt
    Column(modifier) {
        if (resetsAt == null) {
            UnknownMark(Station.figures.inline)
        } else {
            Text(
                timeOfDayText(resetsAt),
                style = Station.figures.inline.copy(fontWeight = FontWeight.Medium),
            )
            Text(
                if (hasPassed(resetsAt, now)) {
                    stringResource(R.string.reset_passed_short)
                } else {
                    durationText(Duration.between(now, resetsAt))
                },
                style = Station.figures.inline,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DetailLine(row: QuotaRow) {
    row.window.windowMinutes?.takeIf { it > 0 }?.let {
        Text(
            stringResource(R.string.window_length, windowLengthText(it)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** What TalkBack reads for the whole row: name, what is left or spent, when it resets, and the critical state. */
@Composable
internal fun rowDescription(
    row: QuotaRow,
    now: Instant,
    display: DisplaySettings,
    showProvider: Boolean,
    tag: String?,
): String {
    val name = windowName(row.window)
    val provider = providerName(row.provider.provider)
    val title = listOfNotNull(
        if (showProvider) stringResource(R.string.provider_window, provider, name) else name,
        tag,
    ).joinToString(", ")
    val figure = figureText(row, display)
    val amount = when {
        figure == UNKNOWN -> stringResource(R.string.value_unknown)
        row.remainingShare == null && row.window.metric == "spend" -> stringResource(R.string.value_spent, figure)
        row.remainingShare != null -> stringResource(display.shareValue(), figure)
        else -> stringResource(R.string.value_left, figure)
    }
    val reset = resetDescription(row.window.resetsAt, now)
    val critical = stringResource(R.string.overview_critical).takeIf { row.isCritical }
    return listOfNotNull(title, amount, reset, critical).joinToString(". ")
}

/** Percent left when the window has a meter; otherwise the absolute amount the window is about. */
internal fun figureText(row: QuotaRow, display: DisplaySettings): String {
    val window = row.window
    val used = window.used
    val remaining = window.remaining
    val share = row.remainingShare
    return when {
        share != null -> percentText(display.shown(share))
        window.metric == "spend" && used != null -> amountText(used, window.currency, display)
        remaining != null -> amountText(remaining, window.currency, display)
        else -> UNKNOWN
    }
}

@Composable
fun UnknownMark(style: TextStyle, modifier: Modifier = Modifier) {
    Text(UNKNOWN, style = style, modifier = modifier.spokenAs(stringResource(R.string.value_unknown)))
}
