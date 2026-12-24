package tokenmonitor.mobile.ui

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

private object PageMotion {
    /** The part of the way out that a back gesture shows before the user lets go. */
    const val PREVIEW = 0.4f
    const val LEAVE_MS = 360

    /** How far a page travels in, and out again once a gesture is let go, as shares of the width. */
    const val ENTER_SHIFT = 0.25f
    const val LEAVE_SHIFT = 0.4f
    const val BEHIND_SHADE = 0.24f

    /** Android's predictive back guide: the page shrinks to 90 % and stops 8 dp short of the edge it came from. */
    const val PREVIEW_SCALE = 0.9f
    const val EDGE_PART = 20f
    val EDGE_MARGIN = 8.dp
    val CORNER = 32.dp
    val Settle = CubicBezierEasing(0.1f, 0.1f, 0f, 1f)
    const val NANOS_PER_MS = 1_000_000
}

/** A page and how deep in the stack it lies, which is all the motion needs to know. */
private data class Level<T>(val page: T, val depth: Int)

/** A back gesture under way: how far it has come and the edge it started from. */
private class BackGesture {
    var active by mutableStateOf(false)
    var progress by mutableFloatStateOf(0f)
    var fromRight by mutableStateOf(false)
}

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
    PredictiveBackHandler(enabled = behind != null) { events ->
        try {
            events.collect { event ->
                gesture.fromRight = event.swipeEdge == BackEventCompat.EDGE_RIGHT
                gesture.progress = event.progress
                gesture.active = true
            }
            gesture.active = false
            onBack()
        } catch (_: CancellationException) {
            gesture.active = false
        }
    }
    if (gesture.active && behind != null) {
        LaunchedEffect(gesture.progress, behind) {
            seek.seekTo(PageMotion.Settle.transform(gesture.progress) * PageMotion.PREVIEW, behind)
        }
    } else {
        LaunchedEffect(top) { settle(seek, transition, top) }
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
        MovingPage(level, transition, gesture.fromRight) {
            saved.SaveableStateProvider(key(level.page)) { content(level.page) }
        }
    }
}

/** Runs to [top], or takes a cancelled gesture back to where it began. */
private suspend fun <T> settle(seek: SeekableTransitionState<Level<T>>, transition: Transition<*>, top: Level<T>) {
    if (seek.currentState != top) {
        seek.animateTo(top)
        return
    }
    if (seek.fraction == 0f) return seek.snapTo(top)
    val rest = (seek.fraction * transition.totalDurationNanos / PageMotion.NANOS_PER_MS).toInt()
    coroutineScope {
        animate(seek.fraction, 0f, animationSpec = tween(rest)) { value, _ ->
            launch { if (value > 0f) seek.seekTo(value) else seek.snapTo(top) }
        }
    }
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
 * How [level] moves against the page it changes places with: the deeper of the two travels, the other stays behind it
 * under a light shade, and two pages of one depth (a day and the next) fade.
 */
@Composable
private fun <T> AnimatedContentScope.MovingPage(
    level: Level<T>,
    pages: Transition<Level<T>>,
    fromRight: Boolean,
    content: @Composable () -> Unit,
) {
    val change = pages.segment
    val arriving = level == change.targetState
    val other = if (arriving) change.initialState else change.targetState
    val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val shown by transition.animateFloat(
        transitionSpec = {
            if (change.targetState.depth < change.initialState.depth) {
                tween(PageMotion.LEAVE_MS, easing = LinearEasing)
            } else {
                spatial
            }
        },
        label = "page",
    ) { if (it == EnterExitState.Visible) 1f else 0f }
    val gone = { (1f - shown).coerceIn(0f, 1f) }
    val motion = when {
        other.depth > level.depth -> Modifier.behindAnother(gone)

        other.depth < level.depth && arriving -> Modifier.graphicsLayer {
            translationX = size.width * PageMotion.ENTER_SHIFT * gone()
            alpha = 1f - gone()
        }

        other.depth < level.depth -> Modifier.graphicsLayer { leave(gone(), fromRight) }

        arriving -> Modifier.graphicsLayer { alpha = 1f - gone() }

        else -> Modifier
    }
    Box(motion) { content() }
}

/** It stays put: moved aside, it would leave a bare strip beside the shrunken page of a back gesture. */
private fun Modifier.behindAnother(gone: () -> Float): Modifier = drawWithContent {
    drawContent()
    drawRect(Color.Black, alpha = PageMotion.BEHIND_SHADE * gone())
}

/** First what a gesture previews, a smaller page held near the edge; then, once let go, out and away. */
private fun GraphicsLayerScope.leave(gone: Float, fromRight: Boolean) {
    val held = (gone / PageMotion.PREVIEW).coerceAtMost(1f)
    val away = FastOutLinearInEasing.transform(
        ((gone - PageMotion.PREVIEW) / (1f - PageMotion.PREVIEW)).coerceIn(0f, 1f),
    )
    val scale = lerp(1f, PageMotion.PREVIEW_SCALE, held)
    val edge = (size.width / PageMotion.EDGE_PART - PageMotion.EDGE_MARGIN.toPx()) * held
    scaleX = scale
    scaleY = scale
    translationX = (if (fromRight) -edge else edge) + size.width * PageMotion.LEAVE_SHIFT * away
    alpha = 1f - away
    shape = RoundedCornerShape(PageMotion.CORNER * held)
    clip = held > 0f
}
