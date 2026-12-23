package tokenmonitor.mobile.core.live

import java.time.Instant

/** What a live session puts first: in the status bar, and at the start of the notification's text. */
enum class LiveFigure {
    /** The share left of the followed window. */
    QuotaLeft,

    /** Output tokens per second. */
    OutputSpeed,

    /** All tokens per minute, cached input included. */
    TokenBurn,
}

/** How fast models are working. Null is "no reading", never zero. */
data class TokenRate(val outputPerSecond: Double?, val tokensPerMinute: Double?)

/** The latest [rate] across the hub's computers. It is too old to show from [until] on. */
data class RateReading(val rate: TokenRate, val until: Instant)
