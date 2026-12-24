package tokenmonitor.mobile.core.prefs

import tokenmonitor.mobile.core.model.Identity
import tokenmonitor.mobile.core.model.LimitWindow
import tokenmonitor.mobile.core.model.Limits
import tokenmonitor.mobile.core.model.Periods
import tokenmonitor.mobile.core.model.ProviderLimit
import tokenmonitor.mobile.core.model.StatsSnapshot
import tokenmonitor.mobile.core.summary.AccountLabels
import tokenmonitor.mobile.core.summary.QuotaSummary
import tokenmonitor.mobile.core.surface.SurfaceReading
import tokenmonitor.mobile.core.surface.WindowReading
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ViewPrefsTest {
    private val now = Instant.parse("2026-01-15T08:00:00Z")
    private val max = account("a", plan = "Max", email = "user@example.com", remaining = 15.0)
    private val pro = account("b", plan = "Max", email = "work@example.com", remaining = 25.0)
    private val maxRef = AccountLabels.ref(max)!!
    private val proRef = AccountLabels.ref(pro)!!

    @Test
    fun `refs name the provider and a digest, never the account key`() {
        assertTrue(maxRef.startsWith("claude:"))
        assertFalse(maxRef.contains("sha256:a"))
        assertEquals(maxRef, AccountLabels.ref(max.copy(planLabel = "Pro")))
        assertEquals("claude", AccountLabels.ref(max.copy(accountKey = null)))
    }

    @Test
    fun `a nickname and plan replace the hub's on screens and surfaces`() {
        val prefs = ViewPrefs().with(maxRef, AccountChoice(nickname = "Work", plan = "Max 20x"))

        assertEquals("Max 20x · Work", AccountLabels.full(max, prefs))
        assertEquals(
            "Work",
            AccountLabels.distinguishing(
                max,
                listOf(max, pro),
                prefs.with(proRef, AccountChoice(plan = "Max 20x")),
                onSurface = true,
            ),
        )
        assertEquals(
            "work@example.com",
            AccountLabels.distinguishing(pro, listOf(max, pro), prefs.with(proRef, AccountChoice(plan = "Max 20x"))),
        )
    }

    @Test
    fun `surfaces never get the hub's email, whatever the note`() {
        assertEquals("Max", AccountLabels.distinguishing(max, listOf(max, pro), ViewPrefs(), onSurface = true))
        assertNull(AccountLabels.account(max, ViewPrefs(), onSurface = true))
    }

    @Test
    fun `the note decides how much of the account shows`() {
        val nicknamed = ViewPrefs().with(proRef, AccountChoice(nickname = "Side"))

        assertEquals("Max · user@example.com", AccountLabels.full(max, nicknamed))
        assertEquals("Max", AccountLabels.full(max, nicknamed.copy(note = AccountNote.PlanAndNickname)))
        assertEquals("Max · Side", AccountLabels.full(pro, nicknamed.copy(note = AccountNote.PlanAndNickname)))
        assertEquals("Max", AccountLabels.full(pro, nicknamed.copy(note = AccountNote.PlanOnly)))
    }

    @Test
    fun `hidden accounts leave rows, tags and the tightest window`() {
        val prefs = ViewPrefs().with(maxRef, AccountChoice(hidden = true))
        val snapshot = snapshot(max, pro)

        val rows = QuotaSummary.rows(snapshot, now, prefs)
        assertEquals(listOf(pro), rows.map { it.provider })
        assertEquals(1, QuotaSummary.hiddenCount(snapshot, prefs))
        assertNull(AccountLabels.distinguishing(pro, listOf(max, pro), prefs))
        val shown = assertIs<WindowReading.Shown>(SurfaceReading.window(snapshot, null, now, prefs))
        assertEquals(pro, shown.row.provider)
    }

    @Test
    fun `a hidden window leaves its account's rows but not the account`() {
        val weekly = max.windows!!.single().copy(kind = "weekly", label = "All models")
        val account = max.copy(windows = max.windows!! + weekly)
        val prefs = ViewPrefs().with(maxRef, AccountChoice(hiddenWindows = setOf(AccountChoice.windowRef(weekly))))
        val snapshot = snapshot(account)

        assertEquals(listOf("session"), QuotaSummary.rows(snapshot, now, prefs).map { it.window.kind })
        assertEquals(1, QuotaSummary.hiddenWindowCount(snapshot, prefs))
        assertEquals(0, QuotaSummary.hiddenCount(snapshot, prefs))
        assertEquals(
            0,
            QuotaSummary.hiddenWindowCount(snapshot, ViewPrefs().with(maxRef, AccountChoice(hidden = true))),
        )
    }

    @Test
    fun `the critical threshold follows the setting`() {
        val snapshot = snapshot(max, pro)

        assertEquals(listOf(true, false), QuotaSummary.rows(snapshot, now).map { it.isCritical })
        assertEquals(
            listOf(true, true),
            QuotaSummary.rows(snapshot, now, ViewPrefs(criticalPercent = 30)).map { it.isCritical },
        )
        assertEquals(
            listOf(false, false),
            QuotaSummary.rows(snapshot, now, ViewPrefs(criticalPercent = 10)).map { it.isCritical },
        )
        assertEquals(20, ViewPrefs.criticalPercentOrDefault(15))
        assertEquals(20, ViewPrefs.criticalPercentOrDefault(null))
    }

    @Test
    fun `choices survive encoding, defaults are dropped and junk reads as nothing`() {
        val accounts = mapOf(
            maxRef to AccountChoice(nickname = "Work", plan = "Max 20x"),
            proRef to AccountChoice(hidden = true, hiddenWindows = setOf("weekly/All models", "session/")),
            "claude:empty" to AccountChoice(nickname = " "),
        )

        val decoded = AccountChoicesCodec.decode(AccountChoicesCodec.encode(accounts))
        assertEquals(mapOf(maxRef to accounts.getValue(maxRef), proRef to accounts.getValue(proRef)), decoded)
        assertEquals(emptyMap(), AccountChoicesCodec.decode("not json"))
        assertEquals(emptyMap(), AccountChoicesCodec.decode(null))
        assertEquals(
            mapOf("x" to AccountChoice(hidden = true)),
            AccountChoicesCodec.decode("""{"x":{"hidden":true},"y":3}"""),
        )
        assertEquals(
            emptyMap(),
            ViewPrefs().with(maxRef, AccountChoice(nickname = "Work")).with(maxRef, AccountChoice()).accounts,
        )
    }

    private fun account(key: String, plan: String, email: String, remaining: Double) = ProviderLimit(
        provider = "claude",
        accountKey = Identity("sha256:$key"),
        planLabel = plan,
        status = ProviderLimit.STATUS_OK,
        stale = false,
        updatedAt = now,
        windows = listOf(
            LimitWindow(
                kind = "session",
                label = null,
                metric = null,
                usedPercent = null,
                remainingPercent = remaining,
                used = null,
                limit = null,
                remaining = null,
                currency = null,
                showMeter = null,
                additional = null,
                resetsAt = now.plusSeconds(remaining.toLong() * 60),
                windowMinutes = null,
            ),
        ),
        accountEmail = Identity(email),
    )

    private fun snapshot(vararg providers: ProviderLimit) = StatsSnapshot(
        updatedAt = now,
        staleAfterMs = null,
        periods = Periods(null, null, null),
        limits = Limits(now, providers.toList()),
        devices = null,
    )
}
