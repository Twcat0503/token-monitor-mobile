package tokenmonitor.mobile.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import tokenmonitor.mobile.core.hub.HubAddress
import tokenmonitor.mobile.core.log.LogArea
import tokenmonitor.mobile.log.AppLog

internal val Context.hubDataStore: DataStore<Preferences> by
    preferencesDataStore(name = "hub", corruptionHandler = startingOver("hub"))

/** The configured hub. The secret is held decrypted only in memory. */
data class HubSettings(val address: HubAddress, val secret: String?) {
    override fun toString(): String = "HubSettings(address=$address, hasSecret=${secret != null})"
}

/**
 * Persists the hub address in DataStore and the secret encrypted by [SecretCipher]. Every value read or saved
 * is registered with the log redactor so neither can appear in a log line.
 */
class HubSettingsStore(
    private val dataStore: DataStore<Preferences>,
    private val cipher: SecretCipher = SecretCipher(),
) {
    val settings: Flow<HubSettings?> = dataStore.data
        .map(::read)
        .distinctUntilChanged()
        .flowOn(Dispatchers.IO)

    /** The configured address alone. It needs no key, so it is cheap enough to ask for around every write. */
    suspend fun address(): HubAddress? = address(dataStore.data.first())

    suspend fun save(address: HubAddress, secret: String?) = withContext(Dispatchers.IO) {
        val encrypted = secret?.takeIf { it.isNotEmpty() }?.let(cipher::encrypt)
        register(address, secret)
        dataStore.edit { prefs ->
            prefs[HUB_URL] = address.baseUrl
            if (encrypted != null) prefs[SECRET] = encrypted else prefs.remove(SECRET)
        }
    }

    suspend fun clear() = withContext(Dispatchers.IO) {
        dataStore.edit { it.clear() }
        cipher.deleteKey()
    }

    private fun read(prefs: Preferences): HubSettings? {
        val address = address(prefs) ?: return null
        val secret = prefs[SECRET]?.let { encrypted ->
            cipher.decrypt(encrypted).also { if (it == null) AppLog.w(LogArea.Storage, "stored secret unreadable") }
        }
        register(address, secret)
        return HubSettings(address, secret)
    }

    private fun address(prefs: Preferences): HubAddress? =
        (prefs[HUB_URL]?.let(HubAddress::parse) as? HubAddress.Result.Valid)?.address

    private fun register(address: HubAddress, secret: String?) {
        AppLog.redactor.setHub(address.baseUrl)
        AppLog.redactor.setSecret(secret)
    }

    private companion object {
        val HUB_URL = stringPreferencesKey("hub_url")
        val SECRET = stringPreferencesKey("secret_v1")
    }
}
