package tokenmonitor.mobile.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import tokenmonitor.mobile.R
import tokenmonitor.mobile.ui.common.CriticalMark
import tokenmonitor.mobile.ui.common.GroupRow
import tokenmonitor.mobile.ui.common.MainButton
import tokenmonitor.mobile.ui.common.RowGroup
import tokenmonitor.mobile.ui.common.SectionHeading
import tokenmonitor.mobile.ui.common.Segment
import tokenmonitor.mobile.ui.common.SwitchRow
import tokenmonitor.mobile.ui.common.ValueRow
import tokenmonitor.mobile.ui.theme.Look
import tokenmonitor.mobile.update.UpdateFailure
import tokenmonitor.mobile.update.UpdateState
import tokenmonitor.mobile.update.UpdateSupport
import tokenmonitor.mobile.update.Updater
import java.util.Locale

/** Settings → About → Updates (ADR-0009). Shown only in copies of the app that can update themselves. */
@Composable
internal fun UpdateSection(updater: Updater) {
    val state by updater.state.collectAsStateWithLifecycle()
    val automatic by updater.automatic.collectAsStateWithLifecycle(initialValue = false)
    val block: (@Composable () -> Unit)? = when (val shown = state) {
        is UpdateState.CheckFailed -> ({ Problem(shown.failure, updater.page) })
        is UpdateState.Available -> ({ Offer(shown, updater) })
        is UpdateState.Downloading -> ({ Downloading(shown, updater::cancel) })
        is UpdateState.Installing -> ({ Installing(updater::cancel) })
        else -> null
    }
    Column {
        SectionHeading(stringResource(R.string.update_heading))
        RowGroup(
            listOfNotNull<GroupRow>(
                { index, count ->
                    ValueRow(stringResource(R.string.update_check), checkText(state), index, count, updater::check)
                },
                block?.let { { index, count -> Segment(index, count, content = it) } },
                { index, count ->
                    SwitchRow(
                        stringResource(R.string.update_automatic),
                        stringResource(R.string.update_automatic_body),
                        automatic,
                        { updater.setAutomatic(it) },
                        index,
                        count,
                    )
                },
            ),
        )
    }
}

@Composable
private fun checkText(state: UpdateState): String = when (state) {
    UpdateState.Checking -> stringResource(R.string.update_checking)
    UpdateState.UpToDate -> stringResource(R.string.update_current)
    is UpdateState.NeedsNewerAndroid -> stringResource(R.string.update_needs_android, state.manifest.versionName)
    else -> stringResource(R.string.update_check_body)
}

@Composable
private fun Offer(state: UpdateState.Available, updater: Updater) {
    val context = LocalContext.current
    val manifest = state.manifest
    var allowed by remember { mutableStateOf(UpdateSupport.mayInstall(context)) }
    // The user comes back here from the system page that changes it.
    LifecycleResumeEffect(Unit) {
        allowed = UpdateSupport.mayInstall(context)
        onPauseOrDispose {}
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.update_available, manifest.versionName),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics {
                heading()
                liveRegion = LiveRegionMode.Polite
            },
        )
        manifest.notesIn(LocalConfiguration.current.locales[0].noteTag())?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium)
        }
        Text(
            stringResource(if (allowed) R.string.update_closes else R.string.update_allow_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val wide = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
        if (allowed) {
            val install = stringResource(R.string.update_install, megabytes(manifest.apkBytes))
            MainButton(install, { updater.install(manifest) }, wide)
        } else {
            MainButton(stringResource(R.string.update_allow), { UpdateSupport.openPermission(context) }, wide)
        }
        if (state.failure == null) PageLink(updater.page) else Problem(state.failure, updater.page)
    }
}

@Composable
private fun Downloading(state: UpdateState.Downloading, onCancel: () -> Unit) {
    val total = state.manifest.apkBytes
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            stringResource(R.string.update_downloading, megabytes(state.bytes), megabytes(total)),
            style = MaterialTheme.typography.bodyLarge,
        )
        LinearWavyProgressIndicator(
            progress = { state.bytes.toFloat() / total },
            modifier = Modifier.fillMaxWidth(),
            color = Look.tones.meter.fill,
            trackColor = Look.tones.meter.track,
        )
        Link(stringResource(R.string.action_cancel), onCancel)
    }
}

@Composable
private fun Installing(onCancel: () -> Unit) {
    Column {
        Text(
            stringResource(R.string.update_installing),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        Link(stringResource(R.string.action_cancel), onCancel)
    }
}

@Composable
private fun Problem(failure: UpdateFailure, page: String) {
    Column {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CriticalMark()
            Text(
                stringResource(failure.message()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        PageLink(page)
    }
}

/** The way out when the app cannot update itself. */
@Composable
private fun PageLink(page: String) {
    val context = LocalContext.current
    Link(stringResource(R.string.update_page)) { UpdateSupport.openPage(context, page) }
}

/** A text button whose label, not its padding, lines up with the text above it. */
@Composable
private fun Link(text: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, shapes = ButtonDefaults.shapes(), modifier = Modifier.offset(x = -LinkInset)) {
        Text(text)
    }
}

private val LinkInset = 12.dp

private fun UpdateFailure.message(): Int = when (this) {
    UpdateFailure.NoConnection -> R.string.update_failed_connection
    UpdateFailure.NoRelease -> R.string.update_failed_no_release
    UpdateFailure.Refused -> R.string.update_failed_refused
    UpdateFailure.Unreadable -> R.string.update_failed_unreadable
    UpdateFailure.Damaged -> R.string.update_failed_damaged
    UpdateFailure.NoSpace -> R.string.update_failed_space
    UpdateFailure.OtherKey -> R.string.update_failed_key
    UpdateFailure.Cancelled -> R.string.update_failed_cancelled
    UpdateFailure.Blocked -> R.string.update_failed_blocked
    UpdateFailure.System -> R.string.update_failed_system
}

private fun Locale.noteTag(): String = if (language == "zh") "zh-TW" else "en"

private fun megabytes(bytes: Long): String = "%.1f".format(Locale.ROOT, bytes / MEGABYTE)

private const val MEGABYTE = 1_000_000.0
