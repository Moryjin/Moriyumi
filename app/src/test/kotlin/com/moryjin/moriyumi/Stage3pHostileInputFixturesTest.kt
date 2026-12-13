package com.moryjin.moriyumi

import com.moryjin.moriyumi.core.data.DetectedImageFormat
import com.moryjin.moriyumi.core.data.ImageSafetyValidator
import com.moryjin.moriyumi.core.data.MoriyumiDocxEngine
import com.moryjin.moriyumi.core.data.MoriyumiMarkdownVaultEngine
import com.moryjin.moriyumi.core.security.MoriyumiSecurityEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.xml.sax.SAXNotRecognizedException
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.xml.parsers.SAXParser
import javax.xml.parsers.SAXParserFactory

/**
 * Stage 3P (P3-07) Hostile-Input Fixtures & Regression Suite:
 * Covers DOCX/ZIP (zip-slip, zip bomb, entry cap, XXE, fail-safe SAX),
 * PDF (bounded stream, malformed header, char cap),
 * Images (magic bytes, PNG decompression bomb, max dimensions/pixels),
 * Backups MYV2/MYV3 (truncation, iteration bounds, AAD tamper, IV length),
 * and SAF Markdown (path traversal, canonical escape, binary NUL, oversized files).
 */
class Stage3pHostileInputFixturesTest {

    private fun repoRoot(): File {
        var dir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        repeat(4) {
            if (File(dir, "settings.gradle.kts").exists()) return dir
            dir = dir.parentFile ?: return dir
        }
        return dir
    }

    private fun buildZipFixture(entries: List<Pair<String, ByteArray>>): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            entries.forEach { (name, data) ->
                zos.putNextEntry(ZipEntry(name))
                zos.write(data)
                zos.closeEntry()
            }
        }
        return baos.toByteArray()
    }

    private fun buildPngHeaderFixture(width: Int, height: Int): ByteArray {
        val buf = ByteBuffer.allocate(33)
        // PNG signature
        buf.put(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A))
        buf.putInt(13) // IHDR length
        buf.put("IHDR".toByteArray(Charsets.US_ASCII))
        buf.putInt(width)
        buf.putInt(height)
        buf.put(byteArrayOf(8, 6, 0, 0, 0)) // bit depth, color type, compression, filter, interlace
        buf.putInt(0) // placeholder CRC
        return buf.array()
    }

    @Test
    fun docxHostileFixturesRejectedAndSaxFailsClosed() {
        val docxSource = File(
            repoRoot(),
            "core/data/src/main/kotlin/com/moryjin/moriyumi/core/data/MoriyumiDocxEngine.kt",
        ).readText()
        assertFalse(
            "DOCX XML security features must fail closed, not silently ignored",
            docxSource.contains("""runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }"""),
        )

        // 1) Zip-Slip fixture
        val zipSlip = buildZipFixture(
            listOf(
                "../../evil.txt" to "pwn".toByteArray(),
                "word/document.xml" to "<w:document><w:body><w:p><w:r><w:t>ok</w:t></w:r></w:p></w:body></w:document>".toByteArray(),
            ),
        )
        assertTrue("Zip-Slip must be rejected", MoriyumiDocxEngine.importDocx(ByteArrayInputStream(zipSlip), "slip.docx").isFailure)

        // 2) Entry-count bomb (> MAX_ZIP_ENTRIES)
        val manyEntries = (1..2_005).map { i -> "e$i.txt" to ByteArray(0) }
        val entryBomb = buildZipFixture(manyEntries)
        assertTrue("ZIP entry bomb must be rejected", MoriyumiDocxEngine.importDocx(ByteArrayInputStream(entryBomb), "many.docx").isFailure)

        // 3) Decompressed-size zip bomb (tiny compressed XML expanding past 64 KB test cap)
        val hugeXml = "<w:document><w:body><w:p><w:r><w:t>" + "A".repeat(128 * 1024) + "</w:t></w:r></w:p></w:body></w:document>"
        val zipBomb = buildZipFixture(listOf("word/document.xml" to hugeXml.toByteArray()))
        assertTrue(
            "Decompressed zip bomb must fail closed when exceeding cap",
            MoriyumiDocxEngine.importDocx(ByteArrayInputStream(zipBomb), "bomb.docx", maxUncompressedBytes = 64 * 1024L).isFailure,
        )

        // 4) XXE / DOCTYPE fixture
        val xxeXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <!DOCTYPE foo [ <!ENTITY xxe SYSTEM "file:///etc/passwd"> ]>
            <w:document><w:body><w:p><w:r><w:t>&xxe;</w:t></w:r></w:p></w:body></w:document>
        """.trimIndent()
        val xxeDocx = buildZipFixture(listOf("word/document.xml" to xxeXml.toByteArray()))
        assertTrue("XXE DOCTYPE DOCX must be rejected", MoriyumiDocxEngine.importDocx(ByteArrayInputStream(xxeDocx), "xxe.docx").isFailure)

        // 5) Fail-safe SAX configuration when parser refuses all security features
        val brokenFactory = object : SAXParserFactory() {
            override fun newSAXParser(): SAXParser = throw UnsupportedOperationException()
            override fun setFeature(name: String?, value: Boolean) {
                throw SAXNotRecognizedException("Unsupported feature: $name")
            }
            override fun getFeature(name: String?): Boolean = false
        }
        var threwSecurity = false
        try {
            MoriyumiDocxEngine.configureSecureSaxFactory(brokenFactory)
        } catch (_: SecurityException) {
            threwSecurity = true
        }
        assertTrue("configureSecureSaxFactory must fail closed with SecurityException", threwSecurity)
    }

    @Test
    fun pdfEngineEnforcesBoundedStreamHeaderAndCharCap() {
        val pdfSource = File(repoRoot(), "app/src/main/kotlin/com/moryjin/moriyumi/MoriyumiPdfEngine.kt").readText()
        assertTrue(pdfSource.contains("MAX_PDF_BYTES"))
        assertTrue(pdfSource.contains("MAX_OUTPUT_CHARS"))

        // Malformed / non-PDF header rejected
        assertTrue(MoriyumiPdfEngine.validatePdfHeader("<html>not a pdf</html>".toByteArray()).isFailure)
        assertTrue(MoriyumiPdfEngine.validatePdfHeader(ByteArray(0)).isFailure)
        assertTrue(MoriyumiPdfEngine.validatePdfHeader("%PDF-1.7\n...".toByteArray()).isSuccess)

        // BoundedPdfInputStream fails cleanly when exceeding byte cap
        val oversized = ByteArray(2048) { 'A'.code.toByte() }
        val bounded = MoriyumiPdfEngine.BoundedPdfInputStream(ByteArrayInputStream(oversized), maxBytes = 1024L)
        var exceeded = false
        try {
            bounded.readBytes()
        } catch (_: IllegalArgumentException) {
            exceeded = true
        }
        assertTrue("BoundedPdfInputStream must reject oversized streams", exceeded)
    }

    @Test
    fun imageSafetyValidatorBlocksSpoofedFilesAndDecompressionBombs() {
        val importSource = File(repoRoot(), "app/src/main/kotlin/com/moryjin/moriyumi/viewmodel/BackupAndImportCoordinator.kt").readText()
        assertTrue(importSource.contains("ImageSafetyValidator"))
        assertTrue(importSource.contains("inJustDecodeBounds"))

        // Spoofed ELF / HTML / SQLite bytes masquerading as image
        assertTrue(ImageSafetyValidator.validateImageBytes("<html><script>alert(1)</script></html>".toByteArray()).isFailure)
        assertTrue(ImageSafetyValidator.validateImageBytes("SQLite format 3\u0000".toByteArray()).isFailure)

        // PNG Decompression Bomb: 65535 x 65535 claimed inside 33 bytes!
        val pngBomb = buildPngHeaderFixture(65535, 65535)
        assertTrue("PNG pixel bomb must be rejected", ImageSafetyValidator.validateImageBytes(pngBomb).isFailure)

        // Dimension cap (> 4096) rejected
        assertTrue(ImageSafetyValidator.validateImageDimensions(4097, 100).isFailure)
        assertTrue(ImageSafetyValidator.validateImageDimensions(0, 100).isFailure)

        // Valid 32x32 PNG accepted
        val validPng = buildPngHeaderFixture(32, 32)
        val res = ImageSafetyValidator.validateImageBytes(validPng)
        assertTrue("Valid 32x32 PNG must pass", res.isSuccess)
        assertEquals(DetectedImageFormat.PNG, res.getOrThrow())
    }

    @Test
    fun backupEngineRejectsHostileMyv2AndMyv3Envelopes() {
        val validEnvelope = MoriyumiSecurityEngine.encryptAesGcmHex("""{"version":7,"notes":[]}""", "StrongPass#2026")
        assertTrue(MoriyumiSecurityEngine.decryptAesGcmHex(validEnvelope, "StrongPass#2026").isSuccess)

        // 1) Low iteration downgrade attack (< 100,000)
        val parts = validEnvelope.split(":")
        val lowIter = listOf("MYV3", "50", parts[2], parts[3], parts[4]).joinToString(":")
        assertTrue("Low iteration KDF must be rejected", MoriyumiSecurityEngine.decryptAesGcmHex(lowIter, "StrongPass#2026").isFailure)

        // 2) CPU DoS iteration bomb (> 2,000,000)
        val highIter = listOf("MYV3", "50000000", parts[2], parts[3], parts[4]).joinToString(":")
        assertTrue("Excessive iteration KDF must be rejected", MoriyumiSecurityEngine.decryptAesGcmHex(highIter, "StrongPass#2026").isFailure)

        // 3) Tampered AAD header (changed valid iteration count without re-encrypting)
        val tamperedAad = listOf("MYV3", "600001", parts[2], parts[3], parts[4]).joinToString(":")
        assertTrue("Tampered AAD header must fail GCM authentication", MoriyumiSecurityEngine.decryptAesGcmHex(tamperedAad, "StrongPass#2026").isFailure)

        // 4) Truncated ciphertext (< 16 bytes auth tag)
        val truncated = listOf("MYV3", parts[1], parts[2], parts[3], "aabbcc").joinToString(":")
        assertTrue("Truncated ciphertext must be rejected", MoriyumiSecurityEngine.decryptAesGcmHex(truncated, "StrongPass#2026").isFailure)

        // 5) Bad IV length (8 bytes instead of 12)
        val badIv = listOf("MYV3", parts[1], parts[2], "0011223344556677", parts[4]).joinToString(":")
        assertTrue("Invalid IV length must be rejected", MoriyumiSecurityEngine.decryptAesGcmHex(badIv, "StrongPass#2026").isFailure)

        // 6) Malformed MYV2 envelope
        assertTrue(MoriyumiSecurityEngine.decryptAesGcmHex("MYV2:short:badiv:00", "pass").isFailure)
    }

    @Test
    fun safMarkdownImportRejectsTraversalEscapesBinaryAndOversizedFiles() {
        // 1) Path traversal in filename
        assertTrue(
            MoriyumiMarkdownVaultEngine.importMarkdownSafe("../../etc/passwd.md", "# hi".toByteArray()).isFailure,
        )
        assertTrue(
            MoriyumiMarkdownVaultEngine.importMarkdownSafe("sub/note.md", "# hi".toByteArray()).isFailure,
        )

        // 2) Oversized file
        val huge = ByteArray(1024) { 'x'.code.toByte() }
        assertTrue(
            MoriyumiMarkdownVaultEngine.importMarkdownSafe("big.md", huge, maxBytes = 512L).isFailure,
        )

        // 3) Binary NUL payload masquerading as Markdown
        val binary = byteArrayOf(0x4D, 0x5A, 0x00, 0x01, 0x02)
        assertTrue(
            MoriyumiMarkdownVaultEngine.importMarkdownSafe("fake.md", binary).isFailure,
        )

        // 4) Canonical directory escape check
        val root = Files.createTempDirectory("vaelith_saf_test").toFile()
        try {
            val allowedDir = File(root, "vault").apply { mkdirs() }
            val insideFile = File(allowedDir, "hello.md").apply { writeText("# مرحباً فاليث\nمحتوى آمن") }
            val outsideFile = File(root, "secret.md").apply { writeText("secret") }

            assertTrue(
                "File escaping canonical SAF root must be rejected",
                MoriyumiMarkdownVaultEngine.importMarkdownSafe(
                    fileName = "secret.md",
                    contentBytes = outsideFile.readBytes(),
                    canonicalRoot = allowedDir,
                    candidateFile = outsideFile,
                ).isFailure,
            )

            val ok = MoriyumiMarkdownVaultEngine.importMarkdownSafe(
                fileName = "hello.md",
                contentBytes = insideFile.readBytes(),
                canonicalRoot = allowedDir,
                candidateFile = insideFile,
            )
            assertTrue("Valid UTF-8 Arabic markdown inside root must pass", ok.isSuccess)
            assertTrue(ok.getOrThrow().content.contains("فاليث"))
        } finally {
            root.deleteRecursively()
        }
    }
}
