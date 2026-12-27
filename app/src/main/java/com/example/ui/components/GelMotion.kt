package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GlowAmber
import com.example.ui.theme.GlowCream
import com.example.ui.theme.GlowTerracotta
import com.example.ui.theme.LocalGlassSettings
import com.example.ui.theme.liquidGlass
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object GelMotion {
    fun <T> snappy() = spring<T>(
        dampingRatio = 0.72f,
        stiffness = Spring.StiffnessMediumLow
    )

    fun <T> bouncy() = spring<T>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    fun <T> smooth() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
}

/**
 * Elastic sliding segmented selector (Compose equivalent of segmented-slider.js).
 */
@Composable
fun <T> SegmentedSlider(
    options: List<T>,
    selected: T,
    labelProvider: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "segment"
) {
    val haptics = LocalHapticFeedback.current
    val selectedIndex = options.indexOf(selected).coerceAtLeast(0)
    val glass = LocalGlassSettings.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .liquidGlass(shape = CircleShape, borderWidth = 1.dp)
            .padding(4.dp)
    ) {
        val count = options.size.coerceAtLeast(1)
        val segmentWidth = maxWidth / count
        val indicatorOffset by animateDpAsState(
            targetValue = segmentWidth * selectedIndex,
            animationSpec = if (glass.reduceMotion) tween(0) else GelMotion.bouncy(),
            label = "segmented_offset"
        )

        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(segmentWidth)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.secondary
                        )
                    )
                )
        )

        Row(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
            options.forEachIndexed { index, option ->
                val isSelected = index == selectedIndex
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(180),
                    label = "segment_text_color"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .testTag("${testTagPrefix}_$index")
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            if (!isSelected) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(option)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = labelProvider(option),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                }
            }
        }
    }
}

/**
 * Animated custom dropdown with rotating chevron (Compose equivalent of custom-select.js).
 */
@Composable
fun <T> CustomSelectDropdown(
    label: String,
    options: List<T>,
    selected: T?,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Seleccionar…",
    testTag: String = "custom_select"
) {
    var expanded by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = GelMotion.snappy(),
        label = "chevron_rotation"
    )

    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .liquidGlass(shape = RoundedCornerShape(18.dp), borderWidth = 1.dp)
                .testTag(testTag)
                .clickable {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    expanded = true
                }
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (selected != null) "$label: ${optionLabel(selected)}" else placeholder,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = if (selected != null) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = if (expanded) "Contraer selector" else "Expandir selector",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.rotate(chevronRotation)
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)
        ) {
            options.forEach { option ->
                val isCurrent = option == selected
                DropdownMenuItem(
                    text = {
                        Text(
                            text = optionLabel(option),
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                            color = if (isCurrent) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface
                        )
                    },
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        expanded = false
                        onSelect(option)
                    }
                )
            }
        }
    }
}

/**
 * Container with a seamless rotating luminous gradient border trail for the
 * Daily Suggestions hero card. Draws a full-diagonal rotating circle behind an
 * inset inner surface so corners are never clipped on rectangular cards.
 * Respects system reduced motion.
 */
@Composable
fun DailyGlowCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    borderWidth: Dp = 2.5.dp,
    content: @Composable () -> Unit
) {
    val glass = LocalGlassSettings.current
    val angle = if (glass.reduceMotion) {
        35f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "daily_glow_transition")
        val animatedAngle by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 6500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "daily_glow_angle"
        )
        animatedAngle
    }

    val outerShape = RoundedCornerShape(cornerRadius)
    val innerRadius = (cornerRadius - borderWidth).coerceAtLeast(8.dp)
    val innerShape = RoundedCornerShape(innerRadius)
    val baseSurface = MaterialTheme.colorScheme.surfaceContainerLow
    val subtleRing = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)

    Box(
        modifier = modifier
            .clip(outerShape)
            .background(subtleRing)
    ) {
        // Rotating full-diagonal sweep gradient masked strictly to the outer rounded rect
        Canvas(modifier = Modifier.matchParentSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val diagonalRadius = kotlin.math.hypot(size.width.toDouble(), size.height.toDouble()).toFloat() * 0.55f

            rotate(degrees = angle, pivot = center) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        0.00f to Color.Transparent,
                        0.45f to GlowTerracotta.copy(alpha = 0.16f),
                        0.68f to GlowTerracotta.copy(alpha = 0.55f),
                        0.82f to GlowAmber.copy(alpha = 0.92f),
                        0.91f to GlowCream,
                        0.97f to GlowAmber.copy(alpha = 0.45f),
                        1.00f to Color.Transparent,
                        center = center
                    ),
                    radius = diagonalRadius,
                    center = center
                )
            }
        }

        // Solid inner card surface inset by borderWidth so only the crisp glowing perimeter shows
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(borderWidth)
                .clip(innerShape)
                .background(baseSurface)
        ) {
            content()
        }
    }
}

/**
 * Expressive wavy linear progress indicator using Canvas.
 */
@Composable
fun ExpressiveWavyProgress(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 10.dp
) {
    val glass = LocalGlassSettings.current
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "wavy_progress"
    )
    val phase = if (glass.reduceMotion) 0f else {
        val transition = rememberInfiniteTransition(label = "wave_phase")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2 * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing)),
            label = "wave_offset"
        )
        value
    }

    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val activeStart = MaterialTheme.colorScheme.primary
    val activeEnd = MaterialTheme.colorScheme.secondary

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val midY = size.height / 2f
        val strokeW = 4.dp.toPx()
        val endX = size.width * animatedProgress

        drawLine(
            color = trackColor,
            start = Offset(0f, midY),
            end = Offset(size.width, midY),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )

        if (endX > 4f) {
            val path = androidx.compose.ui.graphics.Path()
            val amplitude = (size.height * 0.28f)
            val wavelength = 28.dp.toPx()
            var x = 0f
            while (x <= endX) {
                val y = midY + sin((x / wavelength) * 2 * PI + phase).toFloat() * amplitude
                if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
                x += 4f
            }
            drawPath(
                path = path,
                brush = Brush.horizontalGradient(listOf(activeStart, activeEnd)),
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )
        }
    }
}
