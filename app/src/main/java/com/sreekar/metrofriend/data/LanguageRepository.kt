package com.sreekar.metrofriend.data

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

enum class AppLanguage(val tag: String) {
    SYSTEM(""), ENGLISH("en"), HINDI("hi"), TELUGU("te"), URDU("ur");

    companion object {
        fun fromTag(tag: String?): AppLanguage = entries.firstOrNull { it != SYSTEM && it.tag == tag } ?: SYSTEM
    }
}

class LanguageRepository(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val _language = MutableStateFlow(read())
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    val appliesWithoutRestart: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    fun set(language: AppLanguage) {
        prefs.edit { putString(KEY, language.tag) }
        _language.value = language
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            appContext.getSystemService(LocaleManager::class.java).applicationLocales =
                if (language == AppLanguage.SYSTEM) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(language.tag)
        }
    }

    fun refresh() {
        _language.value = read()
    }

    private fun read(): AppLanguage =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            AppLanguage.fromTag(appContext.getSystemService(LocaleManager::class.java).applicationLocales[0]?.language)
        } else {
            AppLanguage.fromTag(prefs.getString(KEY, null))
        }

    companion object {
        private const val PREFS = "settings"
        private const val KEY = "language"

        fun wrap(base: Context): Context {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return base
            val tag = base.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
            if (tag.isNullOrEmpty()) return base
            val locale = Locale.forLanguageTag(tag)
            Locale.setDefault(locale)
            val config = Configuration(base.resources.configuration).apply { setLocale(locale) }
            return base.createConfigurationContext(config)
        }
    }
}
