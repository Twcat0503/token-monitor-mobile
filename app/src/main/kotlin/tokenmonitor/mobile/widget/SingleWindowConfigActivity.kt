package tokenmonitor.mobile.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.model.ProviderLimit
import tokenmonitor.mobile.core.prefs.ViewPrefs
import tokenmonitor.mobile.core.summary.AccountLabels
import tokenmonitor.mobile.core.summary.QuotaRow
import tokenmonitor.mobile.core.surface.SurfaceReading
import tokenmonitor.mobile.core.surface.WindowKey
import tokenmonitor.mobile.data.DisplaySettings
import tokenmonitor.mobile.data.DisplaySettingsStore
import tokenmonitor.mobile.data.displayDataStore
import tokenmonitor.mobile.ui.common.CriticalMark
import tokenmonitor.mobile.ui.common.OptionRow
import tokenmonitor.mobile.ui.common.PageColumn
import tokenmonitor.mobile.ui.common.PageFrame
import tokenmonitor.mobile.ui.common.QuietLine
import tokenmonitor.mobile.ui.common.UNKNOWN
import tokenmonitor.mobile.ui.common.clockText
import tokenmonitor.mobile.ui.common.percentText
import tokenmonitor.mobile.ui.common.providerName
import tokenmonitor.mobile.ui.common.shareLabel
import tokenmonitor.mobile.ui.common.shareValue
import tokenmonitor.mobile.ui.common.shown
import tokenmonitor.mobile.ui.common.windowName
import tokenmonitor.mobile.ui.theme.Look
import tokenmonitor.mobile.ui.theme.TokenMonitorTheme
import tokenmonitor.mobile.ui.theme.isDark
import java.time.Instant

/**
 * [loaded]: a snapshot was read, so an empty [windows] means the hub reports none rather than no data yet.
 * [providers]: every account the hub reports, to tell several accounts of one provider apart.
 */
private data class Choices(
    val windows: List<Pair<WindowKey, QuotaRow>>,
    val loaded: Boolean,
    val current: WindowKey?,
    val now: Instant,
    val providers: List<ProviderLimit>,
    val display: DisplaySettings,
) {
    val prefs: ViewPrefs get() = display.view
}

/**
 * Picks the window a single-window widget follows. Placement does not require it on Android 12+ (the widget
 * follows the tightest window until the user picks one by long press); older versions show it when placing.
 */
class SingleWindowConfigActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val appWidgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, INVALID)
        setResult(RESULT_CANCELED, result(appWidgetId))
        if (!isSingleWindowWidget(appWidgetId)) {
            finish()
            return
        }
        val settings = DisplaySettingsStore(applicationContext.displayDataStore).settings
        setContent {
            val display by settings.collectAsStateWithLifecycle(DisplaySettings())
            val dark = isDark(display.theme)
            DisposableEffect(dark) {
                enableEdgeToEdge(barStyle(dark), barStyle(dark))
                onDispose {}
            }
            TokenMonitorTheme(darkTheme = dark, wallpaperColors = display.wallpaperColors) {
                val choices by produceState<Choices?>(null) { value = load(appWidgetId) }
                ConfigScreen(choices, onPick = { pick(appWidgetId, it) }, onClose = ::finish)
            }
        }
    }

    private suspend fun load(appWidgetId: Int): Choices {
        val now = Instant.now()
        val data = WidgetSource(this).load(now)
        val loaded = data as? WidgetData.Loaded
        val display = loaded?.display ?: DisplaySettings()
        val windows = loaded?.let { SurfaceReading.choices(it.snapshot, now, display.view) }.orEmpty()
        val current = SingleWindowWidget.choice(this, appWidgetId)
        val providers = loaded?.snapshot?.limits?.providers.orEmpty()
        return Choices(windows, loaded != null, current, now, providers, display)
    }

    private fun pick(appWidgetId: Int, key: WindowKey?) {
        lifecycleScope.launch {
            SingleWindowWidget.choose(this@SingleWindowConfigActivity, appWidgetId, key)
            setResult(RESULT_OK, result(appWidgetId))
            finish()
        }
    }

    /** The activity is exported for the launcher, so it refuses ids that belong to another widget. */
    private fun isSingleWindowWidget(appWidgetId: Int): Boolean = appWidgetId != INVALID &&
        AppWidgetManager.getInstance(this).getAppWidgetInfo(appWidgetId)?.provider ==
        ComponentName(this, SingleWindowReceiver::class.java)

    private fun result(appWidgetId: Int) = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)

    companion object {
        private const val INVALID = AppWidgetManager.INVALID_APPWIDGET_ID

        /** Distinct data per widget, so taps on two widgets never share one pending intent. */
        fun intent(context: Context, appWidgetId: Int): Intent = Intent(context, SingleWindowConfigActivity::class.java)
            .setData(Uri.fromParts("widget", appWidgetId.toString(), null))
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
    }
}

private fun barStyle(dark: Boolean): SystemBarStyle = if (dark) {
    SystemBarStyle.dark(Color.TRANSPARENT)
} else {
    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
}

@Composable
private fun ConfigScreen(choices: Choices?, onPick: (WindowKey?) -> Unit, onClose: () -> Unit) {
    PageFrame(stringResource(R.string.widget_config_title), onBack = onClose) { insets ->
        if (choices != null) PageColumn(insets) { padding -> Options(choices, onPick, padding) }
    }
}

@Composable
private fun Options(choices: Choices, onPick: (WindowKey?) -> Unit, padding: PaddingValues) {
    val count = choices.windows.size + 1
    LazyColumn(Modifier.selectableGroup(), contentPadding = padding) {
        item(key = "tightest") {
            val body = stringResource(R.string.widget_config_tightest_body)
            OptionRow(choices.current == null, 0, count, onClick = { onPick(null) }, body = body) {
                Text(stringResource(R.string.widget_config_tightest))
            }
        }
        itemsIndexed(choices.windows, key = { _, choice -> choice.first.encode() }) { index, (key, row) ->
            OptionRow(
                selected = choices.current == key,
                index = index + 1,
                count = count,
                onClick = { onPick(key) },
                body = listOfNotNull(accountName(row, choices), resetText(row, choices.now)).joinToString("\n"),
                figure = { WindowFigure(row, choices.display) },
            ) {
                Text(
                    stringResource(
                        R.string.provider_window,
                        providerName(row.provider.provider),
                        windowName(row.window),
                    ),
                )
            }
        }
        if (choices.windows.isEmpty()) {
            item(key = "empty") {
                val text = if (choices.loaded) R.string.widget_config_no_windows else R.string.widget_config_empty
                QuietLine(stringResource(text))
            }
        }
        item(key = "end") { Spacer(Modifier.height(24.dp)) }
    }
}

/** The account, only where the provider has several. */
private fun accountName(row: QuotaRow, choices: Choices): String? = AccountLabels.full(row.provider, choices.prefs)
    .takeIf { AccountLabels.hasOtherAccounts(row.provider, choices.providers, choices.prefs) }

@Composable
private fun resetText(row: QuotaRow, now: Instant): String = row.window.resetsAt
    ?.let { stringResource(R.string.overview_resets_at, clockText(it, now)) }
    ?: stringResource(R.string.overview_no_reset)

/** The share left, marked as the app's rows mark it: the sign and a red figure at the critical threshold. */
@Composable
private fun WindowFigure(row: QuotaRow, display: DisplaySettings) {
    val share = row.remainingShare?.let(display::shown)
    val critical = row.isCritical
    val color = if (critical) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    val criticalText = stringResource(R.string.overview_critical)
    val amount = share?.let { stringResource(display.shareValue(), percentText(it)) }
        ?: stringResource(R.string.value_unknown)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (critical) {
            CriticalMark(Modifier.semantics { contentDescription = criticalText })
        }
        Row(
            Modifier.clearAndSetSemantics { contentDescription = amount },
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                share?.let(::percentText) ?: UNKNOWN,
                style = Look.figures.inline,
                color = color,
                modifier = Modifier.alignByBaseline(),
            )
            if (share != null) {
                Text(
                    stringResource(display.shareLabel()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.alignByBaseline(),
                )
            }
        }
    }
}
