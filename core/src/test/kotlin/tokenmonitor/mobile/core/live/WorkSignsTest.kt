package tokenmonitor.mobile.core.live

import tokenmonitor.mobile.core.model.StatsSnapshot
import tokenmonitor.mobile.core.parse.HubParser
import tokenmonitor.mobile.core.parse.ParseResult
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WorkSignsTest {
    private val now = Instant.parse("2026-01-15T08:00:00Z")

    @Test
    fun `work is over once every recent session has finished its turn`() {
        assertTrue(isOver(session(ended = true)))
        assertTrue(isOver(session(ended = true), session(ended = true)))
        assertFalse(isOver(session(ended = true), session(ended = false)))
    }

    @Test
    fun `a question waiting for its answer is not work`() {
        assertTrue(isOver(session(ended = false, waiting = true)))
        assertFalse(isOver(session(ended = false, waiting = false)))
    }

    @Test
    fun `no word on the end of a turn is not a sign that the work is over`() {
        assertFalse(isOver(session(ended = null)))
        assertFalse(isOver())
        assertFalse(WorkSigns.isOver(read("""{"periods":{"today":{}}}"""), now))
    }

    @Test
    fun `a session that was quiet for more than ten minutes does not count`() {
        val old = now.minusSeconds(601)
        val edge = now.minusSeconds(600)

        assertFalse(isOver(session(ended = true, at = old)))
        assertTrue(isOver(session(ended = false, at = old), session(ended = true)))
        assertFalse(isOver(session(ended = false, at = edge), session(ended = true)))
    }

    @Test
    fun `one chosen computer is judged by its own sessions`() {
        fun device(id: String, ended: Boolean) =
            """{"deviceId":"$id","periods":{"today":{"sessions":{"claude:$id":${session(ended)}}}}}"""
        val snapshot = read("""{"periods":{},"devices":[${device("device-a", true)},${device("device-b", false)}]}""")
        val (done, busy) = assertNotNull(snapshot.devices).map { it.ref }

        assertTrue(WorkSigns.isOver(snapshot, now, only = done))
        assertFalse(WorkSigns.isOver(snapshot, now, only = busy))
        assertFalse(WorkSigns.isOver(snapshot, now, only = "gone"))
    }

    @Test
    fun `the end of a turn keeps its three states`() {
        val sessions = listOf(session(ended = true), session(ended = false), session(ended = null))
        val read = assertNotNull(snapshot(sessions).periods.today?.sessions).values.map { it.turnEnded }

        assertEquals(listOf(true, false), read.filterNotNull())
        assertNull(read.last())
    }

    private fun isOver(vararg sessions: String) = WorkSigns.isOver(snapshot(sessions.toList()), now)

    private fun snapshot(sessions: List<String>) = read(
        sessions.withIndex().joinToString(",", """{"periods":{"today":{"sessions":{""", "}}}}") { (index, json) ->
            "\"claude:$index\":$json"
        },
    )

    private fun read(json: String) = assertIs<ParseResult.Success<StatsSnapshot>>(HubParser.parseStats(json)).value

    private fun session(ended: Boolean?, waiting: Boolean? = null, at: Instant = now) = listOfNotNull(
        """"lastUsedAt":"$at"""",
        ended?.let { "\"turnEnded\":$it" },
        waiting?.let { "\"waitingForInput\":$it" },
    ).joinToString(",", "{", "}")
}
