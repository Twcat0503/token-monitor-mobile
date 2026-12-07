package tokenmonitor.mobile.ui.usage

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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.model.PeriodSummary
import tokenmonitor.mobile.core.model.SessionSummary
import tokenmonitor.mobile.core.prefs.RankPeriod
import tokenmonitor.mobile.core.summary.Projects
import tokenmonitor.mobile.core.summary.RankRow
import tokenmonitor.mobile.core.summary.SessionGroup
import tokenmonitor.mobile.core.summary.Sessions
import tokenmonitor.mobile.data.DisplaySettings
import tokenmonitor.mobile.ui.common.Caption
import tokenmonitor.mobile.ui.common.CaptionLine
import tokenmonitor.mobile.ui.common.Hairline
import tokenmonitor.mobile.ui.common.PageMargin
import tokenmonitor.mobile.ui.common.clockText
import tokenmonitor.mobile.ui.common.providerName
import tokenmonitor.mobile.ui.overview.RankColumns
import tokenmonitor.mobile.ui.overview.RankFigures
import tokenmonitor.mobile.ui.overview.RankingEmpty
import tokenmonitor.mobile.ui.overview.RankingHeading
import tokenmonitor.mobile.ui.overview.rankColumns
import java.time.Instant

/** The period's projects, then what sits outside every project as "No project"; each project opens its detail. */
internal fun LazyListScope.projectsPage(page: UsagePage) {
    val summary = page.summary
    item(key = "heading") {
        RankingHeading(stringResource(R.string.usage_view_projects), page.period, page.actions.onPeriod)
    }
    val rows = Projects.rows(summary, page.display.overview.metric)
    if (rows != null && Projects.incomplete(page.snapshot, page.period)) {
        item(key = "incomplete") { Note(stringResource(R.string.usage_projects_incomplete)) }
    }
    rankingList(
        RankingList(
            key = "projects",
            title = null,
            tool = false,
            unknown = R.string.usage_period_projects_unknown,
            remainder = R.string.usage_no_project,
            label = { key -> projectLabel(summary, key) },
        ),
        rows,
        page.display,
    ) { page.open(UsageTarget.Kind.Project, it) }
}

/** The period's sessions, most recently used first, each with what it started folded in. */
internal fun LazyListScope.sessionsPage(page: UsagePage) {
    item(key = "heading") {
        RankingHeading(stringResource(R.string.usage_view_sessions), page.period, page.actions.onPeriod)
    }
    sessionList(
        SessionList(
            key = "sessions",
            period = page.period,
            groups = Sessions.groups(page.summary),
            incomplete = Projects.sessionsIncomplete(page.snapshot, page.period),
        ),
        page.display,
        page.now,
    ) { page.open(UsageTarget.Kind.Session, it) }
}

/**
 * Sessions to list: [groups] is null when the hub sent none for [period], which it never does for all time, and
 * [incomplete] when a device left some out to fit its upload. A project's own list leaves the project out of the
 * captions.
 */
internal class SessionList(
    val key: String,
    val period: RankPeriod,
    val groups: List<SessionGroup>?,
    val incomplete: Boolean,
    val inProject: Boolean = false,
)

/** [list] as rows, or a sentence saying why there are none to show. */
internal fun LazyListScope.sessionList(
    list: SessionList,
    display: DisplaySettings,
    now: Instant,
    onOpen: (String) -> Unit,
) {
    val key = list.key
    val groups = list.groups
    when {
        list.period == RankPeriod.AllTime -> item(key = "$key-all-time") {
            Note(stringResource(R.string.usage_sessions_all_time))
        }

        groups == null -> item(key = "$key-unknown") { Note(stringResource(R.string.usage_period_sessions_unknown)) }

        else -> {
            if (list.incomplete) {
                item(key = "$key-incomplete") { Note(stringResource(R.string.usage_sessions_incomplete)) }
            }
            if (groups.isEmpty()) {
                item(key = "$key-empty") { RankingEmpty() }
            } else {
                val columns = rankColumns(groups.map { RankRow(it.key, it.totalTokens, it.costUsd) }, display)
                items(groups.size, key = { "$key-${groups[it].key}" }) { index ->
                    val group = groups[index]
                    Hairline(Modifier.padding(horizontal = PageMargin))
                    val caption = sessionCaption(group, now, project = !list.inProject)
                    SessionRow(sessionName(group.session), caption, index, columns) {
                        onOpen(group.key)
                    }
                }
                item(key = "$key-end") { Hairline(Modifier.padding(horizontal = PageMargin)) }
            }
        }
    }
}

/**
 * A session as a ranking row with a second, muted line: its name (two lines at most) over [caption], and its
 * figures in the ranking's columns on the name's first baseline.
 */
@Composable
internal fun SessionRow(name: String, caption: List<String>, index: Int, columns: RankColumns, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClickLabel = stringResource(R.string.action_open_detail), onClick = onClick)
            .padding(horizontal = PageMargin, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(
            Modifier
                .weight(1f)
                .alignByBaseline(),
        ) {
            Text(name, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (caption.isNotEmpty()) CaptionLine(caption)
        }
        RankFigures(columns, index, Modifier.alignByBaseline())
    }
}

/** The conversation's title; without one, its project and tool, as upstream names an untitled session. */
@Composable
internal fun sessionName(session: SessionSummary): String = session.title?.value?.trim()?.ifEmpty { null }
    ?: listOfNotNull(projectLabelOf(session), providerName(session.client)).joinToString(Caption.SEPARATOR)

/**
 * What a session row says under its name: the tool and, unless the list is the [project]'s own, the project when
 * the title does not already say them, a review's kind, when the group last ran and how many subagents and reviews
 * it started.
 */
@Composable
internal fun sessionCaption(group: SessionGroup, now: Instant, project: Boolean = true): List<String> {
    val session = group.session
    val titled = !session.title?.value.isNullOrBlank()
    val reviews = group.children.count { it.session.isBackgroundReview }
    val subagents = group.children.size - reviews
    return buildList {
        if (titled) {
            add(providerName(session.client))
            if (project) projectLabelOf(session)?.let(::add)
        }
        if (session.isBackgroundReview) add(stringResource(R.string.usage_background_review))
        group.lastUsedAt?.let { add(clockText(it, now)) }
        if (subagents > 0) add(pluralStringResource(R.plurals.usage_subagent_count, subagents, subagents))
        if (reviews > 0) add(pluralStringResource(R.plurals.usage_review_count, reviews, reviews))
    }
}

/** The label the session's workspace goes by, or null outside every project. */
internal fun projectLabelOf(session: SessionSummary): String? = session.projectLabel?.value?.trim()?.ifEmpty { null }

/** A project's label as the hub sent it, or its key when the rollup has none. */
internal fun projectLabel(summary: PeriodSummary?, key: String): String =
    summary?.projects?.get(key)?.label?.value?.trim()?.ifEmpty { null } ?: key
