package tokenmonitor.mobile.ui

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import tokenmonitor.mobile.core.hub.HubClient
import tokenmonitor.mobile.data.DisplaySettingsStore
import tokenmonitor.mobile.data.HubSettings
import tokenmonitor.mobile.data.HubSettingsStore
import tokenmonitor.mobile.data.SecretCipher
import java.io.File
import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Semaphore
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** Against a hub that accepts every secret, but only once it is told to answer. */
@RunWith(AndroidJUnit4::class)
class SetupFlowTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val folder = File(context.cacheDir, "setup-flow-test")
    private val stores = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private val cipher = SecretCipher(alias = "test-setup-flow")
    private val hubStore = HubSettingsStore(preferences("hub"), cipher)
    private val displayStore = DisplaySettingsStore(preferences("display"))
    private val hub = PatientHub()
    private var saved: HubSettings? = null
    private val setup = SetupFlow(scope, hubStore, displayStore, HubClient.defaultHttpClient()) { saved }

    @After
    fun cleanUp() {
        scope.cancel()
        hub.close()
        stores.cancel()
        cipher.deleteKey()
        folder.deleteRecursively()
    }

    @Test
    fun anAcceptedHubIsSaved() = runBlocking {
        test()
        hub.answer()

        withTimeout(5.seconds) { setup.state.first { it.saved } }

        assertEquals("synthetic-secret", assertNotNull(hubStore.settings.first()).secret)
    }

    @Test
    fun leavingThePageDropsATestUnderWay() = runBlocking {
        test()
        assertTrue(hub.asked())

        onMain { setup.leave() }
        hub.answer()
        delay(SETTLE)

        assertNull(hubStore.settings.first())
        assertFalse(setup.state.value.saved)
        assertFalse(setup.state.value.testing)
        assertEquals("", setup.state.value.secret)
    }

    @Test
    fun anEarlierHubIsNotLeftInTheForm() = runBlocking {
        onMain {
            setup.open()
            setup.onAddressChange("https://hub.example.com")
            setup.leave()
            setup.open()
        }

        assertEquals("", setup.state.value.address)
    }

    @Test
    fun openingAgainKeepsWhatWasTyped() = runBlocking {
        onMain {
            setup.open()
            setup.onAddressChange("https://hub.example.com")
            setup.open()
        }

        assertEquals("https://hub.example.com", setup.state.value.address)
    }

    @Test
    fun aSecretThatCannotBeSentIsRefusedBeforeAnyRequest() = runBlocking {
        onMain {
            setup.open()
            setup.onAddressChange(hub.url)
            setup.onSecretChange("synthetic\u200B-secret")

            assertNull(setup.validate())
        }

        assertEquals(SetupOutcome.InvalidSecret, setup.state.value.outcome)
        assertFalse(hub.asked(within = 0))
    }

    private suspend fun test() = onMain {
        setup.open()
        setup.onAddressChange(hub.url)
        setup.onSecretChange(" synthetic-secret ")
        setup.testAndSave(assertNotNull(setup.validate()), localNetworkAllowed = true)
    }

    private fun preferences(name: String) =
        PreferenceDataStoreFactory.create(scope = stores) { File(folder, "$name.preferences_pb") }

    private suspend fun onMain(block: () -> Unit) = withContext(Dispatchers.Main) { block() }

    private class PatientHub {
        private val server = ServerSocket(0, BACKLOG, InetAddress.getByName(LOOPBACK))
        private val answering = CountDownLatch(1)
        private val requests = Semaphore(0)
        val url = "http://$LOOPBACK:${server.localPort}"

        init {
            thread(isDaemon = true) {
                try {
                    while (true) server.accept().use(::serve)
                } catch (_: IOException) {
                    // Closed with the test.
                }
            }
        }

        private fun serve(socket: Socket) {
            val lines = socket.getInputStream().bufferedReader().lineSequence().takeWhile { it.isNotEmpty() }.toList()
            requests.release()
            answering.await()
            val body = if ("/api/health" in lines.first()) HEALTH else SUBSCRIPTIONS
            val head = "HTTP/1.1 200 OK\r\nContent-Type: application/json\r\nConnection: close\r\n"
            socket.getOutputStream().write("${head}Content-Length: ${body.length}\r\n\r\n$body".toByteArray())
        }

        fun asked(within: Long = 5): Boolean = requests.tryAcquire(within, TimeUnit.SECONDS)

        fun answer() = answering.countDown()

        fun close() {
            answer()
            server.close()
        }
    }

    private companion object {
        const val LOOPBACK = "127.0.0.1"
        const val BACKLOG = 5
        const val HEALTH = """{"ok":true,"role":"hub"}"""
        const val SUBSCRIPTIONS = """{"version":1,"subscriptions":[]}"""

        /** Far longer than both answers of the test hub and the save after them take. */
        val SETTLE = 700.milliseconds
    }
}
