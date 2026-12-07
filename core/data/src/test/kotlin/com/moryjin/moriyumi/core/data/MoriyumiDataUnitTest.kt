package com.moryjin.moriyumi.core.data

import com.moryjin.moriyumi.core.model.AiAction
import com.moryjin.moriyumi.core.model.FolderItem
import com.moryjin.moriyumi.core.model.GamificationState
import com.moryjin.moriyumi.core.model.MORIYUMI_STICKERS_POOL
import com.moryjin.moriyumi.core.model.MoriyumiBackupBundle
import com.moryjin.moriyumi.core.model.NoteItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MoriyumiDataUnitTest {

    @Test
    fun gamificationPreservesStreakAndUnlocksStickerAtWordMilestone() {
        val initial = GamificationState(totalXp = 50, totalWords = 30, currentStreak = 3, longestStreak = 3, lastActiveDate = "2026-12-06")
        val (next, sticker) = MoriyumiGamificationEngine.recordWritingSession(
            current = initial,
            addedWords = 25,
            todayKey = "2026-12-07",
            yesterdayKey = "2026-12-06",
            roll = 0.02, // Legendary roll
        )
        assertEquals(4, next.currentStreak)
        assertEquals(4, next.longestStreak)
        assertEquals(55, next.totalWords)
        assertNotNull(sticker)
        assertTrue(next.unlockedStickerIds.contains(sticker?.id))
        assertTrue(next.totalXp > initial.totalXp)
        assertEquals(25, MORIYUMI_STICKERS_POOL.size)
    }

    @Test
    fun offlineSmartAiEngineCleansSummarizesAndConvertsToChecklist() {
        val ai = MoriyumiAiEngine()
        val messy = "  خطة   تطوير   موريومي .  بناء محرر ملاحظات سريع .   إضافة قفل آمن . "
        val improved = ai.processOffline(AiAction.IMPROVE, messy)
        assertFalseContainsDoubleSpace(improved)

        val title = ai.processOffline(AiAction.GENERATE_TITLE, messy)
        assertTrue(title.contains("خطة"))

        val points = ai.processOffline(AiAction.EXTRACT_POINTS, messy)
        assertTrue(points.contains("1.") && points.contains("2."))

        val checklist = ai.processOffline(AiAction.TO_LIST, messy)
        assertTrue(checklist.contains("- [ ]"))
    }

    @Test
    fun backupEngineRoundTripsFullStudioState() {
        val bundle = MoriyumiBackupBundle(
            notes = listOf(NoteItem(id = "n1", title = "ملاحظة اختبار", content = "محتوى كامل")),
            folders = listOf(FolderItem(id = "f1", name = "العمل")),
            gamification = GamificationState(totalXp = 320, currentStreak = 7),
        )
        val raw = MoriyumiBackupEngine.encode(bundle)
        val restored = MoriyumiBackupEngine.decode(raw).getOrThrow()
        assertEquals(1, restored.notes.size)
        assertEquals("ملاحظة اختبار", restored.notes.first().title)
        assertEquals(7, restored.gamification.currentStreak)
    }

    private fun assertFalseContainsDoubleSpace(s: String) {
        assertTrue("Unexpected double spaces in: $s", !s.contains("  "))
    }
}
