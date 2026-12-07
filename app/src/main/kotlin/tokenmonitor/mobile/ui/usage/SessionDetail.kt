package tokenmonitor.mobile.ui.usage

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.model.SessionSummary
import tokenmonitor.mobile.core.prefs.RankPeriod
import tokenmonitor.mobile.core.summary.RankRow
import tokenmonitor.mobile.core.summary.SessionGroup
import tokenmonitor.mobile.core.summary.Sessions
import tokenmonitor.mobile.data.DisplaySettings
import tokenmonitor.mobile.ui.common.Caption
import tokenmonitor.mobile.ui.common.Hairline
import tokenmonitor.mobile.ui.common.PageMargin
import tokenmonitor.mobile.ui.common.SectionHeading
import tokenmonitor.mobile.ui.common.clockText
import tokenmonitor.mobile.ui.common.providerName
import tokenmonitor.mobile.ui.common.tokensText
import tokenmonitor.mobile.ui.overview.RankingRow
import tokenmonitor.mobile.ui.overview.periodLabel
import tokenmonitor.mobile.ui.overview.rankColumns
import tokenmonitor.mobile.ui.theme.Station
import java.text.NumberFormat
import java.time.Instant

/**
 * One session in its period with the subagent and review sessions it started folded in: their tokens, cost and
 * share, the composition (sessions send their uncached input), the session's facts, its models and, when it
 * started others, a row for itself and one for each.
 */
internal fun LazyListScope.sessionDetail(page: DetailPage) {
    val target = page.target
    val display = page.display
    val summary = page.summary
    val group = Sessions.find(summary, target.name)
    if (group == null) {
        item(key = "gone") { Note(stringResource(R.string.usage_session_gone)) }
        return
    }
    item(key = "name") { SessionName(group.session) }
    item(key = "heading") { PeriodHeading(target.period) }
    item(key = "totals") {
        Totals(group.totalTokens, group.costUsd, periodShare(group.totalTokens, summary?.totalTokens), display)
    }
    item(key = "composition") { CompositionBlock(group.composition, display) }
    item(key = "facts-heading") { SectionHeading(stringResource(R.string.usage_session_facts)) }
    item(key = "facts") { Facts(page, group) }
    rankingList(
        RankingList("models", R.string.overview_models, tool = false, R.string.usage_session_models_unknown),
        group.models(display.overview.metric)?.let { visible(it, display) },
        display,
    )
    if (group.children.isNotEmpty()) {
        subagents(group, display, page.now) { page.onOpen(UsageTarget(UsageTarget.Kind.Session, it, target.period)) }
    }
}

/** The session's name in full, since the bar would cut a title; a review says what it is under it. */
@Composable
private fun SessionName(session: SessionSummary) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = PageMargin, end = PageMargin, top = 12.dp),
    ) {
        Text(
            sessionName(session),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
        )
        if (session.isBackgroundReview) {
            Text(
                stringResource(R.string.usage_background_review),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** The Tokens heading with the period where the switch would be: a session belongs to its period. */
@Composable
private fun PeriodHeading(period: RankPeriod) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = PageMargin, end = PageMargin, top = 14.dp)
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.usage_tokens),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        Text(
            periodLabel(period),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * One line of a session's or day's facts; [figure] values are set in the figure face, and a fact that names another
 * session opens it with [onClick].
 */
internal class Fact(
    @StringRes val label: Int,
    val value: String,
    val figure: Boolean = false,
    val onClick: (() -> Unit)? = null,
)

/**
 * What the hub says about the session itself; anything it did not send is left out. "Last used" is the group's,
 * so it matches the time on the session's row; the parent session opens its own detail.
 */
@Composable
private fun Facts(page: DetailPage, group: SessionGroup) {
    val session = group.session
    val now = page.now
    val locale = LocalConfiguration.current.locales[0]
    val parentKey = Sessions.parentKey(group.key, session)
    val parent = parentKey?.let { page.summary?.sessions?.get(it) }
    val facts = buildList {
        add(Fact(R.string.usage_fact_tool, providerName(session.client)))
        add(Fact(R.string.usage_fact_project, projectLabelOf(session) ?: stringResource(R.string.usage_no_project)))
        if (parentKey != null && parent != null) {
            val open = { page.onOpen(UsageTarget(UsageTarget.Kind.Session, parentKey, page.target.period)) }
            add(Fact(R.string.usage_fact_parent, sessionName(parent), onClick = open))
        }
        session.startedAt?.let { add(Fact(R.string.usage_fact_started, clockText(it, now))) }
        group.lastUsedAt?.let { add(Fact(R.string.usage_fact_last_used, clockText(it, now))) }
        session.messageCount?.let {
            add(Fact(R.string.usage_fact_messages, NumberFormat.getIntegerInstance(locale).format(it), figure = true))
        }
        session.latestModel?.takeIf { it.isNotBlank() }?.let { add(Fact(R.string.usage_fact_latest_model, it)) }
        contextText(session, page.display)?.let { add(Fact(R.string.usage_fact_context, it, figure = true)) }
    }
    Column(Modifier.fillMaxWidth()) {
        facts.forEach { fact ->
            Hairline(Modifier.padding(horizontal = PageMargin))
            FactRow(fact)
        }
        Hairline(Modifier.padding(horizontal = PageMargin))
    }
}

@Composable
internal fun FactRow(fact: Fact) {
    val open = fact.onClick
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .then(
                if (open != null) {
                    Modifier.clickable(onClickLabel = stringResource(R.string.action_open_detail), onClick = open)
                } else {
                    Modifier.semantics(mergeDescendants = true) {}
                },
            )
            .padding(horizontal = PageMargin, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            stringResource(fact.label),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.alignByBaseline(),
        )
        Text(
            fact.value,
            style = if (fact.figure) Station.figures.inline else MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.End,
            modifier = Modifier
                .weight(1f)
                .alignByBaseline(),
        )
    }
}

/** "118K of 200K · 59%", only when the hub read both the context and the window it fills. */
@Composable
private fun contextText(session: SessionSummary, display: DisplaySettings): String? {
    val used = session.contextTokens ?: return null
    val window = session.contextWindow?.takeIf { it > 0 } ?: return null
    val of = stringResource(R.string.usage_of, tokensText(used, display.units), tokensText(window, display.units))
    return of + Caption.SEPARATOR + shareText(used.toDouble() / window)
}

/**
 * The session's own figures as "This session", then each session it started, opening its own detail, under a
 * heading that names what they are: subagents, background reviews or both.
 */
private fun LazyListScope.subagents(
    group: SessionGroup,
    display: DisplaySettings,
    now: Instant,
    onOpen: (String) -> Unit,
) {
    val own = group.session
    val rows = listOf(RankRow(group.key, own.totalTokens, own.costUsd)) +
        group.children.map { RankRow(it.key, it.session.totalTokens, it.session.costUsd) }
    val columns = rankColumns(rows, display)
    val reviews = group.children.count { it.session.isBackgroundReview }
    val heading = when (reviews) {
        0 -> R.string.usage_subagents
        group.children.size -> R.string.usage_reviews
        else -> R.string.usage_subagents_and_reviews
    }
    item(key = "subagents-heading") { SectionHeading(stringResource(heading)) }
    item(key = "subagents-self") {
        Hairline(Modifier.padding(horizontal = PageMargin))
        RankingRow(rows.first(), 0, columns, tool = false, name = stringResource(R.string.usage_this_session))
    }
    items(group.children.size, key = { "subagents-${group.children[it].key}" }) { index ->
        val child = group.children[index]
        val alone = SessionGroup(child.key, child.session, emptyList())
        Hairline(Modifier.padding(horizontal = PageMargin))
        SessionRow(sessionName(child.session), sessionCaption(alone, now), index + 1, columns) { onOpen(child.key) }
    }
    item(key = "subagents-end") { Hairline(Modifier.padding(horizontal = PageMargin)) }
}
