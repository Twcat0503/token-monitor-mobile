package tokenmonitor.mobile.update

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import androidx.core.content.IntentCompat
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import tokenmonitor.mobile.core.log.LogArea
import tokenmonitor.mobile.log.AppLog
import java.io.File
import java.io.IOException

/** What Android says about an install session. A successful update is not heard of: it ends the process. */
sealed interface InstallNews {
    val session: Int

    /** Android wants the user to confirm on [page]. */
    class Confirm(override val session: Int, val page: Intent) : InstallNews

    class Ended(override val session: Int, val failure: UpdateFailure?) : InstallNews
}

/** Hands a checked APK to Android. [write] blocks; run it off the main thread. */
class UpdateInstaller(private val context: Context) {
    private val installer = context.packageManager.packageInstaller

    val news: SharedFlow<InstallNews> = InstallResultReceiver.news

    /** Copies [apk] into a new session and returns its number. */
    @Throws(IOException::class)
    fun write(apk: File): Int {
        // Left over when the app was closed in the middle of an earlier update.
        installer.mySessions.forEach { abandon(it.sessionId) }
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(context.packageName)
            setSize(apk.length())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
            }
        }
        val id = installer.createSession(params)
        installer.openSession(id).use { session ->
            session.openWrite("update.apk", 0, apk.length()).use { target ->
                apk.inputStream().use { it.copyTo(target) }
                session.fsync(target)
            }
        }
        return id
    }

    /** From here on [news] tells what happens. */
    @Throws(IOException::class)
    fun commit(id: Int) {
        val answer = Intent(context, InstallResultReceiver::class.java)
        // Mutable, because Android writes its answer into it; only this app can receive it.
        val mutable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
        val pending = PendingIntent.getBroadcast(context, id, answer, PendingIntent.FLAG_UPDATE_CURRENT or mutable)
        installer.openSession(id).use { it.commit(pending.intentSender) }
    }

    fun abandon(id: Int) {
        try {
            installer.abandonSession(id)
        } catch (_: SecurityException) {
            // The session has ended already.
        }
    }
}

/** Android's answers to [UpdateInstaller.commit]. */
class InstallResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val session = intent.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -1)
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        AppLog.i(LogArea.Update, "install status=$status")
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            IntentCompat.getParcelableExtra(intent, Intent.EXTRA_INTENT, Intent::class.java)
                ?.let { mutableNews.tryEmit(InstallNews.Confirm(session, it)) }
        } else {
            mutableNews.tryEmit(InstallNews.Ended(session, failureOf(status)))
        }
    }

    private fun failureOf(status: Int): UpdateFailure? = when (status) {
        PackageInstaller.STATUS_SUCCESS -> null
        PackageInstaller.STATUS_FAILURE_ABORTED -> UpdateFailure.Cancelled
        PackageInstaller.STATUS_FAILURE_BLOCKED -> UpdateFailure.Blocked
        PackageInstaller.STATUS_FAILURE_CONFLICT -> UpdateFailure.OtherKey
        PackageInstaller.STATUS_FAILURE_STORAGE -> UpdateFailure.NoSpace
        else -> UpdateFailure.System
    }

    companion object {
        private val mutableNews = MutableSharedFlow<InstallNews>(
            extraBufferCapacity = 8,
            onBufferOverflow = BufferOverflow.DROP_OLDEST,
        )
        val news: SharedFlow<InstallNews> = mutableNews.asSharedFlow()
    }
}
