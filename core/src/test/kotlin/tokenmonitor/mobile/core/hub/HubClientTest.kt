package tokenmonitor.mobile.core.hub

import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import tokenmonitor.mobile.core.HubProtocol.Endpoint
import tokenmonitor.mobile.core.hub.HubResponse.FailureKind
import java.net.ServerSocket
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class HubClientTest {
    private val server = MockWebServer()

    @BeforeTest
    fun start() = server.start()

    @AfterTest
    fun stop() = server.close()

    @Test
    fun `health is unauthenticated and the secret travels only in the authorization header`() {
        server.enqueue(json(HEALTH))
        server.enqueue(json("""{"version":1,"subscriptions":[]}"""))

        val result = client(secret = "synthetic-secret").checkConnection()

        assertIs<ConnectionResult.Connected>(result)
        val health = server.takeRequest()
        val probe = server.takeRequest()
        assertEquals("GET", health.method)
        assertEquals("/api/health", health.url.encodedPath)
        assertNull(health.headers["Authorization"])
        assertEquals("/api/subscriptions", probe.url.encodedPath)
        assertEquals("Bearer synthetic-secret", probe.headers["Authorization"])
        assertNull(probe.url.query)
    }

    @Test
    fun `a base path is prefixed to every endpoint`() {
        server.enqueue(json(HEALTH))

        client(path = "/tm/").get(Endpoint.HEALTH, authenticated = false)

        assertEquals("/tm/api/health", server.takeRequest().url.encodedPath)
    }

    @Test
    fun `hubs without the subscriptions endpoint are checked with stats`() {
        server.enqueue(json(HEALTH))
        server.enqueue(MockResponse.Builder().code(404).body("""{"error":"not_found"}""").build())
        server.enqueue(json("{}"))

        assertIs<ConnectionResult.Connected>(client(secret = "s").checkConnection())
        assertEquals(3, server.requestCount)
    }

    @Test
    fun `401 means a rejected secret, or a missing one when none was entered`() {
        repeat(2) {
            server.enqueue(json(HEALTH))
            server.enqueue(MockResponse.Builder().code(401).body("""{"error":"unauthorized"}""").build())
        }

        assertEquals(ConnectionResult.SecretRejected, client(secret = "wrong").checkConnection())
        assertEquals(ConnectionResult.SecretMissing, client(secret = null).checkConnection())
    }

    @Test
    fun `hub error codes map to their own results`() {
        server.enqueue(json(HEALTH))
        server.enqueue(MockResponse.Builder().code(503).body("""{"error":"secret_required"}""").build())
        server.enqueue(MockResponse.Builder().code(503).body("""{"error":"hub_stopping"}""").build())
        server.enqueue(MockResponse.Builder().code(500).body("oops").build())

        assertEquals(ConnectionResult.HubHasNoSecret, client(secret = "s").checkConnection())
        assertEquals(ConnectionResult.HubStopping, client(secret = "s").checkConnection())
        assertEquals(ConnectionResult.HttpError(500), client(secret = "s").checkConnection())
    }

    @Test
    fun `something that is not a hub is reported as such`() {
        server.enqueue(MockResponse.Builder().code(200).body("<html>router login</html>").build())
        server.enqueue(json("""{"ok":true,"role":"collector"}"""))

        assertEquals(ConnectionResult.NotAHub, client().checkConnection())
        assertEquals(ConnectionResult.NotAHub, client().checkConnection())
    }

    @Test
    fun `redirects are not followed`() {
        server.enqueue(MockResponse.Builder().code(302).setHeader("Location", "https://elsewhere.example.org/").build())

        assertEquals(ConnectionResult.Redirected(302), client(secret = "s").checkConnection())
        assertEquals(1, server.requestCount)
    }

    @Test
    fun `oversized bodies are refused`() {
        server.enqueue(json("x".repeat(2_000)))

        val response = client(maxBodyBytes = 1_000).get(Endpoint.STATS)

        assertEquals(HubResponse.Failure(FailureKind.TooLarge), response)
    }

    @Test
    fun `a closed port is unreachable`() {
        val port = ServerSocket(0).use { it.localPort }
        val address = assertIs<HubAddress.Result.Valid>(HubAddress.parse("http://127.0.0.1:$port")).address

        val result = HubClient(address, secret = null).checkConnection()

        assertEquals(ConnectionResult.NetworkFailure(FailureKind.Unreachable), result)
    }

    private fun client(
        secret: String? = null,
        path: String = "/",
        maxBodyBytes: Long = HubClient.DEFAULT_MAX_BODY_BYTES,
    ): HubClient {
        val url = server.url(path).toString().replace(server.hostName, "127.0.0.1")
        val address = assertIs<HubAddress.Result.Valid>(HubAddress.parse(url)).address
        return HubClient(address, secret, maxBodyBytes)
    }

    private fun json(body: String) = MockResponse.Builder().code(
        200,
    ).setHeader("Content-Type", "application/json").body(body).build()

    private companion object {
        const val HEALTH = """{"ok":true,"role":"hub","runtime":"node-hub","secretRequired":true}"""
    }
}
