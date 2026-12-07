package tokenmonitor.mobile.core.hub

import tokenmonitor.mobile.core.HubProtocol.Endpoint
import tokenmonitor.mobile.core.model.History
import tokenmonitor.mobile.core.parse.HubParser
import tokenmonitor.mobile.core.parse.ParseResult
import java.net.HttpURLConnection.HTTP_NOT_FOUND

sealed interface HistoryResult {
    data class Loaded(val history: History) : HistoryResult

    /** A hub older than History answers `404` (docs/research/hub-api.md, "`/api/history`"). */
    data object Unsupported : HistoryResult

    data class Failed(val reason: ConnectionResult) : HistoryResult
}

/** One authenticated `GET /api/history`, with failures mapped to the same outcomes as the connection test. */
fun HubClient.fetchHistory(): HistoryResult = when (val response = get(Endpoint.HISTORY)) {
    is HubResponse.Ok -> when (val parsed = HubParser.parseHistory(response.body)) {
        is ParseResult.Success -> HistoryResult.Loaded(parsed.value)
        is ParseResult.Malformed -> HistoryResult.Failed(ConnectionResult.NotAHub)
    }

    is HubResponse.HttpError if response.code == HTTP_NOT_FOUND -> HistoryResult.Unsupported

    else -> HistoryResult.Failed(failure(response))
}
