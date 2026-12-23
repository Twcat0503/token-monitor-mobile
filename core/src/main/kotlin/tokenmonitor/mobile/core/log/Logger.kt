package tokenmonitor.mobile.core.log

enum class LogLevel { Verbose, Debug, Info, Warn, Error }

/** Log areas; the tag is `TMM/<Area>` (AGENTS.md section 8). */
enum class LogArea(val tag: String) {
    App("TMM/App"),
    Hub("TMM/Hub"),
    Storage("TMM/Storage"),
    Stream("TMM/Stream"),
    Surface("TMM/Surface"),
    Update("TMM/Update"),
    Widget("TMM/Widget"),
}

fun interface LogSink {
    fun write(level: LogLevel, tag: String, message: String)
}

/**
 * Filters by level and redacts every message, including throwable text, before it reaches the [sink].
 * Throwables are never handed to the sink as objects, because platform loggers would print their
 * unredacted messages.
 */
class Logger(private val sink: LogSink, val redactor: Redactor, private val minLevel: LogLevel) {
    fun isLoggable(level: LogLevel): Boolean = level >= minLevel

    fun log(level: LogLevel, area: LogArea, message: String, throwable: Throwable? = null) {
        if (!isLoggable(level)) return
        val text = if (throwable == null) message else "$message\n${throwable.stackTraceToString()}"
        sink.write(level, area.tag, redactor.redact(text))
    }
}
