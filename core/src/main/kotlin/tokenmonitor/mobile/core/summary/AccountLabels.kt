package tokenmonitor.mobile.core.summary

import tokenmonitor.mobile.core.model.ProviderLimit
import java.security.MessageDigest
import java.util.Locale

/**
 * Plan and account names that tell one provider's accounts apart (docs/research/hub-api.md). Blank hub strings
 * count as absent. The account name is identity-bearing: screens may show it, persistent surfaces show only the
 * plan (docs/privacy.md).
 */
object AccountLabels {
    private const val SEPARATOR = " · "
    private const val FINGERPRINT_CHARS = 16

    /**
     * `planLabel`, else `accountLabel`: collectors that leave `planLabel` empty put the plan there, and upstream
     * readers fall back to it the same way.
     */
    fun plan(provider: ProviderLimit): String? =
        provider.planLabel.nonBlank() ?: provider.accountLabel?.value.nonBlank()

    /** The account's email, else its account name. */
    fun account(provider: ProviderLimit): String? =
        provider.accountEmail?.value.nonBlank() ?: provider.accountName?.value.nonBlank()

    /** Plan and account for a provider heading, such as "Max · user@example.com". */
    fun full(provider: ProviderLimit): String? = join(listOfNotNull(plan(provider), account(provider)))

    /**
     * What tells [provider] apart from the other configured accounts of the same provider in [all], or null when
     * it is the only one: its plan when no other account has the same plan; otherwise its account name when
     * [withAccount] allows one (screens), else the plan anyway (persistent surfaces).
     */
    fun distinguishing(provider: ProviderLimit, all: List<ProviderLimit>, withAccount: Boolean): String? {
        val others = others(provider, all)
        if (others.isEmpty()) return null
        val plan = plan(provider)
        val planIsUnique = plan != null && others.none { plan(it).equals(plan, ignoreCase = true) }
        return when {
            planIsUnique -> plan
            withAccount -> account(provider) ?: plan
            else -> plan
        }
    }

    /** Whether [all] holds another configured account of the same provider. */
    fun hasOtherAccounts(provider: ProviderLimit, all: List<ProviderLimit>): Boolean =
        others(provider, all).isNotEmpty()

    /**
     * A short one-way digest of the account key, so a widget can remember which account it follows without
     * storing the key itself. Null when the hub sends no account key.
     */
    fun fingerprint(provider: ProviderLimit): String? {
        val key = provider.accountKey?.value.nonBlank() ?: return null
        val digest = MessageDigest.getInstance("SHA-256").digest(key.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(FINGERPRINT_CHARS)
    }

    private fun others(provider: ProviderLimit, all: List<ProviderLimit>) =
        all.filter { it !== provider && it.provider == provider.provider && !it.isNotConfigured }

    private fun join(parts: List<String>): String? =
        parts.distinctBy { it.lowercase(Locale.ROOT) }.joinToString(SEPARATOR).ifEmpty { null }
}

/** Trimmed text, or null when blank: hub labels sometimes arrive as empty strings. */
internal fun String?.nonBlank(): String? = this?.trim()?.takeIf { it.isNotEmpty() }
