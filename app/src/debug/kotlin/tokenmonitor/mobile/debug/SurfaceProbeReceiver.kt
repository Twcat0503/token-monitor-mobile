package tokenmonitor.mobile.debug

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import tokenmonitor.mobile.MainActivity
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.log.LogArea
import tokenmonitor.mobile.log.AppLog
import java.time.Instant

/**
 * Debug-only probe for the persistent display survey: posts synthetic notifications so a device's handling of Live
 * Updates (status-bar chip, OEM capsules such as ColorOS Fluid Cloud) and of plain ongoing notifications can be
 * checked before those surfaces exist. Only the shell can send it (DUMP permission); every notification times out.
 *
 * `adb shell am broadcast -a tokenmonitor.mobile.debug.PROBE -n <package>/tokenmonitor.mobile.debug.SurfaceProbeReceiver --es cmd live`
 * with `cmd` one of `live`, `metric`, `ongoing`, `cancel` or `status`; `--es text <text>` replaces the live
 * notification's short critical text.
 */
class SurfaceProbeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, "Surface probe", NotificationManager.IMPORTANCE_DEFAULT),
        )
        when (intent.getStringExtra("cmd")) {
            "live" -> post(context, LIVE_ID, progress(context, promoted = true, intent.getStringExtra("text")))
            "metric" -> if (Build.VERSION.SDK_INT >= METRIC_API) post(context, METRIC_ID, metric(context))
            "ongoing" -> post(context, ONGOING_ID, progress(context, promoted = false))
            "cancel" -> listOf(LIVE_ID, METRIC_ID, ONGOING_ID).forEach(manager::cancel)
            else -> Unit
        }
        report(context, manager)
    }

    private fun post(context: Context, id: Int, notification: Notification) {
        val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) {
            AppLog.w(LogArea.Surface, "probe cannot post: POST_NOTIFICATIONS not granted")
            return
        }
        NotificationManagerCompat.from(context).notify(id, notification)
    }

    private fun base(context: Context, promoted: Boolean, short: String? = null): NotificationCompat.Builder {
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_schedule)
            .setContentTitle("Claude · Session")
            .setContentText("$LEFT% left · resets in 2 h 30 min")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(open)
            .setTimeoutAfter(TIMEOUT_MS)
            .setRequestPromotedOngoing(promoted)
            .setShortCriticalText(short ?: "$LEFT%")
    }

    private fun progress(context: Context, promoted: Boolean, short: String? = null): Notification =
        base(context, promoted, short).setStyle(
            NotificationCompat.ProgressStyle()
                .addProgressSegment(NotificationCompat.ProgressStyle.Segment(FULL))
                .setProgress(LEFT)
                .setStyledByProgress(true),
        ).build()

    @RequiresApi(METRIC_API)
    private fun metric(context: Context): Notification = base(context, promoted = true)
        .setStyle(
            NotificationCompat.MetricStyle()
                .addMetric(NotificationCompat.Metric(NotificationCompat.Metric.FixedInt(LEFT, "%"), "Session"))
                .addMetric(
                    NotificationCompat.Metric(
                        NotificationCompat.Metric.TimeDifference.forTimer(
                            Instant.now().plusSeconds(RESET_SECONDS),
                            NotificationCompat.Metric.TimeDifference.FORMAT_ADAPTIVE,
                        ),
                        "Resets in",
                    ),
                )
                .addMetric(NotificationCompat.Metric(NotificationCompat.Metric.FixedInt(WEEKLY, "%"), "Weekly"))
                .setCriticalMetric(0),
        )
        .build()

    private fun report(context: Context, manager: NotificationManager) {
        val canPromote = NotificationManagerCompat.from(context).canPostPromotedNotifications()
        val active = manager.activeNotifications.joinToString { posted ->
            val flags = posted.notification.flags
            val promotable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
                posted.notification.hasPromotableCharacteristics().toString()
            } else {
                "n/a"
            }
            "id=${posted.id} promoted=${flags and FLAG_PROMOTED_ONGOING != 0} promotable=$promotable"
        }
        AppLog.i(
            LogArea.Surface,
            "probe enabled=${manager.areNotificationsEnabled()} canPromote=$canPromote active=[$active]",
        )
    }

    private companion object {
        const val CHANNEL = "surface_probe"
        const val LIVE_ID = 9001
        const val METRIC_ID = 9002
        const val ONGOING_ID = 9003
        const val FLAG_PROMOTED_ONGOING = 0x00040000
        const val TIMEOUT_MS = 30L * 60 * 1000
        const val RESET_SECONDS = 9000L
        const val METRIC_API = 37
        const val FULL = 100
        const val LEFT = 58
        const val WEEKLY = 80
    }
}
