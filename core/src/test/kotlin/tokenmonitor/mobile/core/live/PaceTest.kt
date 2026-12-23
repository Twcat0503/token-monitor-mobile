package tokenmonitor.mobile.core.live

import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals

class PaceTest {
    private val pace = Pace(Duration.ofSeconds(60))

    @Test
    fun `the first run starts at once and the next one waits out the gap`() {
        assertEquals(Duration.ZERO, pace.waitAt(seconds(5)))

        pace.ranAt(seconds(5))

        assertEquals(Duration.ofSeconds(60), pace.waitAt(seconds(5)))
        assertEquals(Duration.ofSeconds(20), pace.waitAt(seconds(45)))
        assertEquals(Duration.ZERO, pace.waitAt(seconds(65)))
        assertEquals(Duration.ZERO, pace.waitAt(seconds(500)))
    }

    @Test
    fun `a steady flow of states runs the job once per gap`() {
        val runs = (0L..600L).count { second ->
            (pace.waitAt(seconds(second)) == Duration.ZERO).also { if (it) pace.ranAt(seconds(second)) }
        }

        assertEquals(11, runs)
    }

    @Test
    fun `a reset lets the next run start at once`() {
        pace.ranAt(seconds(5))
        pace.reset()

        assertEquals(Duration.ZERO, pace.waitAt(seconds(6)))
    }

    private fun seconds(count: Long): Long = Duration.ofSeconds(count).toNanos()
}
