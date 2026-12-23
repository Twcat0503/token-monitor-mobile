package tokenmonitor.mobile.core.stream

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import tokenmonitor.mobile.core.stream.StatsBaseline.Receipt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class StatsBaselineTest {
    private val baseline = StatsBaseline()

    @Test
    fun `deltas follow a revisioned snapshot one by one`() {
        assertHolds("""{"a":1}""", baseline.receive("snapshot", """{"stats":{"a":1},"revision":7}"""))
        assertHolds("""{"a":2}""", baseline.receive("delta", delta(7, 8, "/a", "2")))
        assertHolds("""{"a":3}""", baseline.receive("delta", delta(8, 9, "/a", "3")))
    }

    @Test
    fun `gaps, repeats, old updates and skipped revisions are out of sequence`() {
        listOf(
            delta(8, 9, "/a", "2"),
            delta(6, 7, "/a", "2"),
            delta(7, 9, "/a", "2"),
            delta(7, 7, "/a", "2"),
            """{"revision":8,"patch":[]}""",
            """{"baseRevision":7,"patch":[]}""",
            """{"baseRevision":"7","revision":"8","patch":[]}""",
        ).forEach { event ->
            val fresh = StatsBaseline()
            fresh.receive("snapshot", """{"stats":{"a":1},"revision":7}""")
            assertRefused(StreamFault.OutOfSequence, fresh.receive("delta", event), event)
        }
    }

    @Test
    fun `an update before any snapshot is out of sequence`() {
        assertRefused(StreamFault.OutOfSequence, baseline.receive("delta", delta(0, 1, "/a", "1")))
        assertRefused(StreamFault.OutOfSequence, baseline.receive("freshness", freshness(0, 1, "{}")))
    }

    @Test
    fun `an unrevisioned snapshot is shown but only a complete event starts the chain`() {
        assertHolds("""{"a":1}""", baseline.receive("snapshot", """{"stats":{"a":1}}"""))
        assertHolds("""{"a":2}""", baseline.receive("stats", """{"stats":{"a":2},"revision":4}"""))
        assertHolds("""{"a":3}""", baseline.receive("delta", delta(4, 5, "/a", "3")))

        baseline.receive("stats", """{"stats":{"a":4}}""")
        assertRefused(StreamFault.OutOfSequence, baseline.receive("delta", delta(5, 6, "/a", "5")))
    }

    @Test
    fun `a complete event may jump to any revision`() {
        baseline.receive("snapshot", """{"stats":{"a":1},"revision":7}""")

        assertHolds("""{"b":1}""", baseline.receive("stats", """{"stats":{"b":1},"revision":40}"""))
        assertHolds("""{"b":2}""", baseline.receive("delta", delta(40, 41, "/b", "2")))
    }

    @Test
    fun `a bad patch is refused as a whole and drops the baseline`() {
        baseline.receive("snapshot", """{"stats":{"a":1},"revision":7}""")
        val patch = """{"baseRevision":7,"revision":8,"patch":[
            {"op":"replace","path":"/a","value":2},{"op":"remove","path":"/missing"}]}"""

        assertRefused(StreamFault.BadPatch, baseline.receive("delta", patch))
        assertRefused(StreamFault.OutOfSequence, baseline.receive("delta", delta(7, 8, "/a", "3")))
        assertHolds("""{"a":4}""", baseline.receive("snapshot", """{"stats":{"a":4},"revision":9}"""))
    }

    @Test
    fun `a patch that leaves no object is refused`() {
        baseline.receive("snapshot", """{"stats":{"a":1},"revision":7}""")

        assertRefused(StreamFault.BadPatch, baseline.receive("delta", delta(7, 8, "", "[]")))
    }

    @Test
    fun `events that cannot be read are malformed`() {
        listOf("{", "[]", "{}", """{"stats":[]}""", "").forEach { data ->
            assertRefused(StreamFault.Malformed, baseline.receive("snapshot", data), data)
            assertRefused(StreamFault.Malformed, baseline.receive("stats", data), data)
        }
        baseline.receive("snapshot", """{"stats":{"a":1},"revision":7}""")
        val noList = """{"baseRevision":7,"revision":8,"patch":{}}"""
        assertRefused(StreamFault.Malformed, baseline.receive("delta", noList))
        baseline.receive("snapshot", """{"stats":{"a":1},"revision":7}""")
        assertRefused(StreamFault.Malformed, baseline.receive("freshness", """{"baseRevision":7,"revision":8}"""))
    }

    @Test
    fun `unknown events are ignored without touching the chain`() {
        baseline.receive("snapshot", """{"stats":{"a":1},"revision":7}""")

        assertEquals(Receipt.Ignored, baseline.receive("notice", "not even json"))
        assertEquals(Receipt.Ignored, baseline.receive(null, "{}"))
        assertHolds("""{"a":2}""", baseline.receive("delta", delta(7, 8, "/a", "2")))
    }

    @Test
    fun `freshness renews times of what is there and advances the chain`() {
        val stats = """{
            "updatedAt":"2026-12-01T10:00:00.000Z","staleAfterMs":600000,"total":5,
            "limits":{"updatedAt":"2026-12-01T09:00:00.000Z","providers":[1]},
            "periods":{"today":{"totalTokens":5,"sessions":{
              "claude:s-1":{"totalTokens":3,"turnEnded":false,"liveActivity":{"state":"working","observedAt":"2026-12-01T09:59:00.000Z"}},
              "claude:s-2":{"totalTokens":2}}}},
            "devices":[
              {"deviceId":"device-a","ageMs":9,"stale":true,"platform":"linux","clientHealth":{"ok":true,"observedAt":"old"}},
              {"deviceId":"device-b","ageMs":9,"stale":false}]}"""
        val renewal = """{
            "updatedAt":"2026-12-01T10:01:00.000Z","staleAfterMs":900000,
            "limits":{"updatedAt":"2026-12-01T10:00:30.000Z"},
            "sessionActivityObservedAt":{
              "today":{"claude:s-1":"2026-12-01T10:00:50.000Z","claude:s-2":"2026-12-01T10:00:50.000Z","claude:s-9":"2026-12-01T10:00:50.000Z"},
              "month":{"claude:s-1":"2026-12-01T10:00:50.000Z"}},
            "devices":[
              {"deviceId":"device-a","ageMs":0,"stale":false,"receivedAt":"2026-12-01T10:01:00.000Z","clientHealthObservedAt":"new"},
              {"deviceId":"device-c","ageMs":0,"stale":false}]}"""
        val renewed = """{
            "updatedAt":"2026-12-01T10:01:00.000Z","staleAfterMs":900000,"total":5,
            "limits":{"updatedAt":"2026-12-01T10:00:30.000Z","providers":[1]},
            "periods":{"today":{"totalTokens":5,"sessions":{
              "claude:s-1":{"totalTokens":3,"turnEnded":false,"liveActivity":{"state":"working","observedAt":"2026-12-01T10:00:50.000Z"}},
              "claude:s-2":{"totalTokens":2}}}},
            "devices":[
              {"deviceId":"device-a","ageMs":0,"stale":false,"platform":"linux","clientHealth":{"ok":true,"observedAt":"new"},"receivedAt":"2026-12-01T10:01:00.000Z"},
              {"deviceId":"device-b","ageMs":9,"stale":false}]}"""
        baseline.receive("snapshot", """{"stats":$stats,"revision":7}""")

        assertHolds(renewed, baseline.receive("freshness", freshness(7, 8, renewal)))
        assertHolds(
            renewed.replace("\"total\":5", "\"total\":6"),
            baseline.receive("delta", delta(8, 9, "/total", "6")),
        )
    }

    @Test
    fun `freshness renews sessions listed under a device`() {
        val session = { at: String -> """{"liveActivity":{"observedAt":"$at"}}""" }
        val device = { at: String ->
            """{"devices":[{"deviceId":"device-a","periods":{"today":{"sessions":{"claude:s-1":${session(at)}}}}}]}"""
        }
        baseline.receive("snapshot", """{"stats":${device("2026-12-01T09:00:00.000Z")},"revision":7}""")
        val renewal = """{"devices":[{"deviceId":"device-a",
            "sessionActivityObservedAt":{"today":{"claude:s-1":"2026-12-01T10:00:00.000Z"}}}]}"""

        assertHolds(device("2026-12-01T10:00:00.000Z"), baseline.receive("freshness", freshness(7, 8, renewal)))
    }

    @Test
    fun `freshness leaves out what it does not carry and what makes no sense`() {
        val stats = """{"updatedAt":"2026-12-01T10:00:00.000Z","staleAfterMs":600000}"""
        baseline.receive("snapshot", """{"stats":$stats,"revision":7}""")

        assertHolds(stats, baseline.receive("freshness", freshness(7, 8, "{}")))
        assertHolds(stats, baseline.receive("freshness", freshness(8, 9, """{"updatedAt":"","staleAfterMs":null}""")))
    }

    @Test
    fun `freshness outside the chain is out of sequence`() {
        listOf(freshness(6, 7, "{}"), freshness(8, 9, "{}"), """{"stats":{}}""").forEach { event ->
            val fresh = StatsBaseline()
            fresh.receive("snapshot", """{"stats":{"a":1},"revision":7}""")
            assertRefused(StreamFault.OutOfSequence, fresh.receive("freshness", event), event)
        }
    }

    private fun delta(base: Int, revision: Int, path: String, value: String) =
        """{"type":"delta","baseRevision":$base,"revision":$revision,
            "patch":[{"op":"replace","path":"$path","value":$value}]}"""

    private fun freshness(base: Int, revision: Int, stats: String) =
        """{"type":"freshness","baseRevision":$base,"revision":$revision,"stats":$stats}"""

    private fun assertHolds(expected: String, receipt: Receipt) =
        assertEquals(Json.parseToJsonElement(expected) as JsonObject, assertIs<Receipt.Updated>(receipt).stats)

    private fun assertRefused(fault: StreamFault, receipt: Receipt, message: String? = null) =
        assertEquals(Receipt.Refused(fault), receipt, message)
}
