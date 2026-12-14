package com.moryjin.moriyumi

import com.moryjin.moriyumi.core.model.VaelithLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class VaelithI18nContractTest {

    private val expectedLocaleFolders = listOf(
        "values",
        "values-ar",
        "values-it",
        "values-tr",
        "values-fr",
        "values-de",
        "values-zh-rCN",
        "values-ja",
        "values-es",
        "values-pt-rBR",
        "values-ru",
        "values-ko",
    )

    private val placeholderRegex = Regex("%\\d+\\$[sd]")
    private val arabicRegex = Regex("[\\u0600-\\u06FF]")

    private fun repoRoot(): File {
        var dir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        repeat(4) {
            if (File(dir, "settings.gradle.kts").exists()) return dir
            dir = dir.parentFile ?: return dir
        }
        return dir
    }

    private fun parseStringsXml(file: File): Map<String, String> {
        assertTrue("Missing strings.xml: ${file.path}", file.exists())
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val nodes = doc.getElementsByTagName("string")
        val result = LinkedHashMap<String, String>(nodes.length)
        for (i in 0 until nodes.length) {
            val el = nodes.item(i)
            val name = el.attributes.getNamedItem("name").nodeValue
            result[name] = el.textContent ?: ""
        }
        return result
    }

    @Test
    fun allTwelveLanguagesExistWithFullKeyAndPlaceholderParity() {
        val root = repoRoot()
        val uiRes = File(root, "core/ui/src/main/res")
        val appRes = File(root, "app/src/main/res")

        val baseUi = parseStringsXml(File(uiRes, "values/strings.xml"))
        val baseApp = parseStringsXml(File(appRes, "values/strings.xml"))
        assertTrue("Expected >1000 localized UI strings", baseUi.size > 1000)
        assertTrue("Expected app shell strings", baseApp.size >= 10)

        for (folder in expectedLocaleFolders) {
            val uiMap = parseStringsXml(File(uiRes, "$folder/strings.xml"))
            val appMap = parseStringsXml(File(appRes, "$folder/strings.xml"))

            assertEquals("UI key set mismatch in $folder", baseUi.keys, uiMap.keys)
            assertEquals("App shell key set mismatch in $folder", baseApp.keys, appMap.keys)

            val isArabic = folder == "values-ar"
            for ((key, baseVal) in baseUi) {
                val localized = uiMap.getValue(key)
                assertTrue("Empty string $key in $folder", localized.isNotBlank())
                if (!isArabic) {
                    assertFalse(
                        "Untranslated Arabic leak in $folder/$key: $localized",
                        arabicRegex.containsMatchIn(localized),
                    )
                }
                val expectedPh = placeholderRegex.findAll(baseVal).map { it.value }.sorted().toList()
                val actualPh = placeholderRegex.findAll(localized).map { it.value }.sorted().toList()
                assertEquals("Placeholder mismatch in $folder/$key", expectedPh, actualPh)
            }
            if (!isArabic) {
                for ((key, localized) in appMap) {
                    assertFalse(
                        "Untranslated Arabic leak in app/$folder/$key: $localized",
                        arabicRegex.containsMatchIn(localized),
                    )
                }
            }
        }

        // Verify zero hardcoded Arabic text in layout XML files
        File(appRes, "layout").listFiles()?.filter { it.extension == "xml" }?.forEach { layoutFile ->
            assertFalse(
                "Hardcoded Arabic found in layout XML: ${layoutFile.name}",
                arabicRegex.containsMatchIn(layoutFile.readText()),
            )
        }
    }

    @Test
    fun languageResolutionAndRtlDirectionWorkCorrectly() {
        assertTrue(VaelithLanguage.isRtlTag("ar"))
        assertFalse(VaelithLanguage.isRtlTag("en"))
        assertFalse(VaelithLanguage.isRtlTag("ja"))
        assertFalse(VaelithLanguage.isRtlTag("de"))
        assertEquals(VaelithLanguage.CHINESE, VaelithLanguage.fromTag("zh-CN"))
        assertEquals(VaelithLanguage.PORTUGUESE, VaelithLanguage.fromTag("pt-BR"))
        assertEquals(VaelithLanguage.TURKISH, VaelithLanguage.fromTag("tr"))
        assertEquals(VaelithLanguage.ITALIAN, VaelithLanguage.fromTag("it"))
    }
}
