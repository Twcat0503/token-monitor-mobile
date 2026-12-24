package tokenmonitor.mobile.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import tokenmonitor.mobile.data.ThemeMode

/** Whether [theme] is dark here: the user's choice, or the system's when they follow it. */
@Composable
@ReadOnlyComposable
fun isDark(theme: ThemeMode): Boolean = when (theme) {
    ThemeMode.System -> isSystemInDarkTheme()
    ThemeMode.Light -> false
    ThemeMode.Dark -> true
}

private val LocalFigures = staticCompositionLocalOf { AppFigures }

/**
 * Material 3 Expressive (ADR-0012) in the app's indigo, or in [wallpaperColors] where the phone has them. Motion is
 * Material's expressive spring scheme; the system's "Remove animations" setting stops it, as it does for all Compose.
 */
@Composable
fun TokenMonitorTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    wallpaperColors: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val scheme = when {
        wallpaperColors && WallpaperColors.supported -> WallpaperColors.scheme(context, darkTheme)
        darkTheme -> DarkScheme
        else -> LightScheme
    }
    MaterialExpressiveTheme(
        colorScheme = scheme,
        motionScheme = MotionScheme.expressive(),
        typography = AppTypography,
    ) {
        CompositionLocalProvider(
            LocalTones provides remember(scheme, darkTheme) { tonesOf(scheme, darkTheme) },
            LocalFigures provides AppFigures,
            content = content,
        )
    }
}

/** What the app adds to `MaterialTheme`. */
object Look {
    val tones: Tones
        @Composable @ReadOnlyComposable
        get() = LocalTones.current

    val figures: Figures
        @Composable @ReadOnlyComposable
        get() = LocalFigures.current
}
