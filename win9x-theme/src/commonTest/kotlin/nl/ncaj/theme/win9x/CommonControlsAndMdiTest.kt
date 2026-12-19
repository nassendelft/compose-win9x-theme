package nl.ncaj.theme.win9x

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.controls.DatePickerFormat
import nl.ncaj.theme.win9x.controls.DateSegment
import nl.ncaj.theme.win9x.controls.HyperlinkUnderline
import nl.ncaj.theme.win9x.controls.IpAddress
import nl.ncaj.theme.win9x.controls.MdiChildWindowState
import nl.ncaj.theme.win9x.controls.MdiMinimizedBarHeight
import nl.ncaj.theme.win9x.controls.MdiMinimizedBarWidth
import nl.ncaj.theme.win9x.controls.MdiState
import nl.ncaj.theme.win9x.controls.TimeSegment
import nl.ncaj.theme.win9x.controls.Win9xDate
import nl.ncaj.theme.win9x.controls.Win9xDayOfWeek
import nl.ncaj.theme.win9x.controls.Win9xTime
import nl.ncaj.theme.win9x.controls.applyDateSegmentDigit
import nl.ncaj.theme.win9x.controls.applyIpOctetInput
import nl.ncaj.theme.win9x.controls.applyTimeSegmentDigit
import nl.ncaj.theme.win9x.controls.buildMonthCalendarCells
import nl.ncaj.theme.win9x.controls.computeMdiCascadeBounds
import nl.ncaj.theme.win9x.controls.computeMdiMinimizedIconPositions
import nl.ncaj.theme.win9x.controls.computeMdiTileBounds
import nl.ncaj.theme.win9x.controls.dateSegmentsForFormat
import nl.ncaj.theme.win9x.controls.orderedDaysOfWeek
import nl.ncaj.theme.win9x.controls.resolveHyperlinkVisualState
import nl.ncaj.theme.win9x.controls.resolveMonthCalendarKeyNavigation
import nl.ncaj.theme.win9x.controls.stepDateSegment
import nl.ncaj.theme.win9x.controls.stepIpOctet
import nl.ncaj.theme.win9x.controls.stepTimeSegment
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CommonControlsAndMdiTest {

    // -------------------------------------------------------------------------
    // Hyperlink
    // -------------------------------------------------------------------------

    @Test
    fun hyperlinkVisualStateResolvesColorsUnderlineAndCursor() {
        val scheme = ColorScheme()
        val visitedColor = Color(0xFF800080)
        val pressedColor = Color(0xFFFF0000)

        val normal = resolveHyperlinkVisualState(
            enabled = true,
            visited = false,
            isHovered = false,
            isPressed = false,
            underline = HyperlinkUnderline.OnHover,
            colorScheme = scheme,
            visitedColor = visitedColor,
            pressedColor = pressedColor,
        )
        assertEquals(scheme.hotLight, normal.textColor)
        assertFalse(normal.underlined)
        assertTrue(normal.useHandCursor)

        val hovered = resolveHyperlinkVisualState(
            enabled = true,
            visited = false,
            isHovered = true,
            isPressed = false,
            underline = HyperlinkUnderline.OnHover,
            colorScheme = scheme,
            visitedColor = visitedColor,
            pressedColor = pressedColor,
        )
        assertEquals(scheme.hotLight, hovered.textColor)
        assertTrue(hovered.underlined)
        assertTrue(hovered.useHandCursor)

        val visited = resolveHyperlinkVisualState(
            enabled = true,
            visited = true,
            isHovered = false,
            isPressed = false,
            underline = HyperlinkUnderline.Always,
            colorScheme = scheme,
            visitedColor = visitedColor,
            pressedColor = pressedColor,
        )
        assertEquals(visitedColor, visited.textColor)
        assertTrue(visited.underlined)

        val pressed = resolveHyperlinkVisualState(
            enabled = true,
            visited = true,
            isHovered = true,
            isPressed = true,
            underline = HyperlinkUnderline.Never,
            colorScheme = scheme,
            visitedColor = visitedColor,
            pressedColor = Color.Red,
        )
        assertEquals(Color.Red, pressed.textColor)
        assertFalse(pressed.underlined)

        val disabled = resolveHyperlinkVisualState(
            enabled = false,
            visited = false,
            isHovered = true,
            isPressed = true,
            underline = HyperlinkUnderline.Always,
            colorScheme = scheme,
            visitedColor = visitedColor,
            pressedColor = pressedColor,
        )
        assertEquals(scheme.grayText, disabled.textColor)
        assertTrue(disabled.underlined)
        assertFalse(disabled.useHandCursor)
    }

    // -------------------------------------------------------------------------
    // IP Address Input
    // -------------------------------------------------------------------------

    @Test
    fun ipAddressParsingFormattingAndMutation() {
        assertTrue(IpAddress.Blank.isBlank)
        assertFalse(IpAddress.Blank.isComplete)
        assertEquals("...", IpAddress.Blank.toDotDecimalString())

        val parsed = IpAddress.parse("192.168.1.42")
        assertEquals(IpAddress(192, 168, 1, 42), parsed)
        assertNotNull(parsed)
        assertTrue(parsed.isComplete)
        assertFalse(parsed.isBlank)
        assertEquals("192.168.1.42", parsed.toDotDecimalString())
        assertEquals(168, parsed[1])
        assertEquals(IpAddress(192, 168, 0, 42), parsed.withOctet(2, 0))

        assertEquals(IpAddress(10, null, 0, 1), IpAddress.parse("10..0.1"))
        assertEquals(IpAddress(255, 0, 0, 1), IpAddress.parse("256.0.0.1"))
        assertNull(IpAddress.parse("192.168.1"))
        assertNull(IpAddress.parse("192.168.a.1"))
    }

    @Test
    fun ipOctetInputClampsBeepsAndAutoAdvances() {
        val empty = applyIpOctetInput("")
        assertNotNull(empty)
        assertNull(empty.octetValue)
        assertEquals("", empty.displayText)
        assertFalse(empty.advanceToNext)
        assertFalse(empty.clampedBeep)

        val twoDigits = applyIpOctetInput("19")
        assertNotNull(twoDigits)
        assertEquals(19, twoDigits.octetValue)
        assertEquals("19", twoDigits.displayText)
        assertFalse(twoDigits.advanceToNext)
        assertFalse(twoDigits.clampedBeep)

        val threeDigits = applyIpOctetInput("192")
        assertNotNull(threeDigits)
        assertEquals(192, threeDigits.octetValue)
        assertEquals("192", threeDigits.displayText)
        assertTrue(threeDigits.advanceToNext)
        assertFalse(threeDigits.clampedBeep)

        val overflow = applyIpOctetInput("300")
        assertNotNull(overflow)
        assertEquals(255, overflow.octetValue)
        assertEquals("255", overflow.displayText)
        assertTrue(overflow.advanceToNext)
        assertTrue(overflow.clampedBeep)

        assertNull(applyIpOctetInput("12a"))

        assertEquals(0, stepIpOctet(current = null, delta = 1))
        assertEquals(255, stepIpOctet(current = null, delta = -1))
        assertEquals(255, stepIpOctet(current = 255, delta = 1))
        assertEquals(0, stepIpOctet(current = 0, delta = -1))
        assertEquals(11, stepIpOctet(current = 10, delta = 1))
    }

    // -------------------------------------------------------------------------
    // Month Calendar & Win9xDate / Win9xTime
    // -------------------------------------------------------------------------

    @Test
    fun win9xDateCalendarMathAndFormatting() {
        assertFalse(Win9xDate.isLeapYear(1900))
        assertTrue(Win9xDate.isLeapYear(2000))
        assertTrue(Win9xDate.isLeapYear(1996))
        assertFalse(Win9xDate.isLeapYear(1998))

        assertEquals(29, Win9xDate.daysInMonth(2000, 2))
        assertEquals(28, Win9xDate.daysInMonth(1900, 2))
        assertEquals(30, Win9xDate.daysInMonth(1998, 6))

        // Windows 98 launch date: Thursday, June 25, 1998
        val win98Launch = Win9xDate(1998, 6, 25)
        assertEquals(Win9xDayOfWeek.Thursday, win98Launch.dayOfWeek)
        assertEquals("6/25/1998", win98Launch.formatShort())
        assertEquals("1998-06-25", win98Launch.formatIso())
        assertEquals(Win9xDayOfWeek.Saturday, Win9xDate(2000, 1, 1).dayOfWeek)

        // Epoch day roundtrip across multiple centuries
        val testDates = listOf(
            Win9xDate(1900, 1, 1),
            Win9xDate(1969, 12, 31),
            Win9xDate(1970, 1, 1),
            Win9xDate(1998, 6, 25),
            Win9xDate(2000, 2, 29),
            Win9xDate(2024, 2, 29),
            Win9xDate(2100, 3, 1),
        )
        testDates.forEach { d ->
            assertEquals(d, Win9xDate.fromEpochDay(d.toEpochDay()))
        }

        // Month & year arithmetic with clamping
        assertEquals(Win9xDate(1998, 7, 2), win98Launch.plusDays(7))
        assertEquals(Win9xDate(1998, 6, 18), win98Launch.minusDays(7))
        assertEquals(Win9xDate(2001, 2, 28), Win9xDate(2000, 2, 29).plusYears(1))
        assertEquals(Win9xDate(1998, 2, 28), Win9xDate(1998, 1, 31).plusMonths(1))
        assertEquals(Win9xDate(1997, 12, 31), Win9xDate(1998, 1, 31).plusMonths(-1))

        // ISO week numbers
        assertEquals(1, Win9xDate(2020, 1, 1).isoWeekNumber())
        assertEquals(53, Win9xDate(2020, 12, 31).isoWeekNumber())
        assertEquals(53, Win9xDate(2021, 1, 1).isoWeekNumber())
        assertEquals(1, Win9xDate(2021, 1, 4).isoWeekNumber())
    }

    @Test
    fun win9xTimeFormatting() {
        val midnight = Win9xTime(0, 5, 9)
        assertFalse(midnight.isPm)
        assertEquals(12, midnight.hour12)
        assertEquals("00:05:09", midnight.format24Hour(showSeconds = true))
        assertEquals("00:05", midnight.format24Hour(showSeconds = false))
        assertEquals("12:05:09 AM", midnight.format12Hour(showSeconds = true))

        val afternoon = Win9xTime(15, 30, 0)
        assertTrue(afternoon.isPm)
        assertEquals(3, afternoon.hour12)
        assertEquals("03:30 PM", afternoon.format12Hour(showSeconds = false))
    }

    @Test
    fun monthCalendarGridAndKeyboardNavigation() {
        val cellsSun = buildMonthCalendarCells(
            displayYear = 1998,
            displayMonth = 6,
            firstDayOfWeek = Win9xDayOfWeek.Sunday,
            minDate = Win9xDate(1998, 6, 10),
            maxDate = Win9xDate(1998, 6, 25),
        )
        assertEquals(42, cellsSun.size)
        // June 1, 1998 was a Monday, so index 0 is Sunday May 31, 1998
        assertEquals(Win9xDate(1998, 5, 31), cellsSun[0].date)
        assertFalse(cellsSun[0].isCurrentMonth)
        assertFalse(cellsSun[0].isEnabled)
        assertEquals(Win9xDate(1998, 6, 1), cellsSun[1].date)
        assertTrue(cellsSun[1].isCurrentMonth)
        assertFalse(cellsSun[1].isEnabled)
        assertTrue(cellsSun.first { it.date == Win9xDate(1998, 6, 10) }.isEnabled)
        assertTrue(cellsSun.first { it.date == Win9xDate(1998, 6, 25) }.isEnabled)
        assertFalse(cellsSun.first { it.date == Win9xDate(1998, 6, 26) }.isEnabled)

        val cellsMon = buildMonthCalendarCells(
            displayYear = 1998,
            displayMonth = 6,
            firstDayOfWeek = Win9xDayOfWeek.Monday,
        )
        assertEquals(Win9xDate(1998, 6, 1), cellsMon[0].date)
        assertEquals(Win9xDayOfWeek.Monday, orderedDaysOfWeek(Win9xDayOfWeek.Monday).first())

        val start = Win9xDate(1998, 6, 25)
        assertEquals(Win9xDate(1998, 6, 24), resolveMonthCalendarKeyNavigation(Key.DirectionLeft, false, start, null, null))
        assertEquals(Win9xDate(1998, 6, 26), resolveMonthCalendarKeyNavigation(Key.DirectionRight, false, start, null, null))
        assertEquals(Win9xDate(1998, 6, 18), resolveMonthCalendarKeyNavigation(Key.DirectionUp, false, start, null, null))
        assertEquals(Win9xDate(1998, 7, 2), resolveMonthCalendarKeyNavigation(Key.DirectionDown, false, start, null, null))
        assertEquals(Win9xDate(1998, 5, 25), resolveMonthCalendarKeyNavigation(Key.PageUp, false, start, null, null))
        assertEquals(Win9xDate(1998, 7, 25), resolveMonthCalendarKeyNavigation(Key.PageDown, false, start, null, null))
        assertEquals(Win9xDate(1997, 6, 25), resolveMonthCalendarKeyNavigation(Key.PageUp, true, start, null, null))
        assertEquals(Win9xDate(1999, 6, 25), resolveMonthCalendarKeyNavigation(Key.PageDown, true, start, null, null))
        assertEquals(Win9xDate(1998, 6, 1), resolveMonthCalendarKeyNavigation(Key.MoveHome, false, start, null, null))
        assertEquals(Win9xDate(1998, 6, 30), resolveMonthCalendarKeyNavigation(Key.MoveEnd, false, start, null, null))
    }

    // -------------------------------------------------------------------------
    // Date/Time Picker Segment Editing
    // -------------------------------------------------------------------------

    @Test
    fun datePickerSegmentSteppingAndDigitEntry() {
        assertEquals(listOf(DateSegment.Month, DateSegment.Day, DateSegment.Year), dateSegmentsForFormat(DatePickerFormat.Short))
        assertEquals(listOf(DateSegment.Year, DateSegment.Month, DateSegment.Day), dateSegmentsForFormat(DatePickerFormat.Iso))

        // Stepping month from Jan 31 clamps day to Feb 28
        assertEquals(
            Win9xDate(1998, 2, 28),
            stepDateSegment(Win9xDate(1998, 1, 31), DateSegment.Month, delta = 1),
        )
        // Stepping month wraps Dec -> Jan
        assertEquals(
            Win9xDate(1998, 1, 15),
            stepDateSegment(Win9xDate(1998, 12, 15), DateSegment.Month, delta = 1),
        )
        // Stepping day wraps within month
        assertEquals(
            Win9xDate(1998, 6, 1),
            stepDateSegment(Win9xDate(1998, 6, 30), DateSegment.Day, delta = 1),
        )

        // Digit entry for month ("1" -> Jan, then "2" -> Dec)
        val (d1, buf1) = applyDateSegmentDigit(Win9xDate(1998, 6, 25), DateSegment.Month, 1, "")
        assertEquals(Win9xDate(1998, 1, 25), d1)
        assertEquals("1", buf1)
        val (d2, buf2) = applyDateSegmentDigit(d1, DateSegment.Month, 2, buf1)
        assertEquals(Win9xDate(1998, 12, 25), d2)
        assertEquals("", buf2)

        // Digit entry for year builds 4 digits and clears buffer once complete
        var yDate = Win9xDate(1998, 6, 25)
        var yBuf = ""
        for (digit in listOf(2, 0, 0, 1)) {
            val (nextDate, nextBuf) = applyDateSegmentDigit(yDate, DateSegment.Year, digit, yBuf)
            yDate = nextDate
            yBuf = nextBuf
        }
        assertEquals(2001, yDate.year)
        assertEquals("", yBuf)
    }

    @Test
    fun timePickerSegmentSteppingAndDigitEntry() {
        val base = Win9xTime(11, 59, 59)
        assertEquals(Win9xTime(12, 59, 59), stepTimeSegment(base, TimeSegment.Hour, delta = 1, use24Hour = true))
        assertEquals(Win9xTime(0, 59, 59), stepTimeSegment(Win9xTime(23, 59, 59), TimeSegment.Hour, delta = 1, use24Hour = true))
        assertEquals(Win9xTime(11, 0, 59), stepTimeSegment(base, TimeSegment.Minute, delta = 1, use24Hour = false))
        assertEquals(Win9xTime(11, 59, 0), stepTimeSegment(base, TimeSegment.Second, delta = 1, use24Hour = false))
        assertEquals(Win9xTime(23, 59, 59), stepTimeSegment(base, TimeSegment.AmPm, delta = 1, use24Hour = false))

        // 12-hour digit entry preserves PM period
        val (t1, b1) = applyTimeSegmentDigit(Win9xTime(15, 0, 0), TimeSegment.Hour, 1, "", use24Hour = false)
        assertEquals(13, t1.hour) // 1 PM
        val (t2, _) = applyTimeSegmentDigit(t1, TimeSegment.Hour, 2, b1, use24Hour = false)
        assertEquals(12, t2.hour) // 12 PM
    }

    // -------------------------------------------------------------------------
    // MDI Container State & Geometry
    // -------------------------------------------------------------------------

    @Test
    fun mdiCascadeTileAndMinimizedIconGeometry() {
        val workspace = DpSize(600.dp, 400.dp)

        val cascade = computeMdiCascadeBounds(count = 3, workspaceSize = workspace)
        assertEquals(3, cascade.size)
        assertTrue(cascade[1].x > cascade[0].x)
        assertTrue(cascade[1].y > cascade[0].y)
        assertTrue(cascade[2].x > cascade[1].x)
        assertTrue(cascade[2].y > cascade[1].y)

        // Horizontal tile of 2 windows -> stacked vertically (full width, half height)
        val tileH2 = computeMdiTileBounds(count = 2, workspaceSize = workspace, horizontal = true)
        assertEquals(2, tileH2.size)
        assertEquals(600.dp, tileH2[0].width)
        assertEquals(200.dp, tileH2[0].height)
        assertEquals(0.dp, tileH2[0].y)
        assertEquals(200.dp, tileH2[1].y)

        // Vertical tile of 2 windows -> side-by-side (half width, full height)
        val tileV2 = computeMdiTileBounds(count = 2, workspaceSize = workspace, horizontal = false)
        assertEquals(2, tileV2.size)
        assertEquals(300.dp, tileV2[0].width)
        assertEquals(400.dp, tileV2[0].height)
        assertEquals(0.dp, tileV2[0].x)
        assertEquals(300.dp, tileV2[1].x)

        // Tile of 4 windows -> 2x2 grid covering workspace
        val tile4 = computeMdiTileBounds(count = 4, workspaceSize = workspace, horizontal = true)
        assertEquals(4, tile4.size)
        assertEquals(300.dp, tile4[0].width)
        assertEquals(200.dp, tile4[0].height)

        // Minimized icons start at bottom-left and wrap upward
        val icons = computeMdiMinimizedIconPositions(count = 5, workspaceSize = workspace)
        assertEquals(5, icons.size)
        assertEquals(0.dp, icons[0].x)
        assertEquals(400.dp - MdiMinimizedBarHeight, icons[0].y)
        assertEquals(MdiMinimizedBarWidth, icons[1].x)
        assertEquals(400.dp - MdiMinimizedBarHeight, icons[1].y)
        // 600 / 160 = 3 per row, so index 3 wraps to the row above
        assertEquals(0.dp, icons[3].x)
        assertEquals(400.dp - MdiMinimizedBarHeight * 2, icons[3].y)
    }

    @Test
    fun mdiStateZOrderCyclingMaximizeMinimizeRestoreAndClose() {
        val doc1 = MdiChildWindowState(id = "doc1", title = "Document 1", initialPosition = DpOffset(10.dp, 10.dp))
        val doc2 = MdiChildWindowState(id = "doc2", title = "Document 2", initialPosition = DpOffset(40.dp, 40.dp))
        val doc3 = MdiChildWindowState(id = "doc3", title = "Document 3", initialPosition = DpOffset(70.dp, 70.dp))

        val state = MdiState(listOf(doc1, doc2))
        state.workspaceSize = DpSize(600.dp, 400.dp)
        assertEquals("doc2", state.activeChildId)

        // Opening doc3 activates and brings it to top of z-order
        state.open(doc3)
        assertEquals("doc3", state.activeChildId)
        assertEquals(listOf("doc1", "doc2", "doc3"), state.children.map { it.id })

        // Activating doc1 moves it to the end of z-order
        state.activate("doc1")
        assertEquals("doc1", state.activeChildId)
        assertEquals("doc1", state.children.last().id)

        // Ctrl+Tab cycles to next child; Ctrl+Shift+Tab cycles backward
        assertTrue(state.activateNext())
        assertEquals("doc2", state.activeChildId)
        assertTrue(state.activatePrevious())
        assertEquals("doc1", state.activeChildId)

        // Maximizing doc1 sets maximizedChild; activating doc2 transfers maximized state
        state.maximize("doc1")
        assertTrue(doc1.isMaximized)
        assertEquals("doc1", state.maximizedChild?.id)

        state.activate("doc2")
        assertTrue(doc2.isMaximized)
        assertFalse(doc1.isMaximized)
        assertEquals("doc2", state.maximizedChild?.id)

        // Closing maximized doc2 transfers maximized state to next active child
        state.close("doc2")
        assertEquals(2, state.children.size)
        assertEquals("doc1", state.activeChildId)
        assertTrue(doc1.isMaximized)

        // Restore clears maximized
        state.restore("doc1")
        assertFalse(doc1.isMaximized)
        assertNull(state.maximizedChild)

        // Minimize assigns a minimized position and activates the other floating child
        state.minimize("doc1")
        assertTrue(doc1.isMinimized)
        assertNotNull(doc1.minimizedPosition)
        assertEquals("doc3", state.activeChildId)

        // Arrange icons repositions minimized children cleanly
        state.arrangeIcons()
        assertEquals(DpOffset(0.dp, 400.dp - MdiMinimizedBarHeight), doc1.minimizedPosition)

        // Cascade & tile update bounds for non-minimized children
        state.restore("doc1")
        state.tileVertical()
        assertEquals(300.dp, doc3.size.width)
        assertEquals(300.dp, doc1.size.width)
        state.cascade()
        assertTrue(doc1.position.x > doc3.position.x)
    }
}
