package tokenmonitor.mobile.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import tokenmonitor.mobile.ui.theme.Look

private val RailWidth = 96.dp

/** The four destinations on the sheet's own tone, so the bar is the page's foot rather than a bar of its own. */
@Composable
fun AppNavigationBar(tab: Tab, onTab: (Tab) -> Unit) {
    ShortNavigationBar(containerColor = Look.tones.sheet, contentColor = MaterialTheme.colorScheme.onSurface) {
        Tab.entries.forEach { item ->
            ShortNavigationBarItem(
                selected = item == tab,
                onClick = { onTab(item) },
                icon = { TabIcon(item, item == tab) },
                label = { Text(stringResource(item.label)) },
            )
        }
    }
}

/**
 * The same destinations on the ground beside the sheet of a wide window. They scroll when large text makes them
 * taller than a phone on its side; [bottomInset] clears the system's navigation area.
 */
@Composable
fun AppNavigationRail(tab: Tab, onTab: (Tab) -> Unit, bottomInset: Dp) {
    Column(
        Modifier
            .fillMaxHeight()
            .width(RailWidth)
            .verticalScroll(rememberScrollState())
            .padding(top = 8.dp, bottom = bottomInset)
            .selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Tab.entries.forEach { item ->
            WideNavigationRailItem(
                selected = item == tab,
                onClick = { onTab(item) },
                icon = { TabIcon(item, item == tab) },
                label = { Text(stringResource(item.label)) },
                railExpanded = false,
            )
        }
    }
}

@Composable
private fun TabIcon(tab: Tab, selected: Boolean) {
    Icon(painterResource(if (selected) tab.selectedIcon else tab.icon), null)
}
