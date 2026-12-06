package tokenmonitor.mobile.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import tokenmonitor.mobile.core.format.DisplayCurrency
import tokenmonitor.mobile.core.prefs.AccountChoice
import tokenmonitor.mobile.core.prefs.AccountChoicesCodec
import tokenmonitor.mobile.core.prefs.AccountNote
import tokenmonitor.mobile.core.prefs.ViewPrefs

internal val Context.displayDataStore: DataStore<Preferences> by preferencesDataStore(name = "display")

data class DisplaySettings(
    val currency: DisplayCurrency = DisplayCurrency.USD,
    /** Units of [currency] per US dollar; null uses the built-in rate. */
    val rateOverride: Double? = null,
    val sampleMode: Boolean = false,
    val showNotConfigured: Boolean = false,
    /** Account nicknames, plans and visibility, the account note and the critical threshold. */
    val view: ViewPrefs = ViewPrefs(),
) {
    /** Whether widgets would draw [other] differently: amounts, account notes, hidden accounts or the threshold. */
    fun drawnDifferently(other: DisplaySettings): Boolean =
        currency != other.currency || rateOverride != other.rateOverride || view != other.view
}

/**
 * Display preferences, in plain DataStore. Account choices are keyed by provider id and a one-way digest of the
 * account key (`AccountLabels.ref`), never the key; nicknames and plans are what the user typed.
 */
class DisplaySettingsStore(private val dataStore: DataStore<Preferences>) {
    val settings: Flow<DisplaySettings> = dataStore.data
        .map { prefs ->
            DisplaySettings(
                currency = DisplayCurrency.fromCode(prefs[CURRENCY]),
                rateOverride = prefs[RATE_OVERRIDE]?.takeIf { it.isFinite() && it > 0 },
                sampleMode = prefs[SAMPLE_MODE] ?: false,
                showNotConfigured = prefs[SHOW_NOT_CONFIGURED] ?: false,
                view = ViewPrefs(
                    accounts = AccountChoicesCodec.decode(prefs[ACCOUNTS]),
                    note =
                    AccountNote.entries.firstOrNull {
                        it.name == prefs[ACCOUNT_NOTE]
                    } ?: AccountNote.PlanAndAccount,
                    criticalPercent = ViewPrefs.criticalPercentOrDefault(prefs[CRITICAL_PERCENT]),
                ),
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

    suspend fun setAccountChoice(ref: String, choice: AccountChoice) {
        dataStore.edit { prefs ->
            val accounts = ViewPrefs(AccountChoicesCodec.decode(prefs[ACCOUNTS])).with(ref, choice).accounts
            if (accounts.isEmpty()) prefs.remove(ACCOUNTS) else prefs[ACCOUNTS] = AccountChoicesCodec.encode(accounts)
        }
    }

    suspend fun setAccountNote(note: AccountNote) {
        dataStore.edit { it[ACCOUNT_NOTE] = note.name }
    }

    suspend fun setCriticalPercent(percent: Int) {
        dataStore.edit { it[CRITICAL_PERCENT] = ViewPrefs.criticalPercentOrDefault(percent) }
    }

    private companion object {
        val CURRENCY = stringPreferencesKey("currency")
        val RATE_OVERRIDE = doublePreferencesKey("rate_override")
        val SAMPLE_MODE = booleanPreferencesKey("sample_mode")
        val SHOW_NOT_CONFIGURED = booleanPreferencesKey("show_not_configured")
        val ACCOUNTS = stringPreferencesKey("account_choices")
        val ACCOUNT_NOTE = stringPreferencesKey("account_note")
        val CRITICAL_PERCENT = intPreferencesKey("critical_percent")
    }
}
