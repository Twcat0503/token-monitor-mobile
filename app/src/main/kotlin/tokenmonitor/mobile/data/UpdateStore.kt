package tokenmonitor.mobile.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.Instant

internal val Context.updateDataStore: DataStore<Preferences> by
    preferencesDataStore(name = "update", corruptionHandler = startingOver("update"))

/** The automatic update check, off by default, and what the last check found (ADR-0009). */
class UpdateStore(private val dataStore: DataStore<Preferences>) {
    val automatic: Flow<Boolean> = dataStore.data.map { it[AUTOMATIC] ?: false }.distinctUntilChanged()

    suspend fun setAutomatic(enabled: Boolean) {
        dataStore.edit { it[AUTOMATIC] = enabled }
    }

    suspend fun lastCheck(): Instant? = dataStore.data.first()[CHECKED_AT]?.let(Instant::ofEpochMilli)

    /** The newer version's `update.json`, so that it is still on offer after a restart without asking GitHub again. */
    suspend fun found(): String? = dataStore.data.first()[FOUND]

    suspend fun recordCheck(at: Instant) {
        dataStore.edit { it[CHECKED_AT] = at.toEpochMilli() }
    }

    suspend fun recordFound(manifest: String?) {
        dataStore.edit { if (manifest == null) it.remove(FOUND) else it[FOUND] = manifest }
    }

    private companion object {
        val AUTOMATIC = booleanPreferencesKey("automatic")
        val CHECKED_AT = longPreferencesKey("checked_at")
        val FOUND = stringPreferencesKey("found")
    }
}
