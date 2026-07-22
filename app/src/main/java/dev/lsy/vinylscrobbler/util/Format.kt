package dev.lsy.vinylscrobbler.util

import dev.lsy.vinylscrobbler.i18n.Lang
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun localeFor(lang: Lang): Locale = if (lang == Lang.EN) Locale.US else Locale.GERMAN

fun formatBytes(bytes: Long, lang: Lang): String {
    val locale = localeFor(lang)
    return when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> "%.1f KB".format(locale, bytes / 1024.0)
        else -> "%.1f MB".format(locale, bytes / (1024.0 * 1024.0))
    }
}

fun formatNumber(value: Int, lang: Lang): String = "%,d".format(localeFor(lang), value)

fun formatSyncTime(millis: Long, lang: Lang): String {
    if (millis <= 0L) return if (lang == Lang.EN) "NEVER" else "NOCH NIE"
    val minutes = (System.currentTimeMillis() - millis) / 60000L
    return when {
        minutes < 1L -> if (lang == Lang.EN) "JUST NOW" else "GERADE EBEN"
        minutes < 60L -> if (lang == Lang.EN) "$minutes MIN AGO" else "VOR $minutes MIN"
        else -> (if (lang == Lang.EN) "TODAY · " else "HEUTE · ") +
            SimpleDateFormat("HH:mm", localeFor(lang)).format(Date(millis))
    }
}

fun formatRelativeDetailed(millis: Long, lang: Lang): String {
    val diff = System.currentTimeMillis() - millis
    val minutes = diff / 60000L
    return when {
        millis <= 0L -> ""
        minutes < 1L -> if (lang == Lang.EN) "JUST NOW" else "GERADE EBEN"
        minutes < 60L -> if (lang == Lang.EN) "$minutes MIN AGO" else "VOR $minutes MIN"
        minutes < 24L * 60L -> if (lang == Lang.EN) "${minutes / 60L} HR AGO" else "VOR ${minutes / 60L} STD"
        else -> {
            val pattern = if (lang == Lang.EN) "MM/dd/yy · HH:mm" else "dd.MM.yy · HH:mm"
            SimpleDateFormat(pattern, localeFor(lang)).format(Date(millis))
        }
    }
}
