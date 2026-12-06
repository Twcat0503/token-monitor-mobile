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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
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
import tokenmonitor.mobile.ui.common.Hairline
import tokenmonitor.mobile.ui.common.PageMargin
import tokenmonitor.mobile.ui.common.StationTopBar
import tokenmonitor.mobile.ui.common.UNKNOWN
import tokenmonitor.mobile.ui.common.clockText
import tokenmonitor.mobile.ui.common.percentText
import tokenmonitor.mobile.ui.common.providerName
import tokenmonitor.mobile.ui.common.shareLabel
import tokenmonitor.mobile.ui.common.shareValue
import tokenmonitor.mobile.ui.common.shown
import tokenmonitor.mobile.ui.common.windowName
import tokenmonitor.mobile.ui.common.withAccountTag
import tokenmonitor.mobile.ui.theme.Station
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
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        val settings = DisplaySettingsStore(applicationContext.displayDataStore).settings
        setContent {
            val display by settings.collectAsStateWithLifecycle(DisplaySettings())
            TokenMonitorTheme(darkTheme = isDark(display.theme)) {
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

@Composable
private fun ConfigScreen(choices: Choices?, onPick: (WindowKey?) -> Unit, onClose: () -> Unit) {
    Scaffold(topBar = { StationTopBar(stringResource(R.string.widget_config_title), onBack = onClose) }) { padding ->
        if (choices == null) return@Scaffold
        LazyColumn(Modifier.selectableGroup(), contentPadding = padding) {
            item(key = "tightest") {
                Option(
                    title = AnnotatedString(stringResource(R.string.widget_config_tightest)),
                    caption = stringResource(R.string.widget_config_tightest_body),
                    selected = choices.current == null,
                    onClick = { onPick(null) },
                )
            }
            items(choices.windows, key = { it.first.encode() }) { (key, row) ->
                val resetsAt = row.window.resetsAt
                val name = stringResource(
                    R.string.provider_window,
                    providerName(row.provider.provider),
                    windowName(row.window),
                )
                val account = AccountLabels.full(row.provider, choices.prefs)
                    .takeIf { AccountLabels.hasOtherAccounts(row.provider, choices.providers, choices.prefs) }
                Hairline(Modifier.padding(horizontal = PageMargin))
                Option(
                    title = withAccountTag(name, account, MaterialTheme.colorScheme.onSurfaceVariant),
                    caption = if (resetsAt != null) {
                        stringResource(R.string.overview_resets_at, clockText(resetsAt, choices.now))
                    } else {
                        stringResource(R.string.overview_no_reset)
                    },
                    selected = choices.current == key,
                    onClick = { onPick(key) },
                ) { WindowFigure(row, choices.display) }
            }
            if (choices.windows.isEmpty()) {
                item(key = "empty") {
                    Text(
                        stringResource(
                            if (choices.loaded) R.string.widget_config_no_windows else R.string.widget_config_empty,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = PageMargin, vertical = 16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun Option(
    title: AnnotatedString,
    caption: String,
    selected: Boolean,
    onClick: () -> Unit,
    figure: @Composable (() -> Unit)? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = PageMargin, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RadioButton(selected = selected, onClick = null)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                caption,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        figure?.invoke()
    }
}

/** The share left, marked as the app's rows mark it: a red square and red figure at the critical threshold. */
@Composable
private fun WindowFigure(row: QuotaRow, display: DisplaySettings) {
    val share = row.remainingShare?.let(display::shown)
    val critical = row.isCritical
    val color = if (critical) Station.colors.critical else MaterialTheme.colorScheme.onSurface
    val criticalText = stringResource(R.string.overview_critical)
    val amount = share?.let { stringResource(display.shareValue(), percentText(it)) }
        ?: stringResource(R.string.value_unknown)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (critical) {
            Box(
                Modifier
                    .size(8.dp)
                    .background(Station.colors.critical)
                    .semantics { contentDescription = criticalText },
            )
        }
        Row(
            Modifier.clearAndSetSemantics { contentDescription = amount },
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                share?.let(::percentText) ?: UNKNOWN,
                style = Station.figures.inline,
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
