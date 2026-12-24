package tokenmonitor.mobile.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.summary.Balances
import tokenmonitor.mobile.core.summary.QuotaRow
import tokenmonitor.mobile.data.DisplaySettings
import tokenmonitor.mobile.ui.theme.Look
import java.time.Duration
import java.time.Instant

/**
 * One quota window: what it is and what is left of it on one line, its meter over the whole width so that a group's
 * meters compare at a glance, then when it returns and how long that takes. [tag] tells the window apart from the
 * same one of another account ([withAccountTag]). [captions] are further lines under the name, such as a balance's
 * grants or its spend by period.
 */
@Composable
fun QuotaItem(
    row: QuotaRow,
    now: Instant,
    display: DisplaySettings,
    showProvider: Boolean,
    tag: String? = null,
    captions: List<List<String>> = emptyList(),
) {
    val details = if (showProvider) emptyList() else detailParts(row)
    val description = listOf(rowDescription(row, now, display, showProvider, tag))
        .plus((listOf(details) + captions).filter { it.isNotEmpty() }.map { it.joinToString(", ") })
        .joinToString(". ")
    Column(
        Modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = description },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.Top) {
            Column(
                Modifier
                    .weight(1f)
                    .padding(top = 2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                QuotaName(row, showProvider, tag)
                if (details.isNotEmpty()) CaptionLine(details, partMaxLines = Caption.MONEY_LINES)
                captions.forEach { CaptionLine(it, partMaxLines = Caption.MONEY_LINES) }
            }
            QuotaFigure(row, display)
        }
        RowMeter(row, Modifier.padding(top = 10.dp))
        ResetRow(row, now, Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun QuotaName(row: QuotaRow, showProvider: Boolean, tag: String?) {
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
}

/** What the window has left, with a sign and in red once it is almost used up. */
@Composable
private fun QuotaFigure(row: QuotaRow, display: DisplaySettings) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        if (row.isCritical) CriticalMark()
        Text(
            text = figureText(row, display),
            style = Look.figures.row,
            color = if (row.isCritical) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
        )
    }
}

/**
 * A quota's meter, red from the threshold on; or a balance's derived meter, without a time mark because it measures
 * this month's inferred funds and not a window.
 */
@Composable
fun RowMeter(row: QuotaRow, modifier: Modifier = Modifier, height: Dp = 8.dp) {
    val tones = Look.tones
    when {
        row.remainingShare != null -> PaceMeter(
            remaining = row.remainingShare,
            timeLeft = row.elapsedShare?.let { 1 - it },
            colors = if (row.isCritical) tones.criticalMeter else tones.meter,
            modifier = modifier,
            height = height,
        )

        row.balanceShare != null -> PaceMeter(row.balanceShare, null, tones.meter, modifier, height)
    }
}

@Composable
private fun ResetRow(row: QuotaRow, now: Instant, modifier: Modifier) {
    val resetsAt = row.window.resetsAt
    val style = Look.figures.inline
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    if (resetsAt == null) {
        if (!Balances.isMoney(row.window)) {
            Text(stringResource(R.string.overview_no_reset), modifier, style = style, color = muted)
        }
        return
    }
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            clockText(resetsAt, now),
            style = style.copy(fontWeight = FontWeight.Medium),
            modifier = Modifier.weight(1f),
        )
        Text(
            if (hasPassed(resetsAt, now)) {
                stringResource(R.string.reset_passed_short)
            } else {
                durationText(Duration.between(now, resetsAt))
            },
            style = style,
            color = muted,
        )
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
