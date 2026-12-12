package com.moryjin.moriyumi.core.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MoriyumiSecurityUnitTest {

    @Test
    fun pbkdf2PinHashingUsesUniqueSaltsAndConstantTimeVerification() {
        val salt1 = MoriyumiSecurityEngine.generateSaltHex()
        val salt2 = MoriyumiSecurityEngine.generateSaltHex()
        assertNotEquals(salt1, salt2)

        val hash1 = MoriyumiSecurityEngine.hashPin("4829", salt1)
        val hash2 = MoriyumiSecurityEngine.hashPin("4829", salt2)
        assertNotEquals(hash1, hash2)
        assertFalse(hash1.contains("4829"))

        assertTrue(MoriyumiSecurityEngine.verifyPin("4829", salt1, hash1))
        assertFalse(MoriyumiSecurityEngine.verifyPin("4820", salt1, hash1))
        assertFalse(MoriyumiSecurityEngine.verifyPin("", salt1, hash1))
    }

    @Test
    fun autoLockTriggersOnlyAfterRealInactivityWindow() {
        val t0 = 1_700_000_000_000L
        assertFalse(MoriyumiSecurityEngine.shouldAutoLock(false, t0, t0 + 999_999L, 1))
        assertFalse(MoriyumiSecurityEngine.shouldAutoLock(true, t0, t0 + 4 * 60_000L, 5))
        assertTrue(MoriyumiSecurityEngine.shouldAutoLock(true, t0, t0 + 5 * 60_000L, 5))
        assertTrue(MoriyumiSecurityEngine.shouldAutoLock(true, t0, t0, 0))
    }

    @Test
    fun aesGcmBackupEncryptionRoundTripsAndRejectsWrongPassphrase() {
        val secret = """{"notes":[{"title":"أفكار موريومي"}]}"""
        val encrypted = MoriyumiSecurityEngine.encryptAesGcmHex(secret, "AtelierKey#2026")
        assertTrue(encrypted.startsWith("MYV3:600000:"))
        assertFalse(encrypted.contains("موريومي"))

        val decrypted = MoriyumiSecurityEngine.decryptAesGcmHex(encrypted, "AtelierKey#2026")
        assertTrue(decrypted.isSuccess)
        assertEquals(secret, decrypted.getOrThrow())

        val bad = MoriyumiSecurityEngine.decryptAesGcmHex(encrypted, "WrongPass")
        assertTrue(bad.isFailure)
    }

    @Test
    fun inkAndAmberAtelierThemesExceedWcagAaContrast() {
        // Atelier Dark: #F4F3EE on #0D0E12
        assertTrue(MoriyumiSecurityEngine.contrastRatio(0xFFF4F3EEL, 0xFF0D0E12L) >= 14.0)
        // Atelier Primary Amber button: #1B1406 on #F2B84B
        assertTrue(MoriyumiSecurityEngine.contrastRatio(0xFF1B1406L, 0xFFF2B84BL) >= 9.0)
        // Paper Studio Light: #181A20 on #F8F5EE
        assertTrue(MoriyumiSecurityEngine.contrastRatio(0xFF181A20L, 0xFFF8F5EEL) >= 14.0)
    }
}
