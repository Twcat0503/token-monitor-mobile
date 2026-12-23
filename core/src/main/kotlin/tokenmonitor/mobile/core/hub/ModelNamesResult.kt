package tokenmonitor.mobile.core.hub

import tokenmonitor.mobile.core.HubProtocol.Endpoint
import tokenmonitor.mobile.core.names.SharedModelNames
import tokenmonitor.mobile.core.parse.HubParser
import tokenmonitor.mobile.core.parse.ParseResult
import java.net.HttpURLConnection.HTTP_NOT_FOUND

sealed interface ModelNamesResult {
    /** [body] is what [names] was read from, for the saved copy. */
    data class Loaded(val names: SharedModelNames, val body: String) : ModelNamesResult {
        override fun toString(): String = "Loaded(revision=${names.revision}, aliases=${names.aliases.size})"
    }

    /** A hub older than shared settings answers `404` (docs/research/hub-api.md, "Model names"). */
    data object Unsupported : ModelNamesResult

    data class Failed(val reason: ConnectionResult) : ModelNamesResult
}

/** One authenticated `GET /api/sync/settings/modelAliases`, with failures mapped as the connection test does. */
fun HubClient.fetchModelNames(): ModelNamesResult = when (val response = get(Endpoint.MODEL_ALIASES)) {
    is HubResponse.Ok -> when (val parsed = HubParser.parseModelNames(response.body)) {
        is ParseResult.Success -> ModelNamesResult.Loaded(parsed.value, response.body)
        is ParseResult.Malformed -> ModelNamesResult.Failed(ConnectionResult.NotAHub)
    }

    is HubResponse.HttpError if response.code == HTTP_NOT_FOUND -> ModelNamesResult.Unsupported

    else -> ModelNamesResult.Failed(failure(response))
}
