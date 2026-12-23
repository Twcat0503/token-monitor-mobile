package tokenmonitor.mobile.update

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.content.pm.SigningInfo
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.core.content.pm.PackageInfoCompat
import tokenmonitor.mobile.core.update.UpdateManifest
import java.io.File

/**
 * Reads the downloaded APK before Android gets it (ADR-0009). Android makes the same checks when it installs; making
 * them here first gives each its own message.
 */
class ApkCheck(private val context: Context) {
    private val packages = context.packageManager

    /** Null when [apk] is the update that [manifest] announces, for this app and signed with its key. */
    fun problemOf(apk: File, manifest: UpdateManifest): UpdateFailure? {
        val archive = packages.getPackageArchiveInfo(apk.path, SIGNATURES)
        return when {
            archive == null || archive.packageName != context.packageName -> UpdateFailure.Damaged
            PackageInfoCompat.getLongVersionCode(archive) != manifest.versionCode -> UpdateFailure.Damaged
            !hasOwnKey(archive) -> UpdateFailure.OtherKey
            else -> null
        }
    }

    /** The key may have been replaced since, as long as the APK carries the proof: then its history has the old one. */
    internal fun hasOwnKey(archive: PackageInfo): Boolean {
        val own = signers(packages.getPackageInfo(context.packageName, SIGNATURES), history = false)
        return own.isNotEmpty() && signers(archive, history = true).containsAll(own)
    }

    private fun signers(info: PackageInfo, history: Boolean): Set<Signature> {
        val signing = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.signingInfo?.let { read(it, history) }
        } else {
            null
        }
        return (signing ?: legacySignatures(info)).orEmpty().toSet()
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun read(signing: SigningInfo, history: Boolean): Array<Signature>? =
        if (history && !signing.hasMultipleSigners()) signing.signingCertificateHistory else signing.apkContentsSigners

    @Suppress("DEPRECATION") // The only signatures before API 28, and all that API 28 reads from a file.
    private fun legacySignatures(info: PackageInfo): Array<Signature>? = info.signatures

    internal companion object {
        /** Both, because API 28 fills in an archive's signatures only when asked the old way. */
        @SuppressLint("PackageManagerGetSignatures")
        @Suppress("DEPRECATION")
        val SIGNATURES: Int = PackageManager.GET_SIGNATURES or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) PackageManager.GET_SIGNING_CERTIFICATES else 0
    }
}
