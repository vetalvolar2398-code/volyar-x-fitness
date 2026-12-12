package com.volyarx.fitness.core.model

import kotlinx.serialization.Serializable

/** Localized single string. Italian/English fall back to English, then Russian. */
@Serializable
data class LocalizedText(val ru: String, val en: String, val it: String? = null) {
    fun get(lang: AppLanguage): String = when (lang) {
        AppLanguage.RU -> ru
        AppLanguage.EN -> en
        AppLanguage.IT -> it ?: en
    }
}

/** Localized list of strings (e.g. technique steps). */
@Serializable
data class LocalizedList(
    val ru: List<String> = emptyList(),
    val en: List<String> = emptyList(),
    val it: List<String> = emptyList(),
) {
    fun get(lang: AppLanguage): List<String> = when (lang) {
        AppLanguage.RU -> ru.ifEmpty { en }
        AppLanguage.EN -> en.ifEmpty { ru }
        AppLanguage.IT -> it.ifEmpty { en.ifEmpty { ru } }
    }
}
