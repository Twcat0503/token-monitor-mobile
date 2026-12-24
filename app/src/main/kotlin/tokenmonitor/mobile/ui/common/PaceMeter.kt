package tokenmonitor.mobile.ui.common

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import tokenmonitor.mobile.ui.theme.MeterColors

private object Pace {
    val GAP = 3.dp
    val WAVE_LENGTH = 40.dp

    /** The mark's part of the meter's thickness: a dot in the track, never a handle that asks to be dragged. */
    const val MARK = 0.42f

    /** The wave's line is a little thinner than the flat meter, and needs room above and below to swing in. */
    const val WAVE_STROKE = 0.7f
    const val WAVE_ROOM = 1.4f
}

/**
 * What is left, and a dot at the share of the window's time that is left: when the fill stops short of the dot, the
 * quota runs out before it resets. The rows it stands in say all of it in words, so TalkBack passes over it. [live]
 * makes the fill a moving wave, for a window that a live session is following.
 */
@Composable
fun PaceMeter(
    remaining: Double?,
    timeLeft: Double?,
    colors: MeterColors,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
    live: Boolean = false,
) {
    val share by animateFloatAsState(
        remaining?.toFloat() ?: 0f,
        MaterialTheme.motionScheme.slowSpatialSpec(),
        label = "share",
    )
    val shown = share.coerceIn(0f, 1f)
    if (live && remaining != null) {
        Wave(shown, timeLeft, colors, height, modifier)
        return
    }
    Canvas(
        modifier
            .fillMaxWidth()
            .height(height)
            .clearAndSetSemantics {},
    ) {
        val end = fillEnd(shown)
        val gap = if (end > 0f) Pace.GAP.toPx() else 0f
        pill(colors.track, end + gap, size.width)
        pill(colors.fill, 0f, end)
        timeLeft?.let { mark(it.toFloat(), end, colors) }
    }
}

/** A thin fill still ends in a full round cap, so 1 % reads as a dot and not as nothing. */
private fun DrawScope.fillEnd(share: Float): Float =
    if (share <= 0f) 0f else (size.width * share).coerceAtLeast(size.height)

private fun DrawScope.pill(color: Color, from: Float, to: Float) {
    if (to - from < 1f) return
    val radius = CornerRadius(minOf(size.height, to - from) / 2)
    drawRoundRect(color, Offset(from, 0f), Size(to - from, size.height), radius)
}

private fun DrawScope.mark(share: Float, fillEnd: Float, colors: MeterColors) {
    val radius = size.height * Pace.MARK / 2
    val inset = size.height / 2
    val x = (size.width * share).coerceIn(inset, size.width - inset)
    drawCircle(if (x + radius <= fillEnd) colors.markOnFill else colors.mark, radius, Offset(x, size.height / 2))
}

@Composable
private fun Wave(share: Float, timeLeft: Double?, colors: MeterColors, height: Dp, modifier: Modifier) {
    val stroke = with(LocalDensity.current) { Stroke(height.toPx() * Pace.WAVE_STROKE, cap = StrokeCap.Round) }
    LinearWavyProgressIndicator(
        progress = { share },
        modifier = modifier
            .fillMaxWidth()
            .height(height * Pace.WAVE_ROOM)
            .drawWithContent {
                drawContent()
                val end = size.width * share
                timeLeft?.let { time ->
                    val radius = height.toPx() * Pace.WAVE_STROKE * Pace.MARK / 2
                    val x = (size.width * time.toFloat()).coerceIn(radius * 2, size.width - radius * 2)
                    // Over the fill the dot would fall beside the line as the wave swings past it.
                    if (x > end) drawCircle(colors.mark, radius, Offset(x, size.height / 2))
                }
            }
            .clearAndSetSemantics {},
        color = colors.fill,
        trackColor = colors.track,
        stroke = stroke,
        trackStroke = stroke,
        gapSize = Pace.GAP,
        stopSize = 0.dp,
        amplitude = { 1f },
        wavelength = Pace.WAVE_LENGTH,
        waveSpeed = Pace.WAVE_LENGTH / 2,
    )
}
