package tokenmonitor.mobile.live

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import tokenmonitor.mobile.MainActivity
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.live.LiveSession
import tokenmonitor.mobile.ui.Tab
import tokenmonitor.mobile.ui.common.drawable

/** Posts [LiveCard]s as the one notification of [session]. */
internal class LiveNotifier(
    private val context: Context,
    private val session: LiveSession,
    private val surface: LiveSurface,
) {
    private val manager = context.getSystemService(NotificationManager::class.java)
    private var last: LiveCard? = null

    /** Where a tap leads: to the figures behind the notification. */
    private val tab = if (session.window == null) Tab.Usage else Tab.Limits

    val surfaceName: String get() = surface.name

    init {
        createChannel(context)
    }

    /** The notification the service starts with; [show] posts the later ones. */
    fun first(card: LiveCard): Notification {
        last = card
        return build(card)
    }

    /** Posts [card] unless it is already on screen, or always with [again]. False when the user blocks it. */
    @SuppressLint("InlinedApi") // ContextCompat answers for versions that lack the permission.
    fun show(card: LiveCard, again: Boolean = false): Boolean {
        val allowed = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
        if (allowed != PackageManager.PERMISSION_GRANTED || !canShow(context)) return false
        if (card == last && !again) return true
        last = card
        NotificationManagerCompat.from(context).notify(ID, build(card))
        return true
    }

    /** What the system made of the posted notification. Posting is asynchronous, so ask a moment later. */
    fun isPromoted(): Boolean = manager.activeNotifications
        .any { it.id == ID && it.notification.flags and FLAG_PROMOTED_ONGOING != 0 }

    private fun build(card: LiveCard): Notification = NotificationCompat.Builder(context, CHANNEL)
        .setSmallIcon(card.icon.drawable)
        .setColor(context.getColor(R.color.widget_accent))
        .setContentTitle(card.title)
        .setContentText(card.text)
        .setSubText(card.note)
        .setCategory(NotificationCompat.CATEGORY_PROGRESS)
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        .setShowWhen(false)
        .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        .setVisibility(if (card.quiet) NotificationCompat.VISIBILITY_SECRET else NotificationCompat.VISIBILITY_PRIVATE)
        .setContentIntent(PendingIntent.getActivity(context, 0, MainActivity.intent(context, tab), FLAGS))
        .setDeleteIntent(service(LiveService.dismiss(context, session)))
        .addAction(0, context.getString(R.string.live_stop), service(LiveService.stop(context)))
        .also { surface.dress(context, it, card) }
        .build()

    private fun service(intent: Intent) = PendingIntent.getService(context, 0, intent, FLAGS)

    companion object {
        const val ID = 1
        private const val CHANNEL = "live"
        private const val FLAGS = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        private const val FLAG_PROMOTED_ONGOING = 0x00040000

        /** Whether a session could be seen at all: notifications allowed, and this channel not blocked. */
        fun canShow(context: Context): Boolean {
            val manager = NotificationManagerCompat.from(context)
            val channel = manager.getNotificationChannel(CHANNEL)
            return manager.areNotificationsEnabled() && channel?.importance != NotificationManager.IMPORTANCE_NONE
        }

        private fun createChannel(context: Context) {
            val channel = NotificationChannel(
                CHANNEL,
                context.getString(R.string.live_title),
                NotificationManager.IMPORTANCE_LOW,
            )
            channel.description = context.getString(R.string.live_channel_body)
            channel.setShowBadge(false)
            NotificationManagerCompat.from(context).createNotificationChannel(channel)
        }
    }
}
