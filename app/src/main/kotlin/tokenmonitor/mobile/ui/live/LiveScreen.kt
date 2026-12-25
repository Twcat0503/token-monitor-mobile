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
import tokenmonitor.mobile.core.live.SpeedPrefs
import tokenmonitor.mobile.core.model.StatsSnapshot
import tokenmonitor.mobile.core.summary.AccountLabels
import tokenmonitor.mobile.core.summary.QuotaRow
import tokenmonitor.mobile.core.surface.SurfaceReading
import tokenmonitor.mobile.core.surface.WindowKey
import tokenmonitor.mobile.data.DisplaySettings
import tokenmonitor.mobile.data.LiveIcon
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
import tokenmonitor.mobile.ui.common.drawable
import tokenmonitor.mobile.ui.common.liveText
import tokenmonitor.mobile.ui.common.providerName
import tokenmonitor.mobile.ui.common.title
import tokenmonitor.mobile.ui.common.windowLengthText
import tokenmonitor.mobile.ui.common.windowName
import tokenmonitor.mobile.ui.overview.LeadWindow
import tokenmonitor.mobile.ui.theme.Look
import java.time.Instant

/**
 * Starts and stops live mode: which window to follow or only the token speed, until when, how it looks, and whether
 * this phone shows it outside the notification shade. A running session takes the place of the first two; how it
 * looks can be changed at any time. [notificationsOff]: the Quick Settings tile led here, because notifications are
 * off; the page says so first.
 */
@Composable
fun LiveScreen(
    status: LiveStatus,
    snapshot: StatsSnapshot?,
    display: DisplaySettings,
    now: Instant,
    contentPadding: PaddingValues,
    notificationsOff: Boolean,
    actions: LiveActions,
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
            val speedOnly = session.window == null
            FigureSection(display, status, now, speedOnly, actions.onFigure)
            SpeedLook(status, snapshot, display, now, speedOnly, actions)
        } else {
            Intro()
            if (notificationsOff && !support.notifications) NotificationsOff()
            Setup(status, snapshot, display, now, support, actions)
        }
        PhoneSection(support, status, display.liveIcon, actions.onIcon)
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

/** What the session follows, a window as the Overview would lead with it, until when, and the button to end it. */
@Composable
private fun Running(session: LiveSession, snapshot: StatsSnapshot?, display: DisplaySettings, now: Instant) {
    val context = LocalContext.current
    val key = session.window
    val row = remember(snapshot, key, now, display.view) {
        snapshot?.let { SurfaceReading.choices(it, now, display.view) }.orEmpty()
            .firstOrNull { key?.matches(it.second) == true }?.second
    }
    if (key == null) {
        SectionHeading(stringResource(R.string.live_speed_only), first = true)
    } else if (row != null) {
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
    actions: LiveActions,
) {
    val windows = snapshot?.let { SurfaceReading.choices(it, now, display.view) }.orEmpty()
    var picked by rememberSaveable { mutableStateOf<String?>(null) }
    var speedOnly by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var length by rememberSaveable { mutableStateOf<LiveLength?>(null) }
    val choice = LiveChoice(
        window = WindowKey.decode(picked) ?: display.live.window,
        length = length ?: display.live.length,
        speedOnly = speedOnly ?: display.live.speedOnly,
    )
    val plan = LivePlan.of(windows, choice, display.overview.board, now)
    status.ended?.let { EndedNote(it, now) }
    SectionHeading(stringResource(R.string.live_follow))
    FollowRow(windows.firstOrNull { it.first == plan.window }, windows, snapshot, display, now) {
        speedOnly = it == null
        if (it != null) picked = it.encode()
    }
    val followsSpeed = plan.window == null
    FigureSection(display, status, now, followsSpeed, actions.onFigure)
    SectionHeading(stringResource(R.string.live_ends))
    LengthRows(plan.lengths, plan.length, plan.row?.window?.resetsAt, now) { length = it }
    StartButton(support) { context ->
        plan.start(Instant.now())?.let {
            LiveMode.start(context, it)
            actions.onStarted(LiveChoice(plan.window, plan.length, speedOnly = followsSpeed))
        }
    }
    // Below the button: it can wait until the session runs.
    SpeedLook(status, snapshot, display, now, followsSpeed, actions)
}

/** What to follow: one of the [windows], or with null the token speed alone. */
@Composable
private fun FollowRow(
    chosen: Pair<WindowKey, QuotaRow>?,
    windows: List<Pair<WindowKey, QuotaRow>>,
    snapshot: StatsSnapshot?,
    display: DisplaySettings,
    now: Instant,
    onPick: (WindowKey?) -> Unit,
) {
    var picking by rememberSaveable { mutableStateOf(false) }
    val providers = snapshot?.limits?.providers.orEmpty()
    val account = { row: QuotaRow ->
        AccountLabels.full(row.provider, display.view)
            .takeIf { AccountLabels.hasOtherAccounts(row.provider, providers, display.view) }
    }
    val name = @Composable { row: QuotaRow? -> row?.let { label(it) } ?: stringResource(R.string.live_speed_only) }
    val speedBody = stringResource(R.string.live_speed_only_body)
    val body = chosen?.second?.let { row ->
        val reset = row.window.resetsAt?.let { stringResource(R.string.overview_resets_at, clockText(it, now)) }
            ?: stringResource(R.string.overview_no_reset)
        listOfNotNull(account(row), reset).joinToString(" · ")
    }
    ValueRow(name(chosen?.second), body ?: speedBody) { picking = true }
    if (picking) {
        ChoiceSheet(
            title = stringResource(R.string.live_follow),
            options = listOf(null) + windows,
            current = chosen,
            label = { name(it?.second) },
            caption = { option -> if (option == null) speedBody else account(option.second) },
            onSelect = { onPick(it?.first) },
            onDismiss = { picking = false },
        )
    }
}

/** Where a speed is on show: its sources while a session runs, then whose it is, with which names and for how long. */
@Composable
private fun SpeedLook(
    status: LiveStatus,
    snapshot: StatsSnapshot?,
    display: DisplaySettings,
    now: Instant,
    speedOnly: Boolean,
    actions: LiveActions,
) {
    if (!speedOnly && display.liveFigure == LiveFigure.QuotaLeft) return
    status.rate?.takeIf { now.isBefore(it.until) }?.let { SpeedSources(it, display) }
    SpeedSection(display.speed, snapshot?.devices.orEmpty(), speedOnly, actions.onSpeed)
}

/** What the session puts first, or with [speedOnly] which speed it shows; while one runs, with its latest reading. */
@Composable
private fun FigureSection(
    display: DisplaySettings,
    status: LiveStatus,
    now: Instant,
    speedOnly: Boolean,
    onPick: (LiveFigure) -> Unit,
) {
    var picking by rememberSaveable { mutableStateOf(false) }
    val figure = if (speedOnly) display.liveFigure.asSpeed else display.liveFigure
    val title = stringResource(if (speedOnly) R.string.live_speed else R.string.live_figure)
    SectionHeading(title)
    val body = if (status.session == null || figure == LiveFigure.QuotaLeft) {
        figureBody(figure)
    } else {
        val rate = status.rate?.takeIf { now.isBefore(it.until) }?.rate
        rate?.liveText(LocalResources.current, display, figure)?.let { stringResource(R.string.live_rate_latest, it) }
            ?: stringResource(if (speedOnly) R.string.live_speed_idle else R.string.live_rate_none)
    }
    ValueRow(stringResource(figure.title), body) { picking = true }
    if (speedOnly) QuietLine(stringResource(R.string.live_speed_only_note))
    if (picking) {
        ChoiceSheet(
            title = title,
            options = LiveFigure.entries.filter { !speedOnly || it != LiveFigure.QuotaLeft },
            current = figure,
            label = { stringResource(it.title) },
            caption = { figureBody(it) },
            header = stringResource(R.string.live_figure_body).takeUnless { speedOnly },
            onSelect = onPick,
            onDismiss = { picking = false },
        )
    }
}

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
private fun PhoneSection(support: LiveSupport, status: LiveStatus, icon: LiveIcon, onIcon: (LiveIcon) -> Unit) {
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
            status.session != null && status.session.window == null && status.rate == null -> R.string.live_place_idle
            status.session != null && !status.promoted -> R.string.live_place_missing
            else -> R.string.live_place_on
        }
        ValueRow(stringResource(where.title), stringResource(body), index, count) {
            LiveSettings.openPromotion(context)
        }
    }
    var picking by rememberSaveable { mutableStateOf(false) }
    val mark: GroupRow = { index, count ->
        ValueRow(stringResource(R.string.live_icon), stringResource(icon.title), index, count) { picking = true }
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
    RowGroup(listOfNotNull(place.takeIf { offersPlace }, mark, tile.takeIf { hasTile }, early))
    if (picking) {
        ChoiceSheet(
            title = stringResource(R.string.live_icon),
            options = LiveIcon.entries,
            current = icon,
            label = { stringResource(it.title) },
            header = stringResource(R.string.live_icon_body),
            icon = { it.drawable },
            onSelect = onIcon,
            onDismiss = { picking = false },
        )
    }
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
