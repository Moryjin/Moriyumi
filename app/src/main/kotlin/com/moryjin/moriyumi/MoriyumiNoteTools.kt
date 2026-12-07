package com.moryjin.moriyumi

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import java.io.OutputStream

data class ChecklistLineItem(
    val lineIndex: Int,
    val checked: Boolean,
    val label: String,
)

object MoriyumiNoteTools {
    private val checklistRegex = Regex("""^(\s*[-*]\s*)\[([ xX])]\s*(.*)$""")

    fun parseChecklistItems(content: String): List<ChecklistLineItem> {
        if (content.isBlank()) return emptyList()
        return content.lines().mapIndexedNotNull { index, raw ->
            val match = checklistRegex.matchEntire(raw) ?: return@mapIndexedNotNull null
            val checked = match.groupValues[2].equals("x", ignoreCase = true)
            val label = match.groupValues[3].trim()
            ChecklistLineItem(
                lineIndex = index,
                checked = checked,
                label = label.ifEmpty { "مهمة بدون عنوان" },
            )
        }
    }

    fun toggleChecklistItem(content: String, lineIndex: Int): String {
        val lines = content.lines().toMutableList()
        if (lineIndex !in lines.indices) return content
        val match = checklistRegex.matchEntire(lines[lineIndex]) ?: return content
        val prefix = match.groupValues[1]
        val wasChecked = match.groupValues[2].equals("x", ignoreCase = true)
        val rest = match.groupValues[3]
        val nextMark = if (wasChecked) " " else "x"
        lines[lineIndex] = "$prefix[$nextMark] $rest"
        return lines.joinToString("\n")
    }

    fun exportMarkdown(title: String, content: String): String {
        val cleanTitle = title.trim().ifEmpty { "ملاحظة بدون عنوان" }
        return "# $cleanTitle\n\n${content.trim()}\n"
    }

    fun exportPdfToStream(title: String, content: String, out: OutputStream) {
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 44
        val textWidth = pageWidth - (margin * 2)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#181A20")
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2B2E38")
            textSize = 13f
        }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D99B26")
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7A8091")
            textSize = 10f
        }

        val cleanTitle = title.trim().ifEmpty { "ملاحظة Moriyumi" }
        val paragraphs = content.replace("\r\n", "\n").split("\n")

        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas

        // Header bar & title on first page
        canvas.drawRect(margin.toFloat(), 36f, (pageWidth - margin).toFloat(), 40f, accentPaint)
        val titleLayout = StaticLayout.Builder.obtain(cleanTitle, 0, cleanTitle.length, titlePaint, textWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(4f, 1.15f)
            .build()
        canvas.save()
        canvas.translate(margin.toFloat(), 54f)
        titleLayout.draw(canvas)
        canvas.restore()

        var cursorY = 64f + titleLayout.height

        for (para in paragraphs) {
            val lineText = if (para.isBlank()) " " else para
            val layout = StaticLayout.Builder.obtain(lineText, 0, lineText.length, bodyPaint, textWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(3f, 1.25f)
                .build()
            if (cursorY + layout.height > pageHeight - 64) {
                canvas.drawText("Moriyumi · $pageNum", margin.toFloat(), (pageHeight - 26).toFloat(), footerPaint)
                doc.finishPage(page)
                pageNum += 1
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                cursorY = 48f
            }
            canvas.save()
            canvas.translate(margin.toFloat(), cursorY)
            layout.draw(canvas)
            canvas.restore()
            cursorY += layout.height + 6f
        }

        canvas.drawText("Moriyumi · $pageNum", margin.toFloat(), (pageHeight - 26).toFloat(), footerPaint)
        doc.finishPage(page)
        try {
            doc.writeTo(out)
        } finally {
            doc.close()
        }
    }
}
