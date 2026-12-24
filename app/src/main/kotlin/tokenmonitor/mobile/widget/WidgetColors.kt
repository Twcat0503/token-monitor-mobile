package tokenmonitor.mobile.widget

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.glance.color.ColorProvider
import androidx.glance.unit.ColorProvider
import tokenmonitor.mobile.ui.theme.BlockColors
import tokenmonitor.mobile.ui.theme.DarkScheme
import tokenmonitor.mobile.ui.theme.DarkTones
import tokenmonitor.mobile.ui.theme.LightScheme
import tokenmonitor.mobile.ui.theme.LightTones
import tokenmonitor.mobile.ui.theme.MeterColors
import tokenmonitor.mobile.ui.theme.Tones

/** The colors of a meter on its ground, as on the app's meters: what is left, the rest, and the time mark on each. */
internal data class WidgetMeter(
    val fill: ColorProvider,
    val track: ColorProvider,
    val mark: ColorProvider,
    val markOnFill: ColorProvider,
)

/** A widget's ground and everything drawn on it. */
internal data class WidgetGround(
    val container: ColorProvider,
    val ink: ColorProvider,
    val muted: ColorProvider,
    /** Data that stopped arriving. */
    val amber: ColorProvider,
    val meter: WidgetMeter,
)

/**
 * The app's own palette as day / night pairs. Widgets keep it whatever the app's colors are set to: which color a
 * wallpaper gives is not known when a widget draws on the launcher, and red and amber have to read on it.
 */
internal object WidgetColors {
    /** One window as the Overview leads with it, and the same once the window is almost used up. */
    val lead = block { it.lead }
    val criticalLead = block { it.criticalLead }

    val sheet = WidgetGround(
        container = tone { it.sheet },
        ink = role { it.onSurface },
        muted = role { it.onSurfaceVariant },
        amber = tone { it.stale },
        meter = meter { it.meter },
    )

    /** The rows that stand on the sheet. */
    val inset: ColorProvider = tone { it.inset }
    val critical: ColorProvider = role { it.error }
    val criticalMeter = meter { it.criticalMeter }

    private fun tone(pick: (Tones) -> Color): ColorProvider =
        ColorProvider(day = pick(LightTones), night = pick(DarkTones))

    private fun role(pick: (ColorScheme) -> Color): ColorProvider =
        ColorProvider(day = pick(LightScheme), night = pick(DarkScheme))

    private fun meter(pick: (Tones) -> MeterColors) = WidgetMeter(
        fill = tone { pick(it).fill },
        track = tone { pick(it).track },
        mark = tone { pick(it).mark },
        markOnFill = tone { pick(it).markOnFill },
    )

    private fun block(pick: (Tones) -> BlockColors) = WidgetGround(
        container = tone { pick(it).container },
        ink = tone { pick(it).content },
        muted = tone { pick(it).muted },
        amber = tone { it.stale },
        meter = meter { pick(it).meter },
    )
}
