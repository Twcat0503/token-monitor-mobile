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
import androidx.glance.LocalSize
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
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider

/**
 * Widget numeral steps, settled from emulator captures of a 4-column launcher (2×2 ≈ 180×210 dp, 2×1 ≈ 180×100
 * dp): the board's figure, the figure of a one-row widget, the figure when even that does not fit, and captions.
 */
private object Type {
    val HERO: TextUnit = 48.sp
    val COMPACT: TextUnit = 36.sp
    val STRIP: TextUnit = 22.sp
    val CAPTION: TextUnit = 14.sp

    /** The widest figure, so optional text beside it does not come and go as the share changes. */
    const val WIDEST_FIGURE = "100%"

    /** A message shows its body when there is room for a two-line title, a gap and one body line. */
    const val MESSAGE_LINES = 3.5f
}

private object Space {
    val PADDING: Dp = 16.dp
    val SHORT_PADDING: Dp = 12.dp
    val MARK_GAP: Dp = 8.dp
    val STAMP_GAP: Dp = 6.dp
    val TEXT_GAP: Dp = 16.dp
    val IDENTITY_GAP: Dp = 8.dp
    val ABOVE_BOARD_METER: Dp = 4.dp
    val BELOW_BOARD_METER: Dp = 8.dp
    val ABOVE_COMPACT_METER: Dp = 6.dp

    /** A one-row widget at least this wide puts the reset time beside the figure and the meter underneath. */
    val WIDE_MIN_WIDTH: Dp = 240.dp
}

private object Marks {
    val SQUARE: Dp = 8.dp
    val HAND: Dp = 2.dp
    val BOARD_METER: Dp = 10.dp
    val COMPACT_METER: Dp = 4.dp

    /** Centres a square beside the figure on the digits rather than on the line box, which sits higher. */
    val FIGURE_SQUARE_DROP: Dp = 2.dp
}

private fun meterHeight(bar: Dp): Dp = bar + overhang(bar) * 2

private fun overhang(bar: Dp): Dp = bar / 2 + 2.dp

/**
 * Glance can neither measure text nor shrink it to fit, so the layout estimates. Sizes go through the platform's
 * sp conversion, which from Android 14 on scales large text less than small text; widths count a little more
 * than Roboto's average per character, so the estimate errs towards the short form instead of an ellipsis.
 */
private class TextFit(context: Context) {
    private val metrics = context.resources.displayMetrics

    fun line(size: TextUnit): Dp = (textDp(size) * LINE_HEIGHT).dp

    fun width(text: String, size: TextUnit): Dp = (ems(text) * textDp(size)).dp

    /** From the baseline down to the bottom of the line box, which is how far a smaller text beside it must rise. */
    fun descent(size: TextUnit): Dp = (textDp(size) * DESCENT).dp

    fun fits(text: String, size: TextUnit, width: Dp): Boolean = width(text, size) <= width

    /** The first text that fits [width]; otherwise the last one, which is then cut with an ellipsis. */
    fun pick(width: Dp, size: TextUnit, vararg texts: String): String =
        texts.firstOrNull { fits(it, size, width) } ?: texts.last()

    private fun textDp(size: TextUnit): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, size.value, metrics) / metrics.density

    private fun ems(text: String): Float = text.sumOf { char ->
        when {
            char.isWhitespace() -> SPACE_EM
            char.code >= CJK_START -> CJK_EM
            else -> LATIN_EM
        }
    }.toFloat()

    private companion object {
        /** Measured on the emulator for 14 sp and 48 sp system sans with font padding: 1.33–1.34. */
        const val LINE_HEIGHT = 1.34f

        /** Roboto's descent with font padding; lines "left" up with the 48 sp figure's baseline on the emulator. */
        const val DESCENT = 0.271f

        /** Measured about 0.53 em a character for reset and stamp texts. */
        const val LATIN_EM = 0.55
        const val SPACE_EM = 0.28
        const val CJK_EM = 1.0
        const val CJK_START = 0x2E80
    }
}

/** Which arrangement fits the widget's current size, and the texts chosen for it. */
private sealed interface Layout {
    val padding: Dp

    /** [leftDrop] lifts the caption-size "left" from the bottom of the figure's line to its baseline. */
    data class Board(
        val figure: TextUnit,
        val identity: String?,
        val left: String?,
        val leftDrop: Dp,
        val reset: String,
        val oneRow: Boolean,
    ) : Layout {
        override val padding = Space.PADDING
    }

    /** [second]: the line under the figure when narrow, or the reset time beside it when [wide]. */
    data class Compact(val figure: TextUnit, val wide: Boolean, val second: String, val stamp: Boolean) : Layout {
        override val padding = Space.SHORT_PADDING
    }

    data class Strip(val reset: String?) : Layout {
        override val padding = Space.SHORT_PADDING
    }
}

/** Which window it is outranks a large figure, so the board steps its figure down before it drops the identity. */
private fun layoutFor(view: SingleWindowView.Window, size: DpSize, fit: TextFit): Layout =
    board(view, size, fit, Type.HERO, identity = true)
        ?: board(view, size, fit, Type.COMPACT, identity = true)
        ?: board(view, size, fit, Type.HERO, identity = false)
        ?: compact(view, size, fit, Type.COMPACT)
        ?: compact(view, size, fit, Type.STRIP)
        ?: strip(view, size, fit)

private fun board(
    view: SingleWindowView.Window,
    size: DpSize,
    fit: TextFit,
    figure: TextUnit,
    identity: Boolean,
): Layout.Board? {
    val width = size.width - Space.PADDING * 2
    val height = size.height - Space.PADDING * 2
    val reset = fit.pick(width, Type.CAPTION, view.resetLine, view.resetShort)
    val oneRow = view.stamp == null ||
        fit.width(reset, Type.CAPTION) + Space.TEXT_GAP + stampWidth(view, fit) <= width
    val top = if (identity) fit.line(Type.CAPTION) + Space.IDENTITY_GAP else 0.dp
    val body = top + fit.line(figure) + Space.ABOVE_BOARD_METER + meterHeight(Marks.BOARD_METER) +
        Space.BELOW_BOARD_METER + fit.line(Type.CAPTION) * (if (oneRow) 1 else 2)
    if (body > height) return null
    val identityText = if (identity) {
        val withPlan = view.plan?.let { "${view.identity} · $it" }
        fit.pick(width, Type.CAPTION, *listOfNotNull(withPlan, view.identity).toTypedArray())
    } else {
        null
    }
    val left = view.leftLabel?.takeIf {
        figureWidth(Type.WIDEST_FIGURE, view, figure, fit) + Space.MARK_GAP + fit.width(it, Type.CAPTION) <= width
    }
    val leftDrop = fit.descent(figure) - fit.descent(Type.CAPTION)
    return Layout.Board(figure, identityText, left, leftDrop, reset, oneRow)
}

private fun compact(view: SingleWindowView.Window, size: DpSize, fit: TextFit, figure: TextUnit): Layout.Compact? {
    val width = size.width - Space.SHORT_PADDING * 2
    val height = size.height - Space.SHORT_PADDING * 2
    val caption = fit.line(Type.CAPTION)
    if (width < Space.WIDE_MIN_WIDTH) {
        val second = view.stamp?.takeIf { view.sample }
            ?: fit.pick(width, Type.CAPTION, view.resetLine, view.resetShort)
        val fits = fit.line(figure) + caption <= height &&
            figureWidth(Type.WIDEST_FIGURE, view, figure, fit, staleMark = true) <= width
        return Layout.Compact(figure, wide = false, second, stamp = false).takeIf { fits }
    }
    val meter = Space.ABOVE_COMPACT_METER + meterHeight(Marks.COMPACT_METER)
    val stamp = view.stamp != null && maxOf(fit.line(figure), caption * 2) + meter <= height
    if (!stamp && maxOf(fit.line(figure), caption) + meter > height) return null
    val column = width - figureWidth(Type.WIDEST_FIGURE, view, figure, fit, staleMark = !stamp) - Space.TEXT_GAP
    val reset = fit.pick(column, Type.CAPTION, view.resetLine, view.resetShort)
    return Layout.Compact(figure, wide = true, reset, stamp)
}

private fun strip(view: SingleWindowView.Window, size: DpSize, fit: TextFit): Layout.Strip {
    val width = size.width - Space.SHORT_PADDING * 2
    val room = width - figureWidth(view.figure, view, Type.STRIP, fit, staleMark = true) - Space.MARK_GAP
    return Layout.Strip(view.resetShort.takeIf { fit.fits(it, Type.CAPTION, room) })
}

/** [staleMark]: where no stamp is shown, staleness rides on the figure as its amber square. */
private fun figureWidth(
    figure: String,
    view: SingleWindowView.Window,
    size: TextUnit,
    fit: TextFit,
    staleMark: Boolean = false,
): Dp {
    val critical = if (view.critical) Marks.SQUARE + Space.MARK_GAP else 0.dp
    val stale = if (staleMark && view.stale) Space.MARK_GAP + Marks.SQUARE else 0.dp
    return fit.width(figure, size) + critical + stale
}

private fun stampWidth(view: SingleWindowView.Window, fit: TextFit): Dp = view.stamp?.let {
    fit.width(it, Type.CAPTION) + if (view.stale) Marks.SQUARE + Space.STAMP_GAP else 0.dp
} ?: 0.dp

/** The navy board at widget scale: the whole widget is one tap target and one TalkBack sentence. */
@Composable
internal fun SingleWindowContent(view: SingleWindowView, onTap: Action) {
    val size = LocalSize.current
    val fit = TextFit(LocalContext.current)
    val layout = (view as? SingleWindowView.Window)?.let { layoutFor(it, size, fit) }
    val showBody = view is SingleWindowView.Message &&
        size.height - Space.PADDING * 2 >= fit.line(Type.CAPTION) * Type.MESSAGE_LINES
    val padding = layout?.padding ?: if (showBody) Space.PADDING else Space.SHORT_PADDING
    Box(
        GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(WidgetColors.shell)
            .then(systemCorners())
            .semantics { contentDescription = view.description }
            .clickable(onTap)
            .padding(padding),
        contentAlignment = if (layout is Layout.Board || showBody) Alignment.TopStart else Alignment.CenterStart,
    ) {
        val width = size.width - padding * 2
        when {
            view is SingleWindowView.Message -> Message(view, showBody)
            view is SingleWindowView.Window && layout is Layout.Board -> Board(view, layout, width)
            view is SingleWindowView.Window && layout is Layout.Compact -> Compact(view, layout, width)
            view is SingleWindowView.Window && layout is Layout.Strip -> Strip(view, layout)
        }
    }
}

/** The launcher's own widget radius from Android 12 on; older launchers draw widgets square. */
private fun systemCorners(): GlanceModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    GlanceModifier.cornerRadius(android.R.dimen.system_app_widget_background_radius)
} else {
    GlanceModifier
}

@Composable
private fun Message(view: SingleWindowView.Message, showBody: Boolean) {
    Column {
        Text(view.title, style = style(WidgetColors.onShell, Type.CAPTION, FontWeight.Medium), maxLines = 2)
        if (showBody) {
            Spacer(GlanceModifier.height(4.dp))
            Text(view.body, style = style(WidgetColors.onShellMuted, Type.CAPTION), maxLines = 3)
        }
    }
}

@Composable
private fun Board(view: SingleWindowView.Window, layout: Layout.Board, width: Dp) {
    Column(GlanceModifier.fillMaxSize()) {
        layout.identity?.let {
            Text(it, style = style(WidgetColors.onShell, Type.CAPTION, FontWeight.Medium), maxLines = 1)
        }
        Spacer(GlanceModifier.defaultWeight())
        Row(verticalAlignment = Alignment.Bottom) {
            Figure(view, layout.figure)
            layout.left?.let {
                Spacer(GlanceModifier.width(Space.MARK_GAP))
                Text(
                    it,
                    modifier = GlanceModifier.padding(bottom = layout.leftDrop),
                    style = style(WidgetColors.onShellMuted, Type.CAPTION),
                    maxLines = 1,
                )
            }
        }
        Spacer(GlanceModifier.height(Space.ABOVE_BOARD_METER))
        Meter(view, width, Marks.BOARD_METER)
        Spacer(GlanceModifier.height(Space.BELOW_BOARD_METER))
        if (layout.oneRow) {
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Caption(layout.reset)
                Spacer(GlanceModifier.defaultWeight())
                Stamp(view)
            }
        } else {
            Caption(layout.reset)
            Stamp(view)
        }
    }
}

/**
 * One cell row high. Narrow: the figure over the reset time (over the sample mark in sample mode, since sample
 * resets mean nothing). Wide: reset time and stamp beside the figure, and the meter across the bottom. Without the
 * stamp, staleness is reduced to its square after the figure.
 */
@Composable
private fun Compact(view: SingleWindowView.Window, layout: Layout.Compact, width: Dp) {
    Column(GlanceModifier.fillMaxWidth()) {
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Figure(view, layout.figure, staleMark = !layout.stamp)
            if (layout.wide) {
                Spacer(GlanceModifier.defaultWeight())
                if (layout.stamp) {
                    Column(horizontalAlignment = Alignment.End) {
                        Caption(layout.second)
                        Stamp(view)
                    }
                } else {
                    Caption(layout.second)
                }
            }
        }
        if (layout.wide) {
            Spacer(GlanceModifier.height(Space.ABOVE_COMPACT_METER))
            Meter(view, width, Marks.COMPACT_METER)
        } else {
            Caption(layout.second, if (view.sample) WidgetColors.onShellMuted else WidgetColors.onShell)
        }
    }
}

/** Shorter than one cell row (a landscape row or a small launcher grid): the figure and, if it fits, the reset. */
@Composable
private fun Strip(view: SingleWindowView.Window, layout: Layout.Strip) {
    Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Figure(view, Type.STRIP, staleMark = true)
        Spacer(GlanceModifier.defaultWeight())
        layout.reset?.let { Caption(it) }
    }
}

/** The critical square leads the figure; [staleMark] puts the stale square after it where no stamp is shown. */
@Composable
private fun Figure(view: SingleWindowView.Window, size: TextUnit, staleMark: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (view.critical) {
            Square(WidgetColors.hand, GlanceModifier.padding(top = Marks.FIGURE_SQUARE_DROP))
            Spacer(GlanceModifier.width(Space.MARK_GAP))
        }
        Text(view.figure, style = style(WidgetColors.onShell, size, FontWeight.Medium), maxLines = 1)
        if (staleMark && view.stale) {
            Spacer(GlanceModifier.width(Space.MARK_GAP))
            Square(WidgetColors.staleOnShell, GlanceModifier.padding(top = Marks.FIGURE_SQUARE_DROP))
        }
    }
}

/** Fill is the share left, the hand the share of window time left, as on the app's board. */
@Composable
private fun Meter(view: SingleWindowView.Window, width: Dp, bar: Dp) {
    Box(GlanceModifier.width(width).height(meterHeight(bar))) {
        Column {
            Spacer(GlanceModifier.height(overhang(bar)))
            Row(GlanceModifier.width(width).height(bar).background(WidgetColors.shellTrack)) {
                val fill = width * (view.remaining ?: 0.0).toFloat()
                if (fill >= 1.dp) Box(GlanceModifier.width(fill).fillMaxHeight().background(WidgetColors.onShell)) {}
            }
        }
        view.timeLeft?.let { left ->
            Row(GlanceModifier.fillMaxHeight()) {
                Spacer(GlanceModifier.width((width * left.toFloat()).coerceIn(0.dp, width - Marks.HAND)))
                Box(GlanceModifier.width(Marks.HAND).fillMaxHeight().background(WidgetColors.hand)) {}
            }
        }
    }
}

/** "as of 21:14", amber with a square once the data is older than the hub's threshold; "Sample data" in sample mode. */
@Composable
private fun Stamp(view: SingleWindowView.Window) {
    val stamp = view.stamp ?: return
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (view.stale) {
            Square(WidgetColors.staleOnShell)
            Spacer(GlanceModifier.width(Space.STAMP_GAP))
        }
        Caption(stamp, if (view.stale) WidgetColors.staleOnShell else WidgetColors.onShellMuted)
    }
}

@Composable
private fun Caption(text: String, color: ColorProvider = WidgetColors.onShell) {
    Text(text, style = style(color, Type.CAPTION), maxLines = 1)
}

@Composable
private fun Square(color: ColorProvider, modifier: GlanceModifier = GlanceModifier) {
    Box(modifier) { Box(GlanceModifier.size(Marks.SQUARE).background(color)) {} }
}

private fun style(color: ColorProvider, size: TextUnit, weight: FontWeight = FontWeight.Normal) =
    TextStyle(color = color, fontSize = size, fontWeight = weight)
