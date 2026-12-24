package tokenmonitor.mobile.ui.common

import android.content.Context
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import tokenmonitor.mobile.R
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private object Units {
    const val MINUTE_MS = 60_000L
    const val MINUTES_PER_HOUR = 60L
    const val HOURS_PER_DAY = 24L
    const val MINUTES_PER_DAY = MINUTES_PER_HOUR * HOURS_PER_DAY
    const val WEEK_AHEAD = 6L
}

/**
 * The current time, stepping once a minute on the minute, so countdowns never lag behind the clock. It is read again
 * whenever the screen comes back: a delay does not run on while the phone sleeps.
 */
@Composable
fun rememberMinuteClock(): Instant {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val now by produceState(Instant.now(), lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                value = Instant.now()
                delay(Units.MINUTE_MS - System.currentTimeMillis() % Units.MINUTE_MS)
            }
        }
    }
    return now
}

/** Whether a reset time is behind us, as it often is in a snapshot saved in an earlier session. */
fun hasPassed(resetsAt: Instant, now: Instant): Boolean = !resetsAt.isAfter(now)

/** "in 1 h 43 min" before the reset; afterwards it says so instead of counting down to zero. */
@Composable
fun countdownText(resetsAt: Instant, now: Instant): String = if (hasPassed(resetsAt, now)) {
    stringResource(R.string.overview_reset_passed)
} else {
    stringResource(R.string.overview_resets_in, durationText(Duration.between(now, resetsAt)))
}

/** The reset as TalkBack reads it for a window; [expiry] for a boundary that ends the window instead. */
@Composable
fun resetDescription(resetsAt: Instant?, now: Instant, expiry: Boolean = false): String = when {
    resetsAt == null -> stringResource(R.string.overview_no_reset)

    hasPassed(resetsAt, now) -> stringResource(
        if (expiry) R.string.expired_at else R.string.overview_reset_passed_at,
        clockText(resetsAt, now),
    )

    else -> stringResource(if (expiry) R.string.expires_at else R.string.overview_resets_at, clockText(resetsAt, now)) +
        " " + stringResource(R.string.overview_resets_in, durationText(Duration.between(now, resetsAt)))
}

@Composable
fun durationText(duration: Duration): String {
    val minutes = duration.toMinutes().coerceAtLeast(0)
    val hours = minutes / Units.MINUTES_PER_HOUR
    val days = hours / Units.HOURS_PER_DAY
    return when {
        minutes < 1 -> stringResource(R.string.duration_under_minute)

        hours < 1 -> stringResource(R.string.duration_minutes, minutes.toInt())

        days < 1 -> stringResource(
            R.string.duration_hours_minutes,
            hours.toInt(),
            (minutes % Units.MINUTES_PER_HOUR).toInt(),
        )

        else -> stringResource(R.string.duration_days_hours, days.toInt(), (hours % Units.HOURS_PER_DAY).toInt())
    }
}

/** A window length such as `5 h` or `7 d`, used only where the hub states one. */
@Composable
fun windowLengthText(minutes: Long): String = when {
    minutes % Units.MINUTES_PER_DAY == 0L -> stringResource(
        R.string.duration_days,
        (minutes / Units.MINUTES_PER_DAY).toInt(),
    )

    minutes % Units.MINUTES_PER_HOUR == 0L -> stringResource(
        R.string.duration_hours,
        (minutes / Units.MINUTES_PER_HOUR).toInt(),
    )

    else -> stringResource(R.string.duration_minutes, minutes.toInt())
}

@Composable
fun clockText(at: Instant, now: Instant): String =
    clockText(LocalContext.current, at, now, LocalConfiguration.current.locales[0])

/**
 * Time of day for today, weekday and time within the week, a date beyond it; follows the 12/24-hour setting.
 * Widgets call this directly because they render outside Compose UI.
 */
fun clockText(
    context: Context,
    at: Instant,
    now: Instant,
    locale: Locale = context.resources.configuration.locales[0],
): String {
    val zone = ZoneId.systemDefault()
    val days = ChronoUnit.DAYS.between(now.atZone(zone).toLocalDate(), at.atZone(zone).toLocalDate())
    val hour = hourSkeleton(context)
    return format(
        locale,
        at,
        when {
            days == 0L -> hour
            days in 1..Units.WEEK_AHEAD -> "EEE$hour"
            else -> "MMMd"
        },
    )
}

/** Just the time of day, where the countdown already says how far away it is. */
@Composable
fun timeOfDayText(at: Instant): String =
    format(LocalConfiguration.current.locales[0], at, hourSkeleton(LocalContext.current))

/** [timeOfDayText] for widgets, which render outside Compose UI. */
fun timeOfDayText(context: Context, at: Instant): String =
    format(context.resources.configuration.locales[0], at, hourSkeleton(context))

/**
 * The day under a widget row's time: null for today, the weekday within the coming week, the date
 * beyond it, as [clockText] would prefix them.
 */
fun dayText(context: Context, at: Instant, now: Instant): String? {
    val zone = ZoneId.systemDefault()
    val days = ChronoUnit.DAYS.between(now.atZone(zone).toLocalDate(), at.atZone(zone).toLocalDate())
    val locale = context.resources.configuration.locales[0]
    return when {
        days == 0L -> null
        days in 1..Units.WEEK_AHEAD -> format(locale, at, "EEE")
        else -> format(locale, at, "MMMd")
    }
}

private fun hourSkeleton(context: Context): String = if (DateFormat.is24HourFormat(context)) "Hm" else "hm"

private fun format(locale: Locale, at: Instant, skeleton: String): String =
    DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale)
        .format(at.atZone(ZoneId.systemDefault()))
