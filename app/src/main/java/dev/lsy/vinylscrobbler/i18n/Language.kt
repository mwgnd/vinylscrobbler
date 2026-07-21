package dev.lsy.vinylscrobbler.i18n

enum class LanguagePref {
    SYSTEM,
    DE,
    EN;

    companion object {
        fun fromString(value: String?): LanguagePref =
            entries.firstOrNull { it.name == value } ?: SYSTEM
    }
}

enum class Lang { DE, EN }

fun pick(lang: Lang, de: String, en: String): String = if (lang == Lang.EN) en else de
