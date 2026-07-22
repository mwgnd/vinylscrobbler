package dev.lsy.vinylscrobbler.i18n

import androidx.compose.runtime.staticCompositionLocalOf

object CurrentLang {
    @Volatile
    var value: Lang = Lang.DE
}
