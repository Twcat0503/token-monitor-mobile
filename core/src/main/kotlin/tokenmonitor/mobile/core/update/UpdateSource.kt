package tokenmonitor.mobile.core.update

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl

/** Where updates come from: the GitHub Releases of one repository, `owner/name` (ADR-0009). */
class UpdateSource(repository: String) {
    private val releases = "https://github.com/$repository/releases"

    /** The newest release's own description; GitHub skips drafts and pre-releases here. */
    val manifest: HttpUrl = "$releases/latest/download/update.json".toHttpUrl()

    /** For the browser, when the app cannot update itself. */
    val page: String = "$releases/latest"

    /** Built from the version, never taken from the file, so `update.json` cannot send the app elsewhere. */
    fun apk(manifest: UpdateManifest): HttpUrl =
        "$releases/download/v${manifest.versionName}/${manifest.apkName}".toHttpUrl()

    companion object {
        /** GitHub answers downloads with a redirect to its file host. */
        private val HOSTS = setOf("github.com", "release-assets.githubusercontent.com")

        fun allows(url: HttpUrl): Boolean =
            url.isHttps && url.host in HOSTS && url.port == HttpUrl.defaultPort("https") && url.username.isEmpty()
    }
}
