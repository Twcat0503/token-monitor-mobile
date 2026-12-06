package tokenmonitor.mobile.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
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
import tokenmonitor.mobile.ui.common.Hairline
import tokenmonitor.mobile.ui.common.PageMargin
import tokenmonitor.mobile.ui.common.SectionHeading
import tokenmonitor.mobile.ui.common.providerName
import tokenmonitor.mobile.ui.common.windowName
import java.time.Instant

private enum class LayoutDialog { None, Board, Sort, Style, Metric, WindowsLimit, ModelsLimit, ToolsLimit }

/**
 * Settings → Overview layout: the board's window, how all windows are ordered, drawn and capped, how models and
 * tools are ranked and capped, and the order and visibility of every section. Each change applies at once.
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
        item(key = "board") {
            SectionHeading(stringResource(R.string.layout_board))
            val pinned = pinnedWindow(layout, windows)
            ValueRow(
                stringResource(R.string.layout_board_window),
                when {
                    layout.board == null -> stringResource(R.string.widget_config_tightest)
                    pinned == null -> stringResource(R.string.layout_board_gone)
                    else -> windowLabel(pinned.second)
                },
            ) { open(LayoutDialog.Board) }
            Hairline(Modifier.padding(horizontal = PageMargin))
        }
        item(key = "windows") {
            SectionHeading(stringResource(R.string.overview_windows))
            ValueRow(stringResource(R.string.layout_sort), sortText(layout.sort)) { open(LayoutDialog.Sort) }
            Hairline(Modifier.padding(horizontal = PageMargin))
            ValueRow(stringResource(R.string.layout_style), styleText(layout.style)) { open(LayoutDialog.Style) }
            Hairline(Modifier.padding(horizontal = PageMargin))
            ValueRow(stringResource(R.string.layout_count), countText(layout.limit(OverviewSection.Windows))) {
                open(LayoutDialog.WindowsLimit)
            }
            Hairline(Modifier.padding(horizontal = PageMargin))
        }
        item(key = "rankings") {
            SectionHeading(stringResource(R.string.layout_rankings))
            ValueRow(stringResource(R.string.layout_metric), metricText(layout.metric)) { open(LayoutDialog.Metric) }
            Hairline(Modifier.padding(horizontal = PageMargin))
            ValueRow(stringResource(R.string.layout_models_count), countText(layout.limit(OverviewSection.Models))) {
                open(LayoutDialog.ModelsLimit)
            }
            Hairline(Modifier.padding(horizontal = PageMargin))
            ValueRow(stringResource(R.string.layout_tools_count), countText(layout.limit(OverviewSection.Tools))) {
                open(LayoutDialog.ToolsLimit)
            }
            Hairline(Modifier.padding(horizontal = PageMargin))
        }
        item(key = "sections") { SectionHeading(stringResource(R.string.layout_sections)) }
        items(listOf(OverviewSection.Board) + layout.order, key = { it.name }) { section ->
            SectionRow(section, layout, onChange)
            Hairline(Modifier.padding(horizontal = PageMargin))
        }
    }
    LayoutDialogs(dialog, layout, windows, providers, display, onChange) { dialog = LayoutDialog.None }
}

/** A section with its show switch and, except for the board, which always leads, buttons to move it. */
@Composable
private fun SectionRow(section: OverviewSection, layout: OverviewPrefs, onChange: (OverviewPrefs) -> Unit) {
    val name = sectionText(section)
    val shown = section !in layout.hidden
    val index = layout.order.indexOf(section)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(start = PageMargin, end = PageMargin),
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
        Switch(
            checked = shown,
            onCheckedChange = { show ->
                onChange(layout.copy(hidden = if (show) layout.hidden - section else layout.hidden + section))
            },
            modifier = Modifier
                .padding(start = 8.dp)
                .semantics { contentDescription = showLabel },
        )
    }
}

@Composable
private fun MoveButton(icon: Int, label: String, enabled: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = enabled) {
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
    val limit = { section: OverviewSection ->
        { value: Int? ->
            onChange(
                layout.copy(
                    limits = if (value == null) layout.limits - section else layout.limits + (section to value),
                ),
            )
        }
    }
    when (dialog) {
        LayoutDialog.None -> Unit

        LayoutDialog.Board -> BoardDialog(layout, windows, providers, display, onChange, onDismiss)

        LayoutDialog.Sort -> ChoiceDialog(
            title = stringResource(R.string.layout_sort),
            options = QuotaSort.entries,
            current = layout.sort,
            label = { sortText(it) },
            onSelect = { onChange(layout.copy(sort = it)) },
            onDismiss = onDismiss,
        )

        LayoutDialog.Style -> ChoiceDialog(
            title = stringResource(R.string.layout_style),
            options = QuotaStyle.entries,
            current = layout.style,
            label = { styleText(it) },
            caption = { styleCaption(it) },
            onSelect = { onChange(layout.copy(style = it)) },
            onDismiss = onDismiss,
        )

        LayoutDialog.Metric -> ChoiceDialog(
            title = stringResource(R.string.layout_metric),
            options = RankMetric.entries,
            current = layout.metric,
            label = { metricText(it) },
            onSelect = { onChange(layout.copy(metric = it)) },
            onDismiss = onDismiss,
        )

        LayoutDialog.WindowsLimit -> CountDialog(
            stringResource(R.string.layout_count),
            layout.limit(OverviewSection.Windows),
            limit(OverviewSection.Windows),
            onDismiss,
        )

        LayoutDialog.ModelsLimit -> CountDialog(
            stringResource(R.string.layout_models_count),
            layout.limit(OverviewSection.Models),
            limit(OverviewSection.Models),
            onDismiss,
        )

        LayoutDialog.ToolsLimit -> CountDialog(
            stringResource(R.string.layout_tools_count),
            layout.limit(OverviewSection.Tools),
            limit(OverviewSection.Tools),
            onDismiss,
        )
    }
}

/** The board's window: the one with the least left, or a window the user picks, with its account when needed. */
@Suppress("LongParameterList")
@Composable
private fun BoardDialog(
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
    ChoiceDialog(
        title = stringResource(R.string.layout_board_window),
        options = listOf<WindowKey?>(null) + windows.map { it.first },
        current = pinned?.first,
        label = { key -> rowOf(key)?.let { windowLabel(it) } ?: stringResource(R.string.widget_config_tightest) },
        caption = { key ->
            if (key == null) {
                stringResource(R.string.layout_board_gone_caption).takeIf { gone }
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

@Composable
private fun CountDialog(title: String, current: Int?, onSelect: (Int?) -> Unit, onDismiss: () -> Unit) {
    ChoiceDialog(
        title = title,
        options = OverviewPrefs.LIMIT_OPTIONS,
        current = current,
        label = { countText(it) },
        onSelect = onSelect,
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
