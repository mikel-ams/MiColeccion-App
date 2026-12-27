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
 * Atmospheric ambient backdrop that uses hardware blur on Android 12+ (API 31+)
 * and automatically simplifies to subtle solid warmth when reduceTransparency is enabled.
 */
@Composable
fun AmbientAtmosphereBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalGlassSettings.current
    val colorScheme = MaterialTheme.colorScheme

    Box(modifier = modifier.background(colorScheme.background)) {
        if (glass.useGlassEffect) {
            val topGlow = colorScheme.primary.copy(alpha = if (glass.isDark) 0.17f else 0.12f)
            val accentGlow = colorScheme.secondary.copy(alpha = if (glass.isDark) 0.12f else 0.08f)
            val lowerGlow = colorScheme.primary.copy(alpha = if (glass.isDark) 0.09f else 0.06f)
            val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Modifier.blur(radius = 84.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
            } else {
                Modifier
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .then(blurModifier)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(topGlow, Color.Transparent),
                            center = Offset(180f, 120f),
                            radius = 900f
                        )
                    )
                    .background(
                        Brush.radialGradient(
                            colors = listOf(accentGlow, Color.Transparent),
                            center = Offset(920f, 680f),
                            radius = 820f
                        )
                    )
                    .background(
                        Brush.radialGradient(
                            colors = listOf(lowerGlow, Color.Transparent),
                            center = Offset(520f, 1850f),
                            radius = 900f
                        )
                    )
            )
        }
        content()
    }
}

/**
 * Draws a crisp 2.5D crystal specular highlight clipped to the EXACT contour of [shape]
 * (CircleShape, RoundedCornerShape, asymmetric shapes, or generic outlines).
 * Respects accessibility "Reducir transparencia".
 */
@Composable
fun Modifier.glassTopHighlight(
    shape: Shape = MaterialTheme.shapes.large,
    strokeWidth: Dp = 1.15.dp,
    intensity: Float = 1f,
    drawInnerSheen: Boolean = true
): Modifier {
    val glass = LocalGlassSettings.current
    if (!glass.useGlassEffect) return this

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
 * Translucent LiquidGlass surface with exact-shape 2.5D specular top-edge highlight.
 * Automatically falls back to a solid high-contrast surface when the user enables "Reducir transparencia".
 */
@Composable
fun Modifier.liquidGlass(
    shape: Shape = MaterialTheme.shapes.large,
    borderWidth: Dp = 1.dp,
    strong: Boolean = false
): Modifier {
    val glass = LocalGlassSettings.current
    val colorScheme = MaterialTheme.colorScheme

    if (!glass.useGlassEffect) {
        return this
            .clip(shape)
            .background(
                color = if (strong) colorScheme.surfaceContainerHigh else colorScheme.surfaceContainer,
                shape = shape
            )
            .border(
                border = BorderStroke(borderWidth, colorScheme.outlineVariant),
                shape = shape
            )
    }

    val fillBrush = if (glass.isDark) {
        val alphaTop = if (strong) 0.88f else 0.78f
        val alphaBottom = if (strong) 0.76f else 0.66f
        Brush.verticalGradient(
            listOf(
                colorScheme.surfaceContainerHigh.copy(alpha = alphaTop),
                colorScheme.surfaceContainer.copy(alpha = alphaBottom)
            )
        )
    } else {
        val alphaTop = if (strong) 0.96f else 0.90f
        val alphaBottom = if (strong) 0.88f else 0.80f
        Brush.verticalGradient(
            listOf(
                colorScheme.surfaceContainerLowest.copy(alpha = alphaTop),
                colorScheme.surfaceContainerLow.copy(alpha = alphaBottom)
            )
        )
    }

    val strokeBrush = if (glass.isDark) {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = if (strong) 0.22f else 0.16f),
                colorScheme.primary.copy(alpha = 0.16f),
                Color.White.copy(alpha = 0.04f)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.78f),
                colorScheme.outlineVariant.copy(alpha = 0.48f),
                colorScheme.primary.copy(alpha = 0.16f)
            )
        )
    }

    return this
        .clip(shape)
        .background(brush = fillBrush, shape = shape)
        .border(width = borderWidth, brush = strokeBrush, shape = shape)
        .glassTopHighlight(
            shape = shape,
            strokeWidth = if (strong) 1.25.dp else 1.dp,
            intensity = if (strong) 1.0f else 0.85f,
            drawInnerSheen = true
        )
}
