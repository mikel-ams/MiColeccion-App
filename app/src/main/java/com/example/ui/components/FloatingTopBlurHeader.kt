package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalGlassSettings
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur

/**
 * Floating header wrapper shared across main tabs, export, detail, and editor screens.
 * Mirrors the bottom edge blur with a continuous top-to-bottom progressive blur (1f -> 0f)
 * and a richer translucent frosted tint at the top for crisp title/action legibility.
 */
@Composable
fun FloatingTopBlurHeader(
    hazeState: HazeState?,
    modifier: Modifier = Modifier,
    blurRadius: Dp = FrostedBlurTokens.HeaderBlurRadius,
    fadeTail: Dp = FrostedBlurTokens.HeaderFadeTail,
    content: @Composable ColumnScope.() -> Unit
) {
    val glass = LocalGlassSettings.current
    val bgColor = MaterialTheme.colorScheme.background

    val backdropModifier = if (glass.useGlassEffect && !glass.reduceTransparency && hazeState != null) {
        val topAlpha = FrostedBlurTokens.headerTopTintAlpha(glass.isDark)
        val style = remember(blurRadius, bgColor, glass.isDark, topAlpha) {
            HazeBlurStyle {
                blurEnabled(true)
                blurRadius(blurRadius)
                backgroundColor(bgColor)
                noiseFactor(FrostedBlurTokens.noiseFactor(glass.isDark))
                colorEffects(
                    listOf(
                        HazeColorEffect.tint(bgColor.copy(alpha = topAlpha))
                    )
                )
                fallbackColorEffect(
                    HazeColorEffect.tint(
                        Brush.verticalGradient(
                            0.00f to bgColor.copy(alpha = 0.94f),
                            0.35f to bgColor.copy(alpha = 0.72f),
                            0.72f to bgColor.copy(alpha = 0.28f),
                            1.00f to bgColor.copy(alpha = 0f)
                        )
                    )
                )
                progressive(
                    HazeProgressive.verticalGradient(
                        easing = androidx.compose.animation.core.FastOutSlowInEasing,
                        startY = 0f,
                        startIntensity = 1f,
                        endY = Float.POSITIVE_INFINITY,
                        endIntensity = 0f
                    )
                )
            }
        }
        Modifier.hazeBlur(
            input = HazeInput.Sources(hazeState),
            style = style,
            performanceMode = HazePerformanceMode.Quality
        )
    } else {
        Modifier.background(Brush.verticalGradient(
            0f to bgColor, .77f to bgColor.copy(alpha = if (glass.reduceTransparency) 1f else .94f),
            1f to bgColor.copy(alpha = 0f)
        ))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(backdropModifier)
            .padding(bottom = fadeTail)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding(),
            content = content
        )
    }
}
