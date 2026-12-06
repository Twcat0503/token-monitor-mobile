package tokenmonitor.mobile.data

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import tokenmonitor.mobile.core.prefs.OverviewPrefs
import tokenmonitor.mobile.core.prefs.OverviewSection
import tokenmonitor.mobile.core.prefs.QuotaSort
import tokenmonitor.mobile.core.prefs.QuotaStyle
import tokenmonitor.mobile.core.prefs.RankMetric
import tokenmonitor.mobile.core.prefs.RankPeriod
import tokenmonitor.mobile.core.surface.WindowKey

/**
 * The Overview layout's keys in the display DataStore. Unknown or missing values read as the defaults; a stored
 * order is made whole again ([OverviewPrefs.normalizedOrder]) so sections added later still appear.
 */
internal object OverviewStorage {
    private val ORDER = stringPreferencesKey("overview_order")
    private val HIDDEN = stringPreferencesKey("overview_hidden")
    private val BOARD = stringPreferencesKey("overview_board")
    private val SORT = stringPreferencesKey("quota_sort")
    private val STYLE = stringPreferencesKey("quota_style")
    private val METRIC = stringPreferencesKey("rank_metric")
    private val LIMITED = listOf(
        OverviewSection.Windows to intPreferencesKey("windows_limit"),
        OverviewSection.Models to intPreferencesKey("models_limit"),
        OverviewSection.Tools to intPreferencesKey("tools_limit"),
    )
    private val RANKED = listOf(
        OverviewSection.Models to stringPreferencesKey("models_period"),
        OverviewSection.Tools to stringPreferencesKey("tools_period"),
    )
    private const val LIST = ","

    /** A stored row cap meaning "every row". */
    private const val ALL = 0

    /** Every key here, for Restore defaults. */
    val KEYS: List<Preferences.Key<*>> = listOf(ORDER, HIDDEN, BOARD, SORT, STYLE, METRIC) +
        LIMITED.map { it.second } + RANKED.map { it.second }

    fun read(prefs: Preferences): OverviewPrefs {
        val defaults = OverviewPrefs()
        return OverviewPrefs(
            order = prefs[ORDER]?.let { OverviewPrefs.normalizedOrder(it.split(LIST)) } ?: defaults.order,
            hidden = prefs[HIDDEN]?.let { OverviewPrefs.sections(it.split(LIST)) } ?: defaults.hidden,
            board = WindowKey.decode(prefs[BOARD]),
            sort = QuotaSort.entries.firstOrNull { it.name == prefs[SORT] } ?: defaults.sort,
            style = QuotaStyle.entries.firstOrNull { it.name == prefs[STYLE] } ?: defaults.style,
            limits = LIMITED.mapNotNull { (section, key) ->
                val stored = prefs[key] ?: return@mapNotNull defaults.limit(section)?.let { section to it }
                stored.takeIf { it in OverviewPrefs.LIMIT_OPTIONS }?.let { section to it }
            }.toMap(),
            periods = RANKED.mapNotNull { (section, key) ->
                RankPeriod.entries.firstOrNull { it.name == prefs[key] }?.let { section to it }
            }.toMap(),
            metric = RankMetric.entries.firstOrNull { it.name == prefs[METRIC] } ?: defaults.metric,
        )
    }

    fun write(prefs: MutablePreferences, overview: OverviewPrefs) {
        prefs[ORDER] = overview.order.joinToString(LIST) { it.name }
        prefs[HIDDEN] = overview.hidden.joinToString(LIST) { it.name }
        overview.board?.let { prefs[BOARD] = it.encode() } ?: prefs.remove(BOARD)
        prefs[SORT] = overview.sort.name
        prefs[STYLE] = overview.style.name
        prefs[METRIC] = overview.metric.name
        LIMITED.forEach { (section, key) -> prefs[key] = overview.limit(section) ?: ALL }
        RANKED.forEach { (section, key) -> prefs[key] = overview.period(section).name }
    }
}
