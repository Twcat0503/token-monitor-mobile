package tokenmonitor.mobile.ui.live

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.live.LiveChoice
import tokenmonitor.mobile.core.live.LiveEnd
import tokenmonitor.mobile.core.live.LiveFigure
import tokenmonitor.mobile.core.live.LiveLength
import tokenmonitor.mobile.core.live.LivePlan
import tokenmonitor.mobile.core.live.LiveSession
import tokenmonitor.mobile.core.model.StatsSnapshot
import tokenmonitor.mobile.core.summary.AccountLabels
import tokenmonitor.mobile.core.summary.QuotaRow
import tokenmonitor.mobile.core.surface.SurfaceReading
import tokenmonitor.mobile.core.surface.WindowKey
import tokenmonitor.mobile.data.DisplaySettings
import tokenmonitor.mobile.live.LiveMode
import tokenmonitor.mobile.live.LivePlace
import tokenmonitor.mobile.live.LiveSettings
import tokenmonitor.mobile.live.LiveStatus
import tokenmonitor.mobile.live.LiveSupport
import tokenmonitor.mobile.live.LiveTileService
import tokenmonitor.mobile.live.Promotion
import tokenmonitor.mobile.ui.common.ChoiceSheet
import tokenmonitor.mobile.ui.common.CriticalMark
import tokenmonitor.mobile.ui.common.GroupRow
import tokenmonitor.mobile.ui.common.MainButton
import tokenmonitor.mobile.ui.common.OptionRow
import tokenmonitor.mobile.ui.common.Panel
import tokenmonitor.mobile.ui.common.QuietLine
import tokenmonitor.mobile.ui.common.RowGroup
import tokenmonitor.mobile.ui.common.SectionHeading
import tokenmonitor.mobile.ui.common.SheetMargin
import tokenmonitor.mobile.ui.common.SideButton
import tokenmonitor.mobile.ui.common.TextEdge
import tokenmonitor.mobile.ui.common.ValueRow
import tokenmonitor.mobile.ui.common.clockText
import tokenmonitor.mobile.ui.common.countdownText
import tokenmonitor.mobile.ui.common.liveText
import tokenmonitor.mobile.ui.common.providerName
import tokenmonitor.mobile.ui.common.windowLengthText
import tokenmonitor.mobile.ui.common.windowName
import tokenmonitor.mobile.ui.overview.LeadWindow
import tokenmonitor.mobile.ui.theme.Look
import java.time.Instant

/**
 * Starts and stops live mode: which window to follow, what to show first, until when, and whether this phone shows
 * it outside the notification shade. A running session takes the place of the choices but what to show first.
 * [notificationsOff]: the Quick Settings tile led here, because notifications are off; the page says so first.
 */
@Composable
fun LiveScreen(
    status: LiveStatus,
    snapshot: StatsSnapshot?,
    display: DisplaySettings,
    now: Instant,
    contentPadding: PaddingValues,
    notificationsOff: Boolean,
    onFigure: (LiveFigure) -> Unit,
    onStarted: (LiveChoice) -> Unit,
    modifier: Modifier = Modifier,
) {
    val support = rememberSupport()
    val scroll = rememberScrollState()
    BackToTop(status.session != null, scroll)
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(contentPadding),
    ) {
        val session = status.session
        if (session != null) {
            Running(session, snapshot, display, now)
            FigureSection(display, status, now, onFigure)
        } else {
            Intro()
            if (notificationsOff && !support.notifications) NotificationsOff()
            Setup(status, snapshot, display, now, support, onFigure, onStarted)
        }
        PhoneSection(support, status)
        Spacer(Modifier.height(24.dp))
    }
}

/** Starting and stopping swap what the page leads with, so it goes back to where that is. */
@Composable
private fun BackToTop(running: Boolean, scroll: ScrollState) {
    var shown by rememberSaveable { mutableStateOf(running) }
    LaunchedEffect(running) {
        if (running != shown) {
            shown = running
            scroll.animateScrollTo(0)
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

@Composable
private fun Intro() {
    Column(
        Modifier.padding(start = TextEdge, end = TextEdge, top = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            stringResource(R.string.live_intro_title),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            stringResource(R.string.live_intro_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** The followed window as the Overview would lead with it, until when, and the button that ends the session. */
@Composable
private fun Running(session: LiveSession, snapshot: StatsSnapshot?, display: DisplaySettings, now: Instant) {
    val context = LocalContext.current
    val key = session.window
    val row = remember(snapshot, key, now, display.view) {
        snapshot?.let { SurfaceReading.choices(it, now, display.view) }.orEmpty()
            .firstOrNull { key.matches(it.second) }?.second
    }
    if (row != null) {
        val tag = AccountLabels.full(row.provider, display.view)
            .takeIf {
                AccountLabels.hasOtherAccounts(row.provider, snapshot?.limits?.providers.orEmpty(), display.view)
            }
        LeadWindow(row, tag, now, display, Modifier.padding(horizontal = SheetMargin))
    } else {
        val window = windowName(LocalResources.current, key.kind, key.label)
        SectionHeading(stringResource(R.string.provider_window, providerName(key.provider), window), first = true)
    }
    Spacer(Modifier.height(SheetMargin))
    Panel {
        Row(
            Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {},
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                stringResource(R.string.live_until_label),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier
                    .weight(1f)
                    .alignByBaseline(),
            )
            Text(
                countdownText(session.endsAt, now),
                style = Look.figures.inline,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.alignByBaseline(),
            )
            Text(clockText(session.endsAt, now), style = Look.figures.inline, modifier = Modifier.alignByBaseline())
        }
    }
    SideButton(stringResource(R.string.live_stop), { LiveMode.stop(context) }, WideButton, large = true)
}

/** The window and end the user picked here, else those [LivePlan] starts with. */
@Composable
private fun Setup(
    status: LiveStatus,
    snapshot: StatsSnapshot?,
    display: DisplaySettings,
    now: Instant,
    support: LiveSupport,
    onFigure: (LiveFigure) -> Unit,
    onStarted: (LiveChoice) -> Unit,
) {
    val windows = snapshot?.let { SurfaceReading.choices(it, now, display.view) }.orEmpty()
    var picked by rememberSaveable { mutableStateOf<String?>(null) }
    var length by rememberSaveable { mutableStateOf<LiveLength?>(null) }
    val choice = LiveChoice(WindowKey.decode(picked) ?: display.live.window, length ?: display.live.length)
    val plan = LivePlan.of(windows, choice, display.overview.board, now)
    status.ended?.let { EndedNote(it, now) }
    SectionHeading(stringResource(R.string.live_window))
    if (plan == null) {
        QuietLine(stringResource(R.string.widget_config_no_windows))
        return
    }
    WindowRow(plan.window to plan.row, windows, snapshot, display, now) { picked = it.encode() }
    FigureSection(display, status, now, onFigure)
    SectionHeading(stringResource(R.string.live_ends))
    LengthRows(plan.lengths, plan.length, plan.row.window.resetsAt, now) { length = it }
    StartButton(support) { context ->
        plan.start(Instant.now())?.let {
            LiveMode.start(context, it)
            onStarted(LiveChoice(plan.window, plan.length))
        }
    }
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
    if (picking) {
        ChoiceSheet(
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
    if (picking) {
        ChoiceSheet(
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
        lengths.forEachIndexed { index, length ->
            OptionRow(length == current, index, lengths.size, onClick = { onPick(length) }) {
                Text(lengthText(length, resetsAt, now))
            }
        }
    }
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
    val start = {
        when {
            needsPermission(context) -> permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            LiveSupport.of(context).notifications -> onStart(context)
            else -> refused = true
        }
    }
    MainButton(stringResource(R.string.live_start), start, WideButton)
    if (refused && !support.notifications) NotificationsOff()
}

/** Why live mode did not start, and the way to the switch. */
@Composable
private fun NotificationsOff() {
    val context = LocalContext.current
    Row(
        Modifier
            .padding(start = TextEdge, end = TextEdge, top = 16.dp, bottom = 8.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        CriticalMark()
        Text(
            stringResource(R.string.live_notifications_off),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
        )
    }
    SideButton(
        stringResource(R.string.live_open_notifications),
        { LiveSettings.openNotifications(context) },
        Modifier.padding(start = TextEdge),
    )
}

private fun needsPermission(context: Context): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
    PackageManager.PERMISSION_GRANTED

private val WideButton = Modifier
    .fillMaxWidth()
    .padding(start = SheetMargin, end = SheetMargin, top = 16.dp)

/** Where the phone shows the session besides the shade, and what to do when it stops it. */
@Composable
private fun PhoneSection(support: LiveSupport, status: LiveStatus) {
    val context = LocalContext.current
    val where = remember { LivePlace.ofThisPhone() }
    SectionHeading(stringResource(R.string.live_this_phone))
    if (support.promotion == Promotion.Unsupported) QuietLine(stringResource(R.string.live_place_unsupported))
    var added by rememberSaveable { mutableStateOf(false) }
    // Until notifications are allowed, ColorOS leaves its switch out of the page this row opens.
    val offersPlace = support.promotion != Promotion.Unsupported && support.notifications
    val place: GroupRow = { index, count ->
        val body = when {
            support.promotion == Promotion.Off -> where.howTo
            status.session != null && !status.promoted -> R.string.live_place_missing
            else -> R.string.live_place_on
        }
        ValueRow(stringResource(where.title), stringResource(body), index, count) {
            LiveSettings.openPromotion(context)
        }
    }
    val tile: GroupRow = { index, count ->
        val body = stringResource(if (added) R.string.live_tile_added else R.string.live_tile_body)
        ValueRow(stringResource(R.string.live_tile), body, index, count) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) LiveTileService.offer(context) { added = it }
        }
    }
    val early: GroupRow = { index, count ->
        val body = stringResource(R.string.live_stops_early_body)
        ValueRow(stringResource(R.string.live_stops_early), body, index, count) { LiveSettings.openAppDetails(context) }
    }
    val hasTile = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    RowGroup(listOfNotNull(place.takeIf { offersPlace }, tile.takeIf { hasTile }, early))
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
    QuietLine(stringResource(text, clockText(ended.at, now)), Modifier.padding(top = 8.dp))
}
