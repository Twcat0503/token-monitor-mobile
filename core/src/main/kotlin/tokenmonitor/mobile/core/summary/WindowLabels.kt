package tokenmonitor.mobile.core.summary

import tokenmonitor.mobile.core.model.LimitWindow
import java.util.Locale

/**
 * The hub's own name for a window, when it says more than the window's kind. Upstream collectors name pools
 * such as "Gemini 5-hour" or "Premium", and upstream readers show that label first (`windowLabels.js`);
 * a label that only repeats the kind's default name ("Session", "5-hour", "Weekly") is left to the app, which
 * shows the kind in the user's language.
 */
object WindowLabels {
    private val KIND_DEFAULTS = mapOf(
        "session" to setOf("session", "5-hour"),
        "daily" to setOf("daily"),
        "weekly" to setOf("weekly"),
        "billing" to setOf("monthly"),
    )

    fun explicit(window: LimitWindow): String? {
        val label = window.label.nonBlank() ?: return null
        val defaults = KIND_DEFAULTS[window.kind].orEmpty()
        return label.takeUnless { it.lowercase(Locale.ROOT) in defaults }
    }
}
