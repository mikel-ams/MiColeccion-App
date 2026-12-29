package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

private const val NAV_ICON_ANIM_DELAY_MS = 140L

/**
 * Custom animated navigation icon for **Catálogo** inspired by Google Play Apps:
 * a unified 2x2 two-tone rounded-square grid where blocks stay together firmly (no separation)
 * while the top-right accent tile pivots smoothly into a rounded diamond on selection.
 */
@Composable
fun AnimatedCatalogNavIcon(
    selected: Boolean,
    tint: Color,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
    secondaryTint: Color = tint.copy(alpha = if (selected) 0.56f else 0.52f)
) {
    val anim = remember { Animatable(if (selected) 1f else 0f) }

    LaunchedEffect(selected, reduceMotion) {
        if (selected) {
            if (reduceMotion) {
                anim.snapTo(1f)
            } else {
                anim.snapTo(0f)
                delay(NAV_ICON_ANIM_DELAY_MS)
                anim.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = 0.54f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
        } else {
            if (reduceMotion) {
                anim.snapTo(0f)
            } else {
                anim.animateTo(0f, tween(durationMillis = 150))
            }
        }
    }
    val progress = anim.value

    Canvas(modifier = modifier) {
        val u = size.minDimension / 24f
        val strokePx = (1.8f * u).coerceAtLeast(1.25f)
        val cx = size.width / 2f
        val cy = size.height / 2f

        // Fixed tight gap — blocks never separate when animated
        val tileSize = 7.45f * u
        val corner = CornerRadius(2.1f * u, 2.1f * u)
        val gap = 1.25f * u

        val topLeftRect = Offset(cx - gap - tileSize, cy - gap - tileSize)
        val bottomLeftRect = Offset(cx - gap - tileSize, cy + gap)
        val bottomRightRect = Offset(cx + gap, cy + gap)
        val trTopLeft = Offset(cx + gap, cy - gap - tileSize)

        val tileSpecs = listOf(
            topLeftRect to tint,
            bottomLeftRect to secondaryTint,
            bottomRightRect to tint
        )

        tileSpecs.forEach { (topLeft, tileColor) ->
            if (selected) {
                drawRoundRect(
                    color = tileColor,
                    topLeft = topLeft,
                    size = Size(tileSize, tileSize),
                    cornerRadius = corner
                )
            } else {
                drawRoundRect(
                    color = tileColor,
                    topLeft = topLeft,
                    size = Size(tileSize, tileSize),
                    cornerRadius = corner,
                    style = Stroke(width = strokePx)
                )
            }
        }

        // Top-right module pivots in place (two-tone secondary accent)
        val trCenter = Offset(trTopLeft.x + tileSize / 2f, trTopLeft.y + tileSize / 2f)
        val angleDeg = 45f * progress
        val scale = 0.96f - 0.08f * progress + 0.08f * sin(progress.coerceIn(0f, 1f) * PI).toFloat()

        withTransform({
            rotate(degrees = angleDeg, pivot = trCenter)
            scale(scaleX = scale, scaleY = scale, pivot = trCenter)
        }) {
            if (selected) {
                drawRoundRect(
                    color = secondaryTint,
                    topLeft = trTopLeft,
                    size = Size(tileSize, tileSize),
                    cornerRadius = CornerRadius(1.8f * u, 1.8f * u)
                )
            } else {
                drawRoundRect(
                    color = secondaryTint,
                    topLeft = trTopLeft,
                    size = Size(tileSize, tileSize),
                    cornerRadius = corner,
                    style = Stroke(width = strokePx)
                )
            }
        }
    }
}

/**
 * Custom animated navigation icon for **Zips**:
 * a crisp parcel/package box (📦) whose top flaps swing open with a playful bounce and seal
 * shut with a high-contrast packing tape seam carved via `BlendMode.Clear`.
 */
@Composable
fun AnimatedZipsNavIcon(
    selected: Boolean,
    tint: Color,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
    secondaryTint: Color = tint.copy(alpha = if (selected) 0.56f else 0.52f)
) {
    val sequence = remember { Animatable(if (selected) 1f else 0f) }

    LaunchedEffect(selected, reduceMotion) {
        if (selected) {
            if (reduceMotion) {
                sequence.snapTo(1f)
            } else {
                sequence.snapTo(0f)
                delay(NAV_ICON_ANIM_DELAY_MS)
                sequence.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing)
                )
            }
        } else {
            sequence.snapTo(0f)
        }
    }

    Canvas(
        modifier = modifier.graphicsLayer {
            compositingStrategy = CompositingStrategy.Offscreen
        }
    ) {
        val u = size.minDimension / 24f
        val strokePx = (1.75f * u).coerceAtLeast(1.2f)
        val t = if (selected) sequence.value else 1f

        // Flaps open wide early (0 -> 0.45), then fold shut smoothly (0.45 -> 1.0)
        val flapOpen = if (selected) sin(t.coerceIn(0f, 1f) * PI).toFloat() else 0f
        val bobY = if (selected) -1.4f * u * flapOpen else 0f
        val boxScale = if (selected) 1f + 0.06f * sin(t.coerceIn(0f, 1f) * PI).toFloat() else 1f

        val cx = 12f * u
        val cy = 12.6f * u + bobY

        withTransform({
            scale(scaleX = boxScale, scaleY = boxScale, pivot = Offset(cx, cy))
        }) {
            val left = 4.2f * u
            val right = 19.8f * u
            val topY = 8.4f * u + bobY
            val bottomY = 20.0f * u + bobY
            val lidTopY = 4.6f * u + bobY

            // Main cube front face
            val boxRectPath = Path().apply {
                moveTo(left + 1.4f * u, topY)
                lineTo(right - 1.4f * u, topY)
                lineTo(right, topY + 1.1f * u)
                lineTo(right, bottomY - 1.6f * u)
                quadraticTo(right, bottomY, right - 1.6f * u, bottomY)
                lineTo(left + 1.6f * u, bottomY)
                quadraticTo(left, bottomY, left, bottomY - 1.6f * u)
                lineTo(left, topY + 1.1f * u)
                close()
            }

            // Left & right top flaps hinge at top edge corners
            val leftFlap = Path().apply {
                moveTo(left, topY + 0.3f * u)
                lineTo(
                    left - 2.3f * u * flapOpen + 1.1f * u * (1f - flapOpen),
                    lidTopY - 1.4f * u * flapOpen
                )
                lineTo(
                    cx - 0.35f * u - 1.5f * u * flapOpen,
                    lidTopY - 1.4f * u * flapOpen
                )
                lineTo(cx - 0.25f * u, topY + 0.3f * u)
                close()
            }

            val rightFlap = Path().apply {
                moveTo(right, topY + 0.3f * u)
                lineTo(
                    right + 2.3f * u * flapOpen - 1.1f * u * (1f - flapOpen),
                    lidTopY - 1.4f * u * flapOpen
                )
                lineTo(
                    cx + 0.35f * u + 1.5f * u * flapOpen,
                    lidTopY - 1.4f * u * flapOpen
                )
                lineTo(cx + 0.25f * u, topY + 0.3f * u)
                close()
            }

            if (selected) {
                // Soft peeking parcel contents glow when flaps are open
                if (flapOpen > 0.12f) {
                    drawRoundRect(
                        color = secondaryTint.copy(alpha = 0.72f * flapOpen),
                        topLeft = Offset(cx - 3.6f * u, topY - 3.6f * u * flapOpen),
                        size = Size(7.2f * u, 4.2f * u),
                        cornerRadius = CornerRadius(1.0f * u, 1.0f * u)
                    )
                }
                // Flaps (two-tone secondary color) + solid front box
                drawPath(path = leftFlap, color = secondaryTint)
                drawPath(path = rightFlap, color = secondaryTint)
                drawPath(path = boxRectPath, color = tint)

                // Crisp horizontal rim seam carved out between flaps and box body
                drawLine(
                    color = Color.Black,
                    start = Offset(left + 0.2f * u, topY + 0.45f * u),
                    end = Offset(right - 0.2f * u, topY + 0.45f * u),
                    strokeWidth = (1.15f * u).coerceAtLeast(1f),
                    blendMode = BlendMode.Clear
                )
                // Packing tape strip down center front
                drawRoundRect(
                    color = Color.Black,
                    topLeft = Offset(cx - 1.55f * u, topY + 0.55f * u),
                    size = Size(3.1f * u, 4.4f * u),
                    cornerRadius = CornerRadius(0.6f * u, 0.6f * u),
                    blendMode = BlendMode.Clear
                )
                // Tiny barcode/label dash in bottom-left
                drawLine(
                    color = Color.Black,
                    start = Offset(left + 2.4f * u, bottomY - 3.0f * u),
                    end = Offset(left + 5.8f * u, bottomY - 3.0f * u),
                    strokeWidth = (1.1f * u).coerceAtLeast(0.95f),
                    cap = StrokeCap.Round,
                    blendMode = BlendMode.Clear
                )
            } else {
                drawPath(
                    path = leftFlap,
                    color = secondaryTint,
                    style = Stroke(width = strokePx, join = StrokeJoin.Round, cap = StrokeCap.Round)
                )
                drawPath(
                    path = rightFlap,
                    color = secondaryTint,
                    style = Stroke(width = strokePx, join = StrokeJoin.Round, cap = StrokeCap.Round)
                )
                drawPath(
                    path = boxRectPath,
                    color = tint,
                    style = Stroke(width = strokePx, join = StrokeJoin.Round, cap = StrokeCap.Round)
                )
                drawRoundRect(
                    color = secondaryTint,
                    topLeft = Offset(cx - 1.35f * u, topY),
                    size = Size(2.7f * u, 4.1f * u),
                    cornerRadius = CornerRadius(0.45f * u, 0.45f * u),
                    style = Stroke(width = (1.25f * u).coerceAtLeast(1f))
                )
            }
        }
    }
}

/**
 * Custom animated navigation icon for **Clientes**:
 * appears as a single centered avatar and splits smoothly into two side-by-side avatars.
 */
@Composable
fun AnimatedClientsNavIcon(
    selected: Boolean,
    tint: Color,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
    secondaryTint: Color = tint.copy(alpha = if (selected) 0.56f else 0.52f)
) {
    val anim = remember { Animatable(if (selected) 1f else 0f) }

    LaunchedEffect(selected, reduceMotion) {
        if (selected) {
            if (reduceMotion) {
                anim.snapTo(1f)
            } else {
                anim.snapTo(0f)
                delay(NAV_ICON_ANIM_DELAY_MS)
                anim.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = 0.54f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
        } else {
            if (reduceMotion) {
                anim.snapTo(0f)
            } else {
                anim.animateTo(0f, tween(durationMillis = 150))
            }
        }
    }
    val split = anim.value

    Canvas(modifier = modifier) {
        val u = size.minDimension / 24f
        val strokePx = (1.85f * u).coerceAtLeast(1.2f)
        val centerX = size.width / 2f

        val primaryX = centerX - 3.3f * u * split
        val primaryScale = 1f - 0.08f * split

        if (split > 0.04f) {
            val secondaryX = centerX + 4.3f * u * split
            val secondaryScale = 0.56f + 0.24f * split
            drawAvatar(
                cx = secondaryX,
                cy = 12.6f * u,
                scale = secondaryScale * u,
                color = secondaryTint.copy(alpha = (secondaryTint.alpha * split).coerceIn(0f, 1f)),
                filled = selected,
                strokeWidth = strokePx
            )
        } else if (!selected) {
            // Subtle secondary accent silhouette peek for two-tone cohesion when unselected
            drawAvatar(
                cx = centerX + 4.1f * u,
                cy = 12.9f * u,
                scale = 0.62f * u,
                color = secondaryTint.copy(alpha = 0.72f),
                filled = false,
                strokeWidth = strokePx * 0.9f
            )
        }

        drawAvatar(
            cx = primaryX,
            cy = 12.4f * u,
            scale = primaryScale * u,
            color = tint,
            filled = selected,
            strokeWidth = strokePx
        )
    }
}

private fun DrawScope.drawAvatar(
    cx: Float,
    cy: Float,
    scale: Float,
    color: Color,
    filled: Boolean,
    strokeWidth: Float
) {
    val headRadius = 3.55f * scale
    val headCy = cy - 4.1f * scale
    val shoulderTop = cy + 0.6f * scale
    val shoulderBottom = cy + 6.9f * scale
    val shoulderHalfW = 5.9f * scale

    val bodyPath = Path().apply {
        moveTo(cx - shoulderHalfW, shoulderBottom)
        cubicTo(
            cx - shoulderHalfW, shoulderTop + 0.6f * scale,
            cx - shoulderHalfW * 0.58f, shoulderTop,
            cx, shoulderTop
        )
        cubicTo(
            cx + shoulderHalfW * 0.58f, shoulderTop,
            cx + shoulderHalfW, shoulderTop + 0.6f * scale,
            cx + shoulderHalfW, shoulderBottom
        )
        close()
    }

    if (filled) {
        drawCircle(color = color, radius = headRadius, center = Offset(cx, headCy))
        drawPath(path = bodyPath, color = color)
    } else {
        drawCircle(
            color = color,
            radius = headRadius,
            center = Offset(cx, headCy),
            style = Stroke(width = strokePx(strokeWidth))
        )
        drawPath(
            path = bodyPath,
            color = color,
            style = Stroke(width = strokePx(strokeWidth), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

private fun strokePx(value: Float): Float = value.coerceAtLeast(1f)

/**
 * Custom animated navigation icon for **Ajustes** (breaks the spinning-gear cliché):
 * three balanced horizontal equalizer bars whose knobs glide in alternating directions
 * (top -> right, middle -> left, bottom -> right) with an elastic micro-pulse.
 */
@Composable
fun AnimatedSettingsNavIcon(
    selected: Boolean,
    tint: Color,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
    secondaryTint: Color = tint.copy(alpha = if (selected) 0.56f else 0.52f)
) {
    val anim = remember { Animatable(if (selected) 1f else 0f) }

    LaunchedEffect(selected, reduceMotion) {
        if (selected) {
            if (reduceMotion) {
                anim.snapTo(1f)
            } else {
                anim.snapTo(0f)
                delay(NAV_ICON_ANIM_DELAY_MS)
                anim.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = 0.52f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
        } else {
            if (reduceMotion) {
                anim.snapTo(0f)
            } else {
                anim.animateTo(0f, tween(durationMillis = 150))
            }
        }
    }
    val glide = anim.value

    Canvas(modifier = modifier) {
        val u = size.minDimension / 24f
        val strokePx = (1.75f * u).coerceAtLeast(1.2f)
        val trackLeft = 3.2f * u
        val trackRight = 20.8f * u
        val span = trackRight - trackLeft
        val pulse = 1f + 0.16f * sin(glide.coerceIn(0f, 1f) * PI).toFloat()
        val knobR = 2.15f * u * pulse

        // (yPosition, startFraction, endFraction)
        val bars = listOf(
            Triple(6.0f * u, 0.25f, 0.72f),
            Triple(12.0f * u, 0.76f, 0.28f),
            Triple(18.0f * u, 0.34f, 0.78f)
        )

        bars.forEach { (y, startFrac, endFrac) ->
            val currentFrac = startFrac + (endFrac - startFrac) * glide
            val knobX = trackLeft + span * currentFrac
            val gap = knobR + 0.85f * u

            if (knobX - gap > trackLeft) {
                drawLine(
                    color = tint,
                    start = Offset(trackLeft, y),
                    end = Offset(knobX - gap, y),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
            }
            if (trackRight > knobX + gap) {
                drawLine(
                    color = secondaryTint,
                    start = Offset(knobX + gap, y),
                    end = Offset(trackRight, y),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
            }

            if (selected) {
                drawCircle(color = secondaryTint, radius = knobR, center = Offset(knobX, y))
            } else {
                drawCircle(
                    color = secondaryTint,
                    radius = knobR,
                    center = Offset(knobX, y),
                    style = Stroke(width = strokePx)
                )
            }
        }
    }
}
