package nl.ncaj.theme.win9x

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.referentialEqualityPolicy
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh

internal const val DefaultSoundSampleRate: Int = 22_050

/**
 * Classic Windows 9x system sound cues emitted by controls and windows via [LocalWin9xSoundPlayer].
 */
enum class Win9xSoundEvent {
    /** Generic system beep (e.g., invalid input, reaching a text box `maxLength`, or `MessageBoxIcon.None`). */
    DefaultBeep,

    /** Information / Asterisk message box (`MB_ICONINFORMATION`). */
    Information,

    /** Exclamation / Warning message box (`MB_ICONWARNING`). */
    Warning,

    /** Critical Stop / Error message box (`MB_ICONERROR`). */
    Critical,

    /** Blocked click outside an active modal dialog window. */
    ModalBlocked,

    /** Opening a popup menu, menu bar dropdown, context menu, or cascading submenu (`MenuPopup`). */
    MenuPopup,

    /** Invoking a menu command item (`MenuCommand`). */
    MenuCommand,

    /** Maximizing a window or MDI child (`Maximize`). */
    Maximize,

    /** Minimizing a window or MDI child (`Minimize`). */
    Minimize,

    /** Restoring a minimized window or MDI child (`RestoreUp`). */
    RestoreUp,

    /** Restoring a maximized window or MDI child (`RestoreDown`). */
    RestoreDown,
}

/**
 * Oscillator waveform used when synthesizing retro Windows 9x PCM clips in [Win9xSoundClip.Synthesized].
 */
enum class Win9xToneWaveform {
    Sine,
    Triangle,
    SoftSquare,
}

/**
 * A single musical or percussive voice inside a [Win9xSoundClip.Synthesized] sound clip.
 *
 * @property frequencyHz Starting fundamental frequency in Hz.
 * @property endFrequencyHz Ending fundamental frequency in Hz (linear glide over [durationMillis]).
 * @property startMillis Delay from the beginning of the clip in milliseconds.
 * @property durationMillis Total voice duration in milliseconds.
 * @property volume Relative voice amplitude (`0f..1f`).
 * @property attackMillis Linear fade-in time in milliseconds to avoid onset clicks.
 * @property decayMillis Exponential decay time constant in milliseconds.
 * @property waveform Base oscillator waveform.
 * @property harmonics Additional overtone partials as `(frequencyMultiplier, relativeAmplitude)` pairs.
 */
data class Win9xToneNote(
    val frequencyHz: Double,
    val durationMillis: Int,
    val startMillis: Int = 0,
    val endFrequencyHz: Double = frequencyHz,
    val volume: Float = 0.25f,
    val attackMillis: Int = 4,
    val decayMillis: Int = durationMillis,
    val waveform: Win9xToneWaveform = Win9xToneWaveform.Sine,
    val harmonics: List<Pair<Double, Float>> = emptyList(),
)

/**
 * Audio source mapped to a [Win9xSoundEvent] inside a [SoundScheme].
 */
sealed interface Win9xSoundClip {
    /** Produces no sound. */
    data object Silent : Win9xSoundClip

    /** Plays the host OS's generic alert beep (e.g., `Toolkit.getDefaultToolkit().beep()` on JVM). */
    data object SystemBeep : Win9xSoundClip

    /** Plays raw RIFF/WAVE audio bytes (for supplying authentic or custom `.wav` clips). */
    class WavBytes(val bytes: ByteArray) : Win9xSoundClip {
        override fun equals(other: Any?): Boolean =
            this === other || (other is WavBytes && bytes.contentEquals(other.bytes))

        override fun hashCode(): Int = bytes.contentHashCode()
    }

    /** Plays a polyphonic PCM sound synthesized from [notes]. */
    data class Synthesized(
        val notes: List<Win9xToneNote>,
        val sampleRate: Int = DefaultSoundSampleRate,
    ) : Win9xSoundClip
}

/**
 * Windows 95 / 98 sound scheme modeled on Control Panel -> Sounds
 * (`HKEY_CURRENT_USER\AppEvents\Schemes\Apps\.Default`).
 *
 * Provide a custom or built-in scheme via [Win9xTheme] (`soundScheme = ...`) and read it via
 * [Win9xTheme.soundScheme]. Built-in presets are available on [Win9xSoundSchemes].
 */
@Stable
class SoundScheme(
    defaultBeep: Win9xSoundClip = Win9xSoundClip.Silent,
    information: Win9xSoundClip = Win9xSoundClip.Silent,
    warning: Win9xSoundClip = Win9xSoundClip.Silent,
    critical: Win9xSoundClip = Win9xSoundClip.Silent,
    modalBlocked: Win9xSoundClip = Win9xSoundClip.Silent,
    menuPopup: Win9xSoundClip = Win9xSoundClip.Silent,
    menuCommand: Win9xSoundClip = Win9xSoundClip.Silent,
    maximize: Win9xSoundClip = Win9xSoundClip.Silent,
    minimize: Win9xSoundClip = Win9xSoundClip.Silent,
    restoreUp: Win9xSoundClip = Win9xSoundClip.Silent,
    restoreDown: Win9xSoundClip = Win9xSoundClip.Silent,
) {
    var defaultBeep by mutableStateOf(defaultBeep, referentialEqualityPolicy())
    var information by mutableStateOf(information, referentialEqualityPolicy())
    var warning by mutableStateOf(warning, referentialEqualityPolicy())
    var critical by mutableStateOf(critical, referentialEqualityPolicy())
    var modalBlocked by mutableStateOf(modalBlocked, referentialEqualityPolicy())
    var menuPopup by mutableStateOf(menuPopup, referentialEqualityPolicy())
    var menuCommand by mutableStateOf(menuCommand, referentialEqualityPolicy())
    var maximize by mutableStateOf(maximize, referentialEqualityPolicy())
    var minimize by mutableStateOf(minimize, referentialEqualityPolicy())
    var restoreUp by mutableStateOf(restoreUp, referentialEqualityPolicy())
    var restoreDown by mutableStateOf(restoreDown, referentialEqualityPolicy())

    fun clipFor(event: Win9xSoundEvent): Win9xSoundClip = when (event) {
        Win9xSoundEvent.DefaultBeep -> defaultBeep
        Win9xSoundEvent.Information -> information
        Win9xSoundEvent.Warning -> warning
        Win9xSoundEvent.Critical -> critical
        Win9xSoundEvent.ModalBlocked -> modalBlocked
        Win9xSoundEvent.MenuPopup -> menuPopup
        Win9xSoundEvent.MenuCommand -> menuCommand
        Win9xSoundEvent.Maximize -> maximize
        Win9xSoundEvent.Minimize -> minimize
        Win9xSoundEvent.RestoreUp -> restoreUp
        Win9xSoundEvent.RestoreDown -> restoreDown
    }

    fun copy(
        defaultBeep: Win9xSoundClip = this.defaultBeep,
        information: Win9xSoundClip = this.information,
        warning: Win9xSoundClip = this.warning,
        critical: Win9xSoundClip = this.critical,
        modalBlocked: Win9xSoundClip = this.modalBlocked,
        menuPopup: Win9xSoundClip = this.menuPopup,
        menuCommand: Win9xSoundClip = this.menuCommand,
        maximize: Win9xSoundClip = this.maximize,
        minimize: Win9xSoundClip = this.minimize,
        restoreUp: Win9xSoundClip = this.restoreUp,
        restoreDown: Win9xSoundClip = this.restoreDown,
    ): SoundScheme = SoundScheme(
        defaultBeep = defaultBeep,
        information = information,
        warning = warning,
        critical = critical,
        modalBlocked = modalBlocked,
        menuPopup = menuPopup,
        menuCommand = menuCommand,
        maximize = maximize,
        minimize = minimize,
        restoreUp = restoreUp,
        restoreDown = restoreDown,
    )
}

internal fun SoundScheme.updateSoundSchemeFrom(other: SoundScheme) {
    defaultBeep = other.defaultBeep
    information = other.information
    warning = other.warning
    critical = other.critical
    modalBlocked = other.modalBlocked
    menuPopup = other.menuPopup
    menuCommand = other.menuCommand
    maximize = other.maximize
    minimize = other.minimize
    restoreUp = other.restoreUp
    restoreDown = other.restoreDown
}

/**
 * Built-in Windows 95 / 98 sound schemes modeled after Control Panel -> Sounds.
 */
object Win9xSoundSchemes {
    private val bellHarmonics = listOf(2.0 to 0.35f, 3.0 to 0.14f, 4.02 to 0.06f)
    private val electricPianoHarmonics = listOf(2.0 to 0.42f, 3.0 to 0.18f, 5.0 to 0.05f)
    private val brassChordHarmonics = listOf(2.0 to 0.50f, 3.0 to 0.28f, 4.0 to 0.14f)

    // Classic bright Windows "Ding" chime (~A5 bell with gentle shimmer)
    private val dingClip = Win9xSoundClip.Synthesized(
        notes = listOf(
            Win9xToneNote(
                frequencyHz = 880.0,
                durationMillis = 280,
                volume = 0.28f,
                attackMillis = 3,
                decayMillis = 95,
                waveform = Win9xToneWaveform.Sine,
                harmonics = bellHarmonics,
            ),
            Win9xToneNote(
                frequencyHz = 1318.51, // E6 soft overtone ring
                durationMillis = 240,
                startMillis = 4,
                volume = 0.11f,
                attackMillis = 3,
                decayMillis = 80,
                waveform = Win9xToneWaveform.Sine,
            ),
        ),
    )

    // Slightly tighter ding for rapid modal-blocked clicks
    private val modalBlockedClip = Win9xSoundClip.Synthesized(
        notes = listOf(
            Win9xToneNote(
                frequencyHz = 880.0,
                durationMillis = 190,
                volume = 0.26f,
                attackMillis = 3,
                decayMillis = 65,
                waveform = Win9xToneWaveform.Sine,
                harmonics = bellHarmonics,
            ),
        ),
    )

    // Information / Asterisk: warm ascending C-major chime
    private val informationClip = Win9xSoundClip.Synthesized(
        notes = listOf(
            Win9xToneNote(
                frequencyHz = 523.25, // C5
                durationMillis = 130,
                startMillis = 0,
                volume = 0.20f,
                attackMillis = 4,
                decayMillis = 70,
                waveform = Win9xToneWaveform.Sine,
                harmonics = electricPianoHarmonics,
            ),
            Win9xToneNote(
                frequencyHz = 659.25, // E5
                durationMillis = 260,
                startMillis = 70,
                volume = 0.21f,
                attackMillis = 4,
                decayMillis = 120,
                waveform = Win9xToneWaveform.Sine,
                harmonics = electricPianoHarmonics,
            ),
            Win9xToneNote(
                frequencyHz = 783.99, // G5
                durationMillis = 280,
                startMillis = 85,
                volume = 0.18f,
                attackMillis = 5,
                decayMillis = 130,
                waveform = Win9xToneWaveform.Sine,
                harmonics = bellHarmonics,
            ),
        ),
    )

    // Warning / Exclamation: crisp attention two-chord chime (Fmaj -> G/C alert)
    private val warningClip = Win9xSoundClip.Synthesized(
        notes = listOf(
            Win9xToneNote(
                frequencyHz = 349.23, // F4
                durationMillis = 300,
                startMillis = 0,
                volume = 0.19f,
                attackMillis = 4,
                decayMillis = 135,
                waveform = Win9xToneWaveform.Triangle,
                harmonics = electricPianoHarmonics,
            ),
            Win9xToneNote(
                frequencyHz = 440.0, // A4
                durationMillis = 300,
                startMillis = 0,
                volume = 0.19f,
                attackMillis = 4,
                decayMillis = 135,
                waveform = Win9xToneWaveform.Sine,
                harmonics = electricPianoHarmonics,
            ),
            Win9xToneNote(
                frequencyHz = 523.25, // C5
                durationMillis = 320,
                startMillis = 0,
                volume = 0.20f,
                attackMillis = 4,
                decayMillis = 140,
                waveform = Win9xToneWaveform.Sine,
                harmonics = bellHarmonics,
            ),
            Win9xToneNote(
                frequencyHz = 659.25, // E5
                durationMillis = 260,
                startMillis = 90,
                volume = 0.16f,
                attackMillis = 4,
                decayMillis = 115,
                waveform = Win9xToneWaveform.Sine,
                harmonics = bellHarmonics,
            ),
        ),
    )

    // Critical Stop: low resonant retro error chord (classic Win95/98 CHORD feel)
    private val criticalClip = Win9xSoundClip.Synthesized(
        notes = listOf(
            Win9xToneNote(
                frequencyHz = 146.83, // D3
                durationMillis = 360,
                startMillis = 0,
                volume = 0.24f,
                attackMillis = 5,
                decayMillis = 175,
                waveform = Win9xToneWaveform.Triangle,
                harmonics = brassChordHarmonics,
            ),
            Win9xToneNote(
                frequencyHz = 185.00, // F#3
                durationMillis = 360,
                startMillis = 0,
                volume = 0.18f,
                attackMillis = 5,
                decayMillis = 165,
                waveform = Win9xToneWaveform.Triangle,
                harmonics = electricPianoHarmonics,
            ),
            Win9xToneNote(
                frequencyHz = 220.00, // A3
                durationMillis = 360,
                startMillis = 0,
                volume = 0.18f,
                attackMillis = 5,
                decayMillis = 165,
                waveform = Win9xToneWaveform.Sine,
                harmonics = electricPianoHarmonics,
            ),
            Win9xToneNote(
                frequencyHz = 261.63, // C4 (dominant 7th tension)
                durationMillis = 340,
                startMillis = 0,
                volume = 0.16f,
                attackMillis = 5,
                decayMillis = 155,
                waveform = Win9xToneWaveform.Sine,
                harmonics = electricPianoHarmonics,
            ),
        ),
    )

    // Subtle soft menu popup tick/pop
    private val menuPopupClip = Win9xSoundClip.Synthesized(
        notes = listOf(
            Win9xToneNote(
                frequencyHz = 540.0,
                endFrequencyHz = 760.0,
                durationMillis = 28,
                volume = 0.11f,
                attackMillis = 2,
                decayMillis = 14,
                waveform = Win9xToneWaveform.Sine,
            ),
        ),
    )

    // Crisp subtle menu command click
    private val menuCommandClip = Win9xSoundClip.Synthesized(
        notes = listOf(
            Win9xToneNote(
                frequencyHz = 1120.0,
                endFrequencyHz = 820.0,
                durationMillis = 22,
                volume = 0.12f,
                attackMillis = 1,
                decayMillis = 10,
                waveform = Win9xToneWaveform.Triangle,
            ),
        ),
    )

    // Window maximize: quick upward 3-step chime
    private val maximizeClip = Win9xSoundClip.Synthesized(
        notes = listOf(
            Win9xToneNote(frequencyHz = 440.0, durationMillis = 65, startMillis = 0, volume = 0.13f, attackMillis = 2, decayMillis = 40),
            Win9xToneNote(frequencyHz = 554.37, durationMillis = 65, startMillis = 42, volume = 0.14f, attackMillis = 2, decayMillis = 40),
            Win9xToneNote(frequencyHz = 659.25, durationMillis = 105, startMillis = 84, volume = 0.15f, attackMillis = 2, decayMillis = 60, harmonics = bellHarmonics),
        ),
    )

    // Window minimize: quick downward 3-step chime
    private val minimizeClip = Win9xSoundClip.Synthesized(
        notes = listOf(
            Win9xToneNote(frequencyHz = 659.25, durationMillis = 65, startMillis = 0, volume = 0.13f, attackMillis = 2, decayMillis = 40),
            Win9xToneNote(frequencyHz = 554.37, durationMillis = 65, startMillis = 42, volume = 0.13f, attackMillis = 2, decayMillis = 40),
            Win9xToneNote(frequencyHz = 440.0, durationMillis = 105, startMillis = 84, volume = 0.14f, attackMillis = 2, decayMillis = 60),
        ),
    )

    // Restore from minimized: quick upward 2-step chime
    private val restoreUpClip = Win9xSoundClip.Synthesized(
        notes = listOf(
            Win9xToneNote(frequencyHz = 493.88, durationMillis = 65, startMillis = 0, volume = 0.13f, attackMillis = 2, decayMillis = 40),
            Win9xToneNote(frequencyHz = 659.25, durationMillis = 95, startMillis = 48, volume = 0.14f, attackMillis = 2, decayMillis = 55),
        ),
    )

    // Restore from maximized: quick downward 2-step chime
    private val restoreDownClip = Win9xSoundClip.Synthesized(
        notes = listOf(
            Win9xToneNote(frequencyHz = 659.25, durationMillis = 65, startMillis = 0, volume = 0.13f, attackMillis = 2, decayMillis = 40),
            Win9xToneNote(frequencyHz = 493.88, durationMillis = 95, startMillis = 48, volume = 0.14f, attackMillis = 2, decayMillis = 55),
        ),
    )

    /**
     * Classic Windows 95 / 98 "Windows Default" sound scheme: plays alert and beep cues while
     * leaving menu and window state transitions silent.
     */
    fun windowsDefault(): SoundScheme = SoundScheme(
        defaultBeep = dingClip,
        information = informationClip,
        warning = warningClip,
        critical = criticalClip,
        modalBlocked = modalBlockedClip,
    )

    /**
     * Full Windows 98 sound scheme with audio cues enabled for every alert, menu, and window
     * transition event.
     */
    fun windows98Full(): SoundScheme = SoundScheme(
        defaultBeep = dingClip,
        information = informationClip,
        warning = warningClip,
        critical = criticalClip,
        modalBlocked = modalBlockedClip,
        menuPopup = menuPopupClip,
        menuCommand = menuCommandClip,
        maximize = maximizeClip,
        minimize = minimizeClip,
        restoreUp = restoreUpClip,
        restoreDown = restoreDownClip,
    )

    /**
     * Classic minimal scheme using the host operating system's alert beep for alert events.
     */
    fun systemBeep(): SoundScheme = SoundScheme(
        defaultBeep = Win9xSoundClip.SystemBeep,
        information = Win9xSoundClip.SystemBeep,
        warning = Win9xSoundClip.SystemBeep,
        critical = Win9xSoundClip.SystemBeep,
        modalBlocked = Win9xSoundClip.SystemBeep,
    )

    /**
     * Windows "No Sounds" scheme — silences every event.
     */
    fun none(): SoundScheme = SoundScheme()
}

internal val DefaultNoOpSoundPlayer: (Win9xSoundEvent) -> Unit = {}

/**
 * Callback for Windows 9x system sound cues.
 *
 * Inside [Win9xTheme], this defaults to the platform sound player backed by [Win9xTheme.soundScheme]
 * unless an outer `CompositionLocalProvider(LocalWin9xSoundPlayer provides ...)` or explicit
 * `soundPlayer` parameter overrides it.
 */
val LocalWin9xSoundPlayer = staticCompositionLocalOf<(Win9xSoundEvent) -> Unit> { DefaultNoOpSoundPlayer }

internal val LocalSoundScheme = staticCompositionLocalOf { Win9xSoundSchemes.none() }

/**
 * Creates a platform sound player callback that plays clips from [soundScheme].
 *
 * - On JVM, plays synthesized PCM / WAV clips asynchronously via `javax.sound.sampled` and
 *   [Win9xSoundClip.SystemBeep] via `Toolkit.getDefaultToolkit().beep()`.
 * - On Android, plays synthesized PCM / WAV clips asynchronously via `AudioTrack` and
 *   [Win9xSoundClip.SystemBeep] via `ToneGenerator`.
 * - On WasmJS, decodes and caches synthesized / WAV clips via the browser Web Audio API
 *   (`AudioContext`) and plays [Win9xSoundClip.SystemBeep] with an oscillator tone.
 */
expect fun createPlatformSoundPlayer(soundScheme: SoundScheme): (Win9xSoundEvent) -> Unit

/**
 * Remembers a platform sound player bound to [soundScheme] across recompositions.
 */
@Composable
expect fun rememberPlatformSoundPlayer(soundScheme: SoundScheme): (Win9xSoundEvent) -> Unit

/**
 * Synthesizes a [Win9xSoundClip.Synthesized] clip into 16-bit signed little-endian mono PCM bytes.
 */
fun synthesizePcm16(clip: Win9xSoundClip.Synthesized): ByteArray {
    if (clip.notes.isEmpty() || clip.sampleRate <= 0) return ByteArray(0)
    val totalMillis = clip.notes.maxOf { (it.startMillis.coerceAtLeast(0) + it.durationMillis.coerceAtLeast(0)) }
    if (totalMillis <= 0) return ByteArray(0)

    val sampleRate = clip.sampleRate
    val totalSamples = ((totalMillis.toLong() * sampleRate) / 1000L).toInt().coerceAtLeast(1)
    val mixBuffer = DoubleArray(totalSamples)

    for (note in clip.notes) {
        if (note.durationMillis <= 0 || note.volume <= 0f || note.frequencyHz <= 0.0) continue
        val startSample = ((note.startMillis.coerceAtLeast(0).toLong() * sampleRate) / 1000L).toInt()
        val noteSamples = ((note.durationMillis.toLong() * sampleRate) / 1000L).toInt().coerceAtLeast(1)
        val endSample = (startSample + noteSamples).coerceAtMost(totalSamples)
        val attackSamples = ((note.attackMillis.coerceAtLeast(0).toLong() * sampleRate) / 1000L).toInt()
        val releaseSamples = ((6L * sampleRate) / 1000L).toInt().coerceIn(1, noteSamples)
        val decaySeconds = (note.decayMillis.coerceAtLeast(1) / 1000.0)
        val invSampleRate = 1.0 / sampleRate
        val twoPi = 2.0 * PI

        var phase = 0.0
        for (i in startSample until endSample) {
            val localIndex = i - startSample
            val progress = localIndex.toDouble() / noteSamples.toDouble()
            val freq = note.frequencyHz + (note.endFrequencyHz - note.frequencyHz) * progress
            phase += twoPi * freq * invSampleRate

            val tSeconds = localIndex * invSampleRate
            val attackGain = if (attackSamples > 0 && localIndex < attackSamples) {
                localIndex.toDouble() / attackSamples.toDouble()
            } else {
                1.0
            }
            val remaining = endSample - 1 - i
            val releaseGain = if (remaining < releaseSamples) {
                remaining.toDouble() / releaseSamples.toDouble()
            } else {
                1.0
            }
            val decayGain = exp(-tSeconds / decaySeconds)
            val envelope = attackGain * releaseGain * decayGain

            var sample = sampleWaveform(note.waveform, phase)
            var harmonicWeightSum = 1.0
            for ((multiplier, amp) in note.harmonics) {
                if (amp != 0f && multiplier > 0.0) {
                    sample += sin(phase * multiplier) * amp
                    harmonicWeightSum += abs(amp.toDouble())
                }
            }
            mixBuffer[i] += (sample / harmonicWeightSum) * note.volume * envelope
        }
    }

    val pcmBytes = ByteArray(totalSamples * 2)
    for (i in 0 until totalSamples) {
        // Soft saturation prevents harsh digital clipping on multi-voice chords
        val limited = tanh(mixBuffer[i] * 1.15) / tanh(1.15)
        val quantized = (limited * Short.MAX_VALUE).roundToInt()
            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
        pcmBytes[i * 2] = (quantized and 0xFF).toByte()
        pcmBytes[i * 2 + 1] = ((quantized shr 8) and 0xFF).toByte()
    }
    return pcmBytes
}

/**
 * Wraps raw 16-bit signed little-endian PCM bytes in a standard 44-byte RIFF/WAVE header.
 */
fun encodePcm16ToWav(
    pcmBytes: ByteArray,
    sampleRate: Int = DefaultSoundSampleRate,
    channels: Int = 1,
): ByteArray {
    val safeChannels = channels.coerceAtLeast(1)
    val bitsPerSample = 16
    val byteRate = sampleRate * safeChannels * (bitsPerSample / 8)
    val blockAlign = safeChannels * (bitsPerSample / 8)
    val dataSize = pcmBytes.size
    val riffChunkSize = 36 + dataSize

    val out = ByteArray(44 + dataSize)
    // "RIFF"
    out[0] = 'R'.code.toByte()
    out[1] = 'I'.code.toByte()
    out[2] = 'F'.code.toByte()
    out[3] = 'F'.code.toByte()
    writeIntLE(out, 4, riffChunkSize)
    // "WAVE"
    out[8] = 'W'.code.toByte()
    out[9] = 'A'.code.toByte()
    out[10] = 'V'.code.toByte()
    out[11] = 'E'.code.toByte()
    // "fmt "
    out[12] = 'f'.code.toByte()
    out[13] = 'm'.code.toByte()
    out[14] = 't'.code.toByte()
    out[15] = ' '.code.toByte()
    writeIntLE(out, 16, 16) // PCM fmt chunk size
    writeShortLE(out, 20, 1) // AudioFormat = 1 (PCM)
    writeShortLE(out, 22, safeChannels)
    writeIntLE(out, 24, sampleRate)
    writeIntLE(out, 28, byteRate)
    writeShortLE(out, 32, blockAlign)
    writeShortLE(out, 34, bitsPerSample)
    // "data"
    out[36] = 'd'.code.toByte()
    out[37] = 'a'.code.toByte()
    out[38] = 't'.code.toByte()
    out[39] = 'a'.code.toByte()
    writeIntLE(out, 40, dataSize)
    pcmBytes.copyInto(out, destinationOffset = 44)
    return out
}

private fun sampleWaveform(waveform: Win9xToneWaveform, phase: Double): Double = when (waveform) {
    Win9xToneWaveform.Sine -> sin(phase)
    Win9xToneWaveform.Triangle -> {
        val cycles = phase / (2.0 * PI)
        val frac = cycles - kotlin.math.floor(cycles)
        when {
            frac < 0.25 -> frac * 4.0
            frac < 0.75 -> 2.0 - frac * 4.0
            else -> frac * 4.0 - 4.0
        }
    }

    Win9xToneWaveform.SoftSquare -> tanh(sin(phase) * 2.5) / tanh(2.5)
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
