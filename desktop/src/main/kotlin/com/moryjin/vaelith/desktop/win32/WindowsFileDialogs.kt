package com.moryjin.vaelith.desktop.win32

import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import java.io.FilenameFilter
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import javax.swing.JFileChooser
import javax.swing.SwingUtilities
import javax.swing.UIManager

/**
 * Native Windows file and folder picker wrappers backed by AWT [FileDialog]
 * and system-themed [JFileChooser], returning clean [Path] instances.
 */
object WindowsFileDialogs {

    private val lafInitialized = AtomicBoolean(false)

    fun pickOpenFile(
        parent: Frame? = null,
        title: String = "اختيار ملف",
        allowedExtensions: List<String> = emptyList(),
        initialDirectory: Path? = null,
    ): Path? = runOnEdtBlocking {
        val normalizedExts = normalizeExtensions(allowedExtensions)
        val dialog = FileDialog(parent, title, FileDialog.LOAD).apply {
            initialDirectory?.takeIf { Files.isDirectory(it) }?.let { directory = it.toAbsolutePath().toString() }
            if (normalizedExts.isNotEmpty()) {
                file = normalizedExts.joinToString(";") { "*.$it" }
                filenameFilter = FilenameFilter { _, name ->
                    val lower = name.lowercase()
                    normalizedExts.any { ext -> lower.endsWith(".$ext") }
                }
            }
            isVisible = true
        }
        try {
            val dir = dialog.directory ?: return@runOnEdtBlocking null
            val selectedFile = dialog.file ?: return@runOnEdtBlocking null
            Paths.get(dir, selectedFile)
        } finally {
            dialog.dispose()
        }
    }

    fun pickSaveFile(
        parent: Frame? = null,
        title: String = "حفظ ملف",
        defaultFileName: String = "",
        allowedExtensions: List<String> = emptyList(),
        initialDirectory: Path? = null,
    ): Path? = runOnEdtBlocking {
        val normalizedExts = normalizeExtensions(allowedExtensions)
        val dialog = FileDialog(parent, title, FileDialog.SAVE).apply {
            initialDirectory?.takeIf { Files.isDirectory(it) }?.let { directory = it.toAbsolutePath().toString() }
            if (defaultFileName.isNotBlank()) {
                file = defaultFileName
            } else if (normalizedExts.isNotEmpty()) {
                file = "*.${normalizedExts.first()}"
            }
            if (normalizedExts.isNotEmpty()) {
                filenameFilter = FilenameFilter { _, name ->
                    val lower = name.lowercase()
                    normalizedExts.any { ext -> lower.endsWith(".$ext") }
                }
            }
            isVisible = true
        }
        try {
            val dir = dialog.directory ?: return@runOnEdtBlocking null
            val rawName = dialog.file ?: return@runOnEdtBlocking null
            val finalName = if (
                normalizedExts.isNotEmpty() &&
                normalizedExts.none { ext -> rawName.lowercase().endsWith(".$ext") }
            ) {
                "$rawName.${normalizedExts.first()}"
            } else {
                rawName
            }
            Paths.get(dir, finalName)
        } finally {
            dialog.dispose()
        }
    }

    fun pickDirectory(
        parent: Frame? = null,
        title: String = "اختيار مجلد",
        initialDirectory: Path? = null,
    ): Path? = runOnEdtBlocking {
        ensureSystemLookAndFeel()
        val startDir: File? = initialDirectory
            ?.takeIf { Files.isDirectory(it) }
            ?.toFile()
        val chooser = JFileChooser(startDir).apply {
            dialogTitle = title
            fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
            isAcceptAllFileFilterUsed = false
        }
        val result = chooser.showOpenDialog(parent)
        if (result == JFileChooser.APPROVE_OPTION) {
            chooser.selectedFile?.toPath()
        } else {
            null
        }
    }

    private fun normalizeExtensions(extensions: List<String>): List<String> =
        extensions.mapNotNull { ext ->
            val cleaned = ext.trim().removePrefix("*.").removePrefix(".").lowercase()
            cleaned.takeIf { it.isNotEmpty() }
        }.distinct()

    private fun ensureSystemLookAndFeel() {
        if (lafInitialized.compareAndSet(false, true)) {
            runCatching {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName())
            }
        }
    }

    private fun <T> runOnEdtBlocking(block: () -> T): T {
        if (SwingUtilities.isEventDispatchThread()) {
            return block()
        }
        val ref = AtomicReference<T>()
        val err = AtomicReference<Throwable?>()
        SwingUtilities.invokeAndWait {
            try {
                ref.set(block())
            } catch (t: Throwable) {
                err.set(t)
            }
        }
        err.get()?.let { throw it }
        return ref.get()
    }
}
