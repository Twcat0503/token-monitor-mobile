package tokenmonitor.mobile.widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text

private object Space {
    val IDENTITY_GAP: Dp = 8.dp
    val ABOVE_BOARD_METER: Dp = 8.dp
    val BELOW_BOARD_METER: Dp = 12.dp
    val ABOVE_COMPACT_METER: Dp = 8.dp

    /** A one-row widget at least this wide puts the reset time beside the figure and the meter underneath. */
    val WIDE_MIN_WIDTH: Dp = 240.dp
}

private val BOARD_METER: Dp = 12.dp

/** A narrow panel's row meter with its gap to the figure above and to the reset line below. */
private val NARROW_METER_BLOCK: Dp = Space.ABOVE_COMPACT_METER * 2 + WidgetMarks.ROW_METER

/** Which arrangement fits the panel's current size, and the texts chosen for it. */
private sealed interface Layout {
    val padding: Dp

    /** The content leaves the top-right corner free for the refresh action. */
    val corner: Boolean

    /** [leftDrop] lifts the caption-size "left" from the bottom of the figure's line to its baseline. */
    data class Board(
        val figure: TextUnit,
        val identity: String?,
        val left: String?,
        val leftDrop: Dp,
        val reset: String,
        val oneRow: Boolean,
        val stamp: String?,
        override val corner: Boolean,
    ) : Layout {
        override val padding = WidgetSpace.PADDING
    }

    /**
     * [second]: the line under the figure when narrow, or the reset time beside it when [wide]. [identity] sits
     * above either when there is height to spare; a narrow one then also fits its [meter] where it can, or, while
     * the snapshot is stale, its [stamp] under [second] instead.
     */
    data class Compact(
        val figure: TextUnit,
        val wide: Boolean,
        val second: String,
        val stamp: String? = null,
        val identity: String? = null,
        override val corner: Boolean = false,
        val meter: Boolean = false,
    ) : Layout {
        override val padding = WidgetSpace.SHORT_PADDING
    }

    data class Strip(val reset: String?) : Layout {
        override val padding = WidgetSpace.SHORT_PADDING
        override val corner = false
    }
}

/** Which window it is outranks a large figure, so the board steps its figure down before it drops the identity. */
private fun layoutFor(view: SingleWindowView.Window, size: DpSize, fit: TextFit, refresh: Boolean): Layout =
    board(view, size, fit, WidgetText.HERO, identity = true, refresh)
        ?: board(view, size, fit, WidgetText.COMPACT, identity = true, refresh)
        ?: board(view, size, fit, WidgetText.HERO, identity = false, refresh)
        ?: compact(view, size, fit, WidgetText.COMPACT, refresh)
        ?: compact(view, size, fit, WidgetText.STRIP, refresh)
        ?: strip(view, size, fit)

private fun board(
    view: SingleWindowView.Window,
    size: DpSize,
    fit: TextFit,
    figure: TextUnit,
    identity: Boolean,
    refresh: Boolean,
): Layout.Board? {
    val width = size.width - WidgetSpace.PADDING * 2
    val height = size.height - WidgetSpace.PADDING * 2
    val reset = fit.pick(width, WidgetText.CAPTION, view.resetLine, view.resetShort)
    val oneRow = view.stamp == null ||
        fit.width(reset, WidgetText.CAPTION) + WidgetSpace.TEXT_GAP + stampWidth(view, fit) <= width
    val stamp = if (oneRow) view.stamp else stampText(view, width, fit)
    val topHeight = if (identity) fit.line(WidgetText.CAPTION) + Space.IDENTITY_GAP else 0.dp
    val body = topHeight + fit.line(figure) + Space.ABOVE_BOARD_METER + BOARD_METER +
        Space.BELOW_BOARD_METER + fit.line(WidgetText.CAPTION) * (if (oneRow) 1 else 2)
    if (body > height) return null
    val left = view.leftLabel?.takeIf {
        figureWidth(WidgetText.WIDEST_FIGURE, view, figure, fit) + WidgetSpace.MARK_GAP +
            fit.width(it, WidgetText.CAPTION) <= width
    }
    val leftDrop = fit.descent(figure) - fit.descent(WidgetText.CAPTION)
    val top = if (identity) top(view, width, WidgetSpace.PADDING, fit, refresh) else null
    return Layout.Board(figure, top?.identity, left, leftDrop, reset, oneRow, stamp, top?.corner == true)
}

private fun compact(
    view: SingleWindowView.Window,
    size: DpSize,
    fit: TextFit,
    figure: TextUnit,
    refresh: Boolean,
): Layout.Compact? {
    val width = size.width - WidgetSpace.SHORT_PADDING * 2
    val height = size.height - WidgetSpace.SHORT_PADDING * 2
    val caption = fit.line(WidgetText.CAPTION)
    if (width < Space.WIDE_MIN_WIDTH) return narrow(view, width, height, fit, figure, refresh)
    val meter = Space.ABOVE_COMPACT_METER + WidgetMarks.ROW_METER
    val stamp = view.stamp != null && maxOf(fit.line(figure), caption * 2) + meter <= height
    val body = maxOf(fit.line(figure), caption * (if (stamp) 2 else 1)) + meter
    if (body > height) return null
    val column = width - figureWidth(WidgetText.WIDEST_FIGURE, view, figure, fit, staleMark = !stamp) -
        WidgetSpace.TEXT_GAP
    val reset = fit.pick(column, WidgetText.CAPTION, view.resetLine, view.resetShort)
    val top = top(view, width, WidgetSpace.SHORT_PADDING, fit, refresh)
        .takeIf { body + caption + Space.IDENTITY_GAP <= height }
    val stampText = if (stamp) stampText(view, column, fit) else null
    return Layout.Compact(figure, wide = true, reset, stampText, top?.identity, top?.corner == true)
}

/**
 * The figure over the reset time. Small square cells (ColorOS draws a 2×2 widget about 148 dp square) have height to
 * spare, which goes first to the identity line, since which window this is matters most, then to the meter; while
 * the snapshot is stale, to the amber stamp instead, since a bare sign after the figure does not say what it means.
 */
private fun narrow(
    view: SingleWindowView.Window,
    width: Dp,
    height: Dp,
    fit: TextFit,
    figure: TextUnit,
    refresh: Boolean,
): Layout.Compact? {
    val second = view.stamp?.takeIf { view.sample }
        ?: fit.pick(width, WidgetText.CAPTION, view.resetLine, view.resetShort)
    val base = fit.line(figure) + fit.line(WidgetText.CAPTION)
    if (base > height || figureWidth(WidgetText.WIDEST_FIGURE, view, figure, fit, staleMark = true) > width) {
        return null
    }
    val identityHeight = fit.line(WidgetText.CAPTION) + Space.IDENTITY_GAP
    val top = top(view, width, WidgetSpace.SHORT_PADDING, fit, refresh).takeIf { base + identityHeight <= height }
    val used = base + if (top != null) identityHeight else 0.dp
    val stamp = stampText(view, width, fit)
        ?.takeIf { top != null && view.stale && used + fit.line(WidgetText.CAPTION) <= height }
    val meter = stamp == null && top != null && used + NARROW_METER_BLOCK <= height
    return Layout.Compact(
        figure,
        wide = false,
        second = second,
        stamp = stamp,
        identity = top?.identity,
        corner = top?.corner == true,
        meter = meter,
    )
}

private fun strip(view: SingleWindowView.Window, size: DpSize, fit: TextFit): Layout.Strip {
    val width = size.width - WidgetSpace.SHORT_PADDING * 2
    val room = width - figureWidth(view.figure, view, WidgetText.STRIP, fit, staleMark = true) - WidgetSpace.MARK_GAP
    return Layout.Strip(view.resetShort.takeIf { fit.fits(it, WidgetText.CAPTION, room) })
}

private data class Top(val identity: String, val corner: Boolean)

/**
 * The identity line beside the refresh corner when a form of it fits there; otherwise across the full width with no
 * corner, since which window this is matters more than a refresh the widget's tap also gives.
 */
private fun top(view: SingleWindowView.Window, width: Dp, padding: Dp, fit: TextFit, refresh: Boolean): Top {
    val options = listOfNotNull(view.plan?.let { "${view.identity} · $it" }, view.identity)
    if (refresh) {
        options.firstOrNull { fit.fits(it, WidgetText.CAPTION, width - refreshReserve(padding), medium = true) }
            ?.let { return Top(it, corner = true) }
    }
    return Top(fit.pick(width, WidgetText.CAPTION, *options.toTypedArray(), medium = true), corner = false)
}

/** The stamp on a line of its own, shortened where the full one does not fit. */
private fun stampText(view: SingleWindowView.Window, width: Dp, fit: TextFit): String? =
    listOfNotNull(view.stamp, view.stampShort).firstOrNull { stampWidth(it, view.stale, fit) <= width }
        ?: view.stampShort ?: view.stamp

/** [staleMark]: where no stamp is shown, staleness rides on the figure as its amber sign. */
private fun figureWidth(
    figure: String,
    view: SingleWindowView.Window,
    size: TextUnit,
    fit: TextFit,
    staleMark: Boolean = false,
): Dp {
    val critical = if (view.critical) WidgetMarks.SIGN + WidgetSpace.MARK_GAP else 0.dp
    val stale = if (staleMark && view.stale) WidgetSpace.MARK_GAP + WidgetMarks.SIGN else 0.dp
    return fit.width(figure, size, medium = true) + critical + stale
}

private fun stampWidth(view: SingleWindowView.Window, fit: TextFit): Dp =
    view.stamp?.let { stampWidth(it, view.stale, fit) } ?: 0.dp

/** The height a wide one-row panel needs to keep its identity line, for widgets that share their space with it. */
internal fun identityPanelHeight(fit: TextFit): Dp = WidgetSpace.SHORT_PADDING * 2 + fit.line(WidgetText.CAPTION) +
    Space.IDENTITY_GAP + maxOf(fit.line(WidgetText.COMPACT), fit.line(WidgetText.CAPTION) * 2) +
    Space.ABOVE_COMPACT_METER + WidgetMarks.ROW_METER

/** What the window stands on: the leading block's indigo, or red once it is almost used up. */
internal val SingleWindowView.Window.ground: WidgetGround
    get() = if (critical) WidgetColors.criticalLead else WidgetColors.lead

/** The Overview's leading block at widget scale: the whole widget is one tap target and one TalkBack sentence. */
@Composable
internal fun SingleWindowContent(view: SingleWindowView, onTap: Action, refresh: RefreshControl? = null) {
    val size = LocalSize.current
    when (view) {
        is SingleWindowView.Window -> Box(widgetRoot(view.ground, view.description, onTap)) {
            WindowPanel(view, size, refresh)
        }

        is SingleWindowView.Message -> Box(widgetRoot(WidgetColors.lead, view.description, onTap)) {
            SizedMessage(view.title, view.body, size, WidgetColors.lead)
        }
    }
}

/**
 * One window in whichever arrangement fits [size]; the summary widget draws its leading block with it too. The
 * refresh action takes the top-right corner only where an identity line leaves it free.
 */
@Composable
internal fun WindowPanel(view: SingleWindowView.Window, size: DpSize, refresh: RefreshControl? = null) {
    val layout = layoutFor(view, size, TextFit(LocalContext.current), refresh != null)
    val width = size.width - layout.padding * 2
    val topAligned = layout is Layout.Board || (layout as? Layout.Compact)?.identity != null
    Box(GlanceModifier.fillMaxSize()) {
        Box(
            GlanceModifier.fillMaxSize().padding(layout.padding),
            contentAlignment = if (topAligned) Alignment.TopStart else Alignment.CenterStart,
        ) {
            when (layout) {
                is Layout.Board -> Board(view, layout, width)
                is Layout.Compact -> Compact(view, layout, width)
                is Layout.Strip -> Strip(view, layout)
            }
        }
        if (refresh != null && layout.corner) {
            RefreshCorner(refresh, Alignment.TopEnd, view.ground)
        }
    }
}

@Composable
private fun Board(view: SingleWindowView.Window, layout: Layout.Board, width: Dp) {
    Column(GlanceModifier.fillMaxSize()) {
        layout.identity?.let { Identity(it, view.ground) }
        Spacer(GlanceModifier.defaultWeight())
        Row(verticalAlignment = Alignment.Bottom) {
            Figure(view, layout.figure)
            layout.left?.let {
                Spacer(GlanceModifier.width(WidgetSpace.MARK_GAP))
                Caption(it, view.ground.muted, GlanceModifier.padding(bottom = layout.leftDrop))
            }
        }
        Spacer(GlanceModifier.height(Space.ABOVE_BOARD_METER))
        Meter(view.remaining, view.timeLeft, width, BOARD_METER, view.ground.meter)
        Spacer(GlanceModifier.height(Space.BELOW_BOARD_METER))
        if (layout.oneRow) {
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Caption(layout.reset, view.ground.ink)
                Spacer(GlanceModifier.defaultWeight())
                Stamp(view, layout.stamp)
            }
        } else {
            Caption(layout.reset, view.ground.ink)
            Stamp(view, layout.stamp)
        }
    }
}

/**
 * One cell row high. Narrow: the figure over the reset time (over the sample mark in sample mode, since sample
 * resets mean nothing), with the meter between them where it fits, or the stamp under them while stale. Wide: reset
 * time and stamp beside the figure, and the meter across the bottom. Without the stamp, staleness is reduced to its
 * sign after the figure. With an identity line, it takes the top, beside the refresh corner, and the rest sits at
 * the bottom, as on the board.
 */
@Composable
private fun Compact(view: SingleWindowView.Window, layout: Layout.Compact, width: Dp) {
    Column(if (layout.identity != null) GlanceModifier.fillMaxSize() else GlanceModifier.fillMaxWidth()) {
        layout.identity?.let {
            Identity(it, view.ground)
            Spacer(GlanceModifier.height(Space.IDENTITY_GAP))
            Spacer(GlanceModifier.defaultWeight())
        }
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Figure(view, layout.figure, staleMark = layout.stamp == null)
            if (layout.wide) {
                Spacer(GlanceModifier.defaultWeight())
                if (layout.stamp != null) {
                    Column(horizontalAlignment = Alignment.End) {
                        Caption(layout.second, view.ground.ink)
                        Stamp(view, layout.stamp)
                    }
                } else {
                    Caption(layout.second, view.ground.ink)
                }
            }
        }
        if (layout.wide || layout.meter) {
            Spacer(GlanceModifier.height(Space.ABOVE_COMPACT_METER))
            Meter(view.remaining, view.timeLeft, width, WidgetMarks.ROW_METER, view.ground.meter)
        }
        if (!layout.wide) {
            if (layout.meter) Spacer(GlanceModifier.height(Space.ABOVE_COMPACT_METER))
            Caption(layout.second, if (view.sample) view.ground.muted else view.ground.ink)
            Stamp(view, layout.stamp)
        }
    }
}

/** Shorter than one cell row (a landscape row or a small launcher grid): the figure and, if it fits, the reset. */
@Composable
private fun Strip(view: SingleWindowView.Window, layout: Layout.Strip) {
    Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Figure(view, WidgetText.STRIP, staleMark = true)
        Spacer(GlanceModifier.defaultWeight())
        layout.reset?.let { Caption(it, view.ground.ink) }
    }
}

@Composable
private fun Identity(text: String, ground: WidgetGround) {
    Text(text, style = widgetStyle(ground.ink, WidgetText.CAPTION, FontWeight.Medium), maxLines = 1)
}

/** The critical sign leads the figure; [staleMark] puts the stale sign after it where no stamp is shown. */
@Composable
private fun Figure(view: SingleWindowView.Window, size: TextUnit, staleMark: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (view.critical) {
            Sign(WidgetColors.critical, GlanceModifier.padding(top = WidgetMarks.FIGURE_SIGN_DROP))
            Spacer(GlanceModifier.width(WidgetSpace.MARK_GAP))
        }
        Text(view.figure, style = widgetStyle(view.ground.ink, size, FontWeight.Medium), maxLines = 1)
        if (staleMark && view.stale) {
            Spacer(GlanceModifier.width(WidgetSpace.MARK_GAP))
            Sign(view.ground.amber, GlanceModifier.padding(top = WidgetMarks.FIGURE_SIGN_DROP))
        }
    }
}

@Composable
private fun Stamp(view: SingleWindowView.Window, text: String?) {
    text?.let { StampLine(it, view.stale, view.ground) }
}
