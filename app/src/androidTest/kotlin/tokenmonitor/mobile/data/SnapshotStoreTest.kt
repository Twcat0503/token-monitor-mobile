package tokenmonitor.mobile.data

import androidx.datastore.core.DataStoreFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import tokenmonitor.mobile.core.hub.HubAddress
import java.io.File
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull

@RunWith(AndroidJUnit4::class)
class SnapshotStoreTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val file = File(context.cacheDir, "snapshot-test.bin")
    private val scopes = mutableListOf<CoroutineScope>()
    private val hub = address("https://hub.example.com")
    private val otherHub = address("https://other.example.com")
    private val fetchedAt = Instant.parse("2026-01-15T08:00:00Z")
    private val body = """{"staleAfterMs":600000,"periods":{"today":{"totalTokens":5}}}"""

    @After
    fun cleanUp() = runBlocking {
        closeStores()
        file.delete()
        Unit
    }

    @Test
    fun savedResponseReadsBackForTheSameHub() = runBlocking {
        val store = newStore()

        store.save(hub, body, fetchedAt)

        val record = assertNotNull(store.read(hub))
        assertEquals(body, record.body)
        assertEquals(fetchedAt, record.fetchedAt)
        assertEquals(5L, record.snapshot()?.periods?.today?.totalTokens)
    }

    @Test
    fun savedResponseSurvivesANewStoreInstance() = runBlocking {
        newStore().save(hub, body, fetchedAt)
        closeStores()

        assertEquals(body, newStore().read(hub)?.body)
    }

    @Test
    fun aDifferentHubNeverSeesTheSavedResponse() = runBlocking {
        val store = newStore()

        store.save(hub, body, fetchedAt)

        assertNull(store.read(otherHub))
    }

    @Test
    fun modelNamesStayWithTheirHubThroughLaterSaves() = runBlocking {
        val store = newStore()
        val names = """{"revision":2,"value":{"modelAliases":{"model-a":"alpha"}}}"""

        store.saveNames(hub, names)
        assertNull(store.read(hub))

        store.save(hub, body, fetchedAt)
        store.saveNames(hub, names)
        store.save(hub, body, fetchedAt.plusSeconds(60))
        assertEquals(names, store.read(hub)?.namesBody)

        store.save(otherHub, body, fetchedAt)
        assertNull(store.read(otherHub)?.namesBody)
    }

    @Test
    fun clearingRemovesTheSavedResponse() = runBlocking {
        val store = newStore()
        store.save(hub, body, fetchedAt)

        store.clear()

        assertNull(store.read(hub))
        assertEquals(0L, file.length())
    }

    @Test
    fun aDamagedFileReadsAsNothingSaved() = runBlocking {
        file.writeBytes(byteArrayOf(0, 0, 0, 1, 0x7f, 0x7f))

        assertNull(newStore().read(hub))
    }

    private fun newStore(): SnapshotStore {
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob()).also(scopes::add)
        return SnapshotStore(DataStoreFactory.create(SnapshotSerializer, scope = scope) { file })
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
