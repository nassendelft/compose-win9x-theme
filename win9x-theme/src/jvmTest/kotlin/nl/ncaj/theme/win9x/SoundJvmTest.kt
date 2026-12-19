package nl.ncaj.theme.win9x

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.controls.DesktopWindow
import nl.ncaj.theme.win9x.controls.DesktopWindowState
import nl.ncaj.theme.win9x.controls.MdiChildWindowState
import nl.ncaj.theme.win9x.controls.MdiContainer
import nl.ncaj.theme.win9x.controls.MdiState
import nl.ncaj.theme.win9x.controls.MenuBar
import nl.ncaj.theme.win9x.controls.MenuItemLabel
import nl.ncaj.theme.win9x.controls.Text
import nl.ncaj.theme.win9x.controls.rememberMenuBarState
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TestTimeSource

private class RecordingJvmAudioOutput(
    private val throwOnPlay: Boolean = false,
) : JvmAudioOutput {
    val playedPcm = mutableListOf<DecodedPcmAudio>()
    var beepCount: Int = 0

    override fun playPcm(audio: DecodedPcmAudio) {
        if (throwOnPlay) error("Simulated audio device failure")
        playedPcm.add(audio)
    }

    override fun playSystemBeep() {
        if (throwOnPlay) error("Simulated beep failure")
        beepCount++
    }
}

private val DirectExecutor = Executor { runnable -> runnable.run() }

@OptIn(ExperimentalTestApi::class)
class SoundJvmTest {

    @Test
    fun jvmSoundPlayerPlaysSynthesizedWavBytesSystemBeepAndRespectsLiveSchemeUpdates() {
        val output = RecordingJvmAudioOutput()
        val timeSource = TestTimeSource()
        val scheme = Win9xSoundSchemes.windowsDefault()
        val player = createJvmSoundPlayer(
            soundScheme = scheme,
            audioOutput = output,
            executor = DirectExecutor,
            throttleMillis = 50L,
            timeSource = timeSource,
        )

        // DefaultBeep -> synthesized PCM
        player(Win9xSoundEvent.DefaultBeep)
        assertEquals(1, output.playedPcm.size)
        assertEquals(22_050f, output.playedPcm.first().sampleRate)
        assertTrue(output.playedPcm.first().pcmBytes.isNotEmpty())

        // Silent event in windowsDefault() does nothing
        player(Win9xSoundEvent.MenuPopup)
        assertEquals(1, output.playedPcm.size)

        // Live scheme mutation immediately takes effect
        scheme.updateSoundSchemeFrom(Win9xSoundSchemes.systemBeep())
        timeSource += 60.milliseconds
        player(Win9xSoundEvent.DefaultBeep)
        assertEquals(1, output.beepCount)

        // Custom RIFF/WAVE bytes decode and play via javax.sound.sampled
        val synthesized = Win9xSoundSchemes.windowsDefault().information as Win9xSoundClip.Synthesized
        val wavBytes = encodePcm16ToWav(synthesizePcm16(synthesized), sampleRate = synthesized.sampleRate)
        scheme.information = Win9xSoundClip.WavBytes(wavBytes)
        player(Win9xSoundEvent.Information)
        assertEquals(2, output.playedPcm.size)
        assertEquals(synthesized.sampleRate.toFloat(), output.playedPcm.last().sampleRate)
        assertEquals(16, output.playedPcm.last().sampleSizeInBits)
        assertEquals(1, output.playedPcm.last().channels)
    }

    @Test
    fun jvmSoundPlayerThrottlesRapidDuplicateEventsWithoutBlockingOtherEvents() {
        val output = RecordingJvmAudioOutput()
        val timeSource = TestTimeSource()
        val player = createJvmSoundPlayer(
            soundScheme = Win9xSoundSchemes.windowsDefault(),
            audioOutput = output,
            executor = DirectExecutor,
            throttleMillis = 50L,
            timeSource = timeSource,
        )

        player(Win9xSoundEvent.DefaultBeep)
        timeSource += 10.milliseconds
        player(Win9xSoundEvent.DefaultBeep) // throttled
        player(Win9xSoundEvent.Warning) // distinct event still plays immediately
        assertEquals(2, output.playedPcm.size)

        timeSource += 50.milliseconds
        player(Win9xSoundEvent.DefaultBeep) // throttle window elapsed
        assertEquals(3, output.playedPcm.size)
    }

    @Test
    fun jvmSoundPlayerSwallowsAudioBackendExceptionsGracefully() {
        val failingOutput = RecordingJvmAudioOutput(throwOnPlay = true)
        val player = createJvmSoundPlayer(
            soundScheme = Win9xSoundSchemes.windowsDefault(),
            audioOutput = failingOutput,
            executor = DirectExecutor,
            throttleMillis = 0L,
        )

        // Should never throw on headless / broken audio hardware
        player(Win9xSoundEvent.DefaultBeep)
        player(Win9xSoundEvent.Critical)
    }

    @Test
    fun decodeWavBytesReturnsValidPcm() {
        val clip = Win9xSoundSchemes.windowsDefault().warning as Win9xSoundClip.Synthesized
        val rawPcm = synthesizePcm16(clip)
        val wav = encodePcm16ToWav(rawPcm, sampleRate = clip.sampleRate, channels = 1)

        val decoded = decodeWavBytesToPcm(wav)
        assertNotNull(decoded)
        assertEquals(rawPcm.size, decoded.pcmBytes.size)
        assertEquals(clip.sampleRate.toFloat(), decoded.sampleRate)
    }

    @Test
    fun menuBarAndMenuItemEmitMenuPopupAndMenuCommandSounds() = runComposeUiTest {
        val events = mutableListOf<Win9xSoundEvent>()
        var invoked = false

        setContent {
            CompositionLocalProvider(LocalWin9xSoundPlayer provides { events.add(it) }) {
                Win9xTheme {
                    val menuBarState = rememberMenuBarState()
                    MenuBar(state = menuBarState) {
                        menu(title = "File", mnemonic = 'F') { menuState ->
                            MenuItemLabel(
                                label = "Open",
                                selected = menuState.selectedItem == "open",
                                modifier = Modifier.menuItem("open"),
                                onClick = { invoked = true },
                            )
                        }
                    }
                }
            }
        }

        onNodeWithText("File").performClick()
        waitForIdle()
        assertTrue(events.contains(Win9xSoundEvent.MenuPopup), "Expected MenuPopup in $events")

        onNodeWithText("Open").performClick()
        waitForIdle()
        assertTrue(invoked)
        assertTrue(events.contains(Win9xSoundEvent.MenuCommand), "Expected MenuCommand in $events")
    }

    @Test
    fun desktopWindowAndMdiContainerEmitMaximizeMinimizeRestoreSounds() = runComposeUiTest {
        val events = mutableListOf<Win9xSoundEvent>()
        val windowState = DesktopWindowState(initialSize = DpSize(300.dp, 200.dp))
        val mdiState = MdiState(
            initialChildren = listOf(
                MdiChildWindowState(
                    id = 1,
                    title = "Doc 1",
                    initialSize = DpSize(200.dp, 120.dp),
                    initialPosition = DpOffset(8.dp, 8.dp),
                ),
            ),
        )
        var showDesktop by mutableStateOf(true)

        setContent {
            Win9xTheme(soundPlayer = { events.add(it) }) {
                if (showDesktop) {
                    Box(Modifier.size(400.dp, 300.dp)) {
                        DesktopWindow(
                            title = "Host",
                            state = windowState,
                            onCloseRequested = {},
                        ) {
                            Text("Body")
                        }
                    }
                } else {
                    Column(Modifier.size(400.dp, 300.dp)) {
                        MenuBar(mdiState = mdiState) {
                            menu("Window") {}
                        }
                        MdiContainer(
                            state = mdiState,
                            modifier = Modifier.fillMaxSize().testTag("mdi"),
                        ) {
                            Text(it.title)
                        }
                    }
                }
            }
        }

        // Maximize -> RestoreDown -> Minimize -> RestoreUp on DesktopWindow
        onNodeWithContentDescription("Maximize window").performClick()
        waitForIdle()
        assertTrue(events.contains(Win9xSoundEvent.Maximize), "Expected Maximize in $events")

        onNodeWithContentDescription("Restore window").performClick()
        waitForIdle()
        assertTrue(events.contains(Win9xSoundEvent.RestoreDown), "Expected RestoreDown in $events")

        onNodeWithContentDescription("Minimize window").performClick()
        waitForIdle()
        assertTrue(events.contains(Win9xSoundEvent.Minimize), "Expected Minimize in $events")

        windowState.isMinimized = false
        waitForIdle()
        assertTrue(events.contains(Win9xSoundEvent.RestoreUp), "Expected RestoreUp in $events")

        // Now verify MDI child transitions
        events.clear()
        showDesktop = false
        waitForIdle()

        onNodeWithContentDescription("Maximize window").performClick()
        waitForIdle()
        assertTrue(events.contains(Win9xSoundEvent.Maximize), "Expected MDI Maximize in $events")

        onNodeWithContentDescription("Restore document").performClick()
        waitForIdle()
        assertTrue(events.contains(Win9xSoundEvent.RestoreDown), "Expected MDI RestoreDown in $events")

        onNodeWithContentDescription("Minimize window").performClick()
        waitForIdle()
        assertTrue(events.contains(Win9xSoundEvent.Minimize), "Expected MDI Minimize in $events")

        onNodeWithContentDescription("Restore window").performClick()
        waitForIdle()
        assertTrue(events.contains(Win9xSoundEvent.RestoreUp), "Expected MDI RestoreUp in $events")
    }
}
