package tokenmonitor.mobile.core.log

import tokenmonitor.mobile.core.model.Identity
import java.net.URI
import java.net.URISyntaxException

/**
 * Replaces private values with stable placeholders before text reaches a log or an export (ADR-0005).
 *
 * Known values (the configured hub, the secret, identities handed to [placeholder]) are replaced wherever they
 * appear as a whole token; URLs, emails, account hashes, IPv4 addresses and credential headers are replaced by
 * pattern even when they were never registered. Over-redaction is accepted; leaking is not.
 */
class Redactor {
    enum class Kind(internal val label: String) {
        Device("device"),
        Account("account"),
        Project("project"),
        Session("session"),
    }

    private val lock = Any()
    private var hubValues: List<String> = emptyList()
    private var secret: String? = null
    private val identities = LinkedHashMap<String, String>()
    private val counters = IntArray(Kind.entries.size)

    @Volatile
    private var knownRules: List<Rule> = emptyList()

    /** Registers the configured hub address; pass null when no hub is configured. */
    fun setHub(url: String?) = synchronized(lock) {
        val address = url?.trim()?.takeIf { it.isNotEmpty() }
        hubValues = address?.let { listOfNotNull(it.trimEnd('/'), hostOf(it)) }.orEmpty()
        rebuild()
    }

    /** Registers the hub secret; pass null when none is stored. */
    fun setSecret(value: String?) = synchronized(lock) {
        secret = value?.takeIf { it.isNotEmpty() }
        rebuild()
    }

    /** A stable placeholder such as `<device#1>` for [value]; the value is also scrubbed from later text. */
    fun placeholder(value: Identity, kind: Kind): String = synchronized(lock) {
        identities[value.value]?.let { return it }
        if (identities.size >= MAX_IDENTITIES) return "<${kind.label}>"
        val number = ++counters[kind.ordinal]
        "<${kind.label}#$number>".also {
            identities[value.value] = it
            rebuild()
        }
    }

    fun redact(text: String): String {
        var result = text
        for (rule in credentialRules + knownRules + patternRules) {
            result = rule.regex.replace(result, rule.replacement)
        }
        return result
    }

    private fun rebuild() {
        val rules = mutableListOf<Rule>()
        secret?.let { rules += Rule(token(it), SECRET) }
        hubValues.sortedByDescending { it.length }.forEach { rules += Rule(token(it, RegexOption.IGNORE_CASE), HUB) }
        identities.entries.sortedByDescending { it.key.length }.forEach { (value, label) ->
            if (value.isNotBlank()) rules += Rule(token(value), Regex.escapeReplacement(label))
        }
        knownRules = rules
    }

    private class Rule(val regex: Regex, val replacement: String)

    private companion object {
        const val MAX_IDENTITIES = 512
        const val SECRET = "<secret>"
        const val HUB = "<hub>"

        // A known value counts only as a whole token: redacting it inside longer words would let the gaps
        // spell it out.
        fun token(value: String, vararg options: RegexOption) =
            Regex("(?<![A-Za-z0-9])${Regex.escape(value)}(?![A-Za-z0-9])", options.toSet())

        fun hostOf(url: String): String? = try {
            URI(if ("://" in url) url else "http://$url").host?.takeIf { it.isNotEmpty() }
        } catch (_: URISyntaxException) {
            null
        }

        val credentialRules = listOf(
            Rule(Regex("""(?i)(bearer\s+)\S+"""), "$1$SECRET"),
            Rule(Regex("""(?i)(x-token-monitor-secret\s*[:=]\s*)\S+"""), "$1$SECRET"),
            Rule(Regex("""(?i)([?&]secret=)[^&\s]+"""), "$1$SECRET"),
        )

        val patternRules = listOf(
            Rule(Regex("""(?i)\b[a-z][a-z0-9+.-]*://[^\s"']+"""), "<url>"),
            Rule(Regex("""[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}"""), "<email>"),
            Rule(Regex("""(?i)sha256:[0-9a-f]{8,}"""), "<account-key>"),
            Rule(Regex("""(?<![0-9.])(?:[0-9]{1,3}\.){3}[0-9]{1,3}(?![0-9.])"""), "<ip>"),
        )
    }
}
