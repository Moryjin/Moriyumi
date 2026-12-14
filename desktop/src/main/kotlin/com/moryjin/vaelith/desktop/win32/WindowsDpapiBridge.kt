package com.moryjin.vaelith.desktop.win32

import com.sun.jna.platform.win32.Crypt32Util

/**
 * Abstraction for local OS-bound secret wrapping (Windows DPAPI CurrentUser),
 * enabling deterministic unit testing and cross-PC portability simulation.
 */
interface SecretProtector {
    fun protect(plain: ByteArray): ByteArray
    fun unprotect(blob: ByteArray): ByteArray
}

/**
 * Windows DPAPI (CurrentUser scope) implementation backed by JNA Platform [Crypt32Util].
 * Binds protected blobs to VÆLITH Desktop via application-specific entropy.
 */
class WindowsDpapiBridge : SecretProtector {

    override fun protect(plain: ByteArray): ByteArray {
        require(plain.isNotEmpty()) { "Plaintext secret must not be empty" }
        return Crypt32Util.cryptProtectData(plain, ENTROPY.copyOf(), 0, null, null)
    }

    override fun unprotect(blob: ByteArray): ByteArray {
        require(blob.isNotEmpty()) { "Protected secret blob must not be empty" }
        return Crypt32Util.cryptUnprotectData(blob, ENTROPY.copyOf(), 0, null)
    }

    companion object {
        private val ENTROPY: ByteArray = "VAELITH-DESKTOP-V1".toByteArray(Charsets.UTF_8)
    }
}
