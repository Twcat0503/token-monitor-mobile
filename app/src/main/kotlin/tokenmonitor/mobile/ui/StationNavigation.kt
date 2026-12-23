package tokenmonitor.mobile.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import tokenmonitor.mobile.ui.common.Hairline
import tokenmonitor.mobile.ui.theme.Station

/** Flat white bar under a hairline; the selected tab is marked by its filled icon and ink, not a tonal pill. */
@Composable
fun StationNavigationBar(tab: Tab, onTab: (Tab) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column {
        Hairline()
        NavigationBar(containerColor = scheme.background, tonalElevation = 0.dp) {
            Tab.entries.forEach { item ->
                NavigationBarItem(
                    selected = item == tab,
                    onClick = { onTab(item) },
                    icon = { TabIcon(item, item == tab) },
                    label = { Text(stringResource(item.label)) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = scheme.primary,
                        selectedTextColor = scheme.onSurface,
                        indicatorColor = Color.Transparent,
                        unselectedIconColor = scheme.onSurfaceVariant,
                        unselectedTextColor = scheme.onSurfaceVariant,
                    ),
                )
            }
        }
    }
}

/**
 * The navigation bar's four destinations down the side of a wide window, under the navy bar and closed by a
 * hairline. It scrolls when large text makes it taller than a phone on its side; [bottomInset] clears the system's
 * navigation area.
 */
@Composable
fun StationNavigationRail(tab: Tab, onTab: (Tab) -> Unit, bottomInset: Dp) {
    val scheme = MaterialTheme.colorScheme
    Row(Modifier.fillMaxHeight()) {
        NavigationRail(containerColor = scheme.background, windowInsets = WindowInsets(0)) {
            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = bottomInset),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Tab.entries.forEach { item ->
                    NavigationRailItem(
                        selected = item == tab,
                        onClick = { onTab(item) },
                        icon = { TabIcon(item, item == tab) },
                        label = { Text(stringResource(item.label)) },
                        colors = NavigationRailItemDefaults.colors(
                            selectedIconColor = scheme.primary,
                            selectedTextColor = scheme.onSurface,
                            indicatorColor = Color.Transparent,
                            unselectedIconColor = scheme.onSurfaceVariant,
                            unselectedTextColor = scheme.onSurfaceVariant,
                        ),
                    )
                }
            }
        }
        VerticalDivider(thickness = Dp.Hairline, color = Station.colors.hairline)
    }
}

@Composable
private fun TabIcon(tab: Tab, selected: Boolean) {
    Icon(painterResource(if (selected) tab.selectedIcon else tab.icon), null)
}
