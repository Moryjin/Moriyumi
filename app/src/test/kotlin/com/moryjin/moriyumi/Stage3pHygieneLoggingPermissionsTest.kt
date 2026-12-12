package com.moryjin.moriyumi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

/**
 * Stage 3P (P3-08, P3-09, P3-10) regression guard:
 * - Temp export cache cleanup deletes stale files while preserving active ones.
 * - Sensitive clipboard flag (EXTRA_IS_SENSITIVE) when copying recovery key.
 * - Zero android.util.Log calls in production sources + R8 -assumenosideeffects rule in proguard-rules.pro.
 * - Runtime rationale dialog before requesting RECORD_AUDIO.
 */
class Stage3pHygieneLoggingPermissionsTest {

    private fun repoRoot(): File {
        var dir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        repeat(4) {
            if (File(dir, "settings.gradle.kts").exists()) return dir
            dir = dir.parentFile ?: return dir
        }
        return dir
    }

    @Test
    fun proguardStripsVerboseDebugInfoLogsAndNoSensitiveLogsInSource() {
        val root = repoRoot()
        val proguard = File(root, "app/proguard-rules.pro").readText()
        assertTrue("proguard-rules.pro must strip Log.v/d/i via -assumenosideeffects", proguard.contains("-assumenosideeffects"))
        assertTrue("proguard-rules.pro must target android.util.Log", proguard.contains("class android.util.Log"))

        val offenders = mutableListOf<String>()
        listOf("app/src/main", "core/database/src/main", "core/data/src/main", "core/security/src/main")
            .map { File(root, it) }
            .filter { it.exists() }
            .forEach { src ->
                src.walkTopDown()
                    .filter { it.isFile && it.extension == "kt" }
                    .forEach { file ->
                        val text = file.readText()
                        if (text.contains("android.util.Log")) {
                            offenders += file.relativeTo(root).path
                        }
                    }
            }
        assertTrue("No production Kotlin file should call android.util.Log directly: $offenders", offenders.isEmpty())
    }

    @Test
    fun recoveryKeyClipboardMarksExtraIsSensitiveAndStartupCleansExports() {
        val root = repoRoot()
        val settingsUi = File(
            root,
            "app/src/main/kotlin/com/moryjin/moriyumi/ui/screens/SettingsVaultAndOrganizeScreens.kt",
        ).readText()
        assertTrue(
            "Recovery key copy must mark ClipDescription.EXTRA_IS_SENSITIVE",
            settingsUi.contains("EXTRA_IS_SENSITIVE"),
        )
        val mainActivity = File(root, "app/src/main/kotlin/com/moryjin/moriyumi/MainActivity.kt").readText()
        assertTrue(
            "MainActivity must schedule temporary export cache cleanup on startup",
            mainActivity.contains("cleanupStaleExportCache"),
        )

        val sandbox = Files.createTempDirectory("vaelith_cache_clean").toFile()
        try {
            val exportsDir = File(sandbox, "exports").apply { mkdirs() }
            val nowMs = 1_000_000_000L
            val staleFile = File(exportsDir, "old_backup.json").apply {
                writeText("{}")
                setLastModified(nowMs - 20L * 60L * 1000L) // 20 min old
            }
            val freshFile = File(exportsDir, "fresh_card.png").apply {
                writeText("png")
                setLastModified(nowMs - 60L * 1000L) // 1 min old
            }

            val removed = MoriyumiNoteTools.cleanupStaleExportCache(
                cacheDir = sandbox,
                maxAgeMs = 10L * 60L * 1000L,
                nowMs = nowMs,
            )
            assertEquals(1, removed)
            assertFalse("Stale temp export must be deleted", staleFile.exists())
            assertTrue("Active recent export must remain during share", freshFile.exists())

            val removedAll = MoriyumiNoteTools.cleanupStaleExportCache(cacheDir = sandbox, maxAgeMs = 0L, nowMs = nowMs)
            assertEquals(1, removedAll)
            assertFalse("Force cleanup must delete remaining export", freshFile.exists())
        } finally {
            sandbox.deleteRecursively()
        }
    }

    @Test
    fun editorShowsRuntimeRationaleBeforeRecordAudioPermission() {
        val editor = File(
            repoRoot(),
            "app/src/main/kotlin/com/moryjin/moriyumi/ui/screens/NotesAndEditorScreens.kt",
        ).readText()
        assertTrue(
            "NotesAndEditorScreens must present an explicit rationale before requesting RECORD_AUDIO",
            editor.contains("showAudioPermissionRationale"),
        )
    }
}
