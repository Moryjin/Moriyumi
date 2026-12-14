package com.moryjin.moriyumi.ui.screens

import com.moryjin.moriyumi.core.model.tr
import com.moryjin.moriyumi.core.model.trf

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.RectF as AndroidRectF
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.moryjin.moriyumi.MoriyumiViewModel
import com.moryjin.moriyumi.core.data.InkNotebookEngine
import com.moryjin.moriyumi.core.model.DefaultPenCase
import com.moryjin.moriyumi.core.model.InkNotebook
import com.moryjin.moriyumi.core.model.InkPage
import com.moryjin.moriyumi.core.model.InkToolType
import com.moryjin.moriyumi.core.ui.components.AtelierTopBar
import com.moryjin.moriyumi.core.ui.theme.MoriyumiTheme
import com.moryjin.moriyumi.core.ui.theme.parseHexColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private enum class PdfReadingMode(val labelAr: String) {
    NORMAL("☀️ عادي"),
    NIGHT("🌙 ليلي"),
    SEPIA("📜 سيبيا"),
}

/**
 * Moriyumi v7.0 «رين» (Ren) — Pro Offline PDF Viewer & Annotator:
 * - Remembers last-read page + Page Bookmarks
 * - Night / Sepia / Normal Eye-Care Filters
 * - Live Ink, Highlighter, Study Tape, Laser Pointer & Stylus-Only Palm Lock over every PDF page
 * - Flexcil-style Study Link note capture back to exact page #X
 * - Composite Annotated PDF Export via Android PdfDocument (100% offline!)
 */
@Composable
fun PdfViewerDialogScreen(
    uriString: String,
    title: String,
    vm: MoriyumiViewModel,
    onClose: () -> Unit,
    onOpenExtractedNote: (String) -> Unit,
    initialPage: Int? = null,
) {
    val c = MoriyumiTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pageCount by remember { mutableIntStateOf(0) }
    var currentPage by remember { mutableIntStateOf(initialPage?.coerceAtLeast(0) ?: 0) }
    var renderedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    var readingMode by remember { mutableStateOf(PdfReadingMode.NORMAL) }
    var annotateMode by remember { mutableStateOf(false) }
    var activePreset by remember { mutableStateOf(DefaultPenCase.PRESETS.first()) }
    var activeTool by remember { mutableStateOf(InkToolType.HIGHLIGHTER) }
    var stylusOnlyLock by remember { mutableStateOf(false) }
    var annotationNotebook by remember(uriString) { mutableStateOf<InkNotebook?>(null) }

    // Load or create persisted annotation & bookmark record for this PDF
    LaunchedEffect(uriString) {
        val nb = vm.getOrCreatePdfAnnotationNotebook(uriString, title)
        annotationNotebook = nb
        if (initialPage == null && nb.lastPageIndex > 0) {
            currentPage = nb.lastPageIndex
        }
    }

    val rendererHolder = remember(uriString) {
        runCatching {
            val pfd = context.contentResolver.openFileDescriptor(Uri.parse(uriString), "r")
                ?: error(tr("تعذر فتح ملف PDF"))
            pfd to PdfRenderer(pfd)
        }.onFailure {
            errorMsg = it.message ?: tr("تعذر فتح ملف PDF")
        }.getOrNull()
    }

    LaunchedEffect(rendererHolder) {
        val total = rendererHolder?.second?.pageCount ?: 0
        pageCount = total
        if (total > 0 && currentPage >= total) currentPage = total - 1
    }

    LaunchedEffect(rendererHolder, currentPage) {
        val renderer = rendererHolder?.second ?: return@LaunchedEffect
        if (currentPage !in 0 until renderer.pageCount) return@LaunchedEffect
        val bmp = withContext(Dispatchers.IO) {
            renderer.openPage(currentPage).use { page ->
                val targetW = (page.width * 2).coerceIn(720, 1800)
                val targetH = (page.height * 2).coerceIn(960, 2400)
                val bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                bitmap.eraseColor(AndroidColor.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                bitmap
            }
        }
        renderedBitmap = bmp
        scale = 1f
        offsetX = 0f
        offsetY = 0f
        annotationNotebook?.let { nb ->
            if (nb.lastPageIndex != currentPage) {
                val updated = nb.copy(lastPageIndex = currentPage, updatedAtMs = System.currentTimeMillis())
                annotationNotebook = updated
                vm.saveInkNotebook(updated)
            }
        }
    }

    DisposableEffect(rendererHolder) {
        onDispose {
            runCatching { rendererHolder?.second?.close() }
            runCatching { rendererHolder?.first?.close() }
        }
    }

    val pageColorFilter = remember(readingMode) {
        when (readingMode) {
            PdfReadingMode.NORMAL -> null
            PdfReadingMode.NIGHT -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        -0.92f, 0f, 0f, 0f, 238f,
                        0f, -0.92f, 0f, 0f, 242f,
                        0f, 0f, -0.88f, 0f, 248f,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                ),
            )
            PdfReadingMode.SEPIA -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        0.96f, 0.08f, 0f, 0f, 12f,
                        0.04f, 0.90f, 0f, 0f, 4f,
                        0f, 0.03f, 0.78f, 0f, -6f,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                ),
            )
        }
    }

    val nbLocal = annotationNotebook
    val activeInkPage = nbLocal?.pages?.firstOrNull { it.pageIndex == currentPage } ?: InkPage(currentPage)
    val isBookmarked = nbLocal?.bookmarkedPages?.contains(currentPage) == true

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
            .navigationBarsPadding(),
    ) {
        AtelierTopBar(
            title = title.ifBlank { tr("عارض PDF") },
            subtitle = if (pageCount > 0) trf("صفحة %1\$s من %2\$s", currentPage + 1, pageCount) else tr("عارض محلي"),
            onBack = onClose,
            actions = {
                IconButton(
                    onClick = {
                        val cur = annotationNotebook ?: return@IconButton
                        val updated = InkNotebookEngine.toggleBookmark(cur, currentPage)
                        annotationNotebook = updated
                        vm.saveInkNotebook(updated)
                    },
                ) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = tr("علامة مرجعية"),
                        tint = if (isBookmarked) c.secondary else c.foreground,
                    )
                }
                IconButton(onClick = { annotateMode = !annotateMode }) {
                    Icon(
                        imageVector = Icons.Rounded.Draw,
                        contentDescription = tr("وضع التعليق"),
                        tint = if (annotateMode) c.primary else c.foreground,
                    )
                }
                IconButton(
                    onClick = {
                        scope.launch {
                            val noteId = vm.createPdfLinkedStudyNote(
                                pdfUri = uriString,
                                pdfTitle = title.ifBlank { tr("ملف PDF") },
                                pageIndex = currentPage,
                                excerpt = trf("ملاحظة دراسية مرتبطة بصفحة %1\$s من «%2\$s».", currentPage + 1, title),
                            )
                            Toast.makeText(context, trf("تم إنشاء ملاحظة مرتبطة بصفحة %1\$s", currentPage + 1), Toast.LENGTH_SHORT).show()
                            onOpenExtractedNote(noteId)
                        }
                    },
                ) {
                    Icon(Icons.Rounded.Link, contentDescription = tr("رابط Flexcil للصفحة"), tint = c.primary)
                }
                IconButton(
                    onClick = {
                        val renderer = rendererHolder?.second ?: return@IconButton
                        val nb = annotationNotebook
                        scope.launch {
                            val exported = withContext(Dispatchers.IO) {
                                exportAnnotatedPdfFile(context.cacheDir, renderer, nb, title)
                            }
                            if (exported != null) {
                                com.moryjin.moriyumi.MoriyumiNoteTools.shareCacheFile(
                                    context = context,
                                    file = exported,
                                    mimeType = "application/pdf",
                                    chooserTitle = tr("تصدير PDF المعلَّق"),
                                ).onFailure {
                                    Toast.makeText(context, tr("تعذر تصدير PDF المعلَّق"), Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                Toast.makeText(context, tr("تعذر تصدير PDF المعلَّق"), Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                ) {
                    Icon(Icons.Rounded.IosShare, contentDescription = tr("تصدير PDF معلَّق"), tint = c.foreground)
                }
            },
        )

        // Reading Mode + Extract + Bookmarks Quick Strip
        LazyRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items(PdfReadingMode.entries) { m ->
                val active = readingMode == m
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) c.primary.copy(alpha = 0.22f) else c.surfaceTint.copy(alpha = 0.4f),
                    border = BorderStroke(1.dp, if (active) c.primary else c.border),
                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { readingMode = m },
                ) {
                    Text(tr(m.labelAr), style = MaterialTheme.typography.labelSmall, color = if (active) c.primary else c.foreground, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                }
            }
            item {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = c.surfaceTint.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, c.border),
                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable {
                        scope.launch {
                            vm.importDocumentFromUri(Uri.parse(uriString))
                                .onSuccess { (noteId, _) ->
                                    Toast.makeText(context, tr("تم استخراج النص كملاحظة"), Toast.LENGTH_SHORT).show()
                                    onOpenExtractedNote(noteId)
                                }
                        }
                    },
                ) {
                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Description, contentDescription = null, tint = c.primary, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(tr("استخراج النص"), style = MaterialTheme.typography.labelSmall, color = c.foreground)
                    }
                }
            }
            if (nbLocal != null && nbLocal.bookmarkedPages.isNotEmpty()) {
                items(nbLocal.bookmarkedPages) { bmPage ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = c.secondary.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, c.secondary.copy(alpha = 0.5f)),
                        modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { currentPage = bmPage },
                    ) {
                        Text(trf("🔖 ص %1\$s", bmPage + 1), style = MaterialTheme.typography.labelSmall, color = c.secondary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp))
                    }
                }
            }
        }

        // Annotation Toolbar (when Annotate Mode is ON)
        if (annotateMode) {
            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items(DefaultPenCase.PRESETS) { preset ->
                    val col = parseHexColor(preset.colorHex, c.primary)
                    val active = activePreset.id == preset.id && activeTool == preset.tool
                    Surface(
                        shape = CircleShape,
                        color = if (active) col.copy(alpha = 0.3f) else c.surfaceTint.copy(alpha = 0.4f),
                        border = BorderStroke(if (active) 2.dp else 1.dp, if (active) col else c.border),
                        modifier = Modifier.size(32.dp).clip(CircleShape).clickable {
                            activePreset = preset
                            activeTool = preset.tool
                        },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(col))
                        }
                    }
                }
                item {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (activeTool == InkToolType.STUDY_TAPE) c.primary.copy(alpha = 0.22f) else c.surfaceTint.copy(alpha = 0.4f),
                        modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { activeTool = InkToolType.STUDY_TAPE },
                    ) {
                        Text(tr("🩹 شريط"), style = MaterialTheme.typography.labelSmall, color = c.foreground, modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp))
                    }
                }
                item {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (activeTool == InkToolType.LASER_POINTER) c.primary.copy(alpha = 0.22f) else c.surfaceTint.copy(alpha = 0.4f),
                        modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { activeTool = InkToolType.LASER_POINTER },
                    ) {
                        Text(tr("🔴 ليزر"), style = MaterialTheme.typography.labelSmall, color = c.foreground, modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp))
                    }
                }
                item {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (activeTool == InkToolType.ERASER) c.primary.copy(alpha = 0.22f) else c.surfaceTint.copy(alpha = 0.4f),
                        modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { activeTool = InkToolType.ERASER },
                    ) {
                        Text(tr("🧹 ممحاة"), style = MaterialTheme.typography.labelSmall, color = c.foreground, modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp))
                    }
                }
                item {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (stylusOnlyLock) c.secondary.copy(alpha = 0.22f) else c.surfaceTint.copy(alpha = 0.4f),
                        modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { stylusOnlyLock = !stylusOnlyLock },
                    ) {
                        Text(if (stylusOnlyLock) tr("🖐️ قلم فقط") else tr("🖐️ لمس+قلم"), style = MaterialTheme.typography.labelSmall, color = c.foreground, modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp))
                    }
                }
                item {
                    IconButton(
                        onClick = {
                            val cur = annotationNotebook ?: return@IconButton
                            val updated = InkNotebookEngine.undoLastStroke(cur, currentPage)
                            annotationNotebook = updated
                            vm.saveInkNotebook(updated)
                        },
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = tr("تراجع"), tint = c.foreground, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Main PDF Page + Normalized Ink/StudyTape Overlay
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(10.dp)
                .then(
                    if (!annotateMode) {
                        Modifier.pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                scale = (scale * zoom).coerceIn(1f, 3.5f)
                                if (scale > 1.02f) {
                                    offsetX += pan.x
                                    offsetY += pan.y
                                } else {
                                    offsetX = 0f
                                    offsetY = 0f
                                }
                            }
                        }
                    } else Modifier,
                ),
            contentAlignment = Alignment.Center,
        ) {
            val err = errorMsg
            val bmp = renderedBitmap
            when {
                err != null -> Text(err, style = MaterialTheme.typography.bodyMedium, color = c.error)
                bmp != null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offsetX
                                translationY = offsetY
                            },
                    ) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = tr("صفحة PDF"),
                            contentScale = ContentScale.Fit,
                            colorFilter = pageColorFilter,
                            modifier = Modifier.fillMaxSize(),
                        )
                        if (annotateMode || activeInkPage.strokes.isNotEmpty() || activeInkPage.studyTapes.isNotEmpty()) {
                            InkAnnotationCanvasOverlay(
                                page = activeInkPage,
                                paperTemplate = null,
                                activeTool = if (annotateMode) activeTool else InkToolType.STUDY_TAPE,
                                activePreset = activePreset,
                                stylusOnlyLock = if (annotateMode) stylusOnlyLock else false,
                                onStrokeCommitted = { stroke ->
                                    if (!annotateMode) return@InkAnnotationCanvasOverlay
                                    val cur = annotationNotebook ?: return@InkAnnotationCanvasOverlay
                                    val updated = InkNotebookEngine.appendStroke(cur, currentPage, stroke)
                                    annotationNotebook = updated
                                    vm.saveInkNotebook(updated)
                                },
                                onEraseAt = { nx, ny ->
                                    if (!annotateMode) return@InkAnnotationCanvasOverlay
                                    val cur = annotationNotebook ?: return@InkAnnotationCanvasOverlay
                                    val updated = InkNotebookEngine.eraseStrokesNear(cur, currentPage, nx, ny)
                                    annotationNotebook = updated
                                    vm.saveInkNotebook(updated)
                                },
                                onAddStudyTape = { strip ->
                                    if (!annotateMode) return@InkAnnotationCanvasOverlay
                                    val cur = annotationNotebook ?: return@InkAnnotationCanvasOverlay
                                    val updated = InkNotebookEngine.addStudyTape(cur, currentPage, strip)
                                    annotationNotebook = updated
                                    vm.saveInkNotebook(updated)
                                },
                                onToggleStudyTapeAt = { nx, ny ->
                                    val cur = annotationNotebook ?: return@InkAnnotationCanvasOverlay
                                    val updated = InkNotebookEngine.toggleStudyTapeAt(cur, currentPage, nx, ny)
                                    annotationNotebook = updated
                                    vm.saveInkNotebook(updated)
                                },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }
                else -> CircularProgressIndicator(color = c.primary)
            }
        }

        if (pageCount > 1) {
            Surface(
                color = c.surface,
                border = BorderStroke(1.dp, c.border),
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { if (currentPage > 0) currentPage -= 1 }, enabled = currentPage > 0) {
                        Icon(Icons.AutoMirrored.Rounded.NavigateBefore, contentDescription = tr("السابقة"), tint = c.foreground)
                    }
                    Text(trf("صفحة %1\$s / %2\$s", currentPage + 1, pageCount), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = c.primary)
                    IconButton(onClick = { if (currentPage < pageCount - 1) currentPage += 1 }, enabled = currentPage < pageCount - 1) {
                        Icon(Icons.AutoMirrored.Rounded.NavigateNext, contentDescription = tr("التالية"), tint = c.foreground)
                    }
                }
            }
        }
    }
}

private fun exportAnnotatedPdfFile(
    cacheDir: File,
    renderer: PdfRenderer,
    notebook: InkNotebook?,
    title: String,
): File? = runCatching {
    val doc = PdfDocument()
    val total = renderer.pageCount.coerceAtMost(80)
    for (i in 0 until total) {
        renderer.openPage(i).use { srcPage ->
            val w = srcPage.width.coerceIn(300, 1200)
            val h = srcPage.height.coerceIn(400, 1600)
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            bmp.eraseColor(AndroidColor.WHITE)
            srcPage.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)

            val pageInfo = PdfDocument.PageInfo.Builder(w, h, i + 1).create()
            val outPage = doc.startPage(pageInfo)
            val canvas: AndroidCanvas = outPage.canvas
            canvas.drawBitmap(bmp, 0f, 0f, null)

            val inkPage = notebook?.pages?.firstOrNull { it.pageIndex == i }
            inkPage?.strokes?.forEach { stroke ->
                if (stroke.points.size >= 2) {
                    val col = runCatching { AndroidColor.parseColor(stroke.colorHex) }.getOrDefault(AndroidColor.CYAN)
                    val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                        style = AndroidPaint.Style.STROKE
                        strokeCap = AndroidPaint.Cap.ROUND
                        strokeJoin = AndroidPaint.Join.ROUND
                        color = AndroidColor.argb(
                            (stroke.alpha.coerceIn(0.15f, 1f) * 255).toInt(),
                            AndroidColor.red(col),
                            AndroidColor.green(col),
                            AndroidColor.blue(col),
                        )
                        strokeWidth = (stroke.widthNorm * w).coerceIn(2f, 36f)
                    }
                    val path = AndroidPath().apply {
                        moveTo(stroke.points.first().x * w, stroke.points.first().y * h)
                        stroke.points.drop(1).forEach { pt -> lineTo(pt.x * w, pt.y * h) }
                    }
                    canvas.drawPath(path, paint)
                }
            }
            inkPage?.studyTapes?.filterNot { it.isRevealed }?.forEach { strip ->
                val col = runCatching { AndroidColor.parseColor(strip.colorHex) }.getOrDefault(AndroidColor.YELLOW)
                val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply { color = col }
                canvas.drawRoundRect(
                    AndroidRectF(strip.x * w, strip.y * h, (strip.x + strip.width) * w, (strip.y + strip.height) * h),
                    8f,
                    8f,
                    paint,
                )
            }
            doc.finishPage(outPage)
            bmp.recycle()
        }
    }
    val safeName = title.replace(Regex("""[\\/:*?"<>|]"""), "_").take(32).ifBlank { "moriyumi_annotated" }
    val exportDir = File(cacheDir, "exports").apply { mkdirs() }
    val outFile = File(exportDir, "${safeName}_${System.currentTimeMillis()}.pdf")
    outFile.outputStream().use { doc.writeTo(it) }
    doc.close()
    outFile
}.getOrNull()
