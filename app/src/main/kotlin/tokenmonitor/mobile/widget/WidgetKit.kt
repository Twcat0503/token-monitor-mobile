package tokenmonitor.mobile.widget

import android.content.Context
import android.os.Build
import android.util.TypedValue
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider

/**
 * Widget numeral steps, settled from emulator captures of a 4-column launcher (2×2 ≈ 180×210 dp, 2×1 ≈ 180×100
 * dp): a board's figure, the figure of a one-row widget or a strip, the figure when even that does not fit, and
 * captions.
 */
internal object WidgetText {
    val HERO: TextUnit = 48.sp
    val COMPACT: TextUnit = 36.sp
    val STRIP: TextUnit = 22.sp
    val CAPTION: TextUnit = 14.sp

    /** The widest figure, so optional text beside it does not come and go as the share changes. */
    const val WIDEST_FIGURE = "100%"

    /** A message shows its body when there is room for a two-line title, a gap and one body line. */
    const val MESSAGE_LINES = 3.5f
}

internal object WidgetSpace {
    val PADDING: Dp = 16.dp
    val SHORT_PADDING: Dp = 12.dp
    val MARK_GAP: Dp = 8.dp
    val STAMP_GAP: Dp = 6.dp
    val TEXT_GAP: Dp = 16.dp
}

internal object WidgetMarks {
    val SQUARE: Dp = 8.dp
    val HAND: Dp = 2.dp
    val ROW_METER: Dp = 4.dp

    /** Centres a square beside a figure on the digits rather than on the line box, which sits higher. */
    val FIGURE_SQUARE_DROP: Dp = 2.dp
}

/** A meter's full height: the bar plus the hand overhanging it above and below. */
internal fun meterHeight(bar: Dp): Dp = bar + overhang(bar) * 2

private fun overhang(bar: Dp): Dp = bar / 2 + 2.dp

/**
 * Glance can neither measure text nor shrink it to fit, so layouts estimate. Sizes go through the platform's sp
 * conversion, which from Android 14 on scales large text less than small text. Widths add up Roboto's advance per
 * kind of character, rounded up, so the estimate errs towards a short form instead of an ellipsis; [medium] text
 * (figures, times, titles) is a little wider than regular.
 */
internal class TextFit(context: Context) {
    private val metrics = context.resources.displayMetrics
    private val cjk = context.resources.configuration.locales[0].language in CJK_LANGUAGES

    /**
     * A line containing Chinese, Japanese or Korean takes the taller line spacing of the fallback CJK font. Only
     * captions carry words; figures are digits, so they keep Roboto's spacing in every language.
     */
    fun line(size: TextUnit): Dp =
        (textDp(size) * (if (cjk && size == WidgetText.CAPTION) CJK_LINE_HEIGHT else LINE_HEIGHT)).dp

    fun width(text: String, size: TextUnit, medium: Boolean = false): Dp =
        (ems(text) * textDp(size) * (if (medium) MEDIUM else 1f)).dp

    /** From the baseline down to the bottom of the line box, which is how far a smaller text beside it must rise. */
    fun descent(size: TextUnit): Dp = (textDp(size) * DESCENT).dp

    fun fits(text: String, size: TextUnit, width: Dp, medium: Boolean = false): Boolean =
        width(text, size, medium) <= width

    /** The first text that fits [width]; otherwise the last one, which is then cut with an ellipsis. */
    fun pick(width: Dp, size: TextUnit, vararg texts: String, medium: Boolean = false): String =
        texts.firstOrNull { fits(it, size, width, medium) } ?: texts.last()

    private fun textDp(size: TextUnit): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, size.value, metrics) / metrics.density

    private fun ems(text: String): Float = text.sumOf(::em).toFloat()

    private fun em(char: Char): Double = when {
        char.isWhitespace() -> SPACE_EM
        char.code >= CJK_START -> CJK_EM
        char in WIDE -> WIDE_EM
        char.isDigit() -> DIGIT_EM
        char.isUpperCase() -> UPPER_EM
        char.isLowerCase() -> LOWER_EM
        char in NARROW -> NARROW_EM
        char == '%' -> PERCENT_EM
        char == '—' -> DASH_EM
        else -> OTHER_EM
    }

    private companion object {
        /** Measured on the emulator for 14 sp and 48 sp system sans with font padding: 1.33–1.34. */
        const val LINE_HEIGHT = 1.34f

        /** Measured 1.43 for zh-TW captions at font scale 1.3 on the emulator; rounded up. */
        const val CJK_LINE_HEIGHT = 1.46f
        val CJK_LANGUAGES = setOf("zh", "ja", "ko")

        /** Roboto's descent with font padding; lines "left" up with the 48 sp figure's baseline on the emulator. */
        const val DESCENT = 0.271f

        /** Roboto Medium runs about 3% wider than Regular; rounded up. */
        const val MEDIUM = 1.04f

        const val SPACE_EM = 0.28
        const val CJK_EM = 1.0
        const val CJK_START = 0x2E80
        const val WIDE = "MWmw"
        const val WIDE_EM = 0.9
        const val DIGIT_EM = 0.57
        const val UPPER_EM = 0.68
        const val LOWER_EM = 0.53
        const val NARROW = ".,:;'!|·"
        const val NARROW_EM = 0.28
        const val PERCENT_EM = 0.76
        const val DASH_EM = 0.9
        const val OTHER_EM = 0.6
    }
}

/** The launcher's own widget radius from Android 12 on; older launchers draw widgets square. */
internal fun systemCorners(): GlanceModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    GlanceModifier.cornerRadius(android.R.dimen.system_app_widget_background_radius)
} else {
    GlanceModifier
}

/** The colours of a meter on its ground: the empty track, the fill (share left) and the hand (time left). */
internal data class MeterColors(val track: ColorProvider, val fill: ColorProvider, val hand: ColorProvider)

/** Fill is the share left, the hand the share of window time left, as on the app's meters. */
@Composable
internal fun Meter(remaining: Double?, timeLeft: Double?, width: Dp, bar: Dp, colors: MeterColors) {
    Box(GlanceModifier.width(width).height(meterHeight(bar))) {
        Column {
            Spacer(GlanceModifier.height(overhang(bar)))
            Row(GlanceModifier.width(width).height(bar).background(colors.track)) {
                val fill = width * (remaining ?: 0.0).toFloat()
                if (fill >= 1.dp) Box(GlanceModifier.width(fill).fillMaxHeight().background(colors.fill)) {}
            }
        }
        timeLeft?.let { left ->
            Row(GlanceModifier.fillMaxHeight()) {
                Spacer(GlanceModifier.width((width * left.toFloat()).coerceIn(0.dp, width - WidgetMarks.HAND)))
                Box(GlanceModifier.width(WidgetMarks.HAND).fillMaxHeight().background(colors.hand)) {}
            }
        }
    }
}

@Composable
internal fun Caption(
    text: String,
    color: ColorProvider,
    modifier: GlanceModifier = GlanceModifier,
    align: TextAlign = TextAlign.Start,
) {
    Text(text, modifier = modifier, style = widgetStyle(color, WidgetText.CAPTION, align = align), maxLines = 1)
}

@Composable
internal fun Square(color: ColorProvider, modifier: GlanceModifier = GlanceModifier) {
    Box(modifier) { Box(GlanceModifier.size(WidgetMarks.SQUARE).background(color)) {} }
}

internal fun widgetStyle(
    color: ColorProvider,
    size: TextUnit,
    weight: FontWeight = FontWeight.Normal,
    align: TextAlign = TextAlign.Start,
) = TextStyle(color = color, fontSize = size, fontWeight = weight, textAlign = align)

/** The whole widget: its ground, the system corners, one TalkBack sentence and one tap target. */
internal fun widgetRoot(ground: ColorProvider, description: String, onTap: Action): GlanceModifier = GlanceModifier
    .fillMaxSize()
    .appWidgetBackground()
    .background(ground)
    .then(systemCorners())
    .semantics { contentDescription = description }
    .clickable(onTap)

/**
 * A state without figures filling [size]: the title, and the line saying what to do when two title lines and one
 * body line fit.
 */
@Composable
internal fun SizedMessage(
    title: String,
    body: String,
    size: DpSize,
    titleColor: ColorProvider,
    bodyColor: ColorProvider,
) {
    val fit = TextFit(LocalContext.current)
    val showBody = size.height - WidgetSpace.PADDING * 2 >= fit.line(WidgetText.CAPTION) * WidgetText.MESSAGE_LINES
    val padding = if (showBody) WidgetSpace.PADDING else WidgetSpace.SHORT_PADDING
    Box(
        GlanceModifier.fillMaxSize().padding(padding),
        contentAlignment = if (showBody) Alignment.TopStart else Alignment.CenterStart,
    ) {
        Column {
            Text(title, style = widgetStyle(titleColor, WidgetText.CAPTION, FontWeight.Medium), maxLines = 2)
            if (showBody) {
                Spacer(GlanceModifier.height(4.dp))
                Text(body, style = widgetStyle(bodyColor, WidgetText.CAPTION), maxLines = 3)
            }
        }
    }
}

@Composable
internal fun Hairline(color: ColorProvider = WidgetColors.hairline) {
    Box(GlanceModifier.fillMaxWidth().height(1.dp).background(color)) {}
}

/** "as of 21:14" or the sample mark; amber with its square once the data is older than the hub's threshold. */
@Composable
internal fun StampLine(text: String, stale: Boolean, muted: ColorProvider, amber: ColorProvider) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (stale) {
            Square(amber)
            Spacer(GlanceModifier.width(WidgetSpace.STAMP_GAP))
        }
        Caption(text, if (stale) amber else muted)
    }
}

/** The width [StampLine] takes for [text]. */
internal fun stampWidth(text: String, stale: Boolean, fit: TextFit): Dp =
    fit.width(text, WidgetText.CAPTION) + if (stale) WidgetMarks.SQUARE + WidgetSpace.STAMP_GAP else 0.dp
