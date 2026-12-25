package tokenmonitor.mobile.log

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.app.usage.UsageStatsManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.PowerManager
import androidx.annotation.RequiresApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import tokenmonitor.mobile.BuildConfig
import tokenmonitor.mobile.core.log.DiagnosticsReport
import tokenmonitor.mobile.core.log.DiagnosticsReport.Fact
import tokenmonitor.mobile.core.log.DiagnosticsReport.Section
import tokenmonitor.mobile.data.DisplaySettings
import tokenmonitor.mobile.data.DisplaySettingsStore
import tokenmonitor.mobile.data.HubSettingsStore
import tokenmonitor.mobile.data.RefreshStore
import tokenmonitor.mobile.data.SnapshotStore
import tokenmonitor.mobile.data.displayDataStore
import tokenmonitor.mobile.data.hubDataStore
import tokenmonitor.mobile.data.refreshDataStore
import tokenmonitor.mobile.data.snapshotDataStore
import tokenmonitor.mobile.live.LiveMode
import tokenmonitor.mobile.live.LiveStatus
import tokenmonitor.mobile.live.LiveSupport
import tokenmonitor.mobile.widget.Widgets
import java.time.Duration
import java.time.Instant

/**
 * The diagnostics report (ADR-0005): what decides how the app behaves on this phone, and what it logged since it
 * started. It names the kind of hub address, never the address, and no account, device, project or figure.
 */
class Diagnostics(private val context: Context) {
    private val app = context.applicationContext

    suspend fun report(now: Instant = Instant.now()): String {
        val display = DisplaySettingsStore(app.displayDataStore).settings.first()
        val data = listOf(
            Section("App", appFacts()),
            Section("System", systemFacts()),
            Section("Data", dataFacts(display, now)),
            Section("Display", displayFacts(display)),
            Section("Widgets and live mode", surfaceFacts()),
            Section("Power", powerFacts()),
        )
        val exits = listOfNotNull(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Section("Last exits", exits()) else null,
        )
        return withContext(Dispatchers.Default) {
            DiagnosticsReport.text(data + exits, AppLog.recent.events(), now, AppLog.redactor)
        }
    }

    private fun appFacts() = listOf(
        Fact("Version", "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}), ${BuildConfig.BUILD_TYPE}"),
    )

    private fun systemFacts(): List<Fact> {
        val shown = context.resources.configuration
        val night = shown.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        return listOf(
            Fact("Android", "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})", verbatim = true),
            Fact("Phone", "${Build.MANUFACTURER} ${Build.MODEL}", verbatim = true),
            Fact("Build", Build.DISPLAY, verbatim = true),
            Fact("Language", shown.locales[0].toLanguageTag()),
            Fact("Screen", "${shown.screenWidthDp} x ${shown.screenHeightDp} dp, dark ${yes(night)}"),
            Fact("Font scale", shown.fontScale.toString()),
        )
    }

    private suspend fun dataFacts(display: DisplaySettings, now: Instant): List<Fact> {
        val hub = HubSettingsStore(app.hubDataStore).settings.first()?.address
        val refresh = RefreshStore(app.refreshDataStore)
        val background = refresh.background.first()
        val failed = refresh.failure.first()?.takeIf { hub != null && it.isFor(hub) }
        val saved = hub?.let { SnapshotStore(app.snapshotDataStore).read(it) }
        return listOf(
            Fact("Sample data", yes(display.sampleMode)),
            Fact("Hub", hub?.let { "${it.scope.name} address, ${if (it.isCleartext) "http" else "https"}" } ?: "none"),
            Fact("Last data", saved?.let { ago(it.fetchedAt, now) } ?: "none"),
            Fact("Last refresh failed", failed?.let { ago(it.at, now) } ?: "no"),
            Fact(
                "Background refresh",
                if (background.enabled) {
                    "every ${background.intervalMinutes} min, Wi-Fi only ${yes(background.unmeteredOnly)}"
                } else {
                    "off"
                },
            ),
        )
    }

    private fun displayFacts(display: DisplaySettings) = listOf(
        Fact("Theme", display.theme.name),
        Fact("Units", "${display.units.name}, ${display.currency.name}, own rate ${yes(display.rateOverride != null)}"),
        Fact("Percent", if (display.showUsed) "used" else "left"),
        Fact("Model names", display.modelNames.name),
        Fact("Token speed", speedText(display)),
        Fact("Overview", display.overview.shown.joinToString { it.name }),
        Fact("Hidden accounts", yes(display.view.accounts.values.any { it.hidden })),
        Fact("Hidden limits", yes(display.view.accounts.values.any { it.hiddenWindows.isNotEmpty() })),
    )

    private fun surfaceFacts(): List<Fact> {
        val manager = AppWidgetManager.getInstance(app)
        val widgets = Widgets.receivers.associate { receiver ->
            receiver.simpleName to manager.getAppWidgetIds(ComponentName(app, receiver.java)).size
        }.filterValues { it > 0 }
        val support = LiveSupport.of(app)
        val live = LiveMode.status.value
        return listOf(
            Fact("Widgets", widgets.entries.joinToString { "${it.key} ${it.value}" }.ifEmpty { "none" }),
            Fact("Notifications", if (support.notifications) "allowed" else "off"),
            Fact("Live Updates", support.promotion.name),
            Fact("Live mode", live.session?.let { liveText(it.window == null, live) } ?: "off"),
            Fact("Last live end", live.ended?.reason?.name ?: "none since the app started"),
        )
    }

    /** Following only the speed, live mode is promoted just while there is one, so that belongs to the report. */
    private fun liveText(speedOnly: Boolean, live: LiveStatus): String = listOfNotNull(
        "running",
        if (speedOnly) "speed only, shown ${yes(live.rate != null)}" else null,
        "promoted ${yes(live.promoted)}",
    ).joinToString()

    /** The kind of source only: which computer was chosen is nobody else's business. */
    private fun speedText(display: DisplaySettings): String = with(display.speed) {
        listOf(
            "${display.liveFigure.name} from ${source.encode().substringBefore(':')}",
            "models ${yes(models)}",
            "computers ${yes(computers)}",
            "both ${yes(bothSpeeds)}",
            "stays ${afterWork.name}/${pauseStay.name}",
            "icon ${display.liveIcon.name}",
        ).joinToString()
    }

    private fun powerFacts(): List<Fact> {
        val power = app.getSystemService(PowerManager::class.java)
        return listOfNotNull(
            Fact("Battery saver", yes(power.isPowerSaveMode)),
            Fact("Battery use unrestricted", yes(power.isIgnoringBatteryOptimizations(app.packageName))),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                Fact("Background restricted", yes(activities().isBackgroundRestricted))
            } else {
                null
            },
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                Fact("Standby bucket", app.getSystemService(UsageStatsManager::class.java).appStandbyBucket.toString())
            } else {
                null
            },
        )
    }

    /** Why Android ended the app's processes lately; its own descriptions are left out, as they are free text. */
    @RequiresApi(Build.VERSION_CODES.R)
    private fun exits(): List<Fact> = activities().getHistoricalProcessExitReasons(null, 0, EXITS)
        .map { Fact(Instant.ofEpochMilli(it.timestamp).toString(), "${reason(it.reason)}, status ${it.status}") }
        .ifEmpty { listOf(Fact("Exits", "none")) }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun reason(code: Int): String = mapOf(
        ApplicationExitInfo.REASON_EXIT_SELF to "exited itself",
        ApplicationExitInfo.REASON_SIGNALED to "killed by a signal",
        ApplicationExitInfo.REASON_LOW_MEMORY to "low memory",
        ApplicationExitInfo.REASON_CRASH to "crash",
        ApplicationExitInfo.REASON_CRASH_NATIVE to "native crash",
        ApplicationExitInfo.REASON_ANR to "not responding",
        ApplicationExitInfo.REASON_INITIALIZATION_FAILURE to "failed to start",
        ApplicationExitInfo.REASON_PERMISSION_CHANGE to "permission changed",
        ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE to "too much battery or CPU",
        ApplicationExitInfo.REASON_USER_REQUESTED to "stopped by the user",
        ApplicationExitInfo.REASON_USER_STOPPED to "user stopped",
        ApplicationExitInfo.REASON_DEPENDENCY_DIED to "dependency died",
        ApplicationExitInfo.REASON_OTHER to "ended by the system",
    )[code] ?: "reason $code"

    private fun activities() = app.getSystemService(ActivityManager::class.java)

    private fun yes(value: Boolean) = if (value) "yes" else "no"

    private fun ago(at: Instant, now: Instant) = "${Duration.between(at, now).toMinutes()} min ago"

    private companion object {
        const val EXITS = 5
    }
}
