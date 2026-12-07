package tokenmonitor.mobile.ui.usage

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.model.History
import tokenmonitor.mobile.core.model.HistoryDay
import tokenmonitor.mobile.core.summary.TokenCompositions
import tokenmonitor.mobile.core.summary.Trends
import tokenmonitor.mobile.ui.common.Hairline
import tokenmonitor.mobile.ui.common.PageMargin
import tokenmonitor.mobile.ui.common.SectionHeading
import tokenmonitor.mobile.ui.common.connectionMessage
import tokenmonitor.mobile.ui.common.durationText
import java.text.NumberFormat
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeParseException
import java.time.temporal.ChronoUnit

private object DayLimits {
    /** Devices upload token components for this many latest days (docs/research/hub-api.md, "`/api/history`"). */
    const val COMPONENT_DAYS = 30L
    val STEP_PADDING = 12.dp

    /** A chevron's glyph sits this far inside its 20 dp box; the outer side gives it back to meet the page margin. */
    val CHEVRON_INSET = 7.dp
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
    val reason = state.failure
    when {
        history == null && reason != null && !state.loading -> item(key = "note") {
            Note(stringResource(R.string.trends_failed, connectionMessage(reason)))
        }

        history == null -> item(key = "note") { Note(stringResource(R.string.trends_loading)) }

        day == null -> item(key = "note") { Note(stringResource(R.string.day_gone)) }

        else -> dayParts(page, history, day)
    }
}

private fun LazyListScope.dayParts(page: DetailPage, history: History, day: HistoryDay) {
    val display = page.display
    val metric = display.trendMetric
    val today = page.now.atZone(ZoneId.systemDefault()).toLocalDate()
    item(key = "steps") {
        DaySteps(history.dayBefore(day.date), history.dayAfter(day.date)) { date ->
            page.onStep(UsageTarget(UsageTarget.Kind.Day, date.toString(), page.target.period))
        }
    }
    if (!day.date.isBefore(today)) item(key = "today") { Note(stringResource(R.string.day_today_note)) }
    item(key = "heading") { SectionHeading(stringResource(R.string.usage_tokens)) }
    item(key = "totals") { Totals(day.tokens, day.costUsd, share = null, display) }
    item(key = "composition") {
        val composition = TokenCompositions.day(day)
        if (composition == null && ChronoUnit.DAYS.between(day.date, today) >= DayLimits.COMPONENT_DAYS) {
            Note(stringResource(R.string.day_not_split_old))
        } else {
            CompositionBlock(composition, display)
        }
    }
    item(key = "facts-heading") { SectionHeading(stringResource(R.string.day_facts)) }
    item(key = "facts") { DayFacts(day) }
    rankingList(
        RankingList("tools", R.string.overview_tools, tool = true, R.string.day_tools_unknown),
        Trends.tools(day, metric)?.let { visible(it, display) },
        display,
    )
    rankingList(
        RankingList("models", R.string.overview_models, tool = false, R.string.day_models_unknown),
        Trends.models(day, metric)?.let { visible(it, display) },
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
            .padding(horizontal = PageMargin - DayLimits.STEP_PADDING),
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
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        Modifier
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = spoken }
            .padding(
                start = if (leading) DayLimits.STEP_PADDING - DayLimits.CHEVRON_INSET else DayLimits.STEP_PADDING,
                end = if (leading) DayLimits.STEP_PADDING else DayLimits.STEP_PADDING - DayLimits.CHEVRON_INSET,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val glyph = @Composable { Icon(painterResource(icon), null, Modifier.size(20.dp), tint = muted) }
        if (leading) glyph()
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = muted,
            maxLines = 1,
            modifier = Modifier.clearAndSetSemantics {},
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
        Note(stringResource(R.string.day_facts_unknown))
        return
    }
    Column(Modifier.fillMaxWidth()) {
        facts.forEach { fact ->
            Hairline(Modifier.padding(horizontal = PageMargin))
            FactRow(fact)
        }
        Hairline(Modifier.padding(horizontal = PageMargin))
    }
}

/** The day a target names, or null for a name that is not an ISO date. */
internal fun dayOf(target: UsageTarget): LocalDate? = try {
    LocalDate.parse(target.name)
} catch (_: DateTimeParseException) {
    null
}
