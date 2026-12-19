@file:OptIn(ExperimentalWasmJsInterop::class)

package nl.ncaj.theme.win9x.controls

private fun jsNowYear(): Int = js("new Date().getFullYear()")
private fun jsNowMonth1To12(): Int = js("new Date().getMonth() + 1")
private fun jsNowDayOfMonth(): Int = js("new Date().getDate()")
private fun jsNowDayOfWeek0SunTo6Sat(): Int = js("new Date().getDay()")
private fun jsNowHours(): Int = js("new Date().getHours()")
private fun jsNowMinutes(): Int = js("new Date().getMinutes()")

internal actual fun currentTaskbarClockSnapshot(use24Hour: Boolean): TaskbarClockSnapshot {
    val jsDay = jsNowDayOfWeek0SunTo6Sat()
    val isoDayOfWeek = if (jsDay == 0) 7 else jsDay
    return TaskbarClockSnapshot(
        timeText = formatWin9xClockTime(
            hour24 = jsNowHours(),
            minute = jsNowMinutes(),
            use24Hour = use24Hour,
        ),
        dateTooltip = formatWin9xClockDate(
            year = jsNowYear(),
            month1To12 = jsNowMonth1To12(),
            dayOfMonth = jsNowDayOfMonth(),
            dayOfWeek1MonTo7Sun = isoDayOfWeek,
        ),
    )
}
