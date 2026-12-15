package com.moryjin.vaelith.desktop.state

import com.moryjin.moriyumi.core.model.CustomPlanetRecord
import com.moryjin.moriyumi.core.model.DefaultSolarSystem
import com.moryjin.moriyumi.core.model.DiagramDocument
import com.moryjin.moriyumi.core.model.DiagramEdge
import com.moryjin.moriyumi.core.model.DiagramNode
import com.moryjin.moriyumi.core.model.DiagramNodeShape
import com.moryjin.moriyumi.core.model.NoteItem
import com.moryjin.moriyumi.core.model.SolarMoonDef
import com.moryjin.vaelith.desktop.ui.studios.DiagramEditorLogic
import com.moryjin.vaelith.desktop.ui.studios.SolarAndEarthLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SolarAndDiagramLogicTest {

    @Test
    fun solarSystemMergesCustomPlanetsAndFiltersEarthCountryNotes() {
        val custom = CustomPlanetRecord(
            id = "vaelith_prime",
            nameAr = "فاليث برايم",
            subtitleAr = "عالم المعرفة",
            orbitDistance = 1.15f,
            hasRings = true,
            moons = listOf(SolarMoonDef("m1", "قمر النور", "ملاحظات الرواية")),
        )
        val merged = SolarAndEarthLogic.mergePlanets(DefaultSolarSystem.PLANETS, listOf(custom))
        assertTrue(merged.any { it.id == "vaelith_prime" && it.moons.size == 1 && it.hasRings })
        assertTrue(merged.any { it.id == DefaultSolarSystem.EARTH_ID })

        val notes = listOf(
            NoteItem(id = "n1", title = "تونس", content = "رحلة", planetId = DefaultSolarSystem.EARTH_ID, countryCode = "TN"),
            NoteItem(id = "n2", title = "اليابان", content = "كيوتو", planetId = DefaultSolarSystem.EARTH_ID, countryCode = "JP"),
            NoteItem(id = "n3", title = "فاليث", content = "مجرّة", planetId = "vaelith_prime"),
        )
        val tunisiaNotes = SolarAndEarthLogic.filterNotesByCountry(notes, "TN")
        assertEquals(listOf("n1"), tunisiaNotes.map { it.id })
        val customPlanetNotes = SolarAndEarthLogic.filterNotesByPlanet(notes, "vaelith_prime")
        assertEquals(listOf("n3"), customPlanetNotes.map { it.id })
    }

    @Test
    fun diagramEditorAddsLinksAndCascadesEdgeDeletionWhenNodeRemoved() {
        val doc = DiagramDocument(id = "d1", title = "معمارية فاليث")
        val (d1, n1) = DiagramEditorLogic.addNode(doc, "البداية", DiagramNodeShape.START_END, 0.25f, 0.3f)
        val (d2, n2) = DiagramEditorLogic.addNode(d1, "قاعدة SQLCipher", DiagramNodeShape.PROCESS, 0.65f, 0.5f)
        val d3 = DiagramEditorLogic.connectNodes(d2, n1.id, n2.id, "تشفير")
        assertEquals(2, d3.nodes.size)
        assertEquals(1, d3.edges.size)

        // Removing n1 must cascade-delete edge n1 -> n2
        val d4 = DiagramEditorLogic.removeNodeAndEdges(d3, n1.id)
        assertEquals(1, d4.nodes.size)
        assertEquals(0, d4.edges.size)
        assertEquals(n2.id, d4.nodes.first().id)
    }
}
