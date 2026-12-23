package tokenmonitor.mobile.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class UpdateStoreTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val file = File(context.cacheDir, "update-test.preferences_pb")
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val store = UpdateStore(PreferenceDataStoreFactory.create(scope = scope) { file })

    @After
    fun cleanUp() {
        scope.cancel()
        file.delete()
    }

    @Test
    fun theAutomaticCheckIsOffUntilTurnedOn() = runBlocking {
        assertFalse(store.automatic.first())
        store.setAutomatic(true)
        assertTrue(store.automatic.first())
    }

    @Test
    fun aFoundUpdateIsKeptUntilACheckFindsNone() = runBlocking {
        val at = Instant.parse("2026-01-15T08:00:00Z")
        assertNull(store.lastCheck())

        store.recordCheck(at)
        store.recordFound("{}")
        assertEquals(at, store.lastCheck())
        assertEquals("{}", store.found())

        store.recordFound(null)
        assertNull(store.found())
        assertEquals(at, store.lastCheck())
    }
}
