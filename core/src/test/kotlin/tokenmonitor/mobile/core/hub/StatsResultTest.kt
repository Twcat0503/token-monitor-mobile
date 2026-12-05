package tokenmonitor.mobile.core.hub

import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs

class StatsResultTest {
    private val server = MockWebServer()

    @BeforeTest
    fun start() = server.start()

    @AfterTest
    fun stop() = server.close()

    @Test
    fun `stats are fetched with the secret and parsed`() {
        val body = """{"periods":{"today":{"totalTokens":5}}}"""
        server.enqueue(MockResponse.Builder().code(200).body(body).build())

        val loaded = assertIs<StatsResult.Loaded>(client("s").fetchStats())

        assertEquals(5L, loaded.snapshot.periods.today?.totalTokens)
        assertEquals(body, loaded.body)
        assertFalse(body in loaded.toString())
        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/api/stats", request.url.encodedPath)
        assertEquals("Bearer s", request.headers["Authorization"])
    }

    @Test
    fun `failures map to connection outcomes`() {
        server.enqueue(MockResponse.Builder().code(401).body("""{"error":"unauthorized"}""").build())
        server.enqueue(MockResponse.Builder().code(200).body("not json").build())

        assertEquals(StatsResult.Failed(ConnectionResult.SecretRejected), client("s").fetchStats())
        assertEquals(StatsResult.Failed(ConnectionResult.NotAHub), client("s").fetchStats())
    }

    private fun client(secret: String?): HubClient {
        val url = server.url("/").toString().replace(server.hostName, "127.0.0.1")
        return HubClient(assertIs<HubAddress.Result.Valid>(HubAddress.parse(url)).address, secret)
    }
}
