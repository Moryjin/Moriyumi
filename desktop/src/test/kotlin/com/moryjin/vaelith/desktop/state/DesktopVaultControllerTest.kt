package com.moryjin.vaelith.desktop.state

import com.moryjin.moriyumi.core.model.AttachmentType
import com.moryjin.moriyumi.core.model.FolderItem
import com.moryjin.moriyumi.core.model.NoteAttachment
import com.moryjin.moriyumi.core.model.NoteKind
import com.moryjin.moriyumi.core.security.MoriyumiSecurityEngine
import com.moryjin.moriyumi.core.security.MoriyumiSecurityEngine.toHex
import com.moryjin.vaelith.desktop.storage.DesktopMarkdownMirrorService
import com.moryjin.vaelith.desktop.storage.DesktopVaultRepository
import com.moryjin.vaelith.desktop.storage.VaelithBackupService
import com.moryjin.vaelith.desktop.storage.VaelithDesktopDatabase
import com.moryjin.vaelith.desktop.storage.VaultKeyManager
import com.moryjin.vaelith.desktop.storage.VaultStorageMode
import com.moryjin.vaelith.desktop.win32.SecretProtector
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.nio.file.Files
import java.nio.file.Path

class DesktopVaultControllerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private class InMemoryProtector : SecretProtector {
        override fun protect(plain: ByteArray): ByteArray = plain.copyOf()
        override fun unprotect(blob: ByteArray): ByteArray = blob.copyOf()
    }

    private data class Harness(
        val vaultDir: Path,
        val db: VaelithDesktopDatabase,
        val repo: DesktopVaultRepository,
        val tabs: TabsCoordinator,
        val scope: CoroutineScope,
        val controller: DesktopVaultController,
    ) : AutoCloseable {
        override fun close() {
            scope.cancel()
            repo.close()
        }
    }

    private fun createHarness(
        name: String,
        nowProvider: () -> Long = System::currentTimeMillis,
        autoSaveDebounceMs: Long = 700L,
    ): Harness {
        val vaultDir = tempFolder.newFolder(name).toPath()
        val dbKeyHex = MoriyumiSecurityEngine.generateRandomKeyBytes(32).toHex()
        val secretKey = MoriyumiSecurityEngine.generateRandomKeyBytes(32)
        val db = VaelithDesktopDatabase(vaultDir.resolve("vaelith.db"), dbKeyHex)
        val repo = DesktopVaultRepository(vaultDir, db, secretKey)
        val keyManager = VaultKeyManager(vaultDir, VaultStorageMode.STANDARD, InMemoryProtector())
        val backupService = VaelithBackupService(repo, keyManager)
        val mirrorService = DesktopMarkdownMirrorService(repo)
        val tabs = TabsCoordinator()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val controller = DesktopVaultController(
            repo = repo,
            backupService = backupService,
            mirrorService = mirrorService,
            tabs = tabs,
            storageMode = VaultStorageMode.STANDARD,
            scope = scope,
            nowProvider = nowProvider,
            searchDebounceMs = 50L,
            autoSaveDebounceMs = autoSaveDebounceMs,
        )
        return Harness(vaultDir, db, repo, tabs, scope, controller)
    }

    private suspend fun awaitCondition(timeoutMs: Long = 3_000L, predicate: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (predicate()) return
            delay(20L)
        }
        assertTrue("Condition did not become true within ${timeoutMs}ms", predicate())
    }

    @Test
    fun debouncedSearchAndColorFolderFiltersReturnMatchingSummaries() = runBlocking {
        createHarness("search-filters").use { h ->
            val folderA = FolderItem(id = "folder-novel", name = "الرواية", colorHex = "#A78BFA")
            val folderB = FolderItem(id = "folder-research", name = "الأبحاث", colorHex = "#38BDF8")
            h.repo.upsertFolder(folderA)
            h.repo.upsertFolder(folderB)

            val note1 = h.controller.createNewNote(kind = NoteKind.TEXT, folderId = folderA.id)
            h.controller.updateActiveNote {
                it.copy(
                    title = "فصل الشفق",
                    content = "البطل يعبر بوابة الأوبسيديان بحثاً عن المخطوطة المفقودة.",
                    colorHex = "#A78BFA",
                )
            }
            h.controller.saveActiveNoteNow()

            val note2 = h.controller.createNewNote(kind = NoteKind.TEXT, folderId = folderA.id)
            h.controller.updateActiveNote {
                it.copy(
                    title = "ملاحظة جانبية",
                    content = "تفاصيل المدينة القديمة دون ذكر البوابة.",
                    colorHex = "#38BDF8",
                )
            }
            h.controller.saveActiveNoteNow()

            val note3 = h.controller.createNewNote(kind = NoteKind.TEXT, folderId = folderB.id)
            h.controller.updateActiveNote {
                it.copy(
                    title = "بحث تاريخي",
                    content = "دراسة حول المخطوطة المفقودة في المراجع.",
                    colorHex = "#A78BFA",
                )
            }
            h.controller.saveActiveNoteNow()

            // Filter by folder A -> returns note1 & note2
            h.controller.setFolderFilter(folderA.id)
            awaitCondition { h.controller.filteredSummaries.value.map { it.id }.toSet() == setOf(note1.id, note2.id) }

            // Add color filter #A78BFA -> returns only note1
            h.controller.setColorFilter("#A78BFA")
            awaitCondition { h.controller.filteredSummaries.value.map { it.id } == listOf(note1.id) }

            // Clear folder/color and perform debounced full-body search for "المخطوطة المفقودة"
            h.controller.clearFilters()
            h.controller.setSearchQuery("المخطوطة المفقودة")
            awaitCondition { h.controller.filteredSummaries.value.map { it.id }.toSet() == setOf(note1.id, note3.id) }

            // Combine search + folderB -> returns only note3
            h.controller.setFolderFilter(folderB.id)
            awaitCondition { h.controller.filteredSummaries.value.map { it.id } == listOf(note3.id) }
        }
    }

    @Test
    fun checklistAddToggleRemovePersistsAndUpdatesProgress() = runBlocking {
        createHarness("checklist-lifecycle").use { h ->
            val created = h.controller.createNewNote(kind = NoteKind.CHECKLIST)
            h.controller.updateActiveNote { it.copy(title = "مهام الإطلاق") }
            h.controller.saveActiveNoteNow()

            h.controller.addChecklistItem("مراجعة الواجهة العربية")
            h.controller.addChecklistItem("اختبار التشفير")
            h.controller.addChecklistItem("تجهيز الحزمة")

            val itemsAfterAdd = h.controller.activeEditor.value?.note?.checklistItems.orEmpty()
            assertEquals(3, itemsAfterAdd.size)

            // Toggle first item -> done count becomes 1/3 and persists to repository summary
            val firstId = itemsAfterAdd.first().id
            h.controller.toggleChecklistItem(firstId)

            val persistedAfterToggle = h.repo.getNoteById(created.id)
            assertNotNull(persistedAfterToggle)
            assertEquals(1, persistedAfterToggle!!.checklistItems.count { it.isDone })
            assertEquals(3, persistedAfterToggle.checklistItems.size)

            val summaryAfterToggle = h.repo.activeSummaries.value.first { it.id == created.id }
            assertEquals(1, summaryAfterToggle.cachedChecklistDone)
            assertEquals(3, summaryAfterToggle.cachedChecklistTotal)

            // Remove second item -> remaining 2 items (1 done, 1 pending)
            val secondId = itemsAfterAdd[1].id
            h.controller.removeChecklistItem(secondId)

            val persistedAfterRemove = h.repo.getNoteById(created.id)!!
            assertEquals(2, persistedAfterRemove.checklistItems.size)
            assertEquals(1, persistedAfterRemove.checklistItems.count { it.isDone })

            val summaryAfterRemove = h.repo.activeSummaries.value.first { it.id == created.id }
            assertEquals(1, summaryAfterRemove.cachedChecklistDone)
            assertEquals(2, summaryAfterRemove.cachedChecklistTotal)
        }
    }

    @Test
    fun createAndRestoreSnapshotRevertsNoteContentCleanly() = runBlocking {
        createHarness("snapshot-restore").use { h ->
            val note = h.controller.createNewNote(kind = NoteKind.TEXT)
            h.controller.updateActiveNote {
                it.copy(title = "المسودة الأولى", content = "هذا النص الأصلي الذي نريد حفظ لقطة منه.")
            }
            h.controller.saveActiveNoteNow(createSnapshot = true)

            val snapshots = h.controller.activeEditor.value?.snapshots.orEmpty()
            assertEquals(1, snapshots.size)
            val v1Snapshot = snapshots.first()

            // Edit to a new revision
            h.controller.updateActiveNote {
                it.copy(title = "المسودة المعدّلة", content = "نص جديد بالكامل بعد التعديل.")
            }
            h.controller.saveActiveNoteNow(createSnapshot = false)
            assertEquals("المسودة المعدّلة", h.repo.getNoteById(note.id)!!.title)

            // Restore snapshot -> reverts both active editor and persisted DB record
            h.controller.restoreSnapshot(v1Snapshot)

            val session = h.controller.activeEditor.value
            assertNotNull(session)
            assertEquals("المسودة الأولى", session!!.note.title)
            assertEquals("هذا النص الأصلي الذي نريد حفظ لقطة منه.", session.note.content)

            val persisted = h.repo.getNoteById(note.id)!!
            assertEquals("المسودة الأولى", persisted.title)
            assertEquals("هذا النص الأصلي الذي نريد حفظ لقطة منه.", persisted.content)
        }
    }

    @Test
    fun timeCapsuleEnforcesLockUntilUnlockTimestampPasses() = runBlocking {
        var currentNow = 1_750_000_000_000L
        createHarness("time-capsule", nowProvider = { currentNow }).use { h ->
            val note = h.controller.createNewNote(kind = NoteKind.TEXT)
            h.controller.updateActiveNote {
                it.copy(title = "رسالة إلى المستقبل", content = "لا تفتح قبل الموعد المحدد.")
            }
            h.controller.saveActiveNoteNow()

            val unlockAt = currentNow + 3_600_000L
            h.controller.setTimeCapsule(unlockAt)

            // Re-open before unlock time -> locked!
            h.controller.openNote(note.id)
            val lockedSession = h.controller.activeEditor.value
            assertNotNull(lockedSession)
            assertTrue("Time capsule must be locked prior to unlockAtMs", lockedSession!!.isTimeCapsuleLocked)

            // Editing while time-capsule locked must be blocked
            h.controller.updateActiveNote { it.copy(content = "محاولة تعديل غير مسموحة") }
            assertEquals("لا تفتح قبل الموعد المحدد.", h.controller.activeEditor.value!!.note.content)

            // Advance clock past unlockAt -> opening reveals note unlocked!
            currentNow = unlockAt + 1_000L
            h.controller.openNote(note.id)
            val unlockedSession = h.controller.activeEditor.value!!
            assertFalse("Time capsule must unlock once timestamp passes", unlockedSession.isTimeCapsuleLocked)
            assertEquals("لا تفتح قبل الموعد المحدد.", unlockedSession.note.content)
        }
    }

    @Test
    fun secretLockEncryptsNoteAndUnlockSecretRevealsBody() = runBlocking {
        createHarness("secret-lock").use { h ->
            val note = h.controller.createNewNote(kind = NoteKind.TEXT)
            h.controller.updateActiveNote {
                it.copy(title = "مذكرة شديدة الخصوصية", content = "أسرار المشروع السرية جداً")
            }
            h.controller.saveActiveNoteNow(createSnapshot = true)

            // Enable secret lock
            h.controller.toggleSecretLock()

            // Active editor & default repo fetch must hide plaintext
            val lockedSession = h.controller.activeEditor.value!!
            assertTrue(lockedSession.note.isSecretLocked)
            assertTrue(lockedSession.note.isLockedContentUnavailable)
            assertEquals("", lockedSession.note.content)

            val lockedFromDb = h.repo.getNoteById(note.id, unlockSecret = false)!!
            assertTrue(lockedFromDb.isSecretLocked)
            assertTrue(lockedFromDb.isLockedContentUnavailable)
            assertEquals("", lockedFromDb.content)
            assertTrue("SEC-03 must purge plaintext snapshots", h.repo.getSnapshotsForNote(note.id).isEmpty())

            // Re-open with unlockSecret = true -> decrypts & reveals full body
            h.controller.openNote(note.id, unlockSecret = true)
            val revealedSession = h.controller.activeEditor.value!!
            assertTrue(revealedSession.note.isSecretLocked)
            assertFalse(revealedSession.note.isLockedContentUnavailable)
            assertEquals("مذكرة شديدة الخصوصية", revealedSession.note.title)
            assertEquals("أسرار المشروع السرية جداً", revealedSession.note.content)
        }
    }

    @Test
    fun missingAndroidContentUriDetectedAndRelinkedCleanly() = runBlocking {
        createHarness("missing-android-uri").use { h ->
            val note = h.controller.createNewNote(kind = NoteKind.TEXT)
            val missingAttachment = NoteAttachment(
                id = "att-android-1",
                type = AttachmentType.IMAGE,
                name = "diagram_from_phone.png",
                uri = "content://com.android.providers.media.documents/document/image%3A4021",
                sizeBytes = 12_345L,
            )
            val missingInternalPath = NoteAttachment(
                id = "att-android-2",
                type = AttachmentType.PDF,
                name = "paper.pdf",
                uri = "/data/user/0/com.moryjin.moriyumi/files/attachments/paper.pdf",
                sizeBytes = 98_765L,
            )
            h.controller.updateActiveNote {
                it.copy(
                    title = "ملاحظة مستوردة من أندرويد",
                    attachments = listOf(missingAttachment, missingInternalPath),
                )
            }
            h.controller.saveActiveNoteNow()

            // Both Android URIs must be reported cleanly as unavailable without crashing
            assertFalse(h.controller.isAttachmentAvailable(missingAttachment.uri))
            assertFalse(h.controller.isAttachmentAvailable(missingInternalPath.uri))

            // Relink missing attachment to a real local file on Windows
            val localPng = tempFolder.newFile("relinked_diagram.png").toPath()
            Files.write(localPng, byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A))

            h.controller.relinkAttachment(missingAttachment.id, localPng)

            val updatedAttachments = h.controller.activeEditor.value!!.note.attachments
            val relinked = updatedAttachments.first { it.id == missingAttachment.id }
            assertTrue(
                "Relinked attachment must resolve as locally available",
                h.controller.isAttachmentAvailable(relinked.uri),
            )
            assertEquals("relinked_diagram.png", relinked.name)
            assertEquals(8L, relinked.sizeBytes)

            // Verify persisted in encrypted DB as well
            val persistedAtt = h.repo.getNoteById(note.id)!!.attachments.first { it.id == missingAttachment.id }
            assertTrue(h.controller.isAttachmentAvailable(persistedAtt.uri))
        }
    }

    @Test
    fun compileFolderIntoBookNoteProducesCombinedBookViaBookCompilerEngine() = runBlocking {
        createHarness("book-compiler").use { h ->
            val folder = FolderItem(id = "folder-book", name = "ثلاثية فاليث", colorHex = "#F5C469")
            h.repo.upsertFolder(folder)

            val ch1 = h.controller.createNewNote(kind = NoteKind.TEXT, folderId = folder.id)
            h.controller.updateActiveNote {
                it.copy(
                    title = "البداية",
                    content = "في ليلة سكون عميق بدأت الرحلة.",
                    createdAtMs = 1_700_000_001_000L,
                )
            }
            h.controller.saveActiveNoteNow()

            val ch2 = h.controller.createNewNote(kind = NoteKind.TEXT, folderId = folder.id)
            h.controller.updateActiveNote {
                it.copy(
                    title = "العبور",
                    content = "تجاوز الأبطال السديم نحو القصر البلوري.",
                    createdAtMs = 1_700_000_002_000L,
                )
            }
            h.controller.saveActiveNoteNow()

            val compiled = h.controller.compileFolderIntoBookNote(
                folderId = folder.id,
                bookTitle = "حكاية فاليث الكاملة",
            )

            assertEquals("حكاية فاليث الكاملة", compiled.title)
            assertEquals(folder.id, compiled.folderId)
            assertTrue(compiled.content.contains("# حكاية فاليث الكاملة"))
            assertTrue(compiled.content.contains("## فهرس الفصول"))
            assertTrue(compiled.content.contains("## الفصل 1: البداية"))
            assertTrue(compiled.content.contains("في ليلة سكون عميق بدأت الرحلة."))
            assertTrue(compiled.content.contains("## الفصل 2: العبور"))
            assertTrue(compiled.content.contains("تجاوز الأبطال السديم نحو القصر البلوري."))

            // Compiled book note is persisted and active in editor
            assertNotNull(h.repo.getNoteById(compiled.id))
            assertEquals(compiled.id, h.controller.activeEditor.value?.note?.id)
            assertTrue(ch1.id != compiled.id && ch2.id != compiled.id)
        }
    }

    @Test
    fun pendingAutoSaveNeverRevertsSecretLockedNoteToPlaintext() = runBlocking {
        createHarness("autosave-secret-race", autoSaveDebounceMs = 30L).use { h ->
            val note = h.controller.createNewNote(kind = NoteKind.TEXT)
            // Trigger rapid edits that schedule auto-save, then immediately lock
            repeat(5) { idx ->
                h.controller.updateActiveNote {
                    it.copy(
                        title = "سرّ شديد الحساسية $idx",
                        content = "بيانات سرّية يجب ألا تعود أبداً كنص صريح بعد القفل ($idx)",
                    )
                }
            }
            h.controller.toggleSecretLock()

            // Wait well past auto-save debounce so any leaked auto-save coroutine would fire
            delay(200L)

            val lockedSession = h.controller.activeEditor.value!!
            assertTrue(lockedSession.note.isSecretLocked)
            assertTrue(lockedSession.note.isLockedContentUnavailable)
            assertEquals("", lockedSession.note.title)
            assertEquals("", lockedSession.note.content)

            val lockedInDb = h.repo.getNoteById(note.id, unlockSecret = false)!!
            assertTrue(lockedInDb.isSecretLocked)
            assertTrue(lockedInDb.isLockedContentUnavailable)
            assertEquals("", lockedInDb.title)
            assertEquals("", lockedInDb.content)

            // Unlocking must still decrypt the latest content intact
            val unlockedInDb = h.repo.getNoteById(note.id, unlockSecret = true)!!
            assertEquals("سرّ شديد الحساسية 4", unlockedInDb.title)
            assertTrue(unlockedInDb.content.contains("بيانات سرّية"))
        }
    }

    @Test
    fun timeCapsuleBlocksExportAndSnapshotRestoreUntilUnlockPasses() = runBlocking {
        var currentNow = 1_760_000_000_000L
        createHarness("time-capsule-enforcement", nowProvider = { currentNow }).use { h ->
            val note = h.controller.createNewNote(kind = NoteKind.TEXT)
            h.controller.updateActiveNote {
                it.copy(title = "النسخة الأولى", content = "محتوى النسخة الأولى")
            }
            h.controller.saveActiveNoteNow(createSnapshot = true)
            val snap = h.controller.activeEditor.value!!.snapshots.first()

            h.controller.updateActiveNote {
                it.copy(title = "النسخة المقفلة", content = "رسالة داخل الكبسولة")
            }
            h.controller.saveActiveNoteNow(createSnapshot = false)

            val unlockAt = currentNow + 3_600_000L
            h.controller.setTimeCapsule(unlockAt)
            assertTrue(h.controller.activeEditor.value!!.isTimeCapsuleLocked)

            val mdTarget = tempFolder.root.toPath().resolve("blocked-capsule.md")
            val docxTarget = tempFolder.root.toPath().resolve("blocked-capsule.docx")

            // Markdown export, DOCX export, and snapshot restore MUST be blocked while locked
            assertTrue(runCatching { h.controller.exportActiveNoteMarkdown(mdTarget) }.isFailure)
            assertTrue(runCatching { h.controller.exportActiveNoteDocx(docxTarget) }.isFailure)
            assertTrue(runCatching { h.controller.restoreSnapshot(snap) }.isFailure)
            assertFalse("Blocked Markdown export must not create file", Files.exists(mdTarget))
            assertFalse("Blocked DOCX export must not create file", Files.exists(docxTarget))
            assertEquals("النسخة المقفلة", h.repo.getNoteById(note.id)!!.title)

            // Advance clock past unlockAt and reopen -> export & restore now succeed
            currentNow = unlockAt + 5_000L
            h.controller.openNote(note.id)
            assertFalse(h.controller.activeEditor.value!!.isTimeCapsuleLocked)

            h.controller.exportActiveNoteMarkdown(mdTarget)
            assertTrue(Files.isRegularFile(mdTarget))
            h.controller.restoreSnapshot(snap)
            assertEquals("النسخة الأولى", h.repo.getNoteById(note.id)!!.title)
        }
    }

    @Test
    fun relinkPdfAttachmentUpdatesSourcePdfUriAndResolvesRelativeVaultPaths() = runBlocking {
        createHarness("pdf-relink-and-relative-paths").use { h ->
            val oldPdfUri = "content://com.android.providers.downloads.documents/document/raw%3Abook.pdf"
            val missingPdf = NoteAttachment(
                id = "att-pdf-1",
                type = AttachmentType.PDF,
                name = "reference.pdf",
                uri = oldPdfUri,
                sizeBytes = 55_000L,
            )
            val note = h.controller.createNewNote(kind = NoteKind.TEXT)
            h.controller.updateActiveNote {
                it.copy(
                    title = "ملاحظة مرتبطة بملف PDF",
                    attachments = listOf(missingPdf),
                    sourcePdfUri = oldPdfUri,
                )
            }
            h.controller.saveActiveNoteNow()

            assertNull(h.controller.resolveAttachmentPath(oldPdfUri))

            val localPdf = tempFolder.newFile("local_reference.pdf").toPath()
            Files.write(localPdf, "%PDF-1.4\n%%EOF\n".toByteArray(Charsets.US_ASCII))

            h.controller.relinkAttachment(missingPdf.id, localPdf)

            val updatedNote = h.controller.activeEditor.value!!.note
            val relinked = updatedNote.attachments.first { it.id == missingPdf.id }
            assertEquals(relinked.uri, updatedNote.sourcePdfUri)
            assertEquals(relinked.uri, h.repo.getNoteById(note.id)!!.sourcePdfUri)
            assertNotNull(h.controller.resolveAttachmentPath(relinked.uri))

            // Relative vault path resolution (inside vaultDir/attachments/) + traversal guard
            val attachmentsDir = h.vaultDir.resolve("attachments")
            Files.createDirectories(attachmentsDir)
            val relFile = attachmentsDir.resolve("sample_relative.png")
            Files.write(relFile, byteArrayOf(1, 2, 3, 4))

            assertTrue(h.controller.isAttachmentAvailable("attachments/sample_relative.png"))
            assertEquals(relFile.toAbsolutePath().normalize(), h.controller.resolveAttachmentPath("attachments/sample_relative.png"))
            assertEquals(relFile.toAbsolutePath().normalize(), h.controller.resolveAttachmentPath("sample_relative.png"))
            assertNull(h.controller.resolveAttachmentPath("../outside.txt"))
        }
    }

    @Test
    fun importDroppedCorruptOrLockedFilesSurfacesStatusMessageWithoutThrowing() = runBlocking {
        createHarness("drop-error-handling").use { h ->
            // 1. Corrupt .docx file should not throw and should surface Arabic status error
            val corruptDocx = tempFolder.newFile("corrupt.docx").toPath()
            Files.writeString(corruptDocx, "NOT A VALID ZIP DOCX FILE", Charsets.UTF_8)

            h.controller.importDroppedFiles(listOf(corruptDocx))
            val docxError = h.controller.statusMessage.value
            assertNotNull("Corrupt DOCX import must surface status message", docxError)
            assertTrue(docxError!!.contains("Word"))

            // 2. Dropping image onto a secret-locked note should fail cleanly with status message
            val note = h.controller.createNewNote(kind = NoteKind.TEXT)
            h.controller.updateActiveNote { it.copy(title = "سرّي", content = "محتوى") }
            h.controller.saveActiveNoteNow()
            h.controller.toggleSecretLock()
            h.controller.clearStatusMessage()

            val sampleImg = tempFolder.newFile("drop.png").toPath()
            Files.write(sampleImg, byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47))

            h.controller.importDroppedFiles(listOf(sampleImg))
            val lockedErr = h.controller.statusMessage.value
            assertNotNull("Locked-note drop must surface status message", lockedErr)
            assertTrue(h.repo.getNoteById(note.id, unlockSecret = false)!!.isSecretLocked)
        }
    }
}
