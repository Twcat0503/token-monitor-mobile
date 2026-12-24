package tokenmonitor.mobile.ui

import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import tokenmonitor.mobile.core.hub.ConnectionResult
import tokenmonitor.mobile.core.hub.HistoryResult
import tokenmonitor.mobile.core.hub.HubAddress
import tokenmonitor.mobile.core.hub.SubscriptionsResult
import tokenmonitor.mobile.core.model.History
import tokenmonitor.mobile.core.model.SubscriptionList
import tokenmonitor.mobile.data.HubSettings
import java.time.Duration
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.seconds

/** A failed read next to an earlier copy: the next poll clears it, although nothing moved on the hub. */
@RunWith(AndroidJUnit4::class)
class LoadersTest {
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private val address = assertIs<HubAddress.Result.Valid>(HubAddress.parse("https://hub.example.com")).address
    private val hub = Source.Hub(HubSettings(address, null))
    private val retryAfter = Duration.ofMillis(50)
    private var failing = false

    @After
    fun cleanUp() = scope.cancel()

    @Test
    fun subscriptionsRecoverFromAFailedRefresh() = runBlocking<Unit> {
        val loader = SubscriptionsLoader(scope, retryAfter) {
            if (failing) SubscriptionsResult.Failed(REASON) else SubscriptionsResult.Loaded(LIST)
        }
        val want = { force: Boolean -> loader.want(hub, UPDATED_AT, force) }

        onMain { want(false) }
        soon { loader.state.first { it.list != null } }
        failing = true
        onMain { want(true) }
        soon { loader.state.first { it.failure != null } }
        failing = false
        onMain { want(false) }

        soon { loader.state.first { it.failure == null && it.list != null } }
    }

    @Test
    fun historyRecoversFromAFailedRefresh() = runBlocking<Unit> {
        val loader = HistoryLoader(scope, retryAfter) {
            if (failing) HistoryResult.Failed(REASON) else HistoryResult.Loaded(History(emptyList()))
        }
        val want = { force: Boolean -> loader.want(hub, "revision-1", force) }

        onMain { want(false) }
        soon { loader.state.first { it.history != null } }
        failing = true
        onMain { want(true) }
        soon { loader.state.first { it.failure != null } }
        failing = false
        onMain { want(false) }

        soon { loader.state.first { it.failure == null && it.history != null } }
    }

    private suspend fun <T> soon(block: suspend () -> T): T = withTimeout(5.seconds) { block() }

    private suspend fun onMain(block: () -> Unit) = withContext(Dispatchers.Main) { block() }

    private companion object {
        const val UPDATED_AT = "2026-01-15T08:00:00Z"
        val REASON = ConnectionResult.HttpError(500)
        val LIST = SubscriptionList(UPDATED_AT, emptyList())
    }
}
