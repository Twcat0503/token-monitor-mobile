package tokenmonitor.mobile.core.surface

import tokenmonitor.mobile.core.summary.QuotaRow

/**
 * Names a quota window across snapshots by provider id, window kind and label, so a widget can follow the window
 * the user picked. Account keys are left out on purpose: they are identity-bearing (privacy notes). When one
 * provider reports the same window for several accounts, the first in reset order is the one followed.
 */
data class WindowKey(val provider: String, val kind: String?, val label: String?) {
    fun matches(row: QuotaRow): Boolean = row.provider.provider == provider &&
        row.window.kind.orEmpty() == kind.orEmpty() &&
        row.window.label.orEmpty() == label.orEmpty()

    fun encode(): String = listOf(provider, kind.orEmpty(), label.orEmpty()).joinToString(SEPARATOR)

    companion object {
        /** ASCII unit separator: it cannot appear in a hub's provider ids, kinds or labels as typed by people. */
        private const val SEPARATOR = "\u001F"
        private const val PARTS = 3

        fun of(row: QuotaRow): WindowKey? =
            row.provider.provider?.let { WindowKey(it, row.window.kind, row.window.label) }

        fun decode(text: String?): WindowKey? {
            val parts = text?.split(SEPARATOR) ?: return null
            if (parts.size != PARTS || parts[0].isEmpty()) return null
            return WindowKey(parts[0], parts[1].ifEmpty { null }, parts[2].ifEmpty { null })
        }
    }
}
