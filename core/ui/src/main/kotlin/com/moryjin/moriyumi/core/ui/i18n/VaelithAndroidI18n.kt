package com.moryjin.moriyumi.core.ui.i18n

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import androidx.compose.runtime.staticCompositionLocalOf
import com.moryjin.moriyumi.core.model.VaelithI18n
import com.moryjin.moriyumi.core.model.VaelithLanguage
import java.util.Locale

val LocalVaelithLanguage = staticCompositionLocalOf { VaelithLanguage.ARABIC.tag }

/**
 * Android runtime binding for VaelithI18n backed directly by standard
 * res/values-<lang>/strings.xml resources compiled by AGP.
 */
object VaelithAndroidI18n {
    private const val PREFS_NAME = "vaelith_locale_prefs"
    private const val KEY_LANG = "app_language"

    @Volatile
    private var cachedTag: String? = null

    @Volatile
    private var cachedResources: Resources? = null

    fun readSavedLanguageTag(context: Context): String {
        return runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_LANG, VaelithLanguage.SYSTEM.tag)
                ?: VaelithLanguage.SYSTEM.tag
        }.getOrDefault(VaelithLanguage.SYSTEM.tag)
    }

    fun persistLanguageTagSync(context: Context, tag: String) {
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LANG, tag)
                .apply()
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching {
                val lm = context.getSystemService(LocaleManager::class.java)
                val list = if (tag.equals(VaelithLanguage.SYSTEM.tag, ignoreCase = true)) {
                    LocaleList.getEmptyLocaleList()
                } else {
                    LocaleList.forLanguageTags(tag)
                }
                lm?.applicationLocales = list
            }
        }
    }

    fun localeFor(effective: VaelithLanguage): Locale = when (effective) {
        VaelithLanguage.CHINESE -> Locale.SIMPLIFIED_CHINESE
        VaelithLanguage.PORTUGUESE -> Locale.forLanguageTag("pt-BR")
        else -> Locale.forLanguageTag(effective.tag)
    }

    fun wrapContext(base: Context, settingTag: String = readSavedLanguageTag(base)): Context {
        val deviceLocale = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            Resources.getSystem().configuration.locales[0]
        } else {
            @Suppress("DEPRECATION")
            Resources.getSystem().configuration.locale
        }
        val effective = VaelithLanguage.resolveEffective(settingTag, deviceLocale)
        val locale = localeFor(effective)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return base.createConfigurationContext(config)
    }

    fun applyLocale(context: Context, settingTag: String): VaelithLanguage {
        val deviceLocale = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            Resources.getSystem().configuration.locales[0]
        } else {
            @Suppress("DEPRECATION")
            Resources.getSystem().configuration.locale
        }
        val effective = VaelithLanguage.resolveEffective(settingTag, deviceLocale)
        if (cachedTag != effective.tag || cachedResources == null) {
            val localizedCtx = wrapContext(context.applicationContext, effective.tag)
            cachedResources = localizedCtx.resources
            cachedTag = effective.tag
        }
        val res = cachedResources
        VaelithI18n.activeLanguageTag = effective.tag
        VaelithI18n.resolver = { key ->
            val id = VaelithStringMap.lookupResId(key)
            if (id != 0 && res != null) {
                runCatching { res.getString(id) }.getOrDefault(key)
            } else {
                key
            }
        }
        return effective
    }
}
