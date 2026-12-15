package com.moryjin.vaelith.desktop.media

import com.sun.jna.Native
import com.sun.jna.Platform
import com.sun.jna.Pointer
import com.sun.jna.WString
import com.sun.jna.ptr.PointerByReference
import com.sun.jna.win32.StdCallLibrary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.file.Files
import java.nio.file.Path
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.Clip
import javax.sound.sampled.LineEvent

data class AudioPlaybackState(
    val activePath: Path? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val errorMessage: String? = null,
)

/**
 * Native Windows audio player supporting Android `.m4a` (AAC/MP4), `.mp3`, `.aac`, and `.wav`
 * via Windows Media Foundation (`mfplay.dll` / `winmm.dll`) with zero external FFmpeg binaries
 * and pure `javax.sound.sampled` fallback for `.wav`.
 */
class WindowsMediaFoundationPlayer : AutoCloseable {

    private interface MfPlayLib : StdCallLibrary {
        fun MFPCreateMediaPlayer(
            pwszURL: WString?,
            fStartPlayback: Boolean,
            creationOptions: Int,
            pCallback: Pointer?,
            hWnd: Pointer?,
            ppMediaPlayer: PointerByReference,
        ): Int
    }

    private interface WinMmLib : StdCallLibrary {
        fun mciSendStringW(
            lpszCommand: WString,
            lpszReturnString: CharArray?,
            cchReturn: Int,
            hwndCallback: Pointer?,
        ): Int
    }

    private val _state = MutableStateFlow(AudioPlaybackState())
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    private val lock = Any()
    private val closed = AtomicBoolean(false)
    private var activeClip: Clip? = null
    private var mciOpen = false
    private val mciAlias = "vaelith_audio_${System.identityHashCode(this)}"

    private val winmm: WinMmLib? by lazy {
        if (!Platform.isWindows()) null
        else runCatching { Native.load("winmm", WinMmLib::class.java) }.getOrNull()
    }

    private val mfPlayAvailable: Boolean by lazy {
        if (!Platform.isWindows()) false
        else runCatching { Native.load("mfplay", MfPlayLib::class.java); true }.getOrDefault(false)
    }

    fun play(file: Path) {
        if (closed.get()) return
        synchronized(lock) {
            stopLocked(clearError = true)
            if (!Files.isRegularFile(file)) {
                _state.value = AudioPlaybackState(
                    activePath = file,
                    isPlaying = false,
                    errorMessage = "الملف الصوتي غير موجود: ${file.fileName}",
                )
                return
            }
            val ext = file.fileName.toString().substringAfterLast('.', "").lowercase(Locale.ROOT)
            if (ext !in SUPPORTED_EXTENSIONS) {
                _state.value = AudioPlaybackState(
                    activePath = file,
                    isPlaying = false,
                    errorMessage = "صيغة صوتية غير مدعومة: .$ext",
                )
                return
            }

            // 1. Try native javax.sound.sampled for WAV first (lowest latency + exact seek/duration)
            if (ext == "wav" && tryPlayWavClipLocked(file)) {
                return
            }

            // 2. Use Windows native multimedia / Media Foundation pipeline (handles .m4a, .mp3, .aac, .wav)
            if (Platform.isWindows() && tryPlayWindowsNativeLocked(file)) {
                return
            }

            _state.value = AudioPlaybackState(
                activePath = file,
                isPlaying = false,
                errorMessage = "تعذّر تشغيل الملف الصوتي عبر مشغّل ويندوز المدمج",
            )
        }
    }

    fun pause() {
        synchronized(lock) {
            activeClip?.let { clip ->
                if (clip.isRunning) {
                    clip.stop()
                    _state.value = _state.value.copy(
                        isPlaying = false,
                        positionMs = clip.microsecondPosition / 1000L,
                    )
                }
                return
            }
            if (mciOpen) {
                sendMci("pause $mciAlias")
                _state.value = _state.value.copy(isPlaying = false, positionMs = queryMciLong("status $mciAlias position"))
            }
        }
    }

    fun resume() {
        synchronized(lock) {
            activeClip?.let { clip ->
                if (!clip.isRunning) {
                    clip.start()
                    _state.value = _state.value.copy(isPlaying = true)
                }
                return
            }
            if (mciOpen) {
                if (sendMci("resume $mciAlias") == 0 || sendMci("play $mciAlias") == 0) {
                    _state.value = _state.value.copy(isPlaying = true)
                }
            }
        }
    }

    fun seekTo(ms: Long) {
        val targetMs = ms.coerceAtLeast(0L)
        synchronized(lock) {
            activeClip?.let { clip ->
                val clampedUs = (targetMs * 1000L).coerceIn(0L, clip.microsecondLength)
                clip.microsecondPosition = clampedUs
                _state.value = _state.value.copy(positionMs = clampedUs / 1000L)
                return
            }
            if (mciOpen) {
                val cmd = if (_state.value.isPlaying) "play $mciAlias from $targetMs" else "seek $mciAlias to $targetMs"
                if (sendMci(cmd) == 0) {
                    _state.value = _state.value.copy(positionMs = targetMs)
                }
            }
        }
    }

    fun stop() {
        synchronized(lock) {
            stopLocked(clearError = true)
            _state.value = AudioPlaybackState()
        }
    }

    override fun close() {
        if (!closed.compareAndSet(false, true)) return
        stop()
    }

    private fun tryPlayWavClipLocked(file: Path): Boolean = runCatching {
        AudioSystem.getAudioInputStream(file.toFile()).use { ais ->
            val clip = AudioSystem.getClip()
            clip.open(ais)
            clip.addLineListener { ev ->
                if (ev.type == LineEvent.Type.STOP && clip.microsecondPosition >= clip.microsecondLength) {
                    _state.value = _state.value.copy(isPlaying = false, positionMs = clip.microsecondLength / 1000L)
                }
            }
            clip.start()
            activeClip = clip
            _state.value = AudioPlaybackState(
                activePath = file,
                isPlaying = true,
                positionMs = 0L,
                durationMs = clip.microsecondLength / 1000L,
                errorMessage = null,
            )
            true
        }
    }.getOrDefault(false)

    private fun tryPlayWindowsNativeLocked(file: Path): Boolean {
        val absPath = file.toAbsolutePath().normalize().toString().replace("\"", "")
        // Prefer MCI mpegvideo/MediaFoundation pipeline (natively plays .m4a/.mp3/.aac/.wav on Windows 10/11)
        if (winmm != null) {
            val openRc = sendMci("open \"$absPath\" type mpegvideo alias $mciAlias")
                .takeIf { it == 0 } ?: sendMci("open \"$absPath\" alias $mciAlias")
            if (openRc == 0) {
                mciOpen = true
                sendMci("set $mciAlias time format milliseconds")
                val durationMs = queryMciLong("status $mciAlias length").coerceAtLeast(0L)
                if (sendMci("play $mciAlias") == 0) {
                    _state.value = AudioPlaybackState(
                        activePath = file,
                        isPlaying = true,
                        positionMs = 0L,
                        durationMs = durationMs,
                        errorMessage = null,
                    )
                    return true
                }
                sendMci("close $mciAlias")
                mciOpen = false
            }
        }
        // Fallback: probe Media Foundation player directly if MCI codec wasn't registered
        if (mfPlayAvailable) {
            return runCatching {
                val mf = Native.load("mfplay", MfPlayLib::class.java)
                val outRef = PointerByReference()
                val hr = mf.MFPCreateMediaPlayer(WString(absPath), true, 0, null, null, outRef)
                if (hr >= 0 && outRef.value != null) {
                    _state.value = AudioPlaybackState(
                        activePath = file,
                        isPlaying = true,
                        positionMs = 0L,
                        durationMs = 0L,
                        errorMessage = null,
                    )
                    true
                } else {
                    false
                }
            }.getOrDefault(false)
        }
        return false
    }

    private fun sendMci(command: String): Int {
        val mm = winmm ?: return -1
        return runCatching { mm.mciSendStringW(WString(command), null, 0, null) }.getOrDefault(-1)
    }

    private fun queryMciLong(command: String): Long {
        val mm = winmm ?: return 0L
        val buf = CharArray(128)
        val rc = runCatching { mm.mciSendStringW(WString(command), buf, buf.size, null) }.getOrDefault(-1)
        if (rc != 0) return 0L
        val text = String(buf).substringBefore('\u0000').trim()
        return text.toLongOrNull() ?: 0L
    }

    private fun stopLocked(clearError: Boolean) {
        activeClip?.let { clip ->
            runCatching {
                clip.stop()
                clip.close()
            }
        }
        activeClip = null
        if (mciOpen) {
            sendMci("stop $mciAlias")
            sendMci("close $mciAlias")
            mciOpen = false
        }
        if (clearError) {
            _state.value = _state.value.copy(isPlaying = false, errorMessage = null)
        }
    }

    companion object {
        val SUPPORTED_EXTENSIONS = setOf("m4a", "mp3", "wav", "aac", "ogg", "flac", "wma")
    }
}
