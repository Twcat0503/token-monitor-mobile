package tokenmonitor.mobile.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.model.ProviderLimit
import tokenmonitor.mobile.core.model.StatsSnapshot
import tokenmonitor.mobile.core.prefs.AccountChoice
import tokenmonitor.mobile.core.prefs.AccountNote
import tokenmonitor.mobile.core.prefs.ViewPrefs
import tokenmonitor.mobile.core.summary.AccountLabels
import tokenmonitor.mobile.ui.common.Hairline
import tokenmonitor.mobile.ui.common.PageMargin
import tokenmonitor.mobile.ui.common.SectionHeading
import tokenmonitor.mobile.ui.common.providerName
import tokenmonitor.mobile.ui.common.withAccountTag
import tokenmonitor.mobile.ui.theme.FieldShape

/** Settings rows for accounts: the per-account screen, the account note and the critical threshold. */
@Composable
internal fun AccountsSection(prefs: ViewPrefs, onAccounts: () -> Unit, onNote: () -> Unit, onCritical: () -> Unit) {
    Column {
        SectionHeading(stringResource(R.string.settings_accounts))
        ValueRow(
            stringResource(R.string.settings_accounts_edit),
            stringResource(R.string.settings_accounts_edit_body),
            onAccounts,
        )
        Hairline(Modifier.padding(horizontal = PageMargin))
        ValueRow(stringResource(R.string.settings_note), noteText(prefs.note), onNote)
        Hairline(Modifier.padding(horizontal = PageMargin))
        ValueRow(stringResource(R.string.settings_critical), criticalText(prefs.criticalPercent), onCritical)
        Hairline(Modifier.padding(horizontal = PageMargin))
    }
}

@Composable
internal fun NoteDialog(current: AccountNote, onSelect: (AccountNote) -> Unit, onDismiss: () -> Unit) {
    ChoiceDialog(
        title = stringResource(R.string.settings_note),
        options = AccountNote.entries,
        current = current,
        label = { noteText(it) },
        caption = {
            when (it) {
                AccountNote.PlanAndAccount -> stringResource(R.string.settings_note_account_body)
                AccountNote.PlanAndNickname -> stringResource(R.string.settings_note_nickname_body)
                AccountNote.PlanOnly -> null
            }
        },
        onSelect = onSelect,
        onDismiss = onDismiss,
    )
}

@Composable
internal fun CriticalDialog(current: Int, onSelect: (Int) -> Unit, onDismiss: () -> Unit) {
    ChoiceDialog(
        title = stringResource(R.string.settings_critical),
        options = ViewPrefs.CRITICAL_PERCENT_OPTIONS,
        current = current,
        label = { criticalText(it) },
        header = stringResource(R.string.settings_critical_body),
        onSelect = onSelect,
        onDismiss = onDismiss,
    )
}

@Composable
private fun noteText(note: AccountNote): String = stringResource(
    when (note) {
        AccountNote.PlanAndAccount -> R.string.settings_note_account
        AccountNote.PlanAndNickname -> R.string.settings_note_nickname
        AccountNote.PlanOnly -> R.string.settings_note_plan
    },
)

@Composable
private fun criticalText(percent: Int): String = stringResource(R.string.settings_critical_value, percent)

/**
 * Every configured account the hub reports, with its effective note, what the hub itself sends and a switch to
 * show or hide it. A tap edits the nickname and plan, which stay on the phone.
 */
@Composable
fun AccountsScreen(
    snapshot: StatsSnapshot?,
    prefs: ViewPrefs,
    onChoice: (String, AccountChoice) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val accounts = snapshot?.limits?.providers.orEmpty()
        .filter { !it.isNotConfigured }
        .mapNotNull { provider -> AccountLabels.ref(provider)?.let { it to provider } }
        .distinctBy { it.first }
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    LazyColumn(modifier = modifier, contentPadding = contentPadding) {
        item(key = "intro") {
            Text(
                stringResource(if (accounts.isEmpty()) R.string.accounts_none else R.string.accounts_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = PageMargin, vertical = 16.dp),
            )
            Hairline(Modifier.padding(horizontal = PageMargin))
        }
        items(accounts, key = { it.first }) { (ref, provider) ->
            val choice = prefs.choice(provider)
            AccountRow(
                provider = provider,
                prefs = prefs,
                onEdit = { editing = ref },
                onVisible = { visible -> onChoice(ref, choice.copy(hidden = !visible)) },
            )
            Hairline(Modifier.padding(horizontal = PageMargin))
        }
    }
    val edited = accounts.firstOrNull { it.first == editing }
    if (edited != null) {
        val (ref, provider) = edited
        AccountDialog(
            provider = provider,
            choice = prefs.choice(provider),
            onSave = { onChoice(ref, it) },
            onDismiss = { editing = null },
        )
    }
}

@Composable
private fun AccountRow(provider: ProviderLimit, prefs: ViewPrefs, onEdit: () -> Unit, onVisible: (Boolean) -> Unit) {
    val name = providerName(provider.provider)
    val hidden = prefs.isHidden(provider)
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val shown = AccountLabels.full(provider, prefs)
    val fromHub = hubNote(provider)
    val showLabel = stringResource(
        R.string.accounts_show,
        listOfNotNull(name, shown).joinToString(" "),
    )
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(onClick = onEdit)
            .padding(start = PageMargin, end = PageMargin, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                withAccountTag(name, shown, muted),
                style = MaterialTheme.typography.bodyLarge,
                color = if (hidden) muted else MaterialTheme.colorScheme.onSurface,
            )
            if (fromHub != shown) {
                Text(
                    fromHub?.let { stringResource(R.string.accounts_from_hub, it) }
                        ?: stringResource(R.string.accounts_from_hub_none),
                    style = MaterialTheme.typography.bodySmall,
                    color = muted,
                )
            }
            if (hidden) {
                Text(
                    stringResource(R.string.accounts_hidden),
                    style = MaterialTheme.typography.bodySmall,
                    color = muted,
                )
            }
        }
        Switch(
            checked = !hidden,
            onCheckedChange = onVisible,
            modifier = Modifier.semantics { contentDescription = showLabel },
        )
    }
}

/** What the hub itself says about the account, before the user's own names: plan and email or account name. */
private fun hubNote(provider: ProviderLimit): String? = listOfNotNull(
    AccountLabels.plan(provider),
    AccountLabels.hubAccount(provider),
).distinct().joinToString(" · ").ifEmpty { null }

@Composable
private fun AccountDialog(
    provider: ProviderLimit,
    choice: AccountChoice,
    onSave: (AccountChoice) -> Unit,
    onDismiss: () -> Unit,
) {
    var nickname by rememberSaveable { mutableStateOf(choice.nickname.orEmpty()) }
    var plan by rememberSaveable { mutableStateOf(choice.plan.orEmpty()) }
    val hubPlan = AccountLabels.plan(provider)
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = FieldShape,
        title = { Text(providerName(provider.provider)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                hubNote(provider)?.let {
                    Text(
                        stringResource(R.string.accounts_from_hub, it),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                AccountField(
                    nickname,
                    { nickname = it },
                    R.string.account_nickname,
                    stringResource(R.string.account_nickname_hint),
                    ImeAction.Next,
                )
                AccountField(
                    plan,
                    { plan = it },
                    R.string.account_plan,
                    if (hubPlan != null) {
                        stringResource(R.string.account_plan_hint, hubPlan)
                    } else {
                        stringResource(R.string.account_plan_hint_none)
                    },
                    ImeAction.Done,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(choice.copy(nickname = nickname.trim().ifEmpty { null }, plan = plan.trim().ifEmpty { null }))
                onDismiss()
            }) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = {
            Row {
                TextButton(onClick = {
                    onSave(choice.copy(nickname = null, plan = null))
                    onDismiss()
                }) { Text(stringResource(R.string.action_reset)) }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
            }
        },
    )
}

@Composable
private fun AccountField(value: String, onChange: (String) -> Unit, label: Int, hint: String, imeAction: ImeAction) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.take(Fields.MAX_NAME_CHARS)) },
        label = { Text(stringResource(label)) },
        singleLine = true,
        shape = FieldShape,
        keyboardOptions = KeyboardOptions(imeAction = imeAction),
        supportingText = { Text(hint) },
        modifier = Modifier.fillMaxWidth(),
    )
}

private object Fields {
    /** Long enough for any plan name or nickname; keeps a pasted paragraph out of every heading. */
    const val MAX_NAME_CHARS = 40
}
