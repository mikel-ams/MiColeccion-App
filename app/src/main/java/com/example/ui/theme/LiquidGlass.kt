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
    drawInnerSheen: Boolean = true,
    reflectionStartColor: Color? = null,
    reflectionEndColor: Color? = null
): Modifier {
    val glass = LocalGlassSettings.current
    val colorScheme = MaterialTheme.colorScheme
    val effectiveIntensity = (intensity * glass.effectiveRimIntensity).coerceIn(0f, 1.25f)
    if (!glass.useRimHighlight || effectiveIntensity <= 0.01f) return this

    val startTint = reflectionStartColor ?: colorScheme.primary
    val endTint = reflectionEndColor ?: colorScheme.tertiary
    val midTint = colorScheme.secondary

    val rimTopColor = Color.White.copy(
        alpha = ((if (glass.isDark) 0.44f else 0.86f) * effectiveIntensity).coerceIn(0f, 1f)
    )
    val rimMidColor = Color.White.copy(
        alpha = ((if (glass.isDark) 0.14f else 0.34f) * effectiveIntensity).coerceIn(0f, 1f)
    )
    val rimBottomColor = Color.Black.copy(
        alpha = ((if (glass.isDark) 0.24f else 0.08f) * effectiveIntensity).coerceIn(0f, 1f)
    )
    val sheenTopColor = Color.White.copy(
        alpha = ((if (glass.isDark) 0.09f else 0.18f) * effectiveIntensity).coerceIn(0f, 1f)
    )
    val chromaticSheenStart = startTint.copy(
        alpha = ((if (glass.isDark) 0.11f else 0.10f) * effectiveIntensity).coerceIn(0f, 0.32f)
    )
    val chromaticSheenEnd = endTint.copy(
        alpha = ((if (glass.isDark) 0.10f else 0.09f) * effectiveIntensity).coerceIn(0f, 0.30f)
    )
    val chromaticRimStart = startTint.copy(
        alpha = ((if (glass.isDark) 0.36f else 0.26f) * effectiveIntensity).coerceIn(0f, 0.60f)
    )
    val chromaticRimMid = midTint.copy(
        alpha = ((if (glass.isDark) 0.18f else 0.14f) * effectiveIntensity).coerceIn(0f, 0.42f)
    )
    val chromaticRimEnd = endTint.copy(
        alpha = ((if (glass.isDark) 0.34f else 0.24f) * effectiveIntensity).coerceIn(0f, 0.56f)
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
                val sheenHeight = (size.height * 0.48f).coerceAtMost(34.dp.toPx())
                if (sheenHeight > 1f) {
                    // Subtle lateral bounce reflecting nearby element tones onto the glass surface.
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0.00f to chromaticSheenStart,
                                0.45f to Color.Transparent,
                                1.00f to chromaticSheenEnd
                            ),
                            startX = 0f,
                            endX = size.width
                        ),
                        topLeft = Offset.Zero,
                        size = Size(size.width, size.height)
                    )
                    // Primary crisp upper specular dome.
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

            // Secondary chromatic caustic rim slightly wider inside the contour.
            drawOutline(
                outline = outline,
                brush = Brush.horizontalGradient(
                    colorStops = arrayOf(
                        0.00f to chromaticRimStart,
                        0.50f to chromaticRimMid,
                        1.00f to chromaticRimEnd
                    ),
                    startX = 0f,
                    endX = size.width
                ),
                style = Stroke(width = strokePx * 2.2f)
            )

            // Double stroke width because clipPath keeps the inner half cleanly hugging the exact shape edge.
            drawOutline(
                outline = outline,
                brush = Brush.verticalGradient(
                    0.0f to rimTopColor,
                    0.28f to rimMidColor,
                    0.66f to Color.Transparent,
                    1.0f to rimBottomColor
                ),
                style = Stroke(width = strokePx * 1.85f)
            )
        }
    }
}

/**
 * Clean card surface adapting subtly to the active GlassProfile (Flat / Frosted / Liquid)
 * while maintaining crisp high-contrast readability across light and dark modes.
 */
@Composable
fun Modifier.liquidGlass(
    shape: Shape = MaterialTheme.shapes.large,
    borderWidth: Dp = 1.dp,
    strong: Boolean = false
): Modifier {
    val glass = LocalGlassSettings.current
    val colorScheme = MaterialTheme.colorScheme
    val profile = glass.effectiveProfile
    val cardColor = when {
        profile == GlassProfile.FLAT ->
            if (strong && glass.isDark) colorScheme.surfaceContainerHighest else colorScheme.surface
        profile == GlassProfile.LIQUID ->
            (if (strong && glass.isDark) colorScheme.surfaceContainerHighest else colorScheme.surfaceContainerLow)
                .copy(alpha = if (glass.isDark) 0.90f else 0.94f)
        strong && glass.isDark -> colorScheme.surfaceContainerHighest
        else -> colorScheme.surface
    }
    val strokeColor = when {
        profile == GlassProfile.LIQUID ->
            colorScheme.outline.copy(alpha = if (strong) 0.52f else 0.34f)
        strong -> colorScheme.outline.copy(alpha = 0.45f)
        else -> colorScheme.outlineVariant
    }

    return this
        .clip(shape)
        .background(color = cardColor, shape = shape)
        .border(border = BorderStroke(borderWidth, strokeColor), shape = shape)
        .then(
            if (profile == GlassProfile.LIQUID && glass.useRimHighlight) {
                Modifier.glassTopHighlight(shape = shape, strokeWidth = 1.dp, intensity = 0.72f, drawInnerSheen = true)
            } else {
                Modifier
            }
        )
}
