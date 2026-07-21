package dev.lsy.vinylscrobbler.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween

object Motion {
    const val Fast = 150
    const val Base = 240
}

val VsEasing: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

fun <T> vsTween(durationMillis: Int = Motion.Base, delayMillis: Int = 0) =
    tween<T>(durationMillis = durationMillis, delayMillis = delayMillis, easing = VsEasing)
