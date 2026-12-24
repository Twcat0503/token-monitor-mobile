package tokenmonitor.mobile.core.summary

import tokenmonitor.mobile.core.model.SessionSummary
import tokenmonitor.mobile.core.model.StatsSnapshot
import tokenmonitor.mobile.core.parse.HubParser
import tokenmonitor.mobile.core.parse.ParseResult
import tokenmonitor.mobile.core.prefs.RankMetric
import tokenmonitor.mobile.core.prefs.RankPeriod
import tokenmonitor.mobile.core.sample.SampleSnapshot
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ProjectsAndSessionsTest {
    private val stats = assertIs<ParseResult.Success<StatsSnapshot>>(
        HubParser.parseStats(assertNotNull(javaClass.getResource("/fixtures/stats-full.json")).readText()),
    ).value
    private val today = assertNotNull(stats.periods.today)

    @Test
    fun `sessions list most recently used first, with subagents folded under the session that started them`() {
        val groups = assertNotNull(Sessions.groups(today))

        assertEquals(listOf("claude:session-1", "codex:session-9", "claude:session-3"), groups.map { it.key })
        val first = groups.first()
        assertEquals(listOf("claude:session-2"), first.children.map { it.key })
        assertEquals(90_000L, first.totalTokens)
        assertEquals(0.9, first.costUsd!!, 1e-9)
        assertEquals(first.children.single().session.lastUsedAt, first.lastUsedAt, "a later subagent lifts its parent")
        assertTrue(groups[1].children.isEmpty(), "a session whose parent is absent stays on its own")
        assertNull(Sessions.groups(stats.periods.month), "no sessions sent is unknown, not empty")
    }

    @Test
    fun `sessions are found by any word of a member's title, project, tool or model`() {
        val groups = assertNotNull(Sessions.groups(today))
        fun found(query: String, tool: String? = null) =
            Sessions.listed(groups, SessionFilter(query, tool), SessionSort.Recent).map { it.key }

        assertEquals(groups.map { it.key }, found(" "))
        assertEquals(listOf("claude:session-1"), found("PARSER fix"))
        assertEquals(listOf("claude:session-1"), found("call sites"), "a subagent's title finds its parent")
        assertEquals(listOf("codex:session-9"), found("website"))
        assertEquals(listOf("codex:session-9"), found("model-b"))
        assertEquals(emptyList(), found("session-3"), "no screen shows the id")
        assertEquals(emptyList(), found("parser website"), "every word must be there")
        assertEquals(listOf("claude:session-1"), found("parser", tool = "claude"))
        assertEquals(emptyList(), found("parser", tool = "codex"))
    }

    @Test
    fun `sessions sort by tokens or cost with unknown figures last`() {
        val sessions = mapOf(
            "claude:a" to session("claude", cost = null),
            "claude:b" to session("claude", cost = 0.2),
            "codex:c" to session("codex", cost = 0.4),
        )
        val groups = assertNotNull(Sessions.groups(today.copy(sessions = sessions)))
        val byCost = Sessions.listed(groups, SessionFilter(), SessionSort.Cost)

        assertEquals(listOf("codex:c", "claude:b", "claude:a"), byCost.map { it.key })
        assertEquals(listOf("claude", "codex"), Sessions.tools(groups))
        val first = Sessions.listed(Sessions.groups(today)!!, SessionFilter(), SessionSort.Tokens).first()
        assertEquals("claude:session-1", first.key)
    }

    @Test
    fun `a folded session opens on its own, a top-level one with its group`() {
        assertEquals(1, Sessions.find(today, "claude:session-1")?.children?.size)
        assertEquals(0, Sessions.find(today, "claude:session-2")?.children?.size)
        assertNull(Sessions.find(today, "claude:session-404"))
    }

    @Test
    fun `parents are followed in their own client's id space and cycles fold nothing`() {
        val sessions = mapOf(
            "claude:a" to session("claude", parent = "b"),
            "claude:b" to session("claude", parent = "a"),
            "codex:c" to session("codex", parent = "x", parentClient = "claude"),
            "claude:x" to session("claude"),
        )
        val groups = assertNotNull(Sessions.groups(today.copy(sessions = sessions)))

        assertEquals(listOf("codex:c"), groups.single { it.key == "claude:x" }.children.map { it.key })
        assertTrue(groups.filter { it.key == "claude:a" || it.key == "claude:b" }.all { it.children.isEmpty() })
        assertEquals(3, groups.size)
    }

    @Test
    fun `a group's figure is unknown when any member lacks it`() {
        val sessions = mapOf(
            "claude:p" to session("claude", cost = 0.5),
            "claude:q" to session("claude", parent = "p", cost = null),
        )
        val group = assertNotNull(Sessions.groups(today.copy(sessions = sessions))).single()

        assertEquals(2_000L, group.totalTokens)
        assertNull(group.costUsd)
    }

    @Test
    fun `a session's composition uses the uncached input it sends`() {
        val group = assertNotNull(Sessions.find(today, "claude:session-1"))

        assertEquals(TokenComposition(90_000, 72_000, 1_000, 13_000, 4_000, 0), group.composition)
        val model = assertNotNull(group.models(RankMetric.Tokens)).single()
        assertEquals("model-a" to 90_000L, model.name to model.tokens)
        assertEquals(0.9, model.costUsd!!, 1e-9)
        assertNull(Sessions.find(today, "claude:session-3")?.models(RankMetric.Tokens), "no model split is unknown")
    }

    @Test
    fun `sessions belong to the project their label canonicalizes to`() {
        val groups = assertNotNull(Sessions.groups(today))

        assertEquals("demo-app", Sessions.canonicalProjectKey("  Demo-App "))
        assertEquals("café", Sessions.canonicalProjectKey("CAFÉ"))
        assertEquals(listOf("claude:session-1"), Sessions.inProject(groups, "demo-app").map { it.key })
        assertNull(Sessions.projectKey(today.sessions!!.getValue("claude:session-3")), "a blank label is no project")
    }

    @Test
    fun `projects end with what the period leaves outside every project`() {
        val rows = assertNotNull(Projects.rows(today, RankMetric.Tokens))

        assertEquals(
            listOf(
                RankRow("demo-app", 90_000, 0.9),
                RankRow("website", 25_000, 0.25),
                RankRow("", 10_000, 0.1, unattributed = true),
            ),
            rows,
        )
        assertNull(Projects.rows(stats.periods.month, RankMetric.Tokens))
    }

    @Test
    fun `a project's models end with its tokens outside the model map`() {
        val website = today.projects!!.getValue("website")

        assertEquals(
            listOf(RankRow("model-b", 20_000, null), RankRow("", 5_000, null, unattributed = true)),
            Projects.models(website, RankMetric.Tokens),
        )
        assertEquals(listOf(RankRow("codex", 25_000, null)), Projects.tools(website, RankMetric.Tokens))
        assertNull(Projects.models(stats.periods.allTime!!.projects!!.getValue("demo-app"), RankMetric.Tokens))
    }

    @Test
    fun `incomplete breakdowns follow the hub's flags for each period`() {
        assertTrue(Projects.incomplete(stats, RankPeriod.AllTime))
        assertTrue(Projects.incomplete(stats, RankPeriod.Month))
        assertFalse(Projects.incomplete(stats, RankPeriod.Today))
        assertTrue(Projects.sessionsIncomplete(stats, RankPeriod.Month))
        assertFalse(Projects.sessionsIncomplete(stats, RankPeriod.Today))
        assertFalse(Projects.incomplete(stats.copy(breakdowns = null), RankPeriod.AllTime))
    }

    @Test
    fun `sample sessions and projects add up to their period, as a hub's do`() {
        val sample = SampleSnapshot.create(Instant.parse("2026-12-07T12:00:00Z")).periods
        for (period in listOf(sample.today, sample.month)) {
            val summary = assertNotNull(period)
            val groups = assertNotNull(Sessions.groups(summary))
            assertEquals(summary.totalTokens, groups.sumOf { it.totalTokens ?: 0 })
            assertEquals(summary.costUsd!!, groups.sumOf { it.costUsd ?: 0.0 }, 1e-6)
            val unsplit = summary.clients.orEmpty().mapValues { (tool, tokens) ->
                tokens - summary.clientModels?.get(tool).orEmpty().values.sum()
            }
            assertTrue(unsplit.containsValue(0L))
            for (session in assertNotNull(summary.sessions).values.filter { unsplit[it.client] == 0L }) {
                assertEquals(session.totalTokens, session.models.orEmpty().values.sum())
            }
            assertTrue(groups.any { group -> group.children.any { it.session.isBackgroundReview } })
            assertTrue(
                groups.any { it.session.title == null } && groups.any { Sessions.projectKey(it.session) == null },
            )
            assertTrue(assertNotNull(Projects.rows(summary, RankMetric.Tokens)).last().unattributed)
        }
        assertNull(sample.allTime?.sessions)
        val named = Projects.rows(sample.allTime, RankMetric.Tokens)?.filterNot { it.unattributed }?.map { it.name }
        assertEquals(setOf("demo-app", "website", "notes"), named?.toSet())
    }

    private fun session(client: String, parent: String? = null, parentClient: String? = null, cost: Double? = 0.1) =
        SessionSummary(
            client = client,
            title = null,
            projectLabel = null,
            totalTokens = 1_000,
            costUsd = cost,
            inputTokens = null,
            outputTokens = null,
            cacheReadTokens = null,
            cacheWriteTokens = null,
            messageCount = null,
            startedAt = null,
            lastUsedAt = null,
            contextTokens = null,
            contextWindow = null,
            models = null,
            modelCosts = null,
            latestModel = null,
            parentSessionId = parent,
            parentClient = parentClient,
            sessionKind = null,
        )
}
