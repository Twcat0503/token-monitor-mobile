package tokenmonitor.mobile.core.hub

import tokenmonitor.mobile.core.HubProtocol.Endpoint
import tokenmonitor.mobile.core.model.HubHealth
import tokenmonitor.mobile.core.parse.HubParser
import tokenmonitor.mobile.core.parse.ParseResult

/** Outcome of testing a hub address and secret, one value per distinct message the user should see. */
sealed interface ConnectionResult {
    data class Connected(val health: HubHealth) : ConnectionResult

    /** The hub requires a secret and none was entered. */
    data object SecretMissing : ConnectionResult

    data object SecretRejected : ConnectionResult

    /** A Worker hub that has no secret configured refuses all data requests. */
    data object HubHasNoSecret : ConnectionResult

    data object HubStopping : ConnectionResult

    /** Something answered, but not with a hub health response. */
    data object NotAHub : ConnectionResult

    data class Redirected(val code: Int) : ConnectionResult

    data class HttpError(val code: Int) : ConnectionResult

    data class NetworkFailure(val kind: HubResponse.FailureKind) : ConnectionResult
}

/**
 * Checks reachability and compatibility with the public `/api/health`, then the secret with the smallest
 * authenticated endpoint. Hubs that predate `/api/subscriptions` are checked with `/api/stats` instead.
 */
fun HubClient.checkConnection(): ConnectionResult {
    val response = get(Endpoint.HEALTH, authenticated = false)
    val health = (response as? HubResponse.Ok)?.let { (HubParser.parseHealth(it.body) as? ParseResult.Success)?.value }
    return when {
        response !is HubResponse.Ok -> failure(response)
        health == null || (health.role != null && health.role != Check.HUB_ROLE) -> ConnectionResult.NotAHub
        else -> checkSecret(health)
    }
}

private fun HubClient.checkSecret(health: HubHealth): ConnectionResult {
    val first = get(Endpoint.SUBSCRIPTIONS)
    val probe = if (first is HubResponse.HttpError && first.code == Check.NOT_FOUND) get(Endpoint.STATS) else first
    return if (probe is HubResponse.Ok) ConnectionResult.Connected(health) else failure(probe)
}

internal fun HubClient.failure(response: HubResponse): ConnectionResult = when (response) {
    is HubResponse.Ok -> ConnectionResult.NotAHub
    is HubResponse.Redirect -> ConnectionResult.Redirected(response.code)
    is HubResponse.Failure -> ConnectionResult.NetworkFailure(response.kind)
    is HubResponse.HttpError -> httpFailure(response)
}

private fun HubClient.httpFailure(response: HubResponse.HttpError): ConnectionResult = when {
    response.code == Check.UNAUTHORIZED && hasSecret -> ConnectionResult.SecretRejected
    response.code == Check.UNAUTHORIZED -> ConnectionResult.SecretMissing
    response.errorCode == "secret_required" -> ConnectionResult.HubHasNoSecret
    response.errorCode == "hub_stopping" -> ConnectionResult.HubStopping
    else -> ConnectionResult.HttpError(response.code)
}

private object Check {
    const val HUB_ROLE = "hub"
    const val UNAUTHORIZED = 401
    const val NOT_FOUND = 404
}
