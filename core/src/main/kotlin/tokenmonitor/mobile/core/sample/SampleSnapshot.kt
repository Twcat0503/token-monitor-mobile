package tokenmonitor.mobile.core.sample

import tokenmonitor.mobile.core.live.RateReading
import tokenmonitor.mobile.core.live.RateSource
import tokenmonitor.mobile.core.live.TimedGain
import tokenmonitor.mobile.core.model.ComponentMaps
import tokenmonitor.mobile.core.model.CreditGrant
import tokenmonitor.mobile.core.model.DeviceSummary
import tokenmonitor.mobile.core.model.Identity
import tokenmonitor.mobile.core.model.LimitWindow
import tokenmonitor.mobile.core.model.Limits
import tokenmonitor.mobile.core.model.PeriodSummary
import tokenmonitor.mobile.core.model.Periods
import tokenmonitor.mobile.core.model.ProjectSummary
import tokenmonitor.mobile.core.model.ProviderBalance
import tokenmonitor.mobile.core.model.ProviderLimit
import tokenmonitor.mobile.core.model.SessionSummary
import tokenmonitor.mobile.core.model.StatsSnapshot
import tokenmonitor.mobile.core.model.TimedCounters
import tokenmonitor.mobile.core.summary.Sessions
import tokenmonitor.mobile.core.summary.ShortDigest
import java.time.Duration
import java.time.Instant
import kotlin.math.abs

/**
 * Synthetic data for sample mode and screenshots (AGENTS.md § 7): `device-a` style names, zeroed account
 * hashes, `user@example.com` style addresses, and times relative to [now] so countdowns and staleness look
 * live. One window is critical, one device is stale and one provider has two accounts, the states the screens
 * must handle best. Sessions include a subagent, a background review, one without a title and one outside every
 * project. Money windows cover a spend limit, prepaid grants with and without an expiry, points-free credits and a
 * balance whose meter is derived from this month's spend ([SampleSubscriptions] records costs against them).
 */
@Suppress("MagicNumber")
object SampleSnapshot {
    /** What live mode shows as the latest token rate over sample data: two computers at work, from [at] on. */
    fun reading(at: Instant): RateReading {
        val first = mapOf("model-a" to TimedGain(64_000, 840, 12_000), "model-c" to TimedGain(46_000, 480, 10_000))
        val second = mapOf("model-b" to TimedGain(56_000, 780, 30_000))
        val sources = listOf("device-a" to first, "device-b" to second).map { (name, models) ->
            RateSource(ShortDigest.of(name), Identity(name), models.values.reduce(TimedGain::plus), models)
        }
        return RateReading(sources, at, until = at)
    }

    fun create(now: Instant): StatsSnapshot {
        val today = period(TODAY.tokens, TODAY.cost, pace = 1.1)
        val month = period(MONTH.tokens, MONTH.cost)
        val allTime = period(ALL_TIME.tokens, ALL_TIME.cost, pace = 0.92)
        val todaySessions = sessions(runs(today), TODAY_SESSIONS, now)
        val monthSessions = todaySessions + sessions(outside(runs(month), runs(today)), EARLIER_SESSIONS, now)
        val olderSessions = sessions(
            outside(runs(allTime), runs(month)),
            EARLIER_SESSIONS,
            now.minus(Duration.ofDays(30)),
        )
        return snapshot(
            now,
            Periods(
                today = today.copy(projects = projects(todaySessions.values), sessions = todaySessions),
                month = month.copy(projects = projects(monthSessions.values), sessions = monthSessions),
                allTime = allTime.copy(projects = projects(monthSessions.values + olderSessions.values)),
            ),
        )
    }

    private fun snapshot(now: Instant, periods: Periods) = StatsSnapshot(
        updatedAt = now.minusSeconds(20),
        staleAfterMs = Duration.ofMinutes(10).toMillis(),
        periods = periods,
        limits = Limits(updatedAt = now.minusSeconds(40), providers = providers(now)),
        subscriptionsUpdatedAt = SampleSubscriptions.UPDATED_AT,
        devices = listOf(
            device("device-a", "macOS", now, Duration.ofSeconds(28), stale = false, tokens = 1_210_000, cost = 2.71),
            device("device-b", "Windows", now, Duration.ofSeconds(51), stale = false, tokens = 632_000, cost = 1.41),
            device("device-c", "Linux", now, Duration.ofMinutes(134), stale = true, tokens = 0, cost = 0.0),
        ),
    )

    private fun providers(now: Instant) = listOf(
        provider(
            Account("claude", "Max", "user@example.com", 0),
            now,
            window("session", 82.0, now.plus(Duration.ofMinutes(104)), 300),
            window("weekly", 41.0, now.plus(Duration.ofHours(77)), 10_080),
            spend(used = 2.35, limit = 20.0),
            credits(12.5),
        ).copy(
            balance = ProviderBalance(
                amount = 12.5,
                currency = "USD",
                todaySpend = null,
                weekSpend = null,
                monthSpend = null,
                allTimeSpend = null,
                grants = listOf(
                    CreditGrant(10.0, "USD", now.plus(Duration.ofDays(24)).plus(Duration.ofHours(5))),
                    CreditGrant(2.5, "USD", null),
                ),
            ),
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
        provider(
            Account("deepseek", "", "user@example.com", 3),
            now,
            credits(48.6, currency = "CNY", meter = true),
        ).copy(
            planLabel = null,
            accountEmail = null,
            balance = ProviderBalance(
                amount = 48.6,
                currency = "CNY",
                todaySpend = 1.2,
                weekSpend = 8.4,
                monthSpend = 31.4,
                allTimeSpend = 151.4,
                grants = null,
            ),
        ),
        ProviderLimit("gemini", null, null, ProviderLimit.STATUS_NOT_CONFIGURED, null, null, null),
    )

    /**
     * Each tool runs fixed shares of some models and leaves a little unattributed, every model has the same token
     * composition, and model costs are scaled so they add up to the period's cost, as a hub's do. Each model writes
     * output at its own speed, scaled by [pace] so periods differ, and the period's speed is their duration-weighted
     * mix.
     */
    internal fun period(tokens: Long, cost: Double, pace: Double = 1.0): PeriodSummary {
        val clients = split(tokens, TOOLS.mapValues { (_, tool) -> tool.share })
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
            throughput = timed(models, pace).values.let { all ->
                TimedCounters(
                    timedTokens = all.sumOf { it.timedTokens ?: 0 },
                    timedOutputTokens = all.sumOf { it.timedOutputTokens ?: 0 },
                    timedDurationMs = all.sumOf { it.timedDurationMs ?: 0 },
                )
            },
            throughputReported = true,
            modelThroughput = timed(models, pace),
        )
    }

    private fun timed(models: Map<String, Long>, pace: Double): Map<String, TimedCounters> =
        models.mapValues { (name, count) ->
            val output = count / 20
            TimedCounters(count, output, (output * 1000 / (OUTPUT_SPEEDS.getValue(name) * pace)).toLong())
        }

    /** What one tool ran in a period: its tokens and cost, and its models' tokens and costs. */
    private class Runs(
        val tokens: Long,
        val cost: Double,
        val models: Map<String, Long>,
        val costs: Map<String, Double>,
    )

    private fun runs(summary: PeriodSummary): Map<String, Runs> =
        summary.clients.orEmpty().mapValues { (tool, tokens) ->
            Runs(
                tokens = tokens,
                cost = summary.clientCosts?.get(tool) ?: 0.0,
                models = summary.clientModels?.get(tool).orEmpty(),
                costs = summary.clientModelCosts?.get(tool).orEmpty(),
            )
        }

    /** What each tool ran in [whole] outside [part], a period it contains. */
    private fun outside(whole: Map<String, Runs>, part: Map<String, Runs>): Map<String, Runs> =
        whole.mapValues { (tool, runs) ->
            val inside = part[tool] ?: return@mapValues runs
            Runs(
                tokens = runs.tokens - inside.tokens,
                cost = runs.cost - inside.cost,
                models = runs.models.mapValues { (name, count) -> count - (inside.models[name] ?: 0) },
                costs = runs.costs.mapValues { (name, cost) -> cost - (inside.costs[name] ?: 0.0) },
            )
        }

    /**
     * [specs] filled in with their shares of each tool's [runs]: a session runs its tool's models in the tool's
     * mix, so the sessions add up to the period's tools and models, as a hub's do. A session's tokens are its
     * models' plus its cut of what the tool ran without a model, so its model split never leaves a rounding remainder.
     */
    private fun sessions(runs: Map<String, Runs>, specs: List<Spec>, now: Instant): Map<String, SessionSummary> =
        specs.groupBy { it.tool }.flatMap { (tool, group) ->
            val run = runs.getValue(tool)
            val shares = group.map { it.share }
            val unsplit = portions(run.tokens - run.models.values.sum(), shares)
            val models = run.models.mapValues { (_, count) -> portions(count, shares) }
            group.mapIndexed { index, spec ->
                val counts = models.mapValues { it.value[index] }.filterValues { it > 0 }
                val costs = counts.mapValues { (name, count) ->
                    run.costs.getValue(name) * count / run.models.getValue(name)
                }
                val tokens = counts.values.sum() + unsplit[index]
                spec.key to spec.session(tokens, run.cost * tokens / run.tokens, counts, costs, now)
            }
        }.toMap()

    /** [total] cut by [shares], the last cut taking what rounding leaves. */
    private fun portions(total: Long, shares: List<Double>): List<Long> {
        val head = shares.dropLast(1).map { (total * it).toLong() }
        return head + (total - head.sum())
    }

    /** The hub's rollup of [sessions] by project: what each project's sessions add up to. */
    private fun projects(sessions: Collection<SessionSummary>): Map<String, ProjectSummary> = sessions
        .mapNotNull { session -> Sessions.projectKey(session)?.let { it to session } }
        .groupBy({ it.first }, { it.second })
        .mapValues { (_, members) ->
            ProjectSummary(
                label = members.first().projectLabel,
                tokens = members.sumOf { it.totalTokens ?: 0 },
                costUsd = members.sumOf { it.costUsd ?: 0.0 },
                clients = members.groupBy { it.client.orEmpty() }.mapValues { (_, runs) ->
                    runs.sumOf {
                        it.totalTokens
                            ?: 0
                    }
                },
                models = members.flatMap { it.models.orEmpty().entries }
                    .groupBy({ it.key }, { it.value })
                    .mapValues { (_, counts) -> counts.sum() },
            )
        }

    /**
     * A synthetic session filed under [key] (`tool:id`): its [share] of the tool's tokens (a tool's shares add up to
     * one), when it last ran and for how long, and the session that started it when it is a subagent or review.
     */
    private class Spec(
        val key: String,
        val share: Double,
        val title: String?,
        val project: String?,
        val idle: Duration,
        val length: Duration,
        val messages: Long,
        val context: Long?,
        val parent: String? = null,
        val kind: String? = null,
    ) {
        val tool: String get() = key.substringBefore(':')

        fun session(tokens: Long, cost: Double, models: Map<String, Long>, costs: Map<String, Double>, now: Instant) =
            SessionSummary(
                client = tool,
                title = title?.let(::Identity),
                projectLabel = project?.let(::Identity),
                totalTokens = tokens,
                costUsd = cost,
                inputTokens = tokens - tokens * 3 / 4 - tokens / 50 - tokens / 20,
                outputTokens = tokens / 20,
                cacheReadTokens = tokens * 3 / 4,
                cacheWriteTokens = tokens / 50,
                messageCount = messages,
                startedAt = now.minus(idle).minus(length),
                lastUsedAt = now.minus(idle),
                contextTokens = context,
                contextWindow = context?.let { CONTEXT_WINDOWS[tool] },
                models = models,
                modelCosts = costs,
                latestModel = models.keys.firstOrNull(),
                parentSessionId = parent,
                parentClient = null,
                sessionKind = kind,
            )
    }

    private val CONTEXT_WINDOWS = mapOf("claude" to 200_000L, "codex" to 400_000L)

    private val TODAY_SESSIONS = listOf(
        Spec(
            "claude:s-101",
            0.40,
            "Fix the flaky parser test",
            "demo-app",
            Duration.ofMinutes(4),
            Duration.ofMinutes(48),
            messages = 46,
            context = 118_000,
        ),
        Spec(
            "claude:s-102", 0.12, "Map the parser fixtures", "demo-app",
            Duration.ofMinutes(2), Duration.ofMinutes(14), messages = 9, context = 41_000, parent = "s-101",
        ),
        Spec(
            "claude:s-103",
            0.18,
            null,
            "notes",
            Duration.ofMinutes(95),
            Duration.ofMinutes(22),
            messages = 14,
            context = 36_000,
        ),
        Spec(
            "claude:s-104",
            0.30,
            "Explain the build cache",
            null,
            Duration.ofMinutes(190),
            Duration.ofMinutes(35),
            messages = 20,
            context = 64_000,
        ),
        Spec(
            "codex:s-201",
            0.62,
            "Add the settings screen",
            "demo-app",
            Duration.ofMinutes(26),
            Duration.ofMinutes(70),
            messages = 38,
            context = 151_000,
        ),
        Spec(
            "codex:s-202", 0.14, null, "demo-app", Duration.ofMinutes(21), Duration.ofMinutes(5), messages = 3,
            context = 22_000, parent = "s-201", kind = SessionSummary.KIND_BACKGROUND_REVIEW,
        ),
        Spec(
            "codex:s-203",
            0.24,
            "Tidy the color tokens",
            "website",
            Duration.ofMinutes(140),
            Duration.ofMinutes(31),
            messages = 17,
            context = 58_000,
        ),
        Spec(
            "opencode:s-301",
            1.0,
            "Draft the release notes",
            "website",
            Duration.ofMinutes(58),
            Duration.ofMinutes(25),
            messages = 17,
            context = null,
        ),
    )

    /** Sessions of the month before today; shifted back a month, they also make up all time before this month. */
    private val EARLIER_SESSIONS = listOf(
        Spec(
            "claude:s-091",
            0.45,
            "Plan the widget layouts",
            "demo-app",
            Duration.ofHours(27),
            Duration.ofMinutes(130),
            messages = 120,
            context = 176_000,
        ),
        Spec(
            "claude:s-092",
            0.25,
            "Review the hub client",
            "website",
            Duration.ofHours(53),
            Duration.ofMinutes(64),
            messages = 41,
            context = 97_000,
        ),
        Spec(
            "claude:s-093",
            0.30,
            null,
            "notes",
            Duration.ofHours(75),
            Duration.ofMinutes(40),
            messages = 26,
            context = 70_000,
        ),
        Spec(
            "codex:s-191",
            0.70,
            "Port the stream parser",
            "demo-app",
            Duration.ofHours(30),
            Duration.ofMinutes(95),
            messages = 52,
            context = 233_000,
        ),
        Spec(
            "codex:s-192",
            0.30,
            "Write the setup guide",
            "notes",
            Duration.ofHours(98),
            Duration.ofMinutes(45),
            messages = 22,
            context = 88_000,
        ),
        Spec(
            "opencode:s-291",
            1.0,
            "Sort the changelog",
            "website",
            Duration.ofHours(101),
            Duration.ofMinutes(20),
            messages = 11,
            context = null,
        ),
    )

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

    /** A period's totals; [SampleHistory]'s days add up to today's and all time's. */
    internal class Totals(val tokens: Long, val cost: Double)

    internal val TODAY = Totals(1_842_000, 4.12)
    private val MONTH = Totals(41_230_000, 96.4)
    internal val ALL_TIME = Totals(612_400_000, 1420.75)

    /** Relative price of the tokens a tool ran without a model name, so they carry a cost of their own. */
    private const val UNNAMED_PRICE = 1.2
    private const val WHOLE = 1e-9

    /** Relative prices, so ranking by cost reorders the models. */
    private val MODELS = mapOf("model-a" to 1.6, "model-b" to 0.5, "model-c" to 2.2, "model-d" to 0.3, "model-e" to 0.9)

    /** Output tokens per second, so the models' speeds differ as real ones do. */
    private val OUTPUT_SPEEDS =
        mapOf("model-a" to 38L, "model-b" to 61L, "model-c" to 85L, "model-d" to 52L, "model-e" to 120L)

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

    private fun credits(remaining: Double, currency: String = "USD", meter: Boolean = false) = LimitWindow(
        kind = "billing",
        label = "Credits",
        metric = "credits",
        usedPercent = null,
        remainingPercent = null,
        used = null,
        limit = null,
        remaining = remaining,
        currency = currency,
        showMeter = meter,
        additional = null,
        resetsAt = null,
        windowMinutes = null,
    )

    /** Claude's usage credits with a monthly spend limit set, so the window carries a percentage. */
    private fun spend(used: Double, limit: Double) = LimitWindow(
        kind = "billing",
        label = "Usage credits",
        metric = "spend",
        usedPercent = used / limit * 100,
        remainingPercent = 100 - used / limit * 100,
        used = used,
        limit = limit,
        remaining = null,
        currency = "USD",
        showMeter = null,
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
