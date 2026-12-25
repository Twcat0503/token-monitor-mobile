package tokenmonitor.mobile.core.live

import tokenmonitor.mobile.core.model.Identity
import java.time.Instant

/** What a live session puts first: in the status bar, and at the start of the notification's text. */
enum class LiveFigure {
    /** The share left of the followed window. */
    QuotaLeft,

    /** Output tokens per second. */
    OutputSpeed,

    /** All tokens per minute, cached input included. */
    TokenBurn,
    ;

    /** This figure as a speed, for a session that follows no window and so has no quota to show. */
    val asSpeed: LiveFigure get() = if (this == QuotaLeft) OutputSpeed else this

    /** The speed that [asSpeed] is not. */
    val otherSpeed: LiveFigure get() = if (asSpeed == OutputSpeed) TokenBurn else OutputSpeed
}

/** How fast models are working. Null is "no reading", never zero. */
data class TokenRate(val outputPerSecond: Double?, val tokensPerMinute: Double?) {
    operator fun plus(other: TokenRate) = TokenRate(
        outputPerSecond = sum(outputPerSecond, other.outputPerSecond),
        tokensPerMinute = sum(tokensPerMinute, other.tokensPerMinute),
    )

    /** The speed that [figure] stands for. */
    fun of(figure: LiveFigure): Double? = if (figure.asSpeed ==
        LiveFigure.TokenBurn
    ) {
        tokensPerMinute
    } else {
        outputPerSecond
    }

    companion object {
        val NONE = TokenRate(null, null)

        private fun sum(one: Double?, other: Double?): Double? =
            if (one != null && other != null) one + other else one ?: other
    }
}

/** What timed replies added: tokens of every kind, those of the output, and how long the replies took. */
data class TimedGain(val tokens: Long, val output: Long, val millis: Long) {
    val rate: TokenRate get() = TokenRate(per(output, MILLIS_PER_SECOND), per(tokens, MILLIS_PER_MINUTE))

    operator fun plus(other: TimedGain) = TimedGain(tokens + other.tokens, output + other.output, millis + other.millis)

    operator fun minus(other: TimedGain) =
        TimedGain(tokens - other.tokens, output - other.output, millis - other.millis)

    private fun per(count: Long, unit: Double): Double? = if (count > 0 && millis > 0) count * unit / millis else null

    companion object {
        val NONE = TimedGain(0, 0, 0)
        private const val MILLIS_PER_SECOND = 1_000.0
        private const val MILLIS_PER_MINUTE = 60_000.0
    }
}

/**
 * One computer at work: its [ref] in the settings, its [name] on the hub, what it gained, and the part of that each
 * of its [models] accounts for. A model that cannot be told apart is missing from them.
 */
data class RateSource(
    val ref: String,
    val name: Identity?,
    val gain: TimedGain,
    val models: Map<String, TimedGain> = emptyMap(),
) {
    val rate: TokenRate get() = gain.rate

    /** The models with their own speeds, the fastest by [figure] first. */
    fun modelsBy(figure: LiveFigure): List<Pair<String, TokenRate>> = models.mapValues { it.value.rate }.fastest(figure)
}

/**
 * The latest token rate: the computers in [sources] were at work together, the last gain among them came in [at],
 * and it is too old to show from [until] on.
 */
data class RateReading(val sources: List<RateSource>, val at: Instant, val until: Instant) {
    /** Computers work side by side, so their speeds add up. */
    val rate: TokenRate get() = sources.map { it.rate }.fold(TokenRate.NONE, TokenRate::plus)

    /** The computers, the fastest by [figure] first. */
    fun sourcesBy(figure: LiveFigure): List<RateSource> =
        sources.sortedWith(compareByDescending<RateSource> { it.rate.of(figure) ?: 0.0 }.thenBy { it.name?.value })

    /**
     * Every model at work, the fastest by [figure] first. One that runs on several computers has the average speed
     * of its replies, as it has on a single computer, so the models do not add up to [rate].
     */
    fun modelsBy(figure: LiveFigure): List<Pair<String, TokenRate>> = sources.flatMap { it.models.entries }
        .groupingBy { it.key }
        .fold(TimedGain.NONE) { sum, model -> sum + model.value }
        .mapValues { it.value.rate }
        .fastest(figure)

    /** The same reading with the models under the names [resolve] gives; one computer's models of one name add up. */
    fun named(resolve: (String) -> String): RateReading = copy(
        sources = sources.map { source ->
            val models = source.models.entries.groupingBy { resolve(it.key) }
                .fold(TimedGain.NONE) { sum, model -> sum + model.value }
            source.copy(models = models)
        },
    )

    /** What [choice] leaves of it, "fastest" going by [figure]; null when nothing. */
    fun from(choice: SpeedSource, figure: LiveFigure): RateReading? = when (choice) {
        SpeedSource.All -> this
        SpeedSource.Fastest -> copy(sources = sourcesBy(figure).take(1))
        is SpeedSource.One -> copy(sources = sources.filter { it.ref == choice.ref })
    }.takeIf { it.sources.isNotEmpty() }
}

private fun Map<String, TokenRate>.fastest(figure: LiveFigure): List<Pair<String, TokenRate>> = toList().sortedWith(
    compareByDescending<Pair<String, TokenRate>> { it.second.of(figure) ?: 0.0 }.thenBy { it.first },
)
