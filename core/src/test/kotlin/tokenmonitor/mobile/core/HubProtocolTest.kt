package tokenmonitor.mobile.core

import kotlin.test.Test
import kotlin.test.assertEquals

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
}
