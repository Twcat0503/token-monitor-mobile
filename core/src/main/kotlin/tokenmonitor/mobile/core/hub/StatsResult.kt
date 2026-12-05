package tokenmonitor.mobile.core.hub

import tokenmonitor.mobile.core.HubProtocol.Endpoint
import tokenmonitor.mobile.core.model.StatsSnapshot
import tokenmonitor.mobile.core.parse.HubParser
import tokenmonitor.mobile.core.parse.ParseResult

sealed interface StatsResult {
    data class Loaded(val snapshot: StatsSnapshot) : StatsResult

    data class Failed(val reason: ConnectionResult) : StatsResult
}

/** One authenticated `GET /api/stats`, with failures mapped to the same outcomes as the connection test. */
fun HubClient.fetchStats(): StatsResult = when (val response = get(Endpoint.STATS)) {
    is HubResponse.Ok -> when (val parsed = HubParser.parseStats(response.body)) {
        is ParseResult.Success -> StatsResult.Loaded(parsed.value)
        is ParseResult.Malformed -> StatsResult.Failed(ConnectionResult.NotAHub)
    }

    else -> StatsResult.Failed(failure(response))
}
