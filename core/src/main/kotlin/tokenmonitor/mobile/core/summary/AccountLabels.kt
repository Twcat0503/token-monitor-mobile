package tokenmonitor.mobile.core.summary

import tokenmonitor.mobile.core.model.ProviderLimit
import tokenmonitor.mobile.core.prefs.AccountNote
import tokenmonitor.mobile.core.prefs.ViewPrefs
import java.security.MessageDigest
import java.util.Locale

/**
 * Plan and account names that tell one provider's accounts apart (docs/research/hub-api.md), after the user's
 * own nicknames, plans and note choice ([ViewPrefs]). Blank strings count as absent. The hub's email and account
 * name are identity-bearing: screens may show them, persistent surfaces never do (docs/privacy.md); a nickname
 * the user typed may appear on both.
 */
object AccountLabels {
    private const val SEPARATOR = " · "
    private const val FINGERPRINT_CHARS = 16

    /**
     * The user's plan for the account, else `planLabel`, else `accountLabel`: collectors that leave `planLabel`
     * empty put the plan there, and upstream readers fall back to it the same way.
     */
    fun plan(provider: ProviderLimit, prefs: ViewPrefs = ViewPrefs()): String? = prefs.choice(provider).plan.nonBlank()
        ?: provider.planLabel.nonBlank()
        ?: provider.accountLabel?.value.nonBlank()

    /**
     * Who the account belongs to, as far as [prefs] allow: the user's nickname, else (on screens, when the note
     * shows accounts) the hub's email or account name. Persistent surfaces ([onSurface]) only get the nickname.
     */
    fun account(provider: ProviderLimit, prefs: ViewPrefs = ViewPrefs(), onSurface: Boolean = false): String? {
        if (prefs.note == AccountNote.PlanOnly) return null
        val nickname = prefs.choice(provider).nickname.nonBlank()
        return when {
            nickname != null -> nickname
            onSurface || prefs.note == AccountNote.PlanAndNickname -> null
            else -> hubAccount(provider)
        }
    }

    /** The hub's own name for the account: its email, else its account name. */
    fun hubAccount(provider: ProviderLimit): String? =
        provider.accountEmail?.value.nonBlank() ?: provider.accountName?.value.nonBlank()

    /** Plan and account for a provider heading, such as "Max · user@example.com". */
    fun full(provider: ProviderLimit, prefs: ViewPrefs = ViewPrefs()): String? =
        join(listOfNotNull(plan(provider, prefs), account(provider, prefs)))

    /**
     * What tells [provider] apart from the other visible, configured accounts of the same provider in [all], or
     * null when it is the only one: its plan when no other account has the same plan, otherwise its [account].
     */
    fun distinguishing(
        provider: ProviderLimit,
        all: List<ProviderLimit>,
        prefs: ViewPrefs = ViewPrefs(),
        onSurface: Boolean = false,
    ): String? {
        val others = others(provider, all, prefs)
        if (others.isEmpty()) return null
        val plan = plan(provider, prefs)
        val planIsUnique = plan != null && others.none { plan(it, prefs).equals(plan, ignoreCase = true) }
        return if (planIsUnique) plan else account(provider, prefs, onSurface) ?: plan
    }

    /** Whether [all] holds another visible, configured account of the same provider. */
    fun hasOtherAccounts(provider: ProviderLimit, all: List<ProviderLimit>, prefs: ViewPrefs = ViewPrefs()): Boolean =
        others(provider, all, prefs).isNotEmpty()

    /**
     * A short one-way digest of the account key, so a widget or a setting can name an account without storing
     * the key itself. Null when the hub sends no account key.
     */
    fun fingerprint(provider: ProviderLimit): String? {
        val key = provider.accountKey?.value.nonBlank() ?: return null
        val digest = MessageDigest.getInstance("SHA-256").digest(key.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(FINGERPRINT_CHARS)
    }

    /**
     * The key settings use for one account: the provider id and the account's [fingerprint]. A hub that sends
     * no account key gets one entry per provider. Null without a provider id.
     */
    fun ref(provider: ProviderLimit): String? =
        provider.provider.nonBlank()?.let { id -> fingerprint(provider)?.let { "$id:$it" } ?: id }

    private fun others(provider: ProviderLimit, all: List<ProviderLimit>, prefs: ViewPrefs) = all.filter {
        it !== provider && it.provider == provider.provider && !it.isNotConfigured && !prefs.isHidden(it)
    }

    private fun join(parts: List<String>): String? =
        parts.distinctBy { it.lowercase(Locale.ROOT) }.joinToString(SEPARATOR).ifEmpty { null }
}

/** Trimmed text, or null when blank: hub labels sometimes arrive as empty strings. */
internal fun String?.nonBlank(): String? = this?.trim()?.takeIf { it.isNotEmpty() }
