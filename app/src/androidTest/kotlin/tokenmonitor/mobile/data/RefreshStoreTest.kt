package tokenmonitor.mobile.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import tokenmonitor.mobile.core.hub.HubAddress
import java.io.File
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class RefreshStoreTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val file = File(context.cacheDir, "refresh-test.preferences_pb")
    private val scopes = mutableListOf<CoroutineScope>()
    private val hub = address("https://hub.example.com")
    private val otherHub = address("https://other.example.com")
    private val first = Instant.parse("2026-01-15T08:00:00Z")

    @After
    fun cleanUp() = runBlocking {
        closeStores()
        file.delete()
        Unit
    }

    @Test
    fun backgroundRefreshIsOffUntilTurnedOn() = runBlocking {
        val store = newStore()

        assertEquals(BackgroundRefresh(), store.background.first())

        store.setBackground(BackgroundRefresh(enabled = true, intervalMinutes = 15, unmeteredOnly = true))

        assertEquals(BackgroundRefresh(true, 15, true), store.background.first())
    }

    @Test
    fun aFailureKeepsTheTimeOfTheFirstInARow() = runBlocking {
        val store = newStore()

        assertTrue(store.recordFailure(hub, first))
        assertFalse(store.recordFailure(hub, first.plusSeconds(60)))

        val failure = assertNotNull(store.failure.first())
        assertEquals(first, failure.at)
        assertTrue(failure.isFor(hub))
        assertFalse(failure.isFor(otherHub))
    }

    @Test
    fun aSuccessClearsTheFailure() = runBlocking {
        val store = newStore()
        store.recordFailure(hub, first)

        assertTrue(store.clearFailure())

        assertNull(store.failure.first())
        assertFalse(store.clearFailure())
    }

    @Test
    fun aFailureForAnotherHubReplacesTheMark() = runBlocking {
        val store = newStore()
        store.recordFailure(hub, first)

        assertTrue(store.recordFailure(otherHub, first.plusSeconds(60)))

        assertTrue(assertNotNull(store.failure.first()).isFor(otherHub))
    }

    @Test
    fun aDamagedFileStartsOverWithTheDefaults() = runBlocking {
        file.writeBytes(byteArrayOf(0x7f, 0x7f, 0x7f))
        val store = newStore()

        assertEquals(BackgroundRefresh(), store.background.first())

        store.setBackground(BackgroundRefresh(enabled = true))
        assertTrue(store.background.first().enabled)
    }

    private fun newStore(): RefreshStore {
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob()).also(scopes::add)
        return RefreshStore(PreferenceDataStoreFactory.create(startingOver("test"), scope = scope) { file })
    }

    /** DataStore allows one active instance per file; a cancelled scope releases it once its job completes. */
    private suspend fun closeStores() {
        scopes.forEach { scope ->
            scope.cancel()
            scope.coroutineContext[Job]?.join()
        }
        scopes.clear()
    }

    private fun address(url: String) = assertIs<HubAddress.Result.Valid>(HubAddress.parse(url)).address
}
