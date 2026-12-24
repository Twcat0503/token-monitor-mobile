package tokenmonitor.mobile.log

import tokenmonitor.mobile.BuildConfig
import tokenmonitor.mobile.core.log.EventBuffer
import tokenmonitor.mobile.core.log.LogArea
import tokenmonitor.mobile.core.log.LogLevel
import tokenmonitor.mobile.core.log.Logger
import tokenmonitor.mobile.core.log.Redactor

/**
 * The app's only logging entry point (ADR-0005). Every message is redacted. [d] and [v] sit behind the
 * compile-time `BuildConfig.DEBUG` constant, so release builds drop the calls and their message lambdas.
 */
object AppLog {
    /** What happened since the app started, for the diagnostics report. */
    val recent = EventBuffer()

    @PublishedApi
    internal val logger = Logger(
        sink = { level, tag, message ->
            AndroidLogSink.write(level, tag, message)
            recent.write(level, tag, message)
        },
        redactor = Redactor(),
        minLevel = if (BuildConfig.DEBUG) LogLevel.Verbose else LogLevel.Info,
    )

    /** Register the hub address, secret and identities here so they are scrubbed from every message. */
    val redactor: Redactor get() = logger.redactor

    inline fun v(area: LogArea, message: () -> String) {
        if (BuildConfig.DEBUG) logger.log(LogLevel.Verbose, area, message())
    }

    inline fun d(area: LogArea, message: () -> String) {
        if (BuildConfig.DEBUG) logger.log(LogLevel.Debug, area, message())
    }

    fun i(area: LogArea, message: String) = logger.log(LogLevel.Info, area, message)

    fun w(area: LogArea, message: String, throwable: Throwable? = null) =
        logger.log(LogLevel.Warn, area, message, throwable)

    fun e(area: LogArea, message: String, throwable: Throwable? = null) =
        logger.log(LogLevel.Error, area, message, throwable)
}
