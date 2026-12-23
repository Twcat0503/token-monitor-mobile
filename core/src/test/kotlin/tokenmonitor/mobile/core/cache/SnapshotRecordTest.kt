package tokenmonitor.mobile.core.cache

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class SnapshotRecordTest {
    private val hubId = SnapshotRecord.hubId("https://hub.example.com/")
    private val record = SnapshotRecord(hubId, Instant.parse("2026-01-15T08:00:00Z"), fixture("stats-full.json"))

    @Test
    fun `a record survives a write and read unchanged`() {
        val unicode = record.copy(body = """{"label":"工作階段 · ü"}""")

        assertEquals(record, roundTrip(record))
        assertEquals(unicode, roundTrip(unicode))
    }

    @Test
    fun `the saved body is parsed with the current parser`() {
        val snapshot = assertNotNull(record.snapshot())

        assertEquals(600_000L, snapshot.staleAfterMs)
        assertNull(record.copy(body = "not json").snapshot())
    }

    @Test
    fun `shared model names are kept with the record, and a damaged end costs only them`() {
        val names = """{"revision":2,"value":{"modelAliases":{"model-a":"alpha"},"modelAliasGrouping":"off"}}"""
        val named = record.copy(namesBody = names)
        val bytes = encode(named)

        assertEquals(named, roundTrip(named))
        assertEquals(mapOf("model-a" to "alpha"), named.names()?.aliases)
        assertNull(record.names())
        assertEquals(record, SnapshotRecordCodec.read(ByteArrayInputStream(bytes.copyOf(bytes.size - 3))))
    }

    @Test
    fun `unreadable input reads as no record`() {
        val bytes = encode(record)
        val truncated = bytes.copyOf(bytes.size - 10)
        val otherFormat = byteArrayOf(0, 0, 0, 2) + bytes.copyOfRange(4, bytes.size)

        assertNull(SnapshotRecordCodec.read(ByteArrayInputStream(ByteArray(0))))
        assertNull(SnapshotRecordCodec.read(ByteArrayInputStream(truncated)))
        assertNull(SnapshotRecordCodec.read(ByteArrayInputStream(otherFormat)))
    }

    @Test
    fun `a body length beyond the response limit is refused`() {
        val bytes = ByteArrayOutputStream().also { out ->
            DataOutputStream(out).apply {
                writeInt(1)
                writeUTF(hubId)
                writeLong(0)
                writeInt(Int.MAX_VALUE)
            }
        }.toByteArray()

        assertNull(SnapshotRecordCodec.read(ByteArrayInputStream(bytes)))
    }

    @Test
    fun `hub ids are stable, differ per hub and do not reveal the address`() {
        assertEquals(hubId, SnapshotRecord.hubId("https://hub.example.com/"))
        assertNotEquals(hubId, SnapshotRecord.hubId("https://other.example.com/"))
        assertEquals(64, hubId.length)
        assertFalse("example" in hubId)
    }

    @Test
    fun `printing a record shows neither the body nor the hub`() {
        val printed = record.toString()

        assertFalse(record.body in printed)
        assertFalse(hubId in printed)
    }

    private fun roundTrip(record: SnapshotRecord): SnapshotRecord? =
        SnapshotRecordCodec.read(ByteArrayInputStream(encode(record)))

    private fun encode(record: SnapshotRecord): ByteArray =
        ByteArrayOutputStream().also { SnapshotRecordCodec.write(record, it) }.toByteArray()

    private fun fixture(name: String): String = assertNotNull(javaClass.getResource("/fixtures/$name"), name).readText()
}
