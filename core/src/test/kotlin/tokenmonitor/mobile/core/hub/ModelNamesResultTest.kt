package tokenmonitor.mobile.core.hub

import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import tokenmonitor.mobile.core.names.ModelGrouping
import tokenmonitor.mobile.core.names.SharedModelNames
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class ModelNamesResultTest {
    private val server = MockWebServer()

    @BeforeTest
    fun start() = server.start()

    @AfterTest
    fun stop() = server.close()

    @Test
    fun `the shared names are read with a GET and the secret`() {
        val names = loaded(
            """{"ok":true,"version":1,"revision":4,"updatedAt":"2026-01-15T08:00:00.000Z","value":{
                "modelAliases":{"vendor/model-a":"alpha","broken":5},"modelAliasGrouping":"duplicates"}}""",
        )

        assertEquals(SharedModelNames(4, mapOf("vendor/model-a" to "alpha"), ModelGrouping.Duplicates), names)
        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/api/sync/settings/modelAliases", request.url.encodedPath)
        assertEquals("Bearer s", request.headers["Authorization"])
    }

    @Test
    fun `names never shared and modes from a newer hub leave everything as reported`() {
        val never = """{"ok":true,"version":1,"revision":0,"updatedAt":"","value":null}"""
        val newer = """{"revision":2,"value":{"modelAliasGrouping":"fuzzy"}}"""

        assertEquals(SharedModelNames(0, emptyMap(), ModelGrouping.Off), loaded(never))
        assertEquals(SharedModelNames(2, emptyMap(), ModelGrouping.Off), loaded(newer))
    }

    @Test
    fun `an older hub is told apart from a failure`() {
        server.enqueue(MockResponse.Builder().code(404).body("""{"error":"not_found"}""").build())
        server.enqueue(MockResponse.Builder().code(401).body("""{"error":"unauthorized"}""").build())
        server.enqueue(MockResponse.Builder().code(200).body("<html></html>").build())

        assertEquals(ModelNamesResult.Unsupported, client().fetchModelNames())
        assertEquals(ModelNamesResult.Failed(ConnectionResult.SecretRejected), client().fetchModelNames())
        assertEquals(ModelNamesResult.Failed(ConnectionResult.NotAHub), client().fetchModelNames())
    }

    private fun loaded(body: String): SharedModelNames {
        server.enqueue(MockResponse.Builder().code(200).body(body).build())
        return assertIs<ModelNamesResult.Loaded>(client().fetchModelNames()).names
    }

    private fun client(): HubClient {
        val url = server.url("/").toString().replace(server.hostName, "127.0.0.1")
        return HubClient(assertIs<HubAddress.Result.Valid>(HubAddress.parse(url)).address, "s")
    }
}
