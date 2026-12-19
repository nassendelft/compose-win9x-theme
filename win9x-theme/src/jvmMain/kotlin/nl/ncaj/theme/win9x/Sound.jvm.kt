package nl.ncaj.theme.win9x

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.awt.GraphicsEnvironment
import java.awt.Toolkit
import java.io.ByteArrayInputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executor
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.DataLine
import javax.sound.sampled.SourceDataLine
import kotlin.time.TimeMark
import kotlin.time.TimeSource

internal const val DefaultJvmSoundThrottleMillis: Long = 45L

internal class DecodedPcmAudio(
    val pcmBytes: ByteArray,
    val sampleRate: Float,
    val sampleSizeInBits: Int,
    val channels: Int,
    val signed: Boolean,
    val bigEndian: Boolean,
) {
    fun toAudioFormat(): AudioFormat = AudioFormat(
        sampleRate,
        sampleSizeInBits,
        channels,
        signed,
        bigEndian,
    )
}

internal interface JvmAudioOutput {
    fun playPcm(audio: DecodedPcmAudio)
    fun playSystemBeep()
}

private val decodedClipCache = ConcurrentHashMap<Win9xSoundClip, DecodedPcmAudio>()

private val jvmSoundExecutor: Executor by lazy {
    val counter = AtomicInteger(1)
    ThreadPoolExecutor(
        0,
        3,
        10L,
        TimeUnit.SECONDS,
        LinkedBlockingQueue(4),
        { runnable ->
            Thread(runnable, "win9x-sound-${counter.getAndIncrement()}").apply {
                isDaemon = true
            }
        },
        ThreadPoolExecutor.DiscardPolicy(),
    )
}

internal fun shouldMuteDefaultJvmAudio(): Boolean {
    if (GraphicsEnvironment.isHeadless()) return true
    val muteInTests = System.getProperty("win9x.sound.muteInTests", "true")
    if (muteInTests.equals("true", ignoreCase = true) && System.getProperty("org.gradle.test.worker") != null) {
        return true
    }
    return false
}

private object DefaultJvmAudioOutput : JvmAudioOutput {
    override fun playPcm(audio: DecodedPcmAudio) {
        if (audio.pcmBytes.isEmpty() || shouldMuteDefaultJvmAudio()) return
        val played = runCatching {
            val format = audio.toAudioFormat()
            val info = DataLine.Info(SourceDataLine::class.java, format)
            if (!AudioSystem.isLineSupported(info)) return@runCatching false
            val line = AudioSystem.getLine(info) as SourceDataLine
            try {
                line.open(format)
                line.start()
                var offset = 0
                val total = audio.pcmBytes.size
                while (offset < total) {
                    val written = line.write(audio.pcmBytes, offset, total - offset)
                    if (written <= 0) break
                    offset += written
                }
                line.drain()
                true
            } finally {
                runCatching { line.stop() }
                runCatching { line.close() }
            }
        }.getOrDefault(false)

        if (!played) {
            playSystemBeep()
        }
    }

    override fun playSystemBeep() {
        if (shouldMuteDefaultJvmAudio()) return
        runCatching {
            Toolkit.getDefaultToolkit().beep()
        }
    }
}

internal fun decodeClipToPcm(clip: Win9xSoundClip): DecodedPcmAudio? = when (clip) {
    Win9xSoundClip.Silent, Win9xSoundClip.SystemBeep -> null
    is Win9xSoundClip.Synthesized -> decodedClipCache.computeIfAbsent(clip) {
        DecodedPcmAudio(
            pcmBytes = synthesizePcm16(clip),
            sampleRate = clip.sampleRate.toFloat(),
            sampleSizeInBits = 16,
            channels = 1,
            signed = true,
            bigEndian = false,
        )
    }

    is Win9xSoundClip.WavBytes -> decodedClipCache.computeIfAbsent(clip) {
        decodeWavBytesToPcm(clip.bytes) ?: DecodedPcmAudio(
            pcmBytes = ByteArray(0),
            sampleRate = DefaultSoundSampleRate.toFloat(),
            sampleSizeInBits = 16,
            channels = 1,
            signed = true,
            bigEndian = false,
        )
    }.takeIf { it.pcmBytes.isNotEmpty() }
}

internal fun decodeWavBytesToPcm(bytes: ByteArray): DecodedPcmAudio? = runCatching {
    AudioSystem.getAudioInputStream(ByteArrayInputStream(bytes)).use { rawStream ->
        val baseFormat = rawStream.format
        val targetFormat = if (
            baseFormat.encoding == AudioFormat.Encoding.PCM_SIGNED &&
            baseFormat.sampleSizeInBits == 16 &&
            !baseFormat.isBigEndian
        ) {
            baseFormat
        } else {
            AudioFormat(
                AudioFormat.Encoding.PCM_SIGNED,
                baseFormat.sampleRate,
                16,
                baseFormat.channels.coerceAtLeast(1),
                baseFormat.channels.coerceAtLeast(1) * 2,
                baseFormat.sampleRate,
                false,
            )
        }
        val pcmBytes = if (targetFormat == baseFormat) {
            rawStream.readAllBytes()
        } else {
            AudioSystem.getAudioInputStream(targetFormat, rawStream).use { converted ->
                converted.readAllBytes()
            }
        }
        DecodedPcmAudio(
            pcmBytes = pcmBytes,
            sampleRate = targetFormat.sampleRate,
            sampleSizeInBits = targetFormat.sampleSizeInBits,
            channels = targetFormat.channels,
            signed = targetFormat.encoding == AudioFormat.Encoding.PCM_SIGNED,
            bigEndian = targetFormat.isBigEndian,
        )
    }
}.getOrNull()

internal fun createJvmSoundPlayer(
    soundScheme: SoundScheme,
    audioOutput: JvmAudioOutput = DefaultJvmAudioOutput,
    executor: Executor = jvmSoundExecutor,
    throttleMillis: Long = DefaultJvmSoundThrottleMillis,
    timeSource: TimeSource = TimeSource.Monotonic,
): (Win9xSoundEvent) -> Unit {
    val lastPlayed = ConcurrentHashMap<Win9xSoundEvent, TimeMark>()
    return { event ->
        val clip = soundScheme.clipFor(event)
        if (clip != Win9xSoundClip.Silent) {
            val now = timeSource.markNow()
            var shouldPlay = true
            if (throttleMillis > 0L) {
                lastPlayed.compute(event) { _, previous ->
                    if (previous != null && previous.elapsedNow().inWholeMilliseconds < throttleMillis) {
                        shouldPlay = false
                        previous
                    } else {
                        now
                    }
                }
            }
            if (shouldPlay) {
                executor.execute {
                    runCatching {
                        when (clip) {
                            Win9xSoundClip.Silent -> Unit
                            Win9xSoundClip.SystemBeep -> audioOutput.playSystemBeep()
                            is Win9xSoundClip.Synthesized, is Win9xSoundClip.WavBytes -> {
                                decodeClipToPcm(clip)?.let(audioOutput::playPcm)
                            }
                        }
                    }
                }
            }
        }
    }
}

actual fun createPlatformSoundPlayer(soundScheme: SoundScheme): (Win9xSoundEvent) -> Unit =
    createJvmSoundPlayer(soundScheme = soundScheme)

@Composable
actual fun rememberPlatformSoundPlayer(soundScheme: SoundScheme): (Win9xSoundEvent) -> Unit =
    remember(soundScheme) { createJvmSoundPlayer(soundScheme = soundScheme) }
