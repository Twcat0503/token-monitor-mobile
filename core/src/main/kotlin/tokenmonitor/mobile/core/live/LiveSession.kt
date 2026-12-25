package tokenmonitor.mobile.core.live

import tokenmonitor.mobile.core.surface.WindowKey
import java.time.Duration
import java.time.Instant

private object Hours {
    const val SHORT = 1L
    const val MEDIUM = 3L
    const val LONG = 8L
    const val LONGEST = 12L
}

/** How long a live session runs. Every choice ends on its own (ADR-0004). */
enum class LiveLength(val duration: Duration?) {
    UntilReset(null),
    OneHour(Duration.ofHours(Hours.SHORT)),
    ThreeHours(Duration.ofHours(Hours.MEDIUM)),
    EightHours(Duration.ofHours(Hours.LONG)),
    ;

    companion object {
        /** The choices for a window resetting at [resetsAt]; one too far away would leave the session open-ended. */
        fun offered(resetsAt: Instant?, now: Instant): List<LiveLength> =
            entries.filter { it.duration != null || LiveSession.canWaitFor(resetsAt, now) }
    }
}

/** Why a session ended. */
enum class LiveEnd {
    TimeUp,
    WindowReset,
    Stopped,

    /** The user swiped the notification away, which must not come back in the same session (ADR-0004). */
    Dismissed,

    /** The hub was changed or disconnected, or sample data was switched. */
    SourceChanged,

    /** The notification can no longer be shown, and a session never runs unseen. */
    Hidden,
}

/**
 * One user-started session that follows [window] until [endsAt], or only the token speed when that is null.
 * [confirmed]: the hub has said during this session when the window resets; until then [endsAt] comes from the
 * reading it was started with.
 */
data class LiveSession(
    val window: WindowKey?,
    val startedAt: Instant,
    val endsAt: Instant,
    val untilReset: Boolean,
    val confirmed: Boolean = false,
) {
    /**
     * The session once the hub says the window resets at [reported]. A small move is the hub correcting itself, and
     * the end moves along; a jump means the window has already started over, so the session ends now. The first word
     * from the hub only corrects the end: a session can start from a saved reading, and the reset of a window that
     * is not in use moves on with the clock.
     */
    fun following(reported: Instant?, now: Instant): LiveSession = when {
        !untilReset || reported == null -> this
        confirmed && reported.isAfter(endsAt.plus(DRIFT)) -> copy(endsAt = minOf(now, endsAt))
        else -> copy(endsAt = minOf(reported, startedAt.plus(LONGEST)), confirmed = true)
    }

    companion object {
        /** No session outlasts this, whatever the hub reports. */
        val LONGEST: Duration = Duration.ofHours(Hours.LONGEST)
        private val DRIFT = Duration.ofMinutes(30)

        fun canWaitFor(resetsAt: Instant?, now: Instant): Boolean =
            resetsAt != null && resetsAt.isAfter(now) && !resetsAt.isAfter(now.plus(LONGEST))

        /** Null when [length] waits for a reset that is unknown, past or too far away. */
        fun start(window: WindowKey?, length: LiveLength, resetsAt: Instant?, now: Instant): LiveSession? {
            val endsAt = length.duration?.let(now::plus) ?: resetsAt?.takeIf { canWaitFor(it, now) } ?: return null
            return LiveSession(window, startedAt = now, endsAt = endsAt, untilReset = length.duration == null)
        }
    }
}
