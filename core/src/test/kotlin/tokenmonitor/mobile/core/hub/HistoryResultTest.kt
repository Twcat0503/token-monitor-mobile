package tokenmonitor.mobile.core.hub

import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class HistoryResultTest {
    private val server = MockWebServer()

    @BeforeTest
    fun start() = server.start()

    @AfterTest
    fun stop() = server.close()

    @Test
    fun `history is fetched with the secret and parsed`() {
        server.enqueue(
            MockResponse.Builder().code(200).body("""{"daily":[{"date":"2026-01-15","tokens":5}]}""").build(),
        )

        val loaded = assertIs<HistoryResult.Loaded>(client().fetchHistory())

        assertEquals(5L, loaded.history.daily?.single()?.tokens)
        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/api/history", request.url.encodedPath)
        assertEquals("Bearer s", request.headers["Authorization"])
    }

    @Test
    fun `an older hub is told apart from a failure`() {
        server.enqueue(MockResponse.Builder().code(404).body("""{"error":"not_found"}""").build())
        server.enqueue(MockResponse.Builder().code(401).body("""{"error":"unauthorized"}""").build())
        server.enqueue(MockResponse.Builder().code(200).body("<html></html>").build())

        assertEquals(HistoryResult.Unsupported, client().fetchHistory())
        assertEquals(HistoryResult.Failed(ConnectionResult.SecretRejected), client().fetchHistory())
        assertEquals(HistoryResult.Failed(ConnectionResult.NotAHub), client().fetchHistory())
    }

    private fun client(): HubClient {
        val url = server.url("/").toString().replace(server.hostName, "127.0.0.1")
        return HubClient(assertIs<HubAddress.Result.Valid>(HubAddress.parse(url)).address, "s")
    }
}
