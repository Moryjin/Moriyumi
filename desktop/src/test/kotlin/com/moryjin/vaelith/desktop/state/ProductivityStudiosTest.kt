package com.moryjin.vaelith.desktop.state

import com.moryjin.moriyumi.core.data.MoriyumiGamificationEngine
import com.moryjin.moriyumi.core.model.FolderItem
import com.moryjin.moriyumi.core.model.GamificationState
import com.moryjin.moriyumi.core.model.KanbanStatus
import com.moryjin.moriyumi.core.model.NoteItem
import com.moryjin.moriyumi.core.model.TagItem
import com.moryjin.vaelith.desktop.storage.DesktopMarkdownMirrorService
import com.moryjin.vaelith.desktop.storage.DesktopVaultRepository
import com.moryjin.vaelith.desktop.win32.SecretProtector
import com.moryjin.vaelith.desktop.storage.UnlockResult
import com.moryjin.vaelith.desktop.storage.VaelithBackupService
import com.moryjin.vaelith.desktop.storage.VaelithDesktopDatabase
import com.moryjin.vaelith.desktop.storage.VaultKeyManager
import com.moryjin.vaelith.desktop.storage.VaultStorageMode
import com.moryjin.vaelith.desktop.ui.studios.CalendarKanbanLogic
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files
import java.time.LocalDate
import java.time.YearMonth

class ProductivityStudiosTest {

    private class FakeDpapi : SecretProtector {
        override fun protect(plain: ByteArray): ByteArray = plain.map { (it.toInt() xor 0x3A).toByte() }.toByteArray()
        override fun unprotect(blob: ByteArray): ByteArray = blob.map { (it.toInt() xor 0x3A).toByte() }.toByteArray()
    }

    @Test
    fun kanbanStatusTransitionsAndColumnGroupingWorkCleanly() = runBlocking {
        val dir = Files.createTempDirectory("vaelith-prod-kanban")
        val km = VaultKeyManager(dir, VaultStorageMode.STANDARD, FakeDpapi())
        val unlock = km.unlockOrInitialize() as UnlockResult.Success
        val db = VaelithDesktopDatabase(dir.resolve("vaelith.db"), unlock.dbKeyHex)
        val repo = DesktopVaultRepository(dir, db, unlock.secretNoteKey)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val controller = DesktopVaultController(
            repo = repo,
            backupService = VaelithBackupService(repo, km),
            mirrorService = DesktopMarkdownMirrorService(repo),
            tabs = TabsCoordinator(),
            storageMode = VaultStorageMode.STANDARD,
            scope = scope,
        )
        try {
            val n1 = controller.createNewNote()
            controller.setNoteKanbanForId(n1.id, KanbanStatus.IN_PROGRESS)
            assertEquals(KanbanStatus.IN_PROGRESS, repo.getNoteById(n1.id)?.kanbanStatus)

            controller.setNoteKanbanForId(n1.id, KanbanStatus.DONE)
            assertEquals(KanbanStatus.DONE, repo.getNoteById(n1.id)?.kanbanStatus)

            val columns = CalendarKanbanLogic.groupByKanban(repo.activeSummaries.value)
            assertEquals(1, columns[KanbanStatus.DONE]?.size)
            assertEquals(0, columns[KanbanStatus.IDEA]?.size)
        } finally {
            scope.cancel()
            repo.close()
        }
    }

    @Test
    fun calendarMonthGridAndDailyNoteCreationMatchIsoDateKeys() = runBlocking {
        val dir = Files.createTempDirectory("vaelith-prod-calendar")
        val km = VaultKeyManager(dir, VaultStorageMode.STANDARD, FakeDpapi())
        val unlock = km.unlockOrInitialize() as UnlockResult.Success
        val db = VaelithDesktopDatabase(dir.resolve("vaelith.db"), unlock.dbKeyHex)
        val repo = DesktopVaultRepository(dir, db, unlock.secretNoteKey)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val controller = DesktopVaultController(
            repo = repo,
            backupService = VaelithBackupService(repo, km),
            mirrorService = DesktopMarkdownMirrorService(repo),
            tabs = TabsCoordinator(),
            storageMode = VaultStorageMode.STANDARD,
            scope = scope,
        )
        try {
            val targetDate = LocalDate.of(2026, 12, 15)
            val dateKey = CalendarKanbanLogic.toDateKey(targetDate)
            assertEquals("2026-12-15", dateKey)

            val created = controller.openOrCreateDailyNote(dateKey)
            assertEquals("2026-12-15", created.calendarDateKey)

            val reopened = controller.openOrCreateDailyNote(dateKey)
            assertEquals("Opening same date key must reuse existing daily note", created.id, reopened.id)

            val cells = CalendarKanbanLogic.buildMonthCells(YearMonth.of(2026, 12))
            assertTrue(cells.count { it != null } == 31)
            val grouped = CalendarKanbanLogic.groupByDateKey(repo.activeSummaries.value)
            assertEquals(1, grouped["2026-12-15"]?.size)
        } finally {
            scope.cancel()
            repo.close()
        }
    }

    @Test
    fun trashSoftDeleteRestoreEmptyAndFolderTagCrudWorkCleanly() = runBlocking {
        val dir = Files.createTempDirectory("vaelith-prod-trash")
        val km = VaultKeyManager(dir, VaultStorageMode.STANDARD, FakeDpapi())
        val unlock = km.unlockOrInitialize() as UnlockResult.Success
        val db = VaelithDesktopDatabase(dir.resolve("vaelith.db"), unlock.dbKeyHex)
        val repo = DesktopVaultRepository(dir, db, unlock.secretNoteKey)
        try {
            repo.upsertFolder(FolderItem(id = "f1", name = "مشاريع فاليث", colorHex = "#A78BFA"))
            repo.upsertTag(TagItem(id = "t1", name = "هندسة", colorHex = "#5AD9A8"))
            assertEquals(1, repo.folders.value.size)
            assertEquals(1, repo.tags.value.size)

            val note = NoteItem(id = "n_trash", title = "مسودة", content = "محتوى تجريبي", folderId = "f1", tagIds = listOf("t1"))
            repo.upsertNote(note)
            repo.moveToTrash("n_trash")
            assertEquals(0, repo.activeSummaries.value.size)
            assertEquals(1, repo.trashedNotes.value.size)

            repo.restoreFromTrash("n_trash")
            assertEquals(1, repo.activeSummaries.value.size)
            assertEquals(0, repo.trashedNotes.value.size)

            repo.moveToTrash("n_trash")
            repo.emptyTrash()
            assertEquals(0, repo.trashedNotes.value.size)
            assertEquals(null, repo.getNoteById("n_trash"))
        } finally {
            repo.close()
        }
    }

    @Test
    fun gamificationEngineUnlocksMilestoneAndTracksStreak() {
        val (updated, sticker) = MoriyumiGamificationEngine.recordWritingSession(
            current = GamificationState(),
            addedWords = 150,
            todayKey = "2026-12-15",
            yesterdayKey = "2026-12-14",
            roll = 0.25,
        )
        assertEquals(1, updated.currentStreak)
        assertEquals(150, updated.totalWords)
        assertTrue("ms_words_100" in updated.unlockedMilestones)
        assertNotNull(sticker)
        val progressList = MoriyumiGamificationEngine.milestoneProgressList(updated)
        assertTrue(progressList.first { it.def.id == "ms_words_100" }.isUnlocked)
    }
}
