package tokenmonitor.mobile.ui

import androidx.datastore.core.DataStoreFactory
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.viewModelScope
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import tokenmonitor.mobile.core.hub.HubAddress
import tokenmonitor.mobile.data.BackgroundRefresh
import tokenmonitor.mobile.data.DisplaySettingsStore
import tokenmonitor.mobile.data.HubSettingsStore
import tokenmonitor.mobile.data.RefreshStore
import tokenmonitor.mobile.data.SecretCipher
import tokenmonitor.mobile.data.SnapshotSerializer
import tokenmonitor.mobile.data.SnapshotStore
import java.io.File
import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Semaphore
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/** Against a hub that takes a request and never answers, which keeps it open until the client gives up. */
@RunWith(AndroidJUnit4::class)
class AppViewModelTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val folder = File(context.cacheDir, "view-model-test")
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val cipher = SecretCipher(alias = "test-view-model")
    private val hubStore = HubSettingsStore(preferences("hub"), cipher)
    private val displayStore = DisplaySettingsStore(preferences("display"))
    private val refreshStore = RefreshStore(preferences("refresh"))
    private val hub = SilentHub()
    private lateinit var viewModel: AppViewModel

    @Before
    fun connect() = runBlocking {
        hubStore.save(assertIs<HubAddress.Result.Valid>(HubAddress.parse(hub.url)).address, null)
        viewModel = onMain {
            AppViewModel(
                hubStore,
                displayStore,
                SnapshotStore(DataStoreFactory.create(SnapshotSerializer, scope = scope) { File(folder, "snapshot") }),
                refreshStore,
                surfaces = {},
                updaterIn = { null },
                scheduleBackground = {},
            ).also { it.startPolling() }
        }
        assertTrue(hub.asked())
    }

    @After
    fun cleanUp() {
        viewModel.viewModelScope.cancel()
        hub.close()
        scope.cancel()
        cipher.deleteKey()
        folder.deleteRecursively()
    }

    @Test
    fun anotherSourceDoesNotWaitForTheRequestUnderWay() = runBlocking {
        displayStore.setSampleMode(true)

        val state = withTimeout(5.seconds) {
            viewModel.state.first { it.source == Source.Sample && it.snapshot != null }
        }
        assertFalse(state.refreshing)
    }

    @Test
    fun comingBackToTheHubAsksItAgain() = runBlocking {
        displayStore.setSampleMode(true)
        withTimeout(5.seconds) { viewModel.state.first { it.source == Source.Sample } }

        displayStore.setSampleMode(false)

        assertTrue(hub.asked())
    }

    @Test
    fun refreshingAndReopeningJoinTheRequestUnderWay() = runBlocking {
        onMain {
            viewModel.refresh()
            viewModel.stopPolling()
            viewModel.startPolling()
        }

        assertFalse(hub.asked(within = 1))
        assertEquals(true, viewModel.state.first().refreshing)
    }

    @Test
    fun anotherSourceKeepsTheBackgroundRefreshSettings() = runBlocking {
        val background = BackgroundRefresh(enabled = true, intervalMinutes = 15, unmeteredOnly = true)
        refreshStore.setBackground(background)
        withTimeout(5.seconds) { viewModel.state.first { it.background == background } }

        displayStore.setSampleMode(true)

        assertEquals(
            background,
            withTimeout(5.seconds) { viewModel.state.first { it.source == Source.Sample } }.background,
        )
    }

    private fun preferences(name: String) =
        PreferenceDataStoreFactory.create(scope = scope) { File(folder, "$name.preferences_pb") }

    private suspend fun <T> onMain(block: () -> T): T = withContext(Dispatchers.Main) { block() }

    private class SilentHub {
        private val server = ServerSocket(0, BACKLOG, InetAddress.getByName(LOOPBACK))
        private val held = CopyOnWriteArrayList<Socket>()
        private val requests = Semaphore(0)
        val url = "http://$LOOPBACK:${server.localPort}"

        init {
            thread(isDaemon = true) {
                try {
                    while (true) {
                        held += server.accept()
                        requests.release()
                    }
                } catch (_: IOException) {
                    // Closed with the test.
                }
            }
        }

        fun asked(within: Long = 5): Boolean = requests.tryAcquire(within, TimeUnit.SECONDS)

        fun close() {
            server.close()
            held.forEach(Socket::close)
        }
    }

    private companion object {
        const val LOOPBACK = "127.0.0.1"
        const val BACKLOG = 5
    }
}
