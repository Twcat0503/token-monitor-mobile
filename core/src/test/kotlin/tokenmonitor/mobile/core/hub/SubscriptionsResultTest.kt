package tokenmonitor.mobile.core.hub

import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class SubscriptionsResultTest {
    private val server = MockWebServer()

    @BeforeTest
    fun start() = server.start()

    @AfterTest
    fun stop() = server.close()

    @Test
    fun `the shared list is fetched with the secret and parsed`() {
        val body = """{"ok":true,"version":1,"updatedAt":"",""" +
            """"subscriptions":[{"id":"a","provider":"codex","startDate":"2026-02-01"}]}"""
        server.enqueue(MockResponse.Builder().code(200).body(body).build())

        val loaded = assertIs<SubscriptionsResult.Loaded>(client().fetchSubscriptions())

        assertEquals("codex", loaded.list.subscriptions.single().provider)
        assertEquals("", loaded.list.updatedAt)
        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/api/subscriptions", request.url.encodedPath)
        assertEquals("Bearer s", request.headers["Authorization"])
    }

    @Test
    fun `an older hub is told apart from a failure`() {
        server.enqueue(MockResponse.Builder().code(404).body("""{"error":"not_found"}""").build())
        server.enqueue(MockResponse.Builder().code(401).body("""{"error":"unauthorized"}""").build())
        server.enqueue(MockResponse.Builder().code(200).body("<html></html>").build())

        assertEquals(SubscriptionsResult.Unsupported, client().fetchSubscriptions())
        assertEquals(SubscriptionsResult.Failed(ConnectionResult.SecretRejected), client().fetchSubscriptions())
        assertEquals(SubscriptionsResult.Failed(ConnectionResult.NotAHub), client().fetchSubscriptions())
    }

    private fun client(): HubClient {
        val url = server.url("/").toString().replace(server.hostName, "127.0.0.1")
        return HubClient(assertIs<HubAddress.Result.Valid>(HubAddress.parse(url)).address, "s")
    }
}
