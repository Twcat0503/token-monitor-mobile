package tokenmonitor.mobile.ui.settings

import android.app.LocaleManager
import android.content.Context
import android.os.Build
import android.os.LocaleList
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.format.TokenUnits
import tokenmonitor.mobile.core.names.ModelNames
import tokenmonitor.mobile.core.names.SharedModelNames
import tokenmonitor.mobile.data.DisplaySettings
import tokenmonitor.mobile.data.ThemeMode
import tokenmonitor.mobile.ui.common.ChoiceSheet
import tokenmonitor.mobile.ui.common.ConfirmDialog
import tokenmonitor.mobile.ui.common.GroupRow
import tokenmonitor.mobile.ui.common.RowGroup
import tokenmonitor.mobile.ui.common.SectionGap
import tokenmonitor.mobile.ui.common.SectionHeading
import tokenmonitor.mobile.ui.common.SwitchRow
import tokenmonitor.mobile.ui.common.ValueRow
import tokenmonitor.mobile.ui.theme.WallpaperColors

/**
 * The app's own language on Android 13+, through the platform's per-app language setting, so it matches
 * Settings → Apps → Language and needs no AppCompat. Older versions follow the system language only.
 */
enum class AppLanguage(val tag: String?, val nativeName: String?) {
    System(null, null),
    English("en", "English"),
    TraditionalChinese("zh-TW", "繁體中文"),
    ;

    companion object {
        val supported: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

        @RequiresApi(Build.VERSION_CODES.TIRAMISU)
        fun current(context: Context): AppLanguage {
            val locales = context.getSystemService(LocaleManager::class.java).applicationLocales
            val language = if (locales.isEmpty) null else locales[0]
            return entries.firstOrNull { entry ->
                entry.tag != null && language != null && LocaleList.forLanguageTags(
                    entry.tag,
                )[0].language == language.language
            } ?: System
        }

        /** Applying a language recreates the activity; the caller redraws widgets, which keep their old texts. */
        fun apply(context: Context, language: AppLanguage) {
            if (!supported) return
            context.getSystemService(LocaleManager::class.java).applicationLocales =
                language.tag?.let(LocaleList::forLanguageTags) ?: LocaleList.getEmptyLocaleList()
        }
    }
}

/** Settings rows for the look of the app; the language row needs Android 13, wallpaper colors Android 12. */
@Composable
internal fun DisplaySection(
    display: DisplaySettings,
    onWallpaperColors: (Boolean) -> Unit,
    onLayout: () -> Unit,
    onPick: (DisplayChoice) -> Unit,
) {
    val context = LocalContext.current
    SectionHeading(stringResource(R.string.settings_display))
    RowGroup(
        listOfNotNull<GroupRow>(
            { index, count ->
                ValueRow(stringResource(R.string.settings_theme), themeText(display.theme), index, count) {
                    onPick(DisplayChoice.Theme)
                }
            },
            wallpaperRow(display.wallpaperColors, onWallpaperColors).takeIf { WallpaperColors.supported },
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                languageRow(context) { onPick(DisplayChoice.Language) }
            } else {
                null
            },
            { index, count ->
                ValueRow(stringResource(R.string.settings_units), unitsText(display.units), index, count) {
                    onPick(DisplayChoice.Units)
                }
            },
            { index, count ->
                ValueRow(stringResource(R.string.settings_share), shareText(display.showUsed), index, count) {
                    onPick(DisplayChoice.Share)
                }
            },
            { index, count ->
                ValueRow(stringResource(R.string.settings_model_names), namesText(display.modelNames), index, count) {
                    onPick(DisplayChoice.ModelNames)
                }
            },
            { index, count ->
                val body = stringResource(R.string.settings_overview_layout_body)
                ValueRow(stringResource(R.string.settings_overview_layout), body, index, count, onLayout)
            },
        ),
    )
}

private fun wallpaperRow(on: Boolean, onChange: (Boolean) -> Unit): GroupRow = { index, count ->
    SwitchRow(
        stringResource(R.string.settings_wallpaper),
        stringResource(R.string.settings_wallpaper_body),
        on,
        onChange,
        index,
        count,
    )
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun languageRow(context: Context, onClick: () -> Unit): GroupRow = { index, count ->
    ValueRow(
        stringResource(R.string.settings_language),
        languageText(AppLanguage.current(context)),
        index,
        count,
        onClick,
    )
}

internal enum class DisplayChoice { Theme, Language, Units, Share, ModelNames }

/** The single choice for one [DisplayChoice]. */
@Composable
internal fun DisplaySheet(
    choice: DisplayChoice,
    display: DisplaySettings,
    sharedNames: SharedModelNames?,
    actions: SettingsActions,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    when (choice) {
        DisplayChoice.Theme -> ChoiceSheet(
            title = stringResource(R.string.settings_theme),
            options = ThemeMode.entries,
            current = display.theme,
            label = { themeText(it) },
            header = stringResource(R.string.settings_theme_body),
            onSelect = actions.onTheme,
            onDismiss = onDismiss,
        )

        DisplayChoice.Language -> ChoiceSheet(
            title = stringResource(R.string.settings_language),
            options = AppLanguage.entries,
            current = if (AppLanguage.supported) AppLanguage.current(context) else AppLanguage.System,
            label = { languageText(it) },
            onSelect = actions.onLanguage,
            onDismiss = onDismiss,
        )

        DisplayChoice.Units -> ChoiceSheet(
            title = stringResource(R.string.settings_units),
            options = TokenUnits.entries,
            current = display.units,
            label = { unitsText(it) },
            onSelect = actions.onUnits,
            onDismiss = onDismiss,
        )

        DisplayChoice.Share -> ChoiceSheet(
            title = stringResource(R.string.settings_share),
            options = listOf(false, true),
            current = display.showUsed,
            label = { shareText(it) },
            header = stringResource(R.string.settings_share_body),
            onSelect = actions.onShowUsed,
            onDismiss = onDismiss,
        )

        DisplayChoice.ModelNames -> ChoiceSheet(
            title = stringResource(R.string.settings_model_names),
            options = ModelNames.entries,
            current = display.modelNames,
            label = { namesText(it) },
            caption = { namesCaption(it, sharedNames) },
            header = stringResource(R.string.settings_model_names_body),
            onSelect = actions.onModelNames,
            onDismiss = onDismiss,
        )
    }
}

/** The last section before About: one row that opens [ResetDialog]. */
@Composable
internal fun ResetSection(onReset: () -> Unit) {
    Spacer(Modifier.height(SectionGap))
    ValueRow(
        stringResource(R.string.settings_reset_row),
        stringResource(R.string.settings_reset_body),
        onClick = onReset,
    )
}

/** Says exactly what is reset and what is kept before anything changes. */
@Composable
internal fun ResetDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    ConfirmDialog(
        title = stringResource(R.string.settings_reset_title),
        text = stringResource(R.string.settings_reset_text),
        confirm = stringResource(R.string.settings_reset_confirm),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}

@Composable
private fun themeText(theme: ThemeMode): String = stringResource(
    when (theme) {
        ThemeMode.System -> R.string.theme_system
        ThemeMode.Light -> R.string.theme_light
        ThemeMode.Dark -> R.string.theme_dark
    },
)

/** Languages are named in their own language, as Android's language pickers do. */
@Composable
private fun languageText(language: AppLanguage): String =
    language.nativeName ?: stringResource(R.string.language_system)

@Composable
private fun unitsText(units: TokenUnits): String = stringResource(
    when (units) {
        TokenUnits.Western -> R.string.units_western
        TokenUnits.Chinese -> R.string.units_chinese
    },
)

@Composable
private fun namesText(names: ModelNames): String = stringResource(
    when (names) {
        ModelNames.AsHub -> R.string.model_names_hub
        ModelNames.MergeDuplicates -> R.string.model_names_duplicates
        ModelNames.StripPrefix -> R.string.model_names_prefix
        ModelNames.AsReported -> R.string.model_names_reported
    },
)

@Composable
private fun namesCaption(names: ModelNames, shared: SharedModelNames?): String = stringResource(
    when (names) {
        ModelNames.AsHub if shared?.revision == 0L -> R.string.model_names_hub_none
        ModelNames.AsHub -> R.string.model_names_hub_body
        ModelNames.MergeDuplicates -> R.string.model_names_duplicates_body
        ModelNames.StripPrefix -> R.string.model_names_prefix_body
        ModelNames.AsReported -> R.string.model_names_reported_body
    },
)

@Composable
private fun shareText(showUsed: Boolean): String =
    stringResource(if (showUsed) R.string.share_used else R.string.share_left)
