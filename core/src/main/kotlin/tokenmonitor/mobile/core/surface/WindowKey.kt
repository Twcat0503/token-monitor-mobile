package tokenmonitor.mobile.core.surface

import tokenmonitor.mobile.core.summary.AccountLabels
import tokenmonitor.mobile.core.summary.QuotaRow

/**
 * Names a quota window across snapshots by provider id, window kind and label, plus the account's
 * [fingerprint][AccountLabels.fingerprint], so a widget keeps following the account the user picked when a
 * provider reports several. The account key itself is never stored (privacy notes). A key without an
 * account (saved by an older version, or for a hub that sends no account key) follows the first matching
 * window in reset order.
 */
data class WindowKey(val provider: String, val kind: String?, val label: String?, val account: String? = null) {
    fun matches(row: QuotaRow): Boolean = row.provider.provider == provider &&
        row.window.kind.orEmpty() == kind.orEmpty() &&
        row.window.label.orEmpty() == label.orEmpty() &&
        (account == null || AccountLabels.fingerprint(row.provider) == account)

    fun encode(): String = listOfNotNull(provider, kind.orEmpty(), label.orEmpty(), account).joinToString(SEPARATOR)

    companion object {
        /** ASCII unit separator: it cannot appear in a hub's provider ids, kinds or labels as typed by people. */
        private const val SEPARATOR = "\u001F"
        private const val PARTS_WITHOUT_ACCOUNT = 3
        private const val PARTS_WITH_ACCOUNT = 4

        fun of(row: QuotaRow): WindowKey? = row.provider.provider?.let {
            WindowKey(it, row.window.kind, row.window.label, AccountLabels.fingerprint(row.provider))
        }

        fun decode(text: String?): WindowKey? {
            val parts = text?.split(SEPARATOR) ?: return null
            if (parts.size !in PARTS_WITHOUT_ACCOUNT..PARTS_WITH_ACCOUNT || parts[0].isEmpty()) return null
            return WindowKey(
                provider = parts[0],
                kind = parts[1].ifEmpty { null },
                label = parts[2].ifEmpty { null },
                account = parts.getOrNull(PARTS_WITH_ACCOUNT - 1)?.ifEmpty { null },
            )
        }
    }
}
