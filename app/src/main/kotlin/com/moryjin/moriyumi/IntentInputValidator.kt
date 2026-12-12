package com.moryjin.moriyumi

import java.io.File

/**
 * Stage 3P (P3-05 & P3-06):
 * Strict boundary validation for incoming exported Activity Intents (ACTION_SEND, deep links)
 * and canonical path confinement for FileProvider exports.
 */
object IntentInputValidator {
    const val MAX_SHARED_TEXT_CHARS = 500_000
    const val MAX_SHARED_SUBJECT_CHARS = 512
    const val MAX_NOTE_ID_CHARS = 128
    private val SAFE_NOTE_ID_REGEX = Regex("^[A-Za-z0-9_\\-:.]{1,128}$")

    fun validateNoteId(rawId: String?): String? {
        val trimmed = rawId?.trim().orEmpty()
        if (trimmed.isEmpty() || trimmed.length > MAX_NOTE_ID_CHARS) return null
        return if (SAFE_NOTE_ID_REGEX.matches(trimmed)) trimmed else null
    }

    fun validateSharedText(
        mimeType: String?,
        rawText: String?,
        rawSubject: String?,
    ): Result<Pair<String, String?>> = runCatching {
        val mime = mimeType?.trim()?.lowercase().orEmpty()
        require(mime.startsWith("text/")) { "نوع المحتوى المشارك غير مدعوم" }
        val text = rawText?.replace("\u0000", "").orEmpty()
        require(text.isNotBlank()) { "النص المشارك فارغ" }
        require(text.length <= MAX_SHARED_TEXT_CHARS) { "النص المشارك يتجاوز الحد الآمن (${MAX_SHARED_TEXT_CHARS} حرف)" }
        val cleanSubject = rawSubject
            ?.replace("\u0000", "")
            ?.trim()
            ?.take(MAX_SHARED_SUBJECT_CHARS)
            ?.ifBlank { null }
        text to cleanSubject
    }

    fun validateSharedImageUri(
        declaredMime: String?,
        scheme: String?,
        authority: String?,
        appPackageName: String,
        resolvedMime: String?,
    ): Result<Unit> = runCatching {
        val normDeclared = declaredMime?.trim()?.lowercase().orEmpty()
        require(normDeclared.startsWith("image/")) { "نوع الصورة غير صالح" }
        require(scheme.equals("content", ignoreCase = true)) { "مصدر الصورة غير مسموح (يجب أن يكون content://)" }
        val auth = authority?.trim()?.lowercase().orEmpty()
        val ownPkg = appPackageName.trim().lowercase()
        require(auth.isNotEmpty()) { "مصدر URI غير مكتمل" }
        require(auth != "$ownPkg.fileprovider" && auth != ownPkg && !auth.startsWith("$ownPkg.")) {
            "لا يُسمح بإعادة مشاركة ملفات داخلية خاصة بالتطبيق"
        }
        if (!resolvedMime.isNullOrBlank()) {
            require(resolvedMime.trim().lowercase().startsWith("image/")) {
                "نوع MIME الفعلي للملف ليس صورة"
            }
        }
    }

    /**
     * Verifies via canonical paths that [targetFile] resides strictly inside `<cacheDir>/exports/`,
     * preventing traversal (`..`), sibling-prefix tricks (`exports_evil`), or exposure of `filesDir`/`databases`.
     */
    fun isFileConfinedToExportsDir(cacheDir: File, targetFile: File): Boolean = runCatching {
        val exportsRoot = File(cacheDir, "exports").canonicalFile
        val resolvedTarget = targetFile.canonicalFile
        val rootPath = exportsRoot.path
        val targetPath = resolvedTarget.path
        targetPath != rootPath && targetPath.startsWith(rootPath + File.separator)
    }.getOrDefault(false)
}
