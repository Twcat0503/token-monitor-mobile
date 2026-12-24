package tokenmonitor.mobile.ui

import androidx.activity.BackEventCompat
import androidx.compose.runtime.MonotonicFrameClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

private const val FRAME_NANOS = 16_000_000L

@RunWith(AndroidJUnit4::class)
class BackGestureTest {
    private val gesture = BackGesture()
    private var backs = 0

    @Test
    fun aFinishedGestureGoesBackOnce() = runBlocking {
        follow(0f, 0.5f, 1f) { assertTrue(gesture.active) }
        assertEquals(1, backs)
        assertFalse(gesture.active)
        assertTrue(gesture.shows)
    }

    @Test
    fun aCancelledGestureStaysAndLetsThePageGrowBack() = runBlocking {
        val end = runCatching {
            gesture.follow({ backs++ }) { move ->
                move(at(0.6f))
                throw CancellationException("the finger went back to the edge")
            }
        }
        assertTrue(end.isFailure)
        assertEquals(0, backs)
        assertFalse(gesture.active)
        assertTrue(gesture.shows)
        withContext(Frames()) { gesture.release() }
        assertFalse(gesture.shows)
    }

    @Test
    fun theBackButtonLeavesNothingOfTheGestureBefore() = runBlocking {
        follow(0.6f)
        follow { assertFalse(gesture.shows) }
        assertEquals(2, backs)
        assertFalse(gesture.shows)
    }

    private suspend fun follow(vararg progress: Float, atBack: () -> Unit = {}) = gesture.follow(
        onBack = {
            atBack()
            backs++
        },
    ) { move -> progress.forEach { move(at(it)) } }

    private fun at(progress: Float) = BackEventCompat(0f, 0f, progress, BackEventCompat.EDGE_LEFT)

    private class Frames : MonotonicFrameClock {
        private var now = 0L

        override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R {
            yield()
            now += FRAME_NANOS
            return onFrame(now)
        }
    }
}
