package tokenmonitor.mobile.data

import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import tokenmonitor.mobile.core.log.LogArea
import tokenmonitor.mobile.log.AppLog

/**
 * What a preferences store does with a file it cannot read, such as one cut short when the phone ran out of power:
 * start over with the defaults. Without this every read would throw, and the app would crash at every start.
 */
internal fun startingOver(store: String): ReplaceFileCorruptionHandler<Preferences> = ReplaceFileCorruptionHandler {
    AppLog.w(LogArea.Storage, "store damaged name=$store")
    emptyPreferences()
}
