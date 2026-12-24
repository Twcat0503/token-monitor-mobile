package tokenmonitor.mobile.ui

import android.os.Build
import android.view.RoundedCorner
import android.view.View
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.PathEasing
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import tokenmonitor.mobile.ui.common.FadeThrough

/**
 * Android's own change between activities, which Material asks apps to use for moving forward and back. Sources:
 * docs/research/android-ui.md, sections 1 and 2.
 */
private object PageMotion {
    /** Both pages move this far, one after the other. */
    val TRAVEL = 96.dp
    const val MOVE_MS = 450

    /** The upper page is seen or gone long before the movement has come to rest. */
    const val FADE_MS = 90
    const val FADE_IN_DELAY_MS = 50

    /** The shade over the page that a back gesture leads to; on a dark page a light one would not show. */
    const val SHADE_LIGHT = 0.2f
    const val SHADE_DARK = 0.8f
    const val HALF = 0.5f

    /** For a screen that does not tell how round its corners are. */
    val CORNER = 32.dp

    /** Material's emphasized curve, which cannot be written as one Bézier curve. */
    val Emphasized = PathEasing(
        Path().apply {
            moveTo(0f, 0f)
            cubicTo(0.05f, 0f, 0.133333f, 0.06f, 0.166666f, 0.4f)
            cubicTo(0.208333f, 0.82f, 0.25f, 1f, 1f, 1f)
        },
    )
    const val NANOS_PER_MS = 1_000_000
}

/** A page and how deep in the stack it lies, which is all the motion needs to know. */
private data class Level<T>(val page: T, val depth: Int)

/**
 * The open [pages], the last one on top. Opening one slides it in over the page it came from; a back gesture shrinks
 * it under the finger and shows the real page behind it before the user decides. Every page keeps its saved state
 * (scroll position, expanded sections) under its [key] until it is closed.
 */
@Composable
fun <T : Any> PageStack(
    pages: List<T>,
    key: (T) -> String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    val saved = rememberSaveableStateHolder()
    ForgetClosed(pages.map(key), saved)
    val top = Level(pages.last(), pages.lastIndex)
    val behind = pages.getOrNull(pages.lastIndex - 1)?.let { Level(it, pages.lastIndex - 1) }
    val seek = remember { SeekableTransitionState(top) }
    val transition = rememberTransition(seek, label = "pages")
    val gesture = remember { BackGesture() }
    BackGestureHandler(gesture, enabled = behind != null, onBack)
    val previewed = behind.takeIf { gesture.active }
    LaunchedEffect(previewed, top) {
        if (previewed != null) seek.seekTo(0f, previewed) else settle(seek, transition, gesture, top)
    }
    transition.AnimatedContent(
        modifier = modifier,
        contentKey = { key(it.page) },
        transitionSpec = {
            // The pages move themselves in [MovingPage]; a leaving one stays until that is over.
            ContentTransform(
                targetContentEnter = EnterTransition.None,
                initialContentExit = ExitTransition.KeepUntilTransitionsFinished,
                targetContentZIndex = targetState.depth.toFloat(),
                sizeTransform = null,
            )
        },
    ) { level ->
        val open = key(level.page) == key(top.page)
        MovingPage(level, transition, gesture, if (open) Modifier else Untouchable) {
            saved.SaveableStateProvider(key(level.page)) { content(level.page) }
        }
    }
}

/** Runs to [top], or takes a cancelled change back to where it began. */
private suspend fun <T> settle(
    seek: SeekableTransitionState<Level<T>>,
    transition: Transition<*>,
    gesture: BackGesture,
    top: Level<T>,
) = coroutineScope {
    if (seek.currentState != top) {
        launch { gesture.absorb() }
        seek.animateTo(top)
        return@coroutineScope
    }
    val release = launch { gesture.release() }
    val rest = (seek.fraction * transition.totalDurationNanos / PageMotion.NANOS_PER_MS).toInt()
    if (rest > 0) animate(seek.fraction, 0f, animationSpec = tween(rest)) { value, _ -> launch { seek.seekTo(value) } }
    release.join()
    seek.snapTo(top)
}

@Composable
private fun ForgetClosed(keys: List<String>, saved: SaveableStateHolder) {
    var known by remember { mutableStateOf(keys) }
    LaunchedEffect(keys) {
        (known - keys.toSet()).forEach(saved::removeState)
        known = keys
    }
}

/**
 * How [level] moves against the page it changes places with. The deeper of the two comes from the end and leaves to
 * it, over the other one, which moves along on the other side; two pages of one depth (a day and the next) fade.
 */
@Composable
private fun <T> AnimatedContentScope.MovingPage(
    level: Level<T>,
    pages: Transition<Level<T>>,
    gesture: BackGesture,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    val change = pages.segment
    val arriving = level == change.targetState
    val other = if (arriving) change.initialState else change.targetState
    val back = change.targetState.depth < change.initialState.depth
    val peers = other.depth == level.depth
    val away by animate(tween(PageMotion.MOVE_MS, easing = PageMotion.Emphasized), "away")
    val dark by animate(tween(PageMotion.MOVE_MS, easing = LinearEasing), "shade")
    val hidden by animate(fade(arriving, peers), "fade")
    val view = LocalView.current
    val motion = when {
        other.depth > level.depth ->
            Modifier
                .shaded { if (back && gesture.shows) dark else 0f }
                .graphicsLayer {
                    if (back) hold(gesture, away, view)
                    translationX = -PageMotion.TRAVEL.toPx() * away
                }

        !peers ->
            Modifier
                .placedWhile { hidden < 1f }
                .graphicsLayer {
                    if (back) hold(gesture, 1f - away, view)
                    translationX = (if (back) with(gesture) { aside(1f) } else 0f) + PageMotion.TRAVEL.toPx() * away
                    alpha = 1f - hidden
                }

        else -> Modifier.graphicsLayer { alpha = 1f - hidden }
    }
    Box(motion.then(modifier)) { content() }
}

/** 0 for the page as it lies open, 1 for how it is when it is not there. */
@Composable
private fun AnimatedContentScope.animate(spec: FiniteAnimationSpec<Float>, label: String) =
    transition.animateFloat({ spec }, label) { if (it == EnterExitState.Visible) 0f else 1f }

private fun fade(arriving: Boolean, peers: Boolean): FiniteAnimationSpec<Float> = when {
    peers -> if (arriving) FadeThrough.into() else FadeThrough.out()
    arriving -> tween(PageMotion.FADE_MS, PageMotion.FADE_IN_DELAY_MS, LinearEasing)
    else -> tween(PageMotion.FADE_MS, easing = LinearEasing)
}

/** Shrinks a page as [gesture] holds it, with the corners of the screen it no longer fills. */
private fun GraphicsLayerScope.hold(gesture: BackGesture, part: Float, view: View) {
    with(gesture) { hold(part) }
    shape = RoundedCornerShape(screenCorner(view) ?: (PageMotion.CORNER.toPx() * part))
    clip = gesture.shrinks
}

/** How round the screen is, in pixels; nothing before Android 12 or while the window does not reach the corner. */
private fun screenCorner(view: View): Float? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    view.rootWindowInsets?.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)?.radius?.toFloat()
} else {
    null
}

/** For a page on its way out or behind another: a second tap on it would open a page twice or close one too many. */
private val Untouchable = Modifier.pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
    }
}

/** A page that has faded out must not catch the taps meant for the one that is already there. */
private fun Modifier.placedWhile(seen: () -> Boolean): Modifier = layout { measurable, constraints ->
    val page = measurable.measure(constraints)
    layout(page.width, page.height) { if (seen()) page.place(0, 0) }
}

/** Darkens the page and the strip beside it that it has moved out of. */
@Composable
private fun Modifier.shaded(part: () -> Float): Modifier {
    val colors = MaterialTheme.colorScheme
    val shade = if (colors.onSurface.luminance() > PageMotion.HALF) PageMotion.SHADE_DARK else PageMotion.SHADE_LIGHT
    return drawWithContent {
        drawContent()
        drawRect(colors.scrim, alpha = shade * part())
    }
}
