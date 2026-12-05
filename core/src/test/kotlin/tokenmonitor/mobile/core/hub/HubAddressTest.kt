package tokenmonitor.mobile.core.hub

import tokenmonitor.mobile.core.hub.HubAddress.Problem
import tokenmonitor.mobile.core.hub.HubAddress.Scope
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class HubAddressTest {
    @Test
    fun `host without a scheme defaults to https`() {
        val address = valid("hub.example.com")

        assertEquals("https://hub.example.com", address.baseUrl)
        assertEquals(Scope.Public, address.scope)
        assertFalse(address.isCleartext)
    }

    @Test
    fun `a base path is kept without its trailing slash`() {
        assertEquals("https://hub.example.com/tm", valid("https://hub.example.com/tm/").baseUrl)
    }

    @Test
    fun `cleartext is refused for public hosts and public ip addresses`() {
        assertEquals(Problem.CleartextToPublicHost, invalid("http://hub.example.com"))
        assertEquals(Problem.CleartextToPublicHost, invalid("http://203.0.113.10"))
        assertEquals(Problem.CleartextToPublicHost, invalid("http://172.32.0.1"))
        assertEquals(Problem.CleartextToPublicHost, invalid("http://100.128.0.1"))
        assertEquals(Problem.CleartextToPublicHost, invalid("http://[2001:db8::1]"))
        assertEquals(Problem.CleartextToPublicHost, invalid("http://999.1.1.1"))
    }

    @Test
    fun `cleartext is allowed for loopback, private and shared address space ips`() {
        assertEquals(Scope.Loopback, valid("http://localhost:8787").scope)
        assertEquals(Scope.Loopback, valid("http://127.0.0.1:8787").scope)
        assertEquals(Scope.Loopback, valid("http://[::1]:8787").scope)
        assertEquals(Scope.Private, valid("http://10.1.2.3").scope)
        assertEquals(Scope.Private, valid("http://172.16.0.1").scope)
        assertEquals(Scope.Private, valid("http://192.168.1.20:8787").scope)
        assertEquals(Scope.Private, valid("http://169.254.10.1").scope)
        assertEquals(Scope.Private, valid("http://[fd12:3456::1]").scope)
        assertEquals(Scope.Private, valid("http://[fe80::1]").scope)
        assertEquals(Scope.SharedAddressSpace, valid("http://100.64.1.2:8787").scope)
        assertTrue(valid("http://192.168.1.20:8787").isCleartext)
    }

    @Test
    fun `local network permission is wanted only for addresses that are certainly local`() {
        assertTrue(valid("http://192.168.1.20:8787").needsLocalNetworkPermission)
        assertTrue(valid("https://hub.local").needsLocalNetworkPermission)
        assertFalse(valid("http://127.0.0.1:8787").needsLocalNetworkPermission)
        assertFalse(valid("http://100.64.1.2").needsLocalNetworkPermission)
        assertFalse(valid("https://hub.example.com").needsLocalNetworkPermission)
    }

    @Test
    fun `addresses that could leak or misroute the secret are refused`() {
        assertEquals(Problem.CredentialsInUrl, invalid("https://user:pass@hub.example.com"))
        assertEquals(Problem.SecretInUrl, invalid("https://hub.example.com/?secret=abc"))
        assertEquals(Problem.SecretInUrl, invalid("https://hub.example.com/?Secret=abc"))
        assertEquals(Problem.QueryOrFragment, invalid("https://hub.example.com/?x=1"))
        assertEquals(Problem.QueryOrFragment, invalid("https://hub.example.com/#top"))
    }

    @Test
    fun `malformed input is reported`() {
        assertEquals(Problem.Empty, invalid("   "))
        assertEquals(Problem.UnsupportedScheme, invalid("ftp://hub.example.com"))
        assertEquals(Problem.NotAUrl, invalid("hub example"))
        assertEquals(Problem.NotAUrl, invalid("https://"))
    }

    @Test
    fun `string form does not reveal the address`() {
        assertFalse("example" in valid("https://hub.example.com").toString())
    }

    private fun valid(input: String): HubAddress = assertIs<HubAddress.Result.Valid>(HubAddress.parse(input)).address

    private fun invalid(input: String): Problem = assertIs<HubAddress.Result.Invalid>(HubAddress.parse(input)).problem
}
