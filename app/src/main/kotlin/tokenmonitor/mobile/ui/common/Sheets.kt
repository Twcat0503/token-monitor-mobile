package tokenmonitor.mobile.ui.common

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import tokenmonitor.mobile.R
import tokenmonitor.mobile.ui.theme.Look

private object Floating {
    val MARGIN = 8.dp
    val PADDING = 12.dp
    val CORNER = 32.dp
    val HANDLE_WIDTH = 32.dp
    val HANDLE_HEIGHT = 4.dp
    val CLOSE = 48.dp

    /** Rows sit [PADDING] inside the sheet, so their corners follow its own. */
    val ROW_CORNER = CORNER - PADDING
}

/** Slides the sheet away and then does what was chosen, so the page under it changes in plain view. */
fun interface CloseSheet {
    operator fun invoke(then: () -> Unit)
}

/**
 * What the app asks in place: a sheet that floats clear of the screen's edges, with a handle, a round button to close
 * it and a centered [title]. [content] gets the [CloseSheet] to leave with.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FloatingSheet(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.(CloseSheet) -> Unit) {
    val state = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val scope = rememberCoroutineScope()
    val close = CloseSheet { then ->
        scope.launch { state.hide() }.invokeOnCompletion {
            then()
            onDismiss()
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        shape = RectangleShape,
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp,
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0) },
    ) {
        Surface(
            Modifier
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(Floating.MARGIN),
            shape = RoundedCornerShape(Floating.CORNER),
            color = Look.tones.sheet,
        ) {
            Column(Modifier.padding(Floating.PADDING), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier
                        .size(Floating.HANDLE_WIDTH, Floating.HANDLE_HEIGHT)
                        .background(MaterialTheme.colorScheme.outlineVariant, CircleShape),
                )
                SheetTitle(title) { close {} }
                content(close)
            }
        }
    }
}

@Composable
private fun SheetTitle(title: String, onClose: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        FilledIconButton(
            onClick = onClose,
            shapes = IconButtonDefaults.shapes(),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(Floating.CLOSE),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = Look.tones.inset,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
        ) { Icon(painterResource(R.drawable.ic_close), stringResource(R.string.action_close)) }
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(horizontal = Floating.CLOSE + 8.dp)
                .semantics { heading() },
        )
    }
}

/**
 * A single choice: picking an option saves it and closes the sheet. [header] explains the choice above the list;
 * [caption] adds a line under an option, [trailing] a short text at its end.
 */
@Composable
fun <T> ChoiceSheet(
    title: String,
    options: List<T>,
    current: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
    header: String? = null,
    caption: @Composable (T) -> String? = { null },
    trailing: (T) -> String? = { null },
    icon: (T) -> Int? = { null },
) {
    FloatingSheet(title, onDismiss) { close ->
        Column(
            Modifier
                .weight(1f, fill = false)
                .clip(RoundedCornerShape(Floating.ROW_CORNER))
                .verticalScroll(rememberScrollState())
                .selectableGroup(),
        ) {
            header?.let { SheetText(it) }
            options.forEach { option ->
                ChoiceRow(option == current, label(option), caption(option), trailing(option), icon(option)) {
                    close { if (option != current) onSelect(option) }
                }
            }
        }
    }
}

/** A sentence of explanation inside a sheet. */
@Composable
fun SheetText(text: String, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = color,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
    )
}

/** One option of a choice, the chosen one in a tonal pill with a check at its end. */
@Composable
fun ChoiceRow(
    selected: Boolean,
    label: String,
    caption: String?,
    trailing: String? = null,
    @DrawableRes icon: Int? = null,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val effects = MaterialTheme.motionScheme.fastEffectsSpec<Color>()
    val container by animateColorAsState(
        if (selected) scheme.secondaryContainer else scheme.secondaryContainer.copy(alpha = 0f),
        effects,
        label = "choice",
    )
    val ink = if (selected) scheme.onSecondaryContainer else scheme.onSurface
    val muted = if (selected) scheme.onSecondaryContainer else scheme.onSurfaceVariant
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Floating.ROW_CORNER))
            .background(container)
            .heightIn(min = 56.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        icon?.let { Icon(painterResource(it), null, Modifier.size(24.dp), tint = ink) }
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge, color = ink)
            caption?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = muted) }
        }
        trailing?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = muted) }
        Box(Modifier.size(24.dp)) { if (selected) Icon(painterResource(R.drawable.ic_check), null, tint = ink) }
    }
}

/** A quieter way out of a [FormSheet], such as clearing everything it holds. */
class SheetAction(val label: String, val onClick: () -> Unit)

/** A sheet with something to type or several things to set, and one button that saves them. */
@Composable
fun FormSheet(
    title: String,
    confirm: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    enabled: Boolean = true,
    side: SheetAction? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    FloatingSheet(title, onDismiss) { close ->
        Column(
            Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 4.dp),
            content = content,
        )
        MainButton(
            confirm,
            onClick = { close(onConfirm) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
            enabled = enabled,
        )
        side?.let {
            TextButton(
                onClick = { close(it.onClick) },
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.padding(top = 4.dp),
            ) { Text(it.label) }
        }
    }
}

/** Asks before something is taken away; [text] says what goes and what stays. */
@Composable
fun ConfirmDialog(title: String, text: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Look.tones.sheet,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm()
                    onDismiss()
                },
                shapes = ButtonDefaults.shapes(),
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Text(confirm) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
