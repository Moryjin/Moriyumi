package com.moryjin.moriyumi.core.data

import com.moryjin.moriyumi.core.model.tr
import com.moryjin.moriyumi.core.model.trf

/**
 * Stage 3P (P3-07): Magic-byte image format verification and pixel-dimension decompression-bomb
 * protection (pure Kotlin so JVM tests and Android runtime share identical bounds).
 */
enum class DetectedImageFormat(val extension: String, val mimeType: String) {
    PNG("png", "image/png"),
    JPEG("jpg", "image/jpeg"),
    WEBP("webp", "image/webp"),
    GIF("gif", "image/gif"),
}

object ImageSafetyValidator {
    const val MAX_IMAGE_BYTES = 25L * 1024L * 1024L
    const val MAX_IMAGE_DIMENSION = 4096
    const val MAX_IMAGE_PIXELS = 16_777_216L // 16 MP cap for low-RAM devices (e.g. 2 GB RAM)

    fun detectImageFormat(header: ByteArray, length: Int = header.size): DetectedImageFormat? {
        val len = length.coerceAtMost(header.size)
        if (len >= 8 &&
            header[0] == 0x89.toByte() &&
            header[1] == 0x50.toByte() &&
            header[2] == 0x4E.toByte() &&
            header[3] == 0x47.toByte() &&
            header[4] == 0x0D.toByte() &&
            header[5] == 0x0A.toByte() &&
            header[6] == 0x1A.toByte() &&
            header[7] == 0x0A.toByte()
        ) {
            return DetectedImageFormat.PNG
        }
        if (len >= 3 &&
            header[0] == 0xFF.toByte() &&
            header[1] == 0xD8.toByte() &&
            header[2] == 0xFF.toByte()
        ) {
            return DetectedImageFormat.JPEG
        }
        if (len >= 12 &&
            header[0] == 'R'.code.toByte() &&
            header[1] == 'I'.code.toByte() &&
            header[2] == 'F'.code.toByte() &&
            header[3] == 'F'.code.toByte() &&
            header[8] == 'W'.code.toByte() &&
            header[9] == 'E'.code.toByte() &&
            header[10] == 'B'.code.toByte() &&
            header[11] == 'P'.code.toByte()
        ) {
            return DetectedImageFormat.WEBP
        }
        if (len >= 6 &&
            header[0] == 'G'.code.toByte() &&
            header[1] == 'I'.code.toByte() &&
            header[2] == 'F'.code.toByte() &&
            header[3] == '8'.code.toByte() &&
            (header[4] == '7'.code.toByte() || header[4] == '9'.code.toByte()) &&
            header[5] == 'a'.code.toByte()
        ) {
            return DetectedImageFormat.GIF
        }
        return null
    }

    fun validateImageDimensions(width: Int, height: Int): Result<Unit> = runCatching {
        require(width > 0 && height > 0) { tr("أبعاد الصورة غير صالحة أو الملف تالف") }
        require(width <= MAX_IMAGE_DIMENSION && height <= MAX_IMAGE_DIMENSION) {
            trf("أبعاد الصورة تتجاوز الحد الآمن (%1\$s×%2\$s)", MAX_IMAGE_DIMENSION, MAX_IMAGE_DIMENSION)
        }
        val pixels = width.toLong() * height.toLong()
        require(pixels <= MAX_IMAGE_PIXELS) {
            tr("دقة الصورة تتجاوز الحد الآمن للذاكرة (16 ميجابكسل)")
        }
    }

    /**
     * Lightweight header dimension parser for PNG (IHDR) and GIF so decompression bombs
     * can be detected prior to native bitmap decoding and verified in JVM unit tests.
     */
    fun parseHeaderDimensions(bytes: ByteArray): Pair<Int, Int>? {
        val format = detectImageFormat(bytes) ?: return null
        return when (format) {
            DetectedImageFormat.PNG -> {
                if (bytes.size < 24) return null
                // Verify IHDR chunk tag at offset 12..15
                if (bytes[12] != 'I'.code.toByte() || bytes[13] != 'H'.code.toByte() ||
                    bytes[14] != 'D'.code.toByte() || bytes[15] != 'R'.code.toByte()
                ) return null
                val w = readInt32BE(bytes, 16)
                val h = readInt32BE(bytes, 20)
                w to h
            }
            DetectedImageFormat.GIF -> {
                if (bytes.size < 10) return null
                val w = (bytes[6].toInt() and 0xFF) or ((bytes[7].toInt() and 0xFF) shl 8)
                val h = (bytes[8].toInt() and 0xFF) or ((bytes[9].toInt() and 0xFF) shl 8)
                w to h
            }
            else -> null
        }
    }

    fun validateImageBytes(bytes: ByteArray): Result<DetectedImageFormat> = runCatching {
        require(bytes.isNotEmpty()) { tr("ملف الصورة فارغ") }
        require(bytes.size.toLong() <= MAX_IMAGE_BYTES) { tr("حجم الصورة يتجاوز الحد المسموح (25 ميجابايت)") }
        val format = detectImageFormat(bytes)
            ?: error(tr("صيغة الملف ليست صورة مدعومة (PNG / JPEG / WebP / GIF)"))
        val dims = parseHeaderDimensions(bytes)
        if (dims != null) {
            validateImageDimensions(dims.first, dims.second).getOrThrow()
        }
        format
    }

    private fun readInt32BE(buf: ByteArray, offset: Int): Int =
        ((buf[offset].toInt() and 0xFF) shl 24) or
            ((buf[offset + 1].toInt() and 0xFF) shl 16) or
            ((buf[offset + 2].toInt() and 0xFF) shl 8) or
            (buf[offset + 3].toInt() and 0xFF)
}
