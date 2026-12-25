package tokenmonitor.mobile.live

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import kotlinx.coroutines.withContext
import tokenmonitor.mobile.core.hub.ConnectionResult
import tokenmonitor.mobile.core.hub.FeedEvent
import tokenmonitor.mobile.core.hub.FeedStats
import tokenmonitor.mobile.core.hub.HubClient
import tokenmonitor.mobile.core.hub.StatsFeed
import tokenmonitor.mobile.core.hub.StatsResult
import tokenmonitor.mobile.core.hub.StreamEnd
import tokenmonitor.mobile.core.live.LiveEnd
import tokenmonitor.mobile.core.live.LiveFigure
import tokenmonitor.mobile.core.live.LiveSession
import tokenmonitor.mobile.core.live.LiveState
import tokenmonitor.mobile.core.live.Pace
import tokenmonitor.mobile.core.live.TokenRateTracker
import tokenmonitor.mobile.core.log.LogArea
import tokenmonitor.mobile.core.names.ModelNameProjection
import tokenmonitor.mobile.core.names.NameRules
import tokenmonitor.mobile.core.names.SharedModelNames
import tokenmonitor.mobile.core.sample.SampleSnapshot
import tokenmonitor.mobile.data.DisplaySettings
import tokenmonitor.mobile.data.DisplaySettingsStore
import tokenmonitor.mobile.data.HubRefresher
import tokenmonitor.mobile.data.HubSettings
import tokenmonitor.mobile.data.HubSettingsStore
import tokenmonitor.mobile.data.RefreshStore
import tokenmonitor.mobile.data.SnapshotStore
import tokenmonitor.mobile.data.displayDataStore
import tokenmonitor.mobile.data.hubDataStore
import tokenmonitor.mobile.data.refreshDataStore
import tokenmonitor.mobile.data.snapshotDataStore
import tokenmonitor.mobile.log.AppLog
import tokenmonitor.mobile.ui.logName
import tokenmonitor.mobile.widget.WidgetUpdates
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.util.concurrent.atomic.AtomicBoolean

/**
 * One session at work: it feeds the hub's states to the notification, the screens and the saved snapshot until
 * [onEnd] or [close]. Everything but parsing and storage happens on the main thread, which [scope] runs on.
 */
internal class LiveRun(
    context: Context,
    session: LiveSession,
    scope: CoroutineScope,
    private val onEnd: (LiveEnd) -> Unit,
) {
    private class Arrival(val stats: FeedStats, val at: Instant)

    private val rates = TokenRateTracker()

    /** Whether the hub was out of reach since the last state shown; the feed's thread sets it. */
    private val interrupted = AtomicBoolean()

    private val app = context.applicationContext
    private val hubs = HubSettingsStore(app.hubDataStore)
    private val displays = DisplaySettingsStore(app.displayDataStore)
    private val snapshots = SnapshotStore(app.snapshotDataStore)
    private val refresher = HubRefresher(hubs, snapshots, RefreshStore(app.refreshDataStore), WidgetUpdates(app))

    // The service's own context, unlike the application's, always has the app's current language.
    private val surface = LiveSurface.pick()
    private val cards = LiveCards(context, surface.detailLines)
    private val notifier = LiveNotifier(context, session, surface)
    private val alarm = MomentAlarm(app, LiveService.check(app), ::step)
    private val blocking = BlockListener(app, ::step)
    private val scope = scope + Job(scope.coroutineContext.job)

    private var state = LiveState(session)
    private var display = DisplaySettings()
    private var sample = false

    /** The model names the user's computers share, as the app last read them from the hub. */
    private var sharedNames: SharedModelNames? = null
    private var feed: StatsFeed? = null
    private var closed = false

    /** Whether the notification has nothing to show, which takes it out of the status bar. */
    private var quiet = session.window == null
    private val arrivals = MutableStateFlow<Arrival?>(null)
    private val saving = Pace(SAVE_GAP)

    val session: LiveSession get() = state.session

    fun firstNotification(): Notification = notifier.first(cards.of(state, display, sample, Instant.now()))

    fun start() {
        blocking.listen()
        scope.launch {
            val hub = hubs.settings.first()
            display = displays.settings.first()
            sample = display.sampleMode
            AppLog.i(LogArea.Surface, "live started surface=${notifier.surfaceName} sample=$sample")
            endWhenSourceChanges(hub)
            when {
                sample -> state = state.received(
                    SampleSnapshot.create(session.startedAt),
                    session.startedAt,
                    SampleSnapshot.reading(session.endsAt),
                )

                hub == null -> return@launch onEnd(LiveEnd.SourceChanged)

                else -> follow(hub)
            }
            step()
            reportPromotion()
        }
    }

    /** Ends the session if its time has come; otherwise shows what changed and plans the next change. */
    fun step() {
        if (closed) return
        val now = Instant.now()
        val card = card(now)
        val end = state.end(now) ?: LiveEnd.Hidden.takeUnless { notifier.show(card) }
        if (end != null) return onEnd(end)
        val rate = state.rate(now, display.speed, display.liveFigure)
        LiveMode.moved(session, rate)
        if (card.quiet != quiet) {
            quiet = card.quiet
            reportPromotion()
        }
        val rateShown = session.window == null || display.liveFigure != LiveFigure.QuotaLeft
        val rateGone = rate?.until?.takeIf { rateShown }
        alarm.set(state.nextChange(now, ZoneId.systemDefault(), rateGone), session.endsAt)
    }

    /** After a visit to the system's settings: an unchanged notification is only promoted when posted again. */
    fun postAgain() {
        if (closed) return
        if (!notifier.show(card(Instant.now()), again = true)) return onEnd(LiveEnd.Hidden)
        reportPromotion()
    }

    fun close() {
        closed = true
        feed?.stop()
        alarm.cancel()
        blocking.cancel()
        scope.cancel()
    }

    private fun card(now: Instant) = cards.of(state, display, sample, now)

    private fun endWhenSourceChanges(hub: HubSettings?) {
        scope.launch {
            combine(hubs.settings, displays.settings, ::Pair).collect { (newHub, newDisplay) ->
                if (newHub != hub || newDisplay.sampleMode != sample) return@collect onEnd(LiveEnd.SourceChanged)
                display = newDisplay
                step()
            }
        }
    }

    private suspend fun follow(hub: HubSettings) {
        val record = snapshots.read(hub.address)
        val saved = withContext(Dispatchers.Default) {
            sharedNames = record?.names()
            record?.snapshot()
        }
        if (record != null && saved != null) state = state.copy(snapshot = saved, receivedAt = record.fetchedAt)
        val client = HubClient(hub.address, hub.secret, http = HubClient.defaultHttpClient())
        val feed = StatsFeed(client) { event -> onEvent(hub, event) }
        this.feed = feed
        scope.launch(Dispatchers.IO) { feed.run() }
        scope.launch { showArrivals(hub) }
        scope.launch { saveArrivals(hub) }
    }

    /** On the feed's thread. A newer arrival replaces one that was not shown yet. */
    private fun onEvent(hub: HubSettings, event: FeedEvent) {
        when (event) {
            is FeedEvent.Updated -> arrivals.value = Arrival(event.stats, Instant.now())

            is FeedEvent.StreamLost -> {
                interrupted.set(true)
                AppLog.i(
                    LogArea.Stream,
                    "stream lost reason=${event.end.logName()} polling=${event.polling} retryIn=${event.retryIn}",
                )
            }

            is FeedEvent.PollFailed -> {
                interrupted.set(true)
                scope.launch { onFailure(hub, event.reason) }
            }
        }
    }

    private suspend fun showArrivals(hub: HubSettings) {
        arrivals.filterNotNull().collect { arrival ->
            val rules = NameRules.of(display.modelNames, sharedNames)
            val (snapshot, names) = withContext(Dispatchers.Default) {
                val snapshot = arrival.stats.snapshot
                snapshot to rules?.let { ModelNameProjection.names(snapshot, it) }
            }
            val only = display.speed.only
            val rate = rates.observe(snapshot, arrival.at, resumed = interrupted.getAndSet(false), only)
            state = state.received(snapshot, arrival.at, names?.let { rate?.named(it::resolve) } ?: rate, only)
            LiveMode.received(LiveNews(hub.address, snapshot, arrival.at))
            step()
            delay(SHOW_GAP.toMillis())
        }
    }

    private suspend fun saveArrivals(hub: HubSettings) {
        var saved: Arrival? = null
        arrivals.filterNotNull().collect {
            delay(saving.waitAt(System.nanoTime()).toMillis())
            val newest = arrivals.value
            if (newest == null || newest === saved) return@collect
            val stats = newest.stats
            val result = withContext(Dispatchers.Default) { StatsResult.Loaded(stats.snapshot, stats.body) }
            refresher.record(hub.address, result, newest.at, urgent = false)
            saving.ranAt(System.nanoTime())
            saved = newest
        }
    }

    private suspend fun onFailure(hub: HubSettings, reason: ConnectionResult) {
        AppLog.w(LogArea.Stream, "poll failed reason=${reason.logName()}")
        state = state.failed()
        saving.reset()
        refresher.record(hub.address, StatsResult.Failed(reason), Instant.now(), urgent = false)
        step()
    }

    private fun reportPromotion() {
        scope.launch {
            delay(POSTED_AFTER.toMillis())
            LiveMode.promoted(notifier.isPromoted())
            AppLog.i(LogArea.Surface, "live promoted=${notifier.isPromoted()}")
        }
    }

    private companion object {
        /** A hub can send several states a second; each one shown is parsed and may post a notification. */
        val SHOW_GAP: Duration = Duration.ofSeconds(1)

        /** Each save rewrites the whole snapshot and redraws the widgets (ADR-0008). */
        val SAVE_GAP: Duration = Duration.ofMinutes(1)
        val POSTED_AFTER: Duration = Duration.ofMillis(700)
    }
}

private fun StreamEnd.logName(): String = when (this) {
    StreamEnd.Closed -> "Closed"
    is StreamEnd.OutOfStep -> "OutOfStep.${fault.name}"
    is StreamEnd.Failed -> reason.logName()
}

/** Tells when the user blocks the notification in the system's settings; before Android 9 nothing does. */
private class BlockListener(private val context: Context, private val onChange: () -> Unit) {
    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = onChange()
    }

    @SuppressLint("InlinedApi") // Older versions never send these.
    fun listen() {
        val filter = IntentFilter(NotificationManager.ACTION_APP_BLOCK_STATE_CHANGED)
        filter.addAction(NotificationManager.ACTION_NOTIFICATION_CHANNEL_BLOCK_STATE_CHANGED)
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    fun cancel() = context.unregisterReceiver(receiver)
}
