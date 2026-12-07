package com.moryjin.moriyumi.core.security

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Moriyumi v2.0 Security Vault Engine.
 * Fixes v1.0.0 vulnerabilities:
 * 1. Replaces plaintext AsyncStorage pattern with salted PBKDF2-HMAC-SHA256 (120k iterations) + constant-time verification.
 * 2. Provides real inactivity Auto-Lock evaluation (fixes v1's broken 30s auto-reset interval).
 * 3. Provides AES-256-GCM authenticated encryption for exported private backups.
 * 4. Verifies WCAG 2.1 AA contrast ratios across Atelier Dark & Paper Studio Light themes.
 */
object MoriyumiSecurityEngine {
    private const val PBKDF2_ALGO = "PBKDF2WithHmacSHA256"
    private const val PBKDF2_ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private const val GCM_IV_LEN = 12
    private const val GCM_TAG_BITS = 128

    private val secureRandom = SecureRandom()

    fun generateSaltHex(bytes: Int = 16): String {
        val buf = ByteArray(bytes)
        secureRandom.nextBytes(buf)
        return buf.toHex()
    }

    fun hashPin(pin: String, saltHex: String): String {
        val salt = saltHex.hexToBytes()
        val spec = PBEKeySpec(pin.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
        return try {
            val skf = SecretKeyFactory.getInstance(PBKDF2_ALGO)
            skf.generateSecret(spec).encoded.toHex()
        } finally {
            spec.clearPassword()
        }
    }

    fun verifyPin(candidatePin: String, saltHex: String, expectedHashHex: String): Boolean {
        if (candidatePin.isBlank() || saltHex.isBlank() || expectedHashHex.isBlank()) return false
        val actual = runCatching { hashPin(candidatePin, saltHex).hexToBytes() }.getOrNull() ?: return false
        val expected = runCatching { expectedHashHex.hexToBytes() }.getOrNull() ?: return false
        return MessageDigest.isEqual(actual, expected)
    }

    /**
     * Real inactivity Auto-Lock evaluator.
     * Locks cleanly when elapsed time since last user interaction meets or exceeds delayMinutes.
     */
    fun shouldAutoLock(
        securityEnabled: Boolean,
        lastUserInteractionMs: Long,
        nowMs: Long,
        delayMinutes: Int,
    ): Boolean {
        if (!securityEnabled) return false
        if (delayMinutes <= 0) return true
        val elapsedMs = (nowMs - lastUserInteractionMs).coerceAtLeast(0L)
        return elapsedMs >= delayMinutes.toLong() * 60_000L
    }

    fun encryptAesGcmHex(plaintext: String, passphrase: String): String {
        val saltHex = generateSaltHex(16)
        val keyBytes = hashPin(passphrase, saltHex).hexToBytes()
        val iv = ByteArray(GCM_IV_LEN).also { secureRandom.nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        return "MYV2:$saltHex:${iv.toHex()}:${ciphertext.toHex()}"
    }

    fun decryptAesGcmHex(envelope: String, passphrase: String): Result<String> = runCatching {
        val parts = envelope.trim().split(":")
        require(parts.size == 4 && parts[0] == "MYV2") { "تنسيق النسخة المشفّرة غير صالح" }
        val keyBytes = hashPin(passphrase, parts[1]).hexToBytes()
        val iv = parts[2].hexToBytes()
        val ciphertext = parts[3].hexToBytes()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
        String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    }

    fun contrastRatio(fgArgb: Long, bgArgb: Long): Double {
        val l1 = relativeLuminance(fgArgb)
        val l2 = relativeLuminance(bgArgb)
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    private fun relativeLuminance(color: Long): Double {
        val r = linearize(((color shr 16) and 0xFF) / 255.0)
        val g = linearize(((color shr 8) and 0xFF) / 255.0)
        val b = linearize((color and 0xFF) / 255.0)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    private fun linearize(channel: Double): Double =
        if (channel <= 0.03928) channel / 12.92 else ((channel + 0.055) / 1.055).pow(2.4)

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private fun String.hexToBytes(): ByteArray {
        val clean = trim()
        require(clean.length % 2 == 0) { "Invalid hex length" }
        return ByteArray(clean.length / 2) { i ->
            clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
    }
}
