package tokenmonitor.mobile.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp

/**
 * The width of the widest of [samples] in [style], never less than [minimum]: one column width for every row
 * of a list, so figures line up and none wraps, whatever the currency, units, language or font size.
 */
@Composable
fun widestWidth(samples: List<String>, style: TextStyle, minimum: Dp): Dp {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    return remember(samples, style, density, minimum) {
        val widest = samples.maxOfOrNull { measurer.measure(it, style, maxLines = 1).size.width } ?: 0
        maxOf(with(density) { widest.toDp() }, minimum)
    }
}

/**
 * The height one line of figures takes in [style]. Measured, because the font's own ascent and descent can need
 * more than the style's line height, as Geist's do.
 */
@Composable
fun lineHeight(style: TextStyle): Dp {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    return remember(style, density) { with(density) { measurer.measure("0", style, maxLines = 1).size.height.toDp() } }
}
