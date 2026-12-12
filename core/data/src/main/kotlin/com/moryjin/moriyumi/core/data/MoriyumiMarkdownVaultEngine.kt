package com.moryjin.moriyumi.core.data

import com.moryjin.moriyumi.core.model.FolderItem
import com.moryjin.moriyumi.core.model.NoteItem
import com.moryjin.moriyumi.core.model.deriveDisplayTitle
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class DocumentSection(
    val index: Int,
    val label: String,
    val content: String,
)

/**
 * Pure-Kotlin Markdown (.md) + YAML Frontmatter + Obsidian-Compatible Vault (.zip) Engine,
 * plus Smart Document Section Splitter for zero-lag editing of massive 100,000+ word books.
 */
object MoriyumiMarkdownVaultEngine {

    fun importMarkdown(rawText: String, fileName: String): ImportedDocument {
        val normalized = rawText.replace("\r\n", "\n").trimStart('\uFEFF')
        var body = normalized
        var frontmatterTitle = ""
        val frontmatterTags = mutableListOf<String>()

        if (normalized.startsWith("---\n")) {
            val endIdx = normalized.indexOf("\n---", startIndex = 4)
            if (endIdx > 0) {
                val fmBlock = normalized.substring(4, endIdx)
                body = normalized.substring(endIdx + 4).trimStart('\n')
                fmBlock.lines().forEach { line ->
                    val trimmed = line.trim()
                    when {
                        trimmed.startsWith("title:", ignoreCase = true) -> {
                            frontmatterTitle = trimmed.substringAfter(":").trim().trim('"', '\'')
                        }
                        trimmed.startsWith("tags:", ignoreCase = true) -> {
                            val inline = trimmed.substringAfter(":").trim().trim('[', ']')
                            inline.split(',', ' ').map { it.trim().trimStart('#', '"', '\'') }
                                .filter { it.isNotBlank() }
                                .forEach { frontmatterTags.add(it) }
                        }
                        trimmed.startsWith("- ") && frontmatterTags.isNotEmpty() -> {
                            val tag = trimmed.drop(2).trim().trimStart('#', '"', '\'')
                            if (tag.isNotBlank()) frontmatterTags.add(tag)
                        }
                    }
                }
            }
        }

        val fallbackTitle = fileName
            .removeSuffix(".md")
            .removeSuffix(".MD")
            .removeSuffix(".markdown")
            .removeSuffix(".txt")
            .trim()

        val finalTitle = frontmatterTitle.ifBlank { fallbackTitle }.ifBlank { deriveDisplayTitle("", body) }
        val existingTags = MoriyumiKnowledgeEngine.extractInlineTags(body).map { it.lowercase() }.toSet()
        val missingTags = frontmatterTags.distinct().filter { it.lowercase() !in existingTags }
        val finalBody = if (missingTags.isNotEmpty()) {
            "$body\n\n${missingTags.joinToString(" ") { "#$it" }}".trim()
        } else {
            body
        }

        return ImportedDocument(
            title = finalTitle,
            content = finalBody,
            sourceFormat = "MD",
            extractedTags = frontmatterTags.distinct(),
        )
    }

    fun exportMarkdownWithFrontmatter(title: String, content: String): String {
        val cleanTitle = deriveDisplayTitle(title, content)
        val tags = MoriyumiKnowledgeEngine.extractInlineTags(content)
        val sb = StringBuilder(content.length + 128)
        sb.append("---\n")
        sb.append("title: \"").append(cleanTitle.replace("\"", "'")).append("\"\n")
        if (tags.isNotEmpty()) {
            sb.append("tags: [").append(tags.joinToString(", ")).append("]\n")
        }
        sb.append("---\n\n")
        sb.append(content.trim())
        sb.append("\n")
        return sb.toString()
    }

    /**
     * Exports all notes as an Obsidian-compatible folder hierarchy ZIP archive of .md files.
     */
    fun exportVaultAsObsidianZip(
        notes: List<NoteItem>,
        folders: List<FolderItem>,
        output: OutputStream,
    ) {
        val folderNameById = folders.associate { it.id to sanitizePathSegment(it.name) }
        val usedPaths = HashSet<String>()
        ZipOutputStream(output).use { zos ->
            // SEC-06: never export secret-locked notes into plaintext Obsidian ZIP archives
            notes.filter { !it.isTrashed && !it.isSecretLocked }.forEach { note ->
                val folderPrefix = note.folderId?.let { folderNameById[it] }?.takeIf { it.isNotBlank() }?.let { "$it/" } ?: ""
                val baseName = sanitizePathSegment(deriveDisplayTitle(note.title, note.content)).ifBlank { note.id }
                var path = "$folderPrefix$baseName.md"
                var suffix = 2
                while (!usedPaths.add(path.lowercase())) {
                    path = "$folderPrefix${baseName}_$suffix.md"
                    suffix++
                }
                zos.putNextEntry(ZipEntry(path))
                zos.write(exportMarkdownWithFrontmatter(note.title, note.content).toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
        }
    }

    /**
     * Splits a large document into logical heading/size sections for sectioned editing.
     */
    fun splitIntoSections(content: String, maxCharsPerSection: Int = 8_000): List<DocumentSection> {
        if (content.length <= maxCharsPerSection) {
            return listOf(DocumentSection(0, "المستند الكامل", content))
        }
        val lines = content.split("\n")
        val sections = mutableListOf<DocumentSection>()
        val buf = StringBuilder()
        var currentLabel = "البداية"

        fun flush() {
            if (buf.isNotEmpty() || sections.isEmpty()) {
                sections.add(DocumentSection(sections.size, currentLabel, buf.toString()))
                buf.setLength(0)
            }
        }

        for (line in lines) {
            val trimmed = line.trim()
            val isHeadingBreak = (trimmed.startsWith("# ") || trimmed.startsWith("## ")) && buf.length >= 600
            val isSizeBreak = buf.length + line.length >= maxCharsPerSection && buf.isNotEmpty()
            if (isHeadingBreak || isSizeBreak) {
                flush()
                currentLabel = if (trimmed.startsWith("#")) {
                    trimmed.trimStart('#', ' ').take(32).ifBlank { "القسم ${sections.size + 1}" }
                } else {
                    "القسم ${sections.size + 1}"
                }
            }
            if (buf.isNotEmpty()) buf.append("\n")
            buf.append(line)
        }
        flush()
        return sections
    }

    fun joinSections(sections: List<DocumentSection>): String =
        sections.joinToString("\n") { it.content }

    private fun sanitizePathSegment(raw: String): String =
        raw.trim()
            .replace(Regex("""[\\/:*?"<>|]"""), "_")
            .replace(Regex("""\s+"""), " ")
            .take(64)
}
