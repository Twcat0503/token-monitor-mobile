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
import tokenmonitor.mobile.core.summary.Balances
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

/** The red square that leads a critical figure. */
private object Mark {
    val SIZE = 8.dp
    val GAP = 8.dp
}

/**
 * One quota window as a departure-board row: reset time and countdown first, then what it is, then what is
 * left. The time column is sized in figures so it widens with the user's font scale instead of wrapping.
 * [tag] tells the row apart from the same window of another account ([withAccountTag]). [captions] are further
 * lines under the name, such as a balance's grants or its spend by period.
 */
@Composable
fun DepartureRow(
    row: QuotaRow,
    now: Instant,
    display: DisplaySettings,
    showProvider: Boolean,
    modifier: Modifier = Modifier,
    tag: String? = null,
    captions: List<List<String>> = emptyList(),
) {
    val critical = row.isCritical
    val colors = Station.colors
    val details = if (showProvider) emptyList() else detailParts(row)
    val description = listOf(rowDescription(row, now, display, showProvider, tag))
        .plus((listOf(details) + captions).filter { it.isNotEmpty() }.map { it.joinToString(", ") })
        .joinToString(". ")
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
            if (details.isNotEmpty()) CaptionLine(details, partMaxLines = Caption.MONEY_LINES)
            captions.forEach { CaptionLine(it, partMaxLines = Caption.MONEY_LINES) }
            RowMeter(row)
        }
        Row(
            Modifier.widthIn(min = shareColumnWidth()),
            horizontalArrangement = Arrangement.spacedBy(Mark.GAP, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (critical) {
                Box(
                    Modifier
                        .size(Mark.SIZE)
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

/** Room for any share, a two-figure critical one with its square included, so every meter on the page is as long. */
@Composable
private fun shareColumnWidth(): Dp {
    val style = Station.figures.row
    val marked = widestWidth(listOf("88%"), style, 0.dp) + Mark.SIZE + Mark.GAP
    return widestWidth(listOf("100%"), style, marked)
}

/**
 * A quota's meter, critical-red at the threshold; or a balance's derived meter, in ink only because it measures this
 * month's inferred funds, not a quota.
 */
@Composable
private fun RowMeter(row: QuotaRow) {
    val colors = Station.colors
    val critical = row.isCritical
    val outline = MaterialTheme.colorScheme.outline
    when {
        row.remainingShare != null -> Meter(
            remaining = row.remainingShare,
            timeLeft = row.elapsedShare?.let { 1 - it },
            track = colors.meterTrack,
            fill = if (critical) colors.critical else colors.meterFill,
            hand = if (critical) colors.critical else outline,
        )

        row.balanceShare != null -> Meter(row.balanceShare, null, colors.meterTrack, colors.meterFill, outline)
    }
}

/**
 * Wide enough for the longest reset time and countdown in the user's language and font size, measured instead
 * of fixed: Chinese countdowns ("23 小時 59 分") are wider than the figure count that fits English, and a
 * wrapped countdown breaks the row's rhythm. Never narrower than [Columns.TIME_FIGURES] figures.
 */
@Composable
internal fun timeColumnWidth(): Dp {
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
            if (!Balances.isMoney(row.window)) UnknownMark(Station.figures.inline)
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

/**
 * What the row says under its name on Limits: the window's length, whether its boundary ends the window rather than
 * resetting it, and the limit a money figure is measured against, saying that a spent figure is spent.
 */
@Composable
private fun detailParts(row: QuotaRow): List<String> {
    val window = row.window
    val limit = window.limit?.takeIf { it > 0 && Balances.isMoney(window) }
    val spent = figureKind(row) == FigureKind.Spent
    val limitText = if (spent) R.string.window_money_spent_of else R.string.window_money_limit
    return listOfNotNull(
        row.windowMinutes?.let { stringResource(R.string.window_length, windowLengthText(it)) },
        when (window.boundaryKind?.trim()?.lowercase()) {
            "expiry" -> stringResource(R.string.window_expires)
            "mixed" -> stringResource(R.string.window_resets_and_expires)
            else -> null
        }?.takeIf { window.resetsAt != null },
        limit?.let {
            stringResource(limitText, amountText(it, Balances.currency(row.provider, window)))
        },
    )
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

        else -> when (figureKind(row)) {
            FigureKind.Spent -> stringResource(R.string.value_spent, figure)
            FigureKind.Share -> stringResource(display.shareValue(), figure)
            FigureKind.Left -> stringResource(R.string.value_left, figure)
        }
    }
    val reset = when {
        row.window.resetsAt == null && Balances.isMoney(row.window) -> null

        else -> resetDescription(
            row.window.resetsAt,
            now,
            expiry = row.window.boundaryKind?.trim()?.lowercase() == "expiry",
        )
    }
    val critical = stringResource(R.string.overview_critical).takeIf { row.isCritical }
    return listOfNotNull(title, amount, reset, critical).joinToString(". ")
}

/** What a row's figure states, so it is spoken as what it is. */
internal enum class FigureKind { Spent, Left, Share }

/** Money a spend window used, money a balance has left, else the share left, else any amount left. */
internal fun figureKind(row: QuotaRow): FigureKind = when {
    Balances.isSpend(row.window) && row.window.used != null -> FigureKind.Spent
    Balances.isCredits(row.window) && Balances.creditsAmount(row.provider, row.window) != null -> FigureKind.Left
    row.remainingShare != null -> FigureKind.Share
    else -> FigureKind.Left
}

/**
 * Money windows show their money (docs/research/hub-api.md, "Credits, balances and spend"): what a spend window used
 * and what a balance has left, in their own currency; other windows show the share left, or the amount left.
 */
internal fun figureText(row: QuotaRow, display: DisplaySettings): String {
    val window = row.window
    val share = row.remainingShare
    return when (figureKind(row)) {
        FigureKind.Spent -> amountText(requireNotNull(window.used), Balances.currency(row.provider, window))

        FigureKind.Share -> percentText(display.shown(requireNotNull(share)))

        FigureKind.Left -> when {
            Balances.isCredits(window) -> Balances.creditsAmount(row.provider, window)
                ?.let { amountText(it, Balances.currency(row.provider, window)) }

            else -> window.remaining?.let { amountText(it, window.currency) }
        } ?: UNKNOWN
    }
}

@Composable
fun UnknownMark(style: TextStyle, modifier: Modifier = Modifier) {
    Text(UNKNOWN, style = style, modifier = modifier.spokenAs(stringResource(R.string.value_unknown)))
}
