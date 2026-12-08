package com.moryjin.moriyumi.media

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.Locale

data class VoiceRecordingResult(
    val filePath: String,
    val fileName: String,
    val sizeBytes: Long,
    val durationSec: Int,
)

class VoiceNoteRecorderPlayer(context: Context) {
    private val appContext = context.applicationContext
    private val voiceDir = File(appContext.filesDir, "moriyumi_voice").apply { mkdirs() }
    private var recorder: MediaRecorder? = null
    private var activeFile: File? = null
    private var startedAtMs: Long = 0L
    private var player: MediaPlayer? = null

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _playingUri = MutableStateFlow<String?>(null)
    val playingUri: StateFlow<String?> = _playingUri.asStateFlow()

    fun currentRecordingElapsedSec(): Int =
        if (_isRecording.value && startedAtMs > 0L) ((System.currentTimeMillis() - startedAtMs) / 1000L).toInt().coerceAtLeast(0) else 0

    fun playOrSeekTo(pathOrUri: String, targetSeconds: Int) {
        val targetMs = (targetSeconds.coerceAtLeast(0)) * 1000
        val activePlayer = player
        if (_playingUri.value == pathOrUri && activePlayer != null) {
            runCatching {
                activePlayer.seekTo(targetMs)
                if (!activePlayer.isPlaying) activePlayer.start()
            }
            return
        }
        stopPlayback()
        runCatching {
            val mp = MediaPlayer().apply {
                setDataSource(pathOrUri)
                prepare()
                if (targetMs > 0 && targetMs < duration) seekTo(targetMs)
                setOnCompletionListener { stopPlayback() }
                start()
            }
            player = mp
            _playingUri.value = pathOrUri
        }
    }

    fun startRecording(): Result<Unit> = runCatching {
        stopPlayback()
        val out = File(voiceDir, "memo_${System.currentTimeMillis()}.m4a")
        @Suppress("DEPRECATION")
        val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(appContext) else MediaRecorder()
        rec.setAudioSource(MediaRecorder.AudioSource.MIC)
        rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        rec.setAudioEncodingBitRate(96_000)
        rec.setAudioSamplingRate(44_100)
        rec.setOutputFile(out.absolutePath)
        rec.prepare()
        rec.start()
        recorder = rec
        activeFile = out
        startedAtMs = System.currentTimeMillis()
        _isRecording.value = true
    }

    fun stopRecording(): Result<VoiceRecordingResult> = runCatching {
        val rec = recorder ?: error("لا يوجد تسجيل نشط")
        val out = activeFile ?: error("ملف التسجيل مفقود")
        val durationSec = ((System.currentTimeMillis() - startedAtMs) / 1000L).toInt().coerceAtLeast(1)
        runCatching { rec.stop() }
        runCatching { rec.release() }
        recorder = null
        activeFile = null
        _isRecording.value = false
        VoiceRecordingResult(
            filePath = out.absolutePath,
            fileName = "مذكرة صوتية (${durationSec}ث)",
            sizeBytes = out.length(),
            durationSec = durationSec,
        )
    }

    fun togglePlayback(pathOrUri: String) {
        if (_playingUri.value == pathOrUri) {
            stopPlayback()
            return
        }
        stopPlayback()
        runCatching {
            val mp = MediaPlayer().apply {
                setDataSource(pathOrUri)
                prepare()
                setOnCompletionListener { stopPlayback() }
                start()
            }
            player = mp
            _playingUri.value = pathOrUri
        }
    }

    fun stopPlayback() {
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        _playingUri.value = null
    }

    fun release() {
        runCatching { recorder?.release() }
        recorder = null
        stopPlayback()
    }
}

class MoriyumiTtsEngine(context: Context) {
    private var ready = false
    private val tts = TextToSpeech(context.applicationContext) { status ->
        ready = status == TextToSpeech.SUCCESS
    }

    fun speak(text: String) {
        if (!ready || text.isBlank()) return
        val hasArabic = text.any { it in '\u0600'..'\u06FF' }
        tts.language = if (hasArabic) Locale("ar") else Locale.US
        tts.speak(text.take(3500), TextToSpeech.QUEUE_FLUSH, null, "moriyumi_tts")
    }

    fun stop() {
        runCatching { tts.stop() }
    }

    fun release() {
        runCatching { tts.stop(); tts.shutdown() }
    }
}
