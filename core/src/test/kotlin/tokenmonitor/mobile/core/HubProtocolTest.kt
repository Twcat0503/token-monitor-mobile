package tokenmonitor.mobile.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HubProtocolTest {
    @Test
    fun `endpoints match the read-only set allowed by the project rules`() {
        val expected = setOf(
            "/api/health",
            "/api/stats",
            "/api/stats/stream",
            "/api/history",
            "/api/devices",
            "/api/subscriptions",
            "/api/sync/settings/modelAliases",
        )
        assertEquals(expected, HubProtocol.Endpoint.entries.map { it.path }.toSet())
    }

    @Test
    fun `bearer value uses the standard scheme`() {
        assertEquals("Bearer synthetic-secret", HubProtocol.bearer("synthetic-secret"))
    }

    @Test
    fun `only secrets of printable ASCII fit in a header`() {
        assertTrue(HubProtocol.canSend(""))
        assertTrue(HubProtocol.canSend("synthetic secret ~!@#"))
        listOf("sécret", "密鑰", "secret\u200B", "secret\n", "secret\u0000").forEach {
            assertFalse(HubProtocol.canSend(it))
        }
    }
}
