package tokenmonitor.mobile.ui.usage

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.summary.SessionFilter
import tokenmonitor.mobile.core.summary.SessionGroup
import tokenmonitor.mobile.core.summary.SessionSort
import tokenmonitor.mobile.core.summary.Sessions
import tokenmonitor.mobile.ui.common.ChoiceSheet
import tokenmonitor.mobile.ui.common.SheetMargin
import tokenmonitor.mobile.ui.common.TextEdge
import tokenmonitor.mobile.ui.common.providerName
import tokenmonitor.mobile.ui.theme.Look

/** The Sessions page's list under its search, tool and order; [all] is null when the hub sent no sessions. */
@Stable
internal class SessionFinder(
    val all: List<SessionGroup>?,
    val shown: List<SessionGroup>?,
    val tools: List<String>,
    val filter: SessionFilter,
    val sort: SessionSort,
    val onFilter: (SessionFilter) -> Unit,
    val onSort: (SessionSort) -> Unit,
)

/** Keeps the search and tool until the page is left for good; the order is a setting and lives with the others. */
@Composable
internal fun rememberSessionFinder(
    groups: List<SessionGroup>?,
    sort: SessionSort,
    onSort: (SessionSort) -> Unit,
): SessionFinder {
    var query by rememberSaveable { mutableStateOf("") }
    var tool by rememberSaveable { mutableStateOf<String?>(null) }
    val tools = remember(groups) { groups?.let(Sessions::tools).orEmpty() }
    // A tool that ran nothing in the period now shown would leave an empty list with nothing to say why.
    val filter = SessionFilter(query, tool?.takeIf { it in tools })
    val shown = remember(groups, filter, sort) { groups?.let { Sessions.listed(it, filter, sort) } }
    return SessionFinder(
        groups,
        shown,
        tools,
        filter,
        sort,
        onFilter = {
            query = it.query
            tool = it.tool
        },
        onSort = onSort,
    )
}

/** The search field over the order and tool choices, and how many sessions they leave. */
@Composable
internal fun SessionControls(finder: SessionFinder) {
    var picking by rememberSaveable { mutableStateOf<SessionChoice?>(null) }
    val filter = finder.filter
    Column(Modifier.fillMaxWidth()) {
        SearchField(filter.query) { finder.onFilter(filter.copy(query = it)) }
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(start = SheetMargin, end = SheetMargin, top = 4.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ChoiceChip(stringResource(R.string.sessions_sort), sortText(finder.sort), chosen = false) {
                picking = SessionChoice.Sort
            }
            if (finder.tools.size > 1) {
                ChoiceChip(stringResource(R.string.usage_fact_tool), toolText(filter.tool), filter.tool != null) {
                    picking = SessionChoice.Tool
                }
            }
        }
        if (filter.isActive) {
            val found = finder.shown.orEmpty().size
            Text(
                if (found == 0) {
                    stringResource(R.string.sessions_none)
                } else {
                    stringResource(R.string.sessions_found, found, finder.all.orEmpty().size)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(start = TextEdge, end = TextEdge, bottom = 12.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
    SessionDialog(picking, finder) { picking = null }
}

private enum class SessionChoice { Sort, Tool }

@Composable
private fun SessionDialog(choice: SessionChoice?, finder: SessionFinder, onDismiss: () -> Unit) {
    when (choice) {
        null -> Unit

        SessionChoice.Sort -> ChoiceSheet(
            title = stringResource(R.string.sessions_sort),
            options = SessionSort.entries,
            current = finder.sort,
            label = { sortText(it) },
            onSelect = finder.onSort,
            onDismiss = onDismiss,
        )

        SessionChoice.Tool -> ChoiceSheet(
            title = stringResource(R.string.usage_fact_tool),
            options = listOf(null) + finder.tools,
            current = finder.filter.tool,
            label = { toolText(it) },
            onSelect = { finder.onFilter(finder.filter.copy(tool = it)) },
            onDismiss = onDismiss,
        )
    }
}

@Composable
private fun SearchField(query: String, onQuery: (String) -> Unit) {
    val focus = LocalFocusManager.current
    val inset = Look.tones.inset
    TextField(
        value = query,
        onValueChange = onQuery,
        placeholder = { Text(stringResource(R.string.sessions_search)) },
        leadingIcon = { Icon(painterResource(R.drawable.ic_search), null, Modifier.size(20.dp)) },
        trailingIcon = if (query.isEmpty()) {
            null
        } else {
            {
                IconButton(onClick = { onQuery("") }, shapes = IconButtonDefaults.shapes()) {
                    Icon(
                        painterResource(R.drawable.ic_close),
                        stringResource(R.string.sessions_search_clear),
                        Modifier.size(20.dp),
                    )
                }
            }
        },
        singleLine = true,
        shape = CircleShape,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = inset,
            unfocusedContainerColor = inset,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = SheetMargin, end = SheetMargin, top = 4.dp),
    )
}

/** A choice as a chip, its name muted before its value; it opens the options and is lit while it narrows the list. */
@Composable
private fun ChoiceChip(name: String, value: String, chosen: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    FilterChip(
        selected = chosen,
        onClick = onClick,
        label = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(name, color = if (chosen) Color.Unspecified else colors.onSurfaceVariant, maxLines = 1)
                Text(
                    value,
                    color = if (chosen) Color.Unspecified else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            }
        },
        trailingIcon = { Icon(painterResource(R.drawable.ic_expand_more), null, Modifier.size(18.dp)) },
        shape = CircleShape,
        modifier = Modifier.semantics { role = Role.Button },
    )
}

@Composable
private fun sortText(sort: SessionSort): String = stringResource(
    when (sort) {
        SessionSort.Recent -> R.string.sessions_sort_recent
        SessionSort.Tokens -> R.string.sessions_sort_tokens
        SessionSort.Cost -> R.string.sessions_sort_cost
    },
)

@Composable
private fun toolText(tool: String?): String = tool?.let { providerName(it) } ?: stringResource(
    R.string.sessions_tool_all,
)
