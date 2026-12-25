package tokenmonitor.mobile.ui.live

import tokenmonitor.mobile.core.live.LiveChoice
import tokenmonitor.mobile.core.live.LiveFigure
import tokenmonitor.mobile.core.live.SpeedPrefs
import tokenmonitor.mobile.data.LiveIcon

/** What the user can change on the Live screen. */
class LiveActions(
    val onFigure: (LiveFigure) -> Unit,
    val onSpeed: (SpeedPrefs) -> Unit,
    val onIcon: (LiveIcon) -> Unit,
    val onStarted: (LiveChoice) -> Unit,
)
