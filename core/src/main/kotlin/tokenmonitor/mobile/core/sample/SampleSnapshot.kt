package tokenmonitor.mobile.core.sample

import tokenmonitor.mobile.core.model.ComponentMaps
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
import kotlin.math.abs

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

    /**
     * Each tool runs fixed shares of some models and leaves a little unattributed, every model has the same token
     * composition, and model costs are scaled so they add up to the period's cost, as a hub's do.
     */
    private fun period(tokens: Long, cost: Double): PeriodSummary {
        val clients = TOOLS.mapValues { (_, tool) -> (tokens * tool.share).toLong() }
        val byTool = TOOLS.mapValues { (name, tool) -> split(clients.getValue(name), tool.models) }
        val unnamed = clients.mapValues { (name, count) -> count - byTool.getValue(name).values.sum() }
        val models = MODELS.keys.associateWith { name -> byTool.values.sumOf { it[name] ?: 0 } }
            .filterValues { it > 0 }
        val priced = models.entries.sumOf { (name, count) -> count * MODELS.getValue(name) } +
            unnamed.values.sum() * UNNAMED_PRICE
        val weight = if (priced > 0) cost / priced else 0.0
        val modelCost = { name: String, count: Long -> count * MODELS.getValue(name) * weight }
        val toolCosts = byTool.mapValues { (name, runs) ->
            val named = runs.entries.sumOf { (model, count) -> modelCost(model, count) }
            named + unnamed.getValue(name) * UNNAMED_PRICE * weight
        }
        return PeriodSummary(
            totalTokens = tokens,
            costUsd = cost,
            outputTokens = tokens / 20,
            cacheReadTokens = tokens * 3 / 4,
            cacheWriteTokens = tokens / 50,
            clients = clients,
            clientCosts = toolCosts,
            models = models,
            modelCosts = models.mapValues { (name, count) -> modelCost(name, count) },
            unclassifiedTokens = 0,
            tokenComponentsExact = true,
            clientComponents = components(clients),
            modelComponents = components(models),
            clientModels = byTool.mapValues { (_, runs) -> runs.filterValues { it > 0 } },
            clientModelCosts = byTool.mapValues { (_, runs) ->
                runs.mapValues { (name, count) -> modelCost(name, count) }
            },
        )
    }

    /** [total] split by [shares]; when the shares cover it all, rounding leaves nothing unattributed. */
    private fun split(total: Long, shares: Map<String, Double>): Map<String, Long> {
        val counts = shares.mapValues { (_, share) -> (total * share).toLong() }
        if (abs(shares.values.sum() - 1.0) > WHOLE) return counts
        val first = counts.keys.first()
        return counts + (first to counts.getValue(first) + total - counts.values.sum())
    }

    private fun components(totals: Map<String, Long>) = ComponentMaps(
        cacheRead = totals.mapValues { it.value * 3 / 4 },
        cacheWrite = totals.mapValues { it.value / 50 },
        output = totals.mapValues { it.value / 20 },
        unclassified = emptyMap(),
    )

    /** A synthetic tool: its share of the period and the shares of it each model ran; the rest is unattributed. */
    private class Tool(val share: Double, val models: Map<String, Double>)

    private val TOOLS = mapOf(
        "claude" to Tool(0.58, mapOf("model-a" to 0.62, "model-c" to 0.24, "model-e" to 0.09)),
        "codex" to Tool(0.31, mapOf("model-b" to 0.71, "model-a" to 0.29)),
        "opencode" to Tool(0.11, mapOf("model-d" to 0.68, "model-b" to 0.32)),
    )

    /** Relative price of the tokens a tool ran without a model name, so they carry a cost of their own. */
    private const val UNNAMED_PRICE = 1.2
    private const val WHOLE = 1e-9

    /** Relative prices, so ranking by cost reorders the models. */
    private val MODELS = mapOf("model-a" to 1.6, "model-b" to 0.5, "model-c" to 2.2, "model-d" to 0.3, "model-e" to 0.9)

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
