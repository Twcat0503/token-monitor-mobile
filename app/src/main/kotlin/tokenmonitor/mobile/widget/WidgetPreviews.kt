package tokenmonitor.mobile.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.layout.Box
import androidx.glance.layout.height
import androidx.glance.layout.width
import kotlinx.coroutines.flow.first
import tokenmonitor.mobile.core.log.LogArea
import tokenmonitor.mobile.data.startingOver
import tokenmonitor.mobile.log.AppLog
import java.io.IOException

private val Context.widgetDataStore: DataStore<Preferences> by
    preferencesDataStore(name = "widgets", corruptionHandler = startingOver("widgets"))

/**
 * Publishes the widget picker's generated previews on Android 15+. The platform rate-limits these calls (about
 * two an hour) and drops published previews when the app is updated (seen on the API 37 emulator) and, on Android
 * 15, when the phone restarts. They hold translated text, so each widget's preview is published once per install or
 * update and language, and again when the platform has none. A widget the platform refused is tried again on a later
 * start; the others keep their published preview.
 */
object WidgetPreviews {
    suspend fun publishIfNeeded(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return
        val app = context.applicationContext
        val installed = app.packageManager.getPackageInfo(app.packageName, PackageManager.PackageInfoFlags.of(0))
        val stamp = "${installed.lastUpdateTime}:${app.resources.configuration.locales[0].toLanguageTag()}"
        val manager = GlanceAppWidgetManager(app)
        val kept = AppWidgetManager.getInstance(app).getInstalledProvidersForPackage(app.packageName, null)
            .filter { it.generatedPreviewCategories != 0 }
            .map { it.provider.className }
        try {
            val published = app.widgetDataStore.data.first()
            for (receiver in Widgets.receivers) {
                val key = stringPreferencesKey("previews_published_${receiver.simpleName}")
                if (published[key] == stamp && receiver.java.name in kept) continue
                val result = manager.setWidgetPreviews(receiver)
                if (result == GlanceAppWidgetManager.SET_WIDGET_PREVIEWS_RESULT_SUCCESS) {
                    app.widgetDataStore.edit { it[key] = stamp }
                    AppLog.i(LogArea.Widget, "preview published widget=${receiver.simpleName}")
                } else {
                    AppLog.i(LogArea.Widget, "preview not published widget=${receiver.simpleName} result=$result")
                }
            }
        } catch (e: IOException) {
            AppLog.w(LogArea.Widget, "previews state unreadable", e)
        }
    }
}

/**
 * A generated preview at the size it was made for. ColorOS's widget center measures a preview by its content, which
 * collapses rows that fill the width to nothing; a fixed size keeps them.
 */
@Composable
internal fun PreviewFrame(content: @Composable () -> Unit) {
    val size = LocalSize.current
    Box(GlanceModifier.width(size.width).height(size.height)) { content() }
}
