package com.moryjin.moriyumi

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * H1 Regression Guard: fails CI if list screens (NotesStudioScreen, FoldersAndTagsScreen,
 * ObsidianVaultDrawer) regress to collecting full `vm.activeNotes` or reading `note.content`
 * or running `extractWikiLinks` / `extractInlineTags` on the Main thread during list rendering.
 */
class NoListContentReadGuardTest {

    private fun locateScreenFile(name: String): File {
        val candidates = listOf(
            File("src/main/kotlin/com/moryjin/moriyumi/ui/screens/$name"),
            File("app/src/main/kotlin/com/moryjin/moriyumi/ui/screens/$name"),
        )
        return candidates.firstOrNull { it.isFile }
            ?: error("Could not locate $name from ${File(".").absolutePath}")
    }

    @Test
    fun h1_notesStudioScreenUsesActiveSummariesAndNeverReadsNoteContent() {
        val full = locateScreenFile("NotesAndEditorScreens.kt").readText(Charsets.UTF_8)
        val start = full.indexOf("fun NotesStudioScreen(")
        val end = full.indexOf("fun NoteEditorScreen(")
        assertTrue("NotesStudioScreen bounds not found", start >= 0 && end > start)
        val studioBody = full.substring(start, end)

        assertTrue("NotesStudioScreen must collect vm.activeSummaries", studioBody.contains("vm.activeSummaries"))
        assertFalse("H1 regression: NotesStudioScreen must NOT collect vm.activeNotes", studioBody.contains("vm.activeNotes"))
        assertFalse("H1 regression: NotesStudioScreen must NOT read note.content", studioBody.contains("note.content"))
        assertFalse("H1 regression: NotesStudioScreen must NOT run extractWikiLinks on main thread", studioBody.contains("extractWikiLinks("))
        assertFalse("H1 regression: NotesStudioScreen must NOT run extractInlineTags on main thread", studioBody.contains("extractInlineTags("))
    }

    @Test
    fun h1_foldersAndTagsScreenUsesActiveSummariesNotActiveNotes() {
        val full = locateScreenFile("SettingsVaultAndOrganizeScreens.kt").readText(Charsets.UTF_8)
        val start = full.indexOf("fun FoldersAndTagsScreen(")
        val end = full.indexOf("fun TrashScreen(")
        assertTrue("FoldersAndTagsScreen bounds not found", start >= 0 && end > start)
        val foldersBody = full.substring(start, end)

        assertTrue("FoldersAndTagsScreen must collect vm.activeSummaries", foldersBody.contains("vm.activeSummaries"))
        assertFalse("H1 regression: FoldersAndTagsScreen must NOT collect vm.activeNotes", foldersBody.contains("vm.activeNotes"))
    }

    @Test
    fun h1_obsidianVaultDrawerAndQuickSwitcherUseActiveSummaries() {
        val drawer = locateScreenFile("ObsidianVaultDrawer.kt").readText(Charsets.UTF_8)
        assertTrue("ObsidianVaultDrawer must collect vm.activeSummaries", drawer.contains("vm.activeSummaries"))
        assertFalse("H1 regression: ObsidianVaultDrawer must NOT collect vm.activeNotes", drawer.contains("vm.activeNotes"))
        assertFalse("H1 regression: ObsidianVaultDrawer must NOT read note.content", drawer.contains("note.content"))
        assertFalse("H1 regression: ObsidianVaultDrawer must NOT run extractWikiLinks", drawer.contains("extractWikiLinks("))
    }
}
