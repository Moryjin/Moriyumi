package com.moryjin.vaelith.desktop.state

import com.moryjin.moriyumi.core.data.IdeaTreeGrowthEngine
import com.moryjin.moriyumi.core.data.JournalAnalyticsEngine
import com.moryjin.moriyumi.core.data.MoriyumiKnowledgeEngine
import com.moryjin.moriyumi.core.data.NoteTextPowerEngine
import com.moryjin.moriyumi.core.model.DefaultSolarSystem
import com.moryjin.moriyumi.core.model.IdeaTreeRewardTier
import com.moryjin.moriyumi.core.model.MORIYUMI_STICKERS_POOL
import com.moryjin.moriyumi.core.model.NoteItem
import com.moryjin.moriyumi.core.model.WorldContinentPolygons
import com.moryjin.moriyumi.core.security.MoriyumiSecurityEngine
import com.moryjin.moriyumi.core.security.MoriyumiSecurityEngine.toHex
import com.moryjin.vaelith.desktop.storage.DesktopMarkdownMirrorService
import com.moryjin.vaelith.desktop.storage.DesktopVaultRepository
import com.moryjin.vaelith.desktop.storage.VaelithBackupService
import com.moryjin.vaelith.desktop.storage.VaelithDesktopDatabase
import com.moryjin.vaelith.desktop.storage.VaultKeyManager
import com.moryjin.vaelith.desktop.storage.VaultStorageMode
import com.moryjin.vaelith.desktop.ui.studios.EarthGlobeProjection
import com.moryjin.vaelith.desktop.ui.studios.TacticalGlobeProjection
import com.moryjin.vaelith.desktop.ui.studios.buildBionicAnnotatedString
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files
import java.util.Calendar
import kotlin.math.abs

class DesktopParityUpgradeTest {

    private fun withController(block: suspend (DesktopVaultController) -> Unit) = runBlocking {
        val dir = Files.createTempDirectory("vaelith_parity_test_")
        val dbKeyHex = MoriyumiSecurityEngine.generateRandomKeyBytes(32).toHex()
        val secretKey = MoriyumiSecurityEngine.generateRandomKeyBytes(32)
        val db = VaelithDesktopDatabase(dir.resolve("vaelith.db"), dbKeyHex)
        val repo = DesktopVaultRepository(dir, db, secretKey)
        val keyMgr = VaultKeyManager(dir, VaultStorageMode.STANDARD)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val controller = DesktopVaultController(
            repo = repo,
            backupService = VaelithBackupService(repo, keyMgr),
            mirrorService = DesktopMarkdownMirrorService(repo),
            tabs = TabsCoordinator(),
            storageMode = VaultStorageMode.STANDARD,
            scope = scope,
            autoSaveDebounceMs = 0L,
        )
        try {
            block(controller)
        } finally {
            scope.cancel()
            repo.close()
            dir.toFile().deleteRecursively()
        }
    }

    @Test
    fun uiScaleClampsAndPersistsAcrossStepsAndReset() = withController { controller ->
        assertEquals(1.0f, controller.repo.settings.value.uiScale, 0.001f)

        controller.setUiScale(1.25f)
        assertEquals(1.25f, controller.repo.settings.value.uiScale, 0.001f)

        controller.stepUiScale(0.50f) // exceeds max 1.40f
        assertEquals(1.40f, controller.repo.settings.value.uiScale, 0.001f)

        controller.setUiScale(0.20f) // below min 0.75f
        assertEquals(0.75f, controller.repo.settings.value.uiScale, 0.001f)

        controller.resetUiScale()
        assertEquals(1.0f, controller.repo.settings.value.uiScale, 0.001f)
    }

    @Test
    fun notePlanetAndCountryPersistsThroughController() = withController { controller ->
        val created = controller.createNewNote(initialTitle = "رحلة إلى طوكيو")
        controller.setNotePlanetAndCountry(
            planetId = DefaultSolarSystem.EARTH_ID,
            countryCode = "JP",
            noteId = created.id,
        )
        val reloaded = controller.repo.getNoteById(created.id)
        assertNotNull(reloaded)
        assertEquals(DefaultSolarSystem.EARTH_ID, reloaded?.planetId)
        assertEquals("JP", reloaded?.countryCode)
    }

    @Test
    fun editorPowerSuiteBionicTocTableNestedTagsAndCollapsibleWork() {
        val bionic = buildBionicAnnotatedString("فاليث تطبيق ملاحظات محلي")
        assertEquals("فاليث تطبيق ملاحظات محلي", bionic.text)
        assertTrue(bionic.spanStyles.size >= 4)

        val mdTable = NoteTextPowerEngine.buildMarkdownTable(
            headers = listOf("المهمة", "الحالة"),
            rows = listOf(listOf("بناء السكيل", "مكتمل")),
        )
        assertTrue(mdTable.contains("| المهمة | الحالة |"))
        assertTrue(mdTable.contains("| --- | --- |"))
        assertTrue(mdTable.contains("| بناء السكيل | مكتمل |"))

        val content = """
            # العنوان الأول
            نص أولي مع #جامعة/فيزياء/فصل1
            ## القسم الثاني
            تفاصيل القسم الثاني
        """.trimIndent()
        val headings = NoteTextPowerEngine.extractTocHeadings(content)
        assertEquals(2, headings.size)
        assertEquals("العنوان الأول", headings[0].title)
        assertEquals(2, headings[1].level)

        val tags = NoteTextPowerEngine.extractNestedTags(content)
        assertEquals(listOf("جامعة/فيزياء/فصل1"), tags)

        val sections = NoteTextPowerEngine.splitCollapsibleSections(content)
        assertEquals(2, sections.size)
        assertEquals("القسم الثاني", sections[1].title)
    }

    @Test
    fun localGraphUnlinkedMentionsHeatmapAndStickersCatalogWork() {
        val n1 = NoteItem(id = "n1", title = "تشفير SQLCipher", content = "ملاحظة مرجعية عن التشفير")
        val n2 = NoteItem(id = "n2", title = "أمان سطح المكتب", content = "نستخدم تشفير SQLCipher لحماية البيانات")
        val unlinked = MoriyumiKnowledgeEngine.findUnlinkedMentions(n1, listOf(n1, n2))
        assertEquals(1, unlinked.size)
        assertEquals("n2", unlinked.first().sourceNote.id)

        val linkedText = MoriyumiKnowledgeEngine.linkFirstUnlinkedMention(n2.content, n1.title)
        assertTrue(linkedText.contains("[[تشفير SQLCipher]]"))

        val n2Linked = n2.copy(content = linkedText)
        val localGraph = MoriyumiKnowledgeEngine.buildLocalGraph("n1", listOf(n1, n2Linked), depth = 1)
        assertEquals(2, localGraph.nodes.size)
        assertEquals(1, localGraph.edges.size)

        val cells = JournalAnalyticsEngine.buildHeatmapCells(
            dailyWordsHistory = emptyMap(),
            dailyWordGoal = 500,
            daysCount = 84,
        )
        assertEquals(84, cells.size)

        val lastYearCal = Calendar.getInstance().apply { add(Calendar.YEAR, -1) }
        val memoryNote = NoteItem(id = "mem", title = "ذكرى العام الماضي", content = "تفاصيل", createdAtMs = lastYearCal.timeInMillis)
        val memories = JournalAnalyticsEngine.findOnThisDayMemories(listOf(memoryNote))
        assertEquals(1, memories.size)

        assertTrue(MORIYUMI_STICKERS_POOL.size >= 100)
    }

    @Test
    fun tacticalGlobeAndEarthGlobe3DProjectionsAreAccurate() {
        val pt = TacticalGlobeProjection.fibonacciSpherePoint(0, 12)
        val projected = TacticalGlobeProjection.project3D(pt.first, pt.second, pt.third, 0.3f, 0.2f, 200f, 400f, 300f)
        assertTrue(projected.scale in 0.45f..1.85f)
        assertFalse(projected.screenX.isNaN())

        // Center point facing camera must be visible with z ~ 1.0 and sit right at (cx, cy)
        val front = EarthGlobeProjection.projectGeo3D(24f, 45f, 24f, 45f, 180f, 300f, 250f)
        assertTrue(front.visible)
        assertTrue(abs(front.x - 300f) < 0.01f)
        assertTrue(abs(front.y - 250f) < 0.01f)
        assertTrue(front.z > 0.99f)

        // Antipode must be behind the globe (not visible)
        val back = EarthGlobeProjection.projectGeo3D(-24f, -135f, 24f, 45f, 180f, 300f, 250f)
        assertFalse(back.visible)

        // Vector continents data must be populated
        assertTrue(WorldContinentPolygons.POLYGONS.size >= 8)
    }

    @Test
    fun ideaTreeCompletionRewardEvaluationWorks() {
        fun words(prefix: String, n: Int): String = (1..n).joinToString(" ") { "${prefix}فكرةرقم$it" }
        val root = NoteItem(id = "r", title = "نواة", content = words("جذر", 200), treeId = "t1", parentNoteId = null)
        val b1 = NoteItem(id = "b1", title = "غصن 1", content = words("فرع1", 150), treeId = "t1", parentNoteId = "r")
        val b2 = NoteItem(id = "b2", title = "غصن 2", content = words("فرع2", 150), treeId = "t1", parentNoteId = "r")
        val sub = NoteItem(id = "s1", title = "فرع ثانوي", content = words("ثانوي", 80), treeId = "t1", parentNoteId = "b1")

        val status = IdeaTreeGrowthEngine.evaluateTree("t1", listOf(root, b1, b2, sub), emptySet())
        assertNotNull(status)
        assertTrue(status!!.canClaimReward)
        assertEquals(IdeaTreeRewardTier.SILVER_500, status.rewardTier)
    }
}
