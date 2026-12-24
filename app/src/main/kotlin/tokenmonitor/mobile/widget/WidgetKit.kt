package tokenmonitor.mobile.widget

import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Build
import android.text.StaticLayout
import android.text.TextPaint
import android.util.TypedValue
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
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
import tokenmonitor.mobile.R
import kotlin.math.ceil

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
    /** The sign of a window that is almost used up, or of data that stopped arriving. */
    val SIGN: Dp = 14.dp
    val ROW_METER: Dp = 6.dp

    /** Between a meter's fill and its track. */
    val METER_GAP: Dp = 2.dp

    /** The time mark's part of the meter's thickness, as on the app's meters. */
    const val TIME_MARK = 0.42f

    /** Centres a sign beside a figure on the digits rather than on the line box, which sits higher. */
    val FIGURE_SIGN_DROP: Dp = 2.dp
}

/**
 * Glance can neither measure text nor shrink it to fit, so layouts measure ahead with the paint the launcher's text
 * views end up with: the device's default family (Glance's text appearances inherit `TextAppearance.DeviceDefault`)
 * at weight 400, or 500 for [medium] text, through the platform's sp conversion, which from Android 14 on scales
 * large text less than small text. Text is never measured smaller than at the default font size, because a launcher
 * may draw widgets at that size whatever the setting (ColorOS 17 did with font size 0.9). Widths round up with a
 * small margin, so a tight fit picks the shorter form instead of an ellipsis.
 */
internal class TextFit(context: Context) {
    private val metrics = context.resources.displayMetrics
    private val cjk = context.resources.configuration.locales[0].language in CJK_LANGUAGES
    private val regular = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = deviceTypeface(context, medium = false) }
    private val medium = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = deviceTypeface(context, medium = true) }
    private val lines = HashMap<TextUnit, Dp>()

    /**
     * A caption line in Chinese, Japanese or Korean takes the line spacing of the font that draws those characters,
     * as text views do; figures are digits in every language.
     */
    fun line(size: TextUnit): Dp = lines.getOrPut(size) {
        val sample = if (cjk && size == WidgetText.CAPTION) CJK_SAMPLE else LATIN_SAMPLE
        val builder = StaticLayout.Builder.obtain(sample, 0, sample.length, sized(regular, size), LAYOUT_WIDTH)
            .setIncludePad(true)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) builder.setUseLineSpacingFromFallbacks(true)
        toDp(builder.build().height.toFloat())
    }

    fun width(text: String, size: TextUnit, medium: Boolean = false): Dp =
        toDp(ceil(sized(if (medium) this.medium else regular, size).measureText(text)) * WIDTH_MARGIN)

    /** From the baseline down to the bottom of the line box, which is how far a smaller text beside it must rise. */
    fun descent(size: TextUnit): Dp = toDp(sized(regular, size).fontMetrics.bottom)

    fun fits(text: String, size: TextUnit, width: Dp, medium: Boolean = false): Boolean =
        width(text, size, medium) <= width

    /** The first text that fits [width]; otherwise the last one, which is then cut with an ellipsis. */
    fun pick(width: Dp, size: TextUnit, vararg texts: String, medium: Boolean = false): String =
        texts.firstOrNull { fits(it, size, width, medium) } ?: texts.last()

    private fun sized(paint: TextPaint, size: TextUnit): TextPaint = paint.apply {
        val scaled = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, size.value, metrics)
        textSize = maxOf(scaled, size.value * metrics.density)
    }

    private fun toDp(px: Float): Dp = (px / metrics.density).dp

    private companion object {
        val CJK_LANGUAGES = setOf("zh", "ja", "ko")
        const val CJK_SAMPLE = "今天 0:00"
        const val LATIN_SAMPLE = "0:00 Ag"
        const val LAYOUT_WIDTH = 100_000
        const val WIDTH_MARGIN = 1.02f
        const val MEDIUM_WEIGHT = 500

        /** Glance's text appearances: the device default family, weight 500 from Android 10 on and bold before. */
        fun deviceTypeface(context: Context, medium: Boolean): Typeface {
            val attributes = context.obtainStyledAttributes(
                android.R.style.TextAppearance_DeviceDefault,
                intArrayOf(android.R.attr.fontFamily),
            )
            val family = try {
                attributes.getString(0)
            } finally {
                attributes.recycle()
            }
            val base = Typeface.create(family, Typeface.NORMAL)
            return when {
                !medium -> base
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> Typeface.create(base, MEDIUM_WEIGHT, false)
                else -> Typeface.create(base, Typeface.BOLD)
            }
        }
    }
}

/** The launcher's own widget radius from Android 12 on; older launchers draw widgets square. */
internal fun systemCorners(): GlanceModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    GlanceModifier.cornerRadius(android.R.dimen.system_app_widget_background_radius)
} else {
    GlanceModifier
}

/** A shape filled with [color]; Glance rounds corners by itself only from Android 12 on. */
internal fun GlanceModifier.filled(shape: Int, color: ColorProvider): GlanceModifier =
    background(ImageProvider(shape), colorFilter = ColorFilter.tint(color))

/** What is left, the rest, and a dot at the share of window time left, as on the app's meters. */
@Composable
internal fun Meter(remaining: Double?, timeLeft: Double?, width: Dp, bar: Dp, colors: WidgetMeter) {
    // Large text can leave less than a dot of the row for it.
    if (width < bar) return
    val share = (remaining ?: 0.0).toFloat()
    // A thin fill still ends in a round cap, so 1 % reads as a dot and not as nothing.
    val fill = if (share > 0f) (width * share).coerceIn(bar, width) else 0.dp
    Box(GlanceModifier.width(width).height(bar)) {
        Row(GlanceModifier.width(width).height(bar)) {
            if (fill > 0.dp) {
                Box(GlanceModifier.width(fill).fillMaxHeight().filled(R.drawable.widget_pill, colors.fill)) {}
                Spacer(GlanceModifier.width(minOf(WidgetMarks.METER_GAP, width - fill)))
            }
            val rest = width - fill - if (fill > 0.dp) WidgetMarks.METER_GAP else 0.dp
            if (rest >= 1.dp) {
                Box(GlanceModifier.width(rest).fillMaxHeight().filled(R.drawable.widget_pill, colors.track)) {}
            }
        }
        timeLeft?.let { left ->
            val dot = bar * WidgetMarks.TIME_MARK
            val start = (width * left.toFloat() - dot / 2).coerceIn(bar / 2 - dot / 2, width - bar / 2 - dot / 2)
            val color = if (start + dot <= fill) colors.markOnFill else colors.mark
            Row(GlanceModifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                Spacer(GlanceModifier.width(start))
                Box(GlanceModifier.size(dot).filled(R.drawable.widget_pill, color)) {}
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

/** The sign that something needs a look; what it is stands beside it in words, or in the widget's description. */
@Composable
internal fun Sign(color: ColorProvider, modifier: GlanceModifier = GlanceModifier) {
    Box(modifier) {
        Image(
            ImageProvider(R.drawable.ic_critical),
            contentDescription = null,
            modifier = GlanceModifier.size(WidgetMarks.SIGN),
            colorFilter = ColorFilter.tint(color),
        )
    }
}

internal fun widgetStyle(
    color: ColorProvider,
    size: TextUnit,
    weight: FontWeight = FontWeight.Normal,
    align: TextAlign = TextAlign.Start,
) = TextStyle(color = color, fontSize = size, fontWeight = weight, textAlign = align)

/** The whole widget: its ground, the system corners, one TalkBack sentence and one tap target. */
internal fun widgetRoot(ground: WidgetGround, description: String, onTap: Action): GlanceModifier = GlanceModifier
    .fillMaxSize()
    .appWidgetBackground()
    .background(ground.container)
    .then(systemCorners())
    .semantics { contentDescription = description }
    .clickable(onTap)

/**
 * A state without figures filling [size]: the title, and the line saying what to do when two title lines and one
 * body line fit.
 */
@Composable
internal fun SizedMessage(title: String, body: String, size: DpSize, ground: WidgetGround) {
    val fit = TextFit(LocalContext.current)
    val showBody = size.height - WidgetSpace.PADDING * 2 >= fit.line(WidgetText.CAPTION) * WidgetText.MESSAGE_LINES
    val padding = if (showBody) WidgetSpace.PADDING else WidgetSpace.SHORT_PADDING
    Box(
        GlanceModifier.fillMaxSize().padding(padding),
        contentAlignment = if (showBody) Alignment.TopStart else Alignment.CenterStart,
    ) {
        Column {
            Text(title, style = widgetStyle(ground.ink, WidgetText.CAPTION, FontWeight.Medium), maxLines = 2)
            if (showBody) {
                Spacer(GlanceModifier.height(4.dp))
                Text(body, style = widgetStyle(ground.muted, WidgetText.CAPTION), maxLines = 3)
            }
        }
    }
}

/** "as of 21:14" or the sample mark; amber with its sign once the data is older than the hub's threshold. */
@Composable
internal fun StampLine(text: String, stale: Boolean, ground: WidgetGround) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (stale) {
            Sign(ground.amber)
            Spacer(GlanceModifier.width(WidgetSpace.STAMP_GAP))
        }
        Caption(text, if (stale) ground.amber else ground.muted)
    }
}

/** The width [StampLine] takes for [text]. */
internal fun stampWidth(text: String, stale: Boolean, fit: TextFit): Dp =
    fit.width(text, WidgetText.CAPTION) + if (stale) WidgetMarks.SIGN + WidgetSpace.STAMP_GAP else 0.dp
