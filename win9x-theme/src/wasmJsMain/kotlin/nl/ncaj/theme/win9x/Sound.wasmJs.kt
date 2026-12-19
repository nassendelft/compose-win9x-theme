package nl.ncaj.theme.win9x

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlin.io.encoding.Base64
import kotlin.js.ExperimentalWasmJsInterop
import kotlin.time.TimeMark
import kotlin.time.TimeSource

private const val DefaultWasmSoundThrottleMillis: Long = 45L

internal interface WasmAudioOutput {
    fun playWavBase64(clipKey: String, wavBase64: String)
    fun playSystemBeep()
}

private data class EncodedWasmClip(
    val clipKey: String,
    val wavBase64: String,
)

private val encodedClipCache = mutableMapOf<Win9xSoundClip, EncodedWasmClip>()
private var nextClipId: Int = 1

private fun encodeClipToWasmWav(clip: Win9xSoundClip): EncodedWasmClip? = when (clip) {
    Win9xSoundClip.Silent, Win9xSoundClip.SystemBeep -> null
    is Win9xSoundClip.Synthesized -> encodedClipCache.getOrPut(clip) {
        val pcm = synthesizePcm16(clip)
        val wav = if (pcm.isEmpty()) ByteArray(0) else encodePcm16ToWav(pcm, sampleRate = clip.sampleRate, channels = 1)
        EncodedWasmClip(
            clipKey = "synth_${nextClipId++}",
            wavBase64 = if (wav.isEmpty()) "" else Base64.encode(wav),
        )
    }.takeIf { it.wavBase64.isNotEmpty() }

    is Win9xSoundClip.WavBytes -> encodedClipCache.getOrPut(clip) {
        EncodedWasmClip(
            clipKey = "wav_${nextClipId++}",
            wavBase64 = if (clip.bytes.isEmpty()) "" else Base64.encode(clip.bytes),
        )
    }.takeIf { it.wavBase64.isNotEmpty() }
}

private object DefaultWasmAudioOutput : WasmAudioOutput {
    override fun playWavBase64(clipKey: String, wavBase64: String) {
        playWebAudioWavBase64(clipKey, wavBase64)
    }

    override fun playSystemBeep() {
        playWebAudioSystemBeep()
    }
}

internal fun createWasmSoundPlayer(
    soundScheme: SoundScheme,
    audioOutput: WasmAudioOutput = DefaultWasmAudioOutput,
    throttleMillis: Long = DefaultWasmSoundThrottleMillis,
    timeSource: TimeSource = TimeSource.Monotonic,
): (Win9xSoundEvent) -> Unit {
    val lastPlayed = mutableMapOf<Win9xSoundEvent, TimeMark>()
    return { event ->
        val clip = soundScheme.clipFor(event)
        if (clip != Win9xSoundClip.Silent) {
            val now = timeSource.markNow()
            val previous = lastPlayed[event]
            val throttled = throttleMillis > 0L &&
                previous != null &&
                previous.elapsedNow().inWholeMilliseconds < throttleMillis
            if (!throttled) {
                lastPlayed[event] = now
                runCatching {
                    when (clip) {
                        Win9xSoundClip.Silent -> Unit
                        Win9xSoundClip.SystemBeep -> audioOutput.playSystemBeep()
                        is Win9xSoundClip.Synthesized, is Win9xSoundClip.WavBytes -> {
                            encodeClipToWasmWav(clip)?.let { encoded ->
                                audioOutput.playWavBase64(encoded.clipKey, encoded.wavBase64)
                            }
                        }
                    }
                }
            }
        }
    }
}

actual fun createPlatformSoundPlayer(soundScheme: SoundScheme): (Win9xSoundEvent) -> Unit =
    createWasmSoundPlayer(soundScheme = soundScheme)

@Composable
actual fun rememberPlatformSoundPlayer(soundScheme: SoundScheme): (Win9xSoundEvent) -> Unit =
    remember(soundScheme) { createWasmSoundPlayer(soundScheme = soundScheme) }

@OptIn(ExperimentalWasmJsInterop::class)
@Suppress("UNUSED_PARAMETER")
private fun playWebAudioWavBase64(clipKey: String, wavBase64: String): Unit = js(
    """
    (() => {
        try {
            if (typeof globalThis === 'undefined') return;
            const AudioCtx = globalThis.AudioContext || globalThis.webkitAudioContext;
            if (!AudioCtx) return;
            let state = globalThis.__win9xAudioState;
            if (!state) {
                state = { ctx: null, buffers: new Map(), pending: new Map() };
                globalThis.__win9xAudioState = state;
            }
            if (!state.ctx || state.ctx.state === 'closed') {
                state.ctx = new AudioCtx();
                state.buffers.clear();
                state.pending.clear();
            }
            const ctx = state.ctx;
            const startBuffer = (buffer) => {
                if (!buffer || ctx.state === 'closed') return;
                const playNow = () => {
                    const src = ctx.createBufferSource();
                    src.buffer = buffer;
                    src.connect(ctx.destination);
                    src.start(0);
                };
                if (ctx.state === 'suspended') {
                    ctx.resume().then(playNow).catch(() => {});
                } else {
                    playNow();
                }
            };
            const cached = state.buffers.get(clipKey);
            if (cached) {
                startBuffer(cached);
                return;
            }
            if (ctx.state === 'suspended') {
                ctx.resume().catch(() => {});
            }
            let promise = state.pending.get(clipKey);
            if (!promise) {
                const binary = atob(wavBase64);
                const len = binary.length;
                const bytes = new Uint8Array(len);
                for (let i = 0; i < len; i++) {
                    bytes[i] = binary.charCodeAt(i);
                }
                promise = ctx.decodeAudioData(bytes.buffer.slice(0))
                    .then((decoded) => {
                        state.buffers.set(clipKey, decoded);
                        state.pending.delete(clipKey);
                        return decoded;
                    })
                    .catch(() => {
                        state.pending.delete(clipKey);
                        return null;
                    });
                state.pending.set(clipKey, promise);
            }
            promise.then((decoded) => {
                if (decoded) startBuffer(decoded);
            });
        } catch (_) {}
    })()
    """
)

@OptIn(ExperimentalWasmJsInterop::class)
private fun playWebAudioSystemBeep(): Unit = js(
    """
    (() => {
        try {
            if (typeof globalThis === 'undefined') return;
            const AudioCtx = globalThis.AudioContext || globalThis.webkitAudioContext;
            if (!AudioCtx) return;
            let state = globalThis.__win9xAudioState;
            if (!state) {
                state = { ctx: null, buffers: new Map(), pending: new Map() };
                globalThis.__win9xAudioState = state;
            }
            if (!state.ctx || state.ctx.state === 'closed') {
                state.ctx = new AudioCtx();
                state.buffers.clear();
                state.pending.clear();
            }
            const ctx = state.ctx;
            const beepNow = () => {
                const now = ctx.currentTime;
                const osc = ctx.createOscillator();
                const gain = ctx.createGain();
                osc.type = 'sine';
                osc.frequency.setValueAtTime(800, now);
                gain.gain.setValueAtTime(0.0001, now);
                gain.gain.exponentialRampToValueAtTime(0.18, now + 0.008);
                gain.gain.exponentialRampToValueAtTime(0.0001, now + 0.14);
                osc.connect(gain);
                gain.connect(ctx.destination);
                osc.start(now);
                osc.stop(now + 0.15);
            };
            if (ctx.state === 'suspended') {
                ctx.resume().then(beepNow).catch(() => {});
            } else {
                beepNow();
            }
        } catch (_) {}
    })()
    """
)
