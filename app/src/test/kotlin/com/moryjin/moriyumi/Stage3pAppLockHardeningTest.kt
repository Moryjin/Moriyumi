package com.moryjin.moriyumi

import com.moryjin.moriyumi.core.model.NoteItem
import com.moryjin.moriyumi.core.security.MoriyumiSecurityEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Stage 3P (P3-01, P3-02, P3-03) regression guard:
 * - Zero FLAG_SECURE anywhere in production sources (screenshots stay allowed).
 * - Recents preview hidden via setRecentsScreenshotEnabled on API 33+ when locked.
 * - ACTION_SCREEN_OFF registered to lock immediately on screen off.
 * - Monotonic elapsedRealtime PIN lockout resists forward/backward wall-clock tampering.
 * - Widgets and reminder notifications redact normal notes when app lock (securityEnabled) is ON.
 */
class Stage3pAppLockHardeningTest {

    private fun repoRoot(): File {
        var dir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        repeat(4) {
            if (File(dir, "settings.gradle.kts").exists()) return dir
            dir = dir.parentFile ?: return dir
        }
        return dir
    }

    @Test
    fun noFlagSecureAnywhereInMainSources() {
        val root = repoRoot()
        val sourceRoots = listOf(
            File(root, "app/src/main"),
            File(root, "core/ui/src/main"),
            File(root, "core/database/src/main"),
            File(root, "core/data/src/main"),
            File(root, "core/security/src/main"),
            File(root, "core/model/src/main"),
        )
        val offenders = mutableListOf<String>()
        sourceRoots.filter { it.exists() }.forEach { srcRoot ->
            srcRoot.walkTopDown()
                .filter { it.isFile && (it.extension == "kt" || it.extension == "java" || it.extension == "xml") }
                .forEach { file ->
                    val text = file.readText()
                    if (text.contains("FLAG_SECURE")) {
                        offenders += file.relativeTo(root).path
                    }
                }
        }
        assertTrue(
            "FLAG_SECURE is forbidden (screenshots must stay allowed), found in: $offenders",
            offenders.isEmpty(),
        )
    }

    @Test
    fun mainActivityUsesSetRecentsScreenshotEnabledAndScreenOffReceiver() {
        val mainActivity = File(repoRoot(), "app/src/main/kotlin/com/moryjin/moriyumi/MainActivity.kt").readText()
        assertTrue(
            "MainActivity must hide recents preview via setRecentsScreenshotEnabled on API 33+",
            mainActivity.contains("setRecentsScreenshotEnabled"),
        )
        assertTrue(
            "MainActivity must lock on Intent.ACTION_SCREEN_OFF",
            mainActivity.contains("ACTION_SCREEN_OFF"),
        )
        assertFalse(
            "MainActivity must not reference FLAG_SECURE",
            mainActivity.contains("FLAG_SECURE"),
        )
    }

    @Test
    fun monotonicLockoutResistsWallClockTamperingAndSupportsReboot() {
        // 5 failed attempts -> 30,000 ms lockout set at wall=1_000_000, elapsed=500_000
        val fails = 5
        val untilWall = 1_030_000L
        val untilElapsed = 530_000L

        // 1) Normal 10s elapsed -> 20s remaining
        assertEquals(
            20_000L,
            MoriyumiSecurityEngine.computeEffectiveLockoutRemainingMs(
                failedAttempts = fails,
                lockoutUntilWallMs = untilWall,
                lockoutUntilElapsedMs = untilElapsed,
                nowWallMs = 1_010_000L,
                nowElapsedMs = 510_000L,
            ),
        )

        // 2) User jumps wall clock forward +2 hours to bypass lockout -> monotonic clock still enforces 20s!
        assertEquals(
            20_000L,
            MoriyumiSecurityEngine.computeEffectiveLockoutRemainingMs(
                failedAttempts = fails,
                lockoutUntilWallMs = untilWall,
                lockoutUntilElapsedMs = untilElapsed,
                nowWallMs = 1_000_000L + 7_200_000L,
                nowElapsedMs = 510_000L,
            ),
        )

        // 3) User jumps wall clock backward -1 year, 35s real elapsed -> unlocked (0ms), not permanently locked!
        assertEquals(
            0L,
            MoriyumiSecurityEngine.computeEffectiveLockoutRemainingMs(
                failedAttempts = fails,
                lockoutUntilWallMs = untilWall,
                lockoutUntilElapsedMs = untilElapsed,
                nowWallMs = 100L,
                nowElapsedMs = 535_000L,
            ),
        )

        // 4) Device rebooted 10s into lockout (elapsed reset to 15_000 < startedElapsed 500_000) -> wall fallback 20s
        assertEquals(
            20_000L,
            MoriyumiSecurityEngine.computeEffectiveLockoutRemainingMs(
                failedAttempts = fails,
                lockoutUntilWallMs = untilWall,
                lockoutUntilElapsedMs = untilElapsed,
                nowWallMs = 1_010_000L,
                nowElapsedMs = 15_000L,
            ),
        )
    }

    @Test
    fun notificationsAndWidgetsRedactNormalNotesWhenAppLockEnabled() {
        val sampleNote = NoteItem(
            id = "note-normal-42",
            title = "Bank Account Plan",
            content = "Transfer 5000 on Monday morning",
            isPinned = true,
            isSecretLocked = false,
            createdAtMs = 1000L,
            updatedAtMs = 1000L,
        )

        // Reminder notification redacted when app lock ON
        val (remTitleLocked, remBodyLocked) = NotificationRedactor.buildReminderContent(
            note = sampleNote,
            nowMs = 2000L,
            appLockEnabled = true,
        )
        assertFalse(remTitleLocked.contains("Bank"))
        assertFalse(remBodyLocked.contains("5000"))
        assertEquals(NotificationRedactor.LOCKED_REMINDER_TITLE, remTitleLocked)

        // Status bar pin redacted when app lock ON
        val (pinTitleLocked, pinBodyLocked) = NotificationRedactor.buildStatusBarPinContent(
            note = sampleNote,
            nowMs = 2000L,
            appLockEnabled = true,
        )
        assertFalse(pinTitleLocked.contains("Bank"))
        assertFalse(pinBodyLocked.contains("5000"))
        assertEquals(NotificationRedactor.LOCKED_PIN_TITLE, pinTitleLocked)

        // Sticky widget payload redacted when app lock ON
        val stickyLocked = WidgetRedactor.buildStickyWidgetPayload(listOf(sampleNote), appLockEnabled = true)
        assertNotNull(stickyLocked)
        assertTrue(stickyLocked!!.isRedacted)
        assertNull(stickyLocked.noteId)
        assertFalse(stickyLocked.title.contains("Bank"))
        assertFalse(stickyLocked.body.contains("5000"))

        // When app lock OFF and note is not secret, normal content renders
        val stickyUnlocked = WidgetRedactor.buildStickyWidgetPayload(listOf(sampleNote), appLockEnabled = false)
        assertNotNull(stickyUnlocked)
        assertFalse(stickyUnlocked!!.isRedacted)
        assertEquals("note-normal-42", stickyUnlocked.noteId)
        assertTrue(stickyUnlocked.title.contains("Bank"))
    }
}
