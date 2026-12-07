package com.moryjin.moriyumi.ui.screens

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.moryjin.moriyumi.MoriyumiViewModel
import com.moryjin.moriyumi.core.ui.components.AtelierTopBar
import com.moryjin.moriyumi.core.ui.theme.MoriyumiTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 100% Native Offline PDF Viewer powered by Android PdfRenderer with pinch-zoom
 * and 1-tap text extraction into a Moriyumi note.
 */
@Composable
fun PdfViewerDialogScreen(
    uriString: String,
    title: String,
    vm: MoriyumiViewModel,
    onClose: () -> Unit,
    onOpenExtractedNote: (String) -> Unit,
) {
    val c = MoriyumiTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pageCount by remember { mutableIntStateOf(0) }
    var currentPage by remember { mutableIntStateOf(0) }
    var renderedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    val rendererHolder = remember(uriString) {
        runCatching {
            val pfd = context.contentResolver.openFileDescriptor(Uri.parse(uriString), "r")
                ?: error("تعذر فتح ملف PDF")
            pfd to PdfRenderer(pfd)
        }.onFailure {
            errorMsg = it.message ?: "تعذر فتح ملف PDF"
        }.getOrNull()
    }

    LaunchedEffect(rendererHolder) {
        pageCount = rendererHolder?.second?.pageCount ?: 0
    }

    LaunchedEffect(rendererHolder, currentPage) {
        val renderer = rendererHolder?.second ?: return@LaunchedEffect
        if (currentPage !in 0 until renderer.pageCount) return@LaunchedEffect
        val bmp = withContext(Dispatchers.IO) {
            renderer.openPage(currentPage).use { page ->
                val targetW = (page.width * 2).coerceIn(720, 1800)
                val targetH = (page.height * 2).coerceIn(960, 2400)
                val bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                bitmap.eraseColor(android.graphics.Color.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                bitmap
            }
        }
        renderedBitmap = bmp
        scale = 1f
        offsetX = 0f
        offsetY = 0f
    }

    DisposableEffect(rendererHolder) {
        onDispose {
            runCatching { rendererHolder?.second?.close() }
            runCatching { rendererHolder?.first?.close() }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background),
    ) {
        AtelierTopBar(
            title = title.ifBlank { "عارض PDF" },
            subtitle = if (pageCount > 0) "صفحة ${currentPage + 1} من $pageCount" else "عارض محلي",
            onBack = onClose,
            actions = {
                Button(
                    onClick = {
                        scope.launch {
                            vm.importDocumentFromUri(Uri.parse(uriString))
                                .onSuccess { (noteId, _) ->
                                    Toast.makeText(context, "تم استخراج النص كملاحظة جديدة", Toast.LENGTH_SHORT).show()
                                    onOpenExtractedNote(noteId)
                                }
                                .onFailure { err ->
                                    Toast.makeText(context, err.message ?: "تعذر استخراج النص", Toast.LENGTH_LONG).show()
                                }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                ) {
                    Icon(Icons.Rounded.Description, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("استخراج كملاحظة")
                }
            },
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(12.dp)
                .pointerInput(Unit) {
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
                },
            contentAlignment = Alignment.Center,
        ) {
            when {
                errorMsg != null -> {
                    Text(errorMsg!!, style = MaterialTheme.typography.bodyMedium, color = c.error)
                }
                renderedBitmap != null -> {
                    Image(
                        bitmap = renderedBitmap!!.asImageBitmap(),
                        contentDescription = "صفحة PDF",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offsetX
                                translationY = offsetY
                            },
                    )
                }
                else -> {
                    CircularProgressIndicator(color = c.primary)
                }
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
                    IconButton(
                        onClick = { if (currentPage > 0) currentPage -= 1 },
                        enabled = currentPage > 0,
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.NavigateBefore, contentDescription = "السابقة", tint = c.foreground)
                    }
                    Text("صفحة ${currentPage + 1} / $pageCount", style = MaterialTheme.typography.titleSmall, color = c.primary)
                    IconButton(
                        onClick = { if (currentPage < pageCount - 1) currentPage += 1 },
                        enabled = currentPage < pageCount - 1,
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.NavigateNext, contentDescription = "التالية", tint = c.foreground)
                    }
                }
            }
        }
    }
}
