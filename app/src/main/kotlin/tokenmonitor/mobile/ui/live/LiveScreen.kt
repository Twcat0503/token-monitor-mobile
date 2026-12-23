package tokenmonitor.mobile.ui.live

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.live.LiveEnd
import tokenmonitor.mobile.core.live.LiveFigure
import tokenmonitor.mobile.core.live.LiveLength
import tokenmonitor.mobile.core.live.LiveSession
import tokenmonitor.mobile.core.model.StatsSnapshot
import tokenmonitor.mobile.core.summary.AccountLabels
import tokenmonitor.mobile.core.summary.QuotaRow
import tokenmonitor.mobile.core.summary.QuotaSummary
import tokenmonitor.mobile.core.surface.SurfaceReading
import tokenmonitor.mobile.core.surface.WindowKey
import tokenmonitor.mobile.data.DisplaySettings
import tokenmonitor.mobile.live.LiveMode
import tokenmonitor.mobile.live.LivePlace
import tokenmonitor.mobile.live.LiveSettings
import tokenmonitor.mobile.live.LiveStatus
import tokenmonitor.mobile.live.LiveSupport
import tokenmonitor.mobile.live.Promotion
import tokenmonitor.mobile.ui.common.Hairline
import tokenmonitor.mobile.ui.common.PageMargin
import tokenmonitor.mobile.ui.common.PageMaxWidth
import tokenmonitor.mobile.ui.common.SectionHeading
import tokenmonitor.mobile.ui.common.clockText
import tokenmonitor.mobile.ui.common.countdownText
import tokenmonitor.mobile.ui.common.liveText
import tokenmonitor.mobile.ui.common.providerName
import tokenmonitor.mobile.ui.common.windowLengthText
import tokenmonitor.mobile.ui.common.windowName
import tokenmonitor.mobile.ui.settings.ChoiceDialog
import tokenmonitor.mobile.ui.settings.ValueRow
import tokenmonitor.mobile.ui.theme.FieldShape
import tokenmonitor.mobile.ui.theme.Station
import tokenmonitor.mobile.ui.usage.Note
import java.time.Instant

/**
 * Starts and stops live mode: which window to follow, what to show first, until when, and whether this phone shows
 * it outside the notification shade. A running session takes the place of the choices but what to show first.
 */
@Composable
fun LiveScreen(
    status: LiveStatus,
    snapshot: StatsSnapshot?,
    display: DisplaySettings,
    now: Instant,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    onFigure: (LiveFigure) -> Unit,
) {
    val support = rememberSupport()
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding),
    ) {
        val session = status.session
        if (session != null) Running(session, now) else Intro()
        Column(Modifier.widthIn(max = PageMaxWidth)) {
            if (session != null) {
                StopButton()
                FigureSection(display, status, now, onFigure)
            } else {
                Setup(status, snapshot, display, now, support, onFigure)
            }
            PhoneSection(support, status)
        }
    }
}

/** Read again on every return to the app, which is also when a running session can pick up a new permission. */
@Composable
private fun rememberSupport(): LiveSupport {
    val context = LocalContext.current
    var support by remember { mutableStateOf(LiveSupport.of(context)) }
    LifecycleResumeEffect(context) {
        val fresh = LiveSupport.of(context)
        if (fresh != support) LiveMode.refresh(context)
        support = fresh
        onPauseOrDispose {}
    }
    return support
}

/** Navy from edge to edge, as the bar above it, with its content on the page column. */
@Composable
private fun Band(content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .background(Station.colors.shell),
    ) {
        Column(
            Modifier
                .widthIn(max = PageMaxWidth)
                .padding(start = PageMargin, end = PageMargin, top = 4.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) { content() }
    }
}

@Composable
private fun Intro() = Band {
    Text(
        stringResource(R.string.live_intro_title),
        style = MaterialTheme.typography.headlineMedium,
        color = Station.colors.onShell,
        modifier = Modifier.semantics { heading() },
    )
    Text(
        stringResource(R.string.live_intro_body),
        style = MaterialTheme.typography.bodyMedium,
        color = Station.colors.onShellMuted,
    )
}

@Composable
private fun Running(session: LiveSession, now: Instant) {
    val key = session.window
    val window = windowName(LocalResources.current, key.kind, key.label)
    Band {
        Text(
            stringResource(R.string.provider_window, providerName(key.provider), window),
            style = MaterialTheme.typography.titleMedium,
            color = Station.colors.onShell,
            modifier = Modifier.semantics { heading() },
        )
        Column(Modifier.semantics(mergeDescendants = true) {}) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    stringResource(R.string.live_until_label),
                    style = Station.figures.inline,
                    color = Station.colors.onShellMuted,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    countdownText(session.endsAt, now),
                    style = Station.figures.inline,
                    color = Station.colors.onShellMuted,
                )
            }
            Text(clockText(session.endsAt, now), style = Station.figures.row, color = Station.colors.onShell)
        }
    }
}

@Composable
private fun StopButton() {
    val context = LocalContext.current
    MainButton(stringResource(R.string.live_stop)) { LiveMode.stop(context) }
}

/** The window and end the user picked, else the Overview board's window and the first end on offer. */
@Composable
private fun Setup(
    status: LiveStatus,
    snapshot: StatsSnapshot?,
    display: DisplaySettings,
    now: Instant,
    support: LiveSupport,
    onFigure: (LiveFigure) -> Unit,
) {
    val windows = snapshot?.let { SurfaceReading.choices(it, now, display.view) }.orEmpty()
    var picked by rememberSaveable { mutableStateOf<String?>(null) }
    var length by rememberSaveable { mutableStateOf<LiveLength?>(null) }
    val chosen = windows.firstOrNull { it.first.encode() == picked } ?: boardWindow(windows, display)
    val resetsAt = chosen?.second?.window?.resetsAt
    val lengths = LiveLength.offered(resetsAt, now)
    val ending = length?.takeIf { it in lengths } ?: lengths.first()
    status.ended?.let { EndedNote(it, now) }
    SectionHeading(stringResource(R.string.live_window))
    if (chosen == null) {
        Note(stringResource(R.string.widget_config_no_windows))
        return
    }
    WindowRow(chosen, windows, snapshot, display, now) { picked = it.encode() }
    FigureSection(display, status, now, onFigure)
    SectionHeading(stringResource(R.string.live_ends))
    LengthRows(lengths, ending, resetsAt, now) { length = it }
    StartButton(support) { context ->
        LiveSession.start(chosen.first, ending, resetsAt, Instant.now())?.let { LiveMode.start(context, it) }
    }
}

private fun boardWindow(
    windows: List<Pair<WindowKey, QuotaRow>>,
    display: DisplaySettings,
): Pair<WindowKey, QuotaRow>? {
    val tightest = QuotaSummary.tightest(windows.map { it.second })
    return windows.firstOrNull { display.overview.board?.matches(it.second) == true }
        ?: windows.firstOrNull { it.second === tightest }
        ?: windows.firstOrNull()
}

@Composable
private fun WindowRow(
    chosen: Pair<WindowKey, QuotaRow>,
    windows: List<Pair<WindowKey, QuotaRow>>,
    snapshot: StatsSnapshot?,
    display: DisplaySettings,
    now: Instant,
    onPick: (WindowKey) -> Unit,
) {
    var picking by rememberSaveable { mutableStateOf(false) }
    val providers = snapshot?.limits?.providers.orEmpty()
    val account = { row: QuotaRow ->
        AccountLabels.full(row.provider, display.view)
            .takeIf { AccountLabels.hasOtherAccounts(row.provider, providers, display.view) }
    }
    val row = chosen.second
    val reset = row.window.resetsAt?.let { stringResource(R.string.overview_resets_at, clockText(it, now)) }
        ?: stringResource(R.string.overview_no_reset)
    ValueRow(label(row), listOfNotNull(account(row), reset).joinToString(" · ")) { picking = true }
    Hairline(Modifier.padding(horizontal = PageMargin))
    if (picking) {
        ChoiceDialog(
            title = stringResource(R.string.live_window),
            options = windows,
            current = chosen,
            label = { label(it.second) },
            caption = { account(it.second) },
            onSelect = { onPick(it.first) },
            onDismiss = { picking = false },
        )
    }
}

/** What the session puts first; while one runs, with its latest reading. */
@Composable
private fun FigureSection(display: DisplaySettings, status: LiveStatus, now: Instant, onPick: (LiveFigure) -> Unit) {
    var picking by rememberSaveable { mutableStateOf(false) }
    val figure = display.liveFigure
    SectionHeading(stringResource(R.string.live_figure))
    val body = if (status.session == null || figure == LiveFigure.QuotaLeft) {
        figureBody(figure)
    } else {
        val rate = status.rate?.takeIf { now.isBefore(it.until) }?.rate
        rate?.liveText(LocalResources.current, display)?.let { stringResource(R.string.live_rate_latest, it) }
            ?: stringResource(R.string.live_rate_none)
    }
    ValueRow(figureName(figure), body) { picking = true }
    Hairline(Modifier.padding(horizontal = PageMargin))
    if (picking) {
        ChoiceDialog(
            title = stringResource(R.string.live_figure),
            options = LiveFigure.entries,
            current = figure,
            label = { figureName(it) },
            caption = { figureBody(it) },
            header = stringResource(R.string.live_figure_body),
            onSelect = onPick,
            onDismiss = { picking = false },
        )
    }
}

@Composable
private fun figureName(figure: LiveFigure): String = stringResource(
    when (figure) {
        LiveFigure.QuotaLeft -> R.string.live_figure_quota
        LiveFigure.OutputSpeed -> R.string.trends_speed
        LiveFigure.TokenBurn -> R.string.live_figure_burn
    },
)

@Composable
private fun figureBody(figure: LiveFigure): String = stringResource(
    when (figure) {
        LiveFigure.QuotaLeft -> R.string.live_figure_quota_body
        LiveFigure.OutputSpeed -> R.string.live_figure_speed_body
        LiveFigure.TokenBurn -> R.string.live_figure_burn_body
    },
)

@Composable
private fun label(row: QuotaRow): String =
    stringResource(R.string.provider_window, providerName(row.provider.provider), windowName(row.window))

@Composable
private fun LengthRows(
    lengths: List<LiveLength>,
    current: LiveLength,
    resetsAt: Instant?,
    now: Instant,
    onPick: (LiveLength) -> Unit,
) {
    Column(Modifier.selectableGroup()) {
        lengths.forEach { length ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .selectable(selected = length == current, role = Role.RadioButton) { onPick(length) }
                    .padding(horizontal = PageMargin),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RadioButton(selected = length == current, onClick = null)
                Text(lengthText(length, resetsAt, now), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
    Hairline(Modifier.padding(horizontal = PageMargin))
}

@Composable
private fun lengthText(length: LiveLength, resetsAt: Instant?, now: Instant): String {
    val duration = length.duration
    return when {
        duration != null -> stringResource(R.string.live_ends_after, windowLengthText(duration.toMinutes()))
        resetsAt != null -> stringResource(R.string.live_ends_reset, clockText(resetsAt, now))
        else -> stringResource(R.string.overview_resets_label)
    }
}

/** Asks for the notification permission here, where its use is plain; without it there would be nothing to see. */
@Composable
private fun StartButton(support: LiveSupport, onStart: (Context) -> Unit) {
    val context = LocalContext.current
    var refused by rememberSaveable { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        refused = !granted
        if (granted) onStart(context)
    }
    MainButton(stringResource(R.string.live_start)) {
        when {
            needsPermission(context) -> permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            LiveSupport.of(context).notifications -> onStart(context)
            else -> refused = true
        }
    }
    if (refused && !support.notifications) {
        Text(
            stringResource(R.string.live_notifications_off),
            style = MaterialTheme.typography.bodyMedium,
            color = Station.colors.critical,
            modifier = Modifier.padding(start = PageMargin, end = PageMargin, top = 12.dp),
        )
        TextButton(
            onClick = { LiveSettings.openNotifications(context) },
            modifier = Modifier.padding(horizontal = PageMargin - TextButtonInset),
        ) { Text(stringResource(R.string.live_open_notifications)) }
    }
}

private fun needsPermission(context: Context): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
    PackageManager.PERMISSION_GRANTED

@Composable
private fun MainButton(text: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = FieldShape,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = PageMargin, end = PageMargin, top = 20.dp),
    ) { Text(text) }
}

/** Where the phone shows the session besides the shade, and what to do when it stops it. */
@Composable
private fun PhoneSection(support: LiveSupport, status: LiveStatus) {
    val context = LocalContext.current
    val place = remember { LivePlace.ofThisPhone() }
    SectionHeading(stringResource(R.string.live_this_phone))
    when {
        support.promotion == Promotion.Unsupported -> Note(stringResource(R.string.live_place_unsupported))

        // Until notifications are allowed, ColorOS leaves its switch out of the page this row opens.
        support.notifications -> {
            val body = when {
                support.promotion == Promotion.Off -> place.howTo
                status.session != null && !status.promoted -> R.string.live_place_missing
                else -> R.string.live_place_on
            }
            ValueRow(stringResource(place.title), stringResource(body)) { LiveSettings.openPromotion(context) }
            Hairline(Modifier.padding(horizontal = PageMargin))
        }
    }
    ValueRow(stringResource(R.string.live_stops_early), stringResource(R.string.live_stops_early_body)) {
        LiveSettings.openAppDetails(context)
    }
    Hairline(Modifier.padding(horizontal = PageMargin))
}

/** Why the notification is gone, unless the user stopped it. */
@Composable
private fun EndedNote(ended: LiveStatus.Ended, now: Instant) {
    val text = when (ended.reason) {
        LiveEnd.Stopped -> return
        LiveEnd.TimeUp -> R.string.live_ended_time
        LiveEnd.WindowReset -> R.string.live_ended_reset
        LiveEnd.Dismissed -> R.string.live_ended_dismissed
        LiveEnd.SourceChanged -> R.string.live_ended_source
        LiveEnd.Hidden -> R.string.live_ended_hidden
    }
    Note(stringResource(text, clockText(ended.at, now)))
}

/** A text button's own horizontal padding, pulled back so its label starts on the page margin. */
private val TextButtonInset = 12.dp
