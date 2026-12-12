package com.moryjin.moriyumi

import com.moryjin.moriyumi.core.data.MoriyumiBackupEngine
import com.moryjin.moriyumi.core.data.SolarWorldKeplerEngine
import com.moryjin.moriyumi.core.model.DefaultSolarSystem
import com.moryjin.moriyumi.core.model.MoriyumiBackupBundle
import com.moryjin.moriyumi.core.model.NoteItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies that removing country-name labels from VÆLITH 1.0 UI never loses or crashes
 * legacy notes that carry a persisted `countryCode` column from Moriyumi v7.
 */
class CountryCodeMigrationPreservationTest {

    @Test
    fun legacyCountryCodeNote_resolvesToEarthCoordinatesSilently() {
        val legacyNote = NoteItem(
            id = "legacy-ps",
            title = "ملاحظة تاريخية",
            content = "نص محفوظ على كوكب الأرض",
            planetId = DefaultSolarSystem.EARTH_ID,
            countryCode = "PS",
            geoLat = null,
            geoLon = null,
        )

        val resolved = SolarWorldKeplerEngine.resolveEarthCoordinates(legacyNote)
        assertNotNull("Legacy countryCode note must still resolve to valid Earth coordinates", resolved)
        assertTrue("Latitude must be in valid range", resolved!!.latDeg in -90f..90f)
        assertTrue("Longitude must be in valid range", resolved.lonDeg in -180f..180f)
    }

    @Test
    fun explicitCoordinates_takePrecedenceOverLegacyCountryCode() {
        val note = NoteItem(
            id = "explicit-coord",
            title = "إحداثيات مخصصة",
            content = "محتوى",
            planetId = DefaultSolarSystem.EARTH_ID,
            countryCode = "SA",
            geoLat = 12.5f,
            geoLon = 45.25f,
        )

        val resolved = SolarWorldKeplerEngine.resolveEarthCoordinates(note)
        assertNotNull(resolved)
        assertEquals(12.5f, resolved!!.latDeg, 0.001f)
        assertEquals(45.25f, resolved.lonDeg, 0.001f)
    }

    @Test
    fun unknownOrNullCountryCode_doesNotCrashAndReturnsNull() {
        val unknown = NoteItem(
            id = "unknown-cc",
            title = "ملاحظة قديمة برمز غير معروف",
            content = "محتوى",
            planetId = DefaultSolarSystem.EARTH_ID,
            countryCode = "ZZ_REMOVED",
            geoLat = null,
            geoLon = null,
        )
        assertNull(SolarWorldKeplerEngine.resolveEarthCoordinates(unknown))
    }

    @Test
    fun linkedLegacyEarthNotes_stillProduceCoordinateArcsAndSurviveBackupRoundTrip() {
        val noteA = NoteItem(
            id = "earth-a",
            title = "مذكرة الشرق",
            content = "انظر أيضاً [[مذكرة الغرب]]",
            planetId = DefaultSolarSystem.EARTH_ID,
            countryCode = "SA",
        )
        val noteB = NoteItem(
            id = "earth-b",
            title = "مذكرة الغرب",
            content = "متابعة البحث",
            planetId = DefaultSolarSystem.EARTH_ID,
            countryCode = "MA",
        )

        val arcs = SolarWorldKeplerEngine.computeEarthNoteArcs(listOf(noteA, noteB))
        assertEquals("Linked legacy Earth notes must still yield a coordinate arc", 1, arcs.size)

        val json = MoriyumiBackupEngine.encode(
            MoriyumiBackupBundle(
                notes = listOf(noteA, noteB),
                folders = emptyList(),
                tags = emptyList(),
            ),
        )
        val parsed = MoriyumiBackupEngine.decode(json).getOrThrow()
        assertEquals(2, parsed.notes.size)
        assertEquals("SA", parsed.notes.first { it.id == "earth-a" }.countryCode)
        assertEquals("MA", parsed.notes.first { it.id == "earth-b" }.countryCode)
    }
}
