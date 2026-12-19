package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.LocalContentEnabled
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.drawDashFocus
import nl.ncaj.theme.win9x.sunkenBorder

/** Day of week matching Win9x calendar conventions (`Sunday = 0 .. Saturday = 6`). */
enum class Win9xDayOfWeek(val index: Int, val shortLabel: String) {
    Sunday(0, "Sun"),
    Monday(1, "Mon"),
    Tuesday(2, "Tue"),
    Wednesday(3, "Wed"),
    Thursday(4, "Thu"),
    Friday(5, "Fri"),
    Saturday(6, "Sat"),
}

internal val Win9xMonthNames = listOf(
    "January",
    "February",
    "March",
    "April",
    "May",
    "June",
    "July",
    "August",
    "September",
    "October",
    "November",
    "December",
)

/**
 * Pure-Kotlin Gregorian calendar date (`year`, `month` 1..12, `day` 1..31) used by [MonthCalendar]
 * and [DatePicker] without requiring external date/time library dependencies.
 */
@Immutable
data class Win9xDate(
    val year: Int,
    val month: Int,
    val day: Int,
) : Comparable<Win9xDate> {
    init {
        require(year in 1..9999) { "Year $year out of range 1..9999" }
        require(month in 1..12) { "Month $month out of range 1..12" }
        val maxDay = daysInMonth(year, month)
        require(day in 1..maxDay) { "Day $day out of range 1..$maxDay for $year-$month" }
    }

    val dayOfWeek: Win9xDayOfWeek
        get() = Win9xDayOfWeek.entries[dayOfWeekIndex(year, month, day)]

    fun plusDays(delta: Int): Win9xDate = fromEpochDay(toEpochDay() + delta)

    fun minusDays(delta: Int): Win9xDate = plusDays(-delta)

    fun plusMonths(delta: Int): Win9xDate {
        val totalMonths = (year * 12 + (month - 1)) + delta
        val targetYear = (totalMonths.floorDiv(12)).coerceIn(1, 9999)
        val targetMonth = (totalMonths.mod(12)) + 1
        val clampedDay = day.coerceIn(1, daysInMonth(targetYear, targetMonth))
        return Win9xDate(targetYear, targetMonth, clampedDay)
    }

    fun plusYears(delta: Int): Win9xDate {
        val targetYear = (year + delta).coerceIn(1, 9999)
        val clampedDay = day.coerceIn(1, daysInMonth(targetYear, month))
        return Win9xDate(targetYear, month, clampedDay)
    }

    fun coerceIn(minDate: Win9xDate?, maxDate: Win9xDate?): Win9xDate {
        var result = this
        if (minDate != null && result < minDate) result = minDate
        if (maxDate != null && result > maxDate) result = maxDate
        return result
    }

    fun toEpochDay(): Long {
        var y = year.toLong()
        val m = month.toLong()
        val d = day.toLong()
        y -= if (m <= 2L) 1L else 0L
        val era = (if (y >= 0L) y else y - 399L) / 400L
        val yoe = y - era * 400L
        val doy = (153L * (m + (if (m > 2L) -3L else 9L)) + 2L) / 5L + d - 1L
        val doe = yoe * 365L + yoe / 4L - yoe / 100L + doy
        return era * 146097L + doe - 719468L
    }

    /** ISO-8601 week number (`1..53`) for `MCS_WEEKNUMBERS`. */
    fun isoWeekNumber(): Int {
        // Shift to Thursday of the same ISO week (Monday=0 .. Sunday=6)
        val isoDow = (dayOfWeek.index + 6) % 7
        val thursday = plusDays(3 - isoDow)
        val jan1 = Win9xDate(thursday.year, 1, 1)
        val dayOfYear = (thursday.toEpochDay() - jan1.toEpochDay()).toInt() + 1
        return ((dayOfYear - 1) / 7) + 1
    }

    fun formatShort(): String = "$month/$day/$year"

    fun formatIso(): String =
        "${year.toString().padStart(4, '0')}-${month.toString().padStart(2, '0')}-${day.toString().padStart(2, '0')}"

    override fun compareTo(other: Win9xDate): Int {
        if (year != other.year) return year.compareTo(other.year)
        if (month != other.month) return month.compareTo(other.month)
        return day.compareTo(other.day)
    }

    companion object {
        fun isLeapYear(year: Int): Boolean =
            (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

        fun daysInMonth(year: Int, month: Int): Int = when (month) {
            1, 3, 5, 7, 8, 10, 12 -> 31
            4, 6, 9, 11 -> 30
            2 -> if (isLeapYear(year)) 29 else 28
            else -> throw IllegalArgumentException("Invalid month: $month")
        }

        /** Sakamoto's algorithm returning 0 = Sunday .. 6 = Saturday. */
        internal fun dayOfWeekIndex(year: Int, month: Int, day: Int): Int {
            val offsets = intArrayOf(0, 3, 2, 5, 0, 3, 5, 1, 4, 6, 2, 4)
            val y = if (month < 3) year - 1 else year
            return (y + y / 4 - y / 100 + y / 400 + offsets[month - 1] + day) % 7
        }

        fun fromEpochDay(epochDay: Long): Win9xDate {
            val z = epochDay + 719468L
            val era = (if (z >= 0L) z else z - 146096L) / 146097L
            val doe = z - era * 146097L
            val yoe = (doe - doe / 1460L + doe / 36524L - doe / 146096L) / 365L
            val y = yoe + era * 400L
            val doy = doe - (365L * yoe + yoe / 4L - yoe / 100L)
            val mp = (5L * doy + 2L) / 153L
            val d = doy - (153L * mp + 2L) / 5L + 1L
            val m = mp + if (mp < 10L) 3L else -9L
            val finalYear = (y + if (m <= 2L) 1L else 0L).toInt().coerceIn(1, 9999)
            val finalMonth = m.toInt().coerceIn(1, 12)
            val finalDay = d.toInt().coerceIn(1, daysInMonth(finalYear, finalMonth))
            return Win9xDate(finalYear, finalMonth, finalDay)
        }
    }
}

/**
 * Pure-Kotlin wall-clock time (`hour` 0..23, `minute` 0..59, `second` 0..59) used by [TimePicker].
 */
@Immutable
data class Win9xTime(
    val hour: Int,
    val minute: Int,
    val second: Int = 0,
) : Comparable<Win9xTime> {
    init {
        require(hour in 0..23) { "Hour $hour out of range 0..23" }
        require(minute in 0..59) { "Minute $minute out of range 0..59" }
        require(second in 0..59) { "Second $second out of range 0..59" }
    }

    val isPm: Boolean get() = hour >= 12
    val hour12: Int get() = when (val h = hour % 12) {
        0 -> 12
        else -> h
    }

    fun format24Hour(showSeconds: Boolean = true): String {
        val hh = hour.toString().padStart(2, '0')
        val mm = minute.toString().padStart(2, '0')
        return if (showSeconds) "$hh:$mm:${second.toString().padStart(2, '0')}" else "$hh:$mm"
    }

    fun format12Hour(showSeconds: Boolean = true): String {
        val hh = hour12.toString().padStart(2, '0')
        val mm = minute.toString().padStart(2, '0')
        val amPm = if (isPm) "PM" else "AM"
        return if (showSeconds) "$hh:$mm:${second.toString().padStart(2, '0')} $amPm" else "$hh:$mm $amPm"
    }

    override fun compareTo(other: Win9xTime): Int {
        if (hour != other.hour) return hour.compareTo(other.hour)
        if (minute != other.minute) return minute.compareTo(other.minute)
        return second.compareTo(other.second)
    }
}

internal data class MonthCalendarCell(
    val date: Win9xDate,
    val isCurrentMonth: Boolean,
    val isEnabled: Boolean,
)

/**
 * Builds the 6-row × 7-column (42-cell) grid for [displayYear]/[displayMonth] starting on
 * [firstDayOfWeek], including leading days from the previous month and trailing days from the next
 * month just like Windows 98 `SysMonthCal32`.
 */
internal fun buildMonthCalendarCells(
    displayYear: Int,
    displayMonth: Int,
    firstDayOfWeek: Win9xDayOfWeek = Win9xDayOfWeek.Sunday,
    minDate: Win9xDate? = null,
    maxDate: Win9xDate? = null,
): List<MonthCalendarCell> {
    val firstOfMonth = Win9xDate(displayYear, displayMonth, 1)
    val leadingDays = (firstOfMonth.dayOfWeek.index - firstDayOfWeek.index + 7) % 7
    val gridStart = firstOfMonth.minusDays(leadingDays)
    return List(42) { offset ->
        val date = gridStart.plusDays(offset)
        val inRange = (minDate == null || date >= minDate) && (maxDate == null || date <= maxDate)
        MonthCalendarCell(
            date = date,
            isCurrentMonth = date.year == displayYear && date.month == displayMonth,
            isEnabled = inRange,
        )
    }
}

internal fun orderedDaysOfWeek(firstDayOfWeek: Win9xDayOfWeek): List<Win9xDayOfWeek> =
    List(7) { offset -> Win9xDayOfWeek.entries[(firstDayOfWeek.index + offset) % 7] }

internal fun resolveMonthCalendarKeyNavigation(
    key: Key,
    isCtrlPressed: Boolean,
    currentDate: Win9xDate,
    minDate: Win9xDate?,
    maxDate: Win9xDate?,
): Win9xDate? {
    val raw = when (key) {
        Key.DirectionLeft -> currentDate.minusDays(1)
        Key.DirectionRight -> currentDate.plusDays(1)
        Key.DirectionUp -> currentDate.minusDays(7)
        Key.DirectionDown -> currentDate.plusDays(7)
        Key.PageUp -> if (isCtrlPressed) currentDate.plusYears(-1) else currentDate.plusMonths(-1)
        Key.PageDown -> if (isCtrlPressed) currentDate.plusYears(1) else currentDate.plusMonths(1)
        Key.MoveHome -> Win9xDate(currentDate.year, currentDate.month, 1)
        Key.MoveEnd -> Win9xDate(currentDate.year, currentDate.month, Win9xDate.daysInMonth(currentDate.year, currentDate.month))
        else -> return null
    }
    return raw.coerceIn(minDate, maxDate)
}

private val Win9xTodayCircleRed = Color(0xFFC00000)

/**
 * Windows 98 Month Calendar common control (`SysMonthCal32`).
 *
 * Features the classic navy header bar (`activeTitle`) with `<`/`>` month navigation buttons,
 * clickable month popup selector, inline year stepping, 6×7 day grid with dimmed leading/trailing
 * days, optional ISO week numbers (`MCS_WEEKNUMBERS`), red oval `today` indicator and clickable
 * `"Today: ..."` footer, optional bold dates (`MCM_SETDAYSTATE`), min/max bounds, and full
 * keyboard navigation (`Arrows`, `PageUp`/`PageDown`, `Ctrl+PageUp`/`Ctrl+PageDown`, `Home`/`End`).
 */
@Composable
fun MonthCalendar(
    selectedDate: Win9xDate,
    onDateSelect: (Win9xDate) -> Unit,
    modifier: Modifier = Modifier,
    today: Win9xDate? = null,
    minDate: Win9xDate? = null,
    maxDate: Win9xDate? = null,
    firstDayOfWeek: Win9xDayOfWeek = Win9xDayOfWeek.Sunday,
    showWeekNumbers: Boolean = false,
    showTodayCircle: Boolean = true,
    showTodayFooter: Boolean = today != null,
    boldDates: Set<Win9xDate> = emptySet(),
    enabled: Boolean = true,
    showSunkenFrame: Boolean = true,
    onDateActivate: ((Win9xDate) -> Unit)? = null,
) {
    val effectiveEnabled = enabled && LocalContentEnabled.current
    val colorScheme = Win9xTheme.colorScheme
    val focusRequester = remember { FocusRequester() }
    var isFocused by remember { mutableStateOf(false) }

    var displayYear by remember { mutableIntStateOf(selectedDate.year) }
    var displayMonth by remember { mutableIntStateOf(selectedDate.month) }
    var showMonthMenu by remember { mutableStateOf(false) }
    var editingYear by remember { mutableStateOf(false) }

    LaunchedEffect(selectedDate.year, selectedDate.month) {
        displayYear = selectedDate.year
        displayMonth = selectedDate.month
    }

    val cells = remember(displayYear, displayMonth, firstDayOfWeek, minDate, maxDate) {
        buildMonthCalendarCells(
            displayYear = displayYear,
            displayMonth = displayMonth,
            firstDayOfWeek = firstDayOfWeek,
            minDate = minDate,
            maxDate = maxDate,
        )
    }
    val weekHeaders = remember(firstDayOfWeek) { orderedDaysOfWeek(firstDayOfWeek) }

    fun stepMonth(delta: Int) {
        val next = Win9xDate(displayYear, displayMonth, 1).plusMonths(delta)
        displayYear = next.year
        displayMonth = next.month
    }

    fun stepYear(delta: Int) {
        displayYear = (displayYear + delta).coerceIn(1, 9999)
    }

    fun selectAndReveal(date: Win9xDate, activate: Boolean = false) {
        if (!effectiveEnabled) return
        val clamped = date.coerceIn(minDate, maxDate)
        displayYear = clamped.year
        displayMonth = clamped.month
        onDateSelect(clamped)
        if (activate) {
            onDateActivate?.invoke(clamped)
        }
    }

    fun handleKeyEvent(event: KeyEvent): Boolean {
        if (!effectiveEnabled || event.type != KeyEventType.KeyDown) return false
        if (event.key == Key.Enter || event.key == Key.NumPadEnter || event.key == Key.Spacebar) {
            onDateActivate?.invoke(selectedDate)
            return true
        }
        val target = resolveMonthCalendarKeyNavigation(
            key = event.key,
            isCtrlPressed = event.isCtrlPressed,
            currentDate = selectedDate,
            minDate = minDate,
            maxDate = maxDate,
        ) ?: return false
        selectAndReveal(target)
        return true
    }

    val cellWidth = 24.dp
    val cellHeight = 18.dp
    val weekColWidth = if (showWeekNumbers) 22.dp else 0.dp
    val totalWidth = (cellWidth * 7) + weekColWidth + 12.dp

    val frameModifier = if (showSunkenFrame) {
        Modifier.sunkenBorder()
    } else {
        Modifier
            .border(1.dp, colorScheme.windowFrame)
            .padding(1.dp)
    }

    Column(
        modifier = modifier
            .background(colorScheme.window)
            .then(frameModifier)
            .width(totalWidth)
            .focusRequester(focusRequester)
            .onFocusChanged { isFocused = it.hasFocus }
            .focusable(enabled = effectiveEnabled)
            .onKeyEvent(::handleKeyEvent),
    ) {
        // Classic Win98 Navy Header Bar (activeCaption background, white bold text, 3D prev/next buttons)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (effectiveEnabled) colorScheme.activeCaption else colorScheme.inactiveCaption)
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            SpinArrowButton(
                rotationDegrees = 90f,
                enabled = effectiveEnabled,
                onPressStart = { focusRequester.requestFocus() },
                onStep = { stepMonth(-1) },
                buttonSize = DpSize(18.dp, 16.dp),
                contentDescription = "Previous month",
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box {
                    Text(
                        text = Win9xMonthNames[displayMonth - 1],
                        style = Win9xTheme.typography.default.copy(
                            color = if (effectiveEnabled) colorScheme.captionText else colorScheme.inactiveCaptionText,
                            fontWeight = FontWeight.Bold,
                        ),
                        modifier = Modifier
                            .clickable(
                                enabled = effectiveEnabled,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    focusRequester.requestFocus()
                                    editingYear = false
                                    showMonthMenu = true
                                },
                            )
                            .padding(horizontal = 2.dp, vertical = 1.dp),
                    )
                    if (showMonthMenu) {
                        PopupMenu(
                            offset = IntOffset(0, 18),
                            onDismissRequested = { showMonthMenu = false },
                            menu = { menuState ->
                                Win9xMonthNames.forEachIndexed { idx, name ->
                                    val m = idx + 1
                                    MenuItemLabel(
                                        label = name,
                                        selected = menuState.selectedItem == m,
                                        isDefault = m == displayMonth,
                                        modifier = Modifier.menuItem(m),
                                        onClick = {
                                            displayMonth = m
                                            showMonthMenu = false
                                        },
                                    )
                                }
                            },
                        )
                    }
                }

                if (editingYear && effectiveEnabled) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = displayYear.toString(),
                            style = Win9xTheme.typography.default.copy(
                                color = colorScheme.captionText,
                                fontWeight = FontWeight.Bold,
                            ),
                            modifier = Modifier
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { editingYear = false },
                                )
                                .padding(horizontal = 2.dp),
                        )
                        SpinUpDownButtons(
                            enabled = effectiveEnabled,
                            onIncrease = { stepYear(1) },
                            onDecrease = { stepYear(-1) },
                            modifier = Modifier.padding(start = 2.dp),
                            buttonSize = DpSize(13.dp, 8.dp),
                        )
                    }
                } else {
                    Text(
                        text = displayYear.toString(),
                        style = Win9xTheme.typography.default.copy(
                            color = if (effectiveEnabled) colorScheme.captionText else colorScheme.inactiveCaptionText,
                            fontWeight = FontWeight.Bold,
                        ),
                        modifier = Modifier
                            .clickable(
                                enabled = effectiveEnabled,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    focusRequester.requestFocus()
                                    editingYear = true
                                },
                            )
                            .padding(horizontal = 2.dp, vertical = 1.dp),
                    )
                }
            }

            SpinArrowButton(
                rotationDegrees = -90f,
                enabled = effectiveEnabled,
                onPressStart = { focusRequester.requestFocus() },
                onStep = { stepMonth(1) },
                buttonSize = DpSize(18.dp, 16.dp),
                contentDescription = "Next month",
            )
        }

        // Weekday names row
        Column(modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showWeekNumbers) {
                    Spacer(Modifier.width(weekColWidth))
                }
                weekHeaders.forEach { dow ->
                    Box(
                        modifier = Modifier.width(cellWidth).height(16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = dow.shortLabel,
                            style = Win9xTheme.typography.default.copy(
                                color = if (effectiveEnabled) colorScheme.activeCaption else colorScheme.grayText,
                                textAlign = TextAlign.Center,
                            ),
                        )
                    }
                }
            }

            // Classic thin separator beneath weekday labels
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(colorScheme.buttonShadow),
            )
            Spacer(Modifier.height(2.dp))

            // 6 rows x 7 day columns
            for (row in 0 until 6) {
                val firstCellOfRow = cells[row * 7]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (showWeekNumbers) {
                        Row(
                            modifier = Modifier.width(weekColWidth).height(cellHeight),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = firstCellOfRow.date.isoWeekNumber().toString(),
                                    style = Win9xTheme.typography.default.copy(
                                        color = colorScheme.activeCaption,
                                    ),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(cellHeight)
                                    .background(colorScheme.buttonShadow),
                            )
                        }
                    }

                    for (col in 0 until 7) {
                        val cell = cells[row * 7 + col]
                        val isSelected = cell.date == selectedDate
                        val isToday = today != null && cell.date == today
                        val isBold = cell.date in boldDates
                        val canClick = effectiveEnabled && cell.isEnabled

                        val cellBg = when {
                            !isSelected -> Color.Transparent
                            !effectiveEnabled -> colorScheme.buttonFace
                            isFocused -> colorScheme.highlight
                            else -> colorScheme.buttonFace
                        }
                        val cellTextColor = when {
                            isSelected && effectiveEnabled && isFocused -> colorScheme.highlightText
                            isSelected && effectiveEnabled -> colorScheme.buttonText
                            !canClick || !cell.isCurrentMonth -> colorScheme.grayText
                            else -> colorScheme.windowText
                        }

                        Box(
                            modifier = Modifier
                                .size(cellWidth, cellHeight)
                                .background(cellBg)
                                .clickable(
                                    enabled = canClick,
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {
                                        focusRequester.requestFocus()
                                        selectAndReveal(cell.date, activate = true)
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isToday && showTodayCircle) {
                                Canvas(modifier = Modifier.matchParentSize().padding(1.dp)) {
                                    drawRoundRect(
                                        color = if (effectiveEnabled) Win9xTodayCircleRed else colorScheme.grayText,
                                        style = Stroke(width = 1.dp.toPx()),
                                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                                    )
                                }
                            }
                            if (isSelected && isFocused && effectiveEnabled) {
                                Canvas(modifier = Modifier.matchParentSize()) {
                                    drawDashFocus(color = colorScheme.highlightText)
                                }
                            }
                            Text(
                                text = cell.date.day.toString(),
                                style = Win9xTheme.typography.default.copy(
                                    color = cellTextColor,
                                    fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
                                    textAlign = TextAlign.Center,
                                ),
                            )
                        }
                    }
                }
            }

            // Classic "Today: M/d/yyyy" footer
            if (showTodayFooter && today != null) {
                val todayInRange = (minDate == null || today >= minDate) && (maxDate == null || today <= maxDate)
                val todayClickable = effectiveEnabled && todayInRange
                Spacer(Modifier.height(3.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            enabled = todayClickable,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                focusRequester.requestFocus()
                                selectAndReveal(today, activate = true)
                            },
                        )
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    if (showTodayCircle) {
                        Canvas(modifier = Modifier.size(16.dp, 10.dp)) {
                            drawRoundRect(
                                color = if (todayClickable) Win9xTodayCircleRed else colorScheme.grayText,
                                style = Stroke(width = 1.2.dp.toPx()),
                                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                            )
                        }
                        Spacer(Modifier.width(5.dp))
                    }
                    Text(
                        text = "Today: ${today.formatShort()}",
                        style = Win9xTheme.typography.default.copy(
                            color = if (todayClickable) colorScheme.windowText else colorScheme.grayText,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
            }
        }
    }
}
