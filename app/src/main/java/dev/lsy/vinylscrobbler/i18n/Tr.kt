package dev.lsy.vinylscrobbler.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

val LocalLang = staticCompositionLocalOf { Lang.DE }

@Composable
fun tr(de: String, en: String): String = if (LocalLang.current == Lang.EN) en else de
