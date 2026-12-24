package tokenmonitor.mobile.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import tokenmonitor.mobile.R
import tokenmonitor.mobile.log.Diagnostics
import tokenmonitor.mobile.ui.common.MainButton
import tokenmonitor.mobile.ui.common.Panel
import tokenmonitor.mobile.ui.common.QuietLine
import tokenmonitor.mobile.ui.common.SheetMargin
import tokenmonitor.mobile.ui.common.SideButton

/** Settings → Diagnostics: the whole report as it would be shared, so the user can read it first. */
@Composable
fun DiagnosticsScreen(contentPadding: PaddingValues, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val report by produceState<String?>(null, context) { value = Diagnostics(context).report() }
    var copied by remember { mutableStateOf(false) }
    val text = report
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding),
    ) {
        QuietLine(stringResource(R.string.diagnostics_intro))
        Row(
            Modifier.padding(start = SheetMargin, end = SheetMargin, top = 4.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MainButton(
                stringResource(R.string.action_share),
                { text?.let { share(context, it) } },
                Modifier.weight(1f),
                enabled = text != null,
            )
            SideButton(
                stringResource(if (copied) R.string.action_copied else R.string.action_copy),
                {
                    text?.let { copy(context, it) }
                    copied = true
                },
                Modifier.weight(1f),
                enabled = text != null,
                large = true,
            )
        }
        if (text != null) {
            Panel { SelectionContainer { Text(text, style = MaterialTheme.typography.bodySmall) } }
        }
        Spacer(Modifier.height(24.dp))
    }
}

private fun share(context: Context, text: String) {
    val send = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.diagnostics_subject))
        .putExtra(Intent.EXTRA_TEXT, text)
    context.startActivity(Intent.createChooser(send, null))
}

private fun copy(context: Context, text: String) {
    val label = context.getString(R.string.diagnostics_subject)
    context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(label, text))
}
