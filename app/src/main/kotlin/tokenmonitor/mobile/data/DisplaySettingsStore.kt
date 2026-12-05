package tokenmonitor.mobile.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import tokenmonitor.mobile.core.format.DisplayCurrency

internal val Context.displayDataStore: DataStore<Preferences> by preferencesDataStore(name = "display")

data class DisplaySettings(
    val currency: DisplayCurrency = DisplayCurrency.USD,
    /** Units of [currency] per US dollar; null uses the built-in rate. */
    val rateOverride: Double? = null,
    val sampleMode: Boolean = false,
    val showNotConfigured: Boolean = false,
)

/** Display preferences. Nothing here is identity-bearing, so it is stored in plain DataStore. */
class DisplaySettingsStore(private val dataStore: DataStore<Preferences>) {
    val settings: Flow<DisplaySettings> = dataStore.data
        .map { prefs ->
            DisplaySettings(
                currency = DisplayCurrency.fromCode(prefs[CURRENCY]),
                rateOverride = prefs[RATE_OVERRIDE]?.takeIf { it.isFinite() && it > 0 },
                sampleMode = prefs[SAMPLE_MODE] ?: false,
                showNotConfigured = prefs[SHOW_NOT_CONFIGURED] ?: false,
            )
        }
        .distinctUntilChanged()

    /** Changing the currency drops a manual rate, which was entered for the previous one. */
    suspend fun setCurrency(currency: DisplayCurrency) {
        dataStore.edit {
            if (it[CURRENCY] != currency.name) it.remove(RATE_OVERRIDE)
            it[CURRENCY] = currency.name
        }
    }

    suspend fun setRateOverride(rate: Double?) {
        dataStore.edit { prefs ->
            rate?.takeIf { it.isFinite() && it > 0 }?.let { prefs[RATE_OVERRIDE] = it } ?: prefs.remove(RATE_OVERRIDE)
        }
    }

    suspend fun setSampleMode(enabled: Boolean) {
        dataStore.edit { it[SAMPLE_MODE] = enabled }
    }

    suspend fun setShowNotConfigured(show: Boolean) {
        dataStore.edit { it[SHOW_NOT_CONFIGURED] = show }
    }

    private companion object {
        val CURRENCY = stringPreferencesKey("currency")
        val RATE_OVERRIDE = doublePreferencesKey("rate_override")
        val SAMPLE_MODE = booleanPreferencesKey("sample_mode")
        val SHOW_NOT_CONFIGURED = booleanPreferencesKey("show_not_configured")
    }
}
