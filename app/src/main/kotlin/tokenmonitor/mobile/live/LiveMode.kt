package tokenmonitor.mobile.live

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import tokenmonitor.mobile.core.hub.HubAddress
import tokenmonitor.mobile.core.live.LiveEnd
import tokenmonitor.mobile.core.live.LiveSession
import tokenmonitor.mobile.core.live.RateReading
import tokenmonitor.mobile.core.model.StatsSnapshot
import java.time.Instant

/** [session] runs, or the last one [ended]; both null when none ran since the app started. */
data class LiveStatus(
    val session: LiveSession? = null,
    /** The system shows the notification as a Live Update, which OEM capsules build on. */
    val promoted: Boolean = false,
    /** The latest token rate the session worked out, until it is too old to show. */
    val rate: RateReading? = null,
    val ended: Ended? = null,
) {
    data class Ended(val reason: LiveEnd, val at: Instant)
}

/** A state the running session received from [hub], for the screens to show without fetching it again. */
class LiveNews(val hub: HubAddress, val snapshot: StatsSnapshot, val at: Instant)

/**
 * The one live session, as [LiveService] reports it. In memory only: a session never outlives its process, so
 * nothing can start one again on its own.
 */
object LiveMode {
    private val mutableStatus = MutableStateFlow(LiveStatus())
    val status: StateFlow<LiveStatus> = mutableStatus.asStateFlow()

    private val mutableNews = MutableStateFlow<LiveNews?>(null)
    val news: StateFlow<LiveNews?> = mutableNews.asStateFlow()

    /**
     * Starts [session], in place of a running one. From Android 12 on the system throws an [IllegalStateException]
     * unless the user has just acted on the app: on a visible screen, or on its tile where the version counts that.
     */
    fun start(context: Context, session: LiveSession) =
        ContextCompat.startForegroundService(context, LiveService.start(context, session))

    fun stop(context: Context) = send(context, LiveService.stop(context))

    /** Posts the notification again, after the user may have changed what the system lets it do. */
    fun refresh(context: Context) = send(context, LiveService.refresh(context))

    private fun send(context: Context, intent: Intent) {
        if (status.value.session != null) context.startService(intent)
    }

    internal fun started(session: LiveSession) {
        mutableStatus.value = LiveStatus(session)
    }

    internal fun moved(session: LiveSession, rate: RateReading?) =
        mutableStatus.update { it.copy(session = session, rate = rate) }

    internal fun promoted(promoted: Boolean) = mutableStatus.update { it.copy(promoted = promoted) }

    internal fun received(news: LiveNews) {
        mutableNews.value = news
    }

    internal fun ended(reason: LiveEnd, at: Instant) {
        mutableStatus.value = LiveStatus(ended = LiveStatus.Ended(reason, at))
        mutableNews.value = null
    }
}
