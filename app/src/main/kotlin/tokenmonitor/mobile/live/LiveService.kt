package tokenmonitor.mobile.live

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.os.IBinder
import androidx.core.app.ServiceCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import tokenmonitor.mobile.core.live.LiveEnd
import tokenmonitor.mobile.core.live.LiveSession
import tokenmonitor.mobile.core.log.LogArea
import tokenmonitor.mobile.core.surface.WindowKey
import tokenmonitor.mobile.log.AppLog
import java.time.Instant

/**
 * The foreground service behind live mode (ADR-0004). It runs exactly as long as the session the user started, and
 * is not restarted when the system kills it: no session begins or resumes without the user.
 */
class LiveService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var run: LiveRun? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> intent.session()?.let(::begin)

            ACTION_STOP -> end(LiveEnd.Stopped)

            // The swipe may have been on a session that was replaced since.
            ACTION_DISMISS -> if (intent.startedAt() == run?.session?.startedAt) end(LiveEnd.Dismissed)

            ACTION_REFRESH -> run?.postAgain()

            ACTION_CHECK -> run?.step()
        }
        if (run == null) stopSelf(startId)
        return START_NOT_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        run?.step()
    }

    override fun onDestroy() {
        end(LiveEnd.Stopped)
        scope.cancel()
        super.onDestroy()
    }

    @SuppressLint("InlinedApi") // ServiceCompat leaves the type out on versions that lack it.
    private fun begin(session: LiveSession) {
        run?.close()
        val next = LiveRun(this, session, scope, ::end)
        ServiceCompat.startForeground(
            this,
            LiveNotifier.ID,
            next.firstNotification(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
        )
        run = next
        LiveMode.started(session)
        next.start()
    }

    private fun end(reason: LiveEnd) {
        val ending = run ?: return
        run = null
        ending.close()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        LiveMode.ended(reason, Instant.now())
        AppLog.i(LogArea.Surface, "live ended reason=${reason.name}")
        stopSelf()
    }

    companion object {
        private const val ACTION_START = "tokenmonitor.mobile.action.LIVE_START"
        private const val ACTION_STOP = "tokenmonitor.mobile.action.LIVE_STOP"
        private const val ACTION_DISMISS = "tokenmonitor.mobile.action.LIVE_DISMISS"
        private const val ACTION_REFRESH = "tokenmonitor.mobile.action.LIVE_REFRESH"
        private const val ACTION_CHECK = "tokenmonitor.mobile.action.LIVE_CHECK"
        private const val WINDOW = "window"
        private const val STARTED_AT = "startedAt"
        private const val ENDS_AT = "endsAt"
        private const val UNTIL_RESET = "untilReset"

        internal fun start(context: Context, session: LiveSession) = intent(context, ACTION_START)
            .apply { session.window?.let { putExtra(WINDOW, it.encode()) } }
            .putExtra(STARTED_AT, session.startedAt.toEpochMilli())
            .putExtra(ENDS_AT, session.endsAt.toEpochMilli())
            .putExtra(UNTIL_RESET, session.untilReset)

        internal fun stop(context: Context) = intent(context, ACTION_STOP)

        internal fun dismiss(context: Context, session: LiveSession) = intent(context, ACTION_DISMISS)
            .putExtra(STARTED_AT, session.startedAt.toEpochMilli())

        internal fun refresh(context: Context) = intent(context, ACTION_REFRESH)

        /** Asks the running session to look at the clock. */
        internal fun check(context: Context): PendingIntent =
            PendingIntent.getService(context, 0, intent(context, ACTION_CHECK), PendingIntent.FLAG_IMMUTABLE)

        private fun intent(context: Context, action: String) =
            Intent(context, LiveService::class.java).setAction(action)

        private fun Intent.startedAt(): Instant = Instant.ofEpochMilli(getLongExtra(STARTED_AT, 0))

        /** Without a window the session follows the token speed only; one that cannot be read starts nothing. */
        private fun Intent.session(): LiveSession? {
            val window = WindowKey.decode(getStringExtra(WINDOW))
            if (window == null && hasExtra(WINDOW)) return null
            return LiveSession(
                window = window,
                startedAt = startedAt(),
                endsAt = Instant.ofEpochMilli(getLongExtra(ENDS_AT, 0)),
                untilReset = getBooleanExtra(UNTIL_RESET, false),
            )
        }
    }
}
