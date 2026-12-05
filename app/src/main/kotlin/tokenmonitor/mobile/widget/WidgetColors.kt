package tokenmonitor.mobile.widget

import androidx.glance.color.ColorProvider
import androidx.glance.unit.ColorProvider
import tokenmonitor.mobile.ui.theme.DarkScheme
import tokenmonitor.mobile.ui.theme.DarkStation
import tokenmonitor.mobile.ui.theme.LightScheme
import tokenmonitor.mobile.ui.theme.LightStation

/**
 * The app's Station Clock roles as fixed day / night pairs. Glance's default theme follows the wallpaper, and the
 * palette is fixed (DESIGN.md), so widgets take their colors from here instead.
 */
internal object WidgetColors {
    val shell: ColorProvider = ColorProvider(day = LightStation.shell, night = DarkStation.shell)
    val onShell: ColorProvider = ColorProvider(day = LightStation.onShell, night = DarkStation.onShell)
    val onShellMuted: ColorProvider = ColorProvider(day = LightStation.onShellMuted, night = DarkStation.onShellMuted)
    val shellTrack: ColorProvider = ColorProvider(day = LightStation.shellTrack, night = DarkStation.shellTrack)
    val hand: ColorProvider = ColorProvider(day = LightStation.hand, night = DarkStation.hand)

    /** The night theme's amber in both themes: the day amber fails contrast on navy (user-approved exception). */
    val staleOnShell: ColorProvider = ColorProvider(day = DarkStation.stale, night = DarkStation.stale)

    val paper: ColorProvider = ColorProvider(day = LightScheme.surface, night = DarkScheme.surface)
    val ink: ColorProvider = ColorProvider(day = LightScheme.onSurface, night = DarkScheme.onSurface)
    val inkMuted: ColorProvider = ColorProvider(day = LightScheme.onSurfaceVariant, night = DarkScheme.onSurfaceVariant)
    val hairline: ColorProvider = ColorProvider(day = LightStation.hairline, night = DarkStation.hairline)
    val critical: ColorProvider = ColorProvider(day = LightStation.critical, night = DarkStation.critical)
    val stale: ColorProvider = ColorProvider(day = LightStation.stale, night = DarkStation.stale)

    val boardMeter = MeterColors(track = shellTrack, fill = onShell, hand = hand)

    /** A healthy row: ink fill and an outline-grey hand, as on the app's departure rows. */
    val rowMeter = MeterColors(
        track = ColorProvider(day = LightStation.meterTrack, night = DarkStation.meterTrack),
        fill = ColorProvider(day = LightStation.meterFill, night = DarkStation.meterFill),
        hand = ColorProvider(day = LightScheme.outline, night = DarkScheme.outline),
    )

    val criticalRowMeter = rowMeter.copy(fill = critical, hand = critical)
}
