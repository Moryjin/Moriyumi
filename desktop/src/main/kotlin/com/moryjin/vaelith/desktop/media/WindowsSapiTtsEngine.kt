package com.moryjin.vaelith.desktop.media

import com.sun.jna.Platform
import com.sun.jna.platform.win32.COM.COMLateBindingObject
import com.sun.jna.platform.win32.Ole32
import com.sun.jna.platform.win32.Variant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Windows SAPI (`SAPI.SpVoice`) Text-to-Speech bridge using JNA COM late binding.
 * Runs speech dispatch off the UI thread, supports immediate `stop()` purge, and degrades cleanly on headless hosts.
 */
class WindowsSapiTtsEngine : AutoCloseable {

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val closed = AtomicBoolean(false)
    private val executor: ExecutorService = Executors.newSingleThreadExecutor { r ->
        Thread(r, "Vaelith-SapiTts").apply { isDaemon = true }
    }

    private class SapiVoiceCom : COMLateBindingObject("SAPI.SpVoice", false) {
        fun speakAsync(text: String, flags: Int) {
            invoke("Speak", arrayOf(Variant.VARIANT(text), Variant.VARIANT(flags)))
        }

        fun waitUntilDone(timeoutMs: Int) {
            invoke("WaitUntilDone", arrayOf(Variant.VARIANT(timeoutMs)))
        }
    }

    // COM object owned exclusively by the single STA worker thread
    private var comInitialized = false
    private var voice: SapiVoiceCom? = null

    fun speak(text: String) {
        val cleaned = text.trim().take(MAX_SPEECH_CHARS)
        if (cleaned.isEmpty() || closed.get() || !Platform.isWindows()) return

        _isSpeaking.value = true
        executor.execute {
            if (closed.get()) return@execute
            try {
                val spVoice = ensureVoiceOnWorkerThread() ?: run {
                    _isSpeaking.value = false
                    return@execute
                }
                // SVSFlagsAsync (1) | SVSFPurgeBeforeSpeak (2) = 3
                spVoice.speakAsync(cleaned, SVS_FLAGS_ASYNC or SVS_FPURGE_BEFORE_SPEAK)
                spVoice.waitUntilDone(300_000)
            } catch (_: Throwable) {
                // Degrade gracefully when no Windows voice is installed
            } finally {
                _isSpeaking.value = false
            }
        }
    }

    fun stop() {
        _isSpeaking.value = false
        if (closed.get() || !Platform.isWindows()) return
        executor.execute {
            runCatching {
                voice?.speakAsync("", SVS_FLAGS_ASYNC or SVS_FPURGE_BEFORE_SPEAK)
            }
        }
    }

    override fun close() {
        if (!closed.compareAndSet(false, true)) return
        _isSpeaking.value = false
        runCatching {
            executor.execute {
                runCatching {
                    voice?.speakAsync("", SVS_FLAGS_ASYNC or SVS_FPURGE_BEFORE_SPEAK)
                }
                voice = null
                if (comInitialized) {
                    runCatching { Ole32.INSTANCE.CoUninitialize() }
                    comInitialized = false
                }
            }
            executor.shutdown()
        }
    }

    private fun ensureVoiceOnWorkerThread(): SapiVoiceCom? {
        voice?.let { return it }
        return runCatching {
            if (!comInitialized) {
                Ole32.INSTANCE.CoInitializeEx(null, Ole32.COINIT_APARTMENTTHREADED)
                comInitialized = true
            }
            SapiVoiceCom().also { voice = it }
        }.getOrNull()
    }

    companion object {
        private const val SVS_FLAGS_ASYNC = 1
        private const val SVS_FPURGE_BEFORE_SPEAK = 2
        private const val MAX_SPEECH_CHARS = 4000
    }
}
