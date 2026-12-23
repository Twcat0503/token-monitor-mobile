package tokenmonitor.mobile.core.update

import java.time.Duration
import java.time.Instant

/** Keeps the automatic check to once a day. */
object DailyCheck {
    private val PAUSE: Duration = Duration.ofDays(1)

    /** A [last] check in the future means that the phone's clock was set back; waiting for it could take years. */
    fun isDue(last: Instant?, now: Instant): Boolean = last == null || last > now || now >= last.plus(PAUSE)
}
