package tokenmonitor.mobile.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.hub.ConnectionResult
import tokenmonitor.mobile.core.hub.HubAddress
import tokenmonitor.mobile.core.hub.HubResponse.FailureKind

@Composable
fun problemMessage(problem: HubAddress.Problem): String = stringResource(
    when (problem) {
        HubAddress.Problem.Empty -> R.string.address_empty
        HubAddress.Problem.NotAUrl -> R.string.address_not_a_url
        HubAddress.Problem.UnsupportedScheme -> R.string.address_unsupported_scheme
        HubAddress.Problem.CredentialsInUrl -> R.string.address_credentials
        HubAddress.Problem.SecretInUrl -> R.string.address_secret
        HubAddress.Problem.QueryOrFragment -> R.string.address_query
        HubAddress.Problem.CleartextToPublicHost -> R.string.address_cleartext_public
    },
)

@Composable
fun connectionMessage(result: ConnectionResult): String = when (result) {
    is ConnectionResult.Connected -> stringResource(R.string.conn_connected)
    ConnectionResult.SecretMissing -> stringResource(R.string.conn_secret_missing)
    ConnectionResult.SecretRejected -> stringResource(R.string.conn_secret_rejected)
    ConnectionResult.HubHasNoSecret -> stringResource(R.string.conn_hub_has_no_secret)
    ConnectionResult.HubStopping -> stringResource(R.string.conn_hub_stopping)
    ConnectionResult.NotAHub -> stringResource(R.string.conn_not_a_hub)
    is ConnectionResult.Redirected -> stringResource(R.string.conn_redirected, result.code)
    is ConnectionResult.HttpError -> stringResource(R.string.conn_http_error, result.code)
    is ConnectionResult.NetworkFailure -> networkMessage(result.kind)
}

@Composable
private fun networkMessage(kind: FailureKind): String = stringResource(
    when (kind) {
        FailureKind.UnknownHost -> R.string.conn_unknown_host
        FailureKind.Unreachable -> R.string.conn_unreachable
        FailureKind.Timeout -> R.string.conn_timeout
        FailureKind.Tls -> R.string.conn_tls
        FailureKind.CleartextBlocked -> R.string.conn_cleartext_blocked
        FailureKind.TooLarge -> R.string.conn_too_large
        FailureKind.Network -> R.string.conn_network
    },
)
