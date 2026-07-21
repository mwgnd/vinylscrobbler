package dev.lsy.vinylscrobbler.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatBytes(bytes: Long): String = when {
    bytes < 1024L -> "$bytes B"
    bytes < 1024L * 1024L -> "%.1f KB".format(Locale.GERMAN, bytes / 1024.0)
    else -> "%.1f MB".format(Locale.GERMAN, bytes / (1024.0 * 1024.0))
}

fun formatNumber(value: Int): String = "%,d".format(Locale.GERMAN, value).replace(',', '.')

fun formatSyncTime(millis: Long): String {
    if (millis <= 0L) return "NOCH NIE"
    val minutes = (System.currentTimeMillis() - millis) / 60000L
    return when {
        minutes < 1L -> "GERADE EBEN"
        minutes < 60L -> "VOR $minutes MIN"
        else -> "HEUTE · " + SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(millis))
    }
}
