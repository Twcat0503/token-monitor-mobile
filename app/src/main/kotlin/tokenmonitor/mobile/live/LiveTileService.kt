package tokenmonitor.mobile.live

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.annotation.RequiresApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import tokenmonitor.mobile.MainActivity
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.live.LivePlan
import tokenmonitor.mobile.core.live.LiveSession
import tokenmonitor.mobile.core.log.LogArea
import tokenmonitor.mobile.core.surface.SurfaceReading
import tokenmonitor.mobile.log.AppLog
import tokenmonitor.mobile.ui.common.clockText
import tokenmonitor.mobile.widget.WidgetData
import tokenmonitor.mobile.widget.WidgetSource
import java.time.Instant

/**
 * The Quick Settings tile: a tap stops live mode, or starts it with what the user followed last and for how long. Where
 * it cannot start as chosen (no data yet, a window or end that is not on offer now, notifications off, or the system
 * refuses), it opens the Live screen instead of starting something else.
 */
class LiveTileService : TileService() {
    private val scope = MainScope()
    private var showing: Job? = null

    override fun onStartListening() {
        showing?.cancel()
        showing = scope.launch { LiveMode.status.map { it.session }.distinctUntilChanged().collect(::show) }
    }

    override fun onStopListening() {
        showing?.cancel()
    }

    override fun onClick() {
        val stopping = LiveMode.status.value.session != null
        AppLog.i(LogArea.Surface, "tile clicked stopping=$stopping")
        if (stopping) LiveMode.stop(this) else scope.launch { if (!start()) openLiveScreen() }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun show(session: LiveSession?) {
        val tile = qsTile ?: return
        // The title in the manifest follows the phone's language, the text under it the app's own.
        tile.label = getString(R.string.live_title)
        tile.state = if (session != null) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = session?.let { getString(R.string.tile_until, clockText(this, it.endsAt, Instant.now())) }
        }
        tile.updateTile()
    }

    private suspend fun start(): Boolean {
        val now = Instant.now()
        val data = WidgetSource(this).load(now) as? WidgetData.Loaded ?: return false
        if (!LiveSupport.of(this).notifications) return false
        val display = data.display
        val windows = SurfaceReading.choices(data.snapshot, now, display.view)
        val plan = LivePlan.of(windows, display.live, display.overview.board, now)
        val session = plan.takeIf { it.asChosen }?.start(now) ?: return false
        return try {
            LiveMode.start(this, session)
            true
        } catch (refused: IllegalStateException) {
            // Android 12+ throws this kind where it does not count the tap as a reason to start.
            AppLog.w(LogArea.Surface, "tile start refused", refused)
            false
        }
    }

    @SuppressLint("StartActivityAndCollapseDeprecated") // The replacement came with Android 14.
    private fun openLiveScreen() {
        val intent = MainActivity.live(this, notificationsOff = !LiveSupport.of(this).notifications)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            startActivityAndCollapse(PendingIntent.getActivity(this, 0, intent, flags))
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }

    companion object {
        /** Asks the user to add the tile; [onAdded] hears whether it is there now, added just before or already. */
        @RequiresApi(Build.VERSION_CODES.TIRAMISU)
        fun offer(context: Context, onAdded: (Boolean) -> Unit) {
            context.getSystemService(StatusBarManager::class.java).requestAddTileService(
                ComponentName(context, LiveTileService::class.java),
                context.getString(R.string.live_title),
                Icon.createWithResource(context, R.drawable.ic_live),
                context.mainExecutor,
            ) { result ->
                AppLog.i(LogArea.Surface, "tile offered result=$result")
                onAdded(
                    result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED ||
                        result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED,
                )
            }
        }
    }
}
