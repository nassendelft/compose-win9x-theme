package nl.ncaj.theme.win9x

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.ToneGenerator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executor
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.time.TimeMark
import kotlin.time.TimeSource

internal const val DefaultAndroidSoundThrottleMillis: Long = 45L

internal class AndroidPcmAudio(
    val pcmBytes: ByteArray,
    val sampleRate: Int,
    val channels: Int,
)

internal interface AndroidAudioOutput {
    fun playPcm(audio: AndroidPcmAudio)
    fun playSystemBeep()
}

private val decodedClipCache = ConcurrentHashMap<Win9xSoundClip, AndroidPcmAudio>()

private val androidSoundExecutor: Executor by lazy {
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

private object DefaultAndroidAudioOutput : AndroidAudioOutput {
    override fun playPcm(audio: AndroidPcmAudio) {
        if (audio.pcmBytes.isEmpty() || audio.sampleRate <= 0) return
        val channels = audio.channels.coerceIn(1, 2)
        val frameSize = channels * 2
        val totalFrames = audio.pcmBytes.size / frameSize
        if (totalFrames <= 0) return

        val played = runCatching {
            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val channelMask = if (channels == 2) {
                AudioFormat.CHANNEL_OUT_STEREO
            } else {
                AudioFormat.CHANNEL_OUT_MONO
            }
            val format = AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(audio.sampleRate)
                .setChannelMask(channelMask)
                .build()

            val track = AudioTrack.Builder()
                .setAudioAttributes(attributes)
                .setAudioFormat(format)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(audio.pcmBytes.size)
                .build()
            try {
                if (track.state != AudioTrack.STATE_INITIALIZED) return@runCatching false
                val written = track.write(audio.pcmBytes, 0, audio.pcmBytes.size)
                if (written <= 0) return@runCatching false
                track.play()

                val expectedDurationMillis = ((totalFrames.toLong() * 1000L) / audio.sampleRate)
                    .coerceAtLeast(10L)
                val deadlineNanos = System.nanoTime() + ((expectedDurationMillis + 150L) * 1_000_000L)
                while (System.nanoTime() < deadlineNanos) {
                    if (track.playbackHeadPosition >= totalFrames) break
                    Thread.sleep(15L)
                }
                true
            } finally {
                runCatching { track.stop() }
                runCatching { track.release() }
            }
        }.getOrDefault(false)

        if (!played) {
            playSystemBeep()
        }
    }

    override fun playSystemBeep() {
        runCatching {
            val generator = ToneGenerator(AudioManager.STREAM_SYSTEM, 70)
            try {
                generator.startTone(ToneGenerator.TONE_PROP_BEEP, 130)
                Thread.sleep(160L)
            } finally {
                runCatching { generator.release() }
            }
        }
    }
}

internal fun parseWavToAndroidPcm16(bytes: ByteArray): AndroidPcmAudio? {
    if (bytes.size < 44) return null
    if (bytes[0] != 'R'.code.toByte() ||
        bytes[1] != 'I'.code.toByte() ||
        bytes[2] != 'F'.code.toByte() ||
        bytes[3] != 'F'.code.toByte()
    ) {
        return null
    }
    if (bytes[8] != 'W'.code.toByte() ||
        bytes[9] != 'A'.code.toByte() ||
        bytes[10] != 'V'.code.toByte() ||
        bytes[11] != 'E'.code.toByte()
    ) {
        return null
    }

    var audioFormat = -1
    var channels = -1
    var sampleRate = -1
    var bitsPerSample = -1
    var dataStart = -1
    var dataSize = 0

    var offset = 12
    while (offset + 8 <= bytes.size) {
        val chunkId = bytes.decodeToString(offset, offset + 4)
        val chunkSize = readIntLE(bytes, offset + 4)
        val chunkDataStart = offset + 8
        if (chunkSize < 0 || chunkDataStart + chunkSize > bytes.size) break

        when (chunkId) {
            "fmt " -> {
                if (chunkSize >= 16) {
                    audioFormat = readShortLE(bytes, chunkDataStart)
                    channels = readShortLE(bytes, chunkDataStart + 2)
                    sampleRate = readIntLE(bytes, chunkDataStart + 4)
                    bitsPerSample = readShortLE(bytes, chunkDataStart + 14)
                }
            }

            "data" -> {
                dataStart = chunkDataStart
                dataSize = chunkSize
                break
            }
        }
        // Chunks are word-aligned (even byte boundaries)
        offset = chunkDataStart + chunkSize + (chunkSize and 1)
    }

    if (audioFormat != 1 || channels !in 1..2 || sampleRate <= 0 || dataStart < 0 || dataSize <= 0) {
        return null
    }

    val pcm16 = when (bitsPerSample) {
        16 -> bytes.copyOfRange(dataStart, dataStart + (dataSize and 1.inv()))
        8 -> {
            val out = ByteArray(dataSize * 2)
            for (i in 0 until dataSize) {
                val unsigned = bytes[dataStart + i].toInt() and 0xFF
                val signed16 = (unsigned - 128) shl 8
                out[i * 2] = (signed16 and 0xFF).toByte()
                out[i * 2 + 1] = ((signed16 shr 8) and 0xFF).toByte()
            }
            out
        }

        else -> return null
    }
    if (pcm16.isEmpty()) return null
    return AndroidPcmAudio(pcmBytes = pcm16, sampleRate = sampleRate, channels = channels)
}

private fun decodeAndroidClip(clip: Win9xSoundClip): AndroidPcmAudio? = when (clip) {
    Win9xSoundClip.Silent, Win9xSoundClip.SystemBeep -> null
    is Win9xSoundClip.Synthesized -> decodedClipCache.computeIfAbsent(clip) {
        AndroidPcmAudio(
            pcmBytes = synthesizePcm16(clip),
            sampleRate = clip.sampleRate,
            channels = 1,
        )
    }.takeIf { it.pcmBytes.isNotEmpty() }

    is Win9xSoundClip.WavBytes -> decodedClipCache.computeIfAbsent(clip) {
        parseWavToAndroidPcm16(clip.bytes) ?: AndroidPcmAudio(
            pcmBytes = ByteArray(0),
            sampleRate = DefaultSoundSampleRate,
            channels = 1,
        )
    }.takeIf { it.pcmBytes.isNotEmpty() }
}

internal fun createAndroidSoundPlayer(
    soundScheme: SoundScheme,
    audioOutput: AndroidAudioOutput = DefaultAndroidAudioOutput,
    executor: Executor = androidSoundExecutor,
    throttleMillis: Long = DefaultAndroidSoundThrottleMillis,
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
                                decodeAndroidClip(clip)?.let(audioOutput::playPcm)
                            }
                        }
                    }
                }
            }
        }
    }
}

actual fun createPlatformSoundPlayer(soundScheme: SoundScheme): (Win9xSoundEvent) -> Unit =
    createAndroidSoundPlayer(soundScheme = soundScheme)

@Composable
actual fun rememberPlatformSoundPlayer(soundScheme: SoundScheme): (Win9xSoundEvent) -> Unit =
    remember(soundScheme) { createAndroidSoundPlayer(soundScheme = soundScheme) }

private fun readIntLE(src: ByteArray, offset: Int): Int =
    (src[offset].toInt() and 0xFF) or
        ((src[offset + 1].toInt() and 0xFF) shl 8) or
        ((src[offset + 2].toInt() and 0xFF) shl 16) or
        ((src[offset + 3].toInt() and 0xFF) shl 24)

private fun readShortLE(src: ByteArray, offset: Int): Int =
    (src[offset].toInt() and 0xFF) or ((src[offset + 1].toInt() and 0xFF) shl 8)
