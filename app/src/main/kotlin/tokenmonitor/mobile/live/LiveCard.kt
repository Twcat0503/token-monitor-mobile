package tokenmonitor.mobile.live

import android.content.Context
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.format.unbroken
import tokenmonitor.mobile.core.live.LiveSession
import tokenmonitor.mobile.core.live.LiveState
import tokenmonitor.mobile.core.summary.AccountLabels
import tokenmonitor.mobile.core.summary.QuotaRow
import tokenmonitor.mobile.core.surface.WindowKey
import tokenmonitor.mobile.core.surface.WindowReading
import tokenmonitor.mobile.data.DisplaySettings
import tokenmonitor.mobile.data.LiveIcon
import tokenmonitor.mobile.ui.common.chipText
import tokenmonitor.mobile.ui.common.clockText
import tokenmonitor.mobile.ui.common.liveText
import tokenmonitor.mobile.ui.common.percentText
import tokenmonitor.mobile.ui.common.providerName
import tokenmonitor.mobile.ui.common.shareValue
import tokenmonitor.mobile.ui.common.shown
import tokenmonitor.mobile.ui.common.title
import tokenmonitor.mobile.ui.common.windowName
import java.time.Instant
import kotlin.math.roundToInt

/**
 * Everything the live notification says. It is posted again only when this changes, so it holds clock times and
 * whole percentages, never countdowns. Like widgets, it carries no email, account name or address, and the names of
 * computers only when the user turned them on.
 */
internal data class LiveCard(
    val title: String,
    val text: String,
    /**
     * Beside the app's name: the sample mark, the account when it has siblings or the number of computers added up,
     * and when the session ends.
     */
    val note: String?,
    /** The status bar chip and OEM capsules show about seven characters, so this is one short figure. */
    val chip: String?,
    /** The figure that leads [text], with its unit or what it counts. */
    val figure: String?,
    /** What is left, 0..100, as on every meter of the app. */
    val progress: Int?,
    val critical: Boolean,
    val threshold: Int,
    /** Nothing to show right now: the notification stays in the shade, where Android wants it, and nowhere else. */
    val quiet: Boolean = false,
    /** What the expanded notification says in place of [text]. */
    val details: String? = null,
    val icon: LiveIcon = LiveIcon.Clock,
)

/** Builds a [LiveCard] in the user's language and display settings, with up to [detailLines] lines of details. */
internal class LiveCards(private val context: Context, private val detailLines: Int) {
    fun of(state: LiveState, display: DisplaySettings, sample: Boolean, now: Instant): LiveCard {
        val window = state.session.window
        val card = if (window == null) {
            speed(state, display, sample, now)
        } else {
            window(
                window,
                state,
                display,
                sample,
                now,
            )
        }
        return card.copy(icon = display.liveIcon)
    }

    /** The token speed and nothing else, for a session without a window. */
    private fun speed(state: LiveState, display: DisplaySettings, sample: Boolean, now: Instant): LiveCard {
        val figure = display.liveFigure.asSpeed
        val reading = state.rate(now, display.speed, figure)
        val rate = reading?.rate
        val speed = rate?.liveText(context.resources, display, figure)
        val other = rate?.takeIf { display.speed.bothSpeeds }?.liveText(context.resources, display, figure.otherSpeed)
        val named = reading?.takeIf { speed != null }
        val lines = SpeedLines(context, display)
        return LiveCard(
            title = speed?.let { listOfNotNull(it, other).joinToString(SEPARATOR) }
                ?: context.getString(R.string.live_speed),
            text = named?.let(lines::brief) ?: context.getString(
                when {
                    speed != null -> figure.title
                    state.failing -> R.string.live_no_answer
                    state.snapshot == null -> R.string.live_waiting
                    else -> R.string.live_speed_idle
                },
            ),
            details = named?.let { lines.full(it, detailLines) },
            note = note(state.session, sample, named?.let(lines::count), now),
            figure = null,
            chip = rate?.chipText(context.resources, display, figure),
            progress = null,
            critical = false,
            threshold = display.view.criticalPercent,
            quiet = speed == null,
        )
    }

    private fun window(
        key: WindowKey,
        state: LiveState,
        display: DisplaySettings,
        sample: Boolean,
        now: Instant,
    ): LiveCard {
        val reading = state.reading(now, display.view)
        val shown = reading as? WindowReading.Shown
        val row = shown?.row
        val remaining = row?.remainingShare?.takeUnless { shown.resetPassed }
        val outdated = state.outdatedSince(now).takeUnless { sample }
        val rate = state.rate(now, display.speed, display.liveFigure)?.rate
        val tag = row?.let {
            val providers = state.snapshot?.limits?.providers.orEmpty()
            AccountLabels.distinguishing(it.provider, providers, display.view, onSurface = true)
        }
        return LiveCard(
            title = title(key),
            text = when {
                reading == null && state.failing -> context.getString(R.string.live_no_answer)
                reading == null -> context.getString(R.string.live_waiting)
                shown == null -> context.getString(R.string.widget_window_gone_title)
                shown.resetPassed -> context.getString(R.string.live_reset_passed, clock(shown.row, now))
                else -> figures(shown.row, rate?.liveText(context.resources, display), display, outdated, now)
            },
            note = note(state.session, sample, tag, now),
            figure = rate?.liveText(context.resources, display) ?: remaining?.let { share(it, display) },
            chip = rate?.chipText(context.resources, display) ?: remaining?.let { percentText(display.shown(it)) },
            progress = remaining?.let { (it * FULL).roundToInt() },
            critical = remaining != null && row.isCritical,
            threshold = display.view.criticalPercent,
        )
    }

    private fun note(session: LiveSession, sample: Boolean, whose: String?, now: Instant): String? = listOfNotNull(
        context.getString(R.string.widget_sample).takeIf { sample },
        whose,
        until(session, now),
    ).joinToString(SEPARATOR).ifEmpty { null }

    /** From the key alone, so the first notification is right before any data was read. */
    private fun title(key: WindowKey): String = context.getString(
        R.string.provider_window,
        providerName(context.resources, key.provider),
        windowName(context.resources, key.kind, key.label),
    )

    private fun figures(
        row: QuotaRow,
        rate: String?,
        display: DisplaySettings,
        outdated: Instant?,
        now: Instant,
    ): String = listOfNotNull(
        context.getString(R.string.overview_critical).takeIf { row.isCritical },
        rate,
        row.remainingShare?.let { share(it, display) },
        if (outdated != null) {
            context.getString(R.string.widget_as_of, clockText(context, outdated, now))
        } else {
            clock(row, now)?.let { context.getString(R.string.live_resets, it) }
        },
    ).joinToString(BREAKING_SEPARATOR) { it.unbroken() }.ifEmpty { context.getString(R.string.overview_no_reset) }

    private fun share(remaining: Double, display: DisplaySettings): String =
        context.getString(display.shareValue(), percentText(display.shown(remaining)))

    private fun clock(row: QuotaRow, now: Instant): String? = row.window.resetsAt?.let { clockText(context, it, now) }

    /** A session that waits for the reset ends at the time the text already gives. */
    private fun until(session: LiveSession, now: Instant): String? = session.endsAt.takeUnless { session.untilReset }
        ?.let { context.getString(R.string.live_until, clockText(context, it, now)) }

    private companion object {
        const val SEPARATOR = " · "

        /** The line may wrap, but only after the dot. */
        const val BREAKING_SEPARATOR = "\u00A0· "
        const val FULL = 100
    }
}
