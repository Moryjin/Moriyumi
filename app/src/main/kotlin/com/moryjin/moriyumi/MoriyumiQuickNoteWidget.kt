package com.moryjin.moriyumi

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

class MoriyumiQuickNoteWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val noteCount = prefs.getInt(KEY_NOTE_COUNT, 0)
        val streak = prefs.getInt(KEY_STREAK, 0)
        for (widgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_moriyumi_quick_note)
            views.setTextViewText(
                R.id.widget_moriyumi_stats,
                if (noteCount > 0) "$noteCount ملاحظة · التزام $streak يوم" else "مرسم الملاحظات جاهز",
            )
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPending = PendingIntent.getActivity(
                context,
                101,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_moriyumi_root, openPending)

            val newNoteIntent = Intent(context, MainActivity::class.java).apply {
                action = ACTION_QUICK_NEW_NOTE
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val newNotePending = PendingIntent.getActivity(
                context,
                102,
                newNoteIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_moriyumi_new_btn, newNotePending)

            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }

    companion object {
        const val ACTION_QUICK_NEW_NOTE = "com.moryjin.moriyumi.ACTION_QUICK_NEW_NOTE"
        private const val PREFS_NAME = "moriyumi_widget_cache"
        private const val KEY_NOTE_COUNT = "note_count"
        private const val KEY_STREAK = "streak_days"

        fun refreshAll(context: Context, noteCount: Int, streakDays: Int) {
            runCatching {
                context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putInt(KEY_NOTE_COUNT, noteCount)
                    .putInt(KEY_STREAK, streakDays)
                    .apply()
                val mgr = AppWidgetManager.getInstance(context)
                val ids = mgr.getAppWidgetIds(ComponentName(context, MoriyumiQuickNoteWidget::class.java))
                if (ids.isNotEmpty()) {
                    val intent = Intent(context, MoriyumiQuickNoteWidget::class.java).apply {
                        action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                    }
                    context.sendBroadcast(intent)
                }
            }
        }
    }
}
