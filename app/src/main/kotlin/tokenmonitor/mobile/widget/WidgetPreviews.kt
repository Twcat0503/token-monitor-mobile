package tokenmonitor.mobile.widget

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.glance.appwidget.GlanceAppWidgetManager
import kotlinx.coroutines.flow.first
import tokenmonitor.mobile.core.log.LogArea
import tokenmonitor.mobile.log.AppLog
import java.io.IOException

private val Context.widgetDataStore: DataStore<Preferences> by preferencesDataStore(name = "widgets")

/**
 * Publishes the widget picker's generated previews on Android 15+. The platform allows about two calls an hour
 * and drops published previews when the app is updated (seen on the API 37 emulator), and the previews hold
 * translated text, so they are published once per install or update and language.
 */
object WidgetPreviews {
    private val PUBLISHED = stringPreferencesKey("previews_published")

    suspend fun publishIfNeeded(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return
        val app = context.applicationContext
        val installed = app.packageManager.getPackageInfo(app.packageName, PackageManager.PackageInfoFlags.of(0))
        val stamp = "${installed.lastUpdateTime}:${app.resources.configuration.locales[0].toLanguageTag()}"
        try {
            if (app.widgetDataStore.data.first()[PUBLISHED] == stamp) return
            val result = GlanceAppWidgetManager(app).setWidgetPreviews(SingleWindowReceiver::class)
            if (result == GlanceAppWidgetManager.SET_WIDGET_PREVIEWS_RESULT_SUCCESS) {
                app.widgetDataStore.edit { it[PUBLISHED] = stamp }
                AppLog.i(LogArea.Widget, "previews published")
            } else {
                AppLog.i(LogArea.Widget, "previews not published result=$result")
            }
        } catch (e: IOException) {
            AppLog.w(LogArea.Widget, "previews state unreadable", e)
        }
    }
}
