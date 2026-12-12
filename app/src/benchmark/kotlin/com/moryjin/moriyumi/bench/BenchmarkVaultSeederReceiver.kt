package com.moryjin.moriyumi.bench

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.util.Log
import com.moryjin.moriyumi.core.database.CustomPlanetEntity
import com.moryjin.moriyumi.core.database.FlashcardEntity
import com.moryjin.moriyumi.core.database.FolderEntity
import com.moryjin.moriyumi.core.database.InkNotebookEntity
import com.moryjin.moriyumi.core.database.MoriyumiStorage
import com.moryjin.moriyumi.core.database.NoteEntity
import com.moryjin.moriyumi.core.database.TagEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

/**
 * Benchmark-only vault seeder (compiled ONLY into the `benchmark` buildType,
 * never packaged into `release`). Seeds isolated `com.moryjin.moriyumi.bench`
 * storage with realistic 100 / 1,000 / 10,000 note vaults for reproducible
 * real-device scroll and startup benchmarks.
 */
class BenchmarkVaultSeederReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val action = intent.action.orEmpty()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val storage = MoriyumiStorage(context.applicationContext)
                when (action) {
                    ACTION_SET_VIEW -> {
                        val homeMode = intent.getStringExtra(EXTRA_HOME_MODE) ?: "LIST"
                        storage.updateSettings {
                            it.copy(
                                hasCompletedOnboardingTour = true,
                                securityEnabled = false,
                                homeViewMode = homeMode,
                            )
                        }
                        Log.i(TAG, "BENCH_VIEW_SET homeMode=$homeMode")
                        pending.resultCode = 1
                        pending.resultData = "VIEW_OK:$homeMode"
                    }
                    ACTION_SEED -> {
                        val count = intent.getIntExtra(EXTRA_COUNT, 100).coerceIn(10, 20_000)
                        val homeMode = intent.getStringExtra(EXTRA_HOME_MODE) ?: "LIST"
                        val t0 = System.currentTimeMillis()
                        seedVault(context.applicationContext, storage, count, homeMode)
                        val elapsed = System.currentTimeMillis() - t0
                        Log.i(TAG, "BENCH_SEED_DONE count=$count elapsedMs=$elapsed")
                        pending.resultCode = 1
                        pending.resultData = "SEED_OK:$count:${elapsed}ms"
                    }
                }
            } catch (t: Throwable) {
                Log.e(TAG, "BENCH_SEED_ERROR", t)
                pending.resultCode = 2
                pending.resultData = "ERROR:${t.message}"
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun seedVault(
        context: Context,
        storage: MoriyumiStorage,
        count: Int,
        homeMode: String,
    ) {
        val db = storage.db
        db.clearAllTables()

        val now = 1_797_000_000_000L
        val folderColors = listOf("#A78BFA", "#60A5FA", "#34D399", "#F59E0B", "#F472B6", "#38BDF8")
        val folders = (1..12).map { i ->
            FolderEntity(
                id = "bench-folder-$i",
                name = "مجلد اختبار $i",
                colorHex = folderColors[i % folderColors.size],
                createdAtMs = now - i * 86_400_000L,
            )
        }
        db.folderDao().upsertAll(folders)

        val tags = (1..20).map { i ->
            TagEntity(
                id = "bench-tag-$i",
                name = "وسم_$i",
                colorHex = folderColors[i % folderColors.size],
            )
        }
        db.tagDao().upsertAll(tags)

        val pdfFile = generateSamplePdf(context)
        val pdfUri = Uri.fromFile(pdfFile).toString()

        // Reusable text blocks for fast realistic note body construction
        val shortParagraph = "فكرة معمارية مترابطة مع [[ملاحظة اختبار 2]] و[[ملاحظة اختبار 5]] حول تنظيم المعرفة #أفكار #مشاريع #مراجعة وبناء مخطط عملي واضح للتنفيذ اليومي. "
        val block5k = buildString(5_200) {
            append("## القسم الأول: التحليل الميداني\n")
            repeat(32) { idx ->
                append(shortParagraph)
                if (idx % 6 == 0) append("\n- عنصر مهم رقم $idx مع رابط [[ملاحظة اختبار ${(idx % 20) + 1}]] #تخطيط\n")
            }
        }
        val block60k = buildString(61_000) {
            repeat(12) { sec ->
                append("\n## الفصل ${sec + 1}: تفاصيل المسار الهندسي\n")
                append(block5k)
            }
        }
        val block200k = buildString(202_000) {
            repeat(40) { sec ->
                append("\n## الفصل ${sec + 1}: مخطوطة طويلة لاختبار المحرر والأداء\n")
                append(block5k)
            }
        }

        val planets = listOf("earth", "mars", "jupiter", "saturn", "venus", "bench-planet-1")
        val kanban = listOf("IDEA", "IN_PROGRESS", "DONE")
        val cardColors = listOf(null, "#2A2444", "#1F3340", "#22382F", "#3D2B24", "#3B243A")
        val moods = listOf(null, "✨", "🔥", "🌿", "🌙", "💡")

        val long60kQuota = when {
            count >= 10_000 -> 10
            count >= 1_000 -> 10
            else -> 2
        }
        val medium5kQuota = when {
            count >= 10_000 -> 250
            count >= 1_000 -> 80
            else -> 15
        }
        val treeNodesCount = minOf(count - 2, 120).coerceAtLeast(10)

        val batch = ArrayList<NoteEntity>(500)
        for (i in 0 until count) {
            val isLong200k = (i == 0)
            val isPdfNote = (i == 1)
            val is60k = !isLong200k && !isPdfNote && i < (2 + long60kQuota)
            val is5k = !isLong200k && !isPdfNote && !is60k && i < (2 + long60kQuota + medium5kQuota)
            val isChecklist = (i > 1 && i % 7 == 0)

            val noteId = when {
                isLong200k -> NOTE_ID_200K
                isPdfNote -> NOTE_ID_PDF
                else -> "bench-note-$i"
            }

            val body = when {
                isLong200k -> block200k
                is60k -> block60k
                is5k -> block5k
                else -> "$shortParagraph\nملاحظة رقم $i مرتبطة بـ [[ملاحظة اختبار ${(i % 50) + 1}]] #وسم_${(i % 20) + 1} #اختبار"
            }

            val checklistJson = if (isChecklist) {
                """[{"id":"c1","text":"مراجعة الأداء","done":true},{"id":"c2","text":"قياس الإطارات","done":false},{"id":"c3","text":"توثيق النتائج","done":false}]"""
            } else {
                "[]"
            }

            val inTree = i in 2 until (2 + treeNodesCount)
            val treeId = if (inTree) "bench-tree-1" else null
            val parentId = when {
                !inTree -> null
                i == 2 -> null
                else -> "bench-note-${2 + ((i - 3) / 3)}"
            }

            val dayNum = (i % 28) + 1
            val dayStr = dayNum.toString().padStart(2, '0')
            val updatedAt = now - i * 60_000L

            batch.add(
                NoteEntity(
                    id = noteId,
                    title = when {
                        isLong200k -> "مخطوطة الأداء الكبرى (200K حرف)"
                        isPdfNote -> "مستند PDF للاختبار (12 صفحة)"
                        else -> "ملاحظة اختبار ${i + 1}"
                    },
                    content = body,
                    folderId = folders[i % folders.size].id,
                    tagIdsJson = """["bench-tag-${(i % 20) + 1}","bench-tag-${((i + 5) % 20) + 1}"]""",
                    isFavorite = (i % 11 == 0),
                    isPinned = (i < 3),
                    isTrashed = false,
                    trashedAtMs = null,
                    timeSpentSec = (i % 600).toLong(),
                    attachmentsJson = "[]",
                    createdAtMs = updatedAt - 3_600_000L,
                    updatedAtMs = updatedAt,
                    cachedWordCount = body.length / 6,
                    treeId = treeId,
                    parentNoteId = parentId,
                    treeWordGoal = 500,
                    treeVisualStyle = "SKILL_TREE_RPG",
                    treeNodeSlot = if (inTree) i - 2 else -1,
                    colorHex = cardColors[i % cardColors.size],
                    noteKind = if (isChecklist) "CHECKLIST" else "TEXT",
                    checklistJson = checklistJson,
                    moodEmoji = moods[i % moods.size],
                    kanbanStatus = kanban[i % kanban.size],
                    calendarDateKey = "2026-12-$dayStr",
                    planetId = planets[i % planets.size],
                    geoLat = if (i % 6 == 0) ((i % 120) - 60).toFloat() else null,
                    geoLon = if (i % 6 == 0) ((i % 300) - 150).toFloat() else null,
                    isSecretLocked = false,
                    sourcePdfUri = if (isPdfNote) pdfUri else null,
                    sourcePdfPage = if (isPdfNote) 0 else null,
                ),
            )
            if (batch.size >= 500) {
                db.noteDao().upsertAll(batch)
                batch.clear()
            }
        }
        if (batch.isNotEmpty()) {
            db.noteDao().upsertAll(batch)
            batch.clear()
        }

        val flashcards = (1..200).map { i ->
            FlashcardEntity(
                id = "bench-fc-$i",
                noteId = "bench-note-${(i % count).coerceAtLeast(2)}",
                front = "سؤال مراجعة متباعدة رقم $i حول بنية النظام؟",
                back = "إجابة مختصرة وواضحة للبطاقة رقم $i مع أمثلة عملية.",
                repetitions = i % 5,
                intervalDays = (i % 14) + 1,
                easeFactor = 2.5,
                nextReviewAtMs = now - (i % 10) * 3_600_000L,
                lastReviewedAtMs = now - 86_400_000L,
                createdAtMs = now - 172_800_000L,
            )
        }
        db.flashcardDao().upsertAll(flashcards)

        db.customPlanetDao().upsertAll(
            listOf(
                CustomPlanetEntity(
                    id = "bench-planet-1",
                    nameAr = "كوكب الاختبار",
                    subtitleAr = "مدار قياس الأداء",
                    primaryColorHex = "#A78BFA",
                    accentColorHex = "#D9D7E2",
                    atmosphereHex = "#6366F1",
                    radiusScale = 1.15f,
                    orbitDistance = 4.6f,
                    eccentricity = 0.08f,
                    hasRings = true,
                    moonsJson = "[]",
                    isOverrideForDefault = false,
                    createdAtMs = now,
                ),
            ),
        )

        val notebooks = (1..10).map { i ->
            InkNotebookEntity(
                id = if (i == 1) "bench-pdf-nb" else "bench-nb-$i",
                title = if (i == 1) "دفتر PDF للاختبار" else "دفتر حبر $i",
                linkedNoteId = if (i == 1) NOTE_ID_PDF else "bench-note-${i + 2}",
                sourcePdfUri = if (i == 1) pdfUri else null,
                paperTemplate = "DOTS",
                coverColorHex = folderColors[i % folderColors.size],
                pagesJson = "[]",
                penPresetsJson = "[]",
                lastPageIndex = 0,
                bookmarkedPagesJson = "[0,3,7]",
                createdAtMs = now - i * 3_600_000L,
                updatedAtMs = now - i * 1_000_000L,
            )
        }
        db.inkNotebookDao().upsertAll(notebooks)

        storage.updateSettings {
            it.copy(
                hasCompletedOnboardingTour = true,
                securityEnabled = false,
                homeViewMode = homeMode,
                reduceMotion = false,
            )
        }
    }

    private fun generateSamplePdf(context: Context): File {
        val file = File(context.filesDir, "bench_sample_12p.pdf")
        if (file.exists() && file.length() > 1_000L) return file
        val doc = PdfDocument()
        val titlePaint = Paint().apply {
            color = Color.BLACK
            textSize = 24f
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.DKGRAY
            textSize = 14f
            isAntiAlias = true
        }
        for (p in 1..12) {
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, p).create()
            val page = doc.startPage(pageInfo)
            page.canvas.drawColor(Color.WHITE)
            page.canvas.drawText("Moriyumi Benchmark PDF — Page $p / 12", 40f, 64f, titlePaint)
            for (line in 0 until 32) {
                page.canvas.drawText(
                    "Line ${line + 1}: Performance baseline sample content for real-device PDF scroll measurement.",
                    40f,
                    110f + line * 21f,
                    bodyPaint,
                )
            }
            doc.finishPage(page)
        }
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    companion object {
        const val TAG = "MoriyumiBench"
        const val ACTION_SEED = "com.moryjin.moriyumi.bench.SEED"
        const val ACTION_SET_VIEW = "com.moryjin.moriyumi.bench.SET_VIEW"
        const val EXTRA_COUNT = "count"
        const val EXTRA_HOME_MODE = "homeMode"
        const val NOTE_ID_200K = "bench-note-200k"
        const val NOTE_ID_PDF = "bench-note-pdf"
    }
}
