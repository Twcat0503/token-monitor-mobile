package tokenmonitor.mobile.ui.common

import androidx.annotation.StringRes
import tokenmonitor.mobile.R
import tokenmonitor.mobile.data.DisplaySettings

/** The share a percent figure shows: what is left, or what is used when the user prefers that (Settings). */
fun DisplaySettings.shown(remaining: Double): Double = if (showUsed) 1 - remaining else remaining

/** "left" or "used" beside a percent figure. */
@StringRes
fun DisplaySettings.shareLabel(): Int = if (showUsed) R.string.overview_used else R.string.overview_left

/** "%s left" or "%s used", for TalkBack. */
@StringRes
fun DisplaySettings.shareValue(): Int = if (showUsed) R.string.value_used else R.string.value_left

/** The leading window's one-sentence description, saying "left" or "used" as the figure does. */
@StringRes
fun DisplaySettings.leadDescription(): Int =
    if (showUsed) R.string.overview_lead_description_used else R.string.overview_lead_description
