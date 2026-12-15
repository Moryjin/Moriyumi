package com.moryjin.moriyumi.media

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.moryjin.moriyumi.core.data.AmbientSoundKind
import com.moryjin.moriyumi.core.data.VaelithAmbientSynthesizer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class AmbientSoundPreset(
    val labelAr: String,
    val emoji: String,
    val kind: AmbientSoundKind,
) {
    OFF("صامت", "🔇", AmbientSoundKind.OFF),
    SOFT_RAIN("مطر ناعم", "🌧️", AmbientSoundKind.SOFT_RAIN),
    OCEAN_WAVES("أمواج البحر", "🌊", AmbientSoundKind.OCEAN_WAVES),
    NIGHT_WIND("رياح هادئة", "🍃", AmbientSoundKind.NIGHT_WIND),
    THUNDERSTORM("مطر ورعد بعيد", "⛈️", AmbientSoundKind.THUNDERSTORM),
    FIREPLACE("موقد نار دافئ", "🔥", AmbientSoundKind.FIREPLACE),
    FOREST_NIGHT("غابة ليلية", "🌲", AmbientSoundKind.FOREST_NIGHT),
    COZY_CAFE("مقهى دافئ", "☕", AmbientSoundKind.COZY_CAFE),
    MEDITATION_DRONE("أوتار تأمل هادئة", "🎵", AmbientSoundKind.MEDITATION_DRONE),
    BROWN_NOISE("ضوضاء بنية دافئة", "🟤", AmbientSoundKind.BROWN_NOISE),
}

/**
 * 100% Offline Procedural Ambient Focus Sound Synthesizer (0 KB asset bloat).
 * Streams warm 44.1 kHz 16-bit Stereo PCM via [VaelithAmbientSynthesizer] & Android [AudioTrack].
 */
class AmbientFocusSoundEngine {
    private val _activePreset = MutableStateFlow(AmbientSoundPreset.OFF)
    val activePreset: StateFlow<AmbientSoundPreset> = _activePreset.asStateFlow()

    private val lock = Any()
    private var playJob: Job? = null
    private var track: AudioTrack? = null

    fun selectPreset(scope: CoroutineScope, preset: AmbientSoundPreset) {
        stop()
        if (preset == AmbientSoundPreset.OFF) return
        _activePreset.value = preset

        val sampleRate = VaelithAmbientSynthesizer.DEFAULT_SAMPLE_RATE
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(8192)
        val bufferBytes = (minBuf * 3).coerceAtLeast(16_384)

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
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build(),
                )
                .setBufferSizeInBytes(bufferBytes)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        }.getOrNull() ?: run {
            _activePreset.value = AmbientSoundPreset.OFF
            return
        }

        synchronized(lock) {
            track = audioTrack
            playJob = scope.launch(Dispatchers.IO) {
                val synth = VaelithAmbientSynthesizer(
                    sampleRate = sampleRate,
                    seed = System.nanoTime(),
                )
                synth.reset(preset.kind)
                val framesPerBlock = 2048
                val stereoBuf = ShortArray(framesPerBlock * 2)
                try {
                    runCatching { audioTrack.play() }
                    while (isActive && _activePreset.value == preset) {
                        synth.fillStereoPcm16(
                            kind = preset.kind,
                            out = stereoBuf,
                            frameCount = framesPerBlock,
                            volume = 0.88f,
                        )
                        val written = runCatching {
                            audioTrack.write(stereoBuf, 0, stereoBuf.size, AudioTrack.WRITE_BLOCKING)
                        }.getOrDefault(-1)
                        if (written < 0) break
                    }
                } finally {
                    runCatching { audioTrack.pause() }
                    runCatching { audioTrack.flush() }
                    runCatching { audioTrack.stop() }
                    runCatching { audioTrack.release() }
                    synchronized(lock) {
                        if (track === audioTrack) {
                            track = null
                        }
                    }
                }
            }
        }
    }

    fun stop() {
        _activePreset.value = AmbientSoundPreset.OFF
        val jobToCancel: Job?
        val trackToStop: AudioTrack?
        synchronized(lock) {
            jobToCancel = playJob
            playJob = null
            trackToStop = track
            track = null
        }
        jobToCancel?.cancel()
        runCatching { trackToStop?.pause() }
        runCatching { trackToStop?.flush() }
        runCatching { trackToStop?.stop() }
    }
}
