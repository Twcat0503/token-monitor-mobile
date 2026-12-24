package tokenmonitor.mobile.ui

import android.os.SystemClock
import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.input.pointer.util.VelocityTracker1D
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.sign

/**
 * The values of Android's predictive back guide and of the system's own change between activities, so the gesture
 * feels the same inside the app as between two apps. Sources: docs/research/android-ui.md, section 2.
 */
private object HoldMotion {
    /** The page shrinks to 90 % and stays this far from the edge of the screen. */
    const val SHRINK = 0.1f
    val EDGE_MARGIN = 8.dp

    /** Turns the finger's way into the page's: most of the movement comes at the start. */
    val Follow = CubicBezierEasing(0.1f, 0.1f, 0f, 1f)

    /** A gesture that ends below this share was a flick, which shows at least [MIN_FLING]. */
    const val FLICK = 0.1f
    const val MIN_FLING = 1.2f
    const val MAX_FLING = 10f
    const val FLING_PART = 0.2f

    val Fling = spring(Spring.DampingRatioLowBouncy, Spring.StiffnessLow, visibilityThreshold = 0.0005f)
    val Return = spring<Float>(stiffness = Spring.StiffnessMedium)
}

/** Shows a back gesture in [gesture] while it lasts and calls [onBack] once the user has decided to go back. */
@Composable
fun BackGestureHandler(gesture: BackGesture, enabled: Boolean, onBack: () -> Unit) {
    PredictiveBackHandler(enabled) { events ->
        gesture.follow(onBack) { move -> events.collect { move(it) } }
    }
}

/** A back gesture and what is left of it after the finger is lifted. */
@Stable
class BackGesture {
    /** True from the first movement until the user lets go. */
    var active by mutableStateOf(false)
        private set

    /** How far the page has gone into its smaller shape: 0 at rest, 1 at the most. */
    private var held by mutableFloatStateOf(0f)
    private var fromLeft by mutableStateOf(false)
    private var drag by mutableFloatStateOf(0f)

    /** How much a quick gesture still presses the page down after it was let go. */
    private var dip by mutableFloatStateOf(0f)
    private var speed = 0f

    val shows get() = held > 0f

    /** Also true for a flick on a phone that reports only the start and the end of a gesture. */
    val shrinks get() = shows || dip > 0f

    /** Moves with what [events] reports. It returns for a gesture that leads back and throws for a cancelled one. */
    suspend fun follow(onBack: () -> Unit, events: suspend (move: (BackEventCompat) -> Unit) -> Unit) {
        val velocity = VelocityTracker1D(isDataDifferential = false)
        var start: Float? = null
        held = 0f
        drag = 0f
        speed = 0f
        try {
            events { event ->
                fromLeft = event.swipeEdge == BackEventCompat.EDGE_LEFT
                held = HoldMotion.Follow.transform(event.progress)
                drag = event.touchY - (start ?: event.touchY.also { start = it })
                velocity.addDataPoint(SystemClock.uptimeMillis(), held)
                active = true
            }
            if (active) speed = flingSpeed(velocity.calculateVelocity())
            onBack()
        } finally {
            active = false
        }
    }

    private fun flingSpeed(velocity: Float): Float {
        val least = if (held < HoldMotion.FLICK) HoldMotion.MIN_FLING else 0f
        return (velocity * HoldMotion.FLING_PART).coerceIn(least, HoldMotion.MAX_FLING)
    }

    /** Lets a page that is staying return to its full size. */
    suspend fun release() {
        if (shows) animate(held, 0f, animationSpec = HoldMotion.Return) { value, _ -> held = value.coerceAtLeast(0f) }
    }

    /** Takes up the speed of a gesture that led back: the pages give way for a moment before they come to rest. */
    suspend fun absorb() {
        if (speed == 0f) return
        try {
            animate(0f, 0f, speed, HoldMotion.Fling) { value, _ -> dip = value.coerceAtLeast(0f) }
        } finally {
            dip = 0f
            speed = 0f
        }
    }

    /** Draws a page as the gesture holds it, up or down with the finger; [part] is how much of that is left. */
    fun GraphicsLayerScope.hold(part: Float) {
        val now = held * part
        val scale = (1f - HoldMotion.SHRINK * now) * (1f - dip)
        val room = size.height * HoldMotion.SHRINK * now / 2 - HoldMotion.EDGE_MARGIN.toPx()
        val pull = (abs(drag) / (size.height / 2)).coerceAtMost(1f)
        scaleX = scale
        scaleY = scale
        translationY = room.coerceAtLeast(0f) * pull * (2 - pull) * sign(drag)
    }

    /** The way a page held by [part] is set aside; from the right edge it shrinks towards the middle instead. */
    fun GraphicsLayerScope.aside(part: Float): Float =
        if (fromLeft) (size.width * HoldMotion.SHRINK / 2 - HoldMotion.EDGE_MARGIN.toPx()) * held * part else 0f
}
