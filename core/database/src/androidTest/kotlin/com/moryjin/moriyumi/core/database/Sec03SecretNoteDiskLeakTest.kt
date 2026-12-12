package com.moryjin.moriyumi.core.database

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.moryjin.moriyumi.core.model.NoteItem
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * SEC-03 Test-First Regression Guard:
 * 1. Saving a secret-locked note (`isSecretLocked = true`) NEVER leaves plaintext title
 *    or content bytes in either the SQLite database file or its `-wal` journal.
 * 2. Locking (`wipeActiveDek`) prevents reading plaintext without re-authenticating PIN;
 *    wrong PIN fails, valid PIN unwraps Keystore+PIN composite key and decrypts cleanly.
 */
@RunWith(AndroidJUnit4::class)
class Sec03SecretNoteDiskLeakTest {

    @Test
    fun secretLockedNotePlaintextMustNotAppearInDbOrWalBytesAndRequiresPinUnlock() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val storage = MoriyumiStorage(context)

        // Configure hardware Keystore root + 6-digit PIN composite protection
        storage.secretKeyManager.configurePinProtection("654321")

        val secretTitleSentinel = "SECRET_TITLE_SENTINEL_7731_VAELITH"
        val secretBodySentinel = "TOP_SECRET_BODY_SENTINEL_99481_VAELITH"

        val note = NoteItem(
            id = "sec03-disk-leak-test",
            title = secretTitleSentinel,
            content = secretBodySentinel,
            isSecretLocked = true,
        )

        storage.saveNote(note)

        val dbFile = context.getDatabasePath("moriyumi_studio_v2.db")
        val walFile = File(dbFile.absolutePath + "-wal")
        val dbText = if (dbFile.exists()) dbFile.readBytes().toString(Charsets.ISO_8859_1) else ""
        val walText = if (walFile.exists()) walFile.readBytes().toString(Charsets.ISO_8859_1) else ""

        // 1. Verify ZERO plaintext leaked to DB or WAL
        assertFalse("SEC-03 FAIL: Secret BODY leaked into SQLite DB!", dbText.contains(secretBodySentinel))
        assertFalse("SEC-03 FAIL: Secret BODY leaked into SQLite WAL!", walText.contains(secretBodySentinel))
        assertFalse("SEC-03 FAIL: Secret TITLE leaked into SQLite DB!", dbText.contains(secretTitleSentinel))
        assertFalse("SEC-03 FAIL: Secret TITLE leaked into SQLite WAL!", walText.contains(secretTitleSentinel))

        // 2. Wipe RAM DEK (simulating lock / app restart) -> locked read MUST fail & wrong PIN MUST fail
        storage.secretKeyManager.wipeActiveDek()
        assertTrue(storage.getUnlockedNoteById(note.id).isFailure)
        assertFalse(storage.secretKeyManager.unlockWithPin("000000"))
        assertTrue(storage.getUnlockedNoteById(note.id).isFailure)

        // 3. Valid PIN unwraps Keystore+PIN composite KEK and restores exact title & body
        assertTrue(storage.secretKeyManager.unlockWithPin("654321"))
        val decrypted = storage.getUnlockedNoteById(note.id).getOrThrow()!!
        assertEquals(secretTitleSentinel, decrypted.title)
        assertEquals(secretBodySentinel, decrypted.content)
        assertFalse(decrypted.isLockedContentUnavailable)

        // Clean up
        storage.deleteNoteForever(note.id)
        storage.secretKeyManager.downgradePinToDeviceKeystore()
        storage.secretKeyManager.wipeActiveDek()
    }
}
