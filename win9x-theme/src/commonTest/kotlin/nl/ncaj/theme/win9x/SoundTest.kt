package nl.ncaj.theme.win9x

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class SoundTest {
    @Test
    fun windowsDefaultSchemeMapsAlertsOnlyAndSilencesMenuAndWindowTransitions() {
        val scheme = Win9xSoundSchemes.windowsDefault()

        assertIs<Win9xSoundClip.Synthesized>(scheme.clipFor(Win9xSoundEvent.DefaultBeep))
        assertIs<Win9xSoundClip.Synthesized>(scheme.clipFor(Win9xSoundEvent.Information))
        assertIs<Win9xSoundClip.Synthesized>(scheme.clipFor(Win9xSoundEvent.Warning))
        assertIs<Win9xSoundClip.Synthesized>(scheme.clipFor(Win9xSoundEvent.Critical))
        assertIs<Win9xSoundClip.Synthesized>(scheme.clipFor(Win9xSoundEvent.ModalBlocked))

        assertEquals(Win9xSoundClip.Silent, scheme.clipFor(Win9xSoundEvent.MenuPopup))
        assertEquals(Win9xSoundClip.Silent, scheme.clipFor(Win9xSoundEvent.MenuCommand))
        assertEquals(Win9xSoundClip.Silent, scheme.clipFor(Win9xSoundEvent.Maximize))
        assertEquals(Win9xSoundClip.Silent, scheme.clipFor(Win9xSoundEvent.Minimize))
        assertEquals(Win9xSoundClip.Silent, scheme.clipFor(Win9xSoundEvent.RestoreUp))
        assertEquals(Win9xSoundClip.Silent, scheme.clipFor(Win9xSoundEvent.RestoreDown))
    }

    @Test
    fun windows98FullSchemeMapsEveryEventToNonSilentClip() {
        val scheme = Win9xSoundSchemes.windows98Full()
        for (event in Win9xSoundEvent.entries) {
            assertNotEquals(
                Win9xSoundClip.Silent,
                scheme.clipFor(event),
                "Expected non-silent clip for $event in windows98Full()",
            )
        }
    }

    @Test
    fun noneAndSystemBeepSchemesMatchExpectations() {
        val none = Win9xSoundSchemes.none()
        for (event in Win9xSoundEvent.entries) {
            assertEquals(Win9xSoundClip.Silent, none.clipFor(event))
        }

        val beep = Win9xSoundSchemes.systemBeep()
        assertEquals(Win9xSoundClip.SystemBeep, beep.clipFor(Win9xSoundEvent.DefaultBeep))
        assertEquals(Win9xSoundClip.SystemBeep, beep.clipFor(Win9xSoundEvent.Critical))
        assertEquals(Win9xSoundClip.Silent, beep.clipFor(Win9xSoundEvent.MenuPopup))
    }

    @Test
    fun synthesizePcm16ProducesExpectedLengthAndNonZeroSignal() {
        val clip = Win9xSoundClip.Synthesized(
            notes = listOf(
                Win9xToneNote(
                    frequencyHz = 440.0,
                    durationMillis = 100,
                    volume = 0.5f,
                    waveform = Win9xToneWaveform.Triangle,
                    harmonics = listOf(2.0 to 0.3f),
                ),
            ),
            sampleRate = 22_050,
        )

        val pcm = synthesizePcm16(clip)
        // 100ms at 22,050 Hz = 2,205 samples * 2 bytes/sample = 4,410 bytes
        assertEquals(4_410, pcm.size)

        var maxAbsSample = 0
        for (i in 0 until pcm.size step 2) {
            val lo = pcm[i].toInt() and 0xFF
            val hi = pcm[i + 1].toInt()
            val sample = (hi shl 8) or lo
            val absVal = if (sample < 0) -sample else sample
            if (absVal > maxAbsSample) maxAbsSample = absVal
        }
        assertTrue(maxAbsSample > 1_000, "Expected audible PCM amplitude, got peak $maxAbsSample")
    }

    @Test
    fun encodePcm16ToWavWritesValidRiffWaveHeader() {
        val clip = Win9xSoundSchemes.windowsDefault().defaultBeep as Win9xSoundClip.Synthesized
        val pcm = synthesizePcm16(clip)
        val wav = encodePcm16ToWav(pcm, sampleRate = clip.sampleRate, channels = 1)

        assertEquals(44 + pcm.size, wav.size)
        assertEquals("RIFF", wav.decodeToString(0, 4))
        assertEquals("WAVE", wav.decodeToString(8, 12))
        assertEquals("fmt ", wav.decodeToString(12, 16))
        assertEquals("data", wav.decodeToString(36, 40))
    }

    @Test
    fun soundSchemeCopyAndUpdatePropagateAllSlots() {
        val target = Win9xSoundSchemes.none()
        val source = Win9xSoundSchemes.windows98Full()
        target.updateSoundSchemeFrom(source)

        for (event in Win9xSoundEvent.entries) {
            assertEquals(source.clipFor(event), target.clipFor(event))
        }

        val copy = target.copy(defaultBeep = Win9xSoundClip.SystemBeep)
        assertEquals(Win9xSoundClip.SystemBeep, copy.defaultBeep)
        assertNotEquals(Win9xSoundClip.SystemBeep, target.defaultBeep)
    }

    @Test
    fun wavBytesUsesContentEquality() {
        val a = Win9xSoundClip.WavBytes(byteArrayOf(1, 2, 3, 4))
        val b = Win9xSoundClip.WavBytes(byteArrayOf(1, 2, 3, 4))
        val c = Win9xSoundClip.WavBytes(byteArrayOf(1, 2, 3, 5))

        assertEquals(a, b)
        assertEquals(a.hashCode(), b.hashCode())
        assertNotEquals(a, c)
    }
}
