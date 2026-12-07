package com.moryjin.moriyumi.core.data

import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

data class PhysicsNodeState(
    val id: String,
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    val radius: Float,
)

/**
 * Real-time 60/120fps Force-Directed Spring Physics Solver for Moriyumi Knowledge Graph.
 * Combines Coulomb repulsion, Hooke edge springs, gentle center gravity, and velocity damping
 * so dragging any node organically pulls and bounces connected neighbors like Obsidian Graph View.
 */
object GraphPhysicsSolver {
    private const val GOLDEN_ANGLE = 2.3999632f

    fun createInitialLayout(
        nodes: List<GraphNode>,
        existing: Map<String, PhysicsNodeState> = emptyMap(),
    ): List<PhysicsNodeState> {
        return nodes.mapIndexed { idx, node ->
            val radius = (14f + (node.connectionCount.coerceAtMost(8) * 2.4f) + if (node.isPinned) 3f else 0f)
            val prev = existing[node.noteId]
            if (prev != null) {
                prev.copy(radius = radius)
            } else {
                val dist = 54f * sqrt((idx + 1).toFloat())
                val angle = idx * GOLDEN_ANGLE
                PhysicsNodeState(
                    id = node.noteId,
                    x = cos(angle) * dist,
                    y = sin(angle) * dist,
                    radius = radius,
                )
            }
        }
    }

    fun step(
        nodes: List<PhysicsNodeState>,
        edges: List<GraphEdge>,
        draggedNodeId: String? = null,
        repulsionStrength: Float = 5200f,
        springRestLength: Float = 135f,
        centerGravity: Float = 0.016f,
        damping: Float = 0.84f,
        dt: Float = 1f,
    ): Float {
        if (nodes.isEmpty()) return 0f
        val indexById = HashMap<String, Int>(nodes.size * 2)
        nodes.forEachIndexed { i, n -> indexById[n.id] = i }

        val fx = FloatArray(nodes.size)
        val fy = FloatArray(nodes.size)

        // 1. Coulomb pairwise repulsion
        for (i in nodes.indices) {
            val a = nodes[i]
            for (j in i + 1 until nodes.size) {
                val b = nodes[j]
                val dx = b.x - a.x
                val dy = b.y - a.y
                val distSq = (dx * dx + dy * dy).coerceAtLeast(36f)
                val dist = sqrt(distSq)
                val minDist = (a.radius + b.radius) * 1.9f
                val boost = if (dist < minDist) 2.2f else 1f
                val force = (repulsionStrength * boost) / distSq
                val ux = dx / dist
                val uy = dy / dist
                fx[i] -= ux * force
                fy[i] -= uy * force
                fx[j] += ux * force
                fy[j] += uy * force
            }
        }

        // 2. Hooke spring attraction along WikiLinks & Shared Tags
        edges.forEach { edge ->
            val ia = indexById[edge.fromId] ?: return@forEach
            val ib = indexById[edge.toId] ?: return@forEach
            val a = nodes[ia]
            val b = nodes[ib]
            val dx = b.x - a.x
            val dy = b.y - a.y
            val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
            val rest = if (edge.kind == GraphEdgeKind.WIKILINK) springRestLength else springRestLength * 1.35f
            val k = if (edge.kind == GraphEdgeKind.WIKILINK) 0.042f else 0.016f
            val displacement = dist - rest
            val pull = displacement * k
            val ux = dx / dist
            val uy = dy / dist
            fx[ia] += ux * pull
            fy[ia] += uy * pull
            fx[ib] -= ux * pull
            fy[ib] -= uy * pull
        }

        // 3. Center gravity + damped velocity integration
        var totalEnergy = 0f
        val maxSpeed = 24f
        for (i in nodes.indices) {
            val n = nodes[i]
            if (n.id == draggedNodeId) {
                n.vx = 0f
                n.vy = 0f
                continue
            }
            fx[i] += -n.x * centerGravity
            fy[i] += -n.y * centerGravity

            n.vx = (n.vx + fx[i] * dt) * damping
            n.vy = (n.vy + fy[i] * dt) * damping

            val speed = hypot(n.vx.toDouble(), n.vy.toDouble()).toFloat()
            if (speed > maxSpeed) {
                val scale = maxSpeed / speed
                n.vx *= scale
                n.vy *= scale
            }
            n.x += n.vx * dt
            n.y += n.vy * dt
            totalEnergy += speed
        }
        return totalEnergy / nodes.size
    }
}
