package tokenmonitor.mobile.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import tokenmonitor.mobile.R
import tokenmonitor.mobile.ui.theme.Look

/** Above a section's heading, and between the heading and what it names. */
val SectionGap = 28.dp
val HeadingGap = 10.dp

/**
 * A column width measured in inline figures, so it grows with the user's font scale as the figures do.
 * Android 14+ scales large sp values less than small ones, so one large sp width would lag behind its text.
 */
@Composable
fun figureColumnWidth(figures: Float): Dp = with(
    LocalDensity.current,
) { Look.figures.inline.fontSize.toDp() } * figures

/** [first] is a heading at the top of its page, where the sheet's edge already makes the gap. */
@Composable
fun SectionHeading(text: String, modifier: Modifier = Modifier, first: Boolean = false) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier
            .padding(
                start = TextEdge,
                end = TextEdge,
                top = if (first) HeadingGap else SectionGap,
                bottom = HeadingGap,
            )
            .semantics { heading() },
    )
}

/** A sentence on the sheet itself: how fresh the figures are, or why a section has none. */
@Composable
fun QuietLine(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    bottom: Dp = 12.dp,
) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = color,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = TextEdge, end = TextEdge, top = 12.dp, bottom = bottom),
    )
}

/** An amber block for data that stopped arriving; tappable when it leads somewhere. */
@Composable
fun SignalLine(
    text: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
) {
    val tones = Look.tones
    Segment(
        index = 0,
        count = 1,
        modifier = modifier.padding(top = 8.dp),
        onClick = onClick,
        onClickLabel = onClickLabel,
        container = tones.staleContainer,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text,
                style = MaterialTheme.typography.bodyMedium,
                color = tones.onStaleContainer,
                modifier = Modifier.weight(1f),
            )
            if (onClick != null) Icon(painterResource(R.drawable.ic_chevron_right), null, tint = tones.onStaleContainer)
        }
    }
}

/** The sign beside a figure that is almost used up, so the state never rests on red alone. */
@Composable
fun CriticalMark(modifier: Modifier = Modifier, size: Dp = 18.dp, tint: Color = MaterialTheme.colorScheme.error) {
    Icon(painterResource(R.drawable.ic_critical), null, modifier.size(size), tint = tint)
}

/**
 * A figure on the row step over its caption; a long figure steps down to the inline size instead of wrapping, and
 * keeps the full step's height so the captions of neighbouring cells stay level.
 */
@Composable
fun FigureCell(value: String, caption: String, modifier: Modifier = Modifier) {
    val line = lineHeight(Look.figures.row)
    Column(modifier.semantics(mergeDescendants = true) {}) {
        BasicText(
            value,
            modifier = Modifier
                .heightIn(min = line)
                .wrapContentHeight(Alignment.Bottom)
                .spokenAs(unknownSpoken(value)),
            style = Look.figures.row.copy(color = MaterialTheme.colorScheme.onSurface),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(
                minFontSize = Look.figures.inline.fontSize,
                maxFontSize = Look.figures.row.fontSize,
            ),
        )
        Text(caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** A page without anything to list: what is missing, why, and what the user can do about it. */
@Composable
fun EmptyState(title: String, body: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = TextEdge, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            title,
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            body,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (action != null) Box(Modifier.padding(top = 12.dp)) { action() }
    }
}

/** The first load: Material's shape-changing indicator in the middle of the sheet. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LoadingState() {
    val loading = stringResource(R.string.status_loading)
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        ContainedLoadingIndicator(Modifier.clearAndSetSemantics { contentDescription = loading })
    }
}

/** The one main action of a page: large, and its corners tighten under the finger. */
@Composable
fun MainButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val height = ButtonDefaults.MediumContainerHeight
    Button(
        onClick = onClick,
        shapes = ButtonDefaults.shapesFor(height),
        modifier = modifier.heightIn(min = height),
        enabled = enabled,
        contentPadding = ButtonDefaults.contentPaddingFor(height),
    ) { Text(text, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center) }
}

/** An action beside the main one, and as tall as it when [large]. */
@Composable
fun SideButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    large: Boolean = false,
) {
    val height = if (large) ButtonDefaults.MediumContainerHeight else ButtonDefaults.MinHeight
    FilledTonalButton(
        onClick = onClick,
        shapes = ButtonDefaults.shapesFor(height),
        modifier = modifier.heightIn(min = height),
        enabled = enabled,
        contentPadding = ButtonDefaults.contentPaddingFor(height),
    ) {
        val type = MaterialTheme.typography
        Text(text, style = if (large) type.titleMedium else type.labelLarge, textAlign = TextAlign.Center)
    }
}
