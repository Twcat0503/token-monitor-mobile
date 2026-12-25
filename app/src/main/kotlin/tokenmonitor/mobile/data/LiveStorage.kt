package tokenmonitor.mobile.data

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import tokenmonitor.mobile.core.live.LiveChoice
import tokenmonitor.mobile.core.live.LiveFigure
import tokenmonitor.mobile.core.live.LiveLength
import tokenmonitor.mobile.core.live.SpeedPrefs
import tokenmonitor.mobile.core.live.SpeedSource
import tokenmonitor.mobile.core.live.SpeedStay
import tokenmonitor.mobile.core.surface.WindowKey

/** The mark of a live session in the status bar and in OEM capsules, one of the app's own. */
enum class LiveIcon { Clock, Live, Bolt, Gauge, Meters }

/** Live mode's keys in the display DataStore. Unknown or missing values read as the defaults. */
internal object LiveStorage {
    private val FIGURE = stringPreferencesKey("live_figure")
    private val ICON = stringPreferencesKey("live_icon")
    private val WINDOW = stringPreferencesKey("live_window")
    private val LENGTH = stringPreferencesKey("live_length")
    private val SPEED_ONLY = booleanPreferencesKey("live_speed_only")
    private val SOURCE = stringPreferencesKey("speed_source")
    private val MODELS = booleanPreferencesKey("speed_models")
    private val COMPUTERS = booleanPreferencesKey("speed_computers")
    private val BOTH = booleanPreferencesKey("speed_both")
    private val AFTER_WORK = stringPreferencesKey("speed_after_work")
    private val IN_PAUSES = stringPreferencesKey("speed_in_pauses")

    /** Every key here, for Restore defaults. */
    val KEYS: List<Preferences.Key<*>> =
        listOf(FIGURE, ICON, WINDOW, LENGTH, SPEED_ONLY, SOURCE, MODELS, COMPUTERS, BOTH, AFTER_WORK, IN_PAUSES)

    fun figure(prefs: Preferences): LiveFigure =
        LiveFigure.entries.firstOrNull { it.name == prefs[FIGURE] } ?: LiveFigure.QuotaLeft

    fun icon(prefs: Preferences): LiveIcon = LiveIcon.entries.firstOrNull { it.name == prefs[ICON] } ?: LiveIcon.Clock

    fun choice(prefs: Preferences) = LiveChoice(
        window = WindowKey.decode(prefs[WINDOW]),
        length = LiveLength.entries.firstOrNull { it.name == prefs[LENGTH] },
        speedOnly = prefs[SPEED_ONLY] ?: false,
    )

    fun speed(prefs: Preferences): SpeedPrefs {
        val defaults = SpeedPrefs()
        return SpeedPrefs(
            source = SpeedSource.decode(prefs[SOURCE]),
            models = prefs[MODELS] ?: defaults.models,
            computers = prefs[COMPUTERS] ?: defaults.computers,
            bothSpeeds = prefs[BOTH] ?: defaults.bothSpeeds,
            afterWork = stay(prefs[AFTER_WORK]) ?: defaults.afterWork,
            inPauses = stay(prefs[IN_PAUSES]) ?: defaults.inPauses,
        )
    }

    private fun stay(name: String?): SpeedStay? = SpeedStay.entries.firstOrNull { it.name == name }

    /** Each given value is stored, the others stay; a choice without a window keeps the one stored before. */
    fun write(
        prefs: MutablePreferences,
        figure: LiveFigure?,
        icon: LiveIcon?,
        choice: LiveChoice?,
        speed: SpeedPrefs?,
    ) {
        figure?.let { prefs[FIGURE] = it.name }
        icon?.let { prefs[ICON] = it.name }
        choice?.window?.let { prefs[WINDOW] = it.encode() }
        choice?.length?.let { prefs[LENGTH] = it.name }
        choice?.let { prefs[SPEED_ONLY] = it.speedOnly }
        speed?.let {
            prefs[SOURCE] = it.source.encode()
            prefs[MODELS] = it.models
            prefs[COMPUTERS] = it.computers
            prefs[BOTH] = it.bothSpeeds
            prefs[AFTER_WORK] = it.afterWork.name
            prefs[IN_PAUSES] = it.inPauses.name
        }
    }
}
