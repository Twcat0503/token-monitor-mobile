package tokenmonitor.mobile.update

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.net.toUri
import tokenmonitor.mobile.BuildConfig

/** Whether this copy of the app can update itself, and the pages outside the app that updating leads to. */
object UpdateSupport {
    /**
     * Debug builds and builds signed by someone else have no repository, because its releases could never replace them.
     * A copy that a store or an updater app installed is left to it.
     */
    fun isAvailable(context: Context): Boolean = BuildConfig.UPDATE_REPOSITORY.isNotEmpty() && !hasOtherUpdater(context)

    /** The user's permission to install apps, given on [openPermission]'s page. */
    fun mayInstall(context: Context): Boolean = context.packageManager.canRequestPackageInstalls()

    fun openPermission(context: Context) {
        val app = Uri.fromParts("package", context.packageName, null)
        if (!open(context, Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, app))) {
            open(context, Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES))
        }
    }

    fun openPage(context: Context, address: String) = open(context, Intent(Intent.ACTION_VIEW, address.toUri()))

    private fun open(context: Context, intent: Intent): Boolean = try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }

    /** Files opened by hand are installed by a part of the system; stores and updater apps put their own name. */
    private fun hasOtherUpdater(context: Context): Boolean {
        val installer = installerOf(context)
        return when {
            installer == null || installer == context.packageName -> false
            installer == PLAY_STORE -> true
            else -> !isSystemApp(context, installer)
        }
    }

    private fun installerOf(context: Context): String? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        context.packageManager.getInstallSourceInfo(context.packageName).installingPackageName
    } else {
        @Suppress("DEPRECATION") // Its replacement needs API 30.
        context.packageManager.getInstallerPackageName(context.packageName)
    }

    private fun isSystemApp(context: Context, name: String): Boolean = try {
        context.packageManager.getApplicationInfo(name, 0).flags and ApplicationInfo.FLAG_SYSTEM != 0
    } catch (_: PackageManager.NameNotFoundException) {
        // Removed since, so it no longer updates anything.
        true
    }

    private const val PLAY_STORE = "com.android.vending"
}
