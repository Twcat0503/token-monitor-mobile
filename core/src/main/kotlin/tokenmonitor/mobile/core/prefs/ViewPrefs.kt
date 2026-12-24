package tokenmonitor.mobile.core.prefs

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import tokenmonitor.mobile.core.model.LimitWindow
import tokenmonitor.mobile.core.model.ProviderLimit
import tokenmonitor.mobile.core.parse.boolean
import tokenmonitor.mobile.core.parse.string
import tokenmonitor.mobile.core.summary.AccountLabels
import tokenmonitor.mobile.core.summary.nonBlank

/** What the note after a provider's name may say about the account (Settings → Accounts). */
enum class AccountNote {
    /** The plan and the account: the user's nickname, else the hub's email or account name. */
    PlanAndAccount,

    /** The plan and the user's nickname; the hub's email and account name never appear. */
    PlanAndNickname,

    /** Only the plan. */
    PlanOnly,
}

/**
 * The user's own name and plan for one account, and whether it is [hidden] everywhere, or only [hiddenWindows] of it
 * ([windowRef]). Kept on the phone only.
 */
data class AccountChoice(
    val nickname: String? = null,
    val plan: String? = null,
    val hidden: Boolean = false,
    val hiddenWindows: Set<String> = emptySet(),
) {
    val isDefault: Boolean
        get() = nickname.nonBlank() == null && plan.nonBlank() == null && !hidden && hiddenWindows.isEmpty()

    fun hides(window: LimitWindow): Boolean = windowRef(window) in hiddenWindows

    companion object {
        /** Names a window among its account's own: its kind and the hub's label. */
        fun windowRef(window: LimitWindow): String = "${window.kind.orEmpty()}/${window.label.orEmpty()}"
    }
}

/**
 * How the user wants accounts and quota shown. [accounts] is keyed by [AccountLabels.ref], so a choice follows
 * an account across snapshots without storing its account key.
 */
data class ViewPrefs(
    val accounts: Map<String, AccountChoice> = emptyMap(),
    val note: AccountNote = AccountNote.PlanAndAccount,
    val criticalPercent: Int = DEFAULT_CRITICAL_PERCENT,
) {
    /** At or below this share left, a window is shown as critical. */
    val criticalShare: Double get() = criticalPercent / PERCENT

    fun choice(provider: ProviderLimit): AccountChoice =
        AccountLabels.ref(provider)?.let(accounts::get) ?: AccountChoice()

    fun isHidden(provider: ProviderLimit): Boolean = choice(provider).hidden

    /** The windows of [provider] the user left on; none when the whole account is hidden. */
    fun shownWindows(provider: ProviderLimit): List<LimitWindow> {
        val choice = choice(provider)
        return if (choice.hidden) emptyList() else provider.windows.orEmpty().filterNot(choice::hides)
    }

    /** [choice] for the account [ref], dropping the entry once it holds nothing but defaults. */
    fun with(ref: String, choice: AccountChoice): ViewPrefs =
        copy(accounts = if (choice.isDefault) accounts - ref else accounts + (ref to choice))

    companion object {
        const val DEFAULT_CRITICAL_PERCENT = 20
        val CRITICAL_PERCENT_OPTIONS = listOf(10, 20, 30)
        private const val PERCENT = 100.0

        fun criticalPercentOrDefault(value: Int?): Int =
            value?.takeIf { it in CRITICAL_PERCENT_OPTIONS } ?: DEFAULT_CRITICAL_PERCENT
    }
}

/** Stores [ViewPrefs.accounts] as one JSON object; unreadable text or entries read as no choice. */
object AccountChoicesCodec {
    private const val NICKNAME = "nickname"
    private const val PLAN = "plan"
    private const val HIDDEN = "hidden"
    private const val HIDDEN_WINDOWS = "hiddenWindows"

    fun encode(accounts: Map<String, AccountChoice>): String = buildJsonObject {
        accounts.filterValues { !it.isDefault }.forEach { (ref, choice) ->
            put(
                ref,
                buildJsonObject {
                    choice.nickname.nonBlank()?.let { put(NICKNAME, it) }
                    choice.plan.nonBlank()?.let { put(PLAN, it) }
                    if (choice.hidden) put(HIDDEN, true)
                    if (choice.hiddenWindows.isNotEmpty()) {
                        put(HIDDEN_WINDOWS, JsonArray(choice.hiddenWindows.sorted().map(::JsonPrimitive)))
                    }
                },
            )
        }
    }.toString()

    fun decode(text: String?): Map<String, AccountChoice> {
        val root = text?.let { runCatching { Json.parseToJsonElement(it) }.getOrNull() } as? JsonObject
            ?: return emptyMap()
        return buildMap {
            root.forEach { (ref, value) ->
                val json = value as? JsonObject ?: return@forEach
                val choice = AccountChoice(
                    nickname = json.string(NICKNAME).nonBlank(),
                    plan = json.string(PLAN).nonBlank(),
                    hidden = json.boolean(HIDDEN) == true,
                    hiddenWindows = (json[HIDDEN_WINDOWS] as? JsonArray).orEmpty()
                        .mapNotNull { (it as? JsonPrimitive)?.takeIf(JsonPrimitive::isString)?.content }
                        .toSet(),
                )
                if (!choice.isDefault) put(ref, choice)
            }
        }
    }
}
