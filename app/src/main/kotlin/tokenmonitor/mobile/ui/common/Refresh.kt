package tokenmonitor.mobile.ui.common

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

private object FadeThrough {
    const val OUT_MS = 90
    const val IN_MS = 210
}

/** Material's change between destinations of one level: the old one is gone before the new one appears. */
fun fadeThrough(): ContentTransform =
    fadeIn(tween(FadeThrough.IN_MS, FadeThrough.OUT_MS)) togetherWith fadeOut(tween(FadeThrough.OUT_MS))

/** Pull to refresh with Material's shape-changing indicator. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RefreshBox(
    refreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val state = rememberPullToRefreshState()
    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = onRefresh,
        modifier = modifier,
        state = state,
        indicator = {
            // Material's default container is the leading window's own color, on which only the shape would show.
            PullToRefreshDefaults.LoadingIndicator(
                state,
                refreshing,
                Modifier.align(Alignment.TopCenter),
                containerColor = MaterialTheme.colorScheme.primary,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        },
        content = content,
    )
}
