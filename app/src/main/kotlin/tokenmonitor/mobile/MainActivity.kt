package tokenmonitor.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import tokenmonitor.mobile.ui.PlaceholderScreen
import tokenmonitor.mobile.ui.theme.TokenMonitorTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TokenMonitorTheme {
                PlaceholderScreen()
            }
        }
    }
}
