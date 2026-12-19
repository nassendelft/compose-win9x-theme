package nl.ncaj.theme.win9x.controls

import java.time.LocalDateTime

internal actual fun currentTaskbarClockSnapshot(use24Hour: Boolean): TaskbarClockSnapshot {
    val now = LocalDateTime.now()
    return TaskbarClockSnapshot(
        timeText = formatWin9xClockTime(
            hour24 = now.hour,
            minute = now.minute,
            use24Hour = use24Hour,
        ),
        dateTooltip = formatWin9xClockDate(
            year = now.year,
            month1To12 = now.monthValue,
            dayOfMonth = now.dayOfMonth,
            dayOfWeek1MonTo7Sun = now.dayOfWeek.value,
        ),
    )
}
