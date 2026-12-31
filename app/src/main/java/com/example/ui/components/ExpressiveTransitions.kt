package com.example.ui.components

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith

object ExpressiveTransitions {
    fun window(reduced: Boolean, forward: Boolean, shared: Boolean = false): ContentTransform {
        if (reduced) return EnterTransition.None togetherWith ExitTransition.None
        val direction = if (forward) 1 else -1
        val enter = fadeIn(tween(VisualPrefs.ms(250))) + (if (shared) EnterTransition.None else
            slideInHorizontally(GelMotion.snappy()) { direction * it / 14 } + scaleIn(tween(VisualPrefs.ms(230)), 0.98f))
        val exit = fadeOut(tween(VisualPrefs.ms(180))) + (if (shared) ExitTransition.None else
            slideOutHorizontally(tween(VisualPrefs.ms(180))) { -direction * it / 20 } + scaleOut(tween(VisualPrefs.ms(180)), 0.99f))
        return enter togetherWith exit
    }

    fun sheet(reduced: Boolean, opening: Boolean): ContentTransform {
        if (reduced) return EnterTransition.None togetherWith ExitTransition.None
        return if (opening) {
            (fadeIn(tween(VisualPrefs.ms(220))) + slideInVertically(GelMotion.snappy()) { it / 20 }) togetherWith fadeOut(tween(VisualPrefs.ms(140)))
        } else {
            fadeIn(tween(VisualPrefs.ms(180))) togetherWith (fadeOut(tween(VisualPrefs.ms(170))) + slideOutVertically(tween(VisualPrefs.ms(180))) { it / 20 })
        }
    }
}
