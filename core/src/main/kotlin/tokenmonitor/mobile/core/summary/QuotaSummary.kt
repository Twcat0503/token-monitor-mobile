package tokenmonitor.mobile.core.summary

import tokenmonitor.mobile.core.model.DeviceSummary
import tokenmonitor.mobile.core.model.LimitWindow
import tokenmonitor.mobile.core.model.ProviderLimit
import tokenmonitor.mobile.core.model.StatsSnapshot
import tokenmonitor.mobile.core.prefs.QuotaSort
import tokenmonitor.mobile.core.prefs.ViewPrefs
import java.time.Duration
import java.time.Instant

/**
 * One quota window with the shares the screens draw. Shares are 0..1; null means the hub did not say.
 * [criticalShare] is the user's threshold (Settings), 20 % left unless changed. [windowMinutes] is the window's
 * length, the hub's or a known one ([QuotaSummary.windowMinutes]). [balanceShare] is a balance's display-only meter
 * ([Balances.derivedShare]), set only when the hub sends no percentage; it is never critical.
 */
data class QuotaRow(
    val provider: ProviderLimit,
    val window: LimitWindow,
    val remainingShare: Double?,
    val elapsedShare: Double?,
    val criticalShare: Double = CRITICAL_REMAINING,
    val windowMinutes: Long? = null,
    val balanceShare: Double? = null,
) {
    val usedShare: Double? get() = remainingShare?.let { 1 - it }

    /** At or below [criticalShare] left, a window is shown as critical. */
    val isCritical: Boolean get() = remainingShare != null && remainingShare <= criticalShare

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
     * Providers reported as `notConfigured` are left out unless asked for; accounts and windows the user hid always
     * are.
     */
    fun rows(
        snapshot: StatsSnapshot,
        now: Instant,
        prefs: ViewPrefs = ViewPrefs(),
        includeNotConfigured: Boolean = false,
    ): List<QuotaRow> = snapshot.limits?.providers.orEmpty()
        .filter { (includeNotConfigured || !it.isNotConfigured) && !prefs.isHidden(it) }
        .flatMap { provider -> prefs.shownWindows(provider).map { row(provider, it, now, prefs.criticalShare) } }
        .sortedWith(compareBy(nullsLast()) { it.window.resetsAt })

    /** Configured accounts the user hid in Settings. */
    fun hiddenCount(snapshot: StatsSnapshot, prefs: ViewPrefs): Int =
        snapshot.limits?.providers.orEmpty().count { !it.isNotConfigured && prefs.isHidden(it) }

    /** Windows the user hid in Settings, in accounts that are still shown. */
    fun hiddenWindowCount(snapshot: StatsSnapshot, prefs: ViewPrefs): Int = snapshot.limits?.providers.orEmpty()
        .filter { !it.isNotConfigured && !prefs.isHidden(it) }
        .sumOf { it.windows.orEmpty().size - prefs.shownWindows(it).size }

    /**
     * [rows] in the order the user chose for the all-windows section: by reset time (as [rows] gives them), by
     * least left (windows without a share last), or by provider and then reset time.
     */
    fun sorted(rows: List<QuotaRow>, sort: QuotaSort): List<QuotaRow> = when (sort) {
        QuotaSort.ResetTime -> rows
        QuotaSort.LeastLeft -> rows.sortedWith(compareBy(nullsLast()) { it.remainingShare })
        QuotaSort.Provider -> rows.sortedBy { it.provider.provider.orEmpty() }
    }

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

    /** When [device] last reported: the time the hub recorded, or its age at snapshot time when it sent only that. */
    fun lastSeen(device: DeviceSummary, snapshot: StatsSnapshot): Instant? =
        device.receivedAt ?: device.updatedAt ?: device.ageMs?.let { snapshot.updatedAt?.minusMillis(it) }

    private fun row(provider: ProviderLimit, window: LimitWindow, now: Instant, criticalShare: Double): QuotaRow {
        val minutes = windowMinutes(provider, window)
        return QuotaRow(
            provider = provider,
            window = window,
            remainingShare = remainingPercent(window)?.let { (it / PERCENT).coerceIn(0.0, 1.0) },
            elapsedShare = elapsedShare(window, minutes, now),
            criticalShare = criticalShare,
            windowMinutes = minutes,
            balanceShare = Balances.derivedShare(provider, window),
        )
    }

    /**
     * The hub's `windowMinutes`, else a length known for the provider: Claude's session and weekly windows last
     * 5 hours and 7 days. Upstream's Claude CLI reader sends those lengths, but its OAuth reader sends none
     * (`src/shared/providers/claude/limits.js` at the pinned commit), so without them those meters lose their hand.
     */
    fun windowMinutes(provider: ProviderLimit, window: LimitWindow): Long? =
        window.windowMinutes?.takeIf { it > 0 } ?: when {
            !provider.provider.equals(CLAUDE, ignoreCase = true) -> null
            window.kind == "session" -> CLAUDE_SESSION_MINUTES
            window.kind == "weekly" -> CLAUDE_WEEKLY_MINUTES
            else -> null
        }

    /** `showMeter = false` forbids deriving a meter even when percentages are present. */
    private fun remainingPercent(window: LimitWindow): Double? = when {
        window.showMeter == false -> null
        else -> window.remainingPercent ?: window.usedPercent?.let { PERCENT - it }
    }

    /**
     * Upstream's pace (`limitWindowPaceRemainingPercent`): only a window that resets rather than expires, with a
     * known length, and whose reset lies ahead within one length; otherwise the length or the data is wrong.
     */
    private fun elapsedShare(window: LimitWindow, minutes: Long?, now: Instant): Double? {
        if (window.boundaryKind?.trim()?.lowercase() in NO_PACE_BOUNDARIES) return null
        val resetsAt = window.resetsAt ?: return null
        minutes ?: return null
        val left = Duration.between(now, resetsAt).toMillis().toDouble() / Duration.ofMinutes(minutes).toMillis()
        return if (left in 0.0..1.0) 1 - left else null
    }

    private const val PERCENT = 100.0
    private const val CLAUDE = "claude"
    private const val CLAUDE_SESSION_MINUTES = 5 * 60L
    private const val CLAUDE_WEEKLY_MINUTES = 7 * 24 * 60L
    private val NO_PACE_BOUNDARIES = setOf("expiry", "mixed")
}
