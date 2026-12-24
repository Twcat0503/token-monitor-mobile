package tokenmonitor.mobile.ui.theme

import android.content.Context
import android.os.Build
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.annotation.RequiresApi
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/** Colors the phone derives from its wallpaper exist from Android 12 on. */
object WallpaperColors {
    @get:ChecksSdkIntAtLeast(api = Build.VERSION_CODES.S)
    val supported: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    @RequiresApi(Build.VERSION_CODES.S)
    fun scheme(context: Context, dark: Boolean): ColorScheme =
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
}

private object Mix {
    /** A meter's track: its ground with a little of its fill, so the pair stays in one hue. */
    const val TRACK = 0.24f
    const val MUTED = 0.22f

    /** The composition ramp's steps from the primary color toward the group it is drawn on. */
    val RAMP = listOf(0f, 0.32f, 0.56f, 0.74f)
}

/** The colors of a [tokenmonitor.mobile.ui.common.PaceMeter]; [mark] is the time mark on the track. */
@Immutable
data class MeterColors(val fill: Color, val track: Color, val mark: Color, val markOnFill: Color)

/** A filled block and what is drawn on it, such as the Overview's leading window. */
@Immutable
data class BlockColors(val container: Color, val content: Color, val muted: Color, val meter: MeterColors)

/**
 * The page's three tones and the colors Material has no role for, all derived from one scheme so that the app's own
 * palette and wallpaper colors follow the same rules. Amber is fixed in both: it means that data stopped arriving.
 */
@Immutable
data class Tones(
    /** Behind the title and the navigation: what the page's sheet lies on. */
    val ground: Color,
    /** The page itself, and the buttons that float on the ground. */
    val sheet: Color,
    /** Whatever needs a container on the sheet: list groups, fields, unselected choices. */
    val inset: Color,
    val stale: Color,
    val staleContainer: Color,
    val onStaleContainer: Color,
    val meter: MeterColors,
    val criticalMeter: MeterColors,
    val lead: BlockColors,
    val criticalLead: BlockColors,
    /** The token composition and the calendar, from the strongest step to the palest. */
    val ramp: List<Color>,
)

private object Amber {
    val day = Triple(Color(0xFF8F4700), Color(0xFFFFE3C2), Color(0xFF5A2B00))
    val night = Triple(Color(0xFFF5B14C), Color(0xFF573500), Color(0xFFFFDDB0))
}

/** In light the ground is the darker tone; in dark the sheet is lighter than what it lies on. */
internal fun tonesOf(scheme: ColorScheme, dark: Boolean): Tones {
    val inset = if (dark) scheme.surfaceContainerHigh else scheme.surfaceContainer
    val amber = if (dark) Amber.night else Amber.day
    val meter = { fill: Color, on: Color, mark: Color -> MeterColors(fill, lerp(on, fill, Mix.TRACK), mark, on) }
    val block = { container: Color, content: Color, fill: Color ->
        BlockColors(container, content, lerp(content, container, Mix.MUTED), meter(fill, container, content))
    }
    return Tones(
        ground = if (dark) scheme.surface else scheme.surfaceContainer,
        sheet = if (dark) scheme.surfaceContainerLow else scheme.surfaceContainerLowest,
        inset = inset,
        stale = amber.first,
        staleContainer = amber.second,
        onStaleContainer = amber.third,
        meter = meter(scheme.primary, inset, scheme.onSurfaceVariant),
        criticalMeter = meter(scheme.error, inset, scheme.onSurfaceVariant),
        lead = block(scheme.primaryContainer, scheme.onPrimaryContainer, scheme.primary),
        criticalLead = block(scheme.errorContainer, scheme.onErrorContainer, scheme.error),
        ramp = Mix.RAMP.map { lerp(scheme.primary, inset, it) },
    )
}

internal val LightScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF3D4CB8),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDFE2FF),
    onPrimaryContainer = Color(0xFF17206B),
    secondary = Color(0xFF474D70),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD3D8F5),
    onSecondaryContainer = Color(0xFF2A3054),
    error = Color(0xFFBA1F18),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD5),
    onErrorContainer = Color(0xFF5B0A06),
    background = Color.White,
    onBackground = Color(0xFF15161D),
    surface = Color.White,
    onSurface = Color(0xFF15161D),
    surfaceVariant = Color(0xFFECEDF5),
    onSurfaceVariant = Color(0xFF545867),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF5F6FB),
    surfaceContainer = Color(0xFFECEDF5),
    surfaceContainerHigh = Color(0xFFE5E7F1),
    surfaceContainerHighest = Color(0xFFDEE0EC),
    outline = Color(0xFF737788),
    outlineVariant = Color(0xFFCBCEDD),
)

internal val DarkScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFFBBC3FF),
    onPrimary = Color(0xFF1C2670),
    primaryContainer = Color(0xFF333E8F),
    onPrimaryContainer = Color(0xFFE4E7FF),
    secondary = Color(0xFFC4C8E2),
    onSecondary = Color(0xFF2C3250),
    secondaryContainer = Color(0xFF3A4062),
    onSecondaryContainer = Color(0xFFDFE2F8),
    error = Color(0xFFFF897C),
    onError = Color(0xFF4A0804),
    errorContainer = Color(0xFF7E1A13),
    onErrorContainer = Color(0xFFFFDAD5),
    background = Color(0xFF0F1016),
    onBackground = Color(0xFFE9EAF2),
    surface = Color(0xFF0F1016),
    onSurface = Color(0xFFE9EAF2),
    surfaceVariant = Color(0xFF272A36),
    onSurfaceVariant = Color(0xFFB1B5C6),
    surfaceContainerLowest = Color(0xFF0A0B10),
    surfaceContainerLow = Color(0xFF1A1C25),
    surfaceContainer = Color(0xFF20222D),
    surfaceContainerHigh = Color(0xFF272A36),
    surfaceContainerHighest = Color(0xFF323542),
    outline = Color(0xFF8D91A3),
    outlineVariant = Color(0xFF434656),
)

internal val LightTones: Tones = tonesOf(LightScheme, dark = false)
internal val DarkTones: Tones = tonesOf(DarkScheme, dark = true)

internal val LocalTones = staticCompositionLocalOf { LightTones }
