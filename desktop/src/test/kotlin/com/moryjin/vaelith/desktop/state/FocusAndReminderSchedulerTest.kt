package com.moryjin.vaelith.desktop.state

import com.moryjin.moriyumi.core.model.NoteItem
import com.moryjin.moriyumi.core.model.ReminderRepeat
import com.moryjin.moriyumi.core.security.MoriyumiSecurityEngine
import com.moryjin.moriyumi.core.security.MoriyumiSecurityEngine.toHex
import com.moryjin.vaelith.desktop.app.SingleInstanceBridge
import com.moryjin.vaelith.desktop.app.extractMoriPathFromArgs
import com.moryjin.vaelith.desktop.storage.DesktopAppSettings
import com.moryjin.vaelith.desktop.storage.DesktopMarkdownMirrorService
import com.moryjin.vaelith.desktop.storage.DesktopVaultRepository
import com.moryjin.vaelith.desktop.storage.VaelithBackupService
import com.moryjin.vaelith.desktop.storage.VaelithDesktopDatabase
import com.moryjin.vaelith.desktop.storage.VaultKeyManager
import com.moryjin.vaelith.desktop.storage.VaultStorageMode
import com.moryjin.vaelith.desktop.win32.SecretProtector
import com.moryjin.vaelith.desktop.win32.WindowsStartupRegistry
import com.moryjin.vaelith.desktop.win32.WindowsTrayAndToast
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.Socket
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

@OptIn(ExperimentalCoroutinesApi::class)
class FocusAndReminderSchedulerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun openRepo(name: String): DesktopVaultRepository {
        val vaultDir = tempFolder.newFolder(name).toPath()
        val dbKeyHex = MoriyumiSecurityEngine.generateRandomKeyBytes(32).toHex()
        val secretKey = MoriyumiSecurityEngine.generateRandomKeyBytes(32)
        val db = VaelithDesktopDatabase(vaultDir.resolve("vaelith.db"), dbKeyHex)
        return DesktopVaultRepository(vaultDir, db, secretKey)
    }

    @Test
    fun dueReminderFiresAndClearsWhenRepeatIsNone() = runTest {
        openRepo("due-none").use { repo ->
            val now = AtomicLong(1_760_000_000_000L)
            val note = NoteItem(
                id = "note-due-once",
                title = "اجتماع مراجعة فاليث",
                content = "تفاصيل الجلسة",
                reminderAtMs = now.get() - 5_000L,
                reminderRepeat = ReminderRepeat.NONE,
                createdAtMs = now.get() - 60_000L,
                updatedAtMs = now.get() - 60_000L,
            )
            repo.upsertNote(note)

            val fired = CopyOnWriteArrayList<DueReminderEvent>()
            val scheduler = FocusAndReminderScheduler(
                repo = repo,
                scope = backgroundScope,
                nowMs = { now.get() },
                onReminderDue = { fired.add(it) },
            )

            scheduler.use {
                val events = it.checkDueRemindersOnce()
                assertEquals(1, events.size)
                assertEquals(1, fired.size)
                assertEquals("note-due-once", events.first().noteId)
                assertEquals("اجتماع مراجعة فاليث", events.first().title)
                assertEquals(note.reminderAtMs, events.first().scheduledAtMs)
                assertEquals(ReminderRepeat.NONE, events.first().repeat)

                val persisted = repo.getNoteById("note-due-once")
                assertNotNull(persisted)
                assertNull("One-shot reminder should be cleared after firing", persisted!!.reminderAtMs)

                // Re-running should not fire again
                val secondPass = it.checkDueRemindersOnce()
                assertTrue(secondPass.isEmpty())
                assertEquals(1, fired.size)
            }
        }
    }

    @Test
    fun dailyReminderReschedulesPlus24HoursAndWeeklyPlus7Days() = runTest {
        openRepo("due-repeat").use { repo ->
            val baseTime = 1_760_100_000_000L
            val dailyNote = NoteItem(
                id = "note-daily",
                title = "تذكير يومي للكتابة",
                content = "اكتب 500 كلمة",
                reminderAtMs = baseTime,
                reminderRepeat = ReminderRepeat.DAILY,
                createdAtMs = baseTime - 10_000L,
                updatedAtMs = baseTime - 10_000L,
            )
            val weeklyNote = NoteItem(
                id = "note-weekly",
                title = "مراجعة أسبوعية للخزنة",
                content = "نسخة احتياطية .mori",
                reminderAtMs = baseTime - 1_000L,
                reminderRepeat = ReminderRepeat.WEEKLY,
                createdAtMs = baseTime - 10_000L,
                updatedAtMs = baseTime - 10_000L,
            )
            repo.upsertNote(dailyNote)
            repo.upsertNote(weeklyNote)

            val fired = CopyOnWriteArrayList<DueReminderEvent>()
            val scheduler = FocusAndReminderScheduler(
                repo = repo,
                scope = backgroundScope,
                nowMs = { baseTime },
                onReminderDue = { fired.add(it) },
            )

            scheduler.use {
                val events = it.checkDueRemindersOnce()
                assertEquals(2, events.size)
                assertEquals(setOf("note-daily", "note-weekly"), fired.map { e -> e.noteId }.toSet())

                val updatedDaily = repo.getNoteById("note-daily")!!
                val updatedWeekly = repo.getNoteById("note-weekly")!!

                assertEquals(baseTime + 86_400_000L, updatedDaily.reminderAtMs)
                assertEquals(ReminderRepeat.DAILY, updatedDaily.reminderRepeat)

                assertEquals((baseTime - 1_000L) + 604_800_000L, updatedWeekly.reminderAtMs)
                assertEquals(ReminderRepeat.WEEKLY, updatedWeekly.reminderRepeat)

                // Immediately checking again at baseTime should not re-fire
                assertTrue(it.checkDueRemindersOnce().isEmpty())
            }
        }
    }

    @Test
    fun futureAndTrashedRemindersDoNotFire() = runTest {
        openRepo("future-trashed").use { repo ->
            val now = 1_760_200_000_000L
            val futureNote = NoteItem(
                id = "note-future",
                title = "تذكير مستقبلي",
                content = "بعد ساعة",
                reminderAtMs = now + 3_600_000L,
                reminderRepeat = ReminderRepeat.NONE,
                createdAtMs = now - 10_000L,
                updatedAtMs = now - 10_000L,
            )
            val trashedDueNote = NoteItem(
                id = "note-trashed-due",
                title = "ملاحظة في السلة",
                content = "لا يجب أن تطلق تذكيراً",
                reminderAtMs = now - 30_000L,
                reminderRepeat = ReminderRepeat.DAILY,
                createdAtMs = now - 60_000L,
                updatedAtMs = now - 60_000L,
            )
            val noReminderNote = NoteItem(
                id = "note-plain",
                title = "ملاحظة عادية",
                content = "بدون تذكير",
                reminderAtMs = null,
                createdAtMs = now - 10_000L,
                updatedAtMs = now - 10_000L,
            )
            repo.upsertNote(futureNote)
            repo.upsertNote(trashedDueNote)
            repo.moveToTrash(trashedDueNote.id)
            repo.upsertNote(noReminderNote)

            val fired = CopyOnWriteArrayList<DueReminderEvent>()
            val scheduler = FocusAndReminderScheduler(
                repo = repo,
                scope = backgroundScope,
                nowMs = { now },
                onReminderDue = { fired.add(it) },
            )

            scheduler.use {
                val events = it.checkDueRemindersOnce()
                assertTrue("Future, trashed, and non-reminder notes must not fire", events.isEmpty())
                assertTrue(fired.isEmpty())

                // Future reminder remains intact
                assertEquals(now + 3_600_000L, repo.getNoteById("note-future")?.reminderAtMs)
            }
        }
    }

    @Test
    fun focusTimerCountdownAndCompletionCallbackWorkCleanly() = runTest {
        openRepo("focus-timer").use { repo ->
            val completedCount = AtomicInteger(0)
            val lastSessionNumber = AtomicInteger(0)

            val scheduler = FocusAndReminderScheduler(
                repo = repo,
                scope = backgroundScope,
                nowMs = { 1_760_300_000_000L },
                onReminderDue = {},
                onFocusComplete = { totalCompleted ->
                    completedCount.incrementAndGet()
                    lastSessionNumber.set(totalCompleted)
                },
            )

            scheduler.use {
                assertNull("Idle default focus timer should not show active countdown", it.formattedCountdown())

                it.setFocusMinutes(1)
                assertEquals(60, it.focusState.value.totalSeconds)
                assertEquals(60, it.focusState.value.remainingSeconds)
                assertFalse(it.focusState.value.isRunning)

                it.startLoop()
                it.startFocus()
                assertTrue(it.focusState.value.isRunning)
                assertEquals("01:00", it.formattedCountdown())

                advanceTimeBy(1_000L)
                runCurrent()
                assertEquals(59, it.focusState.value.remainingSeconds)
                assertEquals("00:59", it.formattedCountdown())

                // Pause stops countdown
                it.pauseFocus()
                assertFalse(it.focusState.value.isRunning)
                assertEquals("00:59", it.formattedCountdown())
                advanceTimeBy(5_000L)
                runCurrent()
                assertEquals(59, it.focusState.value.remainingSeconds)

                // Resume and finish full session
                it.startFocus()
                advanceTimeBy(59_000L)
                runCurrent()

                assertFalse(it.focusState.value.isRunning)
                assertEquals(0, it.focusState.value.remainingSeconds)
                assertEquals(1, it.focusState.value.completedSessions)
                assertEquals(1, completedCount.get())
                assertEquals(1, lastSessionNumber.get())
                assertNull("Completed idle timer should clear countdown badge", it.formattedCountdown())

                // Reset restores full duration while keeping completed session counter
                it.resetFocus()
                assertEquals(60, it.focusState.value.remainingSeconds)
                assertEquals(1, it.focusState.value.completedSessions)
                assertFalse(it.focusState.value.isRunning)
            }
        }
    }

    @Test
    fun singleInstanceBridgeForwardsArabicUnicodeMoriPathToPrimaryInstance() {
        val lockDir = tempFolder.newFolder("ipc-lock").toPath()
        val arabicDir = tempFolder.newFolder("موري فاليث").toPath()
        val arabicMoriPath: Path = arabicDir.resolve("نسخة احتياطية كاملة ٢٠٢٦.mori")
        Files.writeString(arabicMoriPath, "MYV3:placeholder", Charsets.UTF_8)

        val receivedLatch = CountDownLatch(1)
        val receivedArgs = CopyOnWriteArrayList<String>()

        SingleInstanceBridge(lockDir).use { primary ->
            assertTrue(
                "Primary instance should acquire single-instance lock",
                primary.tryAcquirePrimary { incoming ->
                    receivedArgs.addAll(incoming)
                    receivedLatch.countDown()
                },
            )

            // Secondary instance must fail lock acquisition and forward Arabic Unicode path cleanly
            SingleInstanceBridge(lockDir).use { secondary ->
                assertFalse(
                    "Secondary instance must not acquire lock while primary holds it",
                    secondary.tryAcquirePrimary {},
                )

                val forwarded = secondary.forwardArgsToRunningInstance(
                    listOf(arabicMoriPath.toAbsolutePath().normalize().toString()),
                )
                assertTrue("Secondary instance should receive OK ack from primary", forwarded)
            }

            assertTrue(
                "Primary instance should receive forwarded Arabic .mori path",
                receivedLatch.await(3, TimeUnit.SECONDS),
            )
            assertEquals(
                listOf(arabicMoriPath.toAbsolutePath().normalize().toString()),
                receivedArgs.toList(),
            )
        }
    }

    @Test
    fun singleInstanceBridgeRejectsInvalidTokenAndSurvivesSecondaryClose() {
        val lockDir = tempFolder.newFolder("ipc-security").toPath()
        val receivedBatches = CopyOnWriteArrayList<List<String>>()
        val validLatch = CountDownLatch(1)

        SingleInstanceBridge(lockDir).use { primary ->
            assertTrue(
                primary.tryAcquirePrimary { incoming ->
                    receivedBatches.add(incoming)
                    validLatch.countDown()
                },
            )

            // Parse active port from vaelith.instance.port and send a forged token
            val rawDescriptor = Files.readString(lockDir.resolve("vaelith.instance.port"), Charsets.UTF_8)
            val port = Regex("\"port\"\\s*:\\s*(\\d+)").find(rawDescriptor)!!.groupValues[1].toInt()
            Socket("127.0.0.1", port).use { rogue ->
                val writer = OutputStreamWriter(rogue.getOutputStream(), Charsets.UTF_8)
                writer.write("""{"token":"00000000000000000000000000000000","args":["evil.mori"]}""" + "\n")
                writer.flush()
                val reply = BufferedReader(InputStreamReader(rogue.getInputStream(), Charsets.UTF_8)).readLine()
                assertEquals("ERR", reply)
            }
            assertTrue("Forged token must not invoke primary callback", receivedBatches.isEmpty())

            // First secondary closes without removing primary's port file
            SingleInstanceBridge(lockDir).use { sec1 ->
                assertFalse(sec1.tryAcquirePrimary {})
            }
            assertTrue(
                "Primary port file must remain after secondary closes",
                Files.isRegularFile(lockDir.resolve("vaelith.instance.port")),
            )

            // Subsequent secondary still forwards cleanly
            val arabicPath = """C:\Users\موري\فاليث\نسخة احتياطية.mori"""
            SingleInstanceBridge(lockDir).use { sec2 ->
                assertTrue(sec2.forwardArgsToRunningInstance(listOf(arabicPath)))
            }
            assertTrue(validLatch.await(3, TimeUnit.SECONDS))
            assertEquals(listOf(arabicPath), receivedBatches.single())
        }

        // Primary close must clean up port descriptor file
        assertFalse(Files.exists(lockDir.resolve("vaelith.instance.port")))
    }

    @Test
    fun startupRegistryConstantsTrayEmblemAndMoriArgParsingAreValid() {
        assertEquals(
            "Software\\Microsoft\\Windows\\CurrentVersion\\Run",
            WindowsStartupRegistry.RUN_KEY_PATH,
        )
        assertEquals("Vaelith", WindowsStartupRegistry.VALUE_NAME)
        assertEquals(
            "\"C:\\Program Files\\Vaelith\\Vaelith.exe\" --minimized",
            WindowsStartupRegistry.formatStartupCommand("  \"C:\\Program Files\\Vaelith\\Vaelith.exe\"  "),
        )
        assertNull(WindowsStartupRegistry.formatStartupCommand("   "))
        assertTrue(
            "minimizeToTrayOnClose must default to true",
            DesktopAppSettings().minimizeToTrayOnClose,
        )

        val emblem = WindowsTrayAndToast.renderVaelithEmblem(32)
        assertEquals(32, emblem.width)
        assertEquals(32, emblem.height)

        val parsed = extractMoriPathFromArgs(
            listOf("--minimized", "\"C:\\Users\\موري\\فاليث\\نسخة احتياطية.mori\""),
        )
        assertNotNull(parsed)
        assertTrue(parsed.toString().endsWith("نسخة احتياطية.mori"))
    }

    @Test
    fun editingOpenNoteAfterNoneReminderFiresDoesNotResurrectReminder() = runTest {
        openRepo("open-note-reminder-sync").use { repo ->
            val now = 1_760_400_000_000L
            val inMemoryProtector = object : SecretProtector {
                override fun protect(plain: ByteArray): ByteArray = plain.copyOf()
                override fun unprotect(blob: ByteArray): ByteArray = blob.copyOf()
            }
            val keyManager = VaultKeyManager(repo.vaultDir, VaultStorageMode.STANDARD, inMemoryProtector)
            val controller = DesktopVaultController(
                repo = repo,
                backupService = VaelithBackupService(repo, keyManager),
                mirrorService = DesktopMarkdownMirrorService(repo),
                tabs = TabsCoordinator(),
                storageMode = VaultStorageMode.STANDARD,
                scope = backgroundScope,
                nowProvider = { now },
                searchDebounceMs = 0L,
                autoSaveDebounceMs = 50L,
            )

            val note = NoteItem(
                id = "note-open-due-once",
                title = "ملاحظة مفتوحة بتذكير",
                content = "المحتوى الأصلي",
                reminderAtMs = now - 5_000L,
                reminderRepeat = ReminderRepeat.NONE,
                createdAtMs = now - 60_000L,
                updatedAtMs = now - 60_000L,
            )
            repo.upsertNote(note)
            controller.openNote(note.id)

            // Simulate an unsaved in-memory edit before the reminder fires
            controller.updateActiveNote { it.copy(content = "تعديل غير محفوظ قبل التذكير") }
            assertTrue(controller.activeEditor.value!!.isDirty)

            val fired = CopyOnWriteArrayList<DueReminderEvent>()
            val scheduler = FocusAndReminderScheduler(
                repo = repo,
                scope = backgroundScope,
                nowMs = { now },
                onReminderDue = { fired.add(it) },
                onReminderRescheduled = controller::syncNoteReminderFromScheduler,
            )

            scheduler.use {
                val firstPass = it.checkDueRemindersOnce()
                assertEquals(1, firstPass.size)
                assertEquals(1, fired.size)

                // Active editor keeps unsaved edit while syncing cleared reminderAtMs
                val syncedSession = controller.activeEditor.value!!
                assertNull(
                    "Active editor must clear expired NONE reminderAtMs immediately",
                    syncedSession.note.reminderAtMs,
                )
                assertEquals("تعديل غير محفوظ قبل التذكير", syncedSession.note.content)
                assertTrue("Unsaved edit dirty flag must be preserved", syncedSession.isDirty)

                // Subsequent edit + save must NOT resurrect expired reminderAtMs
                controller.updateActiveNote { it.copy(content = "تعديل جديد بعد التذكير") }
                controller.saveActiveNoteNow()

                val persisted = repo.getNoteById(note.id)!!
                assertEquals("تعديل جديد بعد التذكير", persisted.content)
                assertNull(
                    "Saving edited open note must not resurrect expired NONE reminder",
                    persisted.reminderAtMs,
                )

                // Scheduler polling again must NOT re-fire
                val secondPass = it.checkDueRemindersOnce()
                assertTrue("Expired NONE reminder must never re-fire after editing open note", secondPass.isEmpty())
                assertEquals(1, fired.size)
            }
        }
    }
}
