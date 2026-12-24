package tokenmonitor.mobile.ui.devices

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.format.TokenUnits
import tokenmonitor.mobile.core.model.DeviceSummary
import tokenmonitor.mobile.core.model.StatsSnapshot
import tokenmonitor.mobile.core.summary.QuotaSummary
import tokenmonitor.mobile.ui.common.EmptyState
import tokenmonitor.mobile.ui.common.SectionHeading
import tokenmonitor.mobile.ui.common.Segment
import tokenmonitor.mobile.ui.common.durationText
import tokenmonitor.mobile.ui.common.spokenAs
import tokenmonitor.mobile.ui.common.tokensText
import tokenmonitor.mobile.ui.common.unknownSpoken
import tokenmonitor.mobile.ui.theme.Look
import java.time.Duration
import java.time.Instant

private object DeviceSign {
    val SIZE = 40.dp
    val ICON = 22.dp
}

/** Devices that stopped reporting come first; the rest keep the hub's order. */
@Composable
fun DevicesScreen(
    snapshot: StatsSnapshot,
    now: Instant,
    status: @Composable () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    units: TokenUnits = TokenUnits.Western,
) {
    val health = QuotaSummary.devices(snapshot)
    val devices = snapshot.devices.orEmpty().sortedByDescending { it.stale == true }
    LazyColumn(modifier = modifier, contentPadding = contentPadding) {
        item(key = "status") { status() }
        if (devices.isEmpty()) {
            item(key = "empty") {
                EmptyState(stringResource(R.string.devices_empty_title), stringResource(R.string.devices_empty_body))
            }
        } else {
            item(key = "summary") {
                SectionHeading(stringResource(R.string.devices_summary, health.total - health.stale.size, health.total))
            }
            devices.forEachIndexed { index, device ->
                item(key = "device-$index") {
                    val lastSeen = QuotaSummary.lastSeen(device, snapshot)
                    Segment(index, devices.size) { DeviceRow(device, lastSeen, now, units) }
                }
            }
            item(key = "end") { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun DeviceRow(device: DeviceSummary, lastSeen: Instant?, now: Instant, units: TokenUnits) {
    val stale = device.stale == true
    val tones = Look.tones
    Row(
        Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(DeviceSign.SIZE)
                .background(if (stale) tones.staleContainer else tones.sheet, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(if (stale) R.drawable.ic_critical else R.drawable.ic_computer),
                null,
                Modifier.size(DeviceSign.ICON),
                tint = if (stale) tones.onStaleContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                device.label?.value ?: stringResource(R.string.device_unnamed),
                style = MaterialTheme.typography.bodyLarge,
            )
            device.osName?.let {
                Text(
                    listOfNotNull(it, device.osVersion).joinToString(" "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                reportText(stale, lastSeen?.let { Duration.between(it, now) }),
                style = MaterialTheme.typography.bodySmall,
                color = if (stale) tones.stale else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            val tokens = tokensText(device.periods?.today?.totalTokens, units)
            Text(
                tokens,
                style = Look.figures.inline,
                textAlign = TextAlign.End,
                modifier = Modifier.spokenAs(unknownSpoken(tokens)),
            )
            Text(
                stringResource(R.string.devices_today),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun reportText(stale: Boolean, age: Duration?): String = when {
    stale && age != null -> stringResource(R.string.devices_stopped, durationText(age))
    stale -> stringResource(R.string.devices_stopped_unknown)
    age == null -> stringResource(R.string.devices_age_unknown)
    age.toMinutes() < 1 -> stringResource(R.string.devices_last_report_now)
    else -> stringResource(R.string.devices_last_report, durationText(age))
}
