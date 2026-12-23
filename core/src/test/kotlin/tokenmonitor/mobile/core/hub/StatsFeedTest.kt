package tokenmonitor.mobile.core.hub

import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import tokenmonitor.mobile.core.stream.StreamFault
import java.time.Duration
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class StatsFeedTest {
    private val server = MockWebServer()
    private val finished = CountDownLatch(1)
    private val streams = ConcurrentLinkedQueue<MockResponse>()
    private var stats = MockResponse.Builder().code(200).body(tokens(POLLED)).build()
    private val clock = ManualClock()
    private val seen = mutableListOf<Seen>()

    /** An event with the moment it came, in whole seconds of the manual clock. */
    private data class Seen(val at: Long, val event: FeedEvent)

    @BeforeTest
    fun start() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse = when (request.url.encodedPath) {
                "/api/stats/stream" -> streams.poll() ?: MockResponse.Builder().code(500).body("{}").build()
                "/api/stats" -> stats
                else -> error("unexpected request")
            }
        }
        server.start()
    }

    @AfterTest
    fun stop() {
        finished.countDown()
        server.close()
    }

    @Test
    fun `stream states are readable as a model and as a stats body`() {
        streams += closingStream(snapshot(5))

        run { it is FeedEvent.Updated }

        val updated = assertIs<FeedEvent.Updated>(seen.single().event)
        assertEquals(FeedEvent.Source.Stream, updated.source)
        assertEquals(5L, updated.stats.snapshot.periods.today?.totalTokens)
        assertEquals(tokens(5), updated.stats.body)
        assertFalse("totalTokens" in updated.toString())
    }

    @Test
    fun `an out-of-sequence event brings a new connection with a new snapshot`() {
        streams += closingStream(snapshot(5), event("delta", """{"baseRevision":9,"revision":10,"patch":[]}"""))
        streams += closingStream(snapshot(6))

        run { updates().size == 2 }

        assertEquals(listOf(5L, 6L), updates())
        val lost = losses().single()
        assertEquals(StreamEnd.OutOfStep(StreamFault.OutOfSequence), lost.end)
        assertFalse(lost.polling)
    }

    @Test
    fun `delays double up to the limit and polls start with the third failure`() {
        run { losses().size == 9 }

        val delays = losses().map { it.retryIn.toMillis() }
        listOf(1_000L, 2_000, 4_000, 8_000, 16_000, 32_000, 60_000, 60_000, 60_000).zip(delays) { full, delay ->
            assertTrue(delay in full / 2..full, "$delay of $full")
        }
        assertEquals(listOf(false, false) + List(7) { true }, losses().map { it.polling })
        assertEquals(listOf(POLLED), updates().distinct())
    }

    @Test
    fun `polls keep their own rhythm whatever the stream does`() {
        run { updates().size == 5 }

        val polls = seen.filter { it.event is FeedEvent.Updated }.map { it.at }
        polls.zipWithNext { before, after -> assertEquals(60L, after - before) }
    }

    @Test
    fun `a working stream ends the polls and starts the backoff over`() {
        repeat(4) { streams += MockResponse.Builder().code(500).body("{}").build() }
        streams += closingStream(snapshot(5))
        streams += closingStream(snapshot(6))

        run(onEvent = { if (it.isTokens(5)) clock.advance(Duration.ofMinutes(5)) }) { it.isTokens(6) }

        assertEquals(listOf(POLLED, 5L, 6L), updates())
        val last = losses().last()
        assertFalse(last.polling)
        assertTrue(last.retryIn <= Duration.ofSeconds(1))
    }

    @Test
    fun `a stream that breaks right after its snapshot does not start the backoff over`() {
        repeat(4) { streams += closingStream(snapshot(5)) }

        run { losses().size == 4 }

        assertEquals(listOf(false, false, true, true), losses().map { it.polling })
        assertTrue(losses().last().retryIn >= Duration.ofSeconds(4))
    }

    @Test
    fun `a hub without a stream is polled at once and asked again rarely`() {
        streams += MockResponse.Builder().code(404).body("{}").build()

        run { it is FeedEvent.Updated }

        assertEquals(0L, seen.last().at)
        assertTrue(losses().single().polling)
        assertEquals(Duration.ofSeconds(60), losses().single().retryIn)
    }

    @Test
    fun `a connection that stays silent from the start is backed up by polls at once`() {
        streams += openStream("", finished)

        run(policy = FeedPolicy(silence = Duration.ofMillis(300))) { it is FeedEvent.Updated }

        assertTrue(losses().single().polling)
        assertEquals(listOf(POLLED), updates())
    }

    @Test
    fun `failed polls are reported and go on`() {
        streams += MockResponse.Builder().code(401).body("""{"error":"unauthorized"}""").build()
        stats = MockResponse.Builder().code(401).body("""{"error":"unauthorized"}""").build()

        run { event -> event is FeedEvent.PollFailed && seen.count { it.event is FeedEvent.PollFailed } == 3 }

        assertEquals(StreamEnd.Failed(ConnectionResult.SecretRejected), losses().first().end)
        assertEquals(FeedEvent.PollFailed(ConnectionResult.SecretRejected), seen.last().event)
    }

    @Test
    fun `stopping ends an open stream and a wait, and nothing follows`() {
        streams += openStream(snapshot(5), finished)
        val delivered = CountDownLatch(1)
        val events = ConcurrentLinkedQueue<FeedEvent>()
        val feed = StatsFeed(client()) {
            events += it
            delivered.countDown()
        }
        val runner = thread { feed.run() }
        assertTrue(delivered.await(WAIT_SECONDS, TimeUnit.SECONDS))

        feed.stop()
        runner.join(TimeUnit.SECONDS.toMillis(WAIT_SECONDS))

        assertFalse(runner.isAlive)
        assertIs<FeedEvent.Updated>(events.single())
    }

    @Test
    fun `interrupting the thread ends the wait between tries`() {
        val lost = CountDownLatch(1)
        val policy = FeedPolicy(firstDelay = Duration.ofSeconds(60))
        val runner = thread { StatsFeed(client(), policy) { lost.countDown() }.run() }
        assertTrue(lost.await(WAIT_SECONDS, TimeUnit.SECONDS))

        runner.interrupt()
        runner.join(TimeUnit.SECONDS.toMillis(WAIT_SECONDS))

        assertFalse(runner.isAlive)
    }

    @Test
    fun `a feed stopped before it runs asks for nothing`() {
        val feed = StatsFeed(client()) { error("no event expected") }
        feed.stop()

        feed.run()

        assertEquals(0, server.requestCount)
    }

    private fun run(
        policy: FeedPolicy = FeedPolicy(),
        onEvent: (FeedEvent) -> Unit = {},
        until: (FeedEvent) -> Boolean,
    ) {
        lateinit var feed: StatsFeed
        feed = StatsFeed(client(), policy, Random(1), clock) { event ->
            seen += Seen(TimeUnit.NANOSECONDS.toSeconds(clock.nanos()), event)
            onEvent(event)
            if (until(event)) feed.stop()
        }
        feed.run()
    }

    private fun updates(): List<Long?> = seen.mapNotNull { it.event as? FeedEvent.Updated }
        .map { it.stats.snapshot.periods.today?.totalTokens }

    private fun losses(): List<FeedEvent.StreamLost> = seen.mapNotNull { it.event as? FeedEvent.StreamLost }

    private fun FeedEvent.isTokens(tokens: Long) =
        this is FeedEvent.Updated && stats.snapshot.periods.today?.totalTokens == tokens

    private fun snapshot(tokens: Long) = event("snapshot", """{"stats":${tokens(tokens)},"revision":7}""")

    private fun tokens(tokens: Long) = """{"periods":{"today":{"totalTokens":$tokens}}}"""

    private fun client(): HubClient {
        val url = server.url("/").toString().replace(server.hostName, "127.0.0.1")
        return HubClient(assertIs<HubAddress.Result.Valid>(HubAddress.parse(url)).address, "s")
    }

    /** Waiting only moves the time on, so hours of retries pass at once. */
    private class ManualClock : FeedClock {
        private var now = 0L

        override fun nanos(): Long = now

        override fun pause(nanos: Long, stopped: CountDownLatch) {
            now += nanos
        }

        fun advance(time: Duration) {
            now += time.toNanos()
        }
    }

    private companion object {
        const val POLLED = 100L
        const val WAIT_SECONDS = 10L
    }
}
