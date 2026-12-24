package tokenmonitor.mobile.ui.usage

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.res.stringResource
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.model.ProjectSummary
import tokenmonitor.mobile.core.prefs.RankMetric
import tokenmonitor.mobile.core.summary.Projects
import tokenmonitor.mobile.core.summary.Sessions
import tokenmonitor.mobile.ui.common.Panel
import tokenmonitor.mobile.ui.common.QuietLine
import tokenmonitor.mobile.ui.common.SectionHeading
import tokenmonitor.mobile.ui.overview.PeriodHeading
import tokenmonitor.mobile.ui.overview.RankingEmpty

/**
 * One project's part of a period: its tokens, cost and share, the tools that worked in it and the models it used
 * (in tokens, as the hub sends them), then its sessions. Tool and model rows open nothing: their own details show
 * the whole period, not this project. A project the period does not list shows only the sentence that says so.
 */
internal fun LazyListScope.projectDetail(page: DetailPage) {
    val target = page.target
    val summary = page.summary
    val project = summary?.projects?.get(target.name)
    item(key = "heading") { PeriodHeading(stringResource(R.string.usage_tokens), target.period, page.onPeriod) }
    when {
        summary?.projects == null -> item(key = "absent") {
            QuietLine(stringResource(R.string.usage_period_projects_unknown))
        }

        project == null -> item(key = "absent") { RankingEmpty() }

        else -> {
            item(key = "totals") {
                Panel {
                    val share = periodShare(project.tokens, summary.totalTokens)
                    Totals(project.tokens, project.costUsd, share, page.display)
                }
            }
            projectParts(page, project)
        }
    }
}

/** The project's tools and models, which the hub counts in tokens only, then its sessions. */
private fun LazyListScope.projectParts(page: DetailPage, project: ProjectSummary) {
    val target = page.target
    val display = page.display
    val sessions = Sessions.groups(page.summary)?.let { Sessions.inProject(it, target.name) }
    if (Projects.incomplete(page.snapshot, target.period)) {
        item(key = "incomplete") { QuietLine(stringResource(R.string.usage_projects_incomplete)) }
    }
    rankingList(
        RankingList(
            key = "tools",
            title = R.string.overview_tools,
            tool = true,
            unknown = R.string.usage_project_tools_unknown,
            costs = false,
        ),
        Projects.tools(project, RankMetric.Tokens)?.let { visible(it, display) },
        display,
    )
    rankingList(
        RankingList(
            key = "models",
            title = R.string.overview_models,
            tool = false,
            unknown = R.string.usage_project_models_unknown,
            costs = false,
        ),
        Projects.models(project, RankMetric.Tokens)?.let { visible(it, display) },
        display,
    )
    item(key = "sessions-heading") { SectionHeading(stringResource(R.string.usage_view_sessions)) }
    sessionList(
        SessionList(
            key = "sessions",
            period = target.period,
            groups = sessions,
            incomplete = Projects.sessionsIncomplete(page.snapshot, target.period),
            inProject = true,
        ),
        display,
        page.now,
    ) { page.onOpen(UsageTarget(UsageTarget.Kind.Session, it, target.period)) }
}
