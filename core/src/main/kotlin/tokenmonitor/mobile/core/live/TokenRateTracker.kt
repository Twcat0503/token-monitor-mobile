package tokenmonitor.mobile.core.live

import tokenmonitor.mobile.core.model.PeriodSummary
import tokenmonitor.mobile.core.model.StatsSnapshot
import tokenmonitor.mobile.core.model.TimedCounters
import java.time.Duration
import java.time.Instant

/**
 * The live token rate with the rules of upstream's `src/electron/renderer/tokenRatePresentation.js` (MIT), described
 * in docs/research/hub-api.md, "Live token rate": from what each computer's timed counters gained between two states,
 * never from the time that passed on a clock. The computers' rates add up. Feed it every state in order; it is not
 * safe for use from several threads at once.
 */
class TokenRateTracker {
    private val devices = mutableMapOf<String, DeviceRate>()
    private var latest: RateReading? = null
    private var observedAt: Instant? = null

    /**
     * The reading once [snapshot] arrived at [at], or null while there is none. [resumed]: the connection was down
     * before this state. After a long break it only starts a new count, because the work in between may be long over.
     */
    fun observe(snapshot: StatsSnapshot, at: Instant, resumed: Boolean = false): RateReading? {
        val last = observedAt
        observedAt = at
        if (resumed && last != null && !at.isBefore(last.plus(HOLD))) {
            devices.clear()
            latest = null
        }
        val today = snapshot.devices.orEmpty().filter { it.stale != true }
            .mapNotNull { device -> device.periods?.today?.let { (device.deviceId?.value ?: UNNAMED) to it } }
            .distinctBy { it.first }
        devices.keys.retainAll(today.map { it.first }.toSet())
        // Every computer takes the new state, so the search for a restarted count must not stop at the first one.
        val restarted = today.count { (id, period) -> devices.getOrPut(id, ::DeviceRate).observe(period, at) }
        if (restarted > 0) latest = null
        val active = devices.values.mapNotNull { it.activeAt(at) }
        if (active.isNotEmpty()) latest = reading(active)
        return latest?.takeIf { at.isBefore(it.until) }
    }

    private fun reading(active: List<Sample>) = RateReading(
        rate = TokenRate(
            outputPerSecond = active.sumOf { it.gain.outputPerSecond }.takeIf { it > 0 },
            tokensPerMinute = active.sumOf { it.gain.tokensPerMinute }.takeIf { it > 0 },
        ),
        until = active.maxOf { it.at }.plus(HOLD),
    )

    internal companion object {
        /** How long a gain counts as work going on. */
        val ACTIVE: Duration = Duration.ofSeconds(8)

        /** How long the last reading stays on show after the work behind it. */
        val HOLD: Duration = Duration.ofMinutes(3)
        private const val UNNAMED = "unknown"
    }
}

/** The three counters, or what they gained. */
private data class Counters(val tokens: Long, val output: Long, val millis: Long) {
    val outputPerSecond: Double get() = if (millis > 0 && output > 0) output * MILLIS_PER_SECOND / millis else 0.0
    val tokensPerMinute: Double get() = if (millis > 0 && tokens > 0) tokens * MILLIS_PER_MINUTE / millis else 0.0
    val isNegative: Boolean get() = tokens < 0 || output < 0 || millis < 0

    /** Time without tokens is possible; tokens without time cannot be a gain of timed messages. */
    val isTimed: Boolean get() = !isNegative && (millis > 0 || (tokens == 0L && output == 0L))

    operator fun plus(other: Counters) = Counters(tokens + other.tokens, output + other.output, millis + other.millis)

    operator fun minus(other: Counters) = Counters(tokens - other.tokens, output - other.output, millis - other.millis)

    companion object {
        val NONE = Counters(0, 0, 0)
        private const val MILLIS_PER_SECOND = 1_000.0
        private const val MILLIS_PER_MINUTE = 60_000.0

        fun of(counters: TimedCounters?): Counters? {
            val tokens = counters?.timedTokens ?: return null
            val output = counters.timedOutputTokens ?: return null
            val millis = counters.timedDurationMs ?: return null
            return Counters(tokens, output, millis).takeUnless { it.isNegative }
        }
    }
}

private data class Sample(val gain: Counters, val at: Instant) {
    fun isActive(now: Instant): Boolean = now.isBefore(at.plus(TokenRateTracker.ACTIVE))
}

/**
 * One computer's rate. Models that work side by side report in turns, so each model's last gain counts until it is
 * [too old][TokenRateTracker.ACTIVE], and the computer's rate covers all of them.
 */
private class DeviceRate {
    private var total: Counters? = null
    private var perModel: Map<String, Counters>? = null
    private var models: Map<String, Sample> = emptyMap()

    /** The gain that no model accounts for. [restIsApart]: it is known not to be part of [models]' gains. */
    private var rest: Sample? = null
    private var restIsApart = false

    /** Takes the next state. True when the count had to start over and an earlier rate is void. */
    fun observe(period: PeriodSummary, at: Instant): Boolean {
        val before = total
        val modelsBefore = perModel
        val now = if (period.throughputReported == false) null else Counters.of(period.throughput)
        total = now
        perModel = period.modelThroughput
            ?.mapNotNull { (name, value) -> Counters.of(value)?.let { name to it } }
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

    fun activeAt(now: Instant): Sample? {
        val active = (models.values + listOfNotNull(rest)).filter { it.isActive(now) }
        if (active.isEmpty()) return null
        return Sample(active.fold(Counters.NONE) { sum, sample -> sum + sample.gain }, active.maxOf { it.at })
    }

    private fun clear(): Boolean {
        val had = models.isNotEmpty() || rest != null
        models = emptyMap()
        rest = null
        return had
    }

    private fun add(gain: Counters, gains: Map<String, Counters>?, at: Instant) {
        val unnamed = gains?.let { gain - it.values.fold(Counters.NONE, Counters::plus) }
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
    private fun modelGains(before: Map<String, Counters>?, gain: Counters): Map<String, Counters>? {
        val now = perModel
        if (now == null || before == null || !now.keys.containsAll(before.keys)) return null
        val gains = now.mapValues { (name, counters) -> counters - (before[name] ?: Counters.NONE) }
        return gains.takeIf { all -> all.values.all { it.isTimed && !(gain - it).isNegative } }
    }
}
