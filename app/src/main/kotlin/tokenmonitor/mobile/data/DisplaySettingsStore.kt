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
import tokenmonitor.mobile.core.format.TokenUnits
import tokenmonitor.mobile.core.live.LiveChoice
import tokenmonitor.mobile.core.live.LiveFigure
import tokenmonitor.mobile.core.live.LiveLength
import tokenmonitor.mobile.core.names.ModelNames
import tokenmonitor.mobile.core.prefs.AccountChoice
import tokenmonitor.mobile.core.prefs.AccountChoicesCodec
import tokenmonitor.mobile.core.prefs.AccountNote
import tokenmonitor.mobile.core.prefs.OverviewPrefs
import tokenmonitor.mobile.core.prefs.RankMetric
import tokenmonitor.mobile.core.prefs.RankPeriod
import tokenmonitor.mobile.core.prefs.ViewPrefs
import tokenmonitor.mobile.core.summary.SessionSort
import tokenmonitor.mobile.core.summary.TrendRange
import tokenmonitor.mobile.core.surface.WindowKey

internal val Context.displayDataStore: DataStore<Preferences> by
    preferencesDataStore(name = "display", corruptionHandler = startingOver("display"))

/** The app's light or dark look; widgets always follow the system theme. */
enum class ThemeMode { System, Light, Dark }

/** The page the Usage tab shows: where the tokens went by tool and model, by project or by session, or by day. */
enum class UsageView { ToolsModels, Projects, Sessions, Trends }

data class DisplaySettings(
    val currency: DisplayCurrency = DisplayCurrency.USD,
    /** Units of [currency] per US dollar; null uses the built-in rate. */
    val rateOverride: Double? = null,
    val sampleMode: Boolean = false,
    val showNotConfigured: Boolean = false,
    /** Account nicknames, plans and visibility, the account note and the critical threshold. */
    val view: ViewPrefs = ViewPrefs(),
    val theme: ThemeMode = ThemeMode.System,
    /** The app takes its colors from the wallpaper, on Android 12 and later; widgets keep the app's own. */
    val wallpaperColors: Boolean = false,
    val units: TokenUnits = TokenUnits.Western,
    /** Percent figures show what is used instead of what is left; meters always fill with what is left. */
    val showUsed: Boolean = false,
    /** Section order and visibility, the pinned leading window and how windows and rankings are shown. */
    val overview: OverviewPrefs = OverviewPrefs(),
    /** The period the Usage tab shows; switched on the tab and remembered. */
    val usagePeriod: RankPeriod = RankPeriod.Today,
    /** The Usage tab's page; switched at its top and remembered. */
    val usageView: UsageView = UsageView.ToolsModels,
    /** The span of the Trends page's daily bars. */
    val trendRange: TrendRange = TrendRange.Month,
    /** What the Trends page's bars and calendar measure. */
    val trendMetric: RankMetric = RankMetric.Tokens,
    /** The order of the Sessions page. */
    val sessionSort: SessionSort = SessionSort.Recent,
    /** The names models are shown and added up under. */
    val modelNames: ModelNames = ModelNames.AsHub,
    /** What a live session puts first. */
    val liveFigure: LiveFigure = LiveFigure.QuotaLeft,
    /** What the last live session followed and for how long; the next one starts with it. */
    val live: LiveChoice = LiveChoice(),
) {
    /** Whether widgets would draw [other] differently: amounts, account notes, hidden accounts or the threshold. */
    fun drawnDifferently(other: DisplaySettings): Boolean = currency != other.currency ||
        rateOverride != other.rateOverride ||
        view != other.view ||
        units != other.units ||
        showUsed != other.showUsed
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
                theme = ThemeMode.entries.firstOrNull { it.name == prefs[THEME] } ?: ThemeMode.System,
                wallpaperColors = prefs[WALLPAPER_COLORS] ?: false,
                units = TokenUnits.entries.firstOrNull { it.name == prefs[UNITS] } ?: TokenUnits.Western,
                showUsed = prefs[SHOW_USED] ?: false,
                overview = OverviewStorage.read(prefs),
                usagePeriod = RankPeriod.entries.firstOrNull { it.name == prefs[USAGE_PERIOD] } ?: RankPeriod.Today,
                usageView = UsageView.entries.firstOrNull { it.name == prefs[USAGE_VIEW] } ?: UsageView.ToolsModels,
                trendRange = TrendRange.entries.firstOrNull { it.name == prefs[TREND_RANGE] } ?: TrendRange.Month,
                trendMetric = RankMetric.entries.firstOrNull { it.name == prefs[TREND_METRIC] } ?: RankMetric.Tokens,
                sessionSort = SessionSort.entries.firstOrNull { it.name == prefs[SESSION_SORT] } ?: SessionSort.Recent,
                modelNames = ModelNames.entries.firstOrNull { it.name == prefs[MODEL_NAMES] } ?: ModelNames.AsHub,
                liveFigure = LiveFigure.entries.firstOrNull { it.name == prefs[LIVE_FIGURE] } ?: LiveFigure.QuotaLeft,
                live = LiveChoice(
                    window = WindowKey.decode(prefs[LIVE_WINDOW]),
                    length = LiveLength.entries.firstOrNull { it.name == prefs[LIVE_LENGTH] },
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

    /** The look of the app and its figures, and live mode's choices: each given value is stored, the others stay. */
    suspend fun setLook(
        theme: ThemeMode? = null,
        wallpaperColors: Boolean? = null,
        units: TokenUnits? = null,
        showUsed: Boolean? = null,
        modelNames: ModelNames? = null,
        liveFigure: LiveFigure? = null,
        live: LiveChoice? = null,
    ) {
        dataStore.edit { prefs ->
            theme?.let { prefs[THEME] = it.name }
            wallpaperColors?.let { prefs[WALLPAPER_COLORS] = it }
            units?.let { prefs[UNITS] = it.name }
            showUsed?.let { prefs[SHOW_USED] = it }
            modelNames?.let { prefs[MODEL_NAMES] = it.name }
            liveFigure?.let { prefs[LIVE_FIGURE] = it.name }
            live?.window?.let { prefs[LIVE_WINDOW] = it.encode() }
            live?.length?.let { prefs[LIVE_LENGTH] = it.name }
        }
    }

    /** The Usage tab's period, page, Trends choices and session order: each given value is stored, the others stay. */
    suspend fun setUsage(
        period: RankPeriod? = null,
        view: UsageView? = null,
        range: TrendRange? = null,
        metric: RankMetric? = null,
        sessionSort: SessionSort? = null,
    ) {
        dataStore.edit { prefs ->
            sessionSort?.let { prefs[SESSION_SORT] = it.name }
            period?.let { prefs[USAGE_PERIOD] = it.name }
            view?.let { prefs[USAGE_VIEW] = it.name }
            range?.let { prefs[TREND_RANGE] = it.name }
            metric?.let { prefs[TREND_METRIC] = it.name }
        }
    }

    suspend fun setOverview(overview: OverviewPrefs) {
        dataStore.edit { OverviewStorage.write(it, overview) }
    }

    /**
     * Settings → Restore defaults: every display and account choice goes back to its default. The hub, sample
     * mode, background refresh and each widget's window live elsewhere or are kept on purpose.
     */
    suspend fun resetCustomizations() {
        dataStore.edit { prefs -> CUSTOMIZATIONS.forEach { prefs.remove(it) } }
    }

    private companion object {
        val CURRENCY = stringPreferencesKey("currency")
        val RATE_OVERRIDE = doublePreferencesKey("rate_override")
        val SAMPLE_MODE = booleanPreferencesKey("sample_mode")
        val SHOW_NOT_CONFIGURED = booleanPreferencesKey("show_not_configured")
        val ACCOUNTS = stringPreferencesKey("account_choices")
        val ACCOUNT_NOTE = stringPreferencesKey("account_note")
        val CRITICAL_PERCENT = intPreferencesKey("critical_percent")
        val THEME = stringPreferencesKey("theme")
        val WALLPAPER_COLORS = booleanPreferencesKey("wallpaper_colors")
        val UNITS = stringPreferencesKey("token_units")
        val SHOW_USED = booleanPreferencesKey("show_used")
        val USAGE_PERIOD = stringPreferencesKey("usage_period")
        val USAGE_VIEW = stringPreferencesKey("usage_view")
        val TREND_RANGE = stringPreferencesKey("trend_range")
        val TREND_METRIC = stringPreferencesKey("trend_metric")
        val SESSION_SORT = stringPreferencesKey("session_sort")
        val MODEL_NAMES = stringPreferencesKey("model_names")
        val LIVE_FIGURE = stringPreferencesKey("live_figure")
        val LIVE_WINDOW = stringPreferencesKey("live_window")
        val LIVE_LENGTH = stringPreferencesKey("live_length")

        /** Everything Restore defaults clears; [SAMPLE_MODE] is kept. */
        val CUSTOMIZATIONS = listOf(
            CURRENCY,
            RATE_OVERRIDE,
            SHOW_NOT_CONFIGURED,
            ACCOUNTS,
            ACCOUNT_NOTE,
            CRITICAL_PERCENT,
            THEME,
            WALLPAPER_COLORS,
            UNITS,
            SHOW_USED,
            USAGE_PERIOD,
            USAGE_VIEW,
            TREND_RANGE,
            TREND_METRIC,
            SESSION_SORT,
            MODEL_NAMES,
            LIVE_FIGURE,
            LIVE_WINDOW,
            LIVE_LENGTH,
        ) + OverviewStorage.KEYS
    }
}
