package tokenmonitor.mobile.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import tokenmonitor.mobile.core.cache.SnapshotRecord
import tokenmonitor.mobile.core.hub.HubAddress
import java.time.Instant

internal val Context.refreshDataStore: DataStore<Preferences> by
    preferencesDataStore(name = "refresh", corruptionHandler = startingOver("refresh"))

/** The optional background refresh that keeps widgets current while the app is closed; off by default (ADR-0003). */
data class BackgroundRefresh(
    val enabled: Boolean = false,
    val intervalMinutes: Int = DEFAULT_INTERVAL,
    val unmeteredOnly: Boolean = false,
) {
    companion object {
        val INTERVALS = listOf(15, 30, 60)
        const val DEFAULT_INTERVAL = 30
    }
}

/** The last fetch from the hub with [hubId] (an address digest, as on the saved snapshot) failed at [at]. */
data class RefreshFailure(val hubId: String, val at: Instant) {
    fun isFor(hub: HubAddress): Boolean = hubId == SnapshotRecord.hubId(hub.baseUrl)
}

/** Background refresh settings and the last failed fetch. Nothing here is identity-bearing: the hub is a digest. */
class RefreshStore(private val dataStore: DataStore<Preferences>) {
    val background: Flow<BackgroundRefresh> = dataStore.data
        .map { prefs ->
            BackgroundRefresh(
                enabled = prefs[ENABLED] ?: false,
                intervalMinutes = prefs[INTERVAL]?.takeIf { it in BackgroundRefresh.INTERVALS }
                    ?: BackgroundRefresh.DEFAULT_INTERVAL,
                unmeteredOnly = prefs[UNMETERED] ?: false,
            )
        }
        .distinctUntilChanged()

    val failure: Flow<RefreshFailure?> = dataStore.data
        .map { prefs ->
            val hub = prefs[FAILED_HUB]
            val at = prefs[FAILED_AT]
            if (hub != null && at != null) RefreshFailure(hub, Instant.ofEpochMilli(at)) else null
        }
        .distinctUntilChanged()

    suspend fun setBackground(settings: BackgroundRefresh) {
        dataStore.edit {
            it[ENABLED] = settings.enabled
            it[INTERVAL] = settings.intervalMinutes
            it[UNMETERED] = settings.unmeteredOnly
        }
    }

    /**
     * Marks [hub] as failing since [at], keeping the time of the first failure in a row. Returns whether the mark is
     * new, so callers redraw surfaces only when what they show changes.
     */
    suspend fun recordFailure(hub: HubAddress, at: Instant): Boolean {
        val id = SnapshotRecord.hubId(hub.baseUrl)
        var changed = false
        dataStore.edit {
            if (it[FAILED_HUB] != id || it[FAILED_AT] == null) {
                it[FAILED_HUB] = id
                it[FAILED_AT] = at.toEpochMilli()
                changed = true
            }
        }
        return changed
    }

    /** Returns whether there was a mark to clear. */
    suspend fun clearFailure(): Boolean {
        var changed = false
        dataStore.edit {
            changed = it.contains(FAILED_AT)
            it.remove(FAILED_HUB)
            it.remove(FAILED_AT)
        }
        return changed
    }

    private companion object {
        val ENABLED = booleanPreferencesKey("background_enabled")
        val INTERVAL = intPreferencesKey("background_interval_minutes")
        val UNMETERED = booleanPreferencesKey("background_unmetered_only")
        val FAILED_HUB = stringPreferencesKey("failed_hub")
        val FAILED_AT = longPreferencesKey("failed_at")
    }
}
