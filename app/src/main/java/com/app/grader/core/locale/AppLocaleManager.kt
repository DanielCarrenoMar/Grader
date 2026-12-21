package com.app.grader.core.locale

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import com.app.grader.infrastructure.appConfig.AppConfig
import java.util.Locale

enum class AppLanguage(val tag: String) {
    SYSTEM(""),
    SPANISH("es"),
    ENGLISH("en");

    companion object {
        fun fromTag(tag: String): AppLanguage {
            val normalized = tag.trim().lowercase()
            return entries.firstOrNull { it.tag == normalized } ?: SYSTEM
        }
    }
}

object AppLocaleManager {
    fun applyLanguage(context: Context, languageTag: String) {
        val normalized = AppLanguage.fromTag(languageTag).tag
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeManager = context.getSystemService(LocaleManager::class.java)
            localeManager.applicationLocales = if (normalized.isBlank()) {
                LocaleList.getEmptyLocaleList()
            } else {
                LocaleList.forLanguageTags(normalized)
            }
        } else {
            val locale = if (normalized.isBlank()) {
                Locale.getDefault()
            } else {
                Locale.forLanguageTag(normalized)
            }
            Locale.setDefault(locale)
            (context as? Activity)?.recreate()
        }
    }

    fun wrapContext(base: Context): Context {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return base
        }
        val prefs = base.getSharedPreferences(AppConfig.PREFS_NAME, Context.MODE_PRIVATE)
        val tag = prefs.getString(AppConfig.LANGUAGE_TAG, "").orEmpty()
        if (tag.isBlank()) {
            return base
        }
        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLocales(LocaleList(locale))
        return base.createConfigurationContext(config)
    }
}
