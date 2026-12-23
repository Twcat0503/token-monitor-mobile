package tokenmonitor.mobile.ui.setup

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.hub.HubAddress
import tokenmonitor.mobile.ui.SetupOutcome
import tokenmonitor.mobile.ui.SetupState
import tokenmonitor.mobile.ui.common.PageMargin
import tokenmonitor.mobile.ui.common.PageMaxWidth
import tokenmonitor.mobile.ui.common.connectionMessage
import tokenmonitor.mobile.ui.common.problemMessage
import tokenmonitor.mobile.ui.theme.FieldShape
import tokenmonitor.mobile.ui.theme.Station

/** Android 17 (API 37) makes local network access a runtime permission for apps targeting it. */
private object LocalNetwork {
    const val API = 37
    const val PERMISSION = "android.permission.ACCESS_LOCAL_NETWORK"
}

class SetupActions(
    val onAddress: (String) -> Unit,
    val onSecret: (String) -> Unit,
    val validate: () -> HubAddress?,
    val test: (HubAddress, Boolean) -> Unit,
    val onTrySample: (() -> Unit)?,
)

@Composable
fun SetupScreen(
    state: SetupState,
    actions: SetupActions,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var pending by remember { mutableStateOf<HubAddress?>(null) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        pending?.let { actions.test(it, granted) }
        pending = null
    }
    val submit = {
        actions.validate()?.let { address ->
            if (needsLocalNetworkRequest(context, address)) {
                pending = address
                permission.launch(LocalNetwork.PERMISSION)
            } else {
                actions.test(address, true)
            }
        }
        Unit
    }
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .imePadding(),
    ) {
        Intro()
        Form(state, actions, submit)
    }
}

@Composable
private fun Intro() {
    val colors = Station.colors
    Column(
        Modifier
            .fillMaxWidth()
            .background(colors.shell)
            .padding(start = PageMargin, end = PageMargin, top = 4.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            stringResource(R.string.setup_title),
            style = MaterialTheme.typography.headlineMedium,
            color = colors.onShell,
            modifier = Modifier
                .widthIn(max = PageMaxWidth)
                .semantics { heading() },
        )
        Text(
            stringResource(R.string.setup_body),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onShellMuted,
            modifier = Modifier.widthIn(max = PageMaxWidth),
        )
    }
}

@Composable
private fun Form(state: SetupState, actions: SetupActions, submit: () -> Unit) {
    val problem = (state.outcome as? SetupOutcome.InvalidAddress)?.problem
    val cleartext = remember(state.address) {
        (HubAddress.parse(state.address) as? HubAddress.Result.Valid)?.address?.isCleartext == true
    }
    Column(
        Modifier
            .widthIn(max = PageMaxWidth)
            .padding(horizontal = PageMargin, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        OutlinedTextField(
            value = state.address,
            onValueChange = actions.onAddress,
            label = { Text(stringResource(R.string.setup_address)) },
            placeholder = { Text(stringResource(R.string.setup_address_example)) },
            singleLine = true,
            isError = problem != null,
            enabled = !state.testing,
            shape = FieldShape,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Next,
                autoCorrectEnabled = false,
            ),
            supportingText = when {
                problem != null -> ({ Text(problemMessage(problem)) })
                cleartext -> ({ Text(stringResource(R.string.setup_cleartext_note), color = Station.colors.stale) })
                else -> null
            },
            modifier = Modifier.fillMaxWidth(),
        )
        SecretField(state, actions.onSecret, submit)
        Button(
            onClick = submit,
            enabled = !state.testing,
            shape = FieldShape,
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (state.testing) {
                CircularProgressIndicator(
                    Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
                Spacer(Modifier.size(12.dp))
            }
            Text(stringResource(if (state.testing) R.string.setup_testing else R.string.setup_connect))
        }
        Outcome(state.outcome)
        actions.onTrySample?.let { trySample ->
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = trySample, enabled = !state.testing, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.setup_try_sample))
            }
        }
    }
}

@Composable
private fun SecretField(state: SetupState, onSecret: (String) -> Unit, submit: () -> Unit) {
    var visible by rememberSaveable { mutableStateOf(false) }
    OutlinedTextField(
        value = state.secret,
        onValueChange = onSecret,
        label = { Text(stringResource(R.string.setup_secret)) },
        singleLine = true,
        enabled = !state.testing,
        shape = FieldShape,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done,
            autoCorrectEnabled = false,
        ),
        keyboardActions = KeyboardActions(onDone = { submit() }),
        trailingIcon = {
            IconButton(onClick = { visible = !visible }) {
                Icon(
                    painterResource(if (visible) R.drawable.ic_visibility_off else R.drawable.ic_visibility),
                    stringResource(if (visible) R.string.setup_hide_secret else R.string.setup_show_secret),
                )
            }
        },
        supportingText = {
            Text(stringResource(if (state.keepsSavedSecret) R.string.setup_secret_keep else R.string.setup_secret_help))
        },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun Outcome(outcome: SetupOutcome?) {
    val context = LocalContext.current
    val message = when (outcome) {
        is SetupOutcome.Failed -> connectionMessage(outcome.reason)
        SetupOutcome.LocalNetworkDenied -> stringResource(R.string.conn_local_network_denied)
        is SetupOutcome.InvalidAddress, null -> null
    } ?: return
    Column(
        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Spacer(
                Modifier
                    .padding(top = 6.dp)
                    .size(8.dp)
                    .background(Station.colors.critical),
            )
            Text(message, style = MaterialTheme.typography.bodyMedium, color = Station.colors.critical)
        }
        if (outcome == SetupOutcome.LocalNetworkDenied) {
            TextButton(
                onClick = { context.startActivity(appSettings(context)) },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.action_open_app_settings)) }
        }
    }
}

private fun needsLocalNetworkRequest(context: Context, address: HubAddress): Boolean =
    address.needsLocalNetworkPermission &&
        Build.VERSION.SDK_INT >= LocalNetwork.API &&
        ContextCompat.checkSelfPermission(context, LocalNetwork.PERMISSION) != PackageManager.PERMISSION_GRANTED

private fun appSettings(context: Context) = Intent(
    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
    Uri.fromParts("package", context.packageName, null),
).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
