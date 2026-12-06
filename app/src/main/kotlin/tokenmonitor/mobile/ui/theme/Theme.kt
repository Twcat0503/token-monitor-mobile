package tokenmonitor.mobile.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp
import tokenmonitor.mobile.data.ThemeMode

/** Square fields: corners stay at the minimum that still reads as a control, never pills or cards. */
val FieldShape = RoundedCornerShape(2.dp)

/** Whether [theme] is dark here: the user's choice, or the system's when they follow it. */
@Composable
@ReadOnlyComposable
fun isDark(theme: ThemeMode): Boolean = when (theme) {
    ThemeMode.System -> isSystemInDarkTheme()
    ThemeMode.Light -> false
    ThemeMode.Dark -> true
}

private val StationShapes = Shapes(
    extraSmall = FieldShape,
    small = FieldShape,
    medium = FieldShape,
    large = RoundedCornerShape(0.dp),
    extraLarge = RoundedCornerShape(0.dp),
)

private val LocalFigures = staticCompositionLocalOf { StationFigures }

/**
 * A fixed palette rather than dynamic color: the navy shell, the red hand and the amber stale state carry
 * meaning, and wallpaper-derived colors would blur it.
 */
@Composable
fun TokenMonitorTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalStationColors provides if (darkTheme) DarkStation else LightStation,
        LocalFigures provides StationFigures,
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkScheme else LightScheme,
            typography = StationTypography,
            shapes = StationShapes,
            content = content,
        )
    }
}

object Station {
    val colors: StationColors
        @Composable @ReadOnlyComposable
        get() = LocalStationColors.current

    val figures: Figures
        @Composable @ReadOnlyComposable
        get() = LocalFigures.current
}
