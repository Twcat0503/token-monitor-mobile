package tokenmonitor.mobile.ui.common

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith

/** Material's change between destinations of one level: the old one is gone before the new one appears. */
object FadeThrough {
    private const val OUT_MS = 90
    private const val IN_MS = 210

    fun out(): FiniteAnimationSpec<Float> = tween(OUT_MS, easing = LinearEasing)

    fun into(): FiniteAnimationSpec<Float> = tween(IN_MS, OUT_MS, LinearEasing)
}

fun fadeThrough(): ContentTransform = fadeIn(FadeThrough.into()) togetherWith fadeOut(FadeThrough.out())
