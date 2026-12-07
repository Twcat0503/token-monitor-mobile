package tokenmonitor.mobile.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Roles Material's scheme has no slot for. The shell is the departure-board navy behind the app bar and the
 * board; the hand is the one signal red, bright enough to read on the shell; stale is the amber for devices
 * and data that stopped updating.
 */
@Immutable
data class StationColors(
    val shell: Color,
    val onShell: Color,
    val onShellMuted: Color,
    val shellTrack: Color,
    val hand: Color,
    val critical: Color,
    val stale: Color,
    val meterTrack: Color,
    val meterFill: Color,
    val hairline: Color,
    /** The lightest step of the token composition ramp, between the outline grey and the meter track. */
    val paleInk: Color,
)

private val Navy = Color(0xFF1F2A6B)
private val NavyNight = Color(0xFF1A2359)
private val Ink = Color(0xFF111216)
private val Paper = Color(0xFFFFFFFF)
private val Night = Color(0xFF0D0E12)
private val NightInk = Color(0xFFEEEFF2)

internal val LightStation = StationColors(
    shell = Navy,
    onShell = Paper,
    onShellMuted = Color(0xFFB9C1E8),
    shellTrack = Color(0xFF3A4690),
    hand = Color(0xFFFF4B3E),
    critical = Color(0xFFC8201A),
    stale = Color(0xFFA35200),
    meterTrack = Color(0xFFE4E6EB),
    meterFill = Ink,
    hairline = Color(0xFFDADCE2),
    paleInk = Color(0xFFB9BDC7),
)

internal val DarkStation = StationColors(
    shell = NavyNight,
    onShell = Paper,
    onShellMuted = Color(0xFFAEB6E0),
    shellTrack = Color(0xFF323D80),
    hand = Color(0xFFFF5A4E),
    critical = Color(0xFFFF6A5E),
    stale = Color(0xFFF2A93B),
    meterTrack = Color(0xFF2A2D35),
    meterFill = NightInk,
    hairline = Color(0xFF2B2E36),
    paleInk = Color(0xFF484C57),
)

internal val LightScheme: ColorScheme = lightColorScheme(
    primary = Navy,
    onPrimary = Paper,
    primaryContainer = Color(0xFFDDE1F3),
    onPrimaryContainer = Color(0xFF121A4A),
    secondary = Color(0xFF3B3F4C),
    onSecondary = Paper,
    secondaryContainer = Color(0xFFE2E5F2),
    onSecondaryContainer = Navy,
    error = LightStation.critical,
    onError = Paper,
    errorContainer = Color(0xFFFBE3E1),
    onErrorContainer = Color(0xFF5C0B07),
    background = Paper,
    onBackground = Ink,
    surface = Paper,
    onSurface = Ink,
    surfaceVariant = Color(0xFFF1F2F5),
    onSurfaceVariant = Color(0xFF555A66),
    surfaceContainerLowest = Paper,
    surfaceContainerLow = Color(0xFFF7F8FA),
    surfaceContainer = Color(0xFFF1F2F5),
    surfaceContainerHigh = Color(0xFFEBECF0),
    surfaceContainerHighest = Color(0xFFE4E6EB),
    outline = Color(0xFF8A8F9C),
    outlineVariant = LightStation.hairline,
)

internal val DarkScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFFB4BDF2),
    onPrimary = Color(0xFF121A4A),
    primaryContainer = Color(0xFF2A3478),
    onPrimaryContainer = Color(0xFFDDE1F3),
    secondary = Color(0xFFC3C6D2),
    onSecondary = Color(0xFF22252E),
    secondaryContainer = Color(0xFF2A3156),
    onSecondaryContainer = Color(0xFFDDE1F3),
    error = DarkStation.critical,
    onError = Color(0xFF3D0603),
    errorContainer = Color(0xFF5C0B07),
    onErrorContainer = Color(0xFFFBE3E1),
    background = Night,
    onBackground = NightInk,
    surface = Night,
    onSurface = NightInk,
    surfaceVariant = Color(0xFF1C1E24),
    onSurfaceVariant = Color(0xFFA6AAB5),
    surfaceContainerLowest = Color(0xFF08090C),
    surfaceContainerLow = Color(0xFF14161B),
    surfaceContainer = Color(0xFF181A20),
    surfaceContainerHigh = Color(0xFF1F2128),
    surfaceContainerHighest = Color(0xFF262830),
    outline = Color(0xFF6E7380),
    outlineVariant = DarkStation.hairline,
)

val LocalStationColors = staticCompositionLocalOf { LightStation }
