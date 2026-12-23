package tokenmonitor.mobile.ui.common

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp

/** The widest a page's column grows, so a figure at the end of a row stays within reach of the name it belongs to. */
val PageMaxWidth = 640.dp

/** Material's window size class breakpoints: the medium width, and the height below which a window is compact. */
private val MediumWidth = 600.dp
private val MediumHeight = 480.dp

private object Pane {
    /** The board's part of the room, between a width that holds "100% left" and one that keeps the meter readable. */
    const val BOARD_SHARE = 0.44f
    val boardMin = 300.dp
    val boardMax = 400.dp

    /** The narrowest list the departure rows still read in, which is what a small phone gives them. */
    val listMin = 320.dp
}

/** Whether the window has room beside the page: a phone on its side, an unfolded foldable, a tablet. */
@Composable
fun isWideWindow(): Boolean = LocalWindowInfo.current.containerDpSize.width >= MediumWidth

/** Whether the window is too short to spend height on chrome, as a phone on its side is. */
@Composable
fun isShortWindow(): Boolean = LocalWindowInfo.current.containerDpSize.height < MediumHeight

/** The board's width beside a list in [available] width, or null when the two do not fit side by side. */
fun boardPaneWidth(available: Dp): Dp? = (available * Pane.BOARD_SHARE)
    .coerceIn(Pane.boardMin, Pane.boardMax)
    .takeIf { available - it >= Pane.listMin }

/**
 * Gives [content] the padding that keeps its column within [PageMaxWidth] on the shared left edge, on top of
 * [insets]. The room beside the column stays part of the list, so a drag there still scrolls it.
 */
@Composable
fun PageColumn(insets: PaddingValues, modifier: Modifier = Modifier, content: @Composable (PaddingValues) -> Unit) {
    val direction = LocalLayoutDirection.current
    BoxWithConstraints(modifier) {
        val start = insets.calculateStartPadding(direction)
        val end = insets.calculateEndPadding(direction)
        val spare = (maxWidth - start - end - PageMaxWidth).coerceAtLeast(0.dp)
        content(
            PaddingValues(
                start = start,
                top = insets.calculateTopPadding(),
                end = end + spare,
                bottom = insets.calculateBottomPadding(),
            ),
        )
    }
}
