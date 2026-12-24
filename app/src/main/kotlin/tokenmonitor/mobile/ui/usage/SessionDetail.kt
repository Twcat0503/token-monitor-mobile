package tokenmonitor.mobile.ui.usage

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.unit.dp
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.model.SessionSummary
import tokenmonitor.mobile.core.prefs.RankPeriod
import tokenmonitor.mobile.core.summary.RankRow
import tokenmonitor.mobile.core.summary.SessionGroup
import tokenmonitor.mobile.core.summary.Sessions
import tokenmonitor.mobile.data.DisplaySettings
import tokenmonitor.mobile.ui.common.Caption
import tokenmonitor.mobile.ui.common.Fact
import tokenmonitor.mobile.ui.common.FactGroup
import tokenmonitor.mobile.ui.common.HeadingGap
import tokenmonitor.mobile.ui.common.QuietLine
import tokenmonitor.mobile.ui.common.SectionGap
import tokenmonitor.mobile.ui.common.SectionHeading
import tokenmonitor.mobile.ui.common.TextEdge
import tokenmonitor.mobile.ui.common.clockText
import tokenmonitor.mobile.ui.common.providerName
import tokenmonitor.mobile.ui.common.tokensText
import tokenmonitor.mobile.ui.overview.GroupPlace
import tokenmonitor.mobile.ui.overview.RankingRow
import tokenmonitor.mobile.ui.overview.periodLabel
import tokenmonitor.mobile.ui.overview.rankColumns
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
        item(key = "gone") { QuietLine(stringResource(R.string.usage_session_gone)) }
        return
    }
    item(key = "name") { SessionName(group.session) }
    item(key = "heading") { FixedPeriodHeading(target.period) }
    tokenGroup(
        TokenGroup(
            group.totalTokens,
            group.costUsd,
            group.composition,
            share = periodShare(group.totalTokens, summary?.totalTokens),
        ),
        display,
    )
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
            .padding(start = TextEdge, end = TextEdge, top = 12.dp),
    ) {
        Text(
            sessionName(session),
            style = MaterialTheme.typography.headlineSmall,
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
private fun FixedPeriodHeading(period: RankPeriod) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = TextEdge, end = TextEdge, top = SectionGap, bottom = HeadingGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.usage_tokens),
            style = MaterialTheme.typography.titleMedium,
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
    FactGroup(facts)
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
        val name = stringResource(R.string.usage_this_session)
        RankingRow(rows.first(), GroupPlace(0, rows.size), columns, tool = false, name = name)
    }
    items(group.children.size, key = { "subagents-${group.children[it].key}" }) { index ->
        val child = group.children[index]
        val alone = SessionGroup(child.key, child.session, emptyList())
        val place = GroupPlace(index + 1, rows.size)
        SessionRow(sessionName(child.session), sessionCaption(alone, now), place, columns) { onOpen(child.key) }
    }
}
