package tokenmonitor.mobile.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.model.ProviderLimit
import tokenmonitor.mobile.core.model.StatsSnapshot
import tokenmonitor.mobile.core.prefs.OverviewPrefs
import tokenmonitor.mobile.core.prefs.OverviewSection
import tokenmonitor.mobile.core.prefs.QuotaSort
import tokenmonitor.mobile.core.prefs.QuotaStyle
import tokenmonitor.mobile.core.prefs.RankMetric
import tokenmonitor.mobile.core.summary.AccountLabels
import tokenmonitor.mobile.core.summary.QuotaRow
import tokenmonitor.mobile.core.surface.SurfaceReading
import tokenmonitor.mobile.core.surface.WindowKey
import tokenmonitor.mobile.data.DisplaySettings
import tokenmonitor.mobile.ui.common.AppSwitch
import tokenmonitor.mobile.ui.common.ChoiceSheet
import tokenmonitor.mobile.ui.common.SectionHeading
import tokenmonitor.mobile.ui.common.Segment
import tokenmonitor.mobile.ui.common.ValueRow
import tokenmonitor.mobile.ui.common.providerName
import tokenmonitor.mobile.ui.common.windowName
import java.time.Instant

/** The open choice; the last ones set how many rows [section] starts with. */
private enum class LayoutDialog(val section: OverviewSection? = null) {
    None,
    Lead,
    Sort,
    Style,
    Metric,
    WindowsLimit(OverviewSection.Windows),
    ModelsLimit(OverviewSection.Models),
    ToolsLimit(OverviewSection.Tools),
    ProjectsLimit(OverviewSection.Projects),
    SessionsLimit(OverviewSection.Sessions),
}

/** The switches and buttons bring their own 48 dp of height. */
private val SectionPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 6.dp)

private val LISTS = listOf(
    LayoutDialog.ModelsLimit,
    LayoutDialog.ToolsLimit,
    LayoutDialog.ProjectsLimit,
    LayoutDialog.SessionsLimit,
)

/**
 * Settings → Overview layout: the leading window, how all windows are ordered, drawn and capped, how the
 * lists on show are ranked and capped, and the order and visibility of every section. Each change applies at once.
 */
@Composable
fun OverviewLayoutScreen(
    snapshot: StatsSnapshot?,
    now: Instant,
    display: DisplaySettings,
    onChange: (OverviewPrefs) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val layout = display.overview
    val windows = snapshot?.let { SurfaceReading.choices(it, now, display.view) }.orEmpty()
    val providers = snapshot?.limits?.providers.orEmpty()
    var dialog by rememberSaveable { mutableStateOf(LayoutDialog.None) }
    val open = { next: LayoutDialog -> dialog = next }
    LazyColumn(modifier = modifier, contentPadding = contentPadding) {
        item(key = "lead") {
            SectionHeading(stringResource(R.string.layout_lead), first = true)
            val pinned = pinnedWindow(layout, windows)
            ValueRow(
                stringResource(R.string.layout_lead_window),
                when {
                    layout.board == null -> stringResource(R.string.widget_config_tightest)
                    pinned == null -> stringResource(R.string.layout_lead_gone)
                    else -> windowLabel(pinned.second)
                },
            ) { open(LayoutDialog.Lead) }
        }
        item(key = "windows") {
            SectionHeading(stringResource(R.string.overview_windows))
            ChoiceRows(
                listOf(
                    Triple(stringResource(R.string.layout_sort), sortText(layout.sort), LayoutDialog.Sort),
                    Triple(stringResource(R.string.layout_style), styleText(layout.style), LayoutDialog.Style),
                    Triple(
                        stringResource(R.string.layout_count),
                        countText(layout.limit(OverviewSection.Windows)),
                        LayoutDialog.WindowsLimit,
                    ),
                ),
                open,
            )
        }
        item(key = "sections") { SectionHeading(stringResource(R.string.layout_sections)) }
        val sections = listOf(OverviewSection.Board) + layout.order
        itemsIndexed(sections, key = { _, section -> section.name }) { index, section ->
            Segment(index, sections.size, Modifier.animateItem(), padding = SectionPadding) {
                SectionRow(section, layout, onChange)
            }
        }
        // Last, so that a section switched on or off above never moves under the finger as its row comes and goes.
        item(key = "rankings") {
            SectionHeading(stringResource(R.string.layout_rankings))
            val metric = Triple(stringResource(R.string.layout_metric), metricText(layout.metric), LayoutDialog.Metric)
            val lists = LISTS.filter { it.section in layout.shown }.map { limit ->
                val section = checkNotNull(limit.section)
                val title = stringResource(R.string.layout_rows_of, sectionText(section))
                Triple(title, countText(layout.limit(section)), limit)
            }
            ChoiceRows(listOf(metric) + lists, open)
            Spacer(Modifier.height(24.dp))
        }
    }
    LayoutDialogs(dialog, layout, windows, providers, display, onChange) { dialog = LayoutDialog.None }
}

/** Settings that each open one [LayoutDialog]: its name, what it is set to, and the choice itself. */
@Composable
private fun ChoiceRows(rows: List<Triple<String, String, LayoutDialog>>, onOpen: (LayoutDialog) -> Unit) {
    rows.forEachIndexed { index, (title, value, dialog) ->
        ValueRow(title, value, index, rows.size) { onOpen(dialog) }
    }
}

/** A section with its show switch and, except for the leading window, buttons to move it. */
@Composable
private fun SectionRow(section: OverviewSection, layout: OverviewPrefs, onChange: (OverviewPrefs) -> Unit) {
    val name = sectionText(section)
    val shown = section !in layout.hidden
    val index = layout.order.indexOf(section)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            name,
            style = MaterialTheme.typography.bodyLarge,
            color = if (shown) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        if (section != OverviewSection.Board) {
            MoveButton(R.drawable.ic_arrow_upward, stringResource(R.string.layout_move_up, name), index > 0) {
                onChange(layout.moved(section, up = true))
            }
            MoveButton(
                R.drawable.ic_arrow_downward,
                stringResource(R.string.layout_move_down, name),
                index < layout.order.lastIndex,
            ) { onChange(layout.moved(section, up = false)) }
        }
        val showLabel = stringResource(R.string.accounts_show, name)
        AppSwitch(
            shown,
            { show -> onChange(layout.copy(hidden = if (show) layout.hidden - section else layout.hidden + section)) },
            Modifier
                .padding(start = 8.dp)
                .semantics { contentDescription = showLabel },
        )
    }
}

@Composable
private fun MoveButton(icon: Int, label: String, enabled: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, shapes = IconButtonDefaults.shapes(), enabled = enabled) {
        Icon(painterResource(icon), contentDescription = label)
    }
}

@Suppress("LongParameterList", "CyclomaticComplexMethod")
@Composable
private fun LayoutDialogs(
    dialog: LayoutDialog,
    layout: OverviewPrefs,
    windows: List<Pair<WindowKey, QuotaRow>>,
    providers: List<ProviderLimit>,
    display: DisplaySettings,
    onChange: (OverviewPrefs) -> Unit,
    onDismiss: () -> Unit,
) {
    when (dialog) {
        LayoutDialog.None -> Unit

        LayoutDialog.Lead -> LeadSheet(layout, windows, providers, display, onChange, onDismiss)

        LayoutDialog.Sort -> ChoiceSheet(
            title = stringResource(R.string.layout_sort),
            options = QuotaSort.entries,
            current = layout.sort,
            label = { sortText(it) },
            onSelect = { onChange(layout.copy(sort = it)) },
            onDismiss = onDismiss,
        )

        LayoutDialog.Style -> ChoiceSheet(
            title = stringResource(R.string.layout_style),
            options = QuotaStyle.entries,
            current = layout.style,
            label = { styleText(it) },
            caption = { styleCaption(it) },
            onSelect = { onChange(layout.copy(style = it)) },
            onDismiss = onDismiss,
        )

        LayoutDialog.Metric -> ChoiceSheet(
            title = stringResource(R.string.layout_metric),
            options = RankMetric.entries,
            current = layout.metric,
            label = { metricText(it) },
            onSelect = { onChange(layout.copy(metric = it)) },
            onDismiss = onDismiss,
        )

        LayoutDialog.WindowsLimit, LayoutDialog.ModelsLimit, LayoutDialog.ToolsLimit, LayoutDialog.ProjectsLimit,
        LayoutDialog.SessionsLimit,
        -> {
            val section = checkNotNull(dialog.section)
            ChoiceSheet(
                title = if (section == OverviewSection.Windows) {
                    stringResource(R.string.layout_count)
                } else {
                    stringResource(R.string.layout_rows_of, sectionText(section))
                },
                options = OverviewPrefs.LIMIT_OPTIONS,
                current = layout.limit(section),
                label = { countText(it) },
                onSelect = { count ->
                    val limits = if (count == null) layout.limits - section else layout.limits + (section to count)
                    onChange(layout.copy(limits = limits))
                },
                onDismiss = onDismiss,
            )
        }
    }
}

/** The leading window: the one with the least left, or a window the user picks, with its account when needed. */
@Suppress("LongParameterList")
@Composable
private fun LeadSheet(
    layout: OverviewPrefs,
    windows: List<Pair<WindowKey, QuotaRow>>,
    providers: List<ProviderLimit>,
    display: DisplaySettings,
    onChange: (OverviewPrefs) -> Unit,
    onDismiss: () -> Unit,
) {
    val rowOf = { key: WindowKey? -> key?.let { k -> windows.firstOrNull { it.first == k }?.second } }
    val pinned = pinnedWindow(layout, windows)
    val gone = layout.board != null && pinned == null
    ChoiceSheet(
        title = stringResource(R.string.layout_lead_window),
        options = listOf<WindowKey?>(null) + windows.map { it.first },
        current = pinned?.first,
        label = { key -> rowOf(key)?.let { windowLabel(it) } ?: stringResource(R.string.widget_config_tightest) },
        caption = { key ->
            if (key == null) {
                stringResource(R.string.layout_lead_gone_caption).takeIf { gone }
            } else {
                rowOf(key)?.provider?.let { provider ->
                    AccountLabels.full(provider, display.view)
                        .takeIf { AccountLabels.hasOtherAccounts(provider, providers, display.view) }
                }
            }
        },
        onSelect = { onChange(layout.copy(board = it)) },
        onDismiss = onDismiss,
    )
}

/** The pinned window as the Overview finds it ([WindowKey.matches]), or null when it is not pinned or gone. */
private fun pinnedWindow(layout: OverviewPrefs, windows: List<Pair<WindowKey, QuotaRow>>): Pair<WindowKey, QuotaRow>? =
    layout.board?.let { key -> windows.firstOrNull { key.matches(it.second) } }

@Composable
private fun windowLabel(row: QuotaRow): String =
    stringResource(R.string.provider_window, providerName(row.provider.provider), windowName(row.window))

@Composable
private fun sectionText(section: OverviewSection): String = stringResource(
    when (section) {
        OverviewSection.Board -> R.string.layout_section_board
        OverviewSection.StaleDevices -> R.string.layout_section_stale
        OverviewSection.Windows -> R.string.overview_windows
        OverviewSection.Today -> R.string.layout_section_today
        OverviewSection.Periods -> R.string.layout_section_periods
        OverviewSection.Models -> R.string.overview_models
        OverviewSection.Tools -> R.string.overview_tools
        OverviewSection.Week -> R.string.layout_section_week
        OverviewSection.Projects -> R.string.usage_view_projects
        OverviewSection.Sessions -> R.string.usage_view_sessions
    },
)

@Composable
private fun sortText(sort: QuotaSort): String = stringResource(
    when (sort) {
        QuotaSort.ResetTime -> R.string.layout_sort_reset
        QuotaSort.LeastLeft -> R.string.layout_sort_least
        QuotaSort.Provider -> R.string.layout_sort_provider
    },
)

@Composable
private fun styleText(style: QuotaStyle): String = stringResource(
    when (style) {
        QuotaStyle.List -> R.string.layout_style_list
        QuotaStyle.Compact -> R.string.layout_style_compact
        QuotaStyle.Text -> R.string.layout_style_text
    },
)

@Composable
private fun styleCaption(style: QuotaStyle): String = stringResource(
    when (style) {
        QuotaStyle.List -> R.string.layout_style_list_body
        QuotaStyle.Compact -> R.string.layout_style_compact_body
        QuotaStyle.Text -> R.string.layout_style_text_body
    },
)

@Composable
private fun metricText(metric: RankMetric): String = stringResource(
    when (metric) {
        RankMetric.Tokens -> R.string.layout_metric_tokens
        RankMetric.Cost -> R.string.layout_metric_cost
    },
)

@Composable
private fun countText(count: Int?): String =
    count?.let { stringResource(R.string.layout_count_value, it) } ?: stringResource(R.string.layout_count_all)
