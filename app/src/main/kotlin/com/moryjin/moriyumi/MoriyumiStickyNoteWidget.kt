package com.moryjin.moriyumi

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.widget.RemoteViews
import com.moryjin.moriyumi.core.model.NoteItem
import com.moryjin.moriyumi.core.model.deriveDisplayTitle

private const val STICKY_WIDGET_PREFS = "moriyumi_sticky_widget_v7"

/**
 * Moriyumi v7.0 «رين» (Ren) — ColorNote-inspired Mori Glass Sticky Note Home Widget.
 * Displays the user's pinned or latest colored note / checklist right on Android Home Screen.
 */
class MoriyumiStickyNoteWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val prefs = context.getSharedPreferences(STICKY_WIDGET_PREFS, Context.MODE_PRIVATE)
        val noteId = prefs.getString(KEY_NOTE_ID, null)
        val title = prefs.getString(KEY_TITLE, "ملاحظة لاصقة — موريومي") ?: "ملاحظة لاصقة"
        val body = prefs.getString(KEY_BODY, "ثبّت أي ملاحظة ملونة أو قائمة مهام لتظهر هنا فوراً") ?: ""
        val badge = prefs.getString(KEY_BADGE, "v7.0 «رين»") ?: "v7.0 «رين»"
        val colorHex = prefs.getString(KEY_COLOR_HEX, "#38BDF8") ?: "#38BDF8"

        val bgBmp = renderStickyBackdrop(colorHex)

        for (widgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_moriyumi_sticky)
            views.setImageViewBitmap(R.id.widget_sticky_bg, bgBmp)
            views.setTextViewText(R.id.widget_sticky_title, title)
            views.setTextViewText(R.id.widget_sticky_badge, badge)
            views.setTextViewText(R.id.widget_sticky_body, body)

            val openIntent = Intent(context, MainActivity::class.java).apply {
                if (!noteId.isNullOrBlank()) {
                    action = MainActivity.ACTION_OPEN_NOTE
                    putExtra(MainActivity.EXTRA_OPEN_NOTE_ID, noteId)
                } else {
                    action = MoriyumiQuickNoteWidget.ACTION_QUICK_NEW_NOTE
                }
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pending = PendingIntent.getActivity(
                context,
                307,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_sticky_root, pending)
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }

    private fun renderStickyBackdrop(colorHex: String): Bitmap {
        val w = 420
        val h = 300
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val accent = runCatching { Color.parseColor(colorHex) }.getOrDefault(Color.parseColor("#38BDF8"))
        val topTint = Color.argb(
            238,
            (Color.red(accent) * 0.28f + 9).toInt().coerceIn(0, 255),
            (Color.green(accent) * 0.28f + 16).toInt().coerceIn(0, 255),
            (Color.blue(accent) * 0.28f + 30).toInt().coerceIn(0, 255),
        )
        val bottomTint = Color.parseColor("#EE081224")
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), topTint, bottomTint, Shader.TileMode.CLAMP)
        }
        val rect = RectF(4f, 4f, w - 4f, h - 4f)
        canvas.drawRoundRect(rect, 34f, 34f, bgPaint)

        // Top colored Mori Glass ribbon
        val ribbonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
        canvas.drawRoundRect(RectF(24f, 12f, w - 24f, 20f), 4f, 4f, ribbonPaint)

        // Specular rim
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.6f
            color = Color.argb(120, Color.red(accent), Color.green(accent), Color.blue(accent))
        }
        canvas.drawRoundRect(rect, 34f, 34f, rimPaint)
        return bmp
    }

    companion object {
        private const val KEY_NOTE_ID = "note_id"
        private const val KEY_TITLE = "title"
        private const val KEY_BODY = "body"
        private const val KEY_BADGE = "badge"
        private const val KEY_COLOR_HEX = "color_hex"

        fun refreshFromNotes(context: Context, notes: List<NoteItem>) {
            val active = notes.filter { !it.isTrashed && !it.isSecretLocked }
            val chosen = active.firstOrNull { it.isPinned && !it.colorHex.isNullOrBlank() }
                ?: active.firstOrNull { it.isPinned }
                ?: active.firstOrNull { !it.colorHex.isNullOrBlank() }
                ?: active.firstOrNull()

            val prefs = context.getSharedPreferences(STICKY_WIDGET_PREFS, Context.MODE_PRIVATE)
            if (chosen != null) {
                val title = deriveDisplayTitle(chosen.title, chosen.content)
                val body = if (chosen.checklistItems.isNotEmpty()) {
                    chosen.checklistItems.take(5).joinToString("\n") {
                        (if (it.isDone) "✓ " else "○ ") + it.text
                    }
                } else {
                    chosen.content.trim().take(210).ifBlank { "اضغط للكتابة..." }
                }
                val badge = if (chosen.checklistItems.isNotEmpty()) {
                    val done = chosen.checklistItems.count { it.isDone }
                    "☑️ $done/${chosen.checklistItems.size}"
                } else {
                    chosen.moodEmoji ?: "📌 لاصقة"
                }
                prefs.edit()
                    .putString(KEY_NOTE_ID, chosen.id)
                    .putString(KEY_TITLE, title)
                    .putString(KEY_BODY, body)
                    .putString(KEY_BADGE, badge)
                    .putString(KEY_COLOR_HEX, chosen.colorHex ?: "#38BDF8")
                    .apply()
            } else {
                // SEC-06: clear stale plaintext when all remaining notes are deleted or locked
                prefs.edit().clear().apply()
            }

            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, MoriyumiStickyNoteWidget::class.java))
            if (ids.isNotEmpty()) {
                val updateIntent = Intent(context, MoriyumiStickyNoteWidget::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                context.sendBroadcast(updateIntent)
            }
        }
    }
}
