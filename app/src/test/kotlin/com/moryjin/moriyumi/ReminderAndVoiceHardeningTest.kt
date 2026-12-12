package com.moryjin.moriyumi

import com.moryjin.moriyumi.core.data.AudioMarkerParser
import com.moryjin.moriyumi.core.model.ReminderRepeat
import com.moryjin.moriyumi.media.VoiceNoteRecorderPlayer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.util.Calendar
import java.util.TimeZone

class ReminderAndVoiceHardeningTest {

    @Test
    fun bug01_audioMarkerSecondsDoNotDoubleMultiplyToMillis() {
        val markers = AudioMarkerParser.extractMarkers("ملاحظة مهمة عند [⏱ 01:30] ثم [⏱ 00:05]")
        assertEquals(2, markers.size)
        assertEquals(90, markers[0].seconds)
        assertEquals(90_000, VoiceNoteRecorderPlayer.secondsToSeekMs(markers[0].seconds))
        assertEquals(5, markers[1].seconds)
        assertEquals(5_000, VoiceNoteRecorderPlayer.secondsToSeekMs(markers[1].seconds))
    }

    @Test
    fun sec05_voiceSourceRejectsRemoteAndPathTraversal() {
        val root = Files.createTempDirectory("moriyumi_voice_test").toFile()
        try {
            val inside = File(root, "moriyumi_voice/rec1.m4a")
            assertTrue(VoiceNoteRecorderPlayer.isSafeAudioSourcePath(inside.absolutePath, root))
            assertTrue(VoiceNoteRecorderPlayer.isSafeAudioSourcePath("content://media/external/audio/123", root))

            assertFalse(VoiceNoteRecorderPlayer.isSafeAudioSourcePath("https://evil.example/a.mp3", root))
            assertFalse(VoiceNoteRecorderPlayer.isSafeAudioSourcePath("http://127.0.0.1/a.mp3", root))
            assertFalse(VoiceNoteRecorderPlayer.isSafeAudioSourcePath("file:///etc/passwd", root))
            assertFalse(VoiceNoteRecorderPlayer.isSafeAudioSourcePath(File(root, "../outside.m4a").path, root))
            assertFalse(VoiceNoteRecorderPlayer.isSafeAudioSourcePath("", root))
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun data04_dailyRecurrencePreservesWallClockAcrossDstSpringForward() {
        // America/New_York spring forward: 2026-03-08 02:00 -> 03:00 (23-hour day)
        val tz = TimeZone.getTimeZone("America/New_York")
        val anchor = Calendar.getInstance(tz).apply {
            set(2026, Calendar.MARCH, 7, 9, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val nextMs = NoteReminderScheduler.computeNextRecurrenceMs(
            anchorAtMs = anchor.timeInMillis,
            nowMs = anchor.timeInMillis + 1_000L,
            repeat = ReminderRepeat.DAILY,
            timeZone = tz,
        )
        assertNotNull(nextMs)
        val nextCal = Calendar.getInstance(tz).apply { timeInMillis = nextMs!! }
        assertEquals(2026, nextCal.get(Calendar.YEAR))
        assertEquals(Calendar.MARCH, nextCal.get(Calendar.MONTH))
        assertEquals(8, nextCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(9, nextCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, nextCal.get(Calendar.MINUTE))
        // Exactly 23 hours elapsed, NOT 24 hours (which would drift to 10:00 AM)
        assertEquals(23L * 3_600_000L, nextMs!! - anchor.timeInMillis)
    }

    @Test
    fun data04_noneRepeatReturnsNullAndWeeklyAdvances7Days() {
        val tz = TimeZone.getTimeZone("UTC")
        val anchor = Calendar.getInstance(tz).apply {
            set(2026, Calendar.MAY, 1, 8, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }
        assertNull(
            NoteReminderScheduler.computeNextRecurrenceMs(
                anchorAtMs = anchor.timeInMillis,
                nowMs = anchor.timeInMillis + 5_000L,
                repeat = ReminderRepeat.NONE,
                timeZone = tz,
            ),
        )
        val weekly = NoteReminderScheduler.computeNextRecurrenceMs(
            anchorAtMs = anchor.timeInMillis,
            nowMs = anchor.timeInMillis + 5_000L,
            repeat = ReminderRepeat.WEEKLY,
            timeZone = tz,
        )
        assertNotNull(weekly)
        assertEquals(7L * 86_400_000L, weekly!! - anchor.timeInMillis)
    }
}
