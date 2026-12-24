package tokenmonitor.mobile.ui

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import tokenmonitor.mobile.core.HubProtocol
import tokenmonitor.mobile.core.hub.ConnectionResult
import tokenmonitor.mobile.core.hub.HubAddress
import tokenmonitor.mobile.core.hub.HubClient
import tokenmonitor.mobile.core.hub.checkConnection
import tokenmonitor.mobile.core.log.LogArea
import tokenmonitor.mobile.data.DisplaySettingsStore
import tokenmonitor.mobile.data.HubSettings
import tokenmonitor.mobile.data.HubSettingsStore
import tokenmonitor.mobile.log.AppLog

sealed interface SetupOutcome {
    data class InvalidAddress(val problem: HubAddress.Problem) : SetupOutcome

    /** The secret has characters that cannot be sent, so no hub could accept it. */
    data object InvalidSecret : SetupOutcome

    data class Failed(val reason: ConnectionResult) : SetupOutcome

    data object LocalNetworkDenied : SetupOutcome
}

/** The connection form. The secret is held here, in memory only, never in saved instance state. */
data class SetupState(
    val address: String = "",
    val secret: String = "",
    val keepsSavedSecret: Boolean = false,
    val testing: Boolean = false,
    val outcome: SetupOutcome? = null,
    val saved: Boolean = false,
) {
    override fun toString(): String = "SetupState(testing=$testing, outcome=$outcome, saved=$saved)"
}

/**
 * Tests an address and secret and saves them only once the hub accepts them. The form lives from [open] to [leave],
 * with the page that shows it: a test still under way then is dropped, so it cannot change the hub afterwards.
 */
class SetupFlow internal constructor(
    private val scope: CoroutineScope,
    private val hubStore: HubSettingsStore,
    private val displayStore: DisplaySettingsStore,
    private val http: OkHttpClient,
    private val savedHub: () -> HubSettings?,
) {
    private val mutableState = MutableStateFlow(SetupState())
    val state: StateFlow<SetupState> = mutableState.asStateFlow()

    private var shown = false
    private var test: Job? = null

    /**
     * The page is shown, as also after a rotation, which keeps what was typed. The saved secret is never shown again,
     * only kept when the field stays empty.
     */
    fun open() {
        if (shown) return
        shown = true
        val hub = savedHub()
        mutableState.value = SetupState(
            address = hub?.address?.baseUrl.orEmpty(),
            keepsSavedSecret = hub?.secret != null,
        )
    }

    /** The page is gone. Its address stays until the next [open], so that the page does not empty while it leaves. */
    fun leave() {
        shown = false
        test?.cancel()
        mutableState.update { it.copy(secret = "", testing = false, outcome = null) }
    }

    fun onAddressChange(value: String) = mutableState.update { it.copy(address = value, outcome = null) }

    fun onSecretChange(value: String) = mutableState.update { it.copy(secret = value, outcome = null) }

    /** Returns the address to test, or null after recording why it or the secret cannot be used. */
    fun validate(): HubAddress? {
        val form = mutableState.value
        val parsed = HubAddress.parse(form.address)
        val problem = when {
            parsed is HubAddress.Result.Invalid -> SetupOutcome.InvalidAddress(parsed.problem)
            !HubProtocol.canSend(form.secret.trim()) -> SetupOutcome.InvalidSecret
            else -> null
        }
        if (problem != null) mutableState.update { it.copy(outcome = problem) }
        return (parsed as? HubAddress.Result.Valid)?.address?.takeIf { problem == null }
    }

    fun testAndSave(address: HubAddress, localNetworkAllowed: Boolean) {
        if (!localNetworkAllowed) {
            mutableState.update { it.copy(outcome = SetupOutcome.LocalNetworkDenied) }
            return
        }
        val form = mutableState.value
        val secret = form.secret.trim().ifEmpty { savedHub()?.secret.takeIf { form.keepsSavedSecret } }
        mutableState.update { it.copy(testing = true, outcome = null) }
        test?.cancel()
        test = scope.launch {
            val result = withContext(Dispatchers.IO) { HubClient(address, secret, http = http).checkConnection() }
            AppLog.i(LogArea.Hub, "connection test result=${result.logName()}")
            if (result is ConnectionResult.Connected) {
                // The welcome page goes as soon as there is a hub, which must not stop the rest of this.
                withContext(NonCancellable) {
                    hubStore.save(address, secret)
                    displayStore.setSampleMode(false)
                    mutableState.value = SetupState(saved = true)
                }
            } else {
                mutableState.update { it.copy(testing = false, outcome = SetupOutcome.Failed(result)) }
            }
        }
    }

    fun finish() {
        mutableState.value = SetupState()
    }
}

/** A log-safe name: never the payload, which may carry hub details. Spelled out, since R8 shortens class names. */
internal fun ConnectionResult.logName(): String = when (this) {
    is ConnectionResult.Connected -> "Connected"
    ConnectionResult.SecretMissing -> "SecretMissing"
    ConnectionResult.SecretRejected -> "SecretRejected"
    ConnectionResult.HubHasNoSecret -> "HubHasNoSecret"
    ConnectionResult.HubStopping -> "HubStopping"
    ConnectionResult.NotAHub -> "NotAHub"
    is ConnectionResult.NetworkFailure -> "NetworkFailure.${kind.name}"
    is ConnectionResult.HttpError -> "HttpError.$code"
    is ConnectionResult.Redirected -> "Redirected.$code"
}
