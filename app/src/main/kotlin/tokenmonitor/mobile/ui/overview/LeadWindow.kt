package tokenmonitor.mobile.ui.overview

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.summary.QuotaRow
import tokenmonitor.mobile.data.DisplaySettings
import tokenmonitor.mobile.live.LiveMode
import tokenmonitor.mobile.ui.common.CriticalMark
import tokenmonitor.mobile.ui.common.PaceMeter
import tokenmonitor.mobile.ui.common.clockText
import tokenmonitor.mobile.ui.common.countdownText
import tokenmonitor.mobile.ui.common.leadDescription
import tokenmonitor.mobile.ui.common.percentText
import tokenmonitor.mobile.ui.common.providerName
import tokenmonitor.mobile.ui.common.resetDescription
import tokenmonitor.mobile.ui.common.shareLabel
import tokenmonitor.mobile.ui.common.shown
import tokenmonitor.mobile.ui.common.windowName
import tokenmonitor.mobile.ui.common.withAccountTag
import tokenmonitor.mobile.ui.theme.BlockColors
import tokenmonitor.mobile.ui.theme.Look
import java.time.Instant

private object Lead {
    val SHAPE = RoundedCornerShape(20.dp)
    val METER = 16.dp

    /** How far a changed share slides, as a part of its own height. */
    const val ROLL = 3

    /** A plan stands beside the window's name; an address, which must not break inside, gets a line of its own. */
    const val INLINE_TAG = 12
}

/**
 * The window that needs watching most, or the one the user pinned: one figure, one meter and one reset time on the
 * page's only filled block. The block turns red with its window.
 */
@Composable
internal fun LeadWindow(
    row: QuotaRow?,
    tag: String?,
    now: Instant,
    display: DisplaySettings,
    modifier: Modifier = Modifier,
) {
    val block = if (row?.isCritical == true) Look.tones.criticalLead else Look.tones.lead
    val container by animateColorAsState(
        block.container,
        MaterialTheme.motionScheme.slowEffectsSpec(),
        label = "lead",
    )
    Surface(modifier.fillMaxWidth(), shape = Lead.SHAPE, color = container, contentColor = block.content) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 18.dp)) {
            val remaining = row?.remainingShare
            if (row == null || remaining == null) {
                Text(
                    stringResource(R.string.overview_no_limits_title),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.semantics { heading() },
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.overview_no_limits_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = block.muted,
                )
            } else {
                LeadFigures(LeadText.of(row, tag, remaining, now, display), row, remaining, block)
            }
        }
    }
}

/** What the block says, worked out once for the eye and for TalkBack. */
private class LeadText(
    val name: String,
    val tag: String?,
    val figure: String,
    val unit: String,
    val resetClock: String?,
    val countdown: String?,
    val critical: String?,
    val spoken: String,
) {
    companion object {
        @Composable
        fun of(row: QuotaRow, tag: String?, remaining: Double, now: Instant, display: DisplaySettings): LeadText {
            val provider = providerName(row.provider.provider)
            val window = windowName(row.window)
            val resetsAt = row.window.resetsAt
            val figure = percentText(display.shown(remaining))
            val critical = stringResource(R.string.overview_critical).takeIf { row.isCritical }
            val spoken = stringResource(
                display.leadDescription(),
                listOfNotNull(provider, tag).joinToString(" "),
                window,
                figure,
                resetDescription(resetsAt, now),
            )
            return LeadText(
                name = stringResource(R.string.provider_window, provider, window),
                tag = tag,
                figure = figure,
                unit = stringResource(display.shareLabel()),
                resetClock = resetsAt?.let { clockText(it, now) },
                countdown = resetsAt?.let { countdownText(it, now) },
                critical = critical,
                spoken = spoken + critical?.let { " $it." }.orEmpty(),
            )
        }
    }
}

@Composable
private fun LeadFigures(text: LeadText, row: QuotaRow, remaining: Double, block: BlockColors) {
    val live by LiveMode.status.collectAsStateWithLifecycle()
    val (inline, below) = if ((text.tag?.length ?: 0) <= Lead.INLINE_TAG) text.tag to null else null to text.tag
    Column(Modifier.clearAndSetSemantics { contentDescription = text.spoken }) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                withAccountTag(text.name, inline, block.muted),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            text.critical?.let { CriticalPill(it) }
        }
        below?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodyMedium,
                color = block.muted,
                maxLines = 1,
                overflow = TextOverflow.MiddleEllipsis,
            )
        }
        Share(text.figure, text.unit, block.muted)
        PaceMeter(
            remaining = remaining,
            timeLeft = row.elapsedShare?.let { 1 - it },
            colors = block.meter,
            modifier = Modifier.padding(top = 10.dp, bottom = 14.dp),
            height = Lead.METER,
            live = live.session?.window?.matches(row) == true,
        )
        Reset(text, block.muted)
    }
}

/** The share, which rolls to its new value when a refresh changes it. */
@Composable
private fun Share(figure: String, unit: String, muted: Color) {
    val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    val effects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        AnimatedContent(
            targetState = figure,
            modifier = Modifier.alignByBaseline(),
            transitionSpec = {
                val enter = slideInVertically(spatial) { it / Lead.ROLL } + fadeIn(effects)
                val exit = slideOutVertically(spatial) { -it / Lead.ROLL } + fadeOut(effects)
                enter togetherWith exit using SizeTransform(clip = false)
            },
            label = "share",
        ) { Text(it, style = Look.figures.hero, maxLines = 1) }
        Text(
            unit,
            style = MaterialTheme.typography.titleLarge,
            color = muted,
            modifier = Modifier.alignByBaseline(),
        )
    }
}

@Composable
private fun CriticalPill(text: String) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier
            .background(scheme.error, CircleShape)
            .padding(start = 6.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CriticalMark(tint = scheme.onError)
        Text(text, style = MaterialTheme.typography.labelLarge, color = scheme.onError)
    }
}

/** When the window returns on the row step, and how long that takes at the line's end. */
@Composable
private fun Reset(text: LeadText, muted: Color) {
    val inline = Look.figures.inline
    if (text.resetClock == null) {
        Text(stringResource(R.string.overview_no_reset), style = inline, color = muted)
        return
    }
    Text(stringResource(R.string.overview_resets_label), style = MaterialTheme.typography.bodyMedium, color = muted)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            text.resetClock,
            style = Look.figures.row,
            modifier = Modifier
                .weight(1f)
                .alignByBaseline(),
        )
        text.countdown?.let { Text(it, style = inline, color = muted, modifier = Modifier.alignByBaseline()) }
    }
}
