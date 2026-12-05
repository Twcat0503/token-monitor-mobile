// The one file allowed to call android.util.Log: everything else logs through AppLog (AGENTS.md section 8).
@file:Suppress("ForbiddenImport")

package tokenmonitor.mobile.log

import android.util.Log
import tokenmonitor.mobile.core.log.LogLevel
import tokenmonitor.mobile.core.log.LogSink

internal object AndroidLogSink : LogSink {
    override fun write(level: LogLevel, tag: String, message: String) {
        Log.println(priority(level), tag, message)
    }

    private fun priority(level: LogLevel): Int = when (level) {
        LogLevel.Verbose -> Log.VERBOSE
        LogLevel.Debug -> Log.DEBUG
        LogLevel.Info -> Log.INFO
        LogLevel.Warn -> Log.WARN
        LogLevel.Error -> Log.ERROR
    }
}
