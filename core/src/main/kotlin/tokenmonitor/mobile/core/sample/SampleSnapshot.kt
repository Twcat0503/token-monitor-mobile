package tokenmonitor.mobile.core.sample

import tokenmonitor.mobile.core.model.DeviceSummary
import tokenmonitor.mobile.core.model.Identity
import tokenmonitor.mobile.core.model.LimitWindow
import tokenmonitor.mobile.core.model.Limits
import tokenmonitor.mobile.core.model.PeriodSummary
import tokenmonitor.mobile.core.model.Periods
import tokenmonitor.mobile.core.model.ProviderLimit
import tokenmonitor.mobile.core.model.StatsSnapshot
import java.time.Duration
import java.time.Instant

/**
 * Synthetic data for sample mode and screenshots (AGENTS.md § 7): `device-a` style names, zeroed account
 * hashes, `user@example.com` style addresses, and times relative to [now] so countdowns and staleness look
 * live. One window is critical, one device is stale and one provider has two accounts, the states the screens
 * must handle best.
 */
@Suppress("MagicNumber")
object SampleSnapshot {
    fun create(now: Instant): StatsSnapshot = StatsSnapshot(
        updatedAt = now.minusSeconds(20),
        staleAfterMs = Duration.ofMinutes(10).toMillis(),
        periods = Periods(
            today = period(1_842_000, 4.12),
            month = period(41_230_000, 96.4),
            allTime = period(612_400_000, 1420.75),
        ),
        limits = Limits(
            updatedAt = now.minusSeconds(40),
            providers = listOf(
                provider(
                    Account("claude", "Max", "user@example.com", 0),
                    now,
                    window("session", 82.0, now.plus(Duration.ofMinutes(104)), 300),
                    window("weekly", 41.0, now.plus(Duration.ofHours(77)), 10_080),
                ),
                provider(
                    Account("claude", "Pro", "work@example.com", 1),
                    now,
                    window("session", 55.0, now.plus(Duration.ofMinutes(151)), 300),
                    window("weekly", 70.0, now.plus(Duration.ofHours(118)), 10_080),
                ),
                provider(
                    Account("codex", "Plus", "user@example.com", 2),
                    now,
                    window("session", 34.0, now.plus(Duration.ofMinutes(212)), 300),
                    window("weekly", 12.0, now.plus(Duration.ofHours(131)), 10_080),
                    credits(12.5),
                ),
                ProviderLimit("gemini", null, null, ProviderLimit.STATUS_NOT_CONFIGURED, null, null, null),
            ),
        ),
        devices = listOf(
            device("device-a", "macOS", now, Duration.ofSeconds(28), stale = false, tokens = 1_210_000, cost = 2.71),
            device("device-b", "Windows", now, Duration.ofSeconds(51), stale = false, tokens = 632_000, cost = 1.41),
            device("device-c", "Linux", now, Duration.ofMinutes(134), stale = true, tokens = 0, cost = 0.0),
        ),
    )

    private fun period(tokens: Long, cost: Double) =
        PeriodSummary(tokens, cost, tokens / 20, tokens * 3 / 4, tokens / 50, null, null, null, null)

    /** [index] makes each synthetic account key distinct, as real hubs' hashed keys are. */
    private class Account(val provider: String, val plan: String, val email: String, val index: Int)

    private fun provider(account: Account, now: Instant, vararg windows: LimitWindow) = ProviderLimit(
        provider = account.provider,
        accountKey = Identity("sha256:" + "0".repeat(63) + account.index),
        planLabel = account.plan,
        status = ProviderLimit.STATUS_OK,
        stale = false,
        updatedAt = now.minusSeconds(40),
        windows = windows.toList(),
        accountEmail = Identity(account.email),
    )

    private fun window(kind: String, used: Double, resetsAt: Instant, minutes: Long) = LimitWindow(
        kind = kind,
        label = null,
        metric = null,
        usedPercent = used,
        remainingPercent = 100 - used,
        used = null,
        limit = null,
        remaining = null,
        currency = null,
        showMeter = null,
        additional = null,
        resetsAt = resetsAt,
        windowMinutes = minutes,
    )

    private fun credits(remaining: Double) = LimitWindow(
        kind = "billing",
        label = "Credits",
        metric = "credits",
        usedPercent = null,
        remainingPercent = null,
        used = null,
        limit = null,
        remaining = remaining,
        currency = "USD",
        showMeter = false,
        additional = null,
        resetsAt = null,
        windowMinutes = null,
    )

    @Suppress("LongParameterList")
    private fun device(
        id: String,
        os: String,
        now: Instant,
        age: Duration,
        stale: Boolean,
        tokens: Long,
        cost: Double,
    ) = DeviceSummary(
        deviceId = Identity(id),
        hostname = Identity("$id.local"),
        displayName = null,
        deviceKind = "desktop",
        platform = null,
        osName = os,
        osVersion = null,
        updatedAt = now.minus(age),
        receivedAt = now.minus(age),
        ageMs = age.toMillis(),
        stale = stale,
        periods = Periods(period(tokens, cost), null, null),
    )
}
