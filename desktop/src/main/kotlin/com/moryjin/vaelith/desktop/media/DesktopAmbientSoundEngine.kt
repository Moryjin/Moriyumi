package com.moryjin.vaelith.desktop.media

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Random
import java.util.concurrent.atomic.AtomicBoolean
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.SourceDataLine
import kotlin.math.PI
import kotlin.math.sin

enum class DesktopAmbientPreset(val id: String, val labelAr: String) {
    OFF("OFF", "متوقف"),
    RAIN("RAIN", "مطر هادئ"),
    BROWN_NOISE("BROWN_NOISE", "ضوضاء بنية"),
    NIGHT("NIGHT", "ليل هادئ"),
    CAFE("CAFE", "مقهى دافئ"),
}

/**
 * 100% offline procedural ambient focus sound synthesizer using `javax.sound.sampled.SourceDataLine`.
 * Generates smooth 16-bit 44.1kHz PCM audio with zero external audio files.
 */
class DesktopAmbientSoundEngine : AutoCloseable {

    private val _activePreset = MutableStateFlow(DesktopAmbientPreset.OFF)
    val activePreset: StateFlow<DesktopAmbientPreset> = _activePreset.asStateFlow()

    private val _volume = MutableStateFlow(0.45f)
    val volume: StateFlow<Float> = _volume.asStateFlow()

    private val closed = AtomicBoolean(false)
    private val running = AtomicBoolean(false)
    private var audioThread: Thread? = null
    private val lock = Any()

    // Persistent filter state for continuous block generation
    private var brownState = 0.0
    private var rainLpState = 0.0
    private var rainHpState = 0.0
    private var phaseSec = 0.0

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
     * Pure deterministic procedural DSP generator for 16-bit mono PCM samples at 44.1kHz.
     * Used both by live playback and unit tests.
     */
    fun generatePcmBlock(
        preset: DesktopAmbientPreset,
        frameCount: Int,
        volume: Float,
        seed: Long = 42L,
    ): ShortArray {
        val clampedCount = frameCount.coerceAtLeast(0)
        val out = ShortArray(clampedCount)
        val gain = volume.coerceIn(0f, 1f)
        if (preset == DesktopAmbientPreset.OFF || gain <= 0.0001f || clampedCount == 0) {
            return out
        }

        val rng = Random(seed)
        var brown = brownState
        var rainLp = rainLpState
        var rainHp = rainHpState
        var t = phaseSec
        val dt = 1.0 / SAMPLE_RATE

        for (i in 0 until clampedCount) {
            val white = rng.nextDouble() * 2.0 - 1.0
            val sample = when (preset) {
                DesktopAmbientPreset.OFF -> 0.0
                DesktopAmbientPreset.BROWN_NOISE -> {
                    brown = (brown + 0.03 * white) / 1.03
                    (brown * 3.2).coerceIn(-1.0, 1.0)
                }
                DesktopAmbientPreset.RAIN -> {
                    rainLp = rainLp * 0.88 + white * 0.12
                    rainHp = white - rainLp
                    val droplet = if (rng.nextDouble() < 0.0012) (rng.nextDouble() * 0.55) else 0.0
                    val swell = 0.75 + 0.25 * sin(2.0 * PI * 0.14 * t)
                    ((rainLp * 0.55 + rainHp * 0.28 + droplet) * swell).coerceIn(-1.0, 1.0)
                }
                DesktopAmbientPreset.NIGHT -> {
                    brown = (brown + 0.015 * white) / 1.015
                    val wind = brown * 1.4
                    val cricketGate = if (sin(2.0 * PI * 0.65 * t) > 0.55) 1.0 else 0.0
                    val cricket = cricketGate * 0.09 * sin(2.0 * PI * 4120.0 * t) *
                        (0.5 + 0.5 * sin(2.0 * PI * 28.0 * t))
                    (wind + cricket).coerceIn(-1.0, 1.0)
                }
                DesktopAmbientPreset.CAFE -> {
                    brown = (brown + 0.04 * white) / 1.04
                    rainLp = rainLp * 0.94 + white * 0.06
                    val murmur = 0.65 + 0.35 * sin(2.0 * PI * 0.31 * t) * sin(2.0 * PI * 0.19 * t)
                    val clink = if (rng.nextDouble() < 0.00025) 0.35 * sin(2.0 * PI * 2650.0 * t) else 0.0
                    ((brown * 2.1 + rainLp * 0.45) * murmur + clink).coerceIn(-1.0, 1.0)
                }
            }
            val scaled = (sample * gain * Short.MAX_VALUE * 0.65).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out[i] = scaled.toShort()
            t += dt
        }

        brownState = brown
        rainLpState = rainLp
        rainHpState = rainHp
        phaseSec = t % 3600.0
        return out
    }

    private fun startThreadLocked() {
        running.set(true)
        val worker = Thread({
            val format = AudioFormat(SAMPLE_RATE.toFloat(), 16, 1, true, false)
            var line: SourceDataLine? = null
            try {
                line = AudioSystem.getSourceDataLine(format)
                line.open(format, BLOCK_FRAMES * 4)
                line.start()
                val byteBuf = ByteArray(BLOCK_FRAMES * 2)
                val bb = ByteBuffer.wrap(byteBuf).order(ByteOrder.LITTLE_ENDIAN)
                var blockCounter = System.nanoTime()
                while (running.get() && !closed.get()) {
                    val preset = _activePreset.value
                    if (preset == DesktopAmbientPreset.OFF) break
                    val samples = generatePcmBlock(
                        preset = preset,
                        frameCount = BLOCK_FRAMES,
                        volume = _volume.value,
                        seed = ++blockCounter,
                    )
                    bb.clear()
                    for (s in samples) bb.putShort(s)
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
        const val SAMPLE_RATE = 44_100
        private const val BLOCK_FRAMES = 2048
    }
}
