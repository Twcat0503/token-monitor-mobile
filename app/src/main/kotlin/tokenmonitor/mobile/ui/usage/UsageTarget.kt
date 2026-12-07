package tokenmonitor.mobile.ui.usage

import androidx.compose.runtime.saveable.Saver
import tokenmonitor.mobile.core.prefs.RankPeriod

/** A tool or model whose detail is open, and the period it shows. Tool names are hub client ids (`claude`). */
data class UsageTarget(val kind: Kind, val name: String, val period: RankPeriod) {
    enum class Kind { Tool, Model }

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
