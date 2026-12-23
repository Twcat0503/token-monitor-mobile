package tokenmonitor.mobile.update

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.os.Build
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import tokenmonitor.mobile.BuildConfig
import tokenmonitor.mobile.core.log.LogArea
import tokenmonitor.mobile.core.update.DailyCheck
import tokenmonitor.mobile.core.update.UpdateCheck
import tokenmonitor.mobile.core.update.UpdateClient
import tokenmonitor.mobile.core.update.UpdateDownload
import tokenmonitor.mobile.core.update.UpdateManifest
import tokenmonitor.mobile.core.update.UpdateProblem
import tokenmonitor.mobile.core.update.UpdateSource
import tokenmonitor.mobile.data.UpdateStore
import tokenmonitor.mobile.data.updateDataStore
import tokenmonitor.mobile.log.AppLog
import java.io.File
import java.io.IOException
import java.time.Instant

/** Why an update did not happen; each has its own message. */
enum class UpdateFailure {
    NoConnection,
    NoRelease,
    Refused,
    Unreadable,
    Damaged,
    NoSpace,
    OtherKey,
    Cancelled,
    Blocked,
    System,
}

sealed interface UpdateState {
    data object Idle : UpdateState

    data object Checking : UpdateState

    data object UpToDate : UpdateState

    data class CheckFailed(val failure: UpdateFailure) : UpdateState

    data class NeedsNewerAndroid(val manifest: UpdateManifest) : UpdateState

    /** [failure] is why the last try to install it ended. */
    data class Available(val manifest: UpdateManifest, val failure: UpdateFailure? = null) : UpdateState

    data class Downloading(val manifest: UpdateManifest, val bytes: Long) : UpdateState

    data class Installing(val manifest: UpdateManifest) : UpdateState
}

/**
 * Finds, downloads and installs a newer version (ADR-0009). GitHub is asked only when the user taps "Check for
 * updates" or has turned the automatic check on, and nothing is downloaded without a tap.
 */
class Updater(
    private val scope: CoroutineScope,
    private val store: UpdateStore,
    private val source: UpdateSource,
    private val folder: File,
    private val apkCheck: ApkCheck,
    private val installer: UpdateInstaller,
) {
    private val mutableState = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = mutableState.asStateFlow()

    private val mutableConfirm = MutableStateFlow<Intent?>(null)

    /** Android's confirmation page, to be opened from the app's own screen; cleared by [confirmShown]. */
    val confirm: StateFlow<Intent?> = mutableConfirm.asStateFlow()

    val automatic: Flow<Boolean> = store.automatic
    val page: String = source.page

    private val client = UpdateClient(source)
    private var job: Job? = null
    private var session: Int? = null

    init {
        scope.launch { installer.news.collect(::hear) }
        job = scope.launch { restore() }
    }

    fun setAutomatic(enabled: Boolean) = scope.launch {
        store.setAutomatic(enabled)
        if (enabled) checkIfDue()
    }

    fun check() {
        if (isBusy()) return
        mutableState.value = UpdateState.Checking
        job = afterLastJob { show(ask()) }
    }

    /** The automatic check. It shows only what it finds: nobody asked for it, so a failure is no news. */
    fun checkIfDue() {
        val before = job
        scope.launch {
            before?.join()
            val due = store.automatic.first() && DailyCheck.isDue(store.lastCheck(), Instant.now())
            if (!due || isBusy()) return@launch
            job = scope.launch { ask().takeIf { it !is UpdateCheck.Failed }?.let { show(it) } }
        }
    }

    fun install(manifest: UpdateManifest) {
        if (isBusy()) return
        mutableState.value = UpdateState.Downloading(manifest, 0)
        job = afterLastJob {
            val failure = try {
                downloadAndCommit(manifest)
            } finally {
                withContext(NonCancellable + Dispatchers.IO) { folder.deleteRecursively() }
            }
            if (failure != null) end(manifest, failure)
        }
    }

    /** Stops a download, or an installation that Android has not finished. */
    fun cancel() {
        val manifest = when (val current = mutableState.value) {
            is UpdateState.Downloading -> current.manifest
            is UpdateState.Installing -> current.manifest
            else -> return
        }
        job?.cancel()
        session?.let(installer::abandon)
        end(manifest, failure = null)
    }

    fun confirmShown() {
        mutableConfirm.value = null
    }

    /** One job at a time: a cancelled download has let go of its file, and an automatic check cannot answer late. */
    private fun afterLastJob(block: suspend () -> Unit): Job {
        val last = job
        return scope.launch {
            last?.cancelAndJoin()
            block()
        }
    }

    private fun isBusy(): Boolean = when (mutableState.value) {
        UpdateState.Checking, is UpdateState.Downloading, is UpdateState.Installing -> true
        else -> false
    }

    /** What an earlier check found, unless it is this version by now. */
    private suspend fun restore() {
        val manifest = store.found()?.let(UpdateManifest::parse) ?: return
        val fits = manifest.versionCode > BuildConfig.VERSION_CODE && manifest.minSdk <= Build.VERSION.SDK_INT
        when {
            !fits -> store.recordFound(null)
            mutableState.value == UpdateState.Idle -> mutableState.value = UpdateState.Available(manifest)
        }
    }

    private suspend fun ask(): UpdateCheck {
        store.recordCheck(Instant.now())
        val result = blocking { client.check(BuildConfig.VERSION_CODE.toLong(), Build.VERSION.SDK_INT) }
        AppLog.i(LogArea.Update, "check result=${result.logName()}")
        return result
    }

    private suspend fun show(result: UpdateCheck) {
        mutableState.value = when (result) {
            is UpdateCheck.Available -> UpdateState.Available(result.manifest)
            is UpdateCheck.NeedsNewerAndroid -> UpdateState.NeedsNewerAndroid(result.manifest)
            UpdateCheck.UpToDate -> UpdateState.UpToDate
            is UpdateCheck.Failed -> UpdateState.CheckFailed(result.problem.toFailure())
        }
        if (result !is UpdateCheck.Failed) store.recordFound((result as? UpdateCheck.Available)?.body)
    }

    private suspend fun downloadAndCommit(manifest: UpdateManifest): UpdateFailure? {
        val target = File(folder, "update.apk")
        val download = blocking {
            client.download(manifest, target) { bytes ->
                // Not after a cancel, which has already moved the state on.
                mutableState.update { if (it is UpdateState.Downloading) it.copy(bytes = bytes) else it }
            }
        }
        if (download is UpdateDownload.Failed) return download.problem.toFailure()
        mutableState.value = UpdateState.Installing(manifest)
        return withContext(Dispatchers.IO) { apkCheck.problemOf(target, manifest) } ?: commit(target)
    }

    private suspend fun commit(apk: File): UpdateFailure? = try {
        val id = withContext(Dispatchers.IO) { installer.write(apk) }
        session = id
        withContext(Dispatchers.IO) { installer.commit(id) }
        null
    } catch (e: IOException) {
        AppLog.w(LogArea.Update, "install session failed", e)
        if (isFull(apk)) UpdateFailure.NoSpace else UpdateFailure.System
    }

    @SuppressLint("UsableSpace") // Only to name the reason of a failure, not to decide whether to go on.
    private fun isFull(apk: File): Boolean = folder.usableSpace < apk.length()

    private fun hear(news: InstallNews) {
        if (news.session != session) return
        when (news) {
            is InstallNews.Confirm -> mutableConfirm.value = news.page

            is InstallNews.Ended -> (mutableState.value as? UpdateState.Installing)
                ?.let { end(it.manifest, news.failure) }
        }
    }

    private fun end(manifest: UpdateManifest, failure: UpdateFailure?) {
        if (failure != null) AppLog.w(LogArea.Update, "update failed reason=$failure")
        session = null
        mutableConfirm.value = null
        mutableState.value = UpdateState.Available(manifest, failure)
    }

    /** Runs a call that blocks, and ends its request when the coroutine is cancelled. */
    private suspend fun <T> blocking(call: () -> T): T = coroutineScope {
        val running = async(Dispatchers.IO) { call() }
        try {
            running.await()
        } catch (e: CancellationException) {
            client.cancel()
            throw e
        }
    }

    /** Spelled out, because R8 shortens class names in the builds that use this. */
    private fun UpdateCheck.logName(): String = when (this) {
        is UpdateCheck.Available -> "Available.${manifest.versionCode}"
        is UpdateCheck.NeedsNewerAndroid -> "NeedsNewerAndroid.${manifest.minSdk}"
        UpdateCheck.UpToDate -> "UpToDate"
        is UpdateCheck.Failed -> "Failed.$problem"
    }

    private fun UpdateProblem.toFailure(): UpdateFailure = when (this) {
        UpdateProblem.NoConnection -> UpdateFailure.NoConnection
        UpdateProblem.Missing -> UpdateFailure.NoRelease
        UpdateProblem.Refused -> UpdateFailure.Refused
        UpdateProblem.Unreadable -> UpdateFailure.Unreadable
        UpdateProblem.Damaged -> UpdateFailure.Damaged
        UpdateProblem.NoSpace -> UpdateFailure.NoSpace
    }

    companion object {
        /** Null when this copy of the app cannot update itself. */
        fun of(context: Context, scope: CoroutineScope): Updater? = if (UpdateSupport.isAvailable(context)) {
            Updater(
                scope,
                UpdateStore(context.updateDataStore),
                UpdateSource(BuildConfig.UPDATE_REPOSITORY),
                File(context.cacheDir, "update"),
                ApkCheck(context),
                UpdateInstaller(context),
            )
        } else {
            null
        }
    }
}
