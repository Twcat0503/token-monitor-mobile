package tokenmonitor.mobile.core.update

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class UpdateManifestTest {
    @Test
    fun `a complete file is read`() {
        val manifest = assertNotNull(UpdateManifest.parse(updateJson()))

        assertEquals(12, manifest.versionCode)
        assertEquals("0.2.0", manifest.versionName)
        assertEquals(26, manifest.minSdk)
        assertEquals("token-monitor-mobile-0.2.0.apk", manifest.apkName)
        assertEquals(3, manifest.apkBytes)
        assertEquals("0".repeat(64), manifest.sha256)
    }

    @Test
    fun `notes fall back to English and may be missing`() {
        val manifest = assertNotNull(UpdateManifest.parse(updateJson()))
        assertEquals("修正錯誤", manifest.notesIn("zh-TW"))
        assertEquals("Fixes", manifest.notesIn("fr"))

        val silent = assertNotNull(UpdateManifest.parse(updateJson().replace("notes", "other")))
        assertNull(silent.notesIn("en"))
    }

    @Test
    fun `fields added later are ignored but a later format is not guessed at`() {
        assertNotNull(UpdateManifest.parse(updateJson().replaceFirst("{", """{"channel":"stable",""")))
        assertNull(UpdateManifest.parse(updateJson().replace(":1,", ":2,")))
    }

    @Test
    fun `a file with a missing or wrong-typed field is refused as a whole`() {
        listOf("format", "versionCode", "versionName", "minSdk", "apk", "name", "bytes", "sha256").forEach { field ->
            assertNull(UpdateManifest.parse(updateJson().replace("\"$field\"", "\"x\"")), field)
        }
        assertNull(UpdateManifest.parse(updateJson().replace(":12,", """:"12",""")))
        assertNull(UpdateManifest.parse(updateJson().replace(":26,", ":4294967322,")))
    }

    @Test
    fun `what is not JSON is refused`() {
        listOf("", "<html>", "[]", "null", "{").forEach { assertNull(UpdateManifest.parse(it), it) }
    }

    @Test
    fun `names that could change the address are refused`() {
        listOf("../0.2.0", "0.2.0/..", "0.2", "0.2.0?x", "v0.2.0", "").forEach {
            assertNull(UpdateManifest.parse(updateJson(versionName = it)), it)
        }
        listOf("../a.apk", "a/b.apk", "a.apk?x", "%2e%2e.apk", ".apk", "a.zip").forEach {
            assertNull(UpdateManifest.parse(updateJson(apkName = it)), it)
        }
        assertNotNull(UpdateManifest.parse(updateJson(versionName = "0.2.0-rc.1")))
    }

    @Test
    fun `impossible sizes, checksums and version codes are refused`() {
        listOf(0, -1, 101L * 1024 * 1024).forEach { assertNull(UpdateManifest.parse(updateJson(bytes = it)), "$it") }
        listOf("", "0".repeat(63), "g".repeat(64)).forEach { assertNull(UpdateManifest.parse(updateJson(sha256 = it))) }
        assertNull(UpdateManifest.parse(updateJson(versionCode = 0)))
    }
}

/** What the build writes, for a three-byte file. */
internal fun updateJson(
    versionCode: Long = 12,
    versionName: String = "0.2.0",
    minSdk: Int = 26,
    apkName: String = "token-monitor-mobile-0.2.0.apk",
    bytes: Long = 3,
    sha256: String = "0".repeat(64),
): String = """
    {"format":1,"versionCode":$versionCode,"versionName":"$versionName","minSdk":$minSdk,
    "apk":{"name":"$apkName","bytes":$bytes,"sha256":"$sha256"},
    "notes":{"en":"Fixes","zh-TW":"修正錯誤"}}
""".trimIndent()
