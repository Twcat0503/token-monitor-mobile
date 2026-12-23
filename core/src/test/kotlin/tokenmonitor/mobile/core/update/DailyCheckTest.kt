package tokenmonitor.mobile.core.update

import java.time.Duration
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DailyCheckTest {
    private val now = Instant.parse("2026-01-15T08:00:00Z")

    @Test
    fun `the first check is due and the next one a day later`() {
        assertTrue(DailyCheck.isDue(last = null, now))
        assertFalse(DailyCheck.isDue(now.minus(Duration.ofHours(23)), now))
        assertTrue(DailyCheck.isDue(now.minus(Duration.ofDays(1)), now))
    }

    @Test
    fun `a check in the future does not block the next one`() {
        assertTrue(DailyCheck.isDue(now.plus(Duration.ofDays(400)), now))
    }
}
