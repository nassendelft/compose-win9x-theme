package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.LocalContentEnabled
import nl.ncaj.theme.win9x.Win9xTheme

/** Display format preset for [DatePicker] (`DTS_SHORTDATEFORMAT` / `DTS_LONGDATEFORMAT`). */
enum class DatePickerFormat {
    /** Numeric `M/d/yyyy` segments (e.g. `06/25/1998`). */
    Short,

    /** ISO `yyyy-MM-dd` segments (e.g. `1998-06-25`). */
    Iso,

    /** Long textual date segments (e.g. `June 25, 1998`). */
    Long,
}

internal enum class DateSegment {
    Month,
    Day,
    Year,
}

internal enum class TimeSegment {
    Hour,
    Minute,
    Second,
    AmPm,
}

internal fun dateSegmentsForFormat(format: DatePickerFormat): List<DateSegment> = when (format) {
    DatePickerFormat.Short -> listOf(DateSegment.Month, DateSegment.Day, DateSegment.Year)
    DatePickerFormat.Iso -> listOf(DateSegment.Year, DateSegment.Month, DateSegment.Day)
    DatePickerFormat.Long -> listOf(DateSegment.Month, DateSegment.Day, DateSegment.Year)
}

internal fun stepDateSegment(
    date: Win9xDate,
    segment: DateSegment,
    delta: Int,
    minDate: Win9xDate? = null,
    maxDate: Win9xDate? = null,
): Win9xDate {
    val stepped = when (segment) {
        DateSegment.Month -> {
            val nextMonth = ((date.month - 1 + delta).mod(12)) + 1
            val clampedDay = date.day.coerceIn(1, Win9xDate.daysInMonth(date.year, nextMonth))
            Win9xDate(date.year, nextMonth, clampedDay)
        }

        DateSegment.Day -> {
            val maxDay = Win9xDate.daysInMonth(date.year, date.month)
            val nextDay = ((date.day - 1 + delta).mod(maxDay)) + 1
            Win9xDate(date.year, date.month, nextDay)
        }

        DateSegment.Year -> {
            val nextYear = (date.year + delta).coerceIn(1, 9999)
            val clampedDay = date.day.coerceIn(1, Win9xDate.daysInMonth(nextYear, date.month))
            Win9xDate(nextYear, date.month, clampedDay)
        }
    }
    return stepped.coerceIn(minDate, maxDate)
}

internal fun applyDateSegmentDigit(
    date: Win9xDate,
    segment: DateSegment,
    digit: Int,
    pendingDigits: String,
    minDate: Win9xDate? = null,
    maxDate: Win9xDate? = null,
): Pair<Win9xDate, String> {
    val maxDigits = if (segment == DateSegment.Year) 4 else 2
    val candidate = (pendingDigits + digit.toString()).takeLast(maxDigits)
    val parsed = candidate.toIntOrNull() ?: return date to ""

    return when (segment) {
        DateSegment.Month -> {
            val targetMonth = when {
                parsed in 1..12 -> parsed
                digit in 1..9 -> digit
                else -> date.month
            }
            val nextPending = if (parsed in 1..12 && candidate.length < 2 && targetMonth <= 1) candidate else ""
            val clampedDay = date.day.coerceIn(1, Win9xDate.daysInMonth(date.year, targetMonth))
            Win9xDate(date.year, targetMonth, clampedDay).coerceIn(minDate, maxDate) to nextPending
        }

        DateSegment.Day -> {
            val maxDay = Win9xDate.daysInMonth(date.year, date.month)
            val targetDay = when {
                parsed in 1..maxDay -> parsed
                digit in 1..9 -> digit
                else -> date.day
            }
            val nextPending = if (parsed in 1..maxDay && candidate.length < 2 && targetDay <= 3) candidate else ""
            Win9xDate(date.year, date.month, targetDay).coerceIn(minDate, maxDate) to nextPending
        }

        DateSegment.Year -> {
            val targetYear = parsed.coerceIn(1, 9999)
            val nextPending = if (candidate.length < 4) candidate else ""
            val clampedDay = date.day.coerceIn(1, Win9xDate.daysInMonth(targetYear, date.month))
            Win9xDate(targetYear, date.month, clampedDay).coerceIn(minDate, maxDate) to nextPending
        }
    }
}

internal fun stepTimeSegment(
    time: Win9xTime,
    segment: TimeSegment,
    delta: Int,
    use24Hour: Boolean = true,
): Win9xTime = when (segment) {
    TimeSegment.Hour -> {
        val nextHour = if (use24Hour) {
            (time.hour + delta).mod(24)
        } else {
            val halfOffset = if (time.isPm) 12 else 0
            val next12 = ((time.hour % 12) + delta).mod(12)
            halfOffset + next12
        }
        time.copy(hour = nextHour)
    }

    TimeSegment.Minute -> time.copy(minute = (time.minute + delta).mod(60))
    TimeSegment.Second -> time.copy(second = (time.second + delta).mod(60))
    TimeSegment.AmPm -> time.copy(hour = (time.hour + 12) % 24)
}

internal fun applyTimeSegmentDigit(
    time: Win9xTime,
    segment: TimeSegment,
    digit: Int,
    pendingDigits: String,
    use24Hour: Boolean = true,
): Pair<Win9xTime, String> {
    if (segment == TimeSegment.AmPm) return time to ""
    val candidate = (pendingDigits + digit.toString()).takeLast(2)
    val parsed = candidate.toIntOrNull() ?: return time to ""
    return when (segment) {
        TimeSegment.Hour -> {
            if (use24Hour) {
                val h = if (parsed in 0..23) parsed else digit.coerceIn(0, 9)
                val nextPending = if (parsed in 0..23 && candidate.length < 2 && h <= 2) candidate else ""
                time.copy(hour = h) to nextPending
            } else {
                val h12 = when {
                    parsed in 1..12 -> parsed
                    digit in 1..9 -> digit
                    else -> time.hour12
                }
                val nextPending = if (parsed in 1..12 && candidate.length < 2 && h12 <= 1) candidate else ""
                val h24 = (h12 % 12) + if (time.isPm) 12 else 0
                time.copy(hour = h24) to nextPending
            }
        }

        TimeSegment.Minute -> {
            val m = if (parsed in 0..59) parsed else digit.coerceIn(0, 9)
            val nextPending = if (parsed in 0..59 && candidate.length < 2 && m <= 5) candidate else ""
            time.copy(minute = m) to nextPending
        }

        TimeSegment.Second -> {
            val s = if (parsed in 0..59) parsed else digit.coerceIn(0, 9)
            val nextPending = if (parsed in 0..59 && candidate.length < 2 && s <= 5) candidate else ""
            time.copy(second = s) to nextPending
        }

        TimeSegment.AmPm -> time to ""
    }
}

/**
 * Windows 98 Date Picker common control (`SysDateTimePick32`).
 *
 * Displays segment-selectable date fields inside a classic sunken frame reusing [DropDownBox]
 * (`MonthCalendar` inside [DropDownPopup]) or [InputBoxFrame] + [SpinUpDownButtons]
 * (`useUpDown = true`, `DTS_UPDOWN`), plus optional `DTS_SHOWNONE` checkbox (`showCheckbox`).
 *
 * Supports `Left`/`Right` segment navigation, `Up`/`Down` stepping, direct numeric typing, and
 * `F4` or `Alt+Down`/`Alt+Up` to toggle the calendar drop-down.
 */
@Composable
fun DatePicker(
    date: Win9xDate,
    onDateChange: (Win9xDate) -> Unit,
    modifier: Modifier = Modifier,
    format: DatePickerFormat = DatePickerFormat.Short,
    today: Win9xDate? = null,
    minDate: Win9xDate? = null,
    maxDate: Win9xDate? = null,
    firstDayOfWeek: Win9xDayOfWeek = Win9xDayOfWeek.Sunday,
    showWeekNumbers: Boolean = false,
    useUpDown: Boolean = false,
    showCheckbox: Boolean = false,
    checked: Boolean = true,
    onCheckedChange: ((Boolean) -> Unit)? = null,
    enabled: Boolean = true,
) {
    val effectiveEnabled = enabled && LocalContentEnabled.current
    val segmentsEnabled = effectiveEnabled && (!showCheckbox || checked)
    val colorScheme = Win9xTheme.colorScheme
    val focusRequester = remember { FocusRequester() }
    val segments = remember(format) { dateSegmentsForFormat(format) }

    var isFocused by remember { mutableStateOf(false) }
    var activeSegmentIndex by remember(format) { mutableIntStateOf(0) }
    var pendingDigits by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }

    if (!segmentsEnabled && expanded) {
        expanded = false
    }

    fun selectSegment(idx: Int) {
        activeSegmentIndex = idx.coerceIn(0, segments.lastIndex)
        pendingDigits = ""
    }

    fun stepActive(delta: Int) {
        if (!segmentsEnabled) return
        pendingDigits = ""
        val next = stepDateSegment(
            date = date,
            segment = segments[activeSegmentIndex],
            delta = delta,
            minDate = minDate,
            maxDate = maxDate,
        )
        if (next != date) onDateChange(next)
    }

    fun handleKeyEvent(event: KeyEvent): Boolean {
        if (!effectiveEnabled || event.type != KeyEventType.KeyDown) return false
        if (showCheckbox && event.key == Key.Spacebar && !expanded) {
            onCheckedChange?.invoke(!checked)
            return true
        }
        if (!segmentsEnabled) return false

        when {
            !useUpDown && isDropDownToggleKey(event) -> {
                expanded = !expanded
                return true
            }

            expanded && event.key == Key.Escape -> {
                expanded = false
                return true
            }

            !expanded && event.key == Key.DirectionLeft -> {
                selectSegment((activeSegmentIndex - 1).mod(segments.size))
                return true
            }

            !expanded && event.key == Key.DirectionRight -> {
                selectSegment((activeSegmentIndex + 1).mod(segments.size))
                return true
            }

            !expanded && event.key == Key.DirectionUp -> {
                stepActive(1)
                return true
            }

            !expanded && event.key == Key.DirectionDown -> {
                stepActive(-1)
                return true
            }

            !expanded -> {
                val cp = event.utf16CodePoint
                if (cp in '0'.code..'9'.code) {
                    val digit = cp - '0'.code
                    val (nextDate, nextPending) = applyDateSegmentDigit(
                        date = date,
                        segment = segments[activeSegmentIndex],
                        digit = digit,
                        pendingDigits = pendingDigits,
                        minDate = minDate,
                        maxDate = maxDate,
                    )
                    pendingDigits = nextPending
                    if (nextDate != date) onDateChange(nextDate)
                    return true
                }
            }
        }
        return false
    }

    val focusModifier = modifier
        .focusRequester(focusRequester)
        .onFocusChanged {
            isFocused = it.hasFocus
            if (!it.hasFocus) pendingDigits = ""
        }
        .focusable(enabled = effectiveEnabled)
        .onPreviewKeyEvent(::handleKeyEvent)

    val fieldContent: @Composable RowScope.() -> Unit = {
        if (showCheckbox) {
            DatePickerInlineCheckbox(
                checked = checked,
                enabled = effectiveEnabled,
                onToggle = {
                    focusRequester.requestFocus()
                    onCheckedChange?.invoke(!checked)
                },
                modifier = Modifier.padding(end = 4.dp),
            )
        }

        segments.forEachIndexed { idx, segment ->
            val label = when (segment) {
                DateSegment.Month -> if (format == DatePickerFormat.Long) {
                    Win9xMonthNames[date.month - 1]
                } else {
                    date.month.toString().padStart(2, '0')
                }

                DateSegment.Day -> if (format == DatePickerFormat.Long) {
                    date.day.toString()
                } else {
                    date.day.toString().padStart(2, '0')
                }

                DateSegment.Year -> date.year.toString().padStart(4, '0')
            }
            val isSegmentSelected = segmentsEnabled && isFocused && activeSegmentIndex == idx
            PickerSegmentLabel(
                text = label,
                enabled = segmentsEnabled,
                selected = isSegmentSelected,
                onClick = {
                    focusRequester.requestFocus()
                    selectSegment(idx)
                },
            )
            if (idx < segments.lastIndex) {
                val separator = when (format) {
                    DatePickerFormat.Short -> "/"
                    DatePickerFormat.Iso -> "-"
                    DatePickerFormat.Long -> if (idx == 0) " " else ", "
                }
                Text(
                    text = separator,
                    enabled = segmentsEnabled,
                    style = resolveTextStyle(
                        typography = Win9xTheme.typography,
                        enabled = segmentsEnabled,
                        selected = false,
                        defaultTextColor = colorScheme.windowText,
                    ),
                )
            }
        }
    }

    if (useUpDown) {
        val visual = resolveTextBoxVisualState(
            enabled = effectiveEnabled,
            readOnly = false,
            colorScheme = colorScheme,
        )
        InputBoxFrame(
            visual = visual,
            modifier = focusModifier,
            minContentWidth = 88.dp,
            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
            trailingCommandButton = {
                SpinUpDownButtons(
                    enabled = segmentsEnabled,
                    onPressStart = { focusRequester.requestFocus() },
                    onIncrease = { stepActive(1) },
                    onDecrease = { stepActive(-1) },
                    buttonSize = DpSize(15.dp, 11.dp),
                )
            },
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start,
                content = fieldContent,
            )
        }
    } else {
        DropDownBox(
            expanded = expanded,
            onExpandChange = { expanded = it },
            modifier = focusModifier,
            enabled = effectiveEnabled,
            fieldEnabled = segmentsEnabled,
            minWidth = 104.dp,
            minPopupWidth = if (showWeekNumbers) 204.dp else 180.dp,
            maxPopupHeight = 260.dp,
            popupFocusable = true,
            triggerContentDescription = "Open calendar",
            onTriggerPress = { focusRequester.requestFocus() },
            onPreviewPopupKeyEvent = { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown &&
                    (keyEvent.key == Key.Escape || isDropDownToggleKey(keyEvent))
                ) {
                    expanded = false
                    focusRequester.requestFocus()
                    true
                } else {
                    false
                }
            },
            fieldContent = fieldContent,
        ) { dismiss ->
            MonthCalendar(
                selectedDate = date,
                onDateSelect = { chosen -> onDateChange(chosen) },
                onDateActivate = { chosen ->
                    onDateChange(chosen)
                    dismiss()
                    focusRequester.requestFocus()
                },
                today = today,
                minDate = minDate,
                maxDate = maxDate,
                firstDayOfWeek = firstDayOfWeek,
                showWeekNumbers = showWeekNumbers,
                showSunkenFrame = false,
            )
        }
    }
}

/**
 * Windows 98 Time Picker common control (`SysDateTimePick32` with `DTS_TIMEFORMAT` + `DTS_UPDOWN`).
 *
 * Displays segment-selectable hour, minute, optional second, and optional AM/PM fields inside
 * [InputBoxFrame] paired with [SpinUpDownButtons] and an optional `DTS_SHOWNONE` checkbox.
 */
@Composable
fun TimePicker(
    time: Win9xTime,
    onTimeChange: (Win9xTime) -> Unit,
    modifier: Modifier = Modifier,
    use24Hour: Boolean = true,
    showSeconds: Boolean = true,
    showCheckbox: Boolean = false,
    checked: Boolean = true,
    onCheckedChange: ((Boolean) -> Unit)? = null,
    enabled: Boolean = true,
) {
    val effectiveEnabled = enabled && LocalContentEnabled.current
    val segmentsEnabled = effectiveEnabled && (!showCheckbox || checked)
    val colorScheme = Win9xTheme.colorScheme
    val focusRequester = remember { FocusRequester() }

    val segments = remember(use24Hour, showSeconds) {
        buildList {
            add(TimeSegment.Hour)
            add(TimeSegment.Minute)
            if (showSeconds) add(TimeSegment.Second)
            if (!use24Hour) add(TimeSegment.AmPm)
        }
    }

    var isFocused by remember { mutableStateOf(false) }
    var activeSegmentIndex by remember(use24Hour, showSeconds) { mutableIntStateOf(0) }
    var pendingDigits by remember { mutableStateOf("") }

    fun selectSegment(idx: Int) {
        activeSegmentIndex = idx.coerceIn(0, segments.lastIndex)
        pendingDigits = ""
    }

    fun stepActive(delta: Int) {
        if (!segmentsEnabled) return
        pendingDigits = ""
        val next = stepTimeSegment(
            time = time,
            segment = segments[activeSegmentIndex],
            delta = delta,
            use24Hour = use24Hour,
        )
        if (next != time) onTimeChange(next)
    }

    fun handleKeyEvent(event: KeyEvent): Boolean {
        if (!effectiveEnabled || event.type != KeyEventType.KeyDown) return false
        if (showCheckbox && event.key == Key.Spacebar) {
            onCheckedChange?.invoke(!checked)
            return true
        }
        if (!segmentsEnabled) return false

        when (event.key) {
            Key.DirectionLeft -> {
                selectSegment((activeSegmentIndex - 1).mod(segments.size))
                return true
            }

            Key.DirectionRight -> {
                selectSegment((activeSegmentIndex + 1).mod(segments.size))
                return true
            }

            Key.DirectionUp -> {
                stepActive(1)
                return true
            }

            Key.DirectionDown -> {
                stepActive(-1)
                return true
            }

            else -> {
                val activeSegment = segments[activeSegmentIndex]
                val cp = event.utf16CodePoint
                if (activeSegment == TimeSegment.AmPm) {
                    val ch = cp.takeIf { it > 0 }?.toChar()?.uppercaseChar()
                    if (ch == 'A' && time.isPm) {
                        onTimeChange(time.copy(hour = time.hour - 12))
                        return true
                    } else if (ch == 'P' && !time.isPm) {
                        onTimeChange(time.copy(hour = time.hour + 12))
                        return true
                    }
                } else if (cp in '0'.code..'9'.code) {
                    val digit = cp - '0'.code
                    val (nextTime, nextPending) = applyTimeSegmentDigit(
                        time = time,
                        segment = activeSegment,
                        digit = digit,
                        pendingDigits = pendingDigits,
                        use24Hour = use24Hour,
                    )
                    pendingDigits = nextPending
                    if (nextTime != time) onTimeChange(nextTime)
                    return true
                }
            }
        }
        return false
    }

    val visual = resolveTextBoxVisualState(
        enabled = effectiveEnabled,
        readOnly = false,
        colorScheme = colorScheme,
    )

    InputBoxFrame(
        visual = visual,
        modifier = modifier
            .focusRequester(focusRequester)
            .onFocusChanged {
                isFocused = it.hasFocus
                if (!it.hasFocus) pendingDigits = ""
            }
            .focusable(enabled = effectiveEnabled)
            .onPreviewKeyEvent(::handleKeyEvent),
        minContentWidth = 78.dp,
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
        trailingCommandButton = {
            SpinUpDownButtons(
                enabled = segmentsEnabled,
                onPressStart = { focusRequester.requestFocus() },
                onIncrease = { stepActive(1) },
                onDecrease = { stepActive(-1) },
                buttonSize = DpSize(15.dp, 11.dp),
            )
        },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start,
        ) {
            if (showCheckbox) {
                DatePickerInlineCheckbox(
                    checked = checked,
                    enabled = effectiveEnabled,
                    onToggle = {
                        focusRequester.requestFocus()
                        onCheckedChange?.invoke(!checked)
                    },
                    modifier = Modifier.padding(end = 4.dp),
                )
            }

            segments.forEachIndexed { idx, segment ->
                val label = when (segment) {
                    TimeSegment.Hour -> (if (use24Hour) time.hour else time.hour12).toString().padStart(2, '0')
                    TimeSegment.Minute -> time.minute.toString().padStart(2, '0')
                    TimeSegment.Second -> time.second.toString().padStart(2, '0')
                    TimeSegment.AmPm -> if (time.isPm) "PM" else "AM"
                }
                val isSegmentSelected = segmentsEnabled && isFocused && activeSegmentIndex == idx
                PickerSegmentLabel(
                    text = label,
                    enabled = segmentsEnabled,
                    selected = isSegmentSelected,
                    onClick = {
                        focusRequester.requestFocus()
                        selectSegment(idx)
                    },
                )
                if (idx < segments.lastIndex) {
                    val nextSegment = segments[idx + 1]
                    val sep = if (nextSegment == TimeSegment.AmPm) " " else ":"
                    Text(
                        text = sep,
                        enabled = segmentsEnabled,
                        style = resolveTextStyle(
                            typography = Win9xTheme.typography,
                            enabled = segmentsEnabled,
                            selected = false,
                            defaultTextColor = colorScheme.windowText,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun PickerSegmentLabel(
    text: String,
    enabled: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colorScheme = Win9xTheme.colorScheme
    Box(
        modifier = Modifier
            .background(if (selected) colorScheme.highlight else Color.Transparent)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 1.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            enabled = enabled,
            selected = selected,
            style = resolveTextStyle(
                typography = Win9xTheme.typography,
                enabled = enabled,
                selected = selected,
                defaultTextColor = colorScheme.windowText,
            ),
        )
    }
}

@Composable
private fun DatePickerInlineCheckbox(
    checked: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    CheckboxBox(
        state = if (checked) CheckboxState.Checked else CheckboxState.Unchecked,
        enabled = enabled,
        isPressed = isPressed,
        modifier = modifier
            .focusProperties { canFocus = false }
            .semantics {
                toggleableState = if (checked) ToggleableState.On else ToggleableState.Off
            }
            .clickable(
                enabled = enabled,
                role = Role.Checkbox,
                interactionSource = interactionSource,
                indication = null,
                onClick = onToggle,
            ),
    )
}
