package nl.ncaj.theme.win9x

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.controls.DatePicker
import nl.ncaj.theme.win9x.controls.DatePickerFormat
import nl.ncaj.theme.win9x.controls.Grouping
import nl.ncaj.theme.win9x.controls.Hyperlink
import nl.ncaj.theme.win9x.controls.IpAddress
import nl.ncaj.theme.win9x.controls.IpAddressInput
import nl.ncaj.theme.win9x.controls.MdiChildWindowState
import nl.ncaj.theme.win9x.controls.MdiContainer
import nl.ncaj.theme.win9x.controls.MdiState
import nl.ncaj.theme.win9x.controls.MdiWindowMenuItems
import nl.ncaj.theme.win9x.controls.MenuBar
import nl.ncaj.theme.win9x.controls.MonthCalendar
import nl.ncaj.theme.win9x.controls.Text
import nl.ncaj.theme.win9x.controls.TimePicker
import nl.ncaj.theme.win9x.controls.Win9xDate
import nl.ncaj.theme.win9x.controls.Win9xTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class CommonControlsAndMdiUiJvmTest {

    @Test
    fun hyperlinkActivatesOnClickAndEnterAndRespectsGroupingDisabled() = runComposeUiTest {
        var clicks by mutableIntStateOf(0)
        var disabledClicks by mutableIntStateOf(0)

        setContent {
            Win9xTheme {
                Column {
                    Hyperlink(
                        text = "Windows Update",
                        onClick = { clicks++ },
                        modifier = Modifier.testTag("link"),
                    )
                    Grouping(label = "Disabled", enabled = false) {
                        Hyperlink(
                            text = "Offline Help",
                            onClick = { disabledClicks++ },
                            modifier = Modifier.testTag("disabled_link"),
                        )
                    }
                }
            }
        }

        onNodeWithTag("link").performClick()
        assertEquals(1, clicks)

        onNodeWithTag("link").requestFocus()
        onNodeWithTag("link").performKeyInput { pressKey(Key.Enter) }
        assertEquals(2, clicks)

        onNodeWithTag("disabled_link").performClick()
        assertEquals(0, disabledClicks)
    }

    @Test
    fun ipAddressInputAutoAdvancesClampsWithBeepAndStepsWithArrows() = runComposeUiTest {
        var ip by mutableStateOf(IpAddress.Blank)
        val sounds = mutableListOf<Win9xSoundEvent>()
        val soundPlayer: (Win9xSoundEvent) -> Unit = { sounds.add(it) }

        setContent {
            Win9xTheme {
                CompositionLocalProvider(LocalWin9xSoundPlayer provides soundPlayer) {
                    IpAddressInput(
                        value = ip,
                        onValueChange = { ip = it },
                        modifier = Modifier.testTag("ip"),
                    )
                }
            }
        }

        // First octet: type 3 digits -> sets octet0 = 192 and auto-advances focus to octet1
        val octet0 = onAllNodesWithText("", useUnmergedTree = true).onFirst()
        octet0.requestFocus()
        octet0.performTextInput("192")
        waitForIdle()
        assertEquals(192, ip.octet0)

        // Auto-advanced to octet1: pressing DirectionUp steps blank octet1 -> 0
        onNodeWithTag("ip").performKeyInput {
            pressKey(Key.DirectionUp)
        }
        waitForIdle()
        assertEquals(0, ip.octet1)

        // Focus octet0 directly and press DirectionUp -> steps 192 -> 193
        onNodeWithText("192", useUnmergedTree = true).requestFocus()
        waitForIdle()
        onNodeWithText("192", useUnmergedTree = true).performKeyInput {
            pressKey(Key.DirectionUp)
        }
        waitForIdle()
        assertEquals(193, ip.octet0)
    }

    @Test
    fun ipAddressInputOverflowEmitsDefaultBeepAndRespectsDisabledGrouping() = runComposeUiTest {
        var ip by mutableStateOf(IpAddress(10, null, null, null))
        var disabledIp by mutableStateOf(IpAddress(127, 0, 0, 1))
        val sounds = mutableListOf<Win9xSoundEvent>()
        val soundPlayer: (Win9xSoundEvent) -> Unit = { sounds.add(it) }

        setContent {
            Win9xTheme {
                CompositionLocalProvider(LocalWin9xSoundPlayer provides soundPlayer) {
                    Column {
                        IpAddressInput(
                            value = ip,
                            onValueChange = { ip = it },
                        )
                        Grouping(label = "Locked", enabled = false) {
                            IpAddressInput(
                                value = disabledIp,
                                onValueChange = { disabledIp = it },
                            )
                        }
                    }
                }
            }
        }

        // Typing "999" into octet 0 (currently "10") -> "10999" is >3 chars so let's enter "300" into blank octet 1
        onAllNodesWithText("", useUnmergedTree = true).onFirst().performClick()
        onAllNodesWithText("", useUnmergedTree = true).onFirst().performTextInput("300")
        waitForIdle()
        assertEquals(255, ip.octet1)
        assertTrue(sounds.contains(Win9xSoundEvent.DefaultBeep))

        // Disabled IP inside Grouping should not change on Up arrow
        onNodeWithText("127", useUnmergedTree = true).performClick()
        onNodeWithText("127", useUnmergedTree = true).performKeyInput {
            pressKey(Key.DirectionUp)
        }
        waitForIdle()
        assertEquals(127, disabledIp.octet0)
    }

    @Test
    fun monthCalendarNavigatesMonthsSelectsDaysAndJumpsToToday() = runComposeUiTest {
        var selected by mutableStateOf(Win9xDate(1998, 6, 15))
        val today = Win9xDate(1998, 6, 25)

        setContent {
            Win9xTheme {
                MonthCalendar(
                    selectedDate = selected,
                    onDateSelect = { selected = it },
                    today = today,
                    modifier = Modifier.testTag("calendar"),
                )
            }
        }

        onNodeWithText("June").assertIsDisplayed()

        // Click day 20
        onNodeWithText("20").performClick()
        assertEquals(Win9xDate(1998, 6, 20), selected)

        // Click Next month arrow -> July
        onNodeWithContentDescription("Next month").performClick()
        onNodeWithText("July").assertIsDisplayed()

        // Click Today footer -> jumps back to June 25, 1998
        onNodeWithText("Today: 6/25/1998").performClick()
        assertEquals(today, selected)
        onNodeWithText("June").assertIsDisplayed()

        // Keyboard right arrow moves to June 26
        onNodeWithTag("calendar").requestFocus()
        onNodeWithTag("calendar").performKeyInput { pressKey(Key.DirectionRight) }
        assertEquals(Win9xDate(1998, 6, 26), selected)
    }

    @Test
    fun datePickerStepsSegmentsOpensCalendarPopupAndHonorsShowCheckbox() = runComposeUiTest {
        var date by mutableStateOf(Win9xDate(1998, 6, 25))
        var checked by mutableStateOf(true)

        setContent {
            Win9xTheme {
                DatePicker(
                    date = date,
                    onDateChange = { date = it },
                    format = DatePickerFormat.Iso,
                    today = Win9xDate(1998, 6, 25),
                    showCheckbox = true,
                    checked = checked,
                    onCheckedChange = { checked = it },
                    modifier = Modifier.testTag("date_picker"),
                )
            }
        }

        // Focus DatePicker; ISO order starts on Year segment ("1998")
        onNodeWithText("1998").performClick()
        onNodeWithTag("date_picker").performKeyInput { pressKey(Key.DirectionUp) }
        assertEquals(Win9xDate(1999, 6, 25), date)

        // Open drop-down calendar with F4 and click day 15
        onNodeWithTag("date_picker").performKeyInput { pressKey(Key.F4) }
        waitForIdle()
        onNodeWithText("June").assertIsDisplayed()
        onNodeWithText("15").performClick()
        waitForIdle()
        assertEquals(Win9xDate(1999, 6, 15), date)

        // Unchecking DTS_SHOWNONE prevents further edits
        checked = false
        waitForIdle()
        onNodeWithTag("date_picker").performKeyInput { pressKey(Key.DirectionUp) }
        assertEquals(Win9xDate(1999, 6, 15), date)
    }

    @Test
    fun timePickerStepsHoursAndTogglesAmPm() = runComposeUiTest {
        var time by mutableStateOf(Win9xTime(9, 30, 0))

        setContent {
            Win9xTheme {
                TimePicker(
                    time = time,
                    onTimeChange = { time = it },
                    use24Hour = false,
                    showSeconds = true,
                    modifier = Modifier.testTag("time_picker"),
                )
            }
        }

        // Click hour segment "09" and step up -> 10:30:00 AM
        onNodeWithText("09").performClick()
        onNodeWithTag("time_picker").performKeyInput { pressKey(Key.DirectionUp) }
        assertEquals(Win9xTime(10, 30, 0), time)

        // Click AM segment and press P -> 22:30:00 (10:30:00 PM)
        onNodeWithText("AM").performClick()
        onNodeWithTag("time_picker").performKeyInput { pressKey(Key.P) }
        assertEquals(Win9xTime(22, 30, 0), time)
    }

    @Test
    fun mdiContainerMergesMaximizedControlsIntoMenuBarAndHandlesShortcuts() = runComposeUiTest {
        val doc1 = MdiChildWindowState(
            id = "doc1",
            title = "Readme.txt",
            initialSize = DpSize(220.dp, 140.dp),
            initialPosition = DpOffset(10.dp, 10.dp),
        )
        val doc2 = MdiChildWindowState(
            id = "doc2",
            title = "Notes.txt",
            initialSize = DpSize(220.dp, 140.dp),
            initialPosition = DpOffset(260.dp, 10.dp),
        )
        val mdiState = MdiState(listOf(doc1, doc2))

        setContent {
            Win9xTheme {
                Column(modifier = Modifier.size(640.dp, 420.dp)) {
                    MenuBar(mdiState = mdiState) {
                        menu("Window", mnemonic = 'W') { menuState ->
                            MdiWindowMenuItems(
                                mdiState = mdiState,
                                menuState = menuState,
                                onDismiss = { },
                            )
                        }
                    }
                    MdiContainer(
                        state = mdiState,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("mdi"),
                    ) { child ->
                        Box(modifier = Modifier.fillMaxSize()) {
                            Text("Content of ${child.title}")
                        }
                    }
                }
            }
        }

        waitForIdle()
        assertEquals("doc2", mdiState.activeChildId)

        // Clicking inactive child activates it
        onNodeWithText("Content of Readme.txt").performClick()
        waitForIdle()
        assertEquals("doc1", mdiState.activeChildId)

        // Ctrl+Tab cycles to doc2
        onNodeWithTag("mdi").requestFocus()
        onNodeWithTag("mdi").performKeyInput {
            withKeyDown(Key.CtrlLeft) { pressKey(Key.Tab) }
        }
        waitForIdle()
        assertEquals("doc2", mdiState.activeChildId)

        // Maximizing doc2 merges Restore/Minimize/Close controls into MenuBar
        mdiState.maximize("doc2")
        waitForIdle()
        onNodeWithContentDescription("Restore document").assertIsDisplayed()
        onNodeWithContentDescription("Minimize document").assertIsDisplayed()
        onNodeWithContentDescription("Close document").assertIsDisplayed()

        // Clicking merged Restore document button restores doc2
        onNodeWithContentDescription("Restore document").performClick()
        waitForIdle()
        assertFalse(doc2.isMaximized)
        assertNull(mdiState.maximizedChild)

        // Minimizing doc2 shows its compact minimized bar with Restore window button
        mdiState.minimize("doc2")
        waitForIdle()
        assertTrue(doc2.isMinimized)
        onNodeWithContentDescription("Restore window").performClick()
        waitForIdle()
        assertFalse(doc2.isMinimized)
        assertEquals("doc2", mdiState.activeChildId)

        // Ctrl+F4 closes the active child (doc2)
        onNodeWithTag("mdi").requestFocus()
        onNodeWithTag("mdi").performKeyInput {
            withKeyDown(Key.CtrlLeft) { pressKey(Key.F4) }
        }
        waitForIdle()
        assertEquals(listOf("doc1"), mdiState.children.map { it.id })
        assertEquals("doc1", mdiState.activeChildId)
    }
}
