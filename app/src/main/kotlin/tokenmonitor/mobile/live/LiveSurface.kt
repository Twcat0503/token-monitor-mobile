package tokenmonitor.mobile.live

import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import tokenmonitor.mobile.R

/**
 * One way to draw the live card outside the app (ADR-0004). All of them dress the same ongoing notification; the
 * phone's switches decide afterwards whether a Live Update is promoted ([LiveSupport]).
 */
internal interface LiveSurface {
    val name: String

    /** Whether this Android version can draw it. */
    val available: Boolean

    fun dress(context: Context, builder: NotificationCompat.Builder, card: LiveCard)

    companion object {
        /** The best surface first; the last one works everywhere. */
        private val chain = listOf(LiveUpdateSurface, OngoingSurface)

        fun pick(): LiveSurface = chain.first { it.available }
    }
}

/**
 * Android 16's Live Update: pinned in the shade, on the lock screen, and as a status bar chip or an OEM capsule
 * such as ColorOS Fluid Cloud (docs/research/persistent-display.md sections 1 and 5.1).
 */
internal object LiveUpdateSurface : LiveSurface {
    override val name = "live-update"
    override val available get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA

    override fun dress(context: Context, builder: NotificationCompat.Builder, card: LiveCard) {
        builder.setRequestPromotedOngoing(true).setShortCriticalText(card.chip)
        val progress = card.progress ?: return
        val style = NotificationCompat.ProgressStyle().setProgress(progress).setStyledByProgress(true)
        // The break between two segments marks the threshold. A point there looks like a slider's handle on ColorOS.
        for (length in listOf(card.threshold, FULL - card.threshold)) {
            val segment = NotificationCompat.ProgressStyle.Segment(length)
            if (card.critical) segment.setColor(context.getColor(R.color.widget_critical))
            style.addProgressSegment(segment)
        }
        builder.setStyle(style)
    }
}

/** A plain ongoing notification, for every phone without Live Updates. */
internal object OngoingSurface : LiveSurface {
    override val name = "ongoing"
    override val available = true

    override fun dress(context: Context, builder: NotificationCompat.Builder, card: LiveCard) {
        builder.setStyle(NotificationCompat.BigTextStyle().setBigContentTitle(card.title).bigText(card.text))
        val progress = card.progress ?: return
        builder.setProgress(FULL, progress, false)
        // Since Android 12 the collapsed notification drops its text for the bar, so the title brings the figure.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && card.figure != null) {
            builder.setContentTitle("${card.title} · ${card.figure}")
        }
    }
}

private const val FULL = 100
