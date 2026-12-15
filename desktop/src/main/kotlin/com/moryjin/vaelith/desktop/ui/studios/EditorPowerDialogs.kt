package com.moryjin.vaelith.desktop.ui.studios

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Toc
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.moryjin.moriyumi.core.data.NoteTextPowerEngine
import com.moryjin.moriyumi.core.model.TocHeading
import com.moryjin.vaelith.desktop.ui.theme.VaelithDesktopTheme
import com.moryjin.vaelith.desktop.ui.theme.VaelithGlassCard
import com.moryjin.vaelith.desktop.ui.theme.VaelithPrimaryButton

/**
 * Transforms plain text into Bionic Reading [AnnotatedString] by bolding the leading
 * visual anchor of each word using [NoteTextPowerEngine.bionicAnchorLength].
 */
fun buildBionicAnnotatedString(text: String): AnnotatedString = buildAnnotatedString {
    val tokenRegex = Regex("""(\S+|\s+)""")
    tokenRegex.findAll(text).forEach { match ->
        val token = match.value
        if (token.isBlank()) {
            append(token)
        } else {
            val anchor = NoteTextPowerEngine.bionicAnchorLength(token).coerceIn(0, token.length)
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                append(token.substring(0, anchor))
            }
            if (anchor < token.length) {
                append(token.substring(anchor))
            }
        }
    }
}

@Composable
fun VisualTableBuilderDialog(
    onDismiss: () -> Unit,
    onInsertMarkdown: (String) -> Unit,
) {
    val c = VaelithDesktopTheme.colors
    var colCount by remember { mutableStateOf(3) }
    var rowCount by remember { mutableStateOf(2) }
    val headers = remember { mutableStateListOf("العنصر", "الحالة", "ملاحظة", "عمود 4", "عمود 5") }
    val cells = remember {
        mutableStateListOf(
            mutableStateListOf("البند الأول", "مكتمل", "—", "", ""),
            mutableStateListOf("البند الثاني", "قيد العمل", "—", "", ""),
            mutableStateListOf("", "", "", "", ""),
            mutableStateListOf("", "", "", "", ""),
            mutableStateListOf("", "", "", "", ""),
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        VaelithGlassCard(
            modifier = Modifier
                .widthIn(min = 520.dp, max = 760.dp)
                .padding(20.dp),
            containerColor = c.surfaceElevated,
            contentPadding = PaddingValues(20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.TableChart, contentDescription = null, tint = c.primary)
                    Text("منشئ الجداول البصري (Markdown)", style = MaterialTheme.typography.titleLarge, color = c.foreground)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق", tint = c.muted)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DimensionStepper("الأعمدة", colCount, 2, 5) { colCount = it }
                DimensionStepper("الصفوف", rowCount, 1, 5) { rowCount = it }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = c.border)
            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("رؤوس الأعمدة", style = MaterialTheme.typography.labelMedium, color = c.primary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (col in 0 until colCount) {
                        OutlinedTextField(
                            value = headers[col],
                            onValueChange = { headers[col] = it },
                            singleLine = true,
                            label = { Text("عمود ${col + 1}") },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text("صفوف البيانات", style = MaterialTheme.typography.labelMedium, color = c.muted)
                for (row in 0 until rowCount) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (col in 0 until colCount) {
                            OutlinedTextField(
                                value = cells[row][col],
                                onValueChange = { cells[row][col] = it },
                                singleLine = true,
                                placeholder = { Text("ص${row + 1} ع${col + 1}") },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                VaelithPrimaryButton(
                    text = "إدراج الجدول في الملاحظة",
                    icon = Icons.Rounded.TableChart,
                    onClick = {
                        val activeHeaders = (0 until colCount).map { headers[it] }
                        val activeRows = (0 until rowCount).map { r -> (0 until colCount).map { cIdx -> cells[r][cIdx] } }
                        val md = NoteTextPowerEngine.buildMarkdownTable(activeHeaders, activeRows)
                        onInsertMarkdown("\n$md\n")
                        onDismiss()
                    },
                )
            }
        }
    }
}

@Composable
private fun DimensionStepper(
    label: String,
    value: Int,
    min: Int,
    max: Int,
    onChange: (Int) -> Unit,
) {
    val c = VaelithDesktopTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = c.foreground)
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = c.surface,
            border = BorderStroke(1.dp, c.border),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { if (value > min) onChange(value - 1) },
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(Icons.Rounded.Remove, contentDescription = "تقليل", tint = c.muted, modifier = Modifier.size(15.dp))
                }
                Text("$value", style = MaterialTheme.typography.labelLarge, color = c.primary, modifier = Modifier.padding(horizontal = 8.dp))
                IconButton(
                    onClick = { if (value < max) onChange(value + 1) },
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "زيادة", tint = c.muted, modifier = Modifier.size(15.dp))
                }
            }
        }
    }
}

@Composable
fun AutoTocDialog(
    content: String,
    onDismiss: () -> Unit,
    onJumpToHeading: (TocHeading) -> Unit,
) {
    val c = VaelithDesktopTheme.colors
    val headings = remember(content) { NoteTextPowerEngine.extractTocHeadings(content) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        VaelithGlassCard(
            modifier = Modifier
                .widthIn(min = 400.dp, max = 560.dp)
                .padding(20.dp),
            containerColor = c.surfaceElevated,
            contentPadding = PaddingValues(20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.Toc, contentDescription = null, tint = c.primary)
                    Text("فهرس العناوين التلقائي (${headings.size})", style = MaterialTheme.typography.titleLarge, color = c.foreground)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق", tint = c.muted)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            if (headings.isEmpty()) {
                Text(
                    text = "لا توجد عناوين بعد. أضف عناوين باستخدام # أو ## أو ### لتوليد فهرس فوري قابل للقفز.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted,
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(headings) { h ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = c.surface,
                            border = BorderStroke(1.dp, c.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = ((h.level - 1) * 16).dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onJumpToHeading(h)
                                    onDismiss()
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "${"#".repeat(h.level)} ${h.title}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (h.level == 1) c.primary else c.foreground,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "سطر ${h.lineIndex + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.muted,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CollapsibleSectionsDialog(
    content: String,
    bionicEnabled: Boolean,
    onDismiss: () -> Unit,
) {
    val c = VaelithDesktopTheme.colors
    val sections = remember(content) { NoteTextPowerEngine.splitCollapsibleSections(content) }
    val expandedState = remember(content) { mutableStateListOf<Boolean>().apply { repeat(sections.size) { add(it == 0) } } }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        VaelithGlassCard(
            modifier = Modifier
                .widthIn(min = 480.dp, max = 720.dp)
                .padding(20.dp),
            containerColor = c.surfaceElevated,
            contentPadding = PaddingValues(20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.UnfoldLess, contentDescription = null, tint = c.primary)
                    Text("الأقسام القابلة للطي (${sections.size})", style = MaterialTheme.typography.titleLarge, color = c.foreground)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق", tint = c.muted)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            if (sections.isEmpty()) {
                Text("الملاحظة فارغة حالياً.", style = MaterialTheme.typography.bodySmall, color = c.muted)
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 440.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(sections.indices.toList()) { idx ->
                        val sec = sections[idx]
                        val expanded = expandedState.getOrElse(idx) { false }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = c.surface,
                            border = BorderStroke(1.dp, if (expanded) c.primary.copy(alpha = 0.55f) else c.border),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            if (idx < expandedState.size) expandedState[idx] = !expandedState[idx]
                                        },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = sec.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = c.foreground,
                                    )
                                    Icon(
                                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = null,
                                        tint = c.primary,
                                    )
                                }
                                if (expanded && sec.body.isNotBlank()) {
                                    HorizontalDivider(color = c.border)
                                    if (bionicEnabled) {
                                        Text(
                                            text = buildBionicAnnotatedString(sec.body),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = c.foreground,
                                        )
                                    } else {
                                        Text(
                                            text = sec.body,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = c.foreground,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
