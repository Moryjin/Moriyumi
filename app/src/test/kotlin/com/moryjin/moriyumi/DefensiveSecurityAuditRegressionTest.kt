package com.moryjin.moriyumi

import com.moryjin.moriyumi.core.data.MoriyumiDocxEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Defensive Security Audit Regression Suite:
 * Locks in fixes for media URI confinement, bounded backup UTF-8 reading,
 * UTF-16 / >4KB offset DOCX XXE blocking, BIOMETRIC_STRONG crypto-bound unlock,
 * backup-restore widget redaction, SQL LIKE wildcard escaping, and encrypted migration backup.
 */
class DefensiveSecurityAuditRegressionTest {

    private fun repoRoot(): File {
        var dir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        repeat(4) {
            if (File(dir, "settings.gradle.kts").exists()) return dir
            dir = dir.parentFile ?: return dir
        }
        return dir
    }

    private fun buildZipFixture(entryName: String, content: ByteArray): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            zos.putNextEntry(ZipEntry(entryName))
            zos.write(content)
            zos.closeEntry()
        }
        return baos.toByteArray()
    }

    @Test
    fun safeMediaSourceUriBlocksFileTraversalAndSelfProvider() {
        val sandbox = Files.createTempDirectory("vaelith_media_sec").toFile()
        try {
            val mediaDir = File(sandbox, "moriyumi_media").apply { mkdirs() }
            val evilSibling = File(sandbox, "moriyumi_media_evil").apply { mkdirs() }
            val validImg = File(mediaDir, "photo_1.jpg").apply { writeText("img") }
            val evilImg = File(evilSibling, "leak.jpg").apply { writeText("leak") }
            val dbFile = File(sandbox, "databases/moriyumi.db").apply { parentFile?.mkdirs(); writeText("db") }
            val traversal = File(mediaDir, "../databases/moriyumi.db")

            val pkg = "com.moryjin.moriyumi"

            // Allowed cases
            assertTrue(IntentInputValidator.isSafeMediaSourceUri(validImg.absolutePath, pkg, listOf(mediaDir)))
            assertTrue(IntentInputValidator.isSafeMediaSourceUri("content://com.android.providers.media.documents/document/image%3A12", pkg, listOf(mediaDir)))

            // Blocked cases
            assertFalse("file:// must be blocked", IntentInputValidator.isSafeMediaSourceUri("file:///etc/passwd", pkg, listOf(mediaDir)))
            assertFalse("http:// must be blocked", IntentInputValidator.isSafeMediaSourceUri("https://example.com/a.png", pkg, listOf(mediaDir)))
            assertFalse("data: URI must be blocked", IntentInputValidator.isSafeMediaSourceUri("data:image/png;base64,AA==", pkg, listOf(mediaDir)))
            assertFalse("Self FileProvider must be blocked", IntentInputValidator.isSafeMediaSourceUri("content://$pkg.fileprovider/exports/a.pdf", pkg, listOf(mediaDir)))
            assertFalse("Self sub-authority must be blocked", IntentInputValidator.isSafeMediaSourceUri("content://$pkg.secret/1", pkg, listOf(mediaDir)))
            assertFalse("Sibling prefix directory must be blocked", IntentInputValidator.isSafeMediaSourceUri(evilImg.absolutePath, pkg, listOf(mediaDir)))
            assertFalse("Path traversal must be blocked", IntentInputValidator.isSafeMediaSourceUri(traversal.path, pkg, listOf(mediaDir)))
            assertFalse("Database file must be blocked", IntentInputValidator.isSafeMediaSourceUri(dbFile.absolutePath, pkg, listOf(mediaDir)))
            assertFalse("Local paths blocked when no local dirs permitted (e.g. PDF viewer)", IntentInputValidator.isSafeMediaSourceUri(validImg.absolutePath, pkg, emptyList()))
        } finally {
            sandbox.deleteRecursively()
        }
    }

    @Test
    fun readBoundedUtf8TextRejectsOversizedStreams() {
        val ok = IntentInputValidator.readBoundedUtf8Text(ByteArrayInputStream("مرحبا فاليث".toByteArray(Charsets.UTF_8)), maxBytes = 1024L)
        assertTrue(ok.isSuccess)
        assertEquals("مرحبا فاليث", ok.getOrThrow())

        val tooBig = ByteArray(2048) { 'x'.code.toByte() }
        val fail = IntentInputValidator.readBoundedUtf8Text(ByteArrayInputStream(tooBig), maxBytes = 1024L)
        assertTrue("Oversized backup payload must fail closed", fail.isFailure)
    }

    @Test
    fun docxEngineBlocksOffsetPaddedAndUtf16DoctypePayloads() {
        // 1) >4KB leading comment padding before DOCTYPE
        val padding = "<!-- " + "A".repeat(6000) + " -->"
        val paddedXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            $padding
            <!DOCTYPE foo [ <!ENTITY xxe SYSTEM "file:///etc/passwd"> ]>
            <w:document><w:body><w:p><w:r><w:t>test</w:t></w:r></w:p></w:body></w:document>
        """.trimIndent().toByteArray(Charsets.UTF_8)
        val paddedZip = buildZipFixture("word/document.xml", paddedXml)
        assertTrue(
            "DOCTYPE after >4KB comment padding MUST be rejected",
            MoriyumiDocxEngine.importDocx(ByteArrayInputStream(paddedZip), "padded.docx").isFailure,
        )

        // 2) UTF-16LE encoded DOCTYPE
        val utf16Xml = """
            <?xml version="1.0" encoding="UTF-16"?>
            <!DOCTYPE foo [ <!ENTITY xxe SYSTEM "file:///etc/passwd"> ]>
            <w:document><w:body><w:p><w:r><w:t>test</w:t></w:r></w:p></w:body></w:document>
        """.trimIndent().toByteArray(Charsets.UTF_16LE)
        val utf16Zip = buildZipFixture("word/document.xml", utf16Xml)
        assertTrue(
            "UTF-16LE DOCTYPE MUST be rejected",
            MoriyumiDocxEngine.importDocx(ByteArrayInputStream(utf16Zip), "utf16.docx").isFailure,
        )
    }

    @Test
    fun hardenedAuthBackupAndStorageContractsHold() {
        val root = repoRoot()
        val mainActivity = File(root, "app/src/main/kotlin/com/moryjin/moriyumi/MainActivity.kt").readText()
        assertTrue("MainActivity must enforce BIOMETRIC_STRONG", mainActivity.contains("BIOMETRIC_STRONG"))

        val backupCoord = File(root, "app/src/main/kotlin/com/moryjin/moriyumi/viewmodel/BackupAndImportCoordinator.kt").readText()
        assertFalse(
            "Backup restore must not bypass App Lock redaction by calling refreshFromNotes without appLockEnabled",
            backupCoord.contains("MoriyumiStickyNoteWidget.refreshFromNotes(appContext, bundle.notes)"),
        )

        val dbSource = File(root, "core/database/src/main/kotlin/com/moryjin/moriyumi/core/database/MoriyumiDatabase.kt").readText()
        assertTrue("SQL LIKE search must declare ESCAPE clause", dbSource.contains("ESCAPE '\\'"))

        val storageSource = File(root, "core/database/src/main/kotlin/com/moryjin/moriyumi/core/database/MoriyumiStorage.kt").readText()
        assertTrue(
            "Legacy secret migration safety backup must be encrypted, not plaintext JSON",
            storageSource.contains("pre_sec_migration_") && storageSource.contains(".enc"),
        )
    }
}
