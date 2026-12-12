package com.moryjin.moriyumi.core.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class MoriyumiDocxSecurityTest {

    private fun buildDocxZip(entryName: String, content: ByteArray): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            zos.putNextEntry(ZipEntry(entryName))
            zos.write(content)
            zos.closeEntry()
        }
        return baos.toByteArray()
    }

    @Test
    fun exportAndImportRoundTripWorksCleanly() {
        val out = ByteArrayOutputStream()
        MoriyumiDocxEngine.exportDocx("عنوان اختبار", "# فصل أول\nفقرة عربية واضحة", out)
        val imported = MoriyumiDocxEngine.importDocx(ByteArrayInputStream(out.toByteArray()), "doc.docx").getOrThrow()
        assertEquals("doc", imported.title)
        assertTrue(imported.content.contains("فصل أول"))
        assertTrue(imported.content.contains("فقرة عربية واضحة"))
    }

    @Test
    fun rejectsXxeDoctypeEntityPayload() {
        val maliciousXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <!DOCTYPE foo [ <!ENTITY xxe SYSTEM "file:///etc/passwd"> ]>
            <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
              <w:body><w:p><w:r><w:t>&xxe;</w:t></w:r></w:p></w:body>
            </w:document>
        """.trimIndent().toByteArray(Charsets.UTF_8)
        val zip = buildDocxZip("word/document.xml", maliciousXml)
        val result = MoriyumiDocxEngine.importDocx(ByteArrayInputStream(zip), "evil.docx")
        assertTrue("XXE DOCTYPE payload MUST be rejected", result.isFailure)
    }

    @Test
    fun rejectsZipBombExceeding20MbUncompressedLimit() {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            zos.putNextEntry(ZipEntry("word/document.xml"))
            val prefix = """<?xml version="1.0"?><w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body><w:p><w:r><w:t>"""
            zos.write(prefix.toByteArray(Charsets.UTF_8))
            // 21 MB of highly compressible spaces (~20 KB compressed -> 21 MB expanded)
            val chunk = ByteArray(1024 * 1024) { ' '.code.toByte() }
            repeat(21) { zos.write(chunk) }
            zos.write("</w:t></w:r></w:p></w:body></w:document>".toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }
        val result = MoriyumiDocxEngine.importDocx(ByteArrayInputStream(baos.toByteArray()), "bomb.docx")
        assertTrue("ZIP bomb >20MB expanded MUST fail cleanly", result.isFailure)
    }

    @Test
    fun rejectsZipPathTraversalEntryNames() {
        val zip = buildDocxZip("../../evil.xml", "<x/>".toByteArray())
        val result = MoriyumiDocxEngine.importDocx(ByteArrayInputStream(zip), "traversal.docx")
        assertTrue("Path traversal ZIP entry MUST be rejected", result.isFailure)
    }
}
