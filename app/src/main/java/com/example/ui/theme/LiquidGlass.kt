package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Clean solid backdrop preserving the exact cream (#FFF8F0) light and deep black (#121212) dark
 * background tones so cards remain crisp and high-contrast.
 */
@Composable
fun AmbientAtmosphereBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Box(modifier = modifier.background(colorScheme.background)) {
        content()
    }
}

/**
 * Draws a crisp 2.5D crystal specular highlight clipped to the EXACT contour of [shape]
 * (CircleShape, RoundedCornerShape, asymmetric shapes, or generic outlines).
 * Controlled separately from surface opacity and backdrop blur.
 */
@Composable
fun Modifier.glassTopHighlight(
    shape: Shape = MaterialTheme.shapes.large,
    strokeWidth: Dp = 1.15.dp,
    intensity: Float = 1f,
    drawInnerSheen: Boolean = true
): Modifier {
    val glass = LocalGlassSettings.current
    if (!glass.lighting) return this

    val rimTopColor = Color.White.copy(
        alpha = ((if (glass.isDark) 0.36f else 0.78f) * intensity).coerceIn(0f, 1f)
    )
    val rimMidColor = Color.White.copy(
        alpha = ((if (glass.isDark) 0.10f else 0.26f) * intensity).coerceIn(0f, 1f)
    )
    val rimBottomColor = Color.Black.copy(
        alpha = ((if (glass.isDark) 0.24f else 0.08f) * intensity).coerceIn(0f, 1f)
    )
    val sheenTopColor = Color.White.copy(
        alpha = ((if (glass.isDark) 0.052f else 0.136f) * intensity).coerceIn(0f, 1f)
    )

    return this.drawWithContent {
        drawContent()
        val outline = shape.createOutline(size, layoutDirection, this)
        val strokePx = strokeWidth.toPx()

        val exactPath = Path().apply {
            when (outline) {
                is Outline.Rounded -> addRoundRect(outline.roundRect)
                is Outline.Generic -> addPath(outline.path)
                is Outline.Rectangle -> addRect(outline.rect)
            }
        }

        clipPath(exactPath) {
            if (drawInnerSheen) {
                val sheenHeight = (size.height * 0.44f).coerceAtMost(30.dp.toPx())
                if (sheenHeight > 1f) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(sheenTopColor, Color.Transparent),
                            startY = 0f,
                            endY = sheenHeight
                        ),
                        topLeft = Offset.Zero,
                        size = Size(size.width, sheenHeight)
                    )
                }
            }

            // Double stroke width because clipPath keeps the inner half cleanly hugging the exact shape edge
            drawOutline(
                outline = outline,
                brush = Brush.verticalGradient(
                    0.0f to rimTopColor,
                    0.30f to rimMidColor,
                    0.66f to Color.Transparent,
                    1.0f to rimBottomColor
                ),
                style = Stroke(width = strokePx * 1.8f)
            )
        }
    }
}

/**
 * Clean solid card surface matching the exact palette (#FFFFFF in light mode, #2B2B2B in dark mode)
 * with crisp rounded corners and a subtle border. Frosted blur is reserved strictly for floating edges.
 */
@Composable
fun Modifier.liquidGlass(
    shape: Shape = MaterialTheme.shapes.large,
    borderWidth: Dp = 1.dp,
    strong: Boolean = false
): Modifier {
    val glass = LocalGlassSettings.current
    val colorScheme = MaterialTheme.colorScheme
    val cardColor = when {
        strong && glass.isDark -> colorScheme.surfaceContainerHighest
        else -> colorScheme.surface
    }
    val strokeColor = if (strong) colorScheme.outline.copy(alpha = 0.45f) else colorScheme.outlineVariant

    return this
        .clip(shape)
        .background(color = cardColor, shape = shape)
        .border(border = BorderStroke(borderWidth, strokeColor), shape = shape)
}
