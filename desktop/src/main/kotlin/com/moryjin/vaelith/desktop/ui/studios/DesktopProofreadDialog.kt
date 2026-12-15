package com.moryjin.vaelith.desktop.ui.studios

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.moryjin.moriyumi.core.data.ProofreadIssue
import com.moryjin.vaelith.desktop.ui.theme.VaelithDesktopTheme

@Composable
internal fun DesktopProofreadDialog(
    issues: List<ProofreadIssue>,
    onApplyOne: (ProofreadIssue) -> Unit,
    onApplyAll: () -> Unit,
    onDismiss: () -> Unit,
) {
    val c = VaelithDesktopTheme.colors
    val fixableCount = issues.count { it.canAutoFix }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Spellcheck, contentDescription = null, tint = c.primary, modifier = Modifier.size(22.dp))
                Text("التدقيق اللغوي والإملائي", style = MaterialTheme.typography.titleMedium, color = c.foreground)
            }
        },
        text = {
            if (issues.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = c.success.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, c.success.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = c.success, modifier = Modifier.size(24.dp))
                        Text(
                            "النص سليم تماماً! لم يتم العثور على أخطاء إملائية أو تنسيقية.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.foreground,
                        )
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "تم العثور على ${issues.size} ملاحظة لغوية (تدقيق محلي بلا إنترنت)",
                        style = MaterialTheme.typography.labelMedium,
                        color = c.muted,
                    )
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(issues, key = { "${it.start}_${it.end}_${it.original}" }) { issue ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = c.background.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, c.border),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Surface(shape = RoundedCornerShape(8.dp), color = c.primary.copy(alpha = 0.16f)) {
                                            Text(
                                                text = issue.category.labelAr,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = c.primary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            )
                                        }
                                        if (issue.canAutoFix) {
                                            TextButton(
                                                onClick = { onApplyOne(issue) },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                            ) {
                                                Text("تصحيح", color = c.secondary, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = issue.original.replace(" ", "␣"),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = c.error,
                                            textDecoration = TextDecoration.LineThrough,
                                        )
                                        Text("←", color = c.muted)
                                        Text(
                                            text = issue.suggestion.replace(" ", "␣"),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = c.success,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    Text(issue.reason, style = MaterialTheme.typography.labelSmall, color = c.muted)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (fixableCount > 0) {
                Button(
                    onClick = onApplyAll,
                    colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("تصحيح الكل ($fixableCount)")
                }
            } else {
                TextButton(onClick = onDismiss) { Text("تم", color = c.primary) }
            }
        },
        dismissButton = {
            if (fixableCount > 0) {
                TextButton(onClick = onDismiss) { Text("إغلاق", color = c.muted) }
            }
        },
    )
}
