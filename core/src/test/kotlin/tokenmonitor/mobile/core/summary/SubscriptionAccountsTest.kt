package tokenmonitor.mobile.core.summary

import tokenmonitor.mobile.core.format.DisplayCurrency
import tokenmonitor.mobile.core.model.Identity
import tokenmonitor.mobile.core.model.PeriodSummary
import tokenmonitor.mobile.core.model.ProviderLimit
import tokenmonitor.mobile.core.model.Subscription
import tokenmonitor.mobile.core.model.SubscriptionBinding
import tokenmonitor.mobile.core.sample.SampleSnapshot
import tokenmonitor.mobile.core.sample.SampleSubscriptions
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

/** Binding and rollup cases ported from upstream's `tests/shared/subscriptionDisplay.test.js` at the pinned commit. */
class SubscriptionAccountsTest {
    @Test
    fun `a named profile wins over a key that rotated`() {
        val record = record("openrouter", profileName = "work", key = "sha256:old")
        val personal = account("openrouter", key = "sha256:p", name = "personal")
        val work = account("openrouter", key = "sha256:new", name = "work")
        assertSame(work, SubscriptionAccounts.match(record, listOf(personal, work)))
    }

    @Test
    fun `the email binds when the key rotated`() {
        val record = record("claude", key = "sha256:old", email = "user@example.com")
        val other = account("claude", key = "sha256:other", email = "work@example.com")
        val mine = account("claude", key = "sha256:new", email = "User@Example.com")
        assertSame(mine, SubscriptionAccounts.match(record, listOf(other, mine)))
    }

    @Test
    fun `an exact key beats a shared profile name, including a web key or a legacy alias`() {
        val record = record("opencode", profileName = "main", key = "sha256:legacy")
        val first = account("opencode", key = "sha256:a", name = "main")
        val canonical = account("opencode", key = "sha256:b", name = "main")
            .copy(accountKeyAliases = listOf(Identity("sha256:legacy")))
        assertSame(canonical, SubscriptionAccounts.match(record, listOf(first, canonical)))
        val web = account("opencode", key = "sha256:c").copy(webAccountKey = Identity("sha256:legacy"))
        assertSame(web, SubscriptionAccounts.match(record, listOf(first, web)))
    }

    @Test
    fun `Devin follows the organization, never the shared login`() {
        val record = record("devin", profileName = "org_alpha", key = "sha256:old", email = "user@example.com")
        val beta = account("devin", key = "sha256:beta", name = "org_beta", email = "user@example.com")
        val alpha = account("devin", key = "sha256:new", name = "org_alpha", email = "user@example.com")
        assertSame(alpha, SubscriptionAccounts.match(record, listOf(beta, alpha)))
        assertNull(SubscriptionAccounts.match(record, listOf(beta)))
    }

    @Test
    fun `the sole account heals a stale key, two accounts stay unbound, and WorkBuddy never heals`() {
        val record = record("qoder", key = "sha256:stale")
        val fresh = account("qoder", key = "sha256:fresh")
        assertSame(fresh, SubscriptionAccounts.match(record, listOf(fresh)))
        assertNull(SubscriptionAccounts.match(record, listOf(fresh, account("qoder", key = "sha256:b"))))
        assertNull(SubscriptionAccounts.match(record, emptyList()))
        val workbuddy = record("workbuddy", profileName = "Same", key = "saved-c", email = "user@example.com")
        val sibling = account("workbuddy", key = "live-a", name = "Same", email = "user@example.com")
        assertNull(SubscriptionAccounts.match(workbuddy, listOf(sibling)))
    }

    @Test
    fun `a provider's records roll up, and value is usage over what they cost`() {
        val today = LocalDate.parse("2026-08-01")
        val list = listOf(
            record("codex", amountMinor = 2_000),
            record("codex", amountMinor = 2_000),
            record("codex", amountMinor = 2_000),
            record("claude", amountMinor = 10_000),
        )
        val rollup = SubscriptionAccounts.rollup(list, "codex", today, CurrencyRates())
        assertEquals(SubscriptionAccounts.Rollup(3, 60.0), rollup)
        assertEquals(3.0, SubscriptionAccounts.valueMultiple(rollup.monthlyUsd, 180.0))
        assertNull(SubscriptionAccounts.valueMultiple(0.0, 180.0))
        assertNull(SubscriptionAccounts.valueMultiple(20.0, 0.0))
        assertNull(SubscriptionAccounts.valueMultiple(20.0, null))
    }

    @Test
    fun `tools map to their provider, with upstream's named exceptions`() {
        assertEquals("claude", SubscriptionAccounts.providerForTool("Claude"))
        assertEquals("factory", SubscriptionAccounts.providerForTool("droid"))
        assertEquals("deepseek", SubscriptionAccounts.providerForTool("dsh"))
        assertNull(SubscriptionAccounts.providerForTool("gemini"), "a tool with no Limits side")
        val month = PeriodSummary(
            null, null, null, null, null, null,
            clientCosts = mapOf("droid" to 4.0, "factory" to 1.0, "claude" to 9.0),
            models = null,
            modelCosts = null,
        )
        assertEquals(5.0, SubscriptionAccounts.usageUsd(month, "factory"))
        assertNull(SubscriptionAccounts.usageUsd(month, "codex"))
    }

    @Test
    fun `sample records bind to the sample's accounts, except the provider the hub does not report`() {
        val now = Instant.parse("2026-12-07T10:00:00Z")
        val providers = SampleSnapshot.create(now).limits?.providers.orEmpty()
        val list = SampleSubscriptions.create(now.atZone(ZoneOffset.UTC).toLocalDate()).subscriptions
        val bound = list.associate { it.id to SubscriptionAccounts.match(it, providers) }
        assertEquals("Max", bound["sample-claude-max"]?.planLabel)
        assertEquals("Pro", bound["sample-claude-pro"]?.planLabel)
        assertEquals("codex", bound["sample-codex-plus"]?.provider)
        assertEquals("deepseek", bound["sample-deepseek"]?.provider)
        assertNull(bound["sample-cursor"])
    }

    private fun record(
        provider: String,
        profileName: String? = null,
        key: String? = null,
        email: String? = null,
        amountMinor: Long = 2_000,
    ) = Subscription(
        id = "sub",
        provider = provider,
        kind = Subscription.Kind.Subscription,
        binding = SubscriptionBinding(
            profileName?.let(::Identity),
            key?.let(::Identity),
            email?.lowercase()?.let(::Identity),
        ),
        planName = null,
        amountMinor = amountMinor,
        currency = DisplayCurrency.USD,
        interval = Subscription.Interval.Month,
        intervalCount = 1,
        startDate = LocalDate.parse("2026-02-01"),
        topUps = emptyList(),
        autoRenew = true,
        nextRenewalOverride = null,
        endDate = null,
    )

    private fun account(provider: String, key: String, name: String? = null, email: String? = null) = ProviderLimit(
        provider = provider,
        accountKey = Identity(key),
        planLabel = null,
        status = ProviderLimit.STATUS_OK,
        stale = false,
        updatedAt = null,
        windows = emptyList(),
        accountName = name?.let(::Identity),
        accountEmail = email?.let(::Identity),
    )
}
