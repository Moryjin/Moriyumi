package com.moryjin.moriyumi

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.moryjin.moriyumi.core.model.NoteItem
import com.moryjin.moriyumi.core.model.ReminderRepeat
import com.moryjin.moriyumi.core.model.deriveDisplayTitle

/**
 * 100% Offline ColorNote-style Note Reminders (AlarmManager) & Status Bar Pinning.
 * Zero network permissions; degrades safely on Android 13+ if POST_NOTIFICATIONS is not granted.
 */
class NoteReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            ACTION_FIRE_REMINDER -> {
                val noteId = intent.getStringExtra(EXTRA_NOTE_ID) ?: return
                val title = intent.getStringExtra(EXTRA_TITLE).orEmpty().ifBlank { "تذكير موريومي" }
                val preview = intent.getStringExtra(EXTRA_PREVIEW).orEmpty()
                val repeatRaw = intent.getStringExtra(EXTRA_REPEAT) ?: ReminderRepeat.NONE.name
                val repeat = runCatching { ReminderRepeat.valueOf(repeatRaw) }.getOrDefault(ReminderRepeat.NONE)

                NoteReminderScheduler.postReminderNotification(context, noteId, title, preview)

                // Reschedule recurring reminders cleanly without tight loops
                val nextTrigger = when (repeat) {
                    ReminderRepeat.DAILY -> System.currentTimeMillis() + 86_400_000L
                    ReminderRepeat.WEEKLY -> System.currentTimeMillis() + 7L * 86_400_000L
                    ReminderRepeat.NONE -> null
                }
                if (nextTrigger != null) {
                    NoteReminderScheduler.scheduleReminder(context, noteId, title, preview, nextTrigger, repeat)
                }
            }
            ACTION_UNPIN_STATUS_BAR -> {
                val noteId = intent.getStringExtra(EXTRA_NOTE_ID) ?: return
                NoteReminderScheduler.unpinFromStatusBar(context, noteId)
            }
        }
    }

    companion object {
        const val CHANNEL_REMINDERS = "moriyumi_note_reminders"
        const val CHANNEL_PINNED = "moriyumi_status_bar_pins"
        const val ACTION_FIRE_REMINDER = "com.moryjin.moriyumi.ACTION_FIRE_NOTE_REMINDER"
        const val ACTION_UNPIN_STATUS_BAR = "com.moryjin.moriyumi.ACTION_UNPIN_STATUS_BAR"
        const val EXTRA_NOTE_ID = "extra_note_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_PREVIEW = "extra_preview"
        const val EXTRA_REPEAT = "extra_repeat"
    }
}

object NoteReminderScheduler {
    private fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (nm.getNotificationChannel(NoteReminderReceiver.CHANNEL_REMINDERS) == null) {
            nm.createNotificationChannel(
                NotificationChannel(
                    NoteReminderReceiver.CHANNEL_REMINDERS,
                    "تذكيرات ملاحظات موريومي",
                    NotificationManager.IMPORTANCE_HIGH,
                ),
            )
        }
        if (nm.getNotificationChannel(NoteReminderReceiver.CHANNEL_PINNED) == null) {
            nm.createNotificationChannel(
                NotificationChannel(
                    NoteReminderReceiver.CHANNEL_PINNED,
                    "الملاحظات المثبتة في شريط الإشعارات",
                    NotificationManager.IMPORTANCE_LOW,
                ),
            )
        }
    }

    fun scheduleReminder(
        context: Context,
        noteId: String,
        title: String,
        preview: String,
        triggerAtMs: Long,
        repeat: ReminderRepeat,
    ) {
        if (triggerAtMs <= System.currentTimeMillis() + 3_000L) return
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, NoteReminderReceiver::class.java).apply {
            action = NoteReminderReceiver.ACTION_FIRE_REMINDER
            putExtra(NoteReminderReceiver.EXTRA_NOTE_ID, noteId)
            putExtra(NoteReminderReceiver.EXTRA_TITLE, title)
            putExtra(NoteReminderReceiver.EXTRA_PREVIEW, preview.take(160))
            putExtra(NoteReminderReceiver.EXTRA_REPEAT, repeat.name)
        }
        val reqCode = ("rem_$noteId").hashCode()
        val pi = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        runCatching {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pi)
        }
    }

    fun cancelReminder(context: Context, noteId: String) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, NoteReminderReceiver::class.java).apply {
            action = NoteReminderReceiver.ACTION_FIRE_REMINDER
        }
        val pi = PendingIntent.getBroadcast(
            context,
            ("rem_$noteId").hashCode(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pi != null) {
            runCatching { am.cancel(pi) }
        }
    }

    fun postReminderNotification(context: Context, noteId: String, title: String, preview: String) {
        if (!canPostNotifications(context)) return
        ensureChannels(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            action = MainActivity.ACTION_OPEN_NOTE
            putExtra(MainActivity.EXTRA_OPEN_NOTE_ID, noteId)
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            ("open_$noteId").hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notif = NotificationCompat.Builder(context, NoteReminderReceiver.CHANNEL_REMINDERS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("🔔 $title")
            .setContentText(preview.ifBlank { "افتح الملاحظة في موريومي" })
            .setStyle(NotificationCompat.BigTextStyle().bigText(preview.ifBlank { "افتح الملاحظة في موريومي" }))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(("rem_n_$noteId").hashCode(), notif)
        }
    }

    fun pinNoteToStatusBar(context: Context, note: NoteItem) {
        if (!canPostNotifications(context)) return
        ensureChannels(context)
        val title = if (note.isSecretLocked) "🔒 ملاحظة سرّية" else deriveDisplayTitle(note.title, note.content)
        val body = if (note.isSecretLocked) {
            "اضغط لفتح الملاحظة بعد التحقق"
        } else if (note.checklistItems.isNotEmpty()) {
            val done = note.checklistItems.count { it.isDone }
            val previewItems = note.checklistItems.take(3).joinToString(" · ") { (if (it.isDone) "✓ " else "○ ") + it.text }
            "قائمة مهام ($done/${note.checklistItems.size}): $previewItems"
        } else {
            note.content.trim().take(180).ifBlank { "ملاحظة مثبتة في شريط الإشعارات" }
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            action = MainActivity.ACTION_OPEN_NOTE
            putExtra(MainActivity.EXTRA_OPEN_NOTE_ID, note.id)
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            ("pin_open_${note.id}").hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val unpinIntent = Intent(context, NoteReminderReceiver::class.java).apply {
            action = NoteReminderReceiver.ACTION_UNPIN_STATUS_BAR
            putExtra(NoteReminderReceiver.EXTRA_NOTE_ID, note.id)
        }
        val unpinPending = PendingIntent.getBroadcast(
            context,
            ("pin_off_${note.id}").hashCode(),
            unpinIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notif = NotificationCompat.Builder(context, NoteReminderReceiver.CHANNEL_PINNED)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("📌 $title")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openPending)
            .addAction(0, "إلغاء التثبيت", unpinPending)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(("pin_${note.id}").hashCode(), notif)
        }
    }

    fun unpinFromStatusBar(context: Context, noteId: String) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(("pin_$noteId").hashCode())
        }
    }
}
