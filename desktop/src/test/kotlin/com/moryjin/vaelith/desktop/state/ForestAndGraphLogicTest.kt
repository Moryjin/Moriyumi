package com.moryjin.vaelith.desktop.state

import com.moryjin.moriyumi.core.data.IdeaTreeGrowthEngine
import com.moryjin.moriyumi.core.model.IdeaTreeVisualStyle
import com.moryjin.moriyumi.core.model.NoteItem
import com.moryjin.vaelith.desktop.ui.studios.IdeaForestLayoutEngine
import com.moryjin.vaelith.desktop.ui.studios.KnowledgeGraphEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ForestAndGraphLogicTest {

    @Test
    fun ideaForestLayoutsAllFiveStylesWithinNormalizedCanvasBounds() {
        val root = NoteItem(
            id = "root",
            title = "جذر المشروع",
            content = "فكرة أساسية متكاملة تتفرع إلى عدة محاور علمية وتقنية مترابطة بعناية فائقة.",
            treeId = "tree_1",
            treeVisualStyle = IdeaTreeVisualStyle.SKILL_TREE_RPG.name,
        )
        val b1 = NoteItem(id = "b1", title = "الفرع الأول", content = "تفصيل عميق للفرع الأول.", treeId = "tree_1", parentNoteId = "root")
        val b2 = NoteItem(id = "b2", title = "الفرع الثاني", content = "تفصيل عميق للفرع الثاني.", treeId = "tree_1", parentNoteId = "root", treeNodePosX = 0.72f, treeNodePosY = 0.34f)
        val b3 = NoteItem(id = "b3", title = "فرع ثانوي", content = "تفصيل فرعي متشعب.", treeId = "tree_1", parentNoteId = "b1")

        val status = IdeaTreeGrowthEngine.evaluateTree("tree_1", listOf(root, b1, b2, b3), emptySet())!!
        for (style in IdeaTreeVisualStyle.entries) {
            val positions = IdeaForestLayoutEngine.computeNodePositions(status, style)
            assertEquals("Every node must get a layout position for $style", 4, positions.size)
            positions.values.forEach { (nx, ny) ->
                assertTrue("x out of bounds for $style: $nx", nx in 0.04f..0.96f)
                assertTrue("y out of bounds for $style: $ny", ny in 0.04f..0.96f)
            }
            // Custom drag coordinates must be honored verbatim
            assertEquals(0.72f, positions["b2"]!!.first, 0.001f)
            assertEquals(0.34f, positions["b2"]!!.second, 0.001f)
        }
    }

    @Test
    fun knowledgeGraphEnforces250NodeCapAndAutoSettlesOn2000NoteVault() {
        val syntheticNotes = (1..2000).map { i ->
            val link = if (i > 1) "راجع [[ملاحظة ${i - 1}]] #فاليث" else "#فاليث"
            NoteItem(
                id = "n_$i",
                title = "ملاحظة $i",
                content = "محتوى تجريبي $link",
                isPinned = i <= 5,
            )
        }

        val graph = KnowledgeGraphEngine.buildCappedGraph(syntheticNotes, maxNodes = 250)
        assertTrue("Node count must be capped at <= 250 (got ${graph.nodes.size})", graph.nodes.size <= 250)
        assertEquals(250, graph.nodes.size)
        assertTrue("Truncated flag must be true for 2000-note vault", graph.wasCapped)

        val settled = KnowledgeGraphEngine.runPhysicsUntilSettled(graph.nodes, graph.edges, maxSteps = 220)
        assertTrue("Physics solver must settle cleanly within maxSteps", settled.stepsRun <= 220)
        assertTrue("All settled coordinates must be finite", settled.positions.all { it.x.isFinite() && it.y.isFinite() })
    }
}
