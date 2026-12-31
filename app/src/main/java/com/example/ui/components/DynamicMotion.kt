package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalGlassSettings
import com.example.ui.theme.glassTopHighlight
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.abs

/**
 * Pure math helpers for scroll-driven card dynamics so behavior is deterministic and unit-testable.
 */
object ScrollMorphMath {
    /**
     * Normalized distance from viewport center (`0f` = centered, `1f` = at/beyond viewport edge).
     */
    fun edgeFactor(itemCenterY: Float, viewportHeight: Float): Float {
        if (viewportHeight <= 1f) return 0f
        val half = viewportHeight / 2f
        return (abs(itemCenterY - half) / half).coerceIn(0f, 1.25f)
    }

    /**
     * Signed position from viewport center (`-1f` top edge, `0f` center, `+1f` bottom edge).
     */
    fun signedEdgeFactor(itemCenterY: Float, viewportHeight: Float): Float {
        if (viewportHeight <= 1f) return 0f
        val half = viewportHeight / 2f
        return ((itemCenterY - half) / half).coerceIn(-1.2f, 1.2f)
    }

    /**
     * Subtle card scale based on how close the card is to the top/bottom viewport boundary.
     */
    fun scaleForEdge(edge: Float, intensity: Float = 1f): Float {
        val clamped = edge.coerceIn(0f, 1f)
        val drop = 0.036f * intensity.coerceIn(0f, 1.5f)
        return (1f - clamped * clamped * drop).coerceIn(0.92f, 1f)
    }

    /**
     * Subtle corner radius morphing: cards open up rounder in the reading zone and tighten near edges.
     */
    fun cornerDpForEdge(
        edge: Float,
        centerDp: Float = 28f,
        edgeDp: Float = 16f
    ): Float {
        val t = (edge.coerceIn(0f, 1f) - 0.35f).coerceAtLeast(0f) / 0.65f
        return (centerDp + (edgeDp - centerDp) * t).coerceIn(minOf(centerDp, edgeDp), maxOf(centerDp, edgeDp))
    }

    /**
     * Very gentle vertical tilt (`rotationX`) as cards enter/leave the viewport vertically.
     */
    fun rotationXForSignedEdge(signedEdge: Float, maxDegrees: Float = 3.2f): Float {
        val curved = signedEdge * abs(signedEdge)
        return (-curved * maxDegrees).coerceIn(-maxDegrees, maxDegrees)
    }
}

/**
 * Tracks a smoothed `0f..1f` scroll-active energy factor derived from a [LazyListState].
 * Automatically settles back to `0f` shortly after scrolling stops.
 */
@Composable
fun rememberScrollActiveFactor(listState: LazyListState): State<Float> {
    val reduceMotion = LocalGlassSettings.current.reduceMotion
    var target by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(listState, reduceMotion) {
        if (reduceMotion) {
            target = 0f
            return@LaunchedEffect
        }
        snapshotFlow { listState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { scrolling ->
                if (scrolling) {
                    target = 1f
                } else {
                    delay(110)
                    target = 0f
                }
            }
    }

    return animateFloatAsState(
        targetValue = if (reduceMotion) 0f else target,
        animationSpec = if (reduceMotion) snap() else GelMotion.smooth(),
        label = "scroll_active_energy"
    )
}

/**
 * GPU-only viewport-reactive card modifier:
 * cards subtly breathe in scale, tilt softly on X as they enter/exit top or bottom,
 * and tighten corners dynamically when moving away from the reading zone.
 * Automatically becomes a zero-cost no-op when `reduceMotion` is enabled.
 */
@Composable
fun Modifier.viewportMorphCard(
    listState: LazyListState,
    itemKey: Any,
    intensity: Float = 1f,
    centerCornerDp: Float = 28f,
    edgeCornerDp: Float = 16f,
    tiltEnabled: Boolean = true,
    clipToShape: Boolean = false
): Modifier {
    val glass = LocalGlassSettings.current
    if (glass.reduceMotion) return this

    val motionState by remember(listState, itemKey) {
        derivedStateOf {
            val layout = listState.layoutInfo
            val info = layout.visibleItemsInfo.firstOrNull { it.key == itemKey }
                ?: return@derivedStateOf Triple(1f, 0f, centerCornerDp)
            val viewportHeight = (layout.viewportEndOffset - layout.viewportStartOffset).toFloat()
            val itemCenter = (info.offset - layout.viewportStartOffset) + (info.size / 2f)
            val signed = ScrollMorphMath.signedEdgeFactor(itemCenter, viewportHeight)
            val edge = abs(signed)
            val scale = ScrollMorphMath.scaleForEdge(edge, intensity)
            val rotX = if (tiltEnabled) ScrollMorphMath.rotationXForSignedEdge(signed, 3.0f * intensity) else 0f
            val corner = ScrollMorphMath.cornerDpForEdge(edge, centerCornerDp, edgeCornerDp)
            Triple(scale, rotX, corner)
        }
    }

    val (scale, rotX, corner) = motionState
    val density = androidx.compose.ui.platform.LocalDensity.current

    return graphicsLayer {
        scaleX = scale
        scaleY = scale
        rotationX = rotX
        cameraDistance = 16f * density.density
        transformOrigin = TransformOrigin(0.5f, 0.5f)
        if (clipToShape) {
            shape = RoundedCornerShape(corner.dp)
            clip = true
        }
    }
}

/**
 * Dynamic corner morphing for sticky/floating pills reacting to scroll state.
 */
@Composable
fun rememberDynamicPillCorner(
    listState: LazyListState,
    expandedCorner: Dp = 28.dp,
    compactCorner: Dp = 18.dp,
    thresholdDp: Dp = 24.dp
): Dp {
    val glass = LocalGlassSettings.current
    val thresholdPx = with(androidx.compose.ui.platform.LocalDensity.current) { thresholdDp.roundToPx() }
    val isScrolled by remember(listState, thresholdPx) {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > thresholdPx
        }
    }
    val corner by animateDpAsState(
        targetValue = if (isScrolled) compactCorner else expandedCorner,
        animationSpec = if (glass.reduceMotion) snap() else GelMotion.snappy(),
        label = "dynamic_pill_corner"
    )
    return corner
}

/**
 * Native Material 3 Expressive organic shape badge cycling through distinct MaterialShapes.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun expressivePolygonShape(index: Int): Shape = when (abs(index) % 7) {
    0 -> MaterialShapes.Cookie9Sided.toShape()
    1 -> MaterialShapes.SoftBurst.toShape()
    2 -> MaterialShapes.Clover4Leaf.toShape()
    3 -> MaterialShapes.Pentagon.toShape()
    4 -> MaterialShapes.Sunny.toShape()
    5 -> MaterialShapes.Arch.toShape()
    else -> MaterialShapes.Flower.toShape()
}

@Composable
fun ExpressiveShapeBadge(
    shapeIndex: Int,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    activeRotation: Float = 0f,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = expressivePolygonShape(shapeIndex)
    val glass = LocalGlassSettings.current
    val rot by animateFloatAsState(
        targetValue = if (glass.reduceMotion) 0f else activeRotation,
        animationSpec = if (glass.reduceMotion) snap() else GelMotion.bouncy(),
        label = "badge_shape_rotation"
    )
    val bg by animateColorAsState(
        targetValue = containerColor,
        animationSpec = if (glass.reduceMotion) snap() else tween(180),
        label = "badge_shape_bg"
    )
    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer { rotationZ = rot }
            .clip(shape)
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides contentColor
        ) {
            content()
        }
    }
}

/**
 * Expressive filter chip whose corner radius morphs fluidly between RoundedCorner(14.dp)
 * when idle and CircleShape when selected, with pressBounce and haptic feedback.
 */
@Composable
fun ExpressiveMorphChip(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    badgeCount: Int? = null
) {
    val glass = LocalGlassSettings.current
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val corner by animateDpAsState(
        targetValue = if (selected) 24.dp else 13.dp,
        animationSpec = if (glass.reduceMotion) snap() else GelMotion.snappy(),
        label = "morph_chip_corner"
    )
    val bg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceContainerHigh,
        animationSpec = if (glass.reduceMotion) snap() else tween(160),
        label = "morph_chip_bg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
        else MaterialTheme.colorScheme.onSurface,
        animationSpec = if (glass.reduceMotion) snap() else tween(160),
        label = "morph_chip_fg"
    )
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)
    }
    val shape = RoundedCornerShape(corner)

    Surface(
        shape = shape,
        color = bg,
        border = BorderStroke(if (selected) 1.25.dp else 1.dp, borderColor),
        modifier = modifier
            .heightIn(min = 48.dp)
            .pressBounce(interaction, targetScale = 0.94f)
            .glassTopHighlight(shape = shape, strokeWidth = 0.9.dp, intensity = if (selected) 0.7f else 0.35f)
            .clip(shape)
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.material3.ripple(),
                onClick = {
                    if (glass.hapticsEnabled) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    onClick()
                }
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (badgeCount != null && badgeCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Text(
                        text = badgeCount.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
            }
            if (trailingIcon != null) {
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/**
 * Reusable Mornye-style expandable card that morphs its corners between grouped inset shape
 * (collapsed) and standalone floating card (expanded), with smooth spring reveal.
 */
@Composable
fun ExpressiveExpandableCard(
    expanded: Boolean,
    onToggle: () -> Unit,
    collapsedShape: RoundedCornerShape,
    modifier: Modifier = Modifier,
    expandedCorner: Dp = 26.dp,
    header: @Composable ColumnScope.() -> Unit,
    body: @Composable ColumnScope.() -> Unit
) {
    val glass = LocalGlassSettings.current
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val bg by animateColorAsState(
        targetValue = if (expanded) MaterialTheme.colorScheme.surfaceContainerHighest
        else MaterialTheme.colorScheme.surfaceContainerHigh,
        animationSpec = if (glass.reduceMotion) snap() else tween(180),
        label = "expand_card_bg"
    )
    val chevronRot by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = if (glass.reduceMotion) snap() else GelMotion.bouncy(),
        label = "expand_card_chevron"
    )
    val targetShape = if (expanded) RoundedCornerShape(expandedCorner) else collapsedShape

    Surface(
        shape = targetShape,
        color = bg,
        border = BorderStroke(
            width = if (expanded) 1.2.dp else 0.8.dp,
            color = if (expanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .pressBounce(interaction, targetScale = 0.985f)
            .glassTopHighlight(shape = targetShape, strokeWidth = 1.dp, intensity = if (expanded) 0.75f else 0.4f)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = interaction,
                        indication = androidx.compose.material3.ripple(),
                        onClick = {
                            if (glass.hapticsEnabled) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onToggle()
                        }
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    header()
                }
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(
                            if (expanded) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = if (expanded) "Contraer" else "Expandir",
                        tint = if (expanded) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(20.dp)
                            .rotate(chevronRot)
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = if (glass.reduceMotion) fadeIn(snap())
                else expandVertically(GelMotion.smooth()) + fadeIn(tween(180)),
                exit = if (glass.reduceMotion) fadeOut(snap())
                else shrinkVertically(GelMotion.smooth()) + fadeOut(tween(120))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    content = body
                )
            }
        }
    }
}
