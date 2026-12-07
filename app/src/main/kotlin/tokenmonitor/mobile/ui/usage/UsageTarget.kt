package tokenmonitor.mobile.ui.usage

import androidx.compose.runtime.saveable.Saver
import tokenmonitor.mobile.core.model.PeriodSummary
import tokenmonitor.mobile.core.model.StatsSnapshot
import tokenmonitor.mobile.core.prefs.RankPeriod
import tokenmonitor.mobile.core.summary.Rankings
import tokenmonitor.mobile.data.DisplaySettings
import java.time.Instant

/**
 * A tool, model, project or session whose detail is open, and the period it shows. Tool names are hub client ids
 * (`claude`), projects their canonical key and sessions the hub's `client:sessionId` key. A session belongs to its
 * period, so its detail never switches period.
 */
data class UsageTarget(val kind: Kind, val name: String, val period: RankPeriod) {
    enum class Kind { Tool, Model, Project, Session }

    /** This detail in [other], or itself when it cannot switch. */
    fun inPeriod(other: RankPeriod): UsageTarget = if (kind == Kind.Session) this else copy(period = other)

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

/** What an open detail draws from and where its controls lead. */
class DetailPage(
    val target: UsageTarget,
    val snapshot: StatsSnapshot,
    val display: DisplaySettings,
    val now: Instant,
    val onPeriod: (RankPeriod) -> Unit,
    val onOpen: (UsageTarget) -> Unit,
) {
    val summary: PeriodSummary? get() = Rankings.period(snapshot.periods, target.period)
}
