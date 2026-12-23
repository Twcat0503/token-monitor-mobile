package tokenmonitor.mobile.core.hub

import mockwebserver3.MockResponse
import mockwebserver3.MockResponseBody
import okio.BufferedSink
import java.util.concurrent.CountDownLatch

/** One event as the hub writes it. */
internal fun event(name: String, data: String): String =
    listOf("event: $name", "data: $data", "", "").joinToString("\n")

/** Sends [events] and closes the connection. */
internal fun closingStream(vararg events: String): MockResponse = eventStream().body(events.joinToString("")).build()

/** Sends [text] and keeps the connection open without another byte until [finished]. */
internal fun openStream(text: String, finished: CountDownLatch): MockResponse = eventStream().body(
    object : MockResponseBody {
        override val contentLength = -1L

        override fun writeTo(sink: BufferedSink) {
            sink.writeUtf8(text).flush()
            finished.await()
        }
    },
).build()

private fun eventStream() = MockResponse.Builder().code(200).addHeader("Content-Type", "text/event-stream")
