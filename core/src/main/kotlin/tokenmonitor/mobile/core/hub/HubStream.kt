package tokenmonitor.mobile.core.hub

import kotlinx.serialization.json.JsonObject
import okhttp3.Response
import okhttp3.ResponseBody.Companion.asResponseBody
import okhttp3.sse.EventSource
import okhttp3.sse.EventSourceListener
import okhttp3.sse.EventSources
import okio.Buffer
import okio.ForwardingSource
import okio.Source
import okio.buffer
import tokenmonitor.mobile.core.stream.StatsBaseline
import tokenmonitor.mobile.core.stream.StreamFault
import java.io.IOException
import java.time.Duration

/** Why a stream connection ended. Every end is recoverable by connecting again, sooner or later. */
sealed interface StreamEnd {
    /** The hub or something on the way closed the connection in good order. */
    data object Closed : StreamEnd

    /** An event did not fit what the connection had delivered so far. */
    data class OutOfStep(val fault: StreamFault) : StreamEnd

    /** The hub refused the connection, or it broke or fell silent. */
    data class Failed(val reason: ConnectionResult) : StreamEnd
}

/**
 * One connection to `/api/stats/stream` with its own baseline (AGENTS.md section 5). [run] blocks until the
 * connection ends; [cancel] ends it from any thread, also before it started.
 */
internal class HubStream(private val client: HubClient, silence: Duration) {
    private val call = client.newStreamCall(silence)

    fun cancel() = call.cancel()

    /** Hands every complete state to [onStats], in order and on this thread. */
    fun run(onStats: (JsonObject) -> Unit): StreamEnd = try {
        call.execute().use { response ->
            when {
                !response.isSuccessful -> StreamEnd.Failed(client.failure(client.toHubResponse(response)))
                !response.isEventStream() -> StreamEnd.Failed(ConnectionResult.NotAHub)
                else -> read(response, onStats)
            }
        }
    } catch (e: IOException) {
        broken(e)
    }

    private fun read(response: Response, onStats: (JsonObject) -> Unit): StreamEnd {
        val source = EventLimit(response.body.source(), client.maxBodyBytes)
        val body = source.buffer().asResponseBody(response.body.contentType(), response.body.contentLength())
        val reader = Reader(source, onStats)
        EventSources.processResponse(response.newBuilder().body(body).build(), reader)
        return reader.end
    }

    private fun broken(cause: Throwable?): StreamEnd {
        val kind = (cause as? IOException)?.let(client::failureKind) ?: HubResponse.FailureKind.Network
        return StreamEnd.Failed(ConnectionResult.NetworkFailure(kind))
    }

    private fun Response.isEventStream(): Boolean =
        body.contentType()?.let { it.type == "text" && it.subtype == "event-stream" } == true

    private inner class Reader(private val source: EventLimit, private val onStats: (JsonObject) -> Unit) :
        EventSourceListener() {
        var end: StreamEnd = StreamEnd.Closed
            private set
        private val baseline = StatsBaseline()
        private var delivering = false

        override fun onEvent(eventSource: EventSource, id: String?, type: String?, data: String) {
            source.eventComplete()
            when (val receipt = baseline.receive(type, data)) {
                is StatsBaseline.Receipt.Updated -> {
                    delivering = true
                    onStats(receipt.stats)
                    delivering = false
                }

                StatsBaseline.Receipt.Ignored -> Unit

                is StatsBaseline.Receipt.Refused -> {
                    end = StreamEnd.OutOfStep(receipt.fault)
                    eventSource.cancel()
                }
            }
        }

        /**
         * The library reports everything that goes wrong here, a mistake in [onStats] included, which must not pass
         * for a network failure. A connection cut in the middle of an event arrives as an unchecked exception.
         */
        override fun onFailure(eventSource: EventSource, t: Throwable?, response: Response?) {
            if (delivering && t != null) throw t
            if (end == StreamEnd.Closed) end = broken(t)
        }
    }
}

/** An event over the size limit for one hub response. */
internal class EventTooLargeException : IOException("event too large")

/** Stops an event that grows past [limit]: the SSE reader collects each one in memory before handing it over. */
private class EventLimit(source: Source, private val limit: Long) : ForwardingSource(source) {
    private var sinceLastEvent = 0L

    fun eventComplete() {
        sinceLastEvent = 0
    }

    override fun read(sink: Buffer, byteCount: Long): Long {
        val count = super.read(sink, byteCount)
        if (count > 0) sinceLastEvent += count
        if (sinceLastEvent > limit) throw EventTooLargeException()
        return count
    }
}
