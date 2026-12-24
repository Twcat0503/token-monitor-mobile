package tokenmonitor.mobile.ui.usage

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.model.History
import tokenmonitor.mobile.core.model.HistoryDay
import tokenmonitor.mobile.core.summary.TokenCompositions
import tokenmonitor.mobile.core.summary.TrendKind
import tokenmonitor.mobile.core.summary.TrendParts
import tokenmonitor.mobile.core.summary.Trends
import tokenmonitor.mobile.ui.common.Fact
import tokenmonitor.mobile.ui.common.FactGroup
import tokenmonitor.mobile.ui.common.QuietLine
import tokenmonitor.mobile.ui.common.SectionHeading
import tokenmonitor.mobile.ui.common.SheetMargin
import tokenmonitor.mobile.ui.common.durationText
import tokenmonitor.mobile.ui.theme.Look
import java.text.NumberFormat
import java.time.Duration
import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.time.temporal.ChronoUnit

private object DayLimits {
    /** Devices upload token components for this many latest days (docs/research/hub-api.md, "`/api/history`"). */
    const val COMPONENT_DAYS = 30L
}

/**
 * One History day as the hub sent it: the days with usage on either side, its tokens and cost, its composition when
 * the hub kept it, its messages and active time, then its tools and models, ranked by the Trends metric, with what
 * the hub could not name. Rows open nothing: a tool's or model's own detail shows a whole period, not the day.
 */
internal fun LazyListScope.dayDetail(page: DetailPage) {
    val state = page.history
    val history = state.history
    val date = dayOf(page.target)
    val day = date?.let { wanted -> history?.daily?.firstOrNull { it.date == wanted } }
    when {
        history == null -> item(key = "note") { historyNote(state)?.let { QuietLine(it) } }
        day == null -> item(key = "note") { QuietLine(stringResource(R.string.day_gone)) }
        else -> dayParts(page, history, day)
    }
}

private fun LazyListScope.dayParts(page: DetailPage, history: History, day: HistoryDay) {
    val display = page.display
    val metric = display.trendMetric
    val today = phoneDay(page.now)
    item(key = "steps") {
        DaySteps(history.dayBefore(day.date), history.dayAfter(day.date)) { date ->
            page.onStep(UsageTarget(UsageTarget.Kind.Day, date.toString(), page.target.period))
        }
    }
    if (!day.date.isBefore(today)) item(key = "today") { QuietLine(stringResource(R.string.day_today_note)) }
    item(key = "heading") { SectionHeading(stringResource(R.string.usage_tokens)) }
    val composition = TokenCompositions.day(day)
    val gone = composition == null && ChronoUnit.DAYS.between(day.date, today) >= DayLimits.COMPONENT_DAYS
    tokenGroup(
        TokenGroup(
            day.tokens,
            day.costUsd,
            composition,
            unsplit = if (gone) R.string.day_not_split_old else R.string.usage_not_split,
        ),
        display,
    )
    item(key = "facts-heading") { SectionHeading(stringResource(R.string.day_facts)) }
    item(key = "facts") { DayFacts(day) }
    rankingList(
        RankingList("tools", R.string.overview_tools, tool = true, R.string.day_tools_unknown),
        TrendParts.parts(day, TrendKind.Tool, metric)?.let { visible(it, display) },
        display,
    )
    rankingList(
        RankingList("models", R.string.overview_models, tool = false, R.string.day_models_unknown),
        TrendParts.parts(day, TrendKind.Model, metric)?.let { visible(it, display) },
        display,
    )
}

/**
 * The previous and next days with usage, each named and taking this day's place, so every day is a step away from
 * one opened on a wide target such as a 7-day column.
 */
@Composable
private fun DaySteps(previous: LocalDate?, next: LocalDate?, onStep: (LocalDate) -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val shown = remember(locale) { dateFormat(locale, "MMMEd") }
    val spoken = remember(locale) { dateFormat(locale, "MMMMEEEEd") }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = SheetMargin, vertical = 4.dp),
    ) {
        previous?.let { date ->
            val description = stringResource(R.string.day_previous, date.format(spoken))
            DayStep(date.format(shown), description, R.drawable.ic_chevron_left, leading = true) { onStep(date) }
        }
        Spacer(Modifier.weight(1f))
        next?.let { date ->
            val description = stringResource(R.string.day_next, date.format(spoken))
            DayStep(date.format(shown), description, R.drawable.ic_chevron_right, leading = false) { onStep(date) }
        }
    }
}

@Composable
private fun DayStep(label: String, spoken: String, icon: Int, leading: Boolean, onClick: () -> Unit) {
    val glyph = @Composable { Icon(painterResource(icon), null, Modifier.size(20.dp)) }
    val near = 12.dp
    val far = 18.dp
    FilledTonalButton(
        onClick = onClick,
        shapes = ButtonDefaults.shapes(),
        modifier = Modifier.semantics { contentDescription = spoken },
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = Look.tones.inset,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        contentPadding = PaddingValues(start = if (leading) near else far, end = if (leading) far else near),
    ) {
        if (leading) glyph()
        Text(
            label,
            maxLines = 1,
            modifier = Modifier
                .padding(horizontal = 4.dp)
                .clearAndSetSemantics {},
        )
        if (!leading) glyph()
    }
}

/** Messages and active time; the hub sends `0` for either when it does not know, so a zero is left out. */
@Composable
private fun DayFacts(day: HistoryDay) {
    val locale = LocalConfiguration.current.locales[0]
    val facts = buildList {
        day.messages?.takeIf { it > 0 }?.let {
            add(Fact(R.string.usage_fact_messages, NumberFormat.getIntegerInstance(locale).format(it), figure = true))
        }
        day.activeTimeMs?.takeIf { it > 0 }?.let {
            add(Fact(R.string.day_active_time, durationText(Duration.ofMillis(it)), figure = true))
        }
    }
    if (facts.isEmpty()) {
        QuietLine(stringResource(R.string.day_facts_unknown))
        return
    }
    FactGroup(facts)
}

/** The day a target names, or null for a name that is not an ISO date. */
internal fun dayOf(target: UsageTarget): LocalDate? = try {
    LocalDate.parse(target.name)
} catch (_: DateTimeParseException) {
    null
}
