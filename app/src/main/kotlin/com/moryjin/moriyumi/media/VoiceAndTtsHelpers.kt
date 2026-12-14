package com.moryjin.moriyumi.media

import com.moryjin.moriyumi.core.model.tr
import com.moryjin.moriyumi.core.model.trf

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

    internal fun isSafeAudioSource(pathOrUri: String): Boolean =
        isSafeAudioSourcePath(pathOrUri, appContext.filesDir)

    fun playOrSeekTo(pathOrUri: String, targetSeconds: Int) {
        if (!isSafeAudioSource(pathOrUri)) return
        val targetMs = secondsToSeekMs(targetSeconds)
        val activePlayer = player
        if (_playingUri.value == pathOrUri && activePlayer != null) {
            runCatching {
                val safeTarget = targetMs.coerceAtMost((activePlayer.duration - 100).coerceAtLeast(0))
                activePlayer.seekTo(safeTarget)
                if (!activePlayer.isPlaying) activePlayer.start()
            }
            return
        }
        stopPlayback()
        runCatching {
            val mp = MediaPlayer().apply {
                if (pathOrUri.startsWith("content://")) {
                    setDataSource(appContext, android.net.Uri.parse(pathOrUri))
                } else {
                    setDataSource(pathOrUri)
                }
                setOnPreparedListener { ready ->
                    if (targetMs > 0 && targetMs < ready.duration) ready.seekTo(targetMs)
                    ready.start()
                }
                setOnErrorListener { _, _, _ ->
                    stopPlayback()
                    true
                }
                setOnCompletionListener { stopPlayback() }
                prepareAsync()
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
        val rec = recorder ?: error(tr("لا يوجد تسجيل نشط"))
        val out = activeFile ?: error(tr("ملف التسجيل مفقود"))
        val durationSec = ((System.currentTimeMillis() - startedAtMs) / 1000L).toInt().coerceAtLeast(1)
        runCatching { rec.stop() }
        runCatching { rec.release() }
        recorder = null
        activeFile = null
        _isRecording.value = false
        VoiceRecordingResult(
            filePath = out.absolutePath,
            fileName = trf("مذكرة صوتية (%1\$sث)", durationSec),
            sizeBytes = out.length(),
            durationSec = durationSec,
        )
    }

    fun togglePlayback(pathOrUri: String) {
        if (_playingUri.value == pathOrUri) {
            stopPlayback()
            return
        }
        if (!isSafeAudioSource(pathOrUri)) return
        stopPlayback()
        runCatching {
            val mp = MediaPlayer().apply {
                if (pathOrUri.startsWith("content://")) {
                    setDataSource(appContext, android.net.Uri.parse(pathOrUri))
                } else {
                    setDataSource(pathOrUri)
                }
                setOnPreparedListener { it.start() }
                setOnErrorListener { _, _, _ ->
                    stopPlayback()
                    true
                }
                setOnCompletionListener { stopPlayback() }
                prepareAsync()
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

    companion object {
        fun secondsToSeekMs(targetSeconds: Int): Int =
            (targetSeconds.coerceAtLeast(0).toLong() * 1000L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()

        fun isSafeAudioSourcePath(pathOrUri: String, allowedRootDir: File): Boolean {
            val trimmed = pathOrUri.trim()
            if (trimmed.isEmpty()) return false
            if (trimmed.startsWith("content://")) return true
            if (trimmed.startsWith("http://") || trimmed.startsWith("https://") || trimmed.startsWith("file://")) return false
            val file = runCatching { File(trimmed).canonicalFile }.getOrNull() ?: return false
            val allowedRoot = runCatching { allowedRootDir.canonicalFile }.getOrNull() ?: return false
            return file.path.startsWith(allowedRoot.path + File.separator) || file.path == allowedRoot.path
        }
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
