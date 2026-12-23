package tokenmonitor.mobile.core.update

import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.SocketEffect
import okhttp3.ConnectionSpec
import okhttp3.HttpUrl.Companion.toHttpUrl
import okio.ByteString.Companion.encodeUtf8
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UpdateClientTest {
    private val server = MockWebServer()
    private val folder = createTempDirectory("update").toFile()
    private val target = File(folder, "updates/update.apk")

    /** The addresses the client asked for, before they were sent to [server] instead. */
    private val asked = mutableListOf<String>()

    @BeforeTest
    fun start() = server.start()

    @AfterTest
    fun stop() {
        server.close()
        folder.deleteRecursively()
    }

    @Test
    fun `a newer version is found through GitHub's redirects`() {
        redirect("https://github.com/owner/app/releases/download/v0.2.0/update.json")
        redirect("https://release-assets.githubusercontent.com/file?sig=abc")
        answer(updateJson())

        val found = assertIs<UpdateCheck.Available>(client().check(installed = 11, sdk = 26))

        assertEquals("0.2.0", found.manifest.versionName)
        assertEquals("https://github.com/owner/app/releases/latest/download/update.json", asked.first())
        assertEquals("https://release-assets.githubusercontent.com/file?sig=abc", asked.last())
        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("token-monitor-mobile", request.headers["User-Agent"])
        assertNull(request.headers["Authorization"])
        assertNull(request.headers["Cookie"])
    }

    @Test
    fun `the same and older versions are not offered`() {
        listOf(12L, 13L).forEach { installed ->
            answer(updateJson(versionCode = 12))
            assertEquals(UpdateCheck.UpToDate, client().check(installed, sdk = 37))
        }
    }

    @Test
    fun `a version for a newer Android is named but not offered`() {
        answer(updateJson(minSdk = 30))

        assertIs<UpdateCheck.NeedsNewerAndroid>(client().check(installed = 1, sdk = 29))
    }

    @Test
    fun `redirects to other hosts or to cleartext are refused before they are followed`() {
        listOf(
            "https://example.com/update.json",
            "http://github.com/owner/app/update.json",
            "https://github.com.example.com/update.json",
            "https://github.com:8443/update.json",
            "https://user@github.com/update.json",
        ).forEach { address ->
            asked.clear()
            redirect(address)
            assertEquals(UpdateCheck.Failed(UpdateProblem.Refused), client().check(1, 37), address)
            assertEquals(1, asked.size, address)
        }
    }

    @Test
    fun `an endless redirect ends`() {
        repeat(5) { redirect("https://github.com/owner/app/again") }

        assertEquals(UpdateCheck.Failed(UpdateProblem.Refused), client().check(1, 37))
    }

    @Test
    fun `a failed check says why`() {
        server.enqueue(MockResponse.Builder().code(404).build())
        assertEquals(UpdateCheck.Failed(UpdateProblem.Missing), client().check(1, 37))
        server.enqueue(MockResponse.Builder().code(503).build())
        assertEquals(UpdateCheck.Failed(UpdateProblem.Refused), client().check(1, 37))
        answer("<html>")
        assertEquals(UpdateCheck.Failed(UpdateProblem.Unreadable), client().check(1, 37))
        answer(updateJson() + " ".repeat(64 * 1024))
        assertEquals(UpdateCheck.Failed(UpdateProblem.Unreadable), client().check(1, 37))
        server.close()
        assertEquals(UpdateCheck.Failed(UpdateProblem.NoConnection), client().check(1, 37))
    }

    @Test
    fun `the default client refuses cleartext`() {
        assertEquals(listOf(ConnectionSpec.MODERN_TLS), UpdateClient.defaultHttpClient().connectionSpecs)
    }

    @Test
    fun `a matching file is stored, with progress on the way`() {
        redirect("https://release-assets.githubusercontent.com/file")
        answer("apk")
        val progress = mutableListOf<Long>()

        val result = client().download(manifest(), target, progress::add)

        assertEquals(UpdateDownload.Done(target), result)
        assertEquals("apk", target.readText())
        assertEquals(3, progress.last())
        assertEquals(
            "https://github.com/owner/app/releases/download/v0.2.0/token-monitor-mobile-0.2.0.apk",
            asked.first(),
        )
    }

    @Test
    fun `a file with another size or checksum is not kept`() {
        listOf("ap", "apk+", "akp").forEach { content ->
            answer(content)
            assertEquals(UpdateDownload.Failed(UpdateProblem.Damaged), client().download(manifest(), target), content)
            assertFalse(target.exists(), content)
        }
    }

    @Test
    fun `an unfinished download is not kept`() {
        val whole = "x".repeat(1024 * 1024)
        server.enqueue(
            MockResponse.Builder().code(200).body(whole).onResponseBody(SocketEffect.CloseSocket()).build(),
        )

        assertEquals(UpdateDownload.Failed(UpdateProblem.NoConnection), client().download(manifest(whole), target))
        assertFalse(target.exists())
    }

    @Test
    fun `a cancelled download ends and leaves nothing behind`() {
        val large = "x".repeat(1024 * 1024)
        answer(large)
        val client = client()

        val result = client.download(manifest(large), target) { client.cancel() }

        assertIs<UpdateDownload.Failed>(result)
        assertFalse(target.exists())
        answer(updateJson())
        assertIs<UpdateCheck.Available>(client.check(1, 37), "a later check starts afresh")
        client.cancel()
        answer("apk")
        assertIs<UpdateDownload.Done>(client.download(manifest(), target), "a later download starts afresh")
    }

    @Test
    fun `a file larger than the free space is not requested`() {
        val huge = manifest().copy(apkBytes = Long.MAX_VALUE)

        assertEquals(UpdateDownload.Failed(UpdateProblem.NoSpace), client().download(huge, target))
        assertTrue(asked.isEmpty())
    }

    private fun client() = UpdateClient(
        UpdateSource("owner/app"),
        // The real client, with github.com replaced by the local server.
        UpdateClient.defaultHttpClient().newBuilder()
            .connectionSpecs(listOf(ConnectionSpec.CLEARTEXT))
            .addInterceptor { chain ->
                val url = chain.request().url
                asked += url.toString()
                val local = server.url("/").newBuilder().encodedPath(url.encodedPath).build()
                chain.proceed(chain.request().newBuilder().url(local).build())
            }
            .build(),
    )

    private fun manifest(content: String = "apk") = assertNotNull(
        UpdateManifest.parse(updateJson(bytes = content.length.toLong(), sha256 = content.encodeUtf8().sha256().hex())),
    )

    private fun answer(body: String) = server.enqueue(MockResponse.Builder().code(200).body(body).build())

    private fun redirect(address: String) =
        server.enqueue(MockResponse.Builder().code(302).setHeader("Location", address).build())
}

class UpdateSourceTest {
    @Test
    fun `only GitHub and its file host are allowed`() {
        assertTrue(UpdateSource.allows("https://github.com/a".toHttpUrl()))
        assertTrue(UpdateSource.allows("https://release-assets.githubusercontent.com/a".toHttpUrl()))
        assertFalse(UpdateSource.allows("https://raw.githubusercontent.com/a".toHttpUrl()))
        assertFalse(UpdateSource.allows("http://github.com/a".toHttpUrl()))
    }
}
