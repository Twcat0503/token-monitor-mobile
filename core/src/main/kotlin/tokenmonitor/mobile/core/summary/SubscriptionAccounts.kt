package tokenmonitor.mobile.core.summary

import tokenmonitor.mobile.core.model.PeriodSummary
import tokenmonitor.mobile.core.model.ProviderLimit
import tokenmonitor.mobile.core.model.Subscription
import java.time.LocalDate

/**
 * Which account a recorded subscription belongs to, and what a provider's subscriptions cost against the usage its
 * tools ran, from upstream's `src/shared/subscriptionDisplay.js` and `src/shared/limits/providers.js` at the pinned
 * commit (docs/research/hub-api.md, "`/api/subscriptions`").
 */
object SubscriptionAccounts {
    /** A provider's active records: how many, and what they cost a month together in USD. */
    data class Rollup(val count: Int, val monthlyUsd: Double)

    /**
     * The account [subscription] binds to among [providers]: an exact key, then the email (not for Devin, whose
     * login spans organizations), then a profile name that names exactly one account, then the provider's only
     * account. Keys rotate for some providers, which is why the ladder goes on past a key that misses; WorkBuddy's
     * key is a stable context identity, so a miss there binds nothing.
     */
    fun match(subscription: Subscription, providers: List<ProviderLimit>): ProviderLimit? {
        val accounts = providers.filter { idOf(it.provider) == subscription.provider }
        val binding = subscription.binding
        val devin = subscription.provider == DEVIN
        val key = binding.accountKey?.value
        val email = binding.accountEmail?.value
        val name = binding.profileName?.value
        val byKey = key?.let { wanted -> accounts.firstOrNull { wanted in keysOf(it) } }
        val byEmail = email?.takeUnless { devin }
            ?.let { wanted -> accounts.firstOrNull { it.accountEmail?.value?.trim()?.lowercase() == wanted } }
        val named = name?.let { wanted -> accounts.filter { it.accountName?.value?.trim() == wanted } }.orEmpty()
        return when {
            byKey != null -> byKey
            key != null && subscription.provider == WORKBUDDY -> null
            byEmail != null -> byEmail
            named.size == 1 -> named.single()
            name != null && devin -> null
            else -> accounts.singleOrNull()
        }
    }

    fun rollup(subscriptions: List<Subscription>, provider: String, today: LocalDate, rates: CurrencyRates): Rollup {
        val active = subscriptions.filter { it.provider == provider && Subscriptions.isActive(it, today) }
        return Rollup(active.size, active.sumOf { Subscriptions.monthlyUsd(it, today, rates) })
    }

    /**
     * What [provider]'s tools ran in [month] at API prices, in USD: usage is recorded per tool, never per signed-in
     * account, so this is the provider's whole figure. Null when none of its tools cost anything.
     */
    fun usageUsd(month: PeriodSummary?, provider: String): Double? = month?.clientCosts.orEmpty()
        .filterKeys { providerForTool(it) == provider }
        .values.sum()
        .takeIf { it > 0 }

    /** How many times over the month's usage at API prices covers what was paid; a ratio, never money owed. */
    fun valueMultiple(monthlyUsd: Double, usageUsd: Double?): Double? =
        usageUsd?.takeIf { monthlyUsd > 0 && it > 0 }?.let { it / monthlyUsd }

    /** The Limits provider a tool's tokens belong to: its own id when that is a provider, or a named exception. */
    fun providerForTool(tool: String): String? {
        val id = tool.trim().lowercase()
        return (TOOL_PROVIDERS[id] ?: id).takeIf { it in PROVIDERS }
    }

    private fun idOf(provider: String?): String? = provider?.trim()?.lowercase()

    private fun keysOf(account: ProviderLimit): Set<String> =
        (listOfNotNull(account.accountKey, account.webAccountKey) + account.accountKeyAliases.orEmpty())
            .map { it.value.trim() }
            .filter { it.isNotEmpty() }
            .toSet()

    private const val DEVIN = "devin"
    private const val WORKBUDDY = "workbuddy"

    private val TOOL_PROVIDERS = mapOf(
        "droid" to "factory",
        "zcode" to "zai",
        "qodercn" to "qoder",
        "dsh" to "deepseek",
        "mcode" to "minimax",
    )

    /** Upstream's `LIMIT_PROVIDER_CATALOG` ids at the pinned commit. */
    private val PROVIDERS = setOf(
        "claude", "codex", "opencode", "cursor", "antigravity", "cline", "factory", "kimi", "grok", "copilot", "zed",
        "commandcode", "mimo", "muse", "zai", "zaiteam", "kiro", "workbuddy", "qoder", "deepseek", "devin", "minimax",
        "mistral", "typesafe", "openrouter", "volcengine", "ollama", "trae", "alibaba", "stepfun", "notion", "manus",
        "hark", "opendesign", "thirdparty",
    )
}
