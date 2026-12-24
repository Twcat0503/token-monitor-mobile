package tokenmonitor.mobile.core.summary

import tokenmonitor.mobile.core.model.PeriodSummary
import tokenmonitor.mobile.core.model.SessionSummary
import tokenmonitor.mobile.core.prefs.RankMetric
import java.text.Normalizer
import java.time.Instant

/** A session with the key the hub filed it under (`client:sessionId`). */
data class SessionEntry(val key: String, val session: SessionSummary)

/**
 * A session and the subagent and review sessions folded under it (docs/research/hub-api.md, "Projects and
 * sessions"). Its figures sum every member once; a figure that any member lacks is unknown for the group.
 */
data class SessionGroup(val key: String, val session: SessionSummary, val children: List<SessionEntry>) {
    val members: List<SessionEntry> get() = listOf(SessionEntry(key, session)) + children

    val totalTokens: Long? get() = members.map { it.session.totalTokens }.sumOrNull()

    val costUsd: Double? get() = members.map { it.session.costUsd }.let { costs ->
        if (costs.any { it == null }) null else costs.sumOf { it ?: 0.0 }
    }

    /** The latest activity of any member, so a running subagent keeps its parent near the top. */
    val lastUsedAt: Instant? get() = members.mapNotNull { it.session.lastUsedAt }.maxOrNull()

    /** The group's models, ending with what no model accounts for; null when no member sent a model split. */
    fun models(metric: RankMetric): List<RankRow>? {
        val sessions = members.map { it.session }
        return Attribution.breakdown(
            tokens = merge(sessions.map { it.models }) { it.sum() },
            costs = merge(sessions.map { it.modelCosts }) { it.sum() },
            totalTokens = totalTokens,
            totalCost = costUsd,
            metric = metric,
        )
    }

    val composition: TokenComposition? get() = TokenCompositions.sessions(members.map { it.session })
}

/** How a list of sessions is ordered. */
enum class SessionSort { Recent, Tokens, Cost }

/** What a list of sessions is narrowed to: [query] in any order of its words, and the [tool] that ran them. */
data class SessionFilter(val query: String = "", val tool: String? = null) {
    val isActive: Boolean get() = query.isNotBlank() || tool != null
}

object Sessions {
    /**
     * The period's sessions, each with the sessions it started folded in, most recently used first. Null when
     * the hub sent no sessions, which it does for all time.
     */
    fun groups(summary: PeriodSummary?): List<SessionGroup>? {
        val all = summary?.sessions ?: return null
        val rootOf = all.keys.associateWith { root(it, all) }
        val children = all.keys.filter { rootOf[it] != it }.groupBy { rootOf.getValue(it) }
        return all.keys
            .filter { rootOf[it] == it }
            .map { key ->
                val folded = children[key].orEmpty().map { SessionEntry(it, all.getValue(it)) }
                SessionGroup(key, all.getValue(key), folded.sortedWith(RECENT_ENTRY))
            }
            .sortedWith(RECENT_GROUP)
    }

    /**
     * The session filed under [key] as its detail shows it: a top-level session with everything folded under it,
     * a folded one on its own. Null when the period does not hold it.
     */
    fun find(summary: PeriodSummary?, key: String): SessionGroup? {
        val session = summary?.sessions?.get(key) ?: return null
        return groups(summary)?.firstOrNull { it.key == key } ?: SessionGroup(key, session, emptyList())
    }

    /** The tools that ran [groups], subagents included, the one with the most sessions first. */
    fun tools(groups: List<SessionGroup>): List<String> = groups.flatMap { it.tools }
        .groupingBy { it }
        .eachCount()
        .entries
        .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
        .map { it.key }

    /**
     * The groups [filter] leaves, in the order of [sort]. A group matches when each word of the query is in the
     * title, project, tool or models of one of its members; case does not matter. Ids are left out: no screen
     * shows them, so a match on one would look like a mistake.
     */
    fun listed(groups: List<SessionGroup>, filter: SessionFilter, sort: SessionSort): List<SessionGroup> {
        val words = filter.query.lowercase().split(WHITESPACE).filter { it.isNotEmpty() }
        val left = groups.filter { group ->
            (filter.tool == null || filter.tool in group.tools) &&
                (words.isEmpty() || group.searchText().let { text -> words.all { it in text } })
        }
        return when (sort) {
            SessionSort.Recent -> left
            SessionSort.Tokens -> left.sortedWith(compareBy(nullsLast(reverseOrder())) { it.totalTokens })
            SessionSort.Cost -> left.sortedWith(compareBy(nullsLast(reverseOrder())) { it.costUsd })
        }
    }

    private val SessionGroup.tools: List<String> get() = members.mapNotNull { it.session.client }.distinct()

    private fun SessionGroup.searchText(): String = members.flatMap { (_, session) ->
        listOfNotNull(session.title?.value, session.projectLabel?.value, session.client, session.latestModel) +
            session.models.orEmpty().keys
    }.joinToString("\n").lowercase()

    /** The groups whose top session belongs to the project filed under [projectKey]. */
    fun inProject(groups: List<SessionGroup>, projectKey: String): List<SessionGroup> =
        groups.filter { projectKey(it.session) == projectKey }

    /** The canonical key of the session's project, or null when its label is blank. */
    fun projectKey(session: SessionSummary): String? =
        session.projectLabel?.value?.let(::canonicalProjectKey)?.ifEmpty { null }

    /** Upstream's `canonicalProjectKey`: trimmed, NFC-normalized and lower-cased. */
    fun canonicalProjectKey(label: String): String =
        Normalizer.normalize(Normalizer.normalize(label.trim(), Normalizer.Form.NFC).lowercase(), Normalizer.Form.NFC)

    /** The key of the session that started [session], in its parent client's id space. */
    fun parentKey(key: String, session: SessionSummary): String? {
        val parent = session.parentSessionId?.takeIf { it.isNotBlank() } ?: return null
        val client = session.parentClient ?: session.client ?: key.substringBefore(':')
        return "$client:$parent"
    }

    /** The top-most ancestor of [key] present in [all]; a session in a cycle of parents stays on its own. */
    private fun root(key: String, all: Map<String, SessionSummary>): String {
        var current = key
        val seen = mutableSetOf(key)
        while (true) {
            val parent = parentKey(current, all.getValue(current))
            if (parent == null || parent !in all) return current
            if (!seen.add(parent)) return key
            current = parent
        }
    }

    private val WHITESPACE = Regex("\\s+")

    private val RECENT_ENTRY = compareBy<SessionEntry, Instant?>(nullsLast(reverseOrder())) { it.session.lastUsedAt }
        .thenBy { it.key }

    private val RECENT_GROUP = compareBy<SessionGroup, Instant?>(nullsLast(reverseOrder())) { it.lastUsedAt }
        .thenBy { it.key }
}

/** Values summed by name with [sum]; null when every map is missing. */
private fun <V> merge(maps: List<Map<String, V>?>, sum: (List<V>) -> V): Map<String, V>? {
    if (maps.all { it == null }) return null
    return maps.flatMap { it.orEmpty().entries }.groupBy({ it.key }, { it.value }).mapValues { sum(it.value) }
}

internal fun List<Long?>.sumOrNull(): Long? = if (isEmpty() || any { it == null }) null else sumOf { it ?: 0 }
