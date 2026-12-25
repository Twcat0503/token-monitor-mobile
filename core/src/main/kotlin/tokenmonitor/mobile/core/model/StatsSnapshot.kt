package tokenmonitor.mobile.core.model

import java.time.Instant

/**
 * The subset of `GET /api/stats` the app reads (docs/research/hub-api.md).
 * `null` always means "not sent or not readable", never zero.
 */
data class StatsSnapshot(
    val updatedAt: Instant?,
    val staleAfterMs: Long?,
    val periods: Periods,
    val limits: Limits?,
    val devices: List<DeviceSummary>?,
    val breakdowns: Breakdowns? = null,
    /** Changes whenever the hub's aggregate History does; a signal to read `/api/history` again. */
    val historyRevision: String? = null,
    /** The shared subscription list's `updatedAt`, `""` before it is first written; absent means no news. */
    val subscriptionsUpdatedAt: String? = null,
    /** The shared model names' revision, `0` before they are first shared; absent from hubs without them. */
    val modelNamesRevision: Long? = null,
)

/**
 * Where the hub says a period's project or session breakdown is incomplete: [projectsIncomplete] for all time,
 * [periodProjectsOmitted] and [sessionDetailsOmitted] per period name (`today`, `month`), as omitted row counts.
 */
data class Breakdowns(
    val projectsIncomplete: Boolean?,
    val periodProjectsOmitted: Map<String, Long>?,
    val sessionDetailsOmitted: Map<String, Long>?,
)

data class Periods(val today: PeriodSummary?, val month: PeriodSummary?, val allTime: PeriodSummary?)

/**
 * One period's usage. [tokenComponentsExact] is the hub's `capabilities.tokenComponents`: `true` when every
 * token of the period was classified, `false` when part of it has only a total.
 */
data class PeriodSummary(
    val totalTokens: Long?,
    val costUsd: Double?,
    val outputTokens: Long?,
    val cacheReadTokens: Long?,
    val cacheWriteTokens: Long?,
    val clients: Map<String, Long>?,
    val clientCosts: Map<String, Double>?,
    val models: Map<String, Long>?,
    val modelCosts: Map<String, Double>?,
    val unclassifiedTokens: Long? = null,
    val tokenComponentsExact: Boolean? = null,
    val clientComponents: ComponentMaps? = null,
    val modelComponents: ComponentMaps? = null,
    val clientModels: Map<String, Map<String, Long>>? = null,
    val clientModelCosts: Map<String, Map<String, Double>>? = null,
    val projects: Map<String, ProjectSummary>? = null,
    val sessions: Map<String, SessionSummary>? = null,
    val throughput: TimedCounters? = null,
    val throughputReported: Boolean? = null,
    val modelThroughput: Map<String, TimedCounters>? = null,
) {
    /** Project keys are canonical workspace labels, so only the counts of projects and sessions are printed. */
    override fun toString(): String =
        "PeriodSummary(totalTokens=$totalTokens, costUsd=$costUsd, clients=$clients, models=$models, " +
            "projects=${projects?.size}, sessions=${sessions?.size})"
}

/**
 * Throughput counters (docs/research/hub-api.md, "Output speed"): raw sums over timed messages, divided only at
 * display. [PeriodSummary.throughputReported] is the hub's `capabilities.throughput`.
 */
data class TimedCounters(val timedTokens: Long?, val timedOutputTokens: Long?, val timedDurationMs: Long?)

/** One workspace's usage in a period, keyed in [PeriodSummary.projects] by its canonical project key. */
data class ProjectSummary(
    val label: Identity?,
    val tokens: Long?,
    val costUsd: Double?,
    val clients: Map<String, Long>?,
    val models: Map<String, Long>?,
)

/**
 * One tool session's usage in a period, keyed in [PeriodSummary.sessions] by `client:sessionId`. [title] and
 * [projectLabel] are identity-bearing. A subagent or review session names the session that started it with
 * [parentSessionId], in [parentClient]'s id space when set. [contextWindow] `0` means no reading. [turnEnded]: the tool
 * has finished what it was asked; null when it does not say. [waitingForInput]: its question waits for an answer.
 */
data class SessionSummary(
    val client: String?,
    val title: Identity?,
    val projectLabel: Identity?,
    val totalTokens: Long?,
    val costUsd: Double?,
    val inputTokens: Long?,
    val outputTokens: Long?,
    val cacheReadTokens: Long?,
    val cacheWriteTokens: Long?,
    val messageCount: Long?,
    val startedAt: Instant?,
    val lastUsedAt: Instant?,
    val contextTokens: Long?,
    val contextWindow: Long?,
    val models: Map<String, Long>?,
    val modelCosts: Map<String, Double>?,
    val latestModel: String?,
    val parentSessionId: String?,
    val parentClient: String?,
    val sessionKind: String?,
    val turnEnded: Boolean? = null,
    val waitingForInput: Boolean? = null,
) {
    val isBackgroundReview: Boolean get() = sessionKind == KIND_BACKGROUND_REVIEW

    companion object {
        const val KIND_BACKGROUND_REVIEW = "background-review"
    }
}

/**
 * Token components per tool (`clientCacheReads`, …) or per model (`modelCacheReads`, …). The hub keeps only
 * positive counts, so a map that is present but lacks a name means none for that name; a missing map is unknown.
 */
data class ComponentMaps(
    val cacheRead: Map<String, Long>?,
    val cacheWrite: Map<String, Long>?,
    val output: Map<String, Long>?,
    val unclassified: Map<String, Long>?,
)

data class Limits(val updatedAt: Instant?, val providers: List<ProviderLimit>?)

/**
 * One provider account's limits. [accountLabel], [accountName], [accountEmail], [webAccountKey] and
 * [accountKeyAliases] are identity-bearing (docs/research/hub-api.md): screens may show the first three, persistent
 * surfaces and logs never do; the keys only bind a recorded subscription to its account.
 */
data class ProviderLimit(
    val provider: String?,
    val accountKey: Identity?,
    val planLabel: String?,
    val status: String?,
    val stale: Boolean?,
    val updatedAt: Instant?,
    val windows: List<LimitWindow>?,
    val accountLabel: Identity? = null,
    val accountName: Identity? = null,
    val accountEmail: Identity? = null,
    val balance: ProviderBalance? = null,
    val webAccountKey: Identity? = null,
    val accountKeyAliases: List<Identity>? = null,
) {
    val isNotConfigured: Boolean get() = status == STATUS_NOT_CONFIGURED

    companion object {
        const val STATUS_OK = "ok"
        const val STATUS_NOT_CONFIGURED = "notConfigured"
    }
}

/**
 * One quota window. Percentage windows carry `usedPercent` / `remainingPercent`; `credits` and `spend`
 * metrics carry absolute amounts in `currency` and may set `showMeter = false`. [boundaryKind] says whether
 * [resetsAt] is a reset (`reset`, also when absent), an expiry (`expiry`) or both (`mixed`).
 */
data class LimitWindow(
    val kind: String?,
    val label: String?,
    val metric: String?,
    val usedPercent: Double?,
    val remainingPercent: Double?,
    val used: Double?,
    val limit: Double?,
    val remaining: Double?,
    val currency: String?,
    val showMeter: Boolean?,
    val additional: Boolean?,
    val resetsAt: Instant?,
    val windowMinutes: Long?,
    val boundaryKind: String? = null,
)

/**
 * A provider's native-currency balance block (docs/research/hub-api.md, "Credits, balances and spend"): [amount] is
 * spendable money or points in [currency], the spends are what left it in each period, and [grants] are Claude's
 * prepaid credit grants, soonest expiry first.
 */
data class ProviderBalance(
    val amount: Double?,
    val currency: String?,
    val todaySpend: Double?,
    val weekSpend: Double?,
    val monthSpend: Double?,
    val allTimeSpend: Double?,
    val grants: List<CreditGrant>?,
)

/** One prepaid credit grant; [expiresAt] null means it does not expire. */
data class CreditGrant(val amount: Double?, val currency: String?, val expiresAt: Instant?)

data class DeviceSummary(
    val deviceId: Identity?,
    val hostname: Identity?,
    val displayName: Identity?,
    val deviceKind: String?,
    val platform: String?,
    val osName: String?,
    val osVersion: String?,
    val updatedAt: Instant?,
    val receivedAt: Instant?,
    val ageMs: Long?,
    val stale: Boolean?,
    val periods: Periods?,
) {
    /** Upstream's resolver: first non-blank of `displayName`, `deviceId`, `hostname`. */
    val label: Identity? get() = listOf(displayName, deviceId, hostname).firstOrNull { !it?.value.isNullOrBlank() }
}
