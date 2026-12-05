package tokenmonitor.mobile.core.log

import tokenmonitor.mobile.core.model.Identity
import java.net.UnknownHostException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class RedactorTest {
    private val redactor = Redactor()

    @Test
    fun `configured hub is replaced by url and by bare host`() {
        redactor.setHub("https://hub.example.com/")

        assertEquals("GET <hub>/api/stats -> 401", redactor.redact("GET https://hub.example.com/api/stats -> 401"))
        assertEquals(
            "Unable to resolve host \"<hub>\": No address",
            redactor.redact("Unable to resolve host \"HUB.example.com\": No address"),
        )
    }

    @Test
    fun `hub typed without a scheme is still recognised`() {
        redactor.setHub("192.168.1.20:8787")

        assertEquals(
            "failed to connect to /<hub> (port 8787)",
            redactor.redact("failed to connect to /192.168.1.20 (port 8787)"),
        )
    }

    @Test
    fun `changing the hub forgets the previous one`() {
        redactor.setHub("https://old.example.net")
        redactor.setHub(null)

        assertEquals("old.example.net", redactor.redact("old.example.net"))
    }

    @Test
    fun `secret is replaced as a whole token only`() {
        redactor.setSecret("conn")

        assertEquals("secret was <secret>", redactor.redact("secret was conn"))
        // Redacting inside longer words would spell the secret out through the gaps.
        assertEquals("Reconnecting", redactor.redact("Reconnecting"))
    }

    @Test
    fun `credential headers and query secrets are replaced even when not registered`() {
        assertEquals("Authorization: Bearer <secret>", redactor.redact("Authorization: Bearer s3cr3t-value"))
        assertEquals("X-Token-Monitor-Secret: <secret>", redactor.redact("X-Token-Monitor-Secret: s3cr3t"))
        assertEquals("<url>", redactor.redact("https://other.example.org/api/stats?secret=abc&x=1"))
        assertEquals("path?secret=<secret>&x=1", redactor.redact("path?secret=abc&x=1"))
    }

    @Test
    fun `unregistered urls, emails, account hashes and ipv4 addresses are replaced by pattern`() {
        val text = "see https://elsewhere.example.org/x by user@example.com for sha256:0123456789abcdef at 10.0.0.7"

        assertEquals("see <url> by <email> for <account-key> at <ip>", redactor.redact(text))
    }

    @Test
    fun `identities get stable numbered placeholders per kind`() {
        val a = redactor.placeholder(Identity("device-a"), Redactor.Kind.Device)
        val b = redactor.placeholder(Identity("device-b"), Redactor.Kind.Device)
        val account = redactor.placeholder(Identity("acct-1"), Redactor.Kind.Account)

        assertEquals("<device#1>", a)
        assertEquals("<device#2>", b)
        assertEquals("<account#1>", account)
        assertEquals(a, redactor.placeholder(Identity("device-a"), Redactor.Kind.Device))
        assertEquals(
            "<device#2> is stale; <device#1> is fresh",
            redactor.redact("device-b is stale; device-a is fresh"),
        )
    }

    @Test
    fun `identity values containing regex or replacement syntax are handled literally`() {
        val label = redactor.placeholder(Identity("host (1) \$2"), Redactor.Kind.Device)

        assertEquals("x $label y", redactor.redact("x host (1) \$2 y"))
    }

    @Test
    fun `exception text is scrubbed`() {
        redactor.setHub("https://hub.example.com")
        val trace = UnknownHostException("Unable to resolve host \"hub.example.com\"").stackTraceToString()

        assertFalse("hub.example.com" in redactor.redact(trace))
    }
}
