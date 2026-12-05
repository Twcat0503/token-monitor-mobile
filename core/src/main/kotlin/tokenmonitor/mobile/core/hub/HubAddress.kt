package tokenmonitor.mobile.core.hub

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress

/**
 * A hub address that passed the network policy of ADR-0003: HTTPS everywhere, cleartext HTTP only for
 * loopback, private and carrier-grade NAT (VPN) IP addresses the user typed.
 */
class HubAddress private constructor(internal val url: HttpUrl, val scope: Scope) {
    enum class Scope {
        /** `localhost`, 127.0.0.0/8, ::1. */
        Loopback,

        /** RFC 1918, IPv4 link-local, IPv6 unique-local (RFC 4193) and link-local addresses. */
        Private,

        /** 100.64.0.0/10, used by carrier-grade NAT and VPN overlays. */
        SharedAddressSpace,

        /** Any other address, including every host name. */
        Public,
    }

    enum class Problem {
        Empty,
        NotAUrl,
        UnsupportedScheme,
        CredentialsInUrl,
        SecretInUrl,
        QueryOrFragment,
        CleartextToPublicHost,
    }

    /** The normalised address, without a trailing slash. Identity-bearing: redact before logging. */
    val baseUrl: String get() = url.toString().trimEnd('/')

    val isCleartext: Boolean get() = !url.isHttps

    /**
     * Whether the app should ask for `ACCESS_LOCAL_NETWORK` before connecting. Android decides by the network
     * the address is on, which the app cannot know for a host name; private addresses and mDNS `.local` names
     * are the cases that are certainly local. Whether VPN overlays need it is still open (persistent-display.md).
     */
    val needsLocalNetworkPermission: Boolean get() = scope == Scope.Private || url.host.endsWith(".local")

    override fun toString(): String = "HubAddress(scope=$scope, cleartext=$isCleartext)"

    override fun equals(other: Any?): Boolean = other is HubAddress && other.url == url

    override fun hashCode(): Int = url.hashCode()

    sealed interface Result {
        data class Valid(val address: HubAddress) : Result

        data class Invalid(val problem: Problem) : Result
    }

    companion object {
        /** Parses what the user typed. Without a scheme, HTTPS is assumed. */
        fun parse(input: String): Result {
            val text = input.trim()
            val scheme = text.substringBefore("://", missingDelimiterValue = "").lowercase()
            val url = (if (scheme.isEmpty()) "https://$text" else text).toHttpUrlOrNull()
            val problem = when {
                text.isEmpty() -> Problem.Empty
                scheme.isNotEmpty() && scheme != "http" && scheme != "https" -> Problem.UnsupportedScheme
                url == null -> Problem.NotAUrl
                else -> problemOf(url)
            }
            return if (problem != null || url == null) {
                Result.Invalid(problem ?: Problem.NotAUrl)
            } else {
                Result.Valid(HubAddress(url, scopeOf(url.host)))
            }
        }

        private fun problemOf(url: HttpUrl): Problem? = when {
            url.username.isNotEmpty() || url.password.isNotEmpty() -> Problem.CredentialsInUrl
            url.queryParameterNames.any { it.equals("secret", ignoreCase = true) } -> Problem.SecretInUrl
            url.query != null || url.fragment != null -> Problem.QueryOrFragment
            !url.isHttps && scopeOf(url.host) == Scope.Public -> Problem.CleartextToPublicHost
            else -> null
        }

        private fun scopeOf(host: String): Scope {
            if (host.equals("localhost", ignoreCase = true)) return Scope.Loopback
            val address = ipLiteral(host) ?: return Scope.Public
            return when {
                address.isLoopbackAddress -> Scope.Loopback
                address.isSiteLocalAddress || address.isLinkLocalAddress -> Scope.Private
                address is Inet6Address && isUniqueLocal(address) -> Scope.Private
                address is Inet4Address && isSharedAddressSpace(address) -> Scope.SharedAddressSpace
                else -> Scope.Public
            }
        }

        // Literals are decoded by hand so that a host name never triggers a DNS lookup.
        private fun ipLiteral(host: String): InetAddress? = when {
            ':' in host -> ipv6Bytes(host)?.let(InetAddress::getByAddress)
            else -> ipv4Bytes(host)?.let(InetAddress::getByAddress)
        }

        private fun ipv4Bytes(host: String): ByteArray? {
            val parts = host.split('.')
            if (parts.size != IPV4_PARTS) return null
            val bytes = ByteArray(IPV4_PARTS)
            parts.forEachIndexed { index, part ->
                val value = part.takeIf { it.isNotEmpty() && it.length <= MAX_OCTET_DIGITS && it.all(Char::isDigit) }
                    ?.toInt()
                    ?.takeIf { it <= MAX_OCTET }
                    ?: return null
                bytes[index] = value.toByte()
            }
            return bytes
        }

        // HttpUrl has already validated and canonicalised IPv6 literals; this only expands them to 16 bytes.
        private fun ipv6Bytes(host: String): ByteArray? {
            val halves = host.split("::")
            val head = halves[0].split(':').filter { it.isNotEmpty() }
            val tail = halves.getOrNull(1)?.split(':')?.filter { it.isNotEmpty() }.orEmpty()
            val padding = if (halves.size == 2) (IPV6_GROUPS - head.size - tail.size).coerceAtLeast(0) else 0
            val groups = head + List(padding) { "0" } + tail
            val values = groups.mapNotNull { group -> group.toIntOrNull(radix = 16)?.takeIf { it in 0..MAX_GROUP } }
            val valid = halves.size <= 2 && '.' !in host && groups.size == IPV6_GROUPS && values.size == IPV6_GROUPS
            return values.takeIf { valid }
                ?.flatMap { listOf((it shr Byte.SIZE_BITS).toByte(), it.toByte()) }
                ?.toByteArray()
        }

        private fun isUniqueLocal(address: Inet6Address) =
            address.address[0].toInt() and UNIQUE_LOCAL_MASK == UNIQUE_LOCAL_PREFIX

        private fun isSharedAddressSpace(address: Inet4Address): Boolean {
            val bytes = address.address
            return bytes[0].toInt() and BYTE_MASK == SHARED_FIRST_OCTET &&
                bytes[1].toInt() and SHARED_SECOND_MASK == SHARED_SECOND_PREFIX
        }

        private const val IPV4_PARTS = 4
        private const val IPV6_GROUPS = 8
        private const val MAX_OCTET = 255
        private const val MAX_OCTET_DIGITS = 3
        private const val MAX_GROUP = 0xFFFF
        private const val BYTE_MASK = 0xFF

        // fc00::/7
        private const val UNIQUE_LOCAL_MASK = 0xFE
        private const val UNIQUE_LOCAL_PREFIX = 0xFC

        // 100.64.0.0/10
        private const val SHARED_FIRST_OCTET = 100
        private const val SHARED_SECOND_MASK = 0xC0
        private const val SHARED_SECOND_PREFIX = 64
    }
}
