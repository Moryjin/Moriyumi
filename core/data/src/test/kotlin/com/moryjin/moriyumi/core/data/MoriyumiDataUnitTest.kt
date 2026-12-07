package com.moryjin.moriyumi.core.data

import com.moryjin.moriyumi.core.model.FolderItem
import com.moryjin.moriyumi.core.model.GamificationState
import com.moryjin.moriyumi.core.model.MORIYUMI_STICKERS_POOL
import com.moryjin.moriyumi.core.model.MoriyumiBackupBundle
import com.moryjin.moriyumi.core.model.NoteItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MoriyumiDataUnitTest {

    @Test
    fun gamificationPreservesStreakAndUnlocksStickerAtWordMilestone() {
        val initial = GamificationState(totalXp = 50, totalWords = 30, currentStreak = 3, longestStreak = 3, lastActiveDate = "2026-12-06")
        val (next, sticker) = MoriyumiGamificationEngine.recordWritingSession(
            current = initial,
            addedWords = 25,
            todayKey = "2026-12-07",
            yesterdayKey = "2026-12-06",
            roll = 0.02, // Legendary roll
        )
        assertEquals(4, next.currentStreak)
        assertEquals(4, next.longestStreak)
        assertEquals(55, next.totalWords)
        assertNotNull(sticker)
        assertTrue(next.unlockedStickerIds.contains(sticker?.id))
        assertTrue(next.totalXp > initial.totalXp)
        assertEquals(25, MORIYUMI_STICKERS_POOL.size)
    }

    @Test
    fun wikiLinksAndAliasesAndLiveAutocompleteParseAccurately() {
        val text = "راجع [[خطة المشروع]] وكذلك [[أفكار التصميم|واجهة الخزنة]] مع #عقل_ثاني و #تنظيم"
        val links = MoriyumiKnowledgeEngine.extractWikiLinks(text)
        assertEquals(2, links.size)
        assertEquals("خطة المشروع", links[0].targetTitle)
        assertEquals("خطة المشروع", links[0].displayLabel)
        assertEquals("أفكار التصميم", links[1].targetTitle)
        assertEquals("واجهة الخزنة", links[1].displayLabel)

        val tags = MoriyumiKnowledgeEngine.extractInlineTags("# عنوان رئيسي\n$text")
        assertEquals(listOf("عقل_ثاني", "تنظيم"), tags)

        val draft = "أريد ربط هذا بـ [[أفك"
        val query = MoriyumiKnowledgeEngine.detectActiveWikiQuery(draft, draft.length)
        assertNotNull(query)
        assertEquals("أفك", query?.query)

        val closed = "انتهى [[الرابط]] هنا"
        assertNull(MoriyumiKnowledgeEngine.detectActiveWikiQuery(closed, closed.length))
    }

    @Test
    fun backlinksUnlinkedMentionsAndAutoLinkWorkDeterministically() {
        val target = NoteItem(id = "n1", title = "نظام العقل الثاني", content = "ملاحظة مرجعية #معرفة")
        val linkedNote = NoteItem(id = "n2", title = "يومية", content = "اليوم طبقت [[نظام العقل الثاني]] بنجاح")
        val unlinkedNote = NoteItem(id = "n3", title = "تأملات", content = "أعجبني نظام العقل الثاني في تنظيم الأفكار")

        val all = listOf(target, linkedNote, unlinkedNote)
        val backlinks = MoriyumiKnowledgeEngine.findBacklinks(target, all)
        assertEquals(1, backlinks.size)
        assertEquals("n2", backlinks.first().sourceNote.id)

        val unlinked = MoriyumiKnowledgeEngine.findUnlinkedMentions(target, all)
        assertEquals(1, unlinked.size)
        assertEquals("n3", unlinked.first().sourceNote.id)

        val converted = MoriyumiKnowledgeEngine.linkFirstUnlinkedMention(unlinkedNote.content, target.title)
        assertTrue(converted.contains("[[نظام العقل الثاني]]"))
    }

    @Test
    fun readingBlocksOutlineTemplatesAndKnowledgeGraphPhysicsRunCleanly() {
        val md = """
            # عنوان رئيسي
            > [!tip] نصيحة ذهبية
            > اربط أفكارك دائماً بـ [[الملاحظة الثانية]]

            ## قائمة المهام
            - [ ] مهمة أولى
            - [x] مهمة منجزة
            ---
            ```kotlin
            val x = 42
            ```
        """.trimIndent()

        val outline = MoriyumiKnowledgeEngine.extractOutline(md)
        assertEquals(2, outline.size)
        assertEquals(1, outline[0].level)
        assertEquals(2, outline[1].level)

        val blocks = MoriyumiKnowledgeEngine.parseReadingBlocks(md)
        assertTrue(blocks.any { it is ReadingBlock.Callout && it.kind == CalloutKind.TIP })
        assertTrue(blocks.any { it is ReadingBlock.CodeBlock && it.language == "kotlin" })
        assertTrue(blocks.any { it is ReadingBlock.ChecklistItem && it.checked })
        assertTrue(blocks.any { it is ReadingBlock.Divider })

        val expanded = MoriyumiKnowledgeEngine.expandTemplate(
            template = MoriyumiKnowledgeEngine.BUILT_IN_TEMPLATES.first().bodyTemplate,
            title = "يوميات 2026-12-08",
            dateKey = "2026-12-08",
            timeLabel = "09:30",
            dayNameAr = "الثلاثاء",
        )
        assertTrue(expanded.contains("2026-12-08"))
        assertTrue(expanded.contains("الثلاثاء"))

        val n1 = NoteItem(id = "a", title = "أولى", content = "تصل إلى [[ثانية]] #مشترك")
        val n2 = NoteItem(id = "b", title = "ثانية", content = "مرتبطة مع #مشترك")
        val n3 = NoteItem(id = "c", title = "منفردة", content = "بلا روابط")
        val graph = MoriyumiKnowledgeEngine.buildGraph(listOf(n1, n2, n3))
        assertEquals(3, graph.nodes.size)
        assertEquals(1, graph.edges.size)
        assertEquals(GraphEdgeKind.WIKILINK, graph.edges.first().kind)

        val local = MoriyumiKnowledgeEngine.buildLocalGraph("a", listOf(n1, n2, n3), depth = 1)
        assertEquals(2, local.nodes.size)

        val physicsNodes = GraphPhysicsSolver.createInitialLayout(graph.nodes)
        val energy = GraphPhysicsSolver.step(physicsNodes, graph.edges)
        assertTrue(energy.isFinite())
    }

    @Test
    fun backupEngineRoundTripsAndIgnoresLegacyUnknownFields() {
        val bundle = MoriyumiBackupBundle(
            notes = listOf(NoteItem(id = "n1", title = "ملاحظة اختبار", content = "محتوى كامل")),
            folders = listOf(FolderItem(id = "f1", name = "العمل")),
            gamification = GamificationState(totalXp = 320, currentStreak = 7),
        )
        val raw = MoriyumiBackupEngine.encode(bundle)
        val restored = MoriyumiBackupEngine.decode(raw).getOrThrow()
        assertEquals(1, restored.notes.size)
        assertEquals("ملاحظة اختبار", restored.notes.first().title)
        assertEquals(7, restored.gamification.currentStreak)

        // Verify v2.x backup with unknown/legacy keys still decodes cleanly
        val legacyJson = """{"version":2,"legacyAiFlag":true,"notes":[{"id":"old1","title":"قديمة","content":"نص"}],"folders":[],"tags":[]}"""
        val legacyRestored = MoriyumiBackupEngine.decode(legacyJson).getOrThrow()
        assertEquals(1, legacyRestored.notes.size)
        assertEquals("قديمة", legacyRestored.notes.first().title)
    }
}
