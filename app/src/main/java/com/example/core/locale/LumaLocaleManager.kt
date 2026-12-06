package com.example.core.locale

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import androidx.compose.ui.unit.LayoutDirection
import java.util.Locale

enum class LumaLanguage(
    val code: String,
    val nativeLabel: String,
    val englishLabel: String,
    val isRtl: Boolean = false
) {
    SYSTEM("system", "System Default", "System Default"),
    ENGLISH("en", "English", "English"),
    SPANISH("es", "Español", "Spanish"),
    FRENCH("fr", "Français", "French"),
    HINDI("hi", "हिन्दी", "Hindi"),
    ARABIC("ar", "العربية", "Arabic", isRtl = true),
    JAPANESE("ja", "日本語", "Japanese"),
    GERMAN("de", "Deutsch", "German"),
    PORTUGUESE("pt", "Português", "Portuguese");

    companion object {
        fun fromCode(code: String): LumaLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: SYSTEM
    }
}

object LumaLocaleManager {

    fun resolveLocale(languageCode: String): Locale {
        val lang = LumaLanguage.fromCode(languageCode)
        return if (lang == LumaLanguage.SYSTEM) {
            Locale.getDefault()
        } else {
            Locale.forLanguageTag(lang.code)
        }
    }

    fun resolveLayoutDirection(languageCode: String): LayoutDirection {
        val locale = resolveLocale(languageCode)
        val lang = locale.language.lowercase(Locale.US)
        return if (lang in setOf("ar", "he", "iw", "fa", "ur")) {
            LayoutDirection.Rtl
        } else {
            LayoutDirection.Ltr
        }
    }

    fun localizedContext(base: Context, languageCode: String): Context {
        val locale = resolveLocale(languageCode)
        val config = Configuration(base.resources.configuration)
        config.setLocales(LocaleList(locale))
        config.setLayoutDirection(locale)
        val configContext = base.createConfigurationContext(config)
        return object : android.content.ContextWrapper(base) {
            override fun getResources(): android.content.res.Resources = configContext.resources
        }
    }
}
