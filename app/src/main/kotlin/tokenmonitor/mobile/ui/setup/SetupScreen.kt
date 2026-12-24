package tokenmonitor.mobile.ui.setup

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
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
import tokenmonitor.mobile.ui.common.CriticalMark
import tokenmonitor.mobile.ui.common.MainButton
import tokenmonitor.mobile.ui.common.SheetMargin
import tokenmonitor.mobile.ui.common.SideButton
import tokenmonitor.mobile.ui.common.TextEdge
import tokenmonitor.mobile.ui.common.connectionMessage
import tokenmonitor.mobile.ui.common.problemMessage
import tokenmonitor.mobile.ui.theme.Look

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
    val focus = LocalFocusManager.current
    val submit = {
        actions.validate()?.let { address ->
            // What the test finds is said under the form, where the keyboard would cover it.
            focus.clearFocus()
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
    Column(
        Modifier.padding(start = TextEdge, end = TextEdge, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            stringResource(R.string.setup_title),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            stringResource(R.string.setup_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
        Modifier.padding(start = SheetMargin, end = SheetMargin, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedTextField(
            value = state.address,
            onValueChange = actions.onAddress,
            label = { Text(stringResource(R.string.setup_address)) },
            placeholder = { Text(stringResource(R.string.setup_address_example)) },
            singleLine = true,
            isError = problem != null,
            enabled = !state.testing,
            shape = MaterialTheme.shapes.large,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Next,
                autoCorrectEnabled = false,
            ),
            supportingText = when {
                problem != null -> ({ Text(problemMessage(problem)) })
                cleartext -> ({ Text(stringResource(R.string.setup_cleartext_note), color = Look.tones.stale) })
                else -> null
            },
            modifier = Modifier.fillMaxWidth(),
        )
        SecretField(state, actions.onSecret, submit)
        MainButton(
            stringResource(if (state.testing) R.string.setup_testing else R.string.setup_connect),
            submit,
            Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            enabled = !state.testing,
        )
        // Under the button, not in it, so nothing the user is looking at changes its width.
        AnimatedVisibility(state.testing, Modifier.align(Alignment.CenterHorizontally)) { TestingIndicator() }
        Outcome(state.outcome)
        actions.onTrySample?.let { trySample ->
            SideButton(
                stringResource(R.string.setup_try_sample),
                trySample,
                Modifier.fillMaxWidth(),
                enabled = !state.testing,
                large = true,
            )
        }
    }
}

@Composable
private fun SecretField(state: SetupState, onSecret: (String) -> Unit, submit: () -> Unit) {
    var visible by rememberSaveable { mutableStateOf(false) }
    val invalid = state.outcome == SetupOutcome.InvalidSecret
    OutlinedTextField(
        value = state.secret,
        onValueChange = onSecret,
        label = { Text(stringResource(R.string.setup_secret)) },
        singleLine = true,
        isError = invalid,
        enabled = !state.testing,
        shape = MaterialTheme.shapes.large,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done,
            autoCorrectEnabled = false,
        ),
        keyboardActions = KeyboardActions(onDone = { submit() }),
        trailingIcon = {
            IconButton(onClick = { visible = !visible }, shapes = IconButtonDefaults.shapes()) {
                Icon(
                    painterResource(if (visible) R.drawable.ic_visibility_off else R.drawable.ic_visibility),
                    stringResource(if (visible) R.string.setup_hide_secret else R.string.setup_show_secret),
                )
            }
        },
        supportingText = {
            Text(
                stringResource(
                    when {
                        invalid -> R.string.setup_secret_invalid
                        state.keepsSavedSecret -> R.string.setup_secret_keep
                        else -> R.string.setup_secret_help
                    },
                ),
            )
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
        is SetupOutcome.InvalidAddress, SetupOutcome.InvalidSecret, null -> null
    } ?: return
    Column(
        Modifier
            .padding(horizontal = 16.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CriticalMark()
            Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
        }
        if (outcome == SetupOutcome.LocalNetworkDenied) {
            SideButton(
                stringResource(R.string.action_open_app_settings),
                { context.startActivity(appSettings(context)) },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TestingIndicator() = LoadingIndicator(Modifier.clearAndSetSemantics {})

private fun needsLocalNetworkRequest(context: Context, address: HubAddress): Boolean =
    address.needsLocalNetworkPermission &&
        Build.VERSION.SDK_INT >= LocalNetwork.API &&
        ContextCompat.checkSelfPermission(context, LocalNetwork.PERMISSION) != PackageManager.PERMISSION_GRANTED

private fun appSettings(context: Context) = Intent(
    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
    Uri.fromParts("package", context.packageName, null),
).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
