package tokenmonitor.mobile.core.update

import okhttp3.Call
import okhttp3.ConnectionSpec
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okio.BufferedSource
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.net.HttpURLConnection.HTTP_NOT_FOUND
import java.security.MessageDigest
import java.time.Duration

/** Why there is no update, or no file to install. */
enum class UpdateProblem {
    NoConnection,

    /** GitHub has no such release or file. */
    Missing,

    /** GitHub answered with an error, or sent the app to a host it does not trust. */
    Refused,

    /** `update.json` is not one this version understands. */
    Unreadable,

    /** The file is not the one the release describes. */
    Damaged,
    NoSpace,
}

sealed interface UpdateCheck {
    /** [body] is what [manifest] was read from, for the saved copy. */
    data class Available(val manifest: UpdateManifest, val body: String) : UpdateCheck

    /** A newer version exists, but not for this phone's Android. */
    data class NeedsNewerAndroid(val manifest: UpdateManifest) : UpdateCheck
    data object UpToDate : UpdateCheck
    data class Failed(val problem: UpdateProblem) : UpdateCheck
}

sealed interface UpdateDownload {
    data class Done(val file: File) : UpdateDownload
    data class Failed(val problem: UpdateProblem) : UpdateDownload
}

/**
 * Fetches updates from [source] (ADR-0009). It shares nothing with the hub's client, so neither the hub's address nor
 * its secret can reach GitHub. Calls block; run them off the main thread.
 */
class UpdateClient(private val source: UpdateSource, private val http: OkHttpClient = defaultHttpClient()) {
    @Volatile
    private var running: Call? = null

    @Volatile
    private var cancelled = false

    /** Ends a check or download from another thread; it then fails as if the connection was lost. */
    fun cancel() {
        cancelled = true
        running?.cancel()
    }

    /** [installed] is the running app's version code, [sdk] the phone's API level. */
    fun check(installed: Long, sdk: Int): UpdateCheck {
        cancelled = false
        return try {
            val body = open(source.manifest).use { text(it.body.source()) }
            val manifest = UpdateManifest.parse(body)
            when {
                manifest == null -> UpdateCheck.Failed(UpdateProblem.Unreadable)
                manifest.versionCode <= installed -> UpdateCheck.UpToDate
                manifest.minSdk > sdk -> UpdateCheck.NeedsNewerAndroid(manifest)
                else -> UpdateCheck.Available(manifest, body)
            }
        } catch (e: IOException) {
            UpdateCheck.Failed(problem(e))
        }
    }

    /** Leaves [target] only when size and checksum match [manifest]; [onProgress] gets the bytes so far. */
    fun download(manifest: UpdateManifest, target: File, onProgress: (Long) -> Unit = {}): UpdateDownload {
        cancelled = false
        val folder = target.absoluteFile.parentFile
        folder.mkdirs()
        if (folder.usableSpace < manifest.apkBytes) return UpdateDownload.Failed(UpdateProblem.NoSpace)
        val result = try {
            open(source.apk(manifest)).use { response ->
                storing { target.outputStream() }.use { copy(response.body.source(), it, manifest, onProgress) }
            }
            UpdateDownload.Done(target)
        } catch (e: IOException) {
            UpdateDownload.Failed(problem(e))
        }
        if (result is UpdateDownload.Failed) target.delete()
        return result
    }

    private fun copy(from: BufferedSource, to: OutputStream, manifest: UpdateManifest, onProgress: (Long) -> Unit) {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(BUFFER_BYTES)
        var copied = 0L
        while (true) {
            val count = from.read(buffer)
            if (count < 0) break
            copied += count
            // More than announced: no need to load the rest.
            if (copied > manifest.apkBytes) throw UpdateException(UpdateProblem.Damaged)
            digest.update(buffer, 0, count)
            storing { to.write(buffer, 0, count) }
            onProgress(copied)
        }
        val sha256 = digest.digest().joinToString("") { "%02x".format(it) }
        if (copied != manifest.apkBytes || sha256 != manifest.sha256) throw UpdateException(UpdateProblem.Damaged)
    }

    /** Follows redirects by hand, because each address on the way has to be one that [UpdateSource] allows. */
    private fun open(address: HttpUrl): Response {
        var next = address
        repeat(MAX_REQUESTS) {
            if (!UpdateSource.allows(next)) throw UpdateException(UpdateProblem.Refused)
            val call = http.newCall(Request.Builder().url(next).header("User-Agent", USER_AGENT).build())
            running = call
            // Between two requests there is no call that cancel() could have ended.
            if (cancelled) call.cancel()
            val response = call.execute()
            if (response.isSuccessful) return response
            next = response.use(::redirectTarget)
        }
        throw UpdateException(UpdateProblem.Refused)
    }

    private fun redirectTarget(response: Response): HttpUrl =
        response.takeIf { it.isRedirect }?.header("Location")?.let(response.request.url::resolve)
            ?: throw UpdateException(
                if (response.code == HTTP_NOT_FOUND) UpdateProblem.Missing else UpdateProblem.Refused,
            )

    private fun text(from: BufferedSource): String {
        if (from.request(MAX_MANIFEST_BYTES + 1)) throw UpdateException(UpdateProblem.Unreadable)
        return from.readUtf8()
    }

    private fun problem(e: IOException): UpdateProblem = (e as? UpdateException)?.problem ?: UpdateProblem.NoConnection

    /** Tells a full or failing storage from a failing connection; both throw the same exception. */
    private inline fun <T> storing(block: () -> T): T = try {
        block()
    } catch (e: IOException) {
        throw UpdateException(UpdateProblem.NoSpace, e)
    }

    private class UpdateException(val problem: UpdateProblem, cause: Throwable? = null) : IOException(cause)

    companion object {
        /** HTTPS only. No limit on the whole call, because a slow download is still a download. */
        fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS))
            .followRedirects(false)
            .followSslRedirects(false)
            .connectTimeout(Duration.ofSeconds(CONNECT_TIMEOUT_SECONDS))
            .readTimeout(Duration.ofSeconds(READ_TIMEOUT_SECONDS))
            .build()

        private const val USER_AGENT = "token-monitor-mobile"
        private const val MAX_REQUESTS = 5
        private const val MAX_MANIFEST_BYTES = 64L * 1024
        private const val BUFFER_BYTES = 64 * 1024
        private const val CONNECT_TIMEOUT_SECONDS = 10L
        private const val READ_TIMEOUT_SECONDS = 20L
    }
}
