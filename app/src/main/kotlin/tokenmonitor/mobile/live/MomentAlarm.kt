package tokenmonitor.mobile.live

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import java.time.Instant

/**
 * Runs [onTime] at a clock time, on the main thread, and wakes a sleeping phone for it: a delay stands still while
 * the phone sleeps. A listener alarm is gone with the process, but waits while the phone is in Doze. [atEnd] gets
 * through Doze, though Android may send it late by three quarters of the time that was left, so a session on a
 * sleeping phone ends too.
 */
internal class MomentAlarm(context: Context, private val atEnd: PendingIntent, private val onTime: () -> Unit) {
    private val alarms = context.getSystemService(AlarmManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private var moment: Instant? = null
    private var last: Instant? = null
    private val listener = AlarmManager.OnAlarmListener { arrive() }
    private val delayed = Runnable { arrive() }

    /**
     * Android 12 to 13 throw at an exact alarm without a permission the user would have to grant, even for a
     * listener (docs/research/persistent-display.md section 2).
     */
    private val exact: Boolean
        get() = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            Build.VERSION.SDK_INT > Build.VERSION_CODES.TIRAMISU ||
            alarms.canScheduleExactAlarms()

    fun set(at: Instant, end: Instant) {
        if (end != last) alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, end.toEpochMilli(), atEnd)
        last = end
        if (at == moment) return
        forget()
        moment = at
        val time = at.toEpochMilli()
        if (exact) {
            alarms.setExact(AlarmManager.RTC_WAKEUP, time, TAG, listener, null)
        } else {
            // On time while the phone is awake; the alarm, minutes late at worst, for when it slept.
            handler.postDelayed(delayed, time - System.currentTimeMillis())
            alarms.set(AlarmManager.RTC_WAKEUP, time, TAG, listener, null)
        }
    }

    fun cancel() {
        forget()
        alarms.cancel(atEnd)
    }

    private fun arrive() {
        forget()
        onTime()
    }

    private fun forget() {
        moment = null
        handler.removeCallbacks(delayed)
        alarms.cancel(listener)
    }

    private companion object {
        const val TAG = "live-mode"
    }
}
