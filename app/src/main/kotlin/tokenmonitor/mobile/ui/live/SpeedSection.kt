package tokenmonitor.mobile.ui.live

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.live.RateReading
import tokenmonitor.mobile.core.live.SpeedPrefs
import tokenmonitor.mobile.core.live.SpeedSource
import tokenmonitor.mobile.core.live.SpeedStay
import tokenmonitor.mobile.core.live.TokenRate
import tokenmonitor.mobile.core.live.ref
import tokenmonitor.mobile.core.model.DeviceSummary
import tokenmonitor.mobile.data.DisplaySettings
import tokenmonitor.mobile.ui.common.ChoiceSheet
import tokenmonitor.mobile.ui.common.GroupRow
import tokenmonitor.mobile.ui.common.RowGroup
import tokenmonitor.mobile.ui.common.SectionHeading
import tokenmonitor.mobile.ui.common.Segment
import tokenmonitor.mobile.ui.common.SwitchRow
import tokenmonitor.mobile.ui.common.UNKNOWN
import tokenmonitor.mobile.ui.common.ValueRow
import tokenmonitor.mobile.ui.common.liveText
import tokenmonitor.mobile.ui.common.windowLengthText
import tokenmonitor.mobile.ui.theme.Look

/** The computers behind the speed on show, the fastest first, each with its models. */
@Composable
internal fun SpeedSources(reading: RateReading, display: DisplaySettings) {
    val figure = display.liveFigure.asSpeed
    val sources = reading.sourcesBy(figure)
    SectionHeading(stringResource(R.string.live_sources))
    Column(Modifier.fillMaxWidth()) {
        sources.forEachIndexed { index, source ->
            Segment(index, sources.size) {
                Column(
                    Modifier.semantics(mergeDescendants = true) {},
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val name = source.name?.value ?: stringResource(R.string.device_unnamed)
                    RateLine(name, source.rate, display, MaterialTheme.typography.bodyLarge)
                    source.modelsBy(figure).forEach { (model, rate) ->
                        val muted = MaterialTheme.colorScheme.onSurfaceVariant
                        RateLine(model, rate, display, MaterialTheme.typography.bodyMedium, muted)
                    }
                }
            }
        }
    }
}

@Composable
private fun RateLine(
    name: String,
    rate: TokenRate,
    display: DisplaySettings,
    style: TextStyle,
    color: Color = Color.Unspecified,
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            name,
            style = style,
            color = color,
            modifier = Modifier
                .weight(1f)
                .alignByBaseline(),
        )
        Text(
            rate.liveText(LocalResources.current, display, display.liveFigure.asSpeed) ?: UNKNOWN,
            style = Look.figures.inline,
            color = color,
            modifier = Modifier.alignByBaseline(),
        )
    }
}

private enum class SpeedDialog { None, Source, AfterWork, InPauses }

/**
 * How the token speed is shown. [speedOnly]: the notification shows nothing else, so it has room for names; beside a
 * window only the choice of computers and the time it stays apply.
 */
@Composable
internal fun SpeedSection(
    prefs: SpeedPrefs,
    devices: List<DeviceSummary>,
    speedOnly: Boolean,
    onChange: (SpeedPrefs) -> Unit,
) {
    var dialog by rememberSaveable { mutableStateOf(SpeedDialog.None) }
    val inPauses = if (speedOnly) prefs.pauseStay else prefs.inPauses
    val source: GroupRow = { index, count ->
        val title = stringResource(R.string.live_counted)
        ValueRow(title, sourceText(prefs.source, devices), index, count) { dialog = SpeedDialog.Source }
    }
    val pauses: GroupRow = { index, count ->
        ValueRow(stringResource(R.string.live_in_pauses), stayBody(inPauses), index, count) {
            dialog = SpeedDialog.InPauses
        }
    }
    val after: GroupRow = { index, count ->
        ValueRow(stringResource(R.string.live_after_work), stayBody(prefs.afterWork), index, count) {
            dialog = SpeedDialog.AfterWork
        }
    }
    SectionHeading(stringResource(R.string.live_speed_display))
    RowGroup(if (speedOnly) nameRows(prefs, onChange) + source + pauses + after else listOf(source, pauses))
    val close = { dialog = SpeedDialog.None }
    when (dialog) {
        SpeedDialog.None -> Unit

        SpeedDialog.Source -> SourceSheet(prefs.source, devices, { onChange(prefs.copy(source = it)) }, close)

        SpeedDialog.AfterWork -> {
            val options = SpeedStay.entries
            StaySheet(R.string.live_after_work, R.string.live_after_work_body, options, prefs.afterWork, close) {
                onChange(prefs.copy(afterWork = it))
            }
        }

        SpeedDialog.InPauses -> {
            // A speed that goes during a pause must not come back when the work ends.
            val options = SpeedStay.entries.filter { !speedOnly || it >= prefs.afterWork }
            StaySheet(R.string.live_in_pauses, R.string.live_in_pauses_body, options, inPauses, close) {
                onChange(prefs.copy(inPauses = it))
            }
        }
    }
}

private fun nameRows(prefs: SpeedPrefs, onChange: (SpeedPrefs) -> Unit): List<GroupRow> = listOf(
    switch(R.string.live_models, R.string.live_models_body, prefs.models) { onChange(prefs.copy(models = it)) },
    switch(R.string.live_computers, R.string.live_computers_body, prefs.computers) {
        onChange(prefs.copy(computers = it))
    },
    switch(R.string.live_both, R.string.live_both_body, prefs.bothSpeeds) { onChange(prefs.copy(bothSpeeds = it)) },
)

private fun switch(
    @StringRes title: Int,
    @StringRes body: Int,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
): GroupRow = { index, count ->
    SwitchRow(stringResource(title), stringResource(body), checked, onChange, index, count)
}

@Composable
private fun SourceSheet(
    current: SpeedSource,
    devices: List<DeviceSummary>,
    onSelect: (SpeedSource) -> Unit,
    onDismiss: () -> Unit,
) {
    val listed = listOf(SpeedSource.All, SpeedSource.Fastest) + devices.map { SpeedSource.One(it.ref) }.distinct()
    ChoiceSheet(
        title = stringResource(R.string.live_counted),
        // A chosen computer that left the hub stays in the list, so that the choice in effect is always there.
        options = if (current in listed) listed else listed + current,
        current = current,
        label = { sourceText(it, devices) },
        caption = {
            when (it) {
                SpeedSource.All -> stringResource(R.string.live_counted_all_body)
                SpeedSource.Fastest -> stringResource(R.string.live_counted_fastest_body)
                is SpeedSource.One -> null
            }
        },
        onSelect = onSelect,
        onDismiss = onDismiss,
    )
}

@Composable
private fun sourceText(source: SpeedSource, devices: List<DeviceSummary>): String = when (source) {
    SpeedSource.All -> stringResource(R.string.live_counted_all)

    SpeedSource.Fastest -> stringResource(R.string.live_counted_fastest)

    is SpeedSource.One -> {
        val device = devices.firstOrNull { it.ref == source.ref }
        if (device == null) {
            stringResource(R.string.live_counted_gone)
        } else {
            device.label?.value ?: stringResource(R.string.device_unnamed)
        }
    }
}

@Composable
private fun StaySheet(
    @StringRes title: Int,
    @StringRes header: Int,
    options: List<SpeedStay>,
    current: SpeedStay,
    onDismiss: () -> Unit,
    onSelect: (SpeedStay) -> Unit,
) = ChoiceSheet(
    title = stringResource(title),
    options = options,
    current = current,
    label = { stayText(it) },
    header = stringResource(header),
    onSelect = onSelect,
    onDismiss = onDismiss,
)

@Composable
private fun stayBody(stay: SpeedStay): String = stringResource(R.string.live_stay, stayText(stay))

@Composable
private fun stayText(stay: SpeedStay): String {
    val minutes = stay.duration.toMinutes()
    val seconds = stay.duration.seconds.toInt()
    return if (minutes > 0) {
        windowLengthText(minutes)
    } else {
        pluralStringResource(
            R.plurals.live_seconds,
            seconds,
            seconds,
        )
    }
}
