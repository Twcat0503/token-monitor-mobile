package tokenmonitor.mobile.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.Serializer
import androidx.datastore.dataStore
import kotlinx.coroutines.flow.first
import tokenmonitor.mobile.core.cache.SnapshotRecord
import tokenmonitor.mobile.core.cache.SnapshotRecordCodec
import tokenmonitor.mobile.core.hub.HubAddress
import tokenmonitor.mobile.core.log.LogArea
import tokenmonitor.mobile.log.AppLog
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.time.Instant

internal val Context.snapshotDataStore: DataStore<SavedSnapshot> by dataStore("snapshot.bin", SnapshotSerializer)

/** The DataStore value; DataStore needs a non-null type, so "nothing saved" is a null [record]. */
data class SavedSnapshot(val record: SnapshotRecord?)

internal object SnapshotSerializer : Serializer<SavedSnapshot> {
    override val defaultValue = SavedSnapshot(null)

    override suspend fun readFrom(input: InputStream) = SavedSnapshot(SnapshotRecordCodec.read(input))

    override suspend fun writeTo(t: SavedSnapshot, output: OutputStream) {
        t.record?.let { SnapshotRecordCodec.write(it, output) }
    }
}

/**
 * The last successful `/api/stats` response (ADR-0008). Only hub fetches write here, so sample data never does.
 * Storage failures are logged and swallowed: losing the saved copy must never break a refresh.
 */
class SnapshotStore(private val dataStore: DataStore<SavedSnapshot>) {
    /** The saved record for [hub], or null when there is none or it was saved for a different hub. */
    suspend fun read(hub: HubAddress): SnapshotRecord? {
        val record = try {
            dataStore.data.first().record
        } catch (e: IOException) {
            AppLog.w(LogArea.Storage, "snapshot read failed", e)
            null
        } ?: return null
        if (record.hubId != SnapshotRecord.hubId(hub.baseUrl)) {
            AppLog.w(LogArea.Storage, "snapshot ignored reason=other-hub")
            return null
        }
        return record
    }

    suspend fun save(hub: HubAddress, body: String, fetchedAt: Instant) {
        val hubId = SnapshotRecord.hubId(hub.baseUrl)
        try {
            dataStore.updateData { saved ->
                val names = saved.record?.takeIf { it.hubId == hubId }?.namesBody
                SavedSnapshot(SnapshotRecord(hubId, fetchedAt, body, names))
            }
            AppLog.d(LogArea.Storage) { "snapshot saved chars=${body.length}" }
        } catch (e: IOException) {
            AppLog.w(LogArea.Storage, "snapshot save failed", e)
        }
    }

    /** Keeps the hub's shared model names beside its saved snapshot; without one there is nothing to name. */
    suspend fun saveNames(hub: HubAddress, body: String) {
        val hubId = SnapshotRecord.hubId(hub.baseUrl)
        try {
            dataStore.updateData { saved ->
                if (saved.record?.hubId == hubId) SavedSnapshot(saved.record.copy(namesBody = body)) else saved
            }
        } catch (e: IOException) {
            AppLog.w(LogArea.Storage, "model names save failed", e)
        }
    }

    /** Deletes the saved record, or with [of] only one that belongs to that hub. */
    suspend fun clear(of: HubAddress? = null) {
        val hubId = of?.let { SnapshotRecord.hubId(it.baseUrl) }
        var cleared = false
        try {
            dataStore.updateData { saved ->
                cleared = saved.record != null && (hubId == null || saved.record.hubId == hubId)
                if (cleared) SavedSnapshot(null) else saved
            }
            if (cleared) AppLog.i(LogArea.Storage, "snapshot cleared")
        } catch (e: IOException) {
            AppLog.w(LogArea.Storage, "snapshot clear failed", e)
        }
    }
}
