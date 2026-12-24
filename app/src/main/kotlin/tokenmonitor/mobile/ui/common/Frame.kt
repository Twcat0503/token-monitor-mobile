package tokenmonitor.mobile.ui.common

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconButtonShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import tokenmonitor.mobile.R
import tokenmonitor.mobile.ui.theme.Look

/** Between the sheet's edge and the groups on it. */
val SheetMargin = 12.dp

/** Where text on the sheet starts: in line with the text inside a group. */
val TextEdge = 28.dp

private object Frame {
    val BAR = 72.dp

    /** On a phone on its side the bar is just its buttons, so the height goes to figures. */
    val SHORT_BAR = 52.dp
    val BUTTON = 48.dp
    val PAIR_GAP = 2.dp
    val INNER_CORNER = 8.dp

    /** A group sits [SheetMargin] inside the sheet, so its 20 dp corners follow these. */
    val SHEET_CORNER = 32.dp
    const val BUTTONS_GROUND = 0.92f
}

private val SheetShape = RoundedCornerShape(topStart = Frame.SHEET_CORNER, topEnd = Frame.SHEET_CORNER)

/**
 * Every page: its title and its buttons on the ground, its content on a sheet with rounded shoulders that lists
 * scroll under. [content] gets the padding that clears the system's navigation area, which [bottomBar] takes over
 * where there is one; [rail] stands on the ground beside the sheet.
 */
@Composable
fun PageFrame(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {},
    rail: (@Composable (Dp) -> Unit)? = null,
    bottomBar: (@Composable () -> Unit)? = null,
    content: @Composable (PaddingValues) -> Unit,
) {
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Column(
        modifier
            .fillMaxSize()
            .background(Look.tones.ground)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)),
    ) {
        TitleBar(title, onBack, actions)
        Row(Modifier.weight(1f)) {
            rail?.invoke(bottom)
            Surface(Modifier.weight(1f), shape = SheetShape, color = Look.tones.sheet) {
                Column(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f)) {
                        content(PaddingValues(top = SheetMargin, bottom = if (bottomBar == null) bottom else 0.dp))
                        if (bottomBar == null) SystemButtonsGround(Modifier.align(Alignment.BottomCenter))
                    }
                    bottomBar?.invoke()
                }
            }
        }
    }
}

/** Keeps a list readable behind the system's three buttons; under a gesture bar it has no height. */
@Composable
private fun SystemButtonsGround(modifier: Modifier) {
    Spacer(
        modifier
            .fillMaxWidth()
            .windowInsetsBottomHeight(WindowInsets.tappableElement)
            .background(Look.tones.sheet.copy(alpha = Frame.BUTTONS_GROUND)),
    )
}

@Composable
private fun TitleBar(title: String, onBack: (() -> Unit)?, actions: @Composable () -> Unit) {
    val short = isShortWindow()
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = if (short) Frame.SHORT_BAR else Frame.BAR)
            .padding(start = if (onBack != null) SheetMargin else TextEdge, end = SheetMargin),
        horizontalArrangement = Arrangement.spacedBy(SheetMargin),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            BarButton(R.drawable.ic_arrow_back, stringResource(R.string.action_back), onBack)
        }
        val type = MaterialTheme.typography
        val large = if (onBack == null && !short) type.headlineMedium else type.titleLarge
        Box(Modifier.weight(1f)) {
            AnimatedContent(title, transitionSpec = { fadeThrough() }, label = "title") {
                BasicText(
                    it,
                    style = large.copy(color = MaterialTheme.colorScheme.onSurface),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    autoSize = TextAutoSize.StepBased(
                        minFontSize = type.titleMedium.fontSize,
                        maxFontSize = large.fontSize,
                    ),
                    modifier = Modifier.semantics { heading() },
                )
            }
        }
        actions()
    }
}

/** A round button that floats on the ground in the sheet's tone. [lit] says that what it opens is running. */
@Composable
fun BarButton(
    icon: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shapes: IconButtonShapes = IconButtonDefaults.shapes(),
    lit: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    FilledIconButton(
        onClick = onClick,
        shapes = shapes,
        modifier = modifier.size(Frame.BUTTON),
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = if (lit) scheme.primary else Look.tones.sheet,
            contentColor = if (lit) scheme.onPrimary else scheme.onSurface,
        ),
    ) { Icon(painterResource(icon), label) }
}

/** Two bar buttons joined into one shape. */
@Composable
fun BarPair(first: @Composable (IconButtonShapes) -> Unit, second: @Composable (IconButtonShapes) -> Unit) {
    val outer = Frame.BUTTON / 2
    val pressed = RoundedCornerShape(Frame.INNER_CORNER * 2)
    Row(horizontalArrangement = Arrangement.spacedBy(Frame.PAIR_GAP)) {
        first(
            IconButtonShapes(RoundedCornerShape(outer, Frame.INNER_CORNER, Frame.INNER_CORNER, outer), pressed),
        )
        second(
            IconButtonShapes(RoundedCornerShape(Frame.INNER_CORNER, outer, outer, Frame.INNER_CORNER), pressed),
        )
    }
}
