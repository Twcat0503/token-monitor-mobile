package tokenmonitor.mobile

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.service.quicksettings.TileService
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import tokenmonitor.mobile.core.log.LogArea
import tokenmonitor.mobile.log.AppLog
import tokenmonitor.mobile.ui.AppRoot
import tokenmonitor.mobile.ui.AppViewModel
import tokenmonitor.mobile.ui.Opening
import tokenmonitor.mobile.ui.Tab
import tokenmonitor.mobile.ui.UpdateWatch
import tokenmonitor.mobile.ui.theme.TokenMonitorTheme
import tokenmonitor.mobile.ui.theme.isDark
import tokenmonitor.mobile.widget.WidgetPreviews

class MainActivity : ComponentActivity() {
    private val viewModel: AppViewModel by viewModels { AppViewModel.factory(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            AppLog.i(LogArea.App, "started version=${BuildConfig.VERSION_NAME} debug=${BuildConfig.DEBUG}")
            openWhatWasAsked(intent)
            lifecycleScope.launch { WidgetPreviews.publishIfNeeded(this@MainActivity) }
        }
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            val dark = isDark(state.display.theme)
            DisposableEffect(dark) {
                // Both bars follow the app's theme, which may differ from the system's.
                val bars = if (dark) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(bars, bars)
                onDispose {}
            }
            TokenMonitorTheme(darkTheme = dark, wallpaperColors = state.display.wallpaperColors) {
                UpdateWatch(viewModel.updater)
                AppRoot(viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openWhatWasAsked(intent)
    }

    private fun openWhatWasAsked(intent: Intent) {
        // The second action is the system's, for a long press on the Quick Settings tile.
        if (intent.action == ACTION_LIVE || intent.action == TileService.ACTION_QS_TILE_PREFERENCES) {
            return viewModel.open(Opening.Live(intent.getBooleanExtra(EXTRA_NOTIFICATIONS_OFF, false)))
        }
        val name = intent.getStringExtra(EXTRA_TAB) ?: return
        Tab.entries.firstOrNull { it.name == name }?.let { viewModel.open(Opening.OnTab(it)) }
    }

    companion object {
        private const val EXTRA_TAB = "tokenmonitor.mobile.extra.TAB"
        private const val EXTRA_NOTIFICATIONS_OFF = "tokenmonitor.mobile.extra.NOTIFICATIONS_OFF"
        private const val ACTION_LIVE = "tokenmonitor.mobile.action.OPEN_LIVE"
        private const val OPEN_FLAGS =
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP

        /**
         * Opens the app on [tab], or where it was, bringing an existing task forward instead of stacking a copy.
         * Each tab gets its own action so widget taps leading to different tabs never share one pending intent.
         */
        fun intent(context: Context, tab: Tab?): Intent = Intent(context, MainActivity::class.java)
            .setAction("tokenmonitor.mobile.action.OPEN_${tab?.name ?: "APP"}")
            .addFlags(OPEN_FLAGS)
            .apply { if (tab != null) putExtra(EXTRA_TAB, tab.name) }

        /** Opens the app on the Live screen, which with [notificationsOff] says why live mode did not start. */
        fun live(context: Context, notificationsOff: Boolean): Intent = Intent(context, MainActivity::class.java)
            .setAction(ACTION_LIVE)
            .addFlags(OPEN_FLAGS)
            .putExtra(EXTRA_NOTIFICATIONS_OFF, notificationsOff)
    }
}
