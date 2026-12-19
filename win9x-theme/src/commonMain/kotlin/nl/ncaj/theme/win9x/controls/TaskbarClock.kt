package nl.ncaj.theme.win9x.controls

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

/**
 * Snapshot of the local wall clock formatted for the Windows 9x taskbar system tray.
 *
 * @property timeText Short time label displayed in the tray (e.g., `"2:50 PM"` or `"14:50"`).
 * @property dateTooltip Full date label displayed in the hover tooltip (e.g., `"Saturday, December 19, 2026"`).
 */
@Immutable
data class TaskbarClockSnapshot(
    val timeText: String,
    val dateTooltip: String,
)

private val TaskbarClockDayNames = arrayOf(
    "Monday",
    "Tuesday",
    "Wednesday",
    "Thursday",
    "Friday",
    "Saturday",
    "Sunday",
)

/**
 * Formats an hour/minute pair in classic Windows 9x taskbar style (`"2:05 PM"` or `"14:05"`).
 */
fun formatWin9xClockTime(
    hour24: Int,
    minute: Int,
    use24Hour: Boolean = false,
): String {
    val safeHour = hour24.coerceIn(0, 23)
    val safeMinute = minute.coerceIn(0, 59)
    val minuteStr = if (safeMinute < 10) "0$safeMinute" else safeMinute.toString()
    if (use24Hour) {
        val hourStr = if (safeHour < 10) "0$safeHour" else safeHour.toString()
        return "$hourStr:$minuteStr"
    }
    val period = if (safeHour < 12) "AM" else "PM"
    val hour12 = when (val mod = safeHour % 12) {
        0 -> 12
        else -> mod
    }
    return "$hour12:$minuteStr $period"
}

/**
 * Formats a calendar date in classic Windows 9x tray tooltip style
 * (e.g., `"Saturday, December 19, 2026"`).
 *
 * @param dayOfWeek1MonTo7Sun ISO day-of-week (`1` = Monday .. `7` = Sunday).
 */
fun formatWin9xClockDate(
    year: Int,
    month1To12: Int,
    dayOfMonth: Int,
    dayOfWeek1MonTo7Sun: Int,
): String {
    val dayName = TaskbarClockDayNames[(dayOfWeek1MonTo7Sun - 1).coerceIn(0, TaskbarClockDayNames.lastIndex)]
    val monthName = Win9xMonthNames[(month1To12 - 1).coerceIn(0, Win9xMonthNames.lastIndex)]
    return "$dayName, $monthName ${dayOfMonth.coerceAtLeast(1)}, $year"
}

internal expect fun currentTaskbarClockSnapshot(use24Hour: Boolean = false): TaskbarClockSnapshot

/**
 * Remembers a live [TaskbarClockSnapshot] that refreshes periodically while composed.
 */
@Composable
fun rememberWin9xTaskbarClock(
    use24Hour: Boolean = false,
    refreshIntervalMillis: Long = 1_000L,
): TaskbarClockSnapshot {
    var snapshot by remember(use24Hour) { mutableStateOf(currentTaskbarClockSnapshot(use24Hour)) }
    LaunchedEffect(use24Hour, refreshIntervalMillis) {
        val interval = refreshIntervalMillis.coerceAtLeast(250L).milliseconds
        while (true) {
            snapshot = currentTaskbarClockSnapshot(use24Hour)
            delay(interval)
        }
    }
    return snapshot
}
