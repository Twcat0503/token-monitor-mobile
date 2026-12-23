package tokenmonitor.mobile.core.live

import java.time.Duration

/**
 * Keeps runs of one job [gap] apart, while the first may start at once. Times are nanoseconds from one monotonic
 * clock.
 */
class Pace(private val gap: Duration) {
    private var last: Long? = null

    /** How long the next run still has to wait. */
    fun waitAt(nanos: Long): Duration {
        val since = nanos - (last ?: return Duration.ZERO)
        return gap.minusNanos(since).coerceAtLeast(Duration.ZERO)
    }

    fun ranAt(nanos: Long) {
        last = nanos
    }

    /** Lets the next run start at once. */
    fun reset() {
        last = null
    }
}
