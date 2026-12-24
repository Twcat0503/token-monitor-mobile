package tokenmonitor.mobile.ui

import tokenmonitor.mobile.R

enum class Tab(val label: Int, val icon: Int, val selectedIcon: Int) {
    Overview(R.string.nav_overview, R.drawable.ic_schedule, R.drawable.ic_schedule_filled),
    Usage(R.string.nav_usage, R.drawable.ic_analytics, R.drawable.ic_analytics_filled),
    Limits(R.string.nav_limits, R.drawable.ic_align_horizontal_left, R.drawable.ic_align_horizontal_left_filled),
    Devices(R.string.nav_devices, R.drawable.ic_computer, R.drawable.ic_computer_filled),
}

/** Where something outside the app, such as a widget, leads. */
sealed interface Opening {
    data class OnTab(val tab: Tab) : Opening

    /** [notificationsOff]: the Quick Settings tile could not start live mode, because nothing would show it. */
    data class Live(val notificationsOff: Boolean = false) : Opening
}
