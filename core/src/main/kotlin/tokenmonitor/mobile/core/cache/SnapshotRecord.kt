package tokenmonitor.mobile.core.cache

import tokenmonitor.mobile.core.hub.HubClient
import tokenmonitor.mobile.core.model.StatsSnapshot
import tokenmonitor.mobile.core.parse.HubParser
import tokenmonitor.mobile.core.parse.ParseResult
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.time.Instant

/**
 * The body of the last successful `/api/stats` response, when it was fetched and which hub sent it (ADR-0008).
 * The body is kept as received and parsed on every read, so parser fixes also apply to saved data.
 */
data class SnapshotRecord(val hubId: String, val fetchedAt: Instant, val body: String) {
    fun snapshot(): StatsSnapshot? = (HubParser.parseStats(body) as? ParseResult.Success)?.value

    override fun toString(): String = "SnapshotRecord(fetchedAt=$fetchedAt, chars=${body.length})"

    companion object {
        /** A digest of the hub's base URL, so a record saved for one hub is never shown for another. */
        fun hubId(baseUrl: String): String = MessageDigest.getInstance("SHA-256")
            .digest(baseUrl.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }
}

/**
 * A versioned binary layout for [SnapshotRecord]. Anything unreadable (an empty file, another version, a
 * truncated write) reads as no record rather than an error: the saved copy is a convenience, never a source
 * of truth.
 */
object SnapshotRecordCodec {
    private const val FORMAT = 1

    fun write(record: SnapshotRecord, output: OutputStream) {
        val body = record.body.toByteArray(Charsets.UTF_8)
        DataOutputStream(output).apply {
            writeInt(FORMAT)
            writeUTF(record.hubId)
            writeLong(record.fetchedAt.toEpochMilli())
            writeInt(body.size)
            write(body)
            flush()
        }
    }

    fun read(input: InputStream): SnapshotRecord? = try {
        val data = DataInputStream(input)
        if (data.readInt() != FORMAT) return null
        val hubId = data.readUTF()
        val fetchedAt = Instant.ofEpochMilli(data.readLong())
        val size = data.readInt()
        if (size < 0 || size > HubClient.DEFAULT_MAX_BODY_BYTES) return null
        val body = ByteArray(size).also(data::readFully).toString(Charsets.UTF_8)
        SnapshotRecord(hubId, fetchedAt, body)
    } catch (_: IOException) {
        null
    }
}
