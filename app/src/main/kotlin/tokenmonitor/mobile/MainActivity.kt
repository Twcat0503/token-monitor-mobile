package tokenmonitor.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import tokenmonitor.mobile.core.log.LogArea
import tokenmonitor.mobile.log.AppLog
import tokenmonitor.mobile.ui.PlaceholderScreen
import tokenmonitor.mobile.ui.theme.TokenMonitorTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            AppLog.i(LogArea.App, "started version=${BuildConfig.VERSION_NAME} debug=${BuildConfig.DEBUG}")
        }
        enableEdgeToEdge()
        setContent {
            TokenMonitorTheme {
                PlaceholderScreen()
            }
        }
    }
}
