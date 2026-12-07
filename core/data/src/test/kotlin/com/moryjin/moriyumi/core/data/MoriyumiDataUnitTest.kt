package com.moryjin.moriyumi.core.data

import com.moryjin.moriyumi.core.model.FolderItem
import com.moryjin.moriyumi.core.model.GamificationState
import com.moryjin.moriyumi.core.model.MORIYUMI_STICKERS_POOL
import com.moryjin.moriyumi.core.model.MoriyumiBackupBundle
import com.moryjin.moriyumi.core.model.NoteItem
import com.moryjin.moriyumi.core.model.StickerRarity
import com.moryjin.moriyumi.core.model.countWords
import com.moryjin.moriyumi.core.model.deriveDisplayTitle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

class MoriyumiDataUnitTest {

    @Test
    fun stickersPoolHasExactly100UniqueStickersAcrossFiveTiers() {
        assertEquals(100, MORIYUMI_STICKERS_POOL.size)
        assertEquals(100, MORIYUMI_STICKERS_POOL.map { it.id }.toSet().size)
        assertEquals(35, MORIYUMI_STICKERS_POOL.count { it.rarity == StickerRarity.COMMON })
        assertEquals(28, MORIYUMI_STICKERS_POOL.count { it.rarity == StickerRarity.RARE })
        assertEquals(20, MORIYUMI_STICKERS_POOL.count { it.rarity == StickerRarity.EPIC })
        assertEquals(12, MORIYUMI_STICKERS_POOL.count { it.rarity == StickerRarity.LEGENDARY })
        assertEquals(5, MORIYUMI_STICKERS_POOL.count { it.rarity == StickerRarity.MYTHIC })
        // Preserve legacy st_01..st_25 compatibility
        for (i in 1..25) {
            val id = "st_" + i.toString().padStart(2, '0')
            assertTrue("Missing legacy sticker $id", MORIYUMI_STICKERS_POOL.any { it.id == id })
        }
    }

    @Test
    fun gamificationPreservesStreakUnlocksMythicAndMilestoneStickers() {
        val initial = GamificationState(totalXp = 50, totalWords = 30, currentStreak = 3, longestStreak = 3, lastActiveDate = "2026-12-06")
        val (next, sticker) = MoriyumiGamificationEngine.recordWritingSession(
            current = initial,
            addedWords = 25,
            todayKey = "2026-12-07",
            yesterdayKey = "2026-12-06",
            roll = 0.005, // Mythic roll
        )
        assertEquals(4, next.currentStreak)
        assertEquals(4, next.longestStreak)
        assertEquals(55, next.totalWords)
        assertNotNull(sticker)
        assertEquals(StickerRarity.MYTHIC, sticker?.rarity)
        assertTrue(next.unlockedStickerIds.contains(sticker?.id))

        val (afterMilestone, epicSt) = MoriyumiGamificationEngine.unlockMilestoneSticker(next, StickerRarity.EPIC, roll = 0.3)
        assertNotNull(epicSt)
        assertEquals(StickerRarity.EPIC, epicSt?.rarity)
        assertEquals(2, afterMilestone.unlockedStickerIds.size)
    }

    @Test
    fun docxEngineRoundTripsArabicRtlWithXmlEscapingAndRejectsCorruptFiles() {
        val out = ByteArrayOutputStream()
        val body = """
            ## فصل التجربة الأول
            هذا نص عربي مع رموز خاصة <tag> & "اقتباس" للتأكد من سلامة XML.
            - [ ] مهمة مفتوحة
            - [x] مهمة منجزة
        """.trimIndent()
        MoriyumiDocxEngine.exportDocx("مستند موريومي", body, out)
        val docxBytes = out.toByteArray()
        assertTrue(docxBytes.size > 400)

        // Verify <w:bidi/> & <w:rtl/> exist inside word/document.xml
        var xmlText = ""
        ZipInputStream(ByteArrayInputStream(docxBytes)).use { zis ->
            var e = zis.nextEntry
            while (e != null) {
                if (e.name == "word/document.xml") {
                    xmlText = zis.readBytes().toString(Charsets.UTF_8)
                    break
                }
                e = zis.nextEntry
            }
        }
        assertTrue(xmlText.contains("<w:bidi/>"))
        assertTrue(xmlText.contains("<w:rtl/>"))
        assertTrue(xmlText.contains("&lt;tag&gt; &amp;"))

        // Round-trip import
        val imported = MoriyumiDocxEngine.importDocx(ByteArrayInputStream(docxBytes), "test.docx").getOrThrow()
        assertEquals("DOCX", imported.sourceFormat)
        assertTrue(imported.content.contains("فصل التجربة الأول"))
        assertTrue(imported.content.contains("<tag> & \"اقتباس\""))

        // Review Focus #1: Corrupt bytes must fail gracefully without crashing
        val bad = MoriyumiDocxEngine.importDocx(ByteArrayInputStream("not a zip".toByteArray()), "corrupt.docx")
        assertTrue(bad.isFailure)
    }

    @Test
    fun markdownYamlImportObsidianZipExportAndMassiveTextSectionSplitWorkCleanly() {
        val rawMd = """
            ---
            title: "خطة كتاب ضخم"
            tags: [رواية, مسودة]
            ---
            فقرة افتتاحية ثرية بالأفكار.
        """.trimIndent()
        val imported = MoriyumiMarkdownVaultEngine.importMarkdown(rawMd, "book.md")
        assertEquals("خطة كتاب ضخم", imported.title)
        assertTrue(imported.content.contains("#رواية"))
        assertTrue(imported.content.contains("#مسودة"))

        // Vault ZIP export
        val zipOut = ByteArrayOutputStream()
        MoriyumiMarkdownVaultEngine.exportVaultAsObsidianZip(
            notes = listOf(NoteItem(id = "n1", title = "فصل أول", content = "محتوى الفصل", folderId = "f1")),
            folders = listOf(FolderItem(id = "f1", name = "الرواية")),
            output = zipOut,
        )
        val entries = mutableListOf<String>()
        ZipInputStream(ByteArrayInputStream(zipOut.toByteArray())).use { zis ->
            var e = zis.nextEntry
            while (e != null) {
                entries.add(e.name)
                e = zis.nextEntry
            }
        }
        assertTrue(entries.any { it.endsWith(".md") && it.contains("الرواية/") })

        // Review Focus #2: Massive 120,000-word book word-count & lossless section splitting
        val bigBook = buildString(900_000) {
            repeat(60) { ch ->
                append("## الفصل ${ch + 1}\n")
                repeat(200) { append("كلمة نص عربي طويل لاختبار الأداء العالي في موريومي ") }
                append("\n\n")
            }
        }
        assertTrue(countWords(bigBook) >= 100_000)
        val sections = MoriyumiMarkdownVaultEngine.splitIntoSections(bigBook, maxCharsPerSection = 12_000)
        assertTrue(sections.size > 10)
        assertEquals(bigBook, MoriyumiMarkdownVaultEngine.joinSections(sections))
    }

    @Test
    fun deriveDisplayTitleWorksWithoutInjectingTitleIntoNoteBody() {
        assertEquals("أول فكرة في الصباح", deriveDisplayTitle("", "أول فكرة في الصباح\nتفاصيل لاحقة"))
        assertEquals("عنوان مخصص", deriveDisplayTitle("عنوان مخصص", "نص مختلف"))
        assertEquals("ملاحظة جديدة", deriveDisplayTitle("", "   "))
    }

    @Test
    fun wikiLinksBacklinksUnlinkedMentionsAndGraphPhysicsWorkDeterministically() {
        val text = "راجع [[خطة المشروع]] وكذلك [[أفكار التصميم|واجهة الخزنة]] مع #عقل_ثاني و #تنظيم"
        val links = MoriyumiKnowledgeEngine.extractWikiLinks(text)
        assertEquals(2, links.size)
        assertEquals("واجهة الخزنة", links[1].displayLabel)

        val draft = "أريد ربط هذا بـ [[أفك"
        assertEquals("أفك", MoriyumiKnowledgeEngine.detectActiveWikiQuery(draft, draft.length)?.query)
        assertNull(MoriyumiKnowledgeEngine.detectActiveWikiQuery("[[تم]]", 6))

        val target = NoteItem(id = "n1", title = "نظام العقل الثاني", content = "ملاحظة مرجعية #معرفة")
        val linkedNote = NoteItem(id = "n2", title = "يومية", content = "اليوم طبقت [[نظام العقل الثاني]] بنجاح")
        val unlinkedNote = NoteItem(id = "n3", title = "تأملات", content = "أعجبني نظام العقل الثاني في تنظيم الأفكار")

        val all = listOf(target, linkedNote, unlinkedNote)
        assertEquals(1, MoriyumiKnowledgeEngine.findBacklinks(target, all).size)
        assertEquals(1, MoriyumiKnowledgeEngine.findUnlinkedMentions(target, all).size)
        assertTrue(MoriyumiKnowledgeEngine.linkFirstUnlinkedMention(unlinkedNote.content, target.title).contains("[[نظام العقل الثاني]]"))

        val graph = MoriyumiKnowledgeEngine.buildGraph(all)
        val physicsNodes = GraphPhysicsSolver.createInitialLayout(graph.nodes)
        assertTrue(GraphPhysicsSolver.step(physicsNodes, graph.edges).isFinite())
    }

    @Test
    fun backupEngineRoundTripsAndIgnoresLegacyUnknownFields() {
        val bundle = MoriyumiBackupBundle(
            notes = listOf(NoteItem(id = "n1", title = "ملاحظة اختبار", content = "محتوى كامل")),
            folders = listOf(FolderItem(id = "f1", name = "العمل")),
            gamification = GamificationState(totalXp = 320, currentStreak = 7),
        )
        val restored = MoriyumiBackupEngine.decode(MoriyumiBackupEngine.encode(bundle)).getOrThrow()
        assertEquals(1, restored.notes.size)
        val legacyJson = """{"version":2,"legacyAiFlag":true,"notes":[{"id":"old1","title":"قديمة","content":"نص"}],"folders":[],"tags":[]}"""
        assertEquals("قديمة", MoriyumiBackupEngine.decode(legacyJson).getOrThrow().notes.first().title)
    }
}
