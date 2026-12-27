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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalGlassSettings
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur

/**
 * Floating header wrapper shared across main tabs and product detail so scrolling
 * content glides beneath an even 20.dp Haze blur with a short fade tail underneath.
 */
@Composable
fun FloatingTopBlurHeader(
    hazeState: HazeState?,
    modifier: Modifier = Modifier,
    blurRadius: Dp = 20.dp,
    fadeTail: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val glass = LocalGlassSettings.current
    val bgColor = MaterialTheme.colorScheme.background

    val backdropModifier = if (glass.useGlassEffect && hazeState != null) {
        val style = remember(blurRadius) {
            HazeBlurStyle {
                blurEnabled(true)
                blurRadius(blurRadius)
                backgroundColor(Color.Transparent)
                progressive(
                    HazeProgressive.verticalGradient(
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
            style = style
        )
    } else {
        Modifier.background(bgColor)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(backdropModifier)
            .padding(bottom = if (glass.useGlassEffect && hazeState != null) fadeTail else 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding(),
            content = content
        )
    }
}
