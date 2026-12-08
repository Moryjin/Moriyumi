package com.moryjin.moriyumi.media

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.sin
import kotlin.random.Random

enum class AmbientSoundPreset(val labelAr: String, val emoji: String) {
    OFF("صامت", "🔇"),
    SOFT_RAIN("مطر ناعم", "🌧️"),
    BROWN_NOISE("ضوضاء بنية للتركيز", "🌊"),
    NIGHT_WIND("رياح هادئة", "🍃"),
}

/**
 * 100% Offline Procedural Ambient Focus Sound Synthesizer (0 KB asset bloat).
 * Generates soothing Rain, Brown Noise, and Night Wind live via Android AudioTrack.
 */
class AmbientFocusSoundEngine {
    private val _activePreset = MutableStateFlow(AmbientSoundPreset.OFF)
    val activePreset: StateFlow<AmbientSoundPreset> = _activePreset.asStateFlow()

    private var playJob: Job? = null
    private var track: AudioTrack? = null

    fun selectPreset(scope: CoroutineScope, preset: AmbientSoundPreset) {
        stop()
        if (preset == AmbientSoundPreset.OFF) return
        _activePreset.value = preset

        val sampleRate = 22_050
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(4096)

        val audioTrack = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        }.getOrNull() ?: return

        track = audioTrack
        playJob = scope.launch(Dispatchers.IO) {
            val buf = ShortArray(2048)
            var lastOut = 0.0
            var lp = 0.0
            var phase = 0.0
            runCatching { audioTrack.play() }
            while (isActive && _activePreset.value == preset) {
                for (i in buf.indices) {
                    val white = Random.nextDouble(-1.0, 1.0)
                    val sample = when (preset) {
                        AmbientSoundPreset.BROWN_NOISE -> {
                            lastOut = (lastOut + 0.035 * white) / 1.035
                            lastOut * 2.2
                        }
                        AmbientSoundPreset.SOFT_RAIN -> {
                            lp = lp * 0.82 + white * 0.18
                            val drop = if (Random.nextInt(1000) == 0) white * 0.45 else 0.0
                            (lp * 0.65 + drop) * 0.85
                        }
                        AmbientSoundPreset.NIGHT_WIND -> {
                            phase += 0.00018
                            val swell = 0.45 + 0.55 * (0.5 + 0.5 * sin(phase))
                            lastOut = (lastOut + 0.022 * white) / 1.022
                            lastOut * 2.4 * swell
                        }
                        AmbientSoundPreset.OFF -> 0.0
                    }
                    buf[i] = (sample.coerceIn(-0.9, 0.9) * 9000.0).toInt().toShort()
                }
                val written = runCatching { audioTrack.write(buf, 0, buf.size) }.getOrDefault(-1)
                if (written < 0) break
            }
        }
    }

    fun stop() {
        _activePreset.value = AmbientSoundPreset.OFF
        playJob?.cancel()
        playJob = null
        runCatching { track?.stop() }
        runCatching { track?.release() }
        track = null
    }
}
