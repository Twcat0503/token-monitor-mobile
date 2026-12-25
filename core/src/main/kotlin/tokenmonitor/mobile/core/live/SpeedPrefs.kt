package tokenmonitor.mobile.core.live

import tokenmonitor.mobile.core.model.DeviceSummary
import tokenmonitor.mobile.core.summary.ShortDigest
import java.time.Duration

/** Which computers the token speed counts. */
sealed interface SpeedSource {
    /** Every computer at work; their speeds add up. */
    data object All : SpeedSource

    /** The fastest of the computers at work. */
    data object Fastest : SpeedSource

    /** One computer, by its [ref][DeviceSummary.ref]. */
    data class One(val ref: String) : SpeedSource

    fun encode(): String = when (this) {
        All -> ALL
        Fastest -> FASTEST
        is One -> ONE + ref
    }

    companion object {
        private const val ALL = "all"
        private const val FASTEST = "fastest"
        private const val ONE = "one:"

        /** Anything unknown reads as [All]. */
        fun decode(text: String?): SpeedSource = when {
            text == FASTEST -> Fastest
            text != null && text.startsWith(ONE) && text.length > ONE.length -> One(text.removePrefix(ONE))
            else -> All
        }
    }
}

/** What settings call a computer: a one-way digest of its id on the hub, so that the id itself is not stored. */
val DeviceSummary.ref: String get() = ShortDigest.of(deviceId?.value ?: "unknown")

/** How long a speed stays on show after the last reply behind it. */
enum class SpeedStay(val duration: Duration) {
    Moment(TokenRateTracker.ACTIVE),
    HalfMinute(Duration.ofMinutes(1).dividedBy(2)),
    Minute(Duration.ofMinutes(1)),
    ThreeMinutes(TokenRateTracker.HOLD),
}

/**
 * How live mode shows the token speed. [models], [computers] and [bothSpeeds] are for a notification that shows
 * nothing else; beside a window there is no room for them.
 */
data class SpeedPrefs(
    val source: SpeedSource = SpeedSource.All,
    /** The names of the models at work. */
    val models: Boolean = true,
    /** The names of the computers at work, which say something about their owner: only when the user asks. */
    val computers: Boolean = false,
    /** Output speed and token burn together, the chosen one first. */
    val bothSpeeds: Boolean = false,
    /** Once every session has finished its turn. */
    val afterWork: SpeedStay = SpeedStay.Moment,
    /** While a session is still in its turn, between two replies. */
    val inPauses: SpeedStay = SpeedStay.ThreeMinutes,
) {
    /** [inPauses] in effect: a speed that goes during a pause must not come back when the work ends. */
    val pauseStay: SpeedStay get() = maxOf(inPauses, afterWork)

    /** The one computer that is counted, else null. */
    val only: String? get() = (source as? SpeedSource.One)?.ref
}
