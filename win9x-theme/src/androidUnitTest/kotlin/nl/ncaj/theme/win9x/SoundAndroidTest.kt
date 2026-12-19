package nl.ncaj.theme.win9x

import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TestTimeSource

private class RecordingAndroidAudioOutput(
    private val throwOnPlay: Boolean = false,
) : AndroidAudioOutput {
    val playedPcm = mutableListOf<AndroidPcmAudio>()
    var beepCount: Int = 0

    override fun playPcm(audio: AndroidPcmAudio) {
        if (throwOnPlay) error("Simulated AudioTrack error")
        playedPcm.add(audio)
    }

    override fun playSystemBeep() {
        if (throwOnPlay) error("Simulated ToneGenerator error")
        beepCount++
    }
}

private val DirectExecutor = Executor { runnable -> runnable.run() }

class SoundAndroidTest {

    @Test
    fun parseWavToAndroidPcm16ParsesValid16BitWavAndRejectsInvalidData() {
        val clip = Win9xSoundSchemes.windowsDefault().information as Win9xSoundClip.Synthesized
        val rawPcm = synthesizePcm16(clip)
        val wav = encodePcm16ToWav(rawPcm, sampleRate = clip.sampleRate, channels = 1)

        val parsed = parseWavToAndroidPcm16(wav)
        assertNotNull(parsed)
        assertEquals(clip.sampleRate, parsed.sampleRate)
        assertEquals(1, parsed.channels)
        assertTrue(rawPcm.contentEquals(parsed.pcmBytes))

        assertNull(parseWavToAndroidPcm16(ByteArray(10)))
        assertNull(parseWavToAndroidPcm16("NOT_A_WAV_FILE_HEADER_AT_ALL_1234567890123456".encodeToByteArray()))
    }

    @Test
    fun parseWavToAndroidPcm16Converts8BitUnsignedPcmTo16BitSigned() {
        // Minimal 8-bit unsigned mono WAV with 2 samples: 0 (-> -32768) and 255 (-> +32512)
        val wav = ByteArray(46)
        "RIFF".encodeToByteArray().copyInto(wav, 0)
        writeIntLE(wav, 4, 38)
        "WAVE".encodeToByteArray().copyInto(wav, 8)
        "fmt ".encodeToByteArray().copyInto(wav, 12)
        writeIntLE(wav, 16, 16)
        writeShortLE(wav, 20, 1) // PCM
        writeShortLE(wav, 22, 1) // Mono
        writeIntLE(wav, 24, 11_025)
        writeIntLE(wav, 28, 11_025)
        writeShortLE(wav, 32, 1)
        writeShortLE(wav, 34, 8) // 8-bit
        "data".encodeToByteArray().copyInto(wav, 36)
        writeIntLE(wav, 40, 2)
        wav[44] = 0
        wav[45] = 255.toByte()

        val parsed = parseWavToAndroidPcm16(wav)
        assertNotNull(parsed)
        assertEquals(11_025, parsed.sampleRate)
        assertEquals(1, parsed.channels)
        assertEquals(4, parsed.pcmBytes.size)
        val s0 = (parsed.pcmBytes[0].toInt() and 0xFF) or (parsed.pcmBytes[1].toInt() shl 8)
        val s1 = (parsed.pcmBytes[2].toInt() and 0xFF) or (parsed.pcmBytes[3].toInt() shl 8)
        assertEquals(-32768, s0)
        assertEquals(32512, s1)
    }

    @Test
    fun androidSoundPlayerPlaysSynthesizedWavBytesSystemBeepThrottlesAndSwallowsErrors() {
        val output = RecordingAndroidAudioOutput()
        val timeSource = TestTimeSource()
        val scheme = Win9xSoundSchemes.windowsDefault()
        val player = createAndroidSoundPlayer(
            soundScheme = scheme,
            audioOutput = output,
            executor = DirectExecutor,
            throttleMillis = 50L,
            timeSource = timeSource,
        )

        player(Win9xSoundEvent.DefaultBeep)
        assertEquals(1, output.playedPcm.size)

        // Rapid duplicate is throttled
        timeSource += 10.milliseconds
        player(Win9xSoundEvent.DefaultBeep)
        assertEquals(1, output.playedPcm.size)

        // Silent event does nothing
        player(Win9xSoundEvent.MenuPopup)
        assertEquals(1, output.playedPcm.size)

        // Live scheme switch to SystemBeep
        scheme.updateSoundSchemeFrom(Win9xSoundSchemes.systemBeep())
        timeSource += 50.milliseconds
        player(Win9xSoundEvent.DefaultBeep)
        assertEquals(1, output.beepCount)

        // Custom WavBytes clip
        val synth = Win9xSoundSchemes.windowsDefault().warning as Win9xSoundClip.Synthesized
        val wav = encodePcm16ToWav(synthesizePcm16(synth), sampleRate = synth.sampleRate)
        scheme.warning = Win9xSoundClip.WavBytes(wav)
        player(Win9xSoundEvent.Warning)
        assertEquals(2, output.playedPcm.size)
        assertEquals(synth.sampleRate, output.playedPcm.last().sampleRate)

        // Backend failures are swallowed safely
        val failingPlayer = createAndroidSoundPlayer(
            soundScheme = Win9xSoundSchemes.windowsDefault(),
            audioOutput = RecordingAndroidAudioOutput(throwOnPlay = true),
            executor = DirectExecutor,
            throttleMillis = 0L,
        )
        failingPlayer(Win9xSoundEvent.Critical)
    }
}

private fun writeIntLE(dest: ByteArray, offset: Int, value: Int) {
    dest[offset] = (value and 0xFF).toByte()
    dest[offset + 1] = ((value ushr 8) and 0xFF).toByte()
    dest[offset + 2] = ((value ushr 16) and 0xFF).toByte()
    dest[offset + 3] = ((value ushr 24) and 0xFF).toByte()
}

private fun writeShortLE(dest: ByteArray, offset: Int, value: Int) {
    dest[offset] = (value and 0xFF).toByte()
    dest[offset + 1] = ((value ushr 8) and 0xFF).toByte()
}
