package com.moryjin.moriyumi.core.data

import com.moryjin.moriyumi.core.model.NoteItem
import org.junit.Assert.assertTrue
import org.junit.Test

class GraphPhysicsSolverTest {

    @Test
    fun perf05_physicsSolverSettlesWithinBoundedTicksOn120Nodes() {
        val notes = (1..120).map { i ->
            NoteItem(
                id = "n-$i",
                title = "Note $i",
                content = if (i > 1) "Links to [[Note ${i - 1}]] #topic${i % 5}" else "Root #topic0",
            )
        }
        val graph = MoriyumiKnowledgeEngine.buildGraph(notes)
        assertTrue(graph.nodes.size == 120)

        val state = GraphPhysicsSolver.createInitialLayout(graph.nodes).toMutableList()
        var lastEnergy = Float.MAX_VALUE
        repeat(180) {
            lastEnergy = GraphPhysicsSolver.step(state, graph.edges)
        }
        assertTrue("Expected finite layout coordinates", state.all { it.x.isFinite() && it.y.isFinite() })
        assertTrue("Expected energy to decay cleanly (got $lastEnergy)", lastEnergy < 20f)
    }
}
