package tokenmonitor.mobile.core.hub

import kotlinx.serialization.json.JsonObject
import tokenmonitor.mobile.core.model.StatsSnapshot
import tokenmonitor.mobile.core.parse.HubParser
import java.net.HttpURLConnection.HTTP_INTERNAL_ERROR
import java.time.Duration
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.random.Random

/**
 * One complete state of the hub. Updates can arrive several times a second, so the model and the text are only
 * worked out when asked for; both can be read on any thread.
 */
class FeedStats private constructor(snapshot: Lazy<StatsSnapshot>, body: Lazy<String>) {
    val snapshot: StatsSnapshot by snapshot

    /** The state as an `/api/stats` body, for the saved snapshot (ADR-0008). */
    val body: String by body

    override fun toString(): String = "FeedStats"

    internal companion object {
        fun streamed(stats: JsonObject) = FeedStats(lazy { HubParser.stats(stats) }, lazy { stats.toString() })

        fun polled(result: StatsResult.Loaded) = FeedStats(lazyOf(result.snapshot), lazyOf(result.body))
    }
}

sealed interface FeedEvent {
    data class Updated(val stats: FeedStats, val source: Source) : FeedEvent

    /** The stream ended and is tried again after [retryIn]; [polling] says whether polls fill in until then. */
    data class StreamLost(val end: StreamEnd, val retryIn: Duration, val polling: Boolean) : FeedEvent

    data class PollFailed(val reason: ConnectionResult) : FeedEvent

    enum class Source { Stream, Poll }
}

/** Timing of [StatsFeed]: app-side choices, not hub requirements (docs/research/hub-api.md). */
data class FeedPolicy(
    /** 2.5 heartbeats without a byte mean a dead connection. */
    val silence: Duration = Duration.ofSeconds(SILENCE_SECONDS),
    val firstDelay: Duration = Duration.ofSeconds(1),
    val maxDelay: Duration = Duration.ofSeconds(MINUTE),
    /** A connection must have worked this long before a loss starts the backoff over; each one costs a snapshot. */
    val healthyAfter: Duration = Duration.ofSeconds(MINUTE),
    val pollAfterFailures: Int = POLL_AFTER_FAILURES,
    val pollInterval: Duration = Duration.ofSeconds(MINUTE),
) {
    /** Doubles per failure up to [maxDelay]. Half is random, to spread clients returning to a hub. */
    internal fun delay(failures: Int, random: Random): Duration {
        val doublings = (failures - 1).coerceIn(0, MAX_DOUBLINGS)
        val full = minOf(firstDelay.toMillis() shl doublings, maxDelay.toMillis())
        return Duration.ofMillis(full / 2 + random.nextLong(full / 2 + 1))
    }

    private companion object {
        const val SILENCE_SECONDS = 75L
        const val MINUTE = 60L
        const val POLL_AFTER_FAILURES = 3
        const val MAX_DOUBLINGS = 16
    }
}

/**
 * Keeps the hub's state current until [stop]: the stream while it works, reconnects with backoff when it does not,
 * and polls `/api/stats` in between once it keeps failing (ADR-0003).
 *
 * [run] blocks and calls [listener] on its own thread, so run it off the main thread, once per instance. [stop] works
 * from any thread: at most the event being handed over right then still arrives, and [run] returns once a poll in
 * progress has ended.
 */
class StatsFeed internal constructor(
    private val client: HubClient,
    private val policy: FeedPolicy,
    private val random: Random,
    private val clock: FeedClock,
    private val listener: (FeedEvent) -> Unit,
) {
    constructor(client: HubClient, policy: FeedPolicy = FeedPolicy(), listener: (FeedEvent) -> Unit) :
        this(client, policy, Random.Default, SystemFeedClock(), listener)

    private val stopped = CountDownLatch(1)

    @Volatile
    private var stream: HubStream? = null
    private var nextPoll = 0L

    fun stop() {
        stopped.countDown()
        stream?.cancel()
    }

    fun run() {
        var failures = 0
        while (!isOver()) {
            val connection = connect()
            if (isOver()) return
            failures = if (connection.wasHealthy) 1 else failures + 1
            val settled = connection.end.isSettled()
            waitForRetry(
                end = connection.end,
                delay = if (settled) policy.maxDelay else policy.delay(failures, random),
                polling = settled || connection.wasMute || failures >= policy.pollAfterFailures,
            )
        }
    }

    /** [wasMute]: no state arrived before it fell silent, as behind a proxy that holds streams back. */
    private class Connection(val end: StreamEnd, val wasHealthy: Boolean, val wasMute: Boolean)

    private fun connect(): Connection {
        val current = HubStream(client, policy.silence)
        stream = current
        // stop() may have looked for a stream just before this one was there to cancel.
        if (isOver()) current.cancel()
        val started = clock.nanos()
        var delivered = false
        val end = current.run { stats ->
            delivered = true
            deliver(FeedStats.streamed(stats), FeedEvent.Source.Stream)
        }
        stream = null
        val silent = end == StreamEnd.Failed(ConnectionResult.NetworkFailure(HubResponse.FailureKind.Timeout))
        val worked = clock.nanos() - started - if (silent) policy.silence.toNanos() else 0
        return Connection(
            end = end,
            wasHealthy = delivered && worked >= policy.healthyAfter.toNanos(),
            wasMute = silent && !delivered,
        )
    }

    private fun waitForRetry(end: StreamEnd, delay: Duration, polling: Boolean) {
        val retryAt = clock.nanos() + delay.toNanos()
        listener(FeedEvent.StreamLost(end, delay, polling))
        while (!isOver() && clock.nanos() < retryAt) {
            when {
                polling && clock.nanos() >= nextPoll -> poll()
                else -> clock.pause((if (polling) minOf(retryAt, nextPoll) else retryAt) - clock.nanos(), stopped)
            }
        }
    }

    private fun poll() {
        nextPoll = clock.nanos() + policy.pollInterval.toNanos()
        when (val result = client.fetchStats()) {
            is StatsResult.Loaded -> deliver(FeedStats.polled(result), FeedEvent.Source.Poll)
            is StatsResult.Failed -> if (!isOver()) listener(FeedEvent.PollFailed(result.reason))
        }
    }

    private fun deliver(stats: FeedStats, source: FeedEvent.Source) {
        nextPoll = clock.nanos() + policy.pollInterval.toNanos()
        if (!isOver()) listener(FeedEvent.Updated(stats, source))
    }

    private fun isOver(): Boolean = stopped.count == 0L || Thread.currentThread().isInterrupted
}

/** Whether asking again soon would only get the same answer, such as a wrong secret or a hub without a stream. */
private fun StreamEnd.isSettled(): Boolean = this is StreamEnd.Failed && when (reason) {
    is ConnectionResult.NetworkFailure ->
        reason.kind == HubResponse.FailureKind.TooLarge || reason.kind == HubResponse.FailureKind.CleartextBlocked

    is ConnectionResult.HttpError -> reason.code < HTTP_INTERNAL_ERROR

    ConnectionResult.HubStopping, is ConnectionResult.Connected -> false

    ConnectionResult.SecretMissing, ConnectionResult.SecretRejected, ConnectionResult.HubHasNoSecret,
    ConnectionResult.NotAHub, is ConnectionResult.Redirected,
    -> true
}

/** The feed's time, replaced in tests so that backoff runs without waiting. */
internal interface FeedClock {
    fun nanos(): Long

    /** Waits for [nanos], or less when [stopped] opens or the thread is interrupted, which stays marked. */
    fun pause(nanos: Long, stopped: CountDownLatch)
}

private class SystemFeedClock : FeedClock {
    private val origin = System.nanoTime()

    override fun nanos(): Long = System.nanoTime() - origin

    override fun pause(nanos: Long, stopped: CountDownLatch) {
        try {
            stopped.await(nanos, TimeUnit.NANOSECONDS)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        }
    }
}
