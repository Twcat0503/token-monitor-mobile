package tokenmonitor.mobile.core.summary

import tokenmonitor.mobile.core.model.PeriodSummary
import tokenmonitor.mobile.core.model.ProjectSummary
import tokenmonitor.mobile.core.model.StatsSnapshot
import tokenmonitor.mobile.core.prefs.RankMetric
import tokenmonitor.mobile.core.prefs.RankPeriod

/** Workspace rollups of a period (docs/research/hub-api.md, "Projects and sessions"). */
object Projects {
    /**
     * The period's projects ranked by [metric], named by their key, then what the period's total leaves outside
     * every project as one unattributed row. Null when the hub sent no project rollup.
     */
    fun rows(summary: PeriodSummary?, metric: RankMetric): List<RankRow>? {
        val projects = summary?.projects ?: return null
        val named = Rankings.ranked(
            projects.map { (key, project) -> RankRow(key, project.tokens, project.costUsd) },
            metric,
        )
        return named + listOfNotNull(Attribution.remainder(named, summary.totalTokens, summary.costUsd))
    }

    /** The tools that worked in [project]; the hub sends their tokens only. */
    fun tools(project: ProjectSummary, metric: RankMetric): List<RankRow>? =
        Attribution.breakdown(project.clients, null, project.tokens, null, metric)

    /** The models [project] used, ending with its tokens outside the model map; null for older rollups. */
    fun models(project: ProjectSummary, metric: RankMetric): List<RankRow>? =
        Attribution.breakdown(project.models, null, project.tokens, null, metric)

    /** Whether the hub says a device left its part out of the period's project breakdown. */
    fun incomplete(snapshot: StatsSnapshot, period: RankPeriod): Boolean {
        val breakdowns = snapshot.breakdowns ?: return false
        return when (period) {
            RankPeriod.AllTime -> breakdowns.projectsIncomplete == true
            else -> (breakdowns.periodProjectsOmitted?.get(hubKey(period)) ?: 0) > 0
        }
    }

    /** Whether a device left session rows out of the period to fit its upload; the totals stay complete. */
    fun sessionsIncomplete(snapshot: StatsSnapshot, period: RankPeriod): Boolean =
        (snapshot.breakdowns?.sessionDetailsOmitted?.get(hubKey(period)) ?: 0) > 0

    private fun hubKey(period: RankPeriod): String = when (period) {
        RankPeriod.Today -> "today"
        RankPeriod.Month -> "month"
        RankPeriod.AllTime -> "allTime"
    }
}
