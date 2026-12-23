package tokenmonitor.mobile.core.hub

import kotlinx.serialization.json.JsonObject
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.SocketEffect
import tokenmonitor.mobile.core.stream.StreamFault
import java.time.Duration
import java.util.concurrent.CountDownLatch
import kotlin.concurrent.thread
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull

class HubStreamTest {
    private val server = MockWebServer()
    private val finished = CountDownLatch(1)
    private val received = mutableListOf<String>()

    @BeforeTest
    fun start() = server.start()

    @AfterTest
    fun stop() {
        finished.countDown()
        server.close()
    }

    @Test
    fun `the request asks for version 4 with the secret only in the header`() {
        server.enqueue(closingStream(SNAPSHOT))

        run()

        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/api/stats/stream", request.url.encodedPath)
        assertNull(request.url.query)
        assertEquals("Bearer s", request.headers["Authorization"])
        assertEquals("4", request.headers["x-token-monitor-stream"])
        assertEquals("text/event-stream", request.headers["Accept"])
    }

    @Test
    fun `states arrive in order until the hub closes`() {
        server.enqueue(closingStream(": ping\n\n", SNAPSHOT, delta(7, 2), event("notice", "later"), delta(8, 3)))

        assertEquals(StreamEnd.Closed, run())
        assertEquals(listOf("""{"a":1}""", """{"a":2}""", """{"a":3}"""), received)
    }

    @Test
    fun `an event that does not fit ends the connection before anything after it`() {
        server.enqueue(closingStream(SNAPSHOT, delta(8, 2), stats("9")))

        assertEquals(StreamEnd.OutOfStep(StreamFault.OutOfSequence), run())
        assertEquals(listOf("""{"a":1}"""), received)
    }

    @Test
    fun `a connection never builds on what another one delivered`() {
        server.enqueue(closingStream(SNAPSHOT))
        server.enqueue(closingStream(delta(7, 2)))

        assertEquals(StreamEnd.Closed, run())
        assertEquals(StreamEnd.OutOfStep(StreamFault.OutOfSequence), run())
        assertEquals(listOf("""{"a":1}"""), received)
    }

    @Test
    fun `refusals map to the connection outcomes`() {
        server.enqueue(MockResponse.Builder().code(401).body("""{"error":"unauthorized"}""").build())
        server.enqueue(MockResponse.Builder().code(404).body("{}").build())
        server.enqueue(MockResponse.Builder().code(302).addHeader("Location", "https://hub.example.com/").build())
        server.enqueue(MockResponse.Builder().code(200).body("<html></html>").build())

        assertEquals(StreamEnd.Failed(ConnectionResult.SecretRejected), run())
        assertIs<StreamEnd.Failed>(run())
        assertEquals(StreamEnd.Failed(ConnectionResult.Redirected(302)), run())
        assertEquals(StreamEnd.Failed(ConnectionResult.NotAHub), run())
        assertEquals(emptyList(), received)
    }

    @Test
    fun `a connection cut inside an event is a network failure`() {
        server.enqueue(closingStream(SNAPSHOT, "event: delta\ndata: {"))
        val whole = closingStream(SNAPSHOT, delta(7, 2))
        server.enqueue(whole.newBuilder().onResponseBody(SocketEffect.CloseSocket()).build())

        assertEquals(failed(HubResponse.FailureKind.Network), run())
        assertEquals(failed(HubResponse.FailureKind.Network), run())
    }

    @Test
    fun `an event over the size limit ends the connection`() {
        server.enqueue(closingStream(SNAPSHOT, stats("9".repeat(100_000))))

        assertEquals(failed(HubResponse.FailureKind.TooLarge), run(client(maxBodyBytes = 50_000)))
        assertEquals(listOf("""{"a":1}"""), received)
    }

    @Test
    fun `the size limit counts per event, not per connection`() {
        server.enqueue(closingStream(*Array(20) { stats("9".repeat(9_000)) }))

        assertEquals(StreamEnd.Closed, run(client(maxBodyBytes = 50_000)))
        assertEquals(20, received.size)
    }

    @Test
    fun `silence ends the connection`() {
        server.enqueue(openStream(SNAPSHOT, finished))

        assertEquals(failed(HubResponse.FailureKind.Timeout), run(silence = Duration.ofMillis(300)))
        assertEquals(listOf("""{"a":1}"""), received)
    }

    @Test
    fun `cancelling ends an open connection from another thread`() {
        server.enqueue(openStream(SNAPSHOT, finished))
        val stream = HubStream(client(), Duration.ofSeconds(30))

        val end = stream.run { thread { stream.cancel() } }

        assertIs<StreamEnd.Failed>(end)
    }

    @Test
    fun `a stream cancelled beforehand never connects`() {
        val stream = HubStream(client(), Duration.ofSeconds(30))
        stream.cancel()

        assertIs<StreamEnd.Failed>(stream.run { })
        assertEquals(0, server.requestCount)
    }

    @Test
    fun `a mistake in the receiver is not taken for a network failure`() {
        server.enqueue(closingStream(SNAPSHOT))

        assertFailsWith<IllegalStateException> { HubStream(client(), Duration.ofSeconds(30)).run { error("bug") } }
    }

    private fun run(client: HubClient = client(), silence: Duration = Duration.ofSeconds(30)): StreamEnd =
        HubStream(client, silence).run { stats: JsonObject -> received += stats.toString() }

    private fun failed(kind: HubResponse.FailureKind) = StreamEnd.Failed(ConnectionResult.NetworkFailure(kind))

    private fun client(maxBodyBytes: Long = HubClient.DEFAULT_MAX_BODY_BYTES): HubClient {
        val url = server.url("/").toString().replace(server.hostName, "127.0.0.1")
        return HubClient(assertIs<HubAddress.Result.Valid>(HubAddress.parse(url)).address, "s", maxBodyBytes)
    }

    private fun stats(value: String) = event("stats", """{"stats":{"a":$value},"revision":9}""")

    private fun delta(base: Int, value: Int): String {
        val patch = """[{"op":"replace","path":"/a","value":$value}]"""
        return event("delta", """{"baseRevision":$base,"revision":${base + 1},"patch":$patch}""")
    }

    private companion object {
        val SNAPSHOT = event("snapshot", """{"stats":{"a":1},"revision":7}""")
    }
}
