package tokenmonitor.mobile.ui

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import tokenmonitor.mobile.core.model.History
import tokenmonitor.mobile.core.model.StatsSnapshot
import tokenmonitor.mobile.core.names.ModelNameProjection
import tokenmonitor.mobile.core.names.NameRules
import tokenmonitor.mobile.core.names.SharedModelNames

/**
 * What the screens see: the hub's data under the model names the user chose. Applied here once, so every list,
 * detail and total agrees; the received data stays untouched for the next change of names.
 */
class ModelNaming(
    scope: CoroutineScope,
    received: StateFlow<UiState>,
    receivedHistory: StateFlow<HistoryState>,
    shared: StateFlow<SharedModelNames?>,
) {
    private data class Named<T>(val data: T, val rules: NameRules, val beside: StatsSnapshot? = null)

    private val snapshots = Remembered { key: Named<StatsSnapshot> ->
        ModelNameProjection.snapshot(key.data, key.rules)
    }
    private val histories = Remembered { key: Named<History> ->
        ModelNameProjection.history(key.data, key.beside, key.rules)
    }

    val state: StateFlow<UiState> = combine(received, shared) { state, names ->
        val rules = NameRules.of(state.display.modelNames, names)
        val snapshot = state.snapshot
        state.copy(
            snapshot = if (snapshot == null || rules == null) snapshot else snapshots(Named(snapshot, rules)),
            sharedNames = names,
        )
    }.flowOn(Dispatchers.Default).stateIn(scope, SharingStarted.Eagerly, received.value)

    val history: StateFlow<HistoryState> = combine(receivedHistory, received, shared) { state, screens, names ->
        val rules = NameRules.of(screens.display.modelNames, names)
        val history = state.history
        if (history == null || rules == null) {
            state
        } else {
            state.copy(history = histories(Named(history, rules, screens.snapshot)))
        }
    }.flowOn(Dispatchers.Default).stateIn(scope, SharingStarted.Eagerly, receivedHistory.value)
}

/** The last result of [make]: most changes of the screens' state leave the data as it was. */
private class Remembered<K, V>(private val make: (K) -> V) {
    private var last: Pair<K, V>? = null

    operator fun invoke(key: K): V = last?.takeIf { it.first == key }?.second ?: make(key).also { last = key to it }
}
