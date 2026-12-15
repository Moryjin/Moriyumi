package com.moryjin.vaelith.desktop.media

import com.moryjin.moriyumi.core.data.AmbientSoundKind
import com.moryjin.moriyumi.core.data.VaelithAmbientSynthesizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicBoolean
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.SourceDataLine

enum class DesktopAmbientPreset(
    val id: String,
    val labelAr: String,
    val kind: AmbientSoundKind,
) {
    OFF("OFF", "صامت", AmbientSoundKind.OFF),
    RAIN("RAIN", "مطر ناعم", AmbientSoundKind.SOFT_RAIN),
    OCEAN_WAVES("OCEAN_WAVES", "أمواج البحر", AmbientSoundKind.OCEAN_WAVES),
    NIGHT_WIND("NIGHT_WIND", "رياح هادئة", AmbientSoundKind.NIGHT_WIND),
    THUNDERSTORM("THUNDERSTORM", "مطر ورعد بعيد", AmbientSoundKind.THUNDERSTORM),
    FIREPLACE("FIREPLACE", "موقد نار دافئ", AmbientSoundKind.FIREPLACE),
    NIGHT("NIGHT", "غابة ليلية", AmbientSoundKind.FOREST_NIGHT),
    CAFE("CAFE", "مقهى دافئ", AmbientSoundKind.COZY_CAFE),
    MEDITATION_DRONE("MEDITATION_DRONE", "أوتار تأمل هادئة", AmbientSoundKind.MEDITATION_DRONE),
    BROWN_NOISE("BROWN_NOISE", "ضوضاء بنية دافئة", AmbientSoundKind.BROWN_NOISE),
}

/**
 * 100% offline studio-grade procedural ambient focus sound synthesizer using `SourceDataLine`.
 * Powered by the shared [VaelithAmbientSynthesizer] (44.1 kHz 16-bit Stereo PCM, zero static).
 */
class DesktopAmbientSoundEngine : AutoCloseable {

    private val _activePreset = MutableStateFlow(DesktopAmbientPreset.OFF)
    val activePreset: StateFlow<DesktopAmbientPreset> = _activePreset.asStateFlow()

    private val _volume = MutableStateFlow(0.55f)
    val volume: StateFlow<Float> = _volume.asStateFlow()

    private val closed = AtomicBoolean(false)
    private val running = AtomicBoolean(false)
    private var audioThread: Thread? = null
    private val lock = Any()

    private val liveSynth = VaelithAmbientSynthesizer(sampleRate = SAMPLE_RATE)

    fun setPreset(preset: DesktopAmbientPreset, volume: Float = _volume.value) {
        if (closed.get()) return
        _volume.value = volume.coerceIn(0f, 1f)
        _activePreset.value = preset
        synchronized(lock) {
            if (preset == DesktopAmbientPreset.OFF) {
                stopThreadLocked()
            } else if (!running.get()) {
                startThreadLocked()
            }
        }
    }

    fun setVolume(volume: Float) {
        _volume.value = volume.coerceIn(0f, 1f)
    }

    fun stop() {
        _activePreset.value = DesktopAmbientPreset.OFF
        synchronized(lock) {
            stopThreadLocked()
        }
    }

    override fun close() {
        if (!closed.compareAndSet(false, true)) return
        stop()
    }

    /**
     * Pure deterministic procedural DSP generator for 16-bit mono PCM samples at 44.1 kHz.
     * Used by unit tests and offline audio inspection.
     */
    fun generatePcmBlock(
        preset: DesktopAmbientPreset,
        frameCount: Int,
        volume: Float,
        seed: Long = 42L,
    ): ShortArray {
        val clampedCount = frameCount.coerceAtLeast(0)
        val gain = volume.coerceIn(0f, 1f)
        if (preset == DesktopAmbientPreset.OFF || gain <= 0.0001f || clampedCount == 0) {
            return ShortArray(clampedCount)
        }
        val testSynth = VaelithAmbientSynthesizer(sampleRate = SAMPLE_RATE, seed = seed)
        // Warm past initial fade-in ramp so short test blocks reflect steady-state loudness
        testSynth.reset(preset.kind, seed = seed)
        val warmup = ShortArray(2048 * 2)
        testSynth.fillStereoPcm16(preset.kind, warmup, 2048, gain)
        return testSynth.generateMonoPcm16(preset.kind, clampedCount, gain)
    }

    private fun startThreadLocked() {
        running.set(true)
        val worker = Thread({
            val format = AudioFormat(SAMPLE_RATE.toFloat(), 16, 2, true, false)
            var line: SourceDataLine? = null
            try {
                line = AudioSystem.getSourceDataLine(format)
                line.open(format, BLOCK_FRAMES * 2 * 2 * 4)
                line.start()
                val stereoBuf = ShortArray(BLOCK_FRAMES * 2)
                val byteBuf = ByteArray(BLOCK_FRAMES * 4)
                val bb = ByteBuffer.wrap(byteBuf).order(ByteOrder.LITTLE_ENDIAN)
                while (running.get() && !closed.get()) {
                    val preset = _activePreset.value
                    if (preset == DesktopAmbientPreset.OFF) break
                    liveSynth.fillStereoPcm16(
                        kind = preset.kind,
                        out = stereoBuf,
                        frameCount = BLOCK_FRAMES,
                        volume = _volume.value,
                    )
                    bb.clear()
                    for (s in stereoBuf) bb.putShort(s)
                    line.write(byteBuf, 0, byteBuf.size)
                }
            } catch (_: Throwable) {
                // Headless or no audio device available — degrade cleanly without crashing app
            } finally {
                runCatching {
                    line?.drain()
                    line?.stop()
                    line?.close()
                }
                running.set(false)
            }
        }, "Vaelith-AmbientAudio").apply {
            isDaemon = true
            start()
        }
        audioThread = worker
    }

    private fun stopThreadLocked() {
        running.set(false)
        val t = audioThread
        audioThread = null
        t?.interrupt()
    }

    companion object {
        const val SAMPLE_RATE = VaelithAmbientSynthesizer.DEFAULT_SAMPLE_RATE
        private const val BLOCK_FRAMES = 2048
    }
}
