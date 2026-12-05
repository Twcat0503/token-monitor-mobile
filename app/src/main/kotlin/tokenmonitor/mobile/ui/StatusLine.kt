package tokenmonitor.mobile.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import tokenmonitor.mobile.R
import tokenmonitor.mobile.ui.common.PageMargin
import tokenmonitor.mobile.ui.common.SignalLine
import tokenmonitor.mobile.ui.common.clockText
import tokenmonitor.mobile.ui.common.connectionMessage
import tokenmonitor.mobile.ui.common.durationText
import tokenmonitor.mobile.ui.theme.Station
import java.time.Duration
import java.time.Instant

/**
 * How fresh the figures are. Quiet when all is well or while a saved copy waits for its first refresh; amber
 * when a refresh failed or the hub itself has not received data within its own `staleAfterMs`. A saved copy is
 * not judged against `staleAfterMs`: its age says nothing about the hub until a fresh fetch arrives.
 */
@Composable
fun StatusLine(state: UiState, now: Instant) {
    val snapshot = state.snapshot ?: return
    val updatedAt = snapshot.updatedAt ?: state.fetchedAt
    val hubUpdatedAt = snapshot.updatedAt
    val staleAfterMs = snapshot.staleAfterMs
    val hubStale = hubUpdatedAt != null && staleAfterMs != null &&
        Duration.between(hubUpdatedAt, now).toMillis() > staleAfterMs
    val failure = state.failure
    when {
        state.source == Source.Sample -> Quiet(stringResource(R.string.status_sample))

        failure != null -> {
            val from = state.fetchedAt?.let { " " + stringResource(R.string.status_showing_from, clockText(it, now)) }
            SignalLine(
                stringResource(R.string.status_refresh_failed, connectionMessage(failure)) + from.orEmpty(),
                Station.colors.stale,
            )
        }

        state.fromSaved && state.fetchedAt != null ->
            Quiet(stringResource(R.string.status_saved_from, clockText(state.fetchedAt, now)))

        hubStale -> SignalLine(stringResource(R.string.status_hub_stale), Station.colors.stale)

        updatedAt == null -> Unit

        Duration.between(updatedAt, now).toMinutes() < 1 -> Quiet(stringResource(R.string.status_updated_now))

        else -> Quiet(stringResource(R.string.status_updated, durationText(Duration.between(updatedAt, now))))
    }
}

@Composable
private fun Quiet(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PageMargin, vertical = 14.dp),
    )
}
