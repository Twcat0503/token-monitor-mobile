package tokenmonitor.mobile.live

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Duration
import java.time.Instant
import java.util.concurrent.Semaphore
import java.util.concurrent.TimeUnit

/** Runs without the exact-alarm permission, as the app does: Android 12 to 13 refuse exact alarms then. */
@RunWith(AndroidJUnit4::class)
class MomentAlarmTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val rings = Semaphore(0)
    private val alarm = MomentAlarm(context, LiveService.check(context)) { rings.release() }

    @After
    fun cancel() = onMain { alarm.cancel() }

    @Test
    fun ringsOnceAtItsTime() {
        val at = Instant.now().plusSeconds(1)
        onMain { alarm.set(at, HOUR_AWAY) }
        assertTrue(rings.tryAcquire(WAIT, TimeUnit.SECONDS))
        assertTrue(!Instant.now().isBefore(at))
        assertTrue(!rings.tryAcquire(1, TimeUnit.SECONDS))
    }

    @Test
    fun aNewTimeReplacesTheOldOne() {
        onMain {
            alarm.set(Instant.now().plusSeconds(1), HOUR_AWAY)
            alarm.set(Instant.now().plusSeconds(2), HOUR_AWAY)
        }
        assertTrue(rings.tryAcquire(WAIT, TimeUnit.SECONDS))
        assertTrue(!rings.tryAcquire(2, TimeUnit.SECONDS))
    }

    @Test
    fun staysSilentOnceCancelled() {
        onMain {
            alarm.set(Instant.now().plusSeconds(1), HOUR_AWAY)
            alarm.cancel()
        }
        assertTrue(!rings.tryAcquire(2, TimeUnit.SECONDS))
        assertEquals(0, rings.availablePermits())
    }

    private fun onMain(block: () -> Unit) = instrumentation.runOnMainSync(block)

    private companion object {
        const val WAIT = 10L
        val HOUR_AWAY: Instant = Instant.now().plus(Duration.ofHours(1))
    }
}
