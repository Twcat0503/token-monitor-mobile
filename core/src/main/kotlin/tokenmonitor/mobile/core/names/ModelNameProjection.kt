package tokenmonitor.mobile.core.names

import tokenmonitor.mobile.core.model.ComponentMaps
import tokenmonitor.mobile.core.model.History
import tokenmonitor.mobile.core.model.HistoryBucket
import tokenmonitor.mobile.core.model.HistoryDay
import tokenmonitor.mobile.core.model.PeriodSummary
import tokenmonitor.mobile.core.model.Periods
import tokenmonitor.mobile.core.model.ProjectSummary
import tokenmonitor.mobile.core.model.SessionSummary
import tokenmonitor.mobile.core.model.StatsSnapshot
import tokenmonitor.mobile.core.model.TimedCounters

/**
 * Shows models under the names [NameRules] ask for: figures of names that become one add up, everything else stays
 * as it was. The hub never does this itself (docs/research/hub-api.md, "Model names"). Data no rule touches is
 * returned as is. Walks every session of every period, so call it off the main thread.
 */
object ModelNameProjection {
    fun snapshot(snapshot: StatsSnapshot, rules: NameRules): StatsSnapshot {
        val names = names(snapshot, rules)
        val periods = snapshot.periods
        val shown = Periods(
            today = periods.today?.let { period(it, names) },
            month = periods.month?.let { period(it, names) },
            allTime = periods.allTime?.let { period(it, names) },
        )
        return if (shown == periods) snapshot else snapshot.copy(periods = shown)
    }

    /** The names of [snapshot]'s models under [rules], for data that belongs to it. */
    fun names(snapshot: StatsSnapshot, rules: NameRules) = ModelNameResolver(rules, observed(snapshot))

    /**
     * [snapshot]'s names count as well: a day may hold only one spelling of a model whose other spelling is
     * elsewhere, and it must not carry two names on two screens.
     */
    fun history(history: History, snapshot: StatsSnapshot?, rules: NameRules): History {
        val inDays = history.daily.orEmpty().flatMap { it.models?.keys.orEmpty() }
        val names = ModelNameResolver(rules, snapshot?.let(::observed).orEmpty() + inDays)
        val daily = history.daily?.map { day(it, names) }
        return if (daily == history.daily) history else history.copy(daily = daily)
    }

    private fun observed(snapshot: StatsSnapshot): Set<String> = buildSet {
        (listOf(snapshot.periods) + snapshot.devices.orEmpty().mapNotNull { it.periods })
            .flatMap { listOfNotNull(it.today, it.month, it.allTime) }
            .forEach { addAll(observed(it)) }
    }

    private fun observed(period: PeriodSummary): Set<String> = buildSet {
        period.models?.let { addAll(it.keys) }
        period.modelCosts?.let { addAll(it.keys) }
        period.modelComponents?.run { listOfNotNull(cacheRead, cacheWrite, output, unclassified) }
            ?.forEach { addAll(it.keys) }
        period.modelThroughput?.let { addAll(it.keys) }
        period.clientModels?.values?.forEach { addAll(it.keys) }
        period.clientModelCosts?.values?.forEach { addAll(it.keys) }
        period.projects?.values?.forEach { project -> project.models?.let { addAll(it.keys) } }
        period.sessions?.values?.forEach { session ->
            session.models?.let { addAll(it.keys) }
            session.modelCosts?.let { addAll(it.keys) }
            session.latestModel?.let(::add)
        }
    }

    private fun period(period: PeriodSummary, names: ModelNameResolver) = period.copy(
        models = names.fold(period.models, Long::plus),
        modelCosts = names.fold(period.modelCosts, Double::plus),
        modelComponents = period.modelComponents?.let { components(it, names) },
        clientModels = period.clientModels?.mapValues { (_, models) -> names.foldAll(models, Long::plus) },
        clientModelCosts = period.clientModelCosts?.mapValues { (_, costs) -> names.foldAll(costs, Double::plus) },
        projects = period.projects?.mapValues { (_, project) -> project(project, names) },
        sessions = period.sessions?.mapValues { (_, session) -> session(session, names) },
        modelThroughput = names.fold(period.modelThroughput, ::sum),
    )

    private fun components(maps: ComponentMaps, names: ModelNameResolver) = ComponentMaps(
        cacheRead = names.fold(maps.cacheRead, Long::plus),
        cacheWrite = names.fold(maps.cacheWrite, Long::plus),
        output = names.fold(maps.output, Long::plus),
        unclassified = names.fold(maps.unclassified, Long::plus),
    )

    private fun project(project: ProjectSummary, names: ModelNameResolver) =
        project.copy(models = names.fold(project.models, Long::plus))

    private fun session(session: SessionSummary, names: ModelNameResolver) = session.copy(
        models = names.fold(session.models, Long::plus),
        modelCosts = names.fold(session.modelCosts, Double::plus),
        latestModel = session.latestModel?.let(names::resolve),
    )

    private fun day(day: HistoryDay, names: ModelNameResolver) = day.copy(models = names.fold(day.models, ::sum))

    private fun sum(one: HistoryBucket, other: HistoryBucket) = HistoryBucket(
        tokens = known(one.tokens, other.tokens, Long::plus),
        costUsd = known(one.costUsd, other.costUsd, Double::plus),
    )

    /** A speed divides one counter by another, so counters of which one is missing are left out as a whole. */
    private fun sum(one: TimedCounters, other: TimedCounters): TimedCounters = when {
        !one.isComplete -> other

        !other.isComplete -> one

        else -> TimedCounters(
            timedTokens = known(one.timedTokens, other.timedTokens, Long::plus),
            timedOutputTokens = known(one.timedOutputTokens, other.timedOutputTokens, Long::plus),
            timedDurationMs = known(one.timedDurationMs, other.timedDurationMs, Long::plus),
        )
    }

    private val TimedCounters.isComplete: Boolean
        get() = timedTokens != null && timedOutputTokens != null && timedDurationMs != null

    private fun <T : Any> known(one: T?, other: T?, sum: (T, T) -> T): T? =
        if (one != null && other != null) sum(one, other) else one ?: other

    private fun <T : Any> ModelNameResolver.fold(map: Map<String, T>?, sum: (T, T) -> T): Map<String, T>? =
        map?.let { foldAll(it, sum) }

    private fun <T : Any> ModelNameResolver.foldAll(map: Map<String, T>, sum: (T, T) -> T): Map<String, T> {
        if (map.keys.all { resolve(it) == it }) return map
        val result = LinkedHashMap<String, T>()
        map.forEach { (model, value) -> result.merge(resolve(model), value) { one, other -> sum(one, other) } }
        return result
    }
}
