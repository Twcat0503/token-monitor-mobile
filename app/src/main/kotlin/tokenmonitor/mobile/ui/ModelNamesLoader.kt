package tokenmonitor.mobile.ui

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import tokenmonitor.mobile.core.hub.ModelNamesResult
import tokenmonitor.mobile.core.log.LogArea
import tokenmonitor.mobile.core.names.ModelGrouping
import tokenmonitor.mobile.core.names.SharedModelNames
import tokenmonitor.mobile.data.HubSettings
import tokenmonitor.mobile.data.SnapshotStore
import tokenmonitor.mobile.log.AppLog
import java.time.Duration
import java.time.Instant

/**
 * Keeps the model names the user's computers share (docs/research/hub-api.md, "Model names"). They are read once for
 * each revision a snapshot announces, and no sooner than 30 s after a failure. A hub that announces none, or `0` for
 * "nothing shared yet", is never asked. The last copy is saved beside the snapshot it names.
 */
class ModelNamesLoader(
    private val scope: CoroutineScope,
    private val saved: SnapshotStore,
    private val fetch: suspend (HubSettings) -> ModelNamesResult,
) {
    private val mutableShared = MutableStateFlow<SharedModelNames?>(null)

    /** Null until known: the hub was not asked yet, did not answer, or is too old to share names. */
    val shared: StateFlow<SharedModelNames?> = mutableShared.asStateFlow()

    private var source: Source? = null
    private var readFor: Long? = null
    private var failedAt: Instant? = null
    private var reading: Job? = null

    /** The copy saved with [source]'s snapshot, to show both together. */
    fun restore(source: Source.Hub, names: SharedModelNames?) {
        follow(source, revision = null)
        if (names == null || mutableShared.value != null) return
        readFor = names.revision
        mutableShared.value = names
    }

    /** [source]'s newest snapshot announces [revision]; null when it says nothing or the names are not needed. */
    fun follow(source: Source, revision: Long?) {
        if (source != this.source) forget(source)
        when {
            source !is Source.Hub || revision == null || revision == readFor -> Unit

            revision == NEVER_SHARED -> {
                readFor = revision
                mutableShared.value = SharedModelNames(NEVER_SHARED, emptyMap(), ModelGrouping.Off)
            }

            reading?.isActive != true && !failedLately() -> reading = scope.launch { read(source, revision) }
        }
    }

    private fun failedLately(): Boolean = failedAt?.let { Instant.now().isBefore(it.plus(RETRY_AFTER)) } == true

    private fun forget(source: Source) {
        reading?.cancel()
        reading = null
        this.source = source
        readFor = null
        failedAt = null
        mutableShared.value = null
    }

    private suspend fun read(source: Source.Hub, revision: Long) {
        val result = fetch(source.settings)
        if (this.source != source) return
        failedAt = if (result is ModelNamesResult.Failed) Instant.now() else null
        if (failedAt == null) readFor = revision
        when (result) {
            is ModelNamesResult.Loaded -> {
                mutableShared.value = result.names
                AppLog.d(LogArea.Hub) { "model names loaded aliases=${result.names.aliases.size}" }
                saved.saveNames(source.settings.address, result.body)
            }

            ModelNamesResult.Unsupported -> AppLog.i(LogArea.Hub, "model names unsupported")

            is ModelNamesResult.Failed -> AppLog.w(
                LogArea.Hub,
                "model names failed reason=${result.reason.logName()}",
            )
        }
    }

    private companion object {
        const val NEVER_SHARED = 0L
        val RETRY_AFTER: Duration = Duration.ofSeconds(30)
    }
}
