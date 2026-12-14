package com.moryjin.moriyumi.core.model

import java.util.Locale

enum class VaelithLanguage(
    val tag: String,
    val nativeLabel: String,
    val englishName: String,
    val isRtl: Boolean = false,
) {
    SYSTEM("system", "لغة النظام · System", "System Default", false),
    ARABIC("ar", "العربية", "Arabic", true),
    ENGLISH("en", "English", "English", false),
    ITALIAN("it", "Italiano", "Italian", false),
    TURKISH("tr", "Türkçe", "Turkish", false),
    FRENCH("fr", "Français", "French", false),
    GERMAN("de", "Deutsch", "German", false),
    CHINESE("zh-CN", "简体中文", "Chinese (Simplified)", false),
    JAPANESE("ja", "日本語", "Japanese", false),
    SPANISH("es", "Español", "Spanish", false),
    PORTUGUESE("pt-BR", "Português (Brasil)", "Portuguese (Brazil)", false),
    RUSSIAN("ru", "Русский", "Russian", false),
    KOREAN("ko", "한국어", "Korean", false),
    ;

    companion object {
        val selectableLanguages: List<VaelithLanguage> = entries.toList()

        fun fromTag(tag: String?): VaelithLanguage {
            val clean = tag?.trim().orEmpty()
            if (clean.isEmpty() || clean.equals("system", ignoreCase = true)) return SYSTEM
            entries.firstOrNull { it.tag.equals(clean, ignoreCase = true) }?.let { return it }
            val lower = clean.lowercase(Locale.ROOT)
            return when {
                lower.startsWith("ar") -> ARABIC
                lower.startsWith("en") -> ENGLISH
                lower.startsWith("it") -> ITALIAN
                lower.startsWith("tr") -> TURKISH
                lower.startsWith("fr") -> FRENCH
                lower.startsWith("de") -> GERMAN
                lower.startsWith("zh") -> CHINESE
                lower.startsWith("ja") -> JAPANESE
                lower.startsWith("es") -> SPANISH
                lower.startsWith("pt") -> PORTUGUESE
                lower.startsWith("ru") -> RUSSIAN
                lower.startsWith("ko") -> KOREAN
                else -> ENGLISH
            }
        }

        fun resolveEffective(settingTag: String?, deviceLocale: Locale = Locale.getDefault()): VaelithLanguage {
            val chosen = fromTag(settingTag)
            if (chosen != SYSTEM) return chosen
            val lang = deviceLocale.language.lowercase(Locale.ROOT)
            return when (lang) {
                "ar" -> ARABIC
                "en" -> ENGLISH
                "it" -> ITALIAN
                "tr" -> TURKISH
                "fr" -> FRENCH
                "de" -> GERMAN
                "zh" -> CHINESE
                "ja" -> JAPANESE
                "es" -> SPANISH
                "pt" -> PORTUGUESE
                "ru" -> RUSSIAN
                "ko" -> KOREAN
                else -> ENGLISH
            }
        }

        fun isRtlTag(effectiveTag: String?): Boolean =
            resolveEffective(effectiveTag).isRtl
    }
}

/**
 * Lightweight, pure-JVM localization bridge backed at Android runtime by standard
 * Android res/values-<lang>/strings.xml resources. In headless JVM unit tests,
 * falls back cleanly to the canonical Arabic source text so existing tests remain intact.
 */
object VaelithI18n {
    @Volatile
    var activeLanguageTag: String = VaelithLanguage.ARABIC.tag

    @Volatile
    var resolver: ((String) -> String)? = null

    val isRtl: Boolean
        get() = VaelithLanguage.isRtlTag(activeLanguageTag)

    fun tr(sourceAr: String): String {
        val fn = resolver ?: return sourceAr
        return fn(sourceAr)
    }

    fun trf(sourceArPattern: String, vararg args: Any?): String {
        val pattern = tr(sourceArPattern)
        return runCatching {
            String.format(Locale.forLanguageTag(activeLanguageTag), pattern, *args)
        }.getOrElse {
            runCatching {
                String.format(Locale.ROOT, sourceArPattern, *args)
            }.getOrDefault(pattern)
        }
    }
}

fun tr(sourceAr: String): String = VaelithI18n.tr(sourceAr)

fun trf(sourceArPattern: String, vararg args: Any?): String = VaelithI18n.trf(sourceArPattern, *args)
