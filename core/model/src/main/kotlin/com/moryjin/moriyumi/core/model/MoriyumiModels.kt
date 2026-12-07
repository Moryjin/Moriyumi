package com.moryjin.moriyumi.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class MoriyumiThemeMode {
    DARK,
    LIGHT,
    AMOLED,
}

@Serializable
enum class AttachmentType {
    IMAGE,
    AUDIO,
    PDF,
}

@Serializable
data class NoteAttachment(
    val id: String,
    val type: AttachmentType,
    val name: String,
    val uri: String,
    val sizeBytes: Long = 0L,
    val durationSec: Int = 0,
    val createdAtMs: Long = System.currentTimeMillis(),
)

@Serializable
data class NoteItem(
    val id: String,
    val title: String,
    val content: String,
    val folderId: String? = null,
    val tagIds: List<String> = emptyList(),
    val isFavorite: Boolean = false,
    val isPinned: Boolean = false,
    val isTrashed: Boolean = false,
    val trashedAtMs: Long? = null,
    val timeSpentSec: Long = 0L,
    val attachments: List<NoteAttachment> = emptyList(),
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis(),
) {
    val wordCount: Int
        get() = countWords("$title $content")
}

@Serializable
data class FolderItem(
    val id: String,
    val name: String,
    val colorHex: String = "#F2B84B",
    val createdAtMs: Long = System.currentTimeMillis(),
)

@Serializable
data class TagItem(
    val id: String,
    val name: String,
    val colorHex: String = "#5CD6C0",
)

@Serializable
enum class ChatRole {
    USER,
    ASSISTANT,
}

@Serializable
data class ChatMessage(
    val id: String,
    val role: ChatRole,
    val content: String,
    val providerLabel: String = "محلي ذكي",
    val timestampMs: Long = System.currentTimeMillis(),
)

@Serializable
enum class AiAction(val labelAr: String, val subtitleAr: String) {
    IMPROVE("تحسين الصياغة", "تنقيح النص وتصحيح الترقيم والفراغات"),
    SUMMARIZE("تلخيص موجز", "استخلاص الزبدة في فقرة مركزة"),
    GENERATE_TITLE("اقتراح عنوان", "عنوان ذكي مختصر يعبر عن الملاحظة"),
    EXTRACT_POINTS("استخراج النقاط", "تحويل الأفكار إلى نقاط مرقّمة"),
    TO_LIST("تحويل لقائمة مهام", "إنشاء قائمة مهام قابلة للتنفيذ"),
    TRANSLATE_AR("ترجمة للعربية", "صياغة النص باللغة العربية الفصحى"),
    TRANSLATE_EN("Translate to English", "Clear English translation"),
}

@Serializable
enum class AiProvider(
    val id: String,
    val labelAr: String,
    val defaultModel: String,
    val endpoint: String,
) {
    OFFLINE_SMART("OFFLINE_SMART", "الذكاء المحلي (دون إنترنت)", "moriyumi-local-v2", ""),
    GEMINI("GEMINI", "Google Gemini API", "gemini-2.5-flash", "https://generativelanguage.googleapis.com/v1beta/models"),
    OPENAI("OPENAI", "OpenAI API", "gpt-4o-mini", "https://api.openai.com/v1/chat/completions"),
    GROQ("GROQ", "Groq Cloud", "llama-3.3-70b-versatile", "https://api.groq.com/openai/v1/chat/completions"),
    OPENROUTER("OPENROUTER", "OpenRouter", "google/gemini-2.5-flash", "https://openrouter.ai/api/v1/chat/completions");

    companion object {
        fun fromId(id: String): AiProvider = entries.firstOrNull { it.id == id } ?: OFFLINE_SMART
    }
}

@Serializable
enum class StickerRarity(val labelAr: String, val colorHex: String, val xpBonus: Int) {
    COMMON("شائع", "#8EA0B5", 10),
    RARE("نادر", "#5CD6C0", 25),
    EPIC("ملحمي", "#B583F2", 50),
    LEGENDARY("أسطوري", "#F2B84B", 100),
}

@Serializable
data class StickerDef(
    val id: String,
    val nameAr: String,
    val badgeCode: String,
    val rarity: StickerRarity,
)

val MORIYUMI_STICKERS_POOL: List<StickerDef> = listOf(
    // Common (10)
    StickerDef("st_01", "بداية مشرقة", "SUN", StickerRarity.COMMON),
    StickerDef("st_02", "خطوة أولى", "STEP", StickerRarity.COMMON),
    StickerDef("st_03", "قلب دافئ", "HEART", StickerRarity.COMMON),
    StickerDef("st_04", "نجمة الفكرة", "STAR", StickerRarity.COMMON),
    StickerDef("st_05", "شرارة الحماس", "SPARK", StickerRarity.COMMON),
    StickerDef("st_06", "إلهام يومي", "IDEA", StickerRarity.COMMON),
    StickerDef("st_07", "هدوء الفكر", "CALM", StickerRarity.COMMON),
    StickerDef("st_08", "تأمل عميق", "MIND", StickerRarity.COMMON),
    StickerDef("st_09", "إنجاز جميل", "DONE", StickerRarity.COMMON),
    StickerDef("st_10", "دفتر المعرفة", "BOOK", StickerRarity.COMMON),
    // Rare (7)
    StickerDef("st_11", "عبقري التدوين", "IQ", StickerRarity.RARE),
    StickerDef("st_12", "انطلاقة صاروخية", "JET", StickerRarity.RARE),
    StickerDef("st_13", "جوهرة الفكرة", "GEM", StickerRarity.RARE),
    StickerDef("st_14", "تاج التركيز", "CROWN", StickerRarity.RARE),
    StickerDef("st_15", "كأس المثابرة", "CUP", StickerRarity.RARE),
    StickerDef("st_16", "حكيم الكلمات", "SAGE", StickerRarity.RARE),
    StickerDef("st_17", "رائد الإبداع", "ART", StickerRarity.RARE),
    // Epic (5)
    StickerDef("st_18", "عنقاء الإلهام", "PHX", StickerRarity.EPIC),
    StickerDef("st_19", "تنين الخيال", "DRG", StickerRarity.EPIC),
    StickerDef("st_20", "شعلة الأتيليه", "FLM", StickerRarity.EPIC),
    StickerDef("st_21", "هلال السكون", "MOON", StickerRarity.EPIC),
    StickerDef("st_22", "نيزك العبقرية", "MTR", StickerRarity.EPIC),
    // Legendary (3)
    StickerDef("st_23", "ملك الكتابة", "KING", StickerRarity.LEGENDARY),
    StickerDef("st_24", "سيد الكلمات", "LORD", StickerRarity.LEGENDARY),
    StickerDef("st_25", "أسطورة موريومي", "MYTH", StickerRarity.LEGENDARY),
)

@Serializable
data class GamificationState(
    val totalXp: Int = 0,
    val totalWords: Int = 0,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val lastActiveDate: String = "",
    val unlockedStickerIds: List<String> = emptyList(),
) {
    val level: Int
        get() = (totalXp / 200) + 1
    val xpIntoCurrentLevel: Int
        get() = totalXp % 200
    val levelProgress: Float
        get() = (xpIntoCurrentLevel / 200f).coerceIn(0f, 1f)
}

@Serializable
data class MoriyumiSettings(
    val themeMode: MoriyumiThemeMode = MoriyumiThemeMode.DARK,
    val fontSizeSp: Float = 17f,
    val securityEnabled: Boolean = false,
    val biometricEnabled: Boolean = false,
    val autoLockMinutes: Int = 5,
    val pinSaltHex: String = "",
    val pinHashHex: String = "",
    val aiProviderId: String = AiProvider.OFFLINE_SMART.id,
    val aiApiKey: String = "",
    val aiModel: String = AiProvider.OFFLINE_SMART.defaultModel,
)

@Serializable
data class MoriyumiBackupBundle(
    val version: Int = 2,
    val exportedAtMs: Long = System.currentTimeMillis(),
    val notes: List<NoteItem> = emptyList(),
    val folders: List<FolderItem> = emptyList(),
    val tags: List<TagItem> = emptyList(),
    val gamification: GamificationState = GamificationState(),
)

fun countWords(text: String): Int =
    text.trim().split(Regex("\\s+")).count { it.isNotBlank() }

fun formatTimeSpent(seconds: Long): String {
    val safe = seconds.coerceAtLeast(0L)
    val h = safe / 3600L
    val m = (safe % 3600L) / 60L
    val s = safe % 60L
    return when {
        h > 0L -> "${h}س ${m}د"
        m > 0L -> "${m}د ${s}ث"
        else -> "${s}ث"
    }
}
