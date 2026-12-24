package tokenmonitor.mobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.IconButtonShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import tokenmonitor.mobile.R
import tokenmonitor.mobile.ui.common.BarButton
import tokenmonitor.mobile.update.UpdateState
import tokenmonitor.mobile.update.Updater

/**
 * What updating needs on every screen: the automatic check when the app comes forward, and Android's confirmation
 * page, which opens over the app when Android does not install an update by itself.
 */
@Composable
fun UpdateWatch(updater: Updater?) {
    if (updater == null) return
    val context = LocalContext.current
    val page by updater.confirm.collectAsStateWithLifecycle()
    LifecycleStartEffect(updater) {
        updater.checkIfDue()
        onStopOrDispose {}
    }
    LaunchedEffect(page) {
        page?.let {
            updater.confirmShown()
            context.startActivity(it)
        }
    }
}

/** Opens Settings; a dot says that an update waits there. */
@Composable
fun SettingsButton(updater: Updater?, shapes: IconButtonShapes, onClick: () -> Unit) {
    val update = updater?.state?.collectAsStateWithLifecycle()?.value
    val waiting = update is UpdateState.Available
    val description = stringResource(R.string.update_waiting)
    // Over the button, not in it: the button clips what it holds to its shape.
    Box {
        BarButton(
            R.drawable.ic_settings,
            stringResource(R.string.action_settings),
            onClick,
            Modifier.semantics { if (waiting) stateDescription = description },
            shapes,
        )
        if (waiting) {
            Spacer(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 10.dp, end = 10.dp)
                    .size(10.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape),
            )
        }
    }
}
