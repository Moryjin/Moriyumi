package com.moryjin.moriyumi.core.model

import kotlinx.serialization.Serializable

/**
 * Moriyumi v5.0 — Seed-to-Bloom Idea Forest & Interactive Flowchart/Diagram Models.
 */
@Serializable
enum class IdeaTreeStage(val labelAr: String, val badgeAr: String, val stageIndex: Int) {
    SEED("بذرة فكرة", "🌱 بذرة", 0),
    SAPLING_NEEDS_BRANCHES("شتلة تنتظر التفرّع", "🌿 شتلة", 1),
    YOUNG_TREE("شجرة نامية", "🌳 شجرة", 2),
    BLOOMING_SILVER("شجرة مزهرة مكتملة", "🌸 إزهار فضّي", 3),
    BLOOMING_GOLD("شجرة أسطورية مزهرة", "🏆 إزهار ذهبي", 4),
}

enum class IdeaTreeRewardTier(val labelAr: String, val xpBonus: Int, val minWords: Int) {
    NONE("قيد النمو", 0, 0),
    SILVER_500("مكافأة الشجرة الفضية (500+ كلمة)", 300, 500),
    GOLD_1000("مكافأة الشجرة الذهبية الأسطورية (1,000+ كلمة)", 650, 1000),
}

data class IdeaTreeBranchNode(
    val noteId: String,
    val displayTitle: String,
    val parentNoteId: String?,
    val depth: Int,
    val substantiveWords: Int,
    val rawWords: Int,
)

data class IdeaTreeStatus(
    val treeId: String,
    val rootNoteId: String,
    val rootTitle: String,
    val wordGoal: Int,
    val stage: IdeaTreeStage,
    val rootSubstantiveWords: Int,
    val totalSubstantiveWords: Int,
    val primaryBranchCount: Int,
    val qualifiedPrimaryBranches: Int,
    val subBranchCount: Int,
    val nodes: List<IdeaTreeBranchNode>,
    val overallProgress: Float,
    val rewardTier: IdeaTreeRewardTier,
    val rewardAlreadyClaimed: Boolean,
    val canClaimReward: Boolean,
    val nextMilestoneHintAr: String,
)

@Serializable
enum class DiagramNodeShape(val labelAr: String) {
    START_END("بداية / نهاية"),
    PROCESS("فكرة / خطوة"),
    DECISION("قرار / شرط"),
    NOTE_CARD("ملحوظة"),
    VAULT_LINK("رابط ملاحظة"),
}

@Serializable
data class DiagramNode(
    val id: String,
    val label: String,
    val shape: DiagramNodeShape = DiagramNodeShape.PROCESS,
    val x: Float = 0f,
    val y: Float = 0f,
    val colorHex: String = "#A882FF",
    val linkedNoteId: String? = null,
)

@Serializable
data class DiagramEdge(
    val id: String,
    val fromNodeId: String,
    val toNodeId: String,
    val label: String = "",
)

@Serializable
data class DiagramDocument(
    val id: String,
    val title: String,
    val nodes: List<DiagramNode> = emptyList(),
    val edges: List<DiagramEdge> = emptyList(),
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis(),
)
