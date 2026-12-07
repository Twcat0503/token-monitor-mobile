package tokenmonitor.mobile.core.hub

import tokenmonitor.mobile.core.HubProtocol.Endpoint
import tokenmonitor.mobile.core.model.SubscriptionList
import tokenmonitor.mobile.core.parse.HubParser
import tokenmonitor.mobile.core.parse.ParseResult
import java.net.HttpURLConnection.HTTP_NOT_FOUND

sealed interface SubscriptionsResult {
    data class Loaded(val list: SubscriptionList) : SubscriptionsResult

    /** A hub older than the shared list answers `404` (docs/research/hub-api.md, "`/api/subscriptions`"). */
    data object Unsupported : SubscriptionsResult

    data class Failed(val reason: ConnectionResult) : SubscriptionsResult
}

/** One authenticated `GET /api/subscriptions`, with failures mapped to the same outcomes as the connection test. */
fun HubClient.fetchSubscriptions(): SubscriptionsResult = when (val response = get(Endpoint.SUBSCRIPTIONS)) {
    is HubResponse.Ok -> when (val parsed = HubParser.parseSubscriptions(response.body)) {
        is ParseResult.Success -> SubscriptionsResult.Loaded(parsed.value)
        is ParseResult.Malformed -> SubscriptionsResult.Failed(ConnectionResult.NotAHub)
    }

    is HubResponse.HttpError if response.code == HTTP_NOT_FOUND -> SubscriptionsResult.Unsupported

    else -> SubscriptionsResult.Failed(failure(response))
}
