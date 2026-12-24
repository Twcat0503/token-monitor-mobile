package tokenmonitor.mobile.ui.usage

import android.text.format.DateFormat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.model.History
import tokenmonitor.mobile.core.model.HistoryDay
import tokenmonitor.mobile.core.prefs.RankMetric
import tokenmonitor.mobile.core.summary.TrendDay
import tokenmonitor.mobile.core.summary.Trends
import tokenmonitor.mobile.data.DisplaySettings
import tokenmonitor.mobile.ui.common.moneyText
import tokenmonitor.mobile.ui.common.tokensText
import tokenmonitor.mobile.ui.theme.Look
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.WeekFields
import java.util.Locale

private object Chart {
    val HEIGHT = 132.dp

    /** A day with next to no usage is still a dot, not an empty place. */
    val MIN_BAR = 3.dp
    val GAP = 4.dp
    val NARROW_GAP = 1.5.dp
    val NARROW = 9.dp
    val CORNER = 8.dp
    val CELL_GAP = 2.dp
    val CELL = RoundedCornerShape(30)
    val MONTH_GAP = 12.dp
    val RING = 1.5.dp
    val KEY = 12.dp
    const val MONTHS_PER_ROW = 3
    const val DAYS_PER_WEEK = 7
}

/**
 * One column per day of the range, scaled to the range's busiest day, whose figure stands at the top. Days without
 * usage stay blank; a day with usage opens its detail. A changed metric or range grows the columns to their new height.
 */
@Composable
internal fun DailyBars(days: List<TrendDay>, metric: RankMetric, display: DisplaySettings, onDay: (LocalDate) -> Unit) {
    val values = days.map { Trends.value(it.usage, metric) ?: 0.0 }
    val peak = values.maxOrNull() ?: 0.0
    val locale = LocalConfiguration.current.locales[0]
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(Modifier.fillMaxWidth()) {
        Text(
            metricText(peak, metric, display),
            style = MaterialTheme.typography.bodySmall,
            color = muted,
            modifier = Modifier
                .align(Alignment.End)
                .padding(bottom = 4.dp)
                .clearAndSetSemantics {},
        )
        ExactTargets {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(Chart.HEIGHT),
            ) {
                days.forEachIndexed { index, day ->
                    DayColumn(
                        share = if (peak > 0) (values[index] / peak).toFloat() else 0f,
                        spoken = day.usage?.let { daySpoken(it, metric, display, locale) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    ) { onDay(day.date) }
                }
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
        ) {
            val format = remember(locale) { dateFormat(locale, "MMMd") }
            Text(days.first().date.format(format), style = MaterialTheme.typography.bodySmall, color = muted)
            Spacer(Modifier.weight(1f))
            Text(days.last().date.format(format), style = MaterialTheme.typography.bodySmall, color = muted)
        }
    }
}

/**
 * The column is the target, the full height of the chart, so a short bar is as easy to hit as a tall one. A press
 * lights the whole column behind the bar, since a ripple would not read on one this narrow.
 */
@Composable
private fun DayColumn(share: Float, spoken: String?, modifier: Modifier, onClick: () -> Unit) {
    val ink = MaterialTheme.colorScheme.primary
    val lit = Look.tones.meter.track
    val shown by animateFloatAsState(share, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "day")
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val target = if (spoken != null) {
        Modifier
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClickLabel = stringResource(R.string.action_open_detail),
                onClick = onClick,
            )
            .semantics { contentDescription = spoken }
    } else {
        Modifier.clearAndSetSemantics {}
    }
    Box(
        modifier
            .then(target)
            .drawBehind {
                val gap = (if (size.width > Chart.NARROW.toPx()) Chart.GAP else Chart.NARROW_GAP).toPx()
                val width = (size.width - gap).coerceAtLeast(1f)
                val left = (size.width - width) / 2
                val corner = CornerRadius(minOf(width / 2, Chart.CORNER.toPx()))
                if (pressed) drawRoundRect(lit, Offset(left, 0f), Size(width, size.height), corner)
                if (share > 0f) {
                    val height = (size.height * shown).coerceIn(Chart.MIN_BAR.toPx(), size.height)
                    drawRoundRect(ink, Offset(left, size.height - height), Size(width, height), corner)
                }
            },
    )
}

/**
 * Twelve small months, three to a row, each week a line starting on the locale's first weekday. A day's square
 * takes its heat level on the composition ramp, a day without usage is a hole to the sheet, and today is ringed in
 * ink; days before History begins and after the last day are left out. The key names the metric shaded.
 */
@Composable
internal fun YearCalendar(
    history: History,
    months: List<YearMonth>,
    metric: RankMetric,
    view: CalendarView,
    onDay: (LocalDate) -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val byDate = remember(history) { history.daily.orEmpty().associateBy { it.date } }
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ExactTargets {
            months.chunked(Chart.MONTHS_PER_ROW).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(Chart.MONTH_GAP)) {
                    row.forEach { month ->
                        val withYear = month == months.first() || month.monthValue == 1
                        MonthGrid(month, withYear, locale, Modifier.weight(1f)) { date ->
                            val day = byDate[date]
                            DayCell(
                                level = Trends.level(day, metric, history),
                                today = date == view.today,
                                spoken = day?.let { daySpoken(it, metric, view.display, locale) },
                                shown = view.covers(date),
                            ) { onDay(date) }
                        }
                    }
                }
            }
        }
        LevelKey(metric)
    }
}

/**
 * Days set edge to edge are each their own touch target. Widening a small one to the platform's 48 dp would only
 * reach into its neighbours, and accessibility services, given the widened area less what later days cover, would
 * draw each day's focus a cell away from the day.
 */
@Composable
private fun ExactTargets(content: @Composable () -> Unit) {
    val platform = LocalViewConfiguration.current
    val exact = remember(platform) {
        object : ViewConfiguration by platform {
            override val minimumTouchTargetSize: DpSize = DpSize.Zero
        }
    }
    CompositionLocalProvider(LocalViewConfiguration provides exact, content = content)
}

/** What the calendar marks: the first day History has a row for, the last day it covers and the phone's today. */
internal class CalendarView(
    private val start: LocalDate?,
    val end: LocalDate,
    val today: LocalDate,
    val display: DisplaySettings,
) {
    /** Whether History speaks for [date] at all; before its first row it holds no record, not a record of none. */
    fun covers(date: LocalDate): Boolean = !date.isAfter(end) && (start == null || !date.isBefore(start))
}

@Composable
private fun MonthGrid(
    month: YearMonth,
    withYear: Boolean,
    locale: Locale,
    modifier: Modifier,
    cell: @Composable (LocalDate) -> Unit,
) {
    val first = WeekFields.of(locale).firstDayOfWeek
    val lead = (month.atDay(1).dayOfWeek.value - first.value + Chart.DAYS_PER_WEEK) % Chart.DAYS_PER_WEEK
    val slots = List(lead) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
    val label = remember(month, withYear, locale) {
        month.format(dateFormat(locale, if (withYear) "yMMM" else "MMM"))
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Chart.CELL_GAP)) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            modifier = Modifier
                .padding(bottom = 4.dp)
                .semantics { heading() },
        )
        slots.chunked(Chart.DAYS_PER_WEEK).forEach { week ->
            Row(horizontalArrangement = Arrangement.spacedBy(Chart.CELL_GAP)) {
                repeat(Chart.DAYS_PER_WEEK) { index ->
                    Box(
                        Modifier
                            .weight(1f)
                            .aspectRatio(1f),
                    ) { week.getOrNull(index)?.let { cell(it) } }
                }
            }
        }
    }
}

@Composable
private fun DayCell(level: Int, today: Boolean, spoken: String?, shown: Boolean, onClick: () -> Unit) {
    if (!shown) return
    val fill = levelColor(level)
    val ink = MaterialTheme.colorScheme.onSurface
    val target = if (spoken != null) {
        Modifier
            .clickable(onClickLabel = stringResource(R.string.action_open_detail), onClick = onClick)
            .semantics { contentDescription = spoken }
    } else {
        Modifier.clearAndSetSemantics {}
    }
    Box(
        Modifier
            .fillMaxSize()
            .clip(Chart.CELL)
            .then(target)
            .then(if (today) Modifier.border(Chart.RING, ink, Chart.CELL) else Modifier)
            .padding(if (today) Chart.RING * 2 else 0.dp)
            .background(fill, Chart.CELL),
    )
}

/** The metric shaded, then less to more, the five levels as the calendar draws them. */
@Composable
private fun LevelKey(metric: RankMetric) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val shaded = when (metric) {
        RankMetric.Tokens -> R.string.trends_shaded_tokens
        RankMetric.Cost -> R.string.trends_shaded_cost
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(shaded),
            style = MaterialTheme.typography.bodySmall,
            color = muted,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
        )
        LevelSteps(muted)
    }
}

@Composable
private fun LevelSteps(muted: Color) {
    Row(
        Modifier.clearAndSetSemantics {},
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.trends_less), style = MaterialTheme.typography.bodySmall, color = muted)
        Spacer(Modifier.size(4.dp))
        for (level in 0..Trends.MAX_LEVEL) {
            Box(
                Modifier
                    .size(Chart.KEY)
                    .background(levelColor(level), Chart.CELL),
            )
        }
        Spacer(Modifier.size(4.dp))
        Text(stringResource(R.string.trends_more), style = MaterialTheme.typography.bodySmall, color = muted)
    }
}

/** A hole for no usage, then the composition's ramp from pale to strong. */
@Composable
private fun levelColor(level: Int): Color {
    val tones = Look.tones
    val steps = listOf(tones.sheet) + tones.ramp.asReversed()
    return steps[level.coerceIn(0, steps.lastIndex)]
}

/** A day's figure in [metric]: tokens in the user's units, cost in their currency. */
internal fun metricText(value: Double?, metric: RankMetric, display: DisplaySettings): String = when (metric) {
    RankMetric.Tokens -> tokensText(value?.toLong(), display.units)
    RankMetric.Cost -> moneyText(value, display)
}

/** "Tue, Dec 3: 1.2M", the date and the chosen figure, as TalkBack reads a bar or a calendar day. */
@Composable
private fun daySpoken(day: HistoryDay, metric: RankMetric, display: DisplaySettings, locale: Locale): String =
    stringResource(
        R.string.trends_day_spoken,
        day.date.format(dateFormat(locale, "MMMMEEEEd")),
        metricText(Trends.value(day, metric), metric, display),
    )

/** The locale's own order and words for a date [skeleton] such as `MMMd`. */
internal fun dateFormat(locale: Locale, skeleton: String): DateTimeFormatter =
    DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale)
