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
import tokenmonitor.mobile.core.hub.HubAddress
import tokenmonitor.mobile.log.AppLog
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull

@RunWith(AndroidJUnit4::class)
class HubSettingsStoreTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val file = File(context.cacheDir, "hub-settings-test.preferences_pb")
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val cipher = SecretCipher(alias = "test-hub-settings")
    private val store = HubSettingsStore(PreferenceDataStoreFactory.create(scope = scope) { file }, cipher)
    private val address = assertIs<HubAddress.Result.Valid>(HubAddress.parse("https://hub.example.com")).address

    @After
    fun cleanUp() {
        scope.cancel()
        file.delete()
        cipher.deleteKey()
    }

    @Test
    fun savesAndReadsBackWithTheSecretEncryptedAtRest() = runBlocking {
        store.save(address, "synthetic-secret")

        assertEquals(HubSettings(address, "synthetic-secret"), store.settings.first())
        assertFalse("synthetic-secret" in file.readBytes().toString(Charsets.ISO_8859_1))
    }

    @Test
    fun savedValuesAreRedactedFromLogs() = runBlocking {
        store.save(address, "synthetic-secret")

        assertEquals("<hub> <secret>", AppLog.redactor.redact("https://hub.example.com synthetic-secret"))
    }

    @Test
    fun anEmptySecretIsNotStored() = runBlocking {
        store.save(address, "")

        assertNull(store.settings.first()?.secret)
    }

    @Test
    fun clearRemovesEverything() = runBlocking {
        store.save(address, "synthetic-secret")
        store.clear()

        assertNull(store.settings.first())
    }
}
