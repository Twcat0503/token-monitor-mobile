package tokenmonitor.mobile.live

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.core.app.NotificationManagerCompat
import tokenmonitor.mobile.R

/** Whether this phone puts Live Updates in the status bar, and whether the user lets this app use that. */
enum class Promotion { Unsupported, Off, On }

/** What stands between a live session and the user seeing it. Read again on every visit, as settings change outside. */
data class LiveSupport(val notifications: Boolean, val promotion: Promotion) {
    companion object {
        fun of(context: Context) = LiveSupport(
            notifications = LiveNotifier.canShow(context),
            promotion = when {
                !LiveUpdateSurface.available -> Promotion.Unsupported
                NotificationManagerCompat.from(context).canPostPromotedNotifications() -> Promotion.On
                else -> Promotion.Off
            },
        )
    }
}

/**
 * What a phone maker calls its place for Live Updates and the switch that opens it to an app. Data for the guidance
 * only: every phone gets the same notification (ADR-0004, docs/research/persistent-display.md section 5).
 */
enum class LivePlace(
    @param:StringRes val title: Int,
    @param:StringRes val howTo: Int,
    private vararg val makers: String,
) {
    /** ColorOS, device-verified on an OPPO Find X8 (ColorOS 17.0.1, 2026-12-06); realme UI is docs-only. */
    FluidCloud(R.string.live_place_fluid_cloud, R.string.live_how_fluid_cloud, "oppo", "realme"),

    /** OxygenOS 16, docs-only (2026-12-05). */
    LiveAlerts(R.string.live_place_live_alerts, R.string.live_how_live_alerts, "oneplus"),

    /** Android's own status bar chip, and every maker without a name of its own here. */
    StatusBar(R.string.live_place_status_bar, R.string.live_how_status_bar),
    ;

    companion object {
        fun ofThisPhone(): LivePlace =
            entries.firstOrNull { place -> place.makers.any { it.equals(Build.MANUFACTURER, ignoreCase = true) } }
                ?: StatusBar
    }
}

/** The system's pages for what an app cannot switch itself; makers leave some of them out. */
object LiveSettings {
    /** The Live Update switch, else this app's notification page, else its details page. */
    @SuppressLint("InlinedApi") // Asked for only where the surface, and with it the action, is available.
    fun openPromotion(context: Context) = open(
        context,
        listOfNotNull(
            Settings.ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS.takeIf { LiveUpdateSurface.available },
            Settings.ACTION_APP_NOTIFICATION_SETTINGS,
        ),
    )

    fun openNotifications(context: Context) = open(context, listOf(Settings.ACTION_APP_NOTIFICATION_SETTINGS))

    /** Battery and auto-start switches live under here; ColorOS 17 lets apps open no page closer to them. */
    fun openAppDetails(context: Context) = open(context, emptyList())

    private fun open(context: Context, actions: List<String>) {
        val pages = actions.map { Intent(it).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName) }
        val details = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        )
        for (page in pages + details) {
            try {
                return context.startActivity(page)
            } catch (_: ActivityNotFoundException) {
                continue
            }
        }
    }
}
