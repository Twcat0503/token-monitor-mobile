package tokenmonitor.mobile.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.model.LimitWindow
import tokenmonitor.mobile.core.model.ProviderLimit
import tokenmonitor.mobile.core.model.StatsSnapshot
import tokenmonitor.mobile.core.prefs.AccountChoice
import tokenmonitor.mobile.core.prefs.AccountNote
import tokenmonitor.mobile.core.prefs.ViewPrefs
import tokenmonitor.mobile.core.summary.AccountLabels
import tokenmonitor.mobile.ui.common.AppSwitch
import tokenmonitor.mobile.ui.common.ChoiceSheet
import tokenmonitor.mobile.ui.common.FormSheet
import tokenmonitor.mobile.ui.common.GroupRow
import tokenmonitor.mobile.ui.common.QuietLine
import tokenmonitor.mobile.ui.common.RowGroup
import tokenmonitor.mobile.ui.common.SectionHeading
import tokenmonitor.mobile.ui.common.Segment
import tokenmonitor.mobile.ui.common.SheetAction
import tokenmonitor.mobile.ui.common.SheetText
import tokenmonitor.mobile.ui.common.ValueRow
import tokenmonitor.mobile.ui.common.providerName
import tokenmonitor.mobile.ui.common.windowName
import tokenmonitor.mobile.ui.common.withAccountTag

/** Settings rows for accounts: the per-account screen, the account note and the critical threshold. */
@Composable
internal fun AccountsSection(prefs: ViewPrefs, onAccounts: () -> Unit, onNote: () -> Unit, onCritical: () -> Unit) {
    SectionHeading(stringResource(R.string.settings_accounts))
    RowGroup(
        listOf<GroupRow>(
            { index, count ->
                val body = stringResource(R.string.settings_accounts_edit_body)
                ValueRow(stringResource(R.string.settings_accounts_edit), body, index, count, onAccounts)
            },
            { index, count ->
                ValueRow(stringResource(R.string.settings_note), noteText(prefs.note), index, count, onNote)
            },
            { index, count ->
                val threshold = criticalText(prefs.criticalPercent)
                ValueRow(stringResource(R.string.settings_critical), threshold, index, count, onCritical)
            },
        ),
    )
}

@Composable
internal fun NoteSheet(current: AccountNote, onSelect: (AccountNote) -> Unit, onDismiss: () -> Unit) {
    ChoiceSheet(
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
internal fun CriticalSheet(current: Int, onSelect: (Int) -> Unit, onDismiss: () -> Unit) {
    ChoiceSheet(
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
            QuietLine(stringResource(if (accounts.isEmpty()) R.string.accounts_none else R.string.accounts_intro))
        }
        itemsIndexed(accounts, key = { _, account -> account.first }) { index, (ref, provider) ->
            val choice = prefs.choice(provider)
            Segment(index, accounts.size, onClick = { editing = ref }) {
                AccountRow(provider, prefs) { visible -> onChoice(ref, choice.copy(hidden = !visible)) }
            }
        }
        item(key = "end") { Spacer(Modifier.height(24.dp)) }
    }
    val edited = accounts.firstOrNull { it.first == editing }
    if (edited != null) {
        val (ref, provider) = edited
        AccountSheet(
            provider = provider,
            choice = prefs.choice(provider),
            onSave = { onChoice(ref, it) },
            onDismiss = { editing = null },
        )
    }
}

@Composable
private fun AccountRow(provider: ProviderLimit, prefs: ViewPrefs, onVisible: (Boolean) -> Unit) {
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
        Modifier.fillMaxWidth(),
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
            val windowsOff = provider.windows.orEmpty().size - prefs.shownWindows(provider).size
            if (hidden || windowsOff > 0) {
                Text(
                    if (hidden) {
                        stringResource(R.string.accounts_hidden)
                    } else {
                        pluralStringResource(R.plurals.accounts_windows_hidden, windowsOff, windowsOff)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = muted,
                )
            }
        }
        AppSwitch(!hidden, onVisible, Modifier.semantics { contentDescription = showLabel })
    }
}

/** What the hub itself says about the account, before the user's own names: plan and email or account name. */
private fun hubNote(provider: ProviderLimit): String? = listOfNotNull(
    AccountLabels.plan(provider),
    AccountLabels.hubAccount(provider),
).distinct().joinToString(" · ").ifEmpty { null }

@Composable
private fun AccountSheet(
    provider: ProviderLimit,
    choice: AccountChoice,
    onSave: (AccountChoice) -> Unit,
    onDismiss: () -> Unit,
) {
    var nickname by rememberSaveable { mutableStateOf(choice.nickname.orEmpty()) }
    var plan by rememberSaveable { mutableStateOf(choice.plan.orEmpty()) }
    var hiddenWindows by rememberSaveable { mutableStateOf(choice.hiddenWindows) }
    FormSheet(
        title = providerName(provider.provider),
        confirm = stringResource(R.string.action_save),
        onConfirm = {
            onSave(
                choice.copy(
                    nickname = nickname.trim().ifEmpty { null },
                    plan = plan.trim().ifEmpty { null },
                    hiddenWindows = hiddenWindows,
                ),
            )
        },
        onDismiss = onDismiss,
        side = SheetAction(stringResource(R.string.action_reset)) { onSave(AccountChoice(hidden = choice.hidden)) },
    ) {
        hubNote(provider)?.let { SheetText(stringResource(R.string.accounts_from_hub, it)) }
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
            AccountLabels.plan(provider)?.let { stringResource(R.string.account_plan_hint, it) }
                ?: stringResource(R.string.account_plan_hint_none),
            ImeAction.Done,
        )
        WindowChoices(provider.windows.orEmpty(), hiddenWindows) { hiddenWindows = it }
    }
}

/** Which of an account's limits show, as check boxes; an account with only one is hidden as a whole instead. */
@Composable
private fun WindowChoices(windows: List<LimitWindow>, hidden: Set<String>, onHidden: (Set<String>) -> Unit) {
    val choices = windows.distinctBy(AccountChoice::windowRef)
    if (choices.size < 2) return
    Column {
        Text(
            stringResource(R.string.account_windows),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier
                .padding(start = 16.dp, top = 12.dp, bottom = 4.dp)
                .semantics { heading() },
        )
        choices.forEach { window ->
            val ref = AccountChoice.windowRef(window)
            val shown = ref !in hidden
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .heightIn(min = 48.dp)
                    .toggleable(shown, role = Role.Checkbox) { show ->
                        onHidden(if (show) hidden - ref else hidden + ref)
                    }
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Checkbox(checked = shown, onCheckedChange = null)
                Text(windowName(window), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
private fun AccountField(value: String, onChange: (String) -> Unit, label: Int, hint: String, imeAction: ImeAction) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.take(Fields.MAX_NAME_CHARS)) },
        label = { Text(stringResource(label)) },
        singleLine = true,
        shape = MaterialTheme.shapes.large,
        keyboardOptions = KeyboardOptions(imeAction = imeAction),
        supportingText = { Text(hint) },
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
    )
}

private object Fields {
    /** Long enough for any plan name or nickname; keeps a pasted paragraph out of every heading. */
    const val MAX_NAME_CHARS = 40
}
