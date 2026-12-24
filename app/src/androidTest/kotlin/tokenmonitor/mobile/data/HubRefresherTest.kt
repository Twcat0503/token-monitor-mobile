package tokenmonitor.mobile.data

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import tokenmonitor.mobile.core.hub.ConnectionResult
import tokenmonitor.mobile.core.hub.HubAddress
import tokenmonitor.mobile.core.hub.StatsResult
import tokenmonitor.mobile.core.model.StatsSnapshot
import tokenmonitor.mobile.core.parse.HubParser
import tokenmonitor.mobile.core.parse.ParseResult
import java.io.File
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** What a fetch leaves behind when the hub it asked was removed before it answered. */
@RunWith(AndroidJUnit4::class)
class HubRefresherTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val folder = File(context.cacheDir, "refresher-test")
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val cipher = SecretCipher(alias = "test-refresher")
    private val hubPreferences = PreferenceDataStoreFactory.create(scope = scope) { File(folder, "hub.preferences_pb") }
    private val hubs = HubSettingsStore(hubPreferences, cipher)
    private val snapshots =
        SnapshotStore(DataStoreFactory.create(SnapshotSerializer, scope = scope) { File(folder, "snapshot") })
    private val status =
        RefreshStore(PreferenceDataStoreFactory.create(scope = scope) { File(folder, "refresh.preferences_pb") })
    private var redraws = 0
    private val hub = address("https://hub.example.com")
    private val otherHub = address("https://other.example.com")
    private val at = Instant.parse("2026-01-15T08:00:00Z")
    private val loaded =
        StatsResult.Loaded(assertIs<ParseResult.Success<StatsSnapshot>>(HubParser.parseStats(BODY)).value, BODY)

    @After
    fun cleanUp() {
        scope.cancel()
        cipher.deleteKey()
        folder.deleteRecursively()
    }

    @Test
    fun anAnswerFromTheConfiguredHubIsSaved() = runBlocking {
        hubs.save(hub, null)

        refresher(hubs).record(hub, loaded, at, urgent = false)

        assertEquals(BODY, assertNotNull(snapshots.read(hub)).body)
        assertEquals(1, redraws)
    }

    @Test
    fun nothingOfARemovedHubComesBack() = runBlocking {
        hubs.save(hub, null)
        hubs.clear()

        refresher(hubs).record(hub, loaded, at, urgent = true)
        refresher(hubs).record(hub, StatsResult.Failed(ConnectionResult.HubStopping), at, urgent = true)

        assertNull(snapshots.read(hub))
        assertNull(status.failure.first())
        assertEquals(0, redraws)
    }

    @Test
    fun aHubRemovedWhileItsAnswerIsWrittenLeavesNothing() = runBlocking {
        hubs.save(hub, null)
        val removedAfterTheFirstLook = object : DataStore<Preferences> by hubPreferences {
            override val data: Flow<Preferences> = flow {
                val before = hubPreferences.data.first()
                hubs.clear()
                emit(before)
            }
        }

        refresher(HubSettingsStore(removedAfterTheFirstLook, cipher)).record(hub, loaded, at, urgent = true)

        assertNull(snapshots.read(hub))
        assertEquals(0, redraws)
    }

    @Test
    fun aLateAnswerLeavesTheNextHubsCopyAlone() = runBlocking {
        hubs.save(otherHub, null)
        refresher(hubs).record(otherHub, loaded, at, urgent = false)

        refresher(hubs).record(hub, loaded, at, urgent = false)
        snapshots.clear(of = hub)

        assertNotNull(snapshots.read(otherHub))
        assertEquals(1, redraws)
    }

    private fun refresher(hubs: HubSettingsStore) = HubRefresher(hubs, snapshots, status) { redraws++ }

    private fun address(url: String) = assertIs<HubAddress.Result.Valid>(HubAddress.parse(url)).address

    private companion object {
        const val BODY = """{"staleAfterMs":600000,"periods":{"today":{"totalTokens":5}}}"""
    }
}
