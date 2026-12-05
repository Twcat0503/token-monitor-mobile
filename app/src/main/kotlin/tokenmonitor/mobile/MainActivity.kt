package tokenmonitor.mobile

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import tokenmonitor.mobile.core.log.LogArea
import tokenmonitor.mobile.log.AppLog
import tokenmonitor.mobile.ui.AppRoot
import tokenmonitor.mobile.ui.AppViewModel
import tokenmonitor.mobile.ui.theme.TokenMonitorTheme

class MainActivity : ComponentActivity() {
    private val viewModel: AppViewModel by viewModels { AppViewModel.factory(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            AppLog.i(LogArea.App, "started version=${BuildConfig.VERSION_NAME} debug=${BuildConfig.DEBUG}")
        }
        // Every screen opens on the navy shell, so the status bar always needs light icons.
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        setContent {
            TokenMonitorTheme {
                AppRoot(viewModel)
            }
        }
    }
}
