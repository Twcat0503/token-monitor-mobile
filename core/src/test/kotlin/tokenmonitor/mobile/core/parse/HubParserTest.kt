package tokenmonitor.mobile.core.parse

import tokenmonitor.mobile.core.model.HubBuild
import tokenmonitor.mobile.core.model.HubHealth
import tokenmonitor.mobile.core.model.Identity
import tokenmonitor.mobile.core.model.StatsSnapshot
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HubParserTest {
    @Test
    fun `current health response is fully read`() {
        val health = health(fixture("health-current.json"))

        assertEquals(true, health.ok)
        assertEquals("node-hub", health.runtime)
        assertEquals("standalone", health.deployment)
        assertEquals(
            HubBuild.Known(schemaVersion = 1, coreRevision = 154, runtime = "node-hub", runtimeRevision = 19),
            health.build,
        )
        assertEquals(2, health.deviceCount)
        assertEquals(true, health.secretRequired)
        assertEquals(Instant.parse("2026-01-15T08:00:00Z"), health.now)
    }

    @Test
    fun `health without hubBuild is a legacy hub`() {
        assertEquals(HubBuild.Legacy, health("""{"ok":true,"version":1}""").build)
    }

    @Test
    fun `present but malformed hubBuild is unrecognized, not legacy`() {
        assertEquals(HubBuild.Unrecognized, health("""{"hubBuild":"node-hub"}""").build)
        assertEquals(HubBuild.Unrecognized, health("""{"hubBuild":{"schemaVersion":1}}""").build)
        assertEquals(HubBuild.Unrecognized, health("""{"hubBuild":{"schemaVersion":"1","coreRevision":154}}""").build)
    }

    @Test
    fun `bodies that are not a JSON object are malformed`() {
        assertIs<ParseResult.Malformed>(HubParser.parseStats("<html>502 Bad Gateway</html>"))
        assertIs<ParseResult.Malformed>(HubParser.parseStats("[1,2,3]"))
        assertIs<ParseResult.Malformed>(HubParser.parseHealth(""))
    }

    @Test
    fun `full stats fixture is read`() {
        val stats = stats(fixture("stats-full.json"))

        assertEquals(Instant.parse("2026-01-15T08:00:00Z"), stats.updatedAt)
        assertEquals(600_000, stats.staleAfterMs)

        val today = assertNotNull(stats.periods.today)
        assertEquals(125_000, today.totalTokens)
        assertEquals(1.25, today.costUsd)
        assertEquals(mapOf("claude" to 100_000L, "codex" to 25_000L), today.clients)
        assertEquals(mapOf("model-a" to 1.0, "model-b" to 0.25), today.modelCosts)
        assertEquals(0, today.unclassifiedTokens)
        assertEquals(true, today.tokenComponentsExact)
        assertEquals(mapOf("claude" to 2_000L), today.clientComponents?.cacheWrite)
        assertEquals(emptyMap(), today.clientComponents?.unclassified)
        assertEquals(mapOf("model-b" to 5_000L), today.modelComponents?.unclassified)
        assertEquals(
            mapOf("claude" to mapOf("model-a" to 90_000L), "codex" to mapOf("model-b" to 25_000L)),
            today.clientModels,
        )
        assertEquals(mapOf("model-a" to 0.9), today.clientModelCosts?.get("claude"))
        assertEquals(30.5, stats.periods.month?.costUsd)
        assertNull(stats.periods.month?.clientComponents)
        assertNull(stats.periods.month?.tokenComponentsExact)
        assertEquals(90_000_000, stats.periods.allTime?.totalTokens)

        val providers = assertNotNull(stats.limits?.providers)
        assertEquals(2, providers.size)
        val claude = providers[0]
        assertEquals("Max", claude.planLabel)
        assertEquals("user@example.com", claude.accountEmail?.value)
        assertEquals("user", claude.accountName?.value)
        assertEquals("Max", claude.accountLabel?.value)
        assertFalse(claude.toString().contains("user@example.com"))
        assertFalse(claude.isNotConfigured)
        assertTrue(providers[1].isNotConfigured)
        assertNull(providers[1].windows)

        val windows = assertNotNull(claude.windows)
        assertEquals(42.0, windows[0].usedPercent)
        assertEquals(300, windows[0].windowMinutes)
        assertNull(windows[0].boundaryKind)
        assertEquals(20.5, windows[1].usedPercent)
        assertEquals("credits", windows[2].metric)
        assertEquals(12.5, windows[2].remaining)
        assertEquals(false, windows[2].showMeter)
        assertEquals("expiry", windows[2].boundaryKind)
        assertNull(windows[2].usedPercent)

        val devices = assertNotNull(stats.devices)
        assertEquals(false, devices[0].stale)
        assertEquals(100_000, devices[0].periods?.today?.totalTokens)
        assertEquals(true, devices[1].stale)
        assertNull(devices[1].periods)
    }

    @Test
    fun `absent fields stay absent instead of becoming zero`() {
        val empty = stats("{}")
        assertNull(empty.updatedAt)
        assertNull(empty.staleAfterMs)
        assertNull(empty.periods.today)
        assertNull(empty.limits)
        assertNull(empty.devices)

        val today = assertNotNull(stats("""{"periods":{"today":{"clients":{}}}}""").periods.today)
        assertNull(today.totalTokens)
        assertNull(today.costUsd)
        assertNull(today.models)
        assertEquals(emptyMap(), today.clients)
    }

    @Test
    fun `a field of the wrong type reads as null without losing its neighbours`() {
        val body = """
            {
              "staleAfterMs": "600000",
              "periods": { "today": { "totalTokens": "125000", "costUsd": 1.25, "clients": { "claude": 10, "codex": "x", "cline": null } } },
              "limits": { "providers": { "provider": "claude" } },
              "devices": [ "device-a", { "deviceId": 42, "stale": "false", "ageMs": 5 } ]
            }
        """.trimIndent()
        val stats = stats(body)

        assertNull(stats.staleAfterMs)
        val today = assertNotNull(stats.periods.today)
        assertNull(today.totalTokens)
        assertEquals(1.25, today.costUsd)
        assertEquals(mapOf("claude" to 10L), today.clients)
        assertNull(stats.limits?.providers)

        val device = assertNotNull(stats.devices).single()
        assertNull(device.deviceId)
        assertNull(device.stale)
        assertEquals(5, device.ageMs)
    }

    @Test
    fun `counts accept whole decimals but reject fractions and non-finite values`() {
        val today = assertNotNull(
            stats(
                """{"periods":{"today":{"totalTokens":1234.0,"outputTokens":1.5,"cacheReadTokens":1e400}}}""",
            ).periods.today,
        )
        assertEquals(1234, today.totalTokens)
        assertNull(today.outputTokens)
        assertNull(today.cacheReadTokens)
    }

    @Test
    fun `unparseable timestamps read as null`() {
        assertNull(stats("""{"updatedAt":"yesterday"}""").updatedAt)
    }

    @Test
    fun `error code is read from error bodies`() {
        assertEquals("unauthorized", HubParser.parseErrorCode("""{"error":"unauthorized"}"""))
        assertNull(HubParser.parseErrorCode("Unauthorized"))
        assertNull(HubParser.parseErrorCode("""{"error":401}"""))
    }

    @Test
    fun `projects, sessions and their completeness flags are read`() {
        val stats = stats(fixture("stats-full.json"))
        val today = assertNotNull(stats.periods.today)

        val projects = assertNotNull(today.projects)
        assertEquals(setOf("demo-app", "website"), projects.keys, "a project that is not an object is skipped")
        assertEquals(Identity("Demo-App"), projects.getValue("demo-app").label)
        assertEquals(mapOf("model-b" to 20_000L), projects.getValue("website").models)

        val sessions = assertNotNull(today.sessions)
        assertEquals(4, sessions.size, "a session that is not an object is skipped")
        val first = sessions.getValue("claude:session-1")
        assertEquals(Identity("Fix the parser test"), first.title)
        assertEquals(200_000L, first.contextWindow)
        assertEquals(Instant.parse("2026-01-15T07:40:00Z"), first.lastUsedAt)
        assertEquals("session-1", sessions.getValue("claude:session-2").parentSessionId)
        val review = sessions.getValue("codex:session-9")
        assertEquals("codex", review.client, "the key's client stands in for a missing one")
        assertTrue(review.isBackgroundReview)
        assertNull(sessions.getValue("claude:session-3").title)
        assertNull(stats.periods.month?.sessions)

        val breakdowns = assertNotNull(stats.breakdowns)
        assertEquals(true, breakdowns.projectsIncomplete)
        assertEquals(mapOf("month" to 2L), breakdowns.periodProjectsOmitted)
        assertEquals(3L, breakdowns.sessionDetailsOmitted?.get("month"))
    }

    @Test
    fun `balances, binding keys and the subscription version are read`() {
        val stats = stats(fixture("stats-full.json"))
        val claude = assertNotNull(stats.limits?.providers).first()
        val balance = assertNotNull(claude.balance)

        assertEquals("", stats.subscriptionsUpdatedAt, "never written is an empty string, not absent")
        assertEquals(12.5, balance.amount)
        assertEquals("USD", balance.currency)
        assertEquals(3.25, balance.monthSpend)
        assertNull(balance.allTimeSpend, "a number sent as a string is not read")
        assertNull(balance.todaySpend)
        assertEquals(2, balance.grants?.size, "an entry that is not an object is skipped")
        assertEquals(Instant.parse("2026-02-01T00:00:00Z"), balance.grants?.first()?.expiresAt)
        assertNull(balance.grants?.last()?.expiresAt)
        assertEquals("sha256:" + "0".repeat(63) + "1", claude.webAccountKey?.value)
        assertEquals(listOf("sha256:" + "0".repeat(63) + "2"), claude.accountKeyAliases?.map { it.value })
        assertNull(stats.limits?.providers?.last()?.balance)
    }

    @Test
    fun `identity values never appear in string representations`() {
        val device = assertNotNull(stats(fixture("stats-full.json")).devices).first()

        assertEquals(Identity("device-a"), device.label)
        assertFalse("device-a" in device.toString())
        assertFalse("sha256:" in stats(fixture("stats-full.json")).limits.toString())
        val today = stats(fixture("stats-full.json")).periods.today.toString()
        assertFalse(
            "Fix the parser test" in today || "demo-app" in today,
            "titles and project labels are identity-bearing",
        )
    }

    private fun health(body: String): HubHealth = assertIs<ParseResult.Success<HubHealth>>(
        HubParser.parseHealth(body),
    ).value

    private fun stats(body: String): StatsSnapshot = assertIs<ParseResult.Success<StatsSnapshot>>(
        HubParser.parseStats(body),
    ).value

    private fun fixture(name: String): String = assertNotNull(javaClass.getResource("/fixtures/$name"), name).readText()
}
