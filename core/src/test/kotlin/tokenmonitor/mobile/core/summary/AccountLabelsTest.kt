package tokenmonitor.mobile.core.summary

import tokenmonitor.mobile.core.model.Identity
import tokenmonitor.mobile.core.model.LimitWindow
import tokenmonitor.mobile.core.model.ProviderLimit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AccountLabelsTest {
    @Test
    fun `an empty plan label falls back to the account label`() {
        assertEquals("Max", AccountLabels.plan(account(planLabel = "", accountLabel = "Max")))
        assertEquals("Team", AccountLabels.plan(account(planLabel = " Team ", accountLabel = "Max")))
        assertNull(AccountLabels.plan(account(planLabel = " ", accountLabel = "")))
    }

    @Test
    fun `the account is the email, else the account name`() {
        assertEquals("user@example.com", AccountLabels.account(account(email = "user@example.com", name = "user")))
        assertEquals("user", AccountLabels.account(account(email = "", name = "user")))
        assertNull(AccountLabels.account(account()))
    }

    @Test
    fun `the heading joins plan and account and drops blanks and repeats`() {
        assertEquals(
            "Max · user@example.com",
            AccountLabels.full(account(planLabel = "Max", email = "user@example.com")),
        )
        assertEquals("Max", AccountLabels.full(account(planLabel = "Max")))
        assertEquals("max", AccountLabels.full(account(planLabel = "max", name = "Max")))
        assertNull(AccountLabels.full(account(planLabel = "")))
    }

    @Test
    fun `a single account needs no distinguishing tag`() {
        val claude = account(planLabel = "Max", email = "user@example.com")
        val codex = account(provider = "codex", planLabel = "Plus")

        assertNull(AccountLabels.distinguishing(claude, listOf(claude, codex), withAccount = true))
        assertFalse(AccountLabels.hasOtherAccounts(claude, listOf(claude, codex)))
    }

    @Test
    fun `several accounts are told apart by plan, then by account on screens only`() {
        val max = account(planLabel = "Max", email = "user@example.com", key = "a")
        val pro = account(planLabel = "Pro", email = "work@example.com", key = "b")
        val maxToo = account(planLabel = "Max", email = "work@example.com", key = "c")

        assertEquals("Max", AccountLabels.distinguishing(max, listOf(max, pro), withAccount = true))
        assertEquals("Pro", AccountLabels.distinguishing(pro, listOf(max, pro), withAccount = false))
        assertEquals("user@example.com", AccountLabels.distinguishing(max, listOf(max, maxToo), withAccount = true))
        assertEquals("Max", AccountLabels.distinguishing(max, listOf(max, maxToo), withAccount = false))
        assertTrue(AccountLabels.hasOtherAccounts(max, listOf(max, maxToo)))
    }

    @Test
    fun `providers that are not set up do not count as other accounts`() {
        val claude = account(planLabel = "Max")
        val idle = account(status = ProviderLimit.STATUS_NOT_CONFIGURED)

        assertNull(AccountLabels.distinguishing(claude, listOf(claude, idle), withAccount = true))
    }

    @Test
    fun `the fingerprint is stable, short and does not contain the key`() {
        val key = "sha256:" + "0".repeat(64)
        val fingerprint = AccountLabels.fingerprint(account(key = key))

        assertEquals(fingerprint, AccountLabels.fingerprint(account(key = key)))
        assertNotEquals(fingerprint, AccountLabels.fingerprint(account(key = "sha256:" + "0".repeat(63) + "1")))
        assertEquals(16, fingerprint?.length)
        assertFalse(key.contains(fingerprint.orEmpty()))
        assertNull(AccountLabels.fingerprint(account(key = null)))
    }

    @Test
    fun `a window label wins unless it only repeats the kind`() {
        assertEquals("Gemini 5-hour", WindowLabels.explicit(window("session", "Gemini 5-hour")))
        assertEquals("Premium", WindowLabels.explicit(window("billing", "Premium")))
        assertNull(WindowLabels.explicit(window("session", "5-hour")))
        assertNull(WindowLabels.explicit(window("session", "Session")))
        assertNull(WindowLabels.explicit(window("weekly", " weekly ")))
        assertNull(WindowLabels.explicit(window("billing", "Monthly")))
        assertNull(WindowLabels.explicit(window("weekly", "")))
        assertEquals("Weekly", WindowLabels.explicit(window("session", "Weekly")))
    }

    @Suppress("LongParameterList")
    private fun account(
        provider: String = "claude",
        planLabel: String? = null,
        accountLabel: String? = null,
        email: String? = null,
        name: String? = null,
        key: String? = "sha256:" + "0".repeat(64),
        status: String = ProviderLimit.STATUS_OK,
    ) = ProviderLimit(
        provider = provider,
        accountKey = key?.let(::Identity),
        planLabel = planLabel,
        status = status,
        stale = false,
        updatedAt = null,
        windows = null,
        accountLabel = accountLabel?.let(::Identity),
        accountName = name?.let(::Identity),
        accountEmail = email?.let(::Identity),
    )

    private fun window(kind: String, label: String) = LimitWindow(
        kind = kind,
        label = label,
        metric = null,
        usedPercent = null,
        remainingPercent = null,
        used = null,
        limit = null,
        remaining = null,
        currency = null,
        showMeter = null,
        additional = null,
        resetsAt = null,
        windowMinutes = null,
    )
}
