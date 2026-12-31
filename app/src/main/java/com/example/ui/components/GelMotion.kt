package com.example.ui.components

import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import android.graphics.BlurMaskFilter
import android.graphics.LinearGradient
import android.graphics.Shader
import android.os.Build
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
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalDailyGlowColor
import com.example.ui.theme.LocalGlassSettings
import com.example.ui.theme.liquidGlass
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object GelMotion {
    private val safeSpeed: Float get() = VisualPrefs.speed.coerceIn(0.75f, 1.5f)

    fun <T> snappy() = spring<T>(
        dampingRatio = 0.74f,
        stiffness = 420f * safeSpeed * safeSpeed
    )

    fun <T> bouncy() = spring<T>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = 360f * safeSpeed * safeSpeed
    )

    fun <T> smooth() = spring<T>(
        dampingRatio = 0.88f,
        stiffness = 340f * safeSpeed * safeSpeed
    )
}

/**
 * Elastic sliding segmented selector (Compose equivalent of segmented-slider.js).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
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
    if (options.isEmpty()) return
    Row(
        modifier = modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEachIndexed { index, option ->
            val checked = option == selected
            val shapes = when {
                options.size == 1 || index == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                index == options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
            }
            ToggleButton(
                checked = checked,
                onCheckedChange = {
                    if (!checked) {
                        if (VisualPrefs.tactile) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(option)
                    }
                },
                shapes = shapes,
                contentPadding = PaddingValues(horizontal = 5.dp, vertical = 8.dp),
                colors = ToggleButtonDefaults.colors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    checkedContainerColor = MaterialTheme.colorScheme.primary,
                    checkedContentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.weight(choiceWeight(checked)).heightIn(min = 48.dp)
                    .semantics { role = Role.RadioButton }
                    .testTag("${testTagPrefix}_$index")
            ) {
                Text(
                    text = labelProvider(option),
                    style = MaterialTheme.typography.labelLarge,
                    textAlign = TextAlign.Center,
                    maxLines = 3
                )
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
        animationSpec = if (LocalGlassSettings.current.reduceMotion) tween(0) else GelMotion.snappy(),
        label = "chevron_rotation"
    )

    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .liquidGlass(shape = RoundedCornerShape(18.dp), borderWidth = 1.dp)
                .testTag(testTag)
                .clickable {
                    if (VisualPrefs.tactile) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    expanded = true
                }
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (selected != null) "$label: ${optionLabel(selected)}" else "$label: $placeholder",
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
                        if (VisualPrefs.tactile) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        expanded = false
                        onSelect(option)
                    }
                )
            }
        }
    }
}

/**
 * Container surrounded by a single, continuous Gaussian-blurred aura derived dynamically from the
 * active theme's accent palette (`primary`, `secondary`, `primaryContainer`).
 * Subtle and hugged tightly to the card border with zero stepped rings or bands.
 * Uses hardware [Modifier.blur] on Android 12+ and [BlurMaskFilter] on API 24-30.
 */
@Composable
fun DailyGlowCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    borderWidth: Dp = 1.25.dp,
    content: @Composable () -> Unit
) {
    val glass = LocalGlassSettings.current
    val effectiveProfile = glass.effectiveProfile
    val auraEnabled = effectiveProfile.auraEnabled && glass.lighting
    val fullAura = effectiveProfile.fullAura && glass.lighting
    val phase = if (glass.reduceMotion || !auraEnabled) {
        0.35f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "daily_aura_transition")
        val animatedPhase by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = VisualPrefs.ms(if (fullAura) 7600 else 9600), easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "daily_aura_phase"
        )
        animatedPhase
    }

    val outerShape = RoundedCornerShape(cornerRadius)
    val innerRadius = (cornerRadius - borderWidth).coerceAtLeast(8.dp)
    val innerShape = RoundedCornerShape(innerRadius)
    val baseSurface = MaterialTheme.colorScheme.surfaceContainerLow
    val isDark = baseSurface.luminance() < 0.5f

    val accentPrimary = MaterialTheme.colorScheme.primary
    val accentSecondary = MaterialTheme.colorScheme.secondary
    val accentContainer = MaterialTheme.colorScheme.primaryContainer
    val glowVariant = LocalDailyGlowColor.current

    // Harmonious tonal variations anchored strictly to the active app accent
    val toneBright = lerp(accentPrimary, Color.White, if (isDark) 0.30f else 0.18f)
    val tonePeak = lerp(accentPrimary, glowVariant.copy(alpha = 1f), 0.40f)
    val toneWarm = lerp(accentPrimary, accentSecondary, 0.55f)
    val toneDeep = lerp(accentSecondary, accentContainer, if (isDark) 0.32f else 0.16f)

    // Subtle breath tightly hugging the border; toned down for Frosted vs full Liquid
    val breath = 0.85f + 0.15f * sin(phase)
    val profileScale = if (fullAura) 1.0f else 0.62f
    val auraAlpha = ((if (isDark) 0.54f else 0.38f) * breath * profileScale).coerceIn(0f, 0.68f)
    val auraColors = remember(toneBright, tonePeak, toneWarm, toneDeep, auraAlpha) {
        listOf(
            toneBright.copy(alpha = auraAlpha),
            tonePeak.copy(alpha = auraAlpha * 0.94f),
            toneWarm.copy(alpha = auraAlpha * 0.88f),
            toneDeep.copy(alpha = auraAlpha * 0.82f),
            toneBright.copy(alpha = auraAlpha)
        )
    }

    Box(modifier = modifier) {
        if (auraEnabled && glass.blur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // Single real Gaussian-blurred perimeter aura — zero concentric bands
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .blur(radius = if (fullAura) 12.dp else 7.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                    .drawBehind {
                        val w = size.width
                        val h = size.height
                        val crPx = cornerRadius.toPx()
                        val padPx = 1.dp.toPx()
                        val strokePx = 4.5.dp.toPx()
                        val driftX = cos(phase) * (w * 0.22f)
                        val driftY = sin(phase) * (h * 0.20f)
                        val brush = Brush.linearGradient(
                            colors = auraColors,
                            start = Offset(driftX, -driftY * 0.4f),
                            end = Offset(w - driftX, h + driftY * 0.4f)
                        )
                        drawRoundRect(
                            brush = brush,
                            topLeft = Offset(-padPx, -padPx),
                            size = Size(w + padPx * 2f, h + padPx * 2f),
                            cornerRadius = CornerRadius(crPx + padPx, crPx + padPx),
                            style = Stroke(width = strokePx)
                        )
                    }
            )
        } else if (auraEnabled && glass.blur) {
            // Single BlurMaskFilter aura for API 24-30 — continuous Gaussian falloff, zero layers
            val blurPaint = remember {
                android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    style = android.graphics.Paint.Style.STROKE
                }
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawBehind {
                        val w = size.width
                        val h = size.height
                        if (w <= 0f || h <= 0f) return@drawBehind
                        val crPx = cornerRadius.toPx()
                        val padPx = 1.dp.toPx()
                        val driftX = cos(phase) * (w * 0.22f)
                        val driftY = sin(phase) * (h * 0.20f)
                        blurPaint.strokeWidth = 5.dp.toPx()
                        blurPaint.maskFilter = BlurMaskFilter(9.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                        blurPaint.shader = LinearGradient(
                            driftX,
                            -driftY * 0.4f,
                            w - driftX,
                            h + driftY * 0.4f,
                            auraColors.map { it.toArgb() }.toIntArray(),
                            null,
                            Shader.TileMode.CLAMP
                        )
                        drawIntoCanvas { canvas ->
                            canvas.nativeCanvas.drawRoundRect(
                                -padPx,
                                -padPx,
                                w + padPx,
                                h + padPx,
                                crPx + padPx,
                                crPx + padPx,
                                blurPaint
                            )
                        }
                    }
            )
        }

        // Crisp hairline gradient edge (or clean solid outline for FLAT) + sharp inner surface
        val flatBorder = MaterialTheme.colorScheme.outlineVariant
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(outerShape)
                .then(
                    if (!auraEnabled) {
                        Modifier.background(flatBorder)
                    } else {
                        Modifier.background(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    toneBright.copy(alpha = (if (isDark) 0.48f else 0.42f) * breath * profileScale),
                                    tonePeak.copy(alpha = (if (isDark) 0.34f else 0.30f) * profileScale),
                                    toneWarm.copy(alpha = (if (isDark) 0.40f else 0.34f) * profileScale),
                                    toneDeep.copy(alpha = (if (isDark) 0.28f else 0.24f) * profileScale)
                                ),
                                start = Offset(
                                    x = if (glass.reduceMotion) 0f else cos(phase) * 180f,
                                    y = 0f
                                ),
                                end = Offset(
                                    x = 640f,
                                    y = if (glass.reduceMotion) 400f else 400f + sin(phase) * 160f
                                )
                            )
                        )
                    }
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (auraEnabled) borderWidth else 1.dp)
                    .clip(innerShape)
                    .background(baseSurface)
            ) {
                content()
            }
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
            animationSpec = infiniteRepeatable(tween(VisualPrefs.ms(1100), easing = LinearEasing)),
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
