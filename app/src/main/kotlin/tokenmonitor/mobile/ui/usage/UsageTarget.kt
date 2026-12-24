package tokenmonitor.mobile.ui.usage

import androidx.compose.runtime.saveable.Saver
import tokenmonitor.mobile.core.model.PeriodSummary
import tokenmonitor.mobile.core.model.StatsSnapshot
import tokenmonitor.mobile.core.prefs.RankPeriod
import tokenmonitor.mobile.core.summary.Rankings
import tokenmonitor.mobile.data.DisplaySettings
import tokenmonitor.mobile.ui.HistoryState
import java.time.Instant

/**
 * A tool, model, project, session or History day whose detail is open, and the period it shows. Tool names are hub
 * client ids (`claude`), projects their canonical key, sessions the hub's `client:sessionId` key and days an ISO
 * date. A session belongs to its period, and a day or a trend to History, so their details never switch period.
 */
data class UsageTarget(val kind: Kind, val name: String, val period: RankPeriod) {
    enum class Kind {
        Tool,
        Model,
        Project,
        Session,
        Day,

        /** A tool's or model's days in the range the Trends page shows, which has nothing to do with the period. */
        ToolTrend,
        ModelTrend,
        ;

        val readsHistory: Boolean get() = this == Day || this == ToolTrend || this == ModelTrend
    }

    /** This detail in [other], or itself when it cannot switch. */
    fun inPeriod(other: RankPeriod): UsageTarget =
        if (kind == Kind.Session || kind.readsHistory) this else copy(period = other)

    companion object {
        /** The open details, the last one on top, kept across configuration changes and process death. */
        val StackSaver: Saver<List<UsageTarget>, List<String>> = Saver(
            save = { stack -> stack.flatMap { listOf(it.kind.name, it.name, it.period.name) } },
            restore = { flat ->
                flat.chunked(FIELDS).filter { it.size == FIELDS }.mapNotNull { (kind, name, period) ->
                    val k = Kind.entries.firstOrNull { it.name == kind }
                    val p = RankPeriod.entries.firstOrNull { it.name == period }
                    if (k != null && p != null) UsageTarget(k, name, p) else null
                }
            },
        )

        private const val FIELDS = 3
    }
}

/** What an open detail draws from and where its controls lead; [history] is read by days and trends only. */
class DetailPage(
    val target: UsageTarget,
    val snapshot: StatsSnapshot,
    val display: DisplaySettings,
    val now: Instant,
    val onPeriod: (RankPeriod) -> Unit,
    val onOpen: (UsageTarget) -> Unit,
    val trends: TrendActions,
    val history: HistoryState = HistoryState(),
    /** Puts another detail in this one's place, as a day's previous and next days do. */
    val onStep: (UsageTarget) -> Unit = onOpen,
) {
    val summary: PeriodSummary? get() = Rankings.period(snapshot.periods, target.period)
}
