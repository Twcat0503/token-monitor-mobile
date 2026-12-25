package tokenmonitor.mobile.core.live

import tokenmonitor.mobile.core.model.DeviceSummary
import tokenmonitor.mobile.core.model.Identity
import tokenmonitor.mobile.core.model.StatsSnapshot
import tokenmonitor.mobile.core.model.TimedCounters
import java.time.Duration
import java.time.Instant

/**
 * The live token rate with the rules of upstream's `src/electron/renderer/tokenRatePresentation.js` (MIT), described
 * in docs/research/hub-api.md, "Live token rate": from what each computer's timed counters gained between two states,
 * never from the time that passed on a clock. Feed it every state in order; it is not safe for use from several
 * threads at once.
 */
class TokenRateTracker {
    private val devices = mutableMapOf<String, DeviceRate>()
    private var latest: RateReading? = null
    private var observedAt: Instant? = null

    /** The one computer [latest] is about, or null when it is about all of them. */
    private var counted: String? = null

    /**
     * The reading once [snapshot] arrived at [at], or null while there is none. [resumed]: the connection was down
     * before this state. After a long break it only starts a new count, because the work in between may be long over.
     * [only] leaves out every computer but the one with this [ref][DeviceSummary.ref].
     */
    fun observe(snapshot: StatsSnapshot, at: Instant, resumed: Boolean = false, only: String? = null): RateReading? {
        val last = observedAt
        observedAt = at
        if (resumed && last != null && !at.isBefore(last.plus(HOLD))) {
            devices.clear()
            latest = null
        }
        if (only != counted) latest = null
        counted = only
        val working = snapshot.devices.orEmpty().filter { it.stale != true && it.periods?.today != null }
            .groupBy { it.ref }.mapValues { (_, same) -> same.first() }
        devices.keys.retainAll(working.keys)
        // Every computer takes the new state, so that each of them can be chosen at any time.
        val restarted = working.filter { (ref, device) -> devices.getOrPut(ref, ::DeviceRate).observe(device, at) }
        if (restarted.keys.any(::counts)) latest = null
        val active = devices.filterKeys(::counts).mapNotNull { (ref, device) -> device.activeAt(at, ref) }
        if (active.isNotEmpty()) {
            val newest = active.maxOf { it.at }
            latest = RateReading(active.map { it.source }, newest, until = newest.plus(HOLD))
        }
        return latest?.takeIf { at.isBefore(it.until) }
    }

    private fun counts(ref: String): Boolean = counted == null || counted == ref

    internal companion object {
        /** How long a gain counts as work going on. */
        val ACTIVE: Duration = Duration.ofSeconds(8)

        /** How long the last reading stays on show after the work behind it. */
        val HOLD: Duration = Duration.ofMinutes(3)
    }
}

private val TimedGain.isNegative: Boolean get() = tokens < 0 || output < 0 || millis < 0

/** Time without tokens is possible; tokens without time cannot be a gain of timed messages. */
private val TimedGain.isTimed: Boolean get() = !isNegative && (millis > 0 || (tokens == 0L && output == 0L))

/** A counter's level as a gain since zero, or null when a part of it is missing. */
private fun TimedCounters?.level(): TimedGain? {
    val tokens = this?.timedTokens ?: return null
    val output = timedOutputTokens ?: return null
    val millis = timedDurationMs ?: return null
    return TimedGain(tokens, output, millis).takeUnless { it.isNegative }
}

/** What [source] gained, last [at]. */
private class Active(val source: RateSource, val at: Instant)

private data class Sample(val gain: TimedGain, val at: Instant) {
    fun isActive(now: Instant): Boolean = now.isBefore(at.plus(TokenRateTracker.ACTIVE))
}

/**
 * One computer's rate. Models that work side by side report in turns, so each model's last gain counts until it is
 * [too old][TokenRateTracker.ACTIVE], and the computer's rate covers all of them.
 */
private class DeviceRate {
    private var total: TimedGain? = null
    private var perModel: Map<String, TimedGain>? = null
    private var models: Map<String, Sample> = emptyMap()

    /** The gain that no model accounts for. [restIsApart]: it is known not to be part of [models]' gains. */
    private var rest: Sample? = null
    private var restIsApart = false

    private var name: Identity? = null

    /** Takes the next state. True when the count had to start over and an earlier rate is void. */
    fun observe(device: DeviceSummary, at: Instant): Boolean {
        name = device.label
        val period = device.periods?.today ?: return false
        val before = total
        val modelsBefore = perModel
        val now = if (period.throughputReported == false) null else period.throughput.level()
        total = now
        perModel = period.modelThroughput
            ?.mapNotNull { (name, value) -> value.level()?.let { name to it } }
            ?.toMap()
        val gain = if (now != null && before != null) now - before else null
        return when {
            // Counters fall at midnight and when a computer rebuilds its records.
            now == null || gain?.isNegative == true -> clear()

            gain == null || gain.millis == 0L -> false

            else -> {
                add(gain, modelGains(modelsBefore, gain), at)
                false
            }
        }
    }

    fun activeAt(now: Instant, ref: String): Active? {
        val named = models.filterValues { it.isActive(now) }
        val active = named.values + listOfNotNull(rest?.takeIf { it.isActive(now) })
        if (active.isEmpty()) return null
        val gain = active.fold(TimedGain.NONE) { sum, sample -> sum + sample.gain }
        return Active(RateSource(ref, name, gain, named.mapValues { it.value.gain }), active.maxOf { it.at })
    }

    private fun clear(): Boolean {
        val had = models.isNotEmpty() || rest != null
        models = emptyMap()
        rest = null
        return had
    }

    private fun add(gain: TimedGain, gains: Map<String, TimedGain>?, at: Instant) {
        val unnamed = gains?.let { gain - it.values.fold(TimedGain.NONE, TimedGain::plus) }
        if (gains == null || unnamed?.isTimed != true) {
            models = emptyMap()
            rest = Sample(gain, at)
            restIsApart = false
            return
        }
        models = gains.mapNotNull { (name, value) ->
            val sample = if (value.millis > 0) Sample(value, at) else models[name]?.takeIf { it.isActive(at) }
            sample?.let { name to it }
        }.toMap()
        if (unnamed.millis > 0) {
            rest = Sample(unnamed, at)
            restIsApart = true
        } else if (!restIsApart || rest?.isActive(at) != true) {
            rest = null
        }
    }

    /**
     * What each model gained, or null when the models cannot explain [gain]: one is missing, fell, or gained more
     * than the whole computer, as when a model was renamed and brings its history along.
     */
    private fun modelGains(before: Map<String, TimedGain>?, gain: TimedGain): Map<String, TimedGain>? {
        val now = perModel
        if (now == null || before == null || !now.keys.containsAll(before.keys)) return null
        val gains = now.mapValues { (name, counters) -> counters - (before[name] ?: TimedGain.NONE) }
        return gains.takeIf { all -> all.values.all { it.isTimed && !(gain - it).isNegative } }
    }
}
