package tokenmonitor.mobile.core.prefs

import tokenmonitor.mobile.core.surface.WindowKey

/** The Overview's sections. [Board], the leading window, always comes first, so only its visibility is a choice. */
enum class OverviewSection { Board, StaleDevices, Windows, Today, Periods, Models, Tools, Week, Projects, Sessions }

/** How the all-windows section orders its rows. */
enum class QuotaSort { ResetTime, LeastLeft, Provider }

/** How the all-windows section draws a window: a block of its own, a one-line meter, or one line of text. */
enum class QuotaStyle { List, Compact, Text }

/** The period a ranking section shows; switched on the section itself and remembered. */
enum class RankPeriod { Today, Month, AllTime }

/** What ranks the models and tools: their tokens or their estimated cost. */
enum class RankMetric { Tokens, Cost }

/**
 * The user's Overview layout (Settings → Overview layout). [limits] caps a section's rows before "Show all";
 * a section without an entry shows every row.
 */
data class OverviewPrefs(
    val order: List<OverviewSection> = DEFAULT_ORDER,
    val hidden: Set<OverviewSection> = OPTIONAL,
    val board: WindowKey? = null,
    val sort: QuotaSort = QuotaSort.ResetTime,
    val style: QuotaStyle = QuotaStyle.List,
    val limits: Map<OverviewSection, Int> = DEFAULT_LIMITS,
    val periods: Map<OverviewSection, RankPeriod> = emptyMap(),
    val metric: RankMetric = RankMetric.Tokens,
) {
    /** The sections to draw, in order, the leading window first. */
    val shown: List<OverviewSection>
        get() = (listOf(OverviewSection.Board) + order).filterNot { it in hidden }

    fun limit(section: OverviewSection): Int? = limits[section]

    fun period(section: OverviewSection): RankPeriod = periods[section] ?: RankPeriod.Today

    /** [section] moved one place towards the top ([up]) or the bottom; the leading window does not move. */
    fun moved(section: OverviewSection, up: Boolean): OverviewPrefs {
        val index = order.indexOf(section)
        val target = if (up) index - 1 else index + 1
        if (index < 0 || target !in order.indices) return this
        val reordered = order.toMutableList().apply { add(target, removeAt(index)) }
        return copy(order = reordered)
    }

    companion object {
        val DEFAULT_ORDER = OverviewSection.entries - OverviewSection.Board

        /** Hidden until the user adds them: they repeat what Usage shows in full. */
        val OPTIONAL = setOf(OverviewSection.Week, OverviewSection.Projects, OverviewSection.Sessions)

        val DEFAULT_LIMITS = mapOf(
            OverviewSection.Models to 5,
            OverviewSection.Tools to 5,
            OverviewSection.Projects to 5,
            OverviewSection.Sessions to 5,
        )

        /** Row caps offered in Settings; null is "all". */
        val LIMIT_OPTIONS: List<Int?> = listOf(3, 5, 10, null)

        /**
         * A stored order made whole again: unknown or repeated names are dropped, and sections added in a later
         * version join at the end, so an old order never hides a new section.
         */
        fun normalizedOrder(names: List<String>): List<OverviewSection> {
            val known = names.mapNotNull { name -> DEFAULT_ORDER.firstOrNull { it.name == name } }.distinct()
            return known + DEFAULT_ORDER.filterNot { it in known }
        }

        fun sections(names: List<String>): Set<OverviewSection> =
            names.mapNotNull { name -> OverviewSection.entries.firstOrNull { it.name == name } }.toSet()
    }
}
