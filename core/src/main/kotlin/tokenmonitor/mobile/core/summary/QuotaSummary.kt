package tokenmonitor.mobile.core.summary

import tokenmonitor.mobile.core.model.DeviceSummary
import tokenmonitor.mobile.core.model.LimitWindow
import tokenmonitor.mobile.core.model.ProviderLimit
import tokenmonitor.mobile.core.model.StatsSnapshot
import java.time.Duration
import java.time.Instant

/** One quota window with the shares the screens draw. Shares are 0..1; null means the hub did not say. */
data class QuotaRow(
    val provider: ProviderLimit,
    val window: LimitWindow,
    val remainingShare: Double?,
    val elapsedShare: Double?,
) {
    val usedShare: Double? get() = remainingShare?.let { 1 - it }

    /** At or below this share left, a window is shown as critical (the user's "over 80% used"). */
    val isCritical: Boolean get() = remainingShare != null && remainingShare <= CRITICAL_REMAINING

    /** Used faster than the window's time has passed. */
    val isAheadOfPace: Boolean get() = usedShare?.let { used -> elapsedShare?.let { used > it } } == true

    companion object {
        const val CRITICAL_REMAINING = 0.2
    }
}

data class DeviceHealth(val total: Int, val stale: List<DeviceSummary>, val unknown: Int) {
    val fresh: Int get() = total - stale.size - unknown
}

object QuotaSummary {
    /**
     * Every window of every configured provider, soonest reset first; windows without a reset time go last.
     * Providers reported as `notConfigured` are left out unless asked for.
     */
    fun rows(snapshot: StatsSnapshot, now: Instant, includeNotConfigured: Boolean = false): List<QuotaRow> =
        snapshot.limits?.providers.orEmpty()
            .filter { includeNotConfigured || !it.isNotConfigured }
            .flatMap { provider -> provider.windows.orEmpty().map { row(provider, it, now) } }
            .sortedWith(compareBy(nullsLast()) { it.window.resetsAt })

    /** The window with the least share left, ignoring separately metered extra buckets. */
    fun tightest(rows: List<QuotaRow>): QuotaRow? = rows
        .filter { it.remainingShare != null && it.window.additional != true }
        .minByOrNull { it.remainingShare ?: 1.0 }

    fun notConfiguredCount(snapshot: StatsSnapshot): Int =
        snapshot.limits?.providers.orEmpty().count { it.isNotConfigured }

    /** Staleness comes from the hub's own `stale` flag; devices without one are counted as unknown. */
    fun devices(snapshot: StatsSnapshot): DeviceHealth {
        val devices = snapshot.devices.orEmpty()
        return DeviceHealth(
            total = devices.size,
            stale = devices.filter { it.stale == true },
            unknown = devices.count { it.stale == null },
        )
    }

    private fun row(provider: ProviderLimit, window: LimitWindow, now: Instant) = QuotaRow(
        provider = provider,
        window = window,
        remainingShare = remainingPercent(window)?.let { (it / PERCENT).coerceIn(0.0, 1.0) },
        elapsedShare = elapsedShare(window, now),
    )

    /** `showMeter = false` forbids deriving a meter even when percentages are present. */
    private fun remainingPercent(window: LimitWindow): Double? = when {
        window.showMeter == false -> null
        else -> window.remainingPercent ?: window.usedPercent?.let { PERCENT - it }
    }

    private fun elapsedShare(window: LimitWindow, now: Instant): Double? {
        val resetsAt = window.resetsAt ?: return null
        val minutes = window.windowMinutes?.takeIf { it > 0 } ?: return null
        val left = Duration.between(now, resetsAt).toMillis().toDouble() / Duration.ofMinutes(minutes).toMillis()
        return (1 - left).coerceIn(0.0, 1.0)
    }

    private const val PERCENT = 100.0
}
