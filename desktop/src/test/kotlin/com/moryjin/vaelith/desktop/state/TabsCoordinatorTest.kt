package com.moryjin.vaelith.desktop.state

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TabsCoordinatorTest {

    @Test
    fun initialStateContainsNotesStudioTab() {
        val coordinator = TabsCoordinator()
        val state = coordinator.state.value

        assertEquals(1, state.tabs.size)
        val first = state.tabs.first()
        assertTrue(first is WorkspaceTab.StudioTab)
        assertEquals(DesktopStudio.NOTES, (first as WorkspaceTab.StudioTab).studio)
        assertEquals("studio:${DesktopStudio.NOTES.id}", state.activeTabId)
        assertEquals(first.id, state.activeTabId)
    }

    @Test
    fun openNoteDeduplicatesExistingTabAndSelectsIt() {
        val coordinator = TabsCoordinator()

        coordinator.openNote(noteId = "note-1", title = "ملاحظة أولى")
        coordinator.openStudio(DesktopStudio.KNOWLEDGE_GRAPH)
        assertEquals(3, coordinator.state.value.tabs.size)
        assertEquals("studio:${DesktopStudio.KNOWLEDGE_GRAPH.id}", coordinator.state.value.activeTabId)

        // Opening the same note again must not duplicate it and must activate it
        coordinator.openNote(noteId = "note-1", title = "ملاحظة أولى")
        val state = coordinator.state.value

        assertEquals(3, state.tabs.size)
        assertEquals(1, state.tabs.count { it.id == "note:note-1" })
        assertEquals("note:note-1", state.activeTabId)
    }

    @Test
    fun closeActiveTabFallsBackToNeighborAndNeverLeavesEmptyTabs() {
        val coordinator = TabsCoordinator()
        coordinator.openNote(noteId = "n1", title = "أولى")
        coordinator.openNote(noteId = "n2", title = "ثانية")
        // Tabs: [NOTES, n1, n2], active = n2

        coordinator.closeTab("note:n2")
        assertEquals(listOf("studio:${DesktopStudio.NOTES.id}", "note:n1"), coordinator.state.value.tabs.map { it.id })
        assertEquals("note:n1", coordinator.state.value.activeTabId)

        // Select first tab, close it -> falls back to right neighbor (n1)
        coordinator.selectTab("studio:${DesktopStudio.NOTES.id}")
        coordinator.closeTab("studio:${DesktopStudio.NOTES.id}")
        assertEquals(listOf("note:n1"), coordinator.state.value.tabs.map { it.id })
        assertEquals("note:n1", coordinator.state.value.activeTabId)

        // Closing the very last tab must fall back to StudioTab(NOTES) and never leave empty tabs
        coordinator.closeTab("note:n1")
        val finalState = coordinator.state.value
        assertEquals(1, finalState.tabs.size)
        assertEquals(WorkspaceTab.StudioTab(DesktopStudio.NOTES), finalState.tabs.first())
        assertEquals("studio:${DesktopStudio.NOTES.id}", finalState.activeTabId)
    }

    @Test
    fun nextTabAndPrevTabWrapAroundCleanly() {
        val coordinator = TabsCoordinator()
        coordinator.openNote(noteId = "n1", title = "أولى")
        coordinator.openStudio(DesktopStudio.FOCUS)
        // Order: [studio:notes, note:n1, studio:focus], active = studio:focus

        coordinator.nextTab()
        assertEquals("studio:${DesktopStudio.NOTES.id}", coordinator.state.value.activeTabId)

        coordinator.nextTab()
        assertEquals("note:n1", coordinator.state.value.activeTabId)

        coordinator.prevTab()
        assertEquals("studio:${DesktopStudio.NOTES.id}", coordinator.state.value.activeTabId)

        coordinator.prevTab()
        assertEquals("studio:${DesktopStudio.FOCUS.id}", coordinator.state.value.activeTabId)
    }

    @Test
    fun updateNoteTitleUpdatesMatchingOpenTabWithoutChangingSelection() {
        val coordinator = TabsCoordinator()
        coordinator.openNote(noteId = "n1", title = "عنوان قديم")
        coordinator.openStudio(DesktopStudio.DIAGRAMS)
        assertEquals("studio:${DesktopStudio.DIAGRAMS.id}", coordinator.state.value.activeTabId)

        coordinator.updateNoteTitle(noteId = "n1", newTitle = "عنوان محدّث")
        val state = coordinator.state.value

        val updatedTab = state.tabs.filterIsInstance<WorkspaceTab.NoteTab>().first { it.noteId == "n1" }
        assertEquals("عنوان محدّث", updatedTab.title)
        assertEquals("studio:${DesktopStudio.DIAGRAMS.id}", state.activeTabId)
    }

    @Test
    fun openStudioDeduplicatesAndCloseInactivePreservesSelection() {
        val coordinator = TabsCoordinator()
        coordinator.openStudio(DesktopStudio.SOLAR_SYSTEM)
        coordinator.openStudio(DesktopStudio.FLASHCARDS)
        coordinator.openStudio(DesktopStudio.SOLAR_SYSTEM)

        assertEquals(3, coordinator.state.value.tabs.size)
        assertEquals("studio:${DesktopStudio.SOLAR_SYSTEM.id}", coordinator.state.value.activeTabId)

        coordinator.closeTab("studio:${DesktopStudio.FLASHCARDS.id}")
        assertEquals(2, coordinator.state.value.tabs.size)
        assertEquals("studio:${DesktopStudio.SOLAR_SYSTEM.id}", coordinator.state.value.activeTabId)
    }
}
