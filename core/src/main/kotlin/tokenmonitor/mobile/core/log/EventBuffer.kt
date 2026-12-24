package tokenmonitor.mobile.core.log

import java.time.Clock
import java.time.Instant

/** One thing the app logged, already redacted by [Logger]. */
data class LogEvent(val at: Instant, val level: LogLevel, val tag: String, val message: String)

/** The latest events from `INFO` up, in memory only, for a diagnostics report the user asks for (ADR-0005). */
class EventBuffer(private val capacity: Int = CAPACITY, private val clock: Clock = Clock.systemUTC()) : LogSink {
    private val events = ArrayDeque<LogEvent>()

    override fun write(level: LogLevel, tag: String, message: String) {
        if (level < LogLevel.Info) return
        val text = if (message.length > MAX_CHARS) message.take(MAX_CHARS) + "…" else message
        synchronized(events) {
            if (events.size == capacity) events.removeFirst()
            events.addLast(LogEvent(clock.instant(), level, tag, text))
        }
    }

    /** Oldest first. */
    fun events(): List<LogEvent> = synchronized(events) { events.toList() }

    private companion object {
        const val CAPACITY = 200

        /** Enough for a stack trace's own frames. */
        const val MAX_CHARS = 2_000
    }
}
