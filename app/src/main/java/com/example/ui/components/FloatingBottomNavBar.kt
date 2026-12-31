package com.example.ui.components

import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.Spacer
import com.example.ui.theme.GlassProfile
import com.example.ui.theme.LocalGlassSettings
import com.example.ui.theme.glassTopHighlight
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur

data class FloatingNavItem<T>(
    val value: T,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
    val iconContent: (@Composable (selected: Boolean, tint: Color, pressed: Boolean, tapTrigger: Int) -> Unit)? = null
)

data class FloatingNavBarLayout(
    val outerWidthDp: Float,
    val innerWidthDp: Float,
    val activeWidthDp: Float,
    val inactiveWidthDp: Float,
    val pillOffsetDp: Float
)

/**
 * Pure geometry model for the floating bottom navigation pill.
 * Guarantees at least ~88% of screen width on handhelds (capped for wide windows),
 * keeps the active tab sized to its bold label with symmetric padding, and divides
 * all remaining space evenly across the inactive tabs so edges stay locked together.
 */
object FloatingNavBarMath {
    const val BAR_HEIGHT_DP = 56f
    const val OUTER_MARGIN_DP = 12f
    const val INNER_PAD_DP = 4f
    const val MIN_BAR_WIDTH_FRACTION = 0.88f
    const val MAX_BAR_WIDTH_DP = 460f
    const val MIN_INACTIVE_WIDTH_DP = 48f
    const val ACTIVE_ICON_DP = 22f
    const val ACTIVE_ICON_LABEL_GAP_DP = 6f
    const val ACTIVE_HORIZONTAL_PAD_DP = 14f
    const val ACTIVE_SAFETY_SLACK_DP = 4f
    const val ACTIVE_CHROME_DP =
        ACTIVE_HORIZONTAL_PAD_DP * 2f + ACTIVE_ICON_DP + ACTIVE_ICON_LABEL_GAP_DP + ACTIVE_SAFETY_SLACK_DP
    const val ACTIVE_MIN_WIDTH_DP = 96f

    fun compute(
        containerWidthDp: Float,
        itemCount: Int,
        selectedIndex: Int,
        activeLabelWidthDp: Float
    ): FloatingNavBarLayout {
        if (itemCount <= 0 || containerWidthDp <= 0f) {
            return FloatingNavBarLayout(0f, 0f, 0f, 0f, 0f)
        }
        val safeSelected = selectedIndex.coerceIn(0, itemCount - 1)
        val availableOuter = (containerWidthDp - OUTER_MARGIN_DP * 2f).coerceAtLeast(0f)
        val maxOuter = minOf(availableOuter, MAX_BAR_WIDTH_DP)
        val desiredMinOuter = (containerWidthDp * MIN_BAR_WIDTH_FRACTION).coerceAtMost(maxOuter)
        val innerPadTotal = INNER_PAD_DP * 2f
        val maxInner = (maxOuter - innerPadTotal).coerceAtLeast(0f)

        if (itemCount == 1) {
            val outer = desiredMinOuter.coerceAtLeast(
                (activeLabelWidthDp + ACTIVE_CHROME_DP + innerPadTotal)
                    .coerceAtLeast(ACTIVE_MIN_WIDTH_DP + innerPadTotal)
            ).coerceAtMost(maxOuter)
            val inner = (outer - innerPadTotal).coerceAtLeast(0f)
            return FloatingNavBarLayout(outer, inner, inner, 0f, 0f)
        }

        val minInactive = minOf(MIN_INACTIVE_WIDTH_DP, maxInner / itemCount.toFloat())
        val rawActive = (activeLabelWidthDp.coerceAtLeast(0f) + ACTIVE_CHROME_DP)
            .coerceAtLeast(minOf(ACTIVE_MIN_WIDTH_DP, maxInner))
        val neededOuter = rawActive + minInactive * (itemCount - 1) + innerPadTotal
        val outerWidth = maxOf(desiredMinOuter, neededOuter).coerceIn(0f, maxOuter)
        val innerWidth = (outerWidth - innerPadTotal).coerceAtLeast(0f)

        val maxActiveAllowed = (innerWidth - minInactive * (itemCount - 1))
            .coerceAtLeast(innerWidth / itemCount.toFloat())
        val activeWidth = rawActive.coerceIn(
            minOf(innerWidth / itemCount.toFloat(), maxActiveAllowed),
            maxActiveAllowed
        )
        val inactiveWidth = ((innerWidth - activeWidth) / (itemCount - 1).toFloat())
            .coerceAtLeast(0f)
        val pillOffset = inactiveWidth * safeSelected

        return FloatingNavBarLayout(
            outerWidthDp = outerWidth,
            innerWidthDp = innerWidth,
            activeWidthDp = activeWidth,
            inactiveWidthDp = inactiveWidth,
            pillOffsetDp = pillOffset
        )
    }
}

/**
 * Floating M3 Expressive bottom navigation pill with strong full-bleed Haze backdrop blur,
 * crisp translucent crystal tint, exact-shape 2.5D top highlight, balanced uniform inactive
 * slots, and a bold expanding selected tab.
 */
@Composable
fun <T> FloatingBottomNavBar(
    items: List<FloatingNavItem<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null
) {
    if (items.isEmpty()) return
    val haptics = LocalHapticFeedback.current
    val glass = LocalGlassSettings.current
    val colorScheme = MaterialTheme.colorScheme
    val selectedIndex = items.indexOfFirst { it.value == selected }.coerceAtLeast(0)

    val profile = glass.effectiveProfile
    val navSurfaceBase = colorScheme.surfaceContainerHigh
    val navSurfaceSolid = colorScheme.surfaceContainerHigh
    val navContentUnselected = colorScheme.onSurface

    val crystalTintAlpha = when (profile) {
        GlassProfile.LIQUID -> if (glass.isDark) 0.56f else 0.58f
        GlassProfile.FROSTED -> if (glass.isDark) 0.69f else 0.72f
        GlassProfile.FLAT -> 1.0f
    }
    val navBlurRadius = profile.navBlurDp.dp
    val crystalTint = navSurfaceBase.copy(alpha = crystalTintAlpha)
    val saturationFilter = remember(profile) {
        FrostedBlurTokens.liquidSaturationFilter(if (profile == GlassProfile.LIQUID) 1.58f else 1.28f)
    }
    val contrastFilter = remember { FrostedBlurTokens.navBackdropContrastFilter() }
    val hazeStyle = remember(crystalTint, navSurfaceBase, navBlurRadius, glass.isDark, saturationFilter, contrastFilter) {
        HazeBlurStyle {
            blurEnabled(navBlurRadius > 0.dp)
            blurRadius(navBlurRadius)
            backgroundColor(navSurfaceBase)
            colorEffects(
                listOf(
                    HazeColorEffect.colorFilter(contrastFilter),
                    HazeColorEffect.colorFilter(saturationFilter),
                    HazeColorEffect.tint(crystalTint)
                )
            )
            fallbackColorEffect(
                HazeColorEffect.tint(navSurfaceBase.copy(alpha = 0.96f))
            )
            noiseFactor(FrostedBlurTokens.noiseFactor(!glass.isDark))
        }
    }

    val surfaceModifier = if (glass.useGlassEffect && !glass.reduceTransparency && hazeState != null) {
        Modifier
            .clip(CircleShape)
            .hazeBlur(
                input = HazeInput.Sources(hazeState),
                style = hazeStyle
            )
            .border(
                width = if (profile == GlassProfile.LIQUID) 1.15.dp else 1.dp,
                brush = if (!glass.useRimHighlight) {
                    androidx.compose.ui.graphics.SolidColor(colorScheme.outlineVariant)
                } else {
                    Brush.verticalGradient(
                        listOf(
                            if (glass.isDark) Color.White.copy(alpha = if (profile == GlassProfile.LIQUID) 0.28f else 0.16f)
                            else Color.White.copy(alpha = if (profile == GlassProfile.LIQUID) 0.65f else 0.42f),
                            colorScheme.primary.copy(alpha = if (profile == GlassProfile.LIQUID) 0.36f else 0.24f),
                            if (glass.isDark) Color.Black.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.12f)
                        )
                    )
                },
                shape = CircleShape
            )
            .glassTopHighlight(
                shape = CircleShape,
                strokeWidth = 1.2.dp,
                intensity = if (glass.isDark) 0.65f else 0.95f
            )
    } else if (profile == GlassProfile.FLAT || glass.reduceTransparency) {
        Modifier
            .clip(CircleShape)
            .background(navSurfaceSolid, CircleShape)
            .border(1.dp, colorScheme.outlineVariant, CircleShape)
    } else {
        Modifier
            .clip(CircleShape)
            .background(navSurfaceBase.copy(alpha = 0.94f), CircleShape)
            .border(1.dp, colorScheme.outlineVariant, CircleShape)
            .glassTopHighlight(
                shape = CircleShape,
                strokeWidth = 1.15.dp,
                intensity = if (glass.isDark) 0.55f else 0.85f
            )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        val density = LocalDensity.current
        val fontScale = density.fontScale
        val measurer = rememberTextMeasurer()
        val labelStyle = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
        val activeLabel = items[selectedIndex].label
        val labelWidth = remember(measurer, activeLabel, labelStyle, density) {
            with(density) {
                measurer.measure(activeLabel, style = labelStyle, maxLines = 1).size.width.toDp()
            }
        }
        val layout = remember(maxWidth, items.size, selectedIndex, labelWidth) {
            FloatingNavBarMath.compute(
                containerWidthDp = maxWidth.value,
                itemCount = items.size,
                selectedIndex = selectedIndex,
                activeLabelWidthDp = labelWidth.value
            )
        }
        // Outer width, active pill, and per-tab weights share the same spring curve so every
        // edge stays locked together even during rapid consecutive taps.
        val widthSpec: androidx.compose.animation.core.AnimationSpec<Dp> =
            if (glass.reduceMotion) tween(0) else GelMotion.smooth()
        val weightSpec: androidx.compose.animation.core.AnimationSpec<Float> =
            if (glass.reduceMotion) tween(0) else GelMotion.smooth()

        val animatedOuterWidth by animateDpAsState(
            targetValue = layout.outerWidthDp.dp,
            animationSpec = widthSpec,
            label = "floating_nav_outer_width"
        )
        val animatedActiveWidth by animateDpAsState(
            targetValue = layout.activeWidthDp.dp,
            animationSpec = widthSpec,
            label = "floating_nav_expanded_width"
        )
        val animatedWeights = items.mapIndexed { index, item ->
            key(item.value) {
                val w by animateFloatAsState(
                    targetValue = if (index == selectedIndex) 1f else 0f,
                    animationSpec = weightSpec,
                    label = "floating_nav_weight_$index"
                )
                w
            }
        }
        val weightSum = animatedWeights.sum().coerceAtLeast(0.0001f)
        val innerPad = FloatingNavBarMath.INNER_PAD_DP.dp
        val maxOuterCap = (maxWidth - FloatingNavBarMath.OUTER_MARGIN_DP.dp * 2f)
            .coerceAtLeast(0.dp)
            .coerceAtMost(FloatingNavBarMath.MAX_BAR_WIDTH_DP.dp)

        BoxWithConstraints(
            modifier = Modifier
                .width(animatedOuterWidth.coerceIn(0.dp, maxOuterCap))
                .height(FloatingNavBarMath.BAR_HEIGHT_DP.dp)
                .shadow(
                    elevation = if (glass.isDark) 20.dp else 12.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.40f),
                    spotColor = Color.Black.copy(alpha = 0.40f)
                )
                .then(surfaceModifier)
                .padding(innerPad)
        ) {
            val count = items.size
            val liveInnerWidth = maxWidth
            val liveActiveWidth = animatedActiveWidth.coerceIn(0.dp, liveInnerWidth)
            val liveInactiveWidth = if (count > 1) {
                ((liveInnerWidth - liveActiveWidth) / (count - 1).toFloat()).coerceAtLeast(0.dp)
            } else {
                0.dp
            }
            val pillOffset by animateDpAsState(
                targetValue = layout.pillOffsetDp.dp,
                animationSpec = widthSpec,
                label = "floating_nav_pill_offset"
            )
            val maxPillOffset = (liveInnerWidth - liveActiveWidth).coerceAtLeast(0.dp)

            val pillScaleY = remember { androidx.compose.animation.core.Animatable(1f) }
            androidx.compose.runtime.LaunchedEffect(selectedIndex, glass.reduceMotion) {
                if (!glass.reduceMotion) {
                    pillScaleY.snapTo(0.88f)
                    pillScaleY.animateTo(1f, GelMotion.bouncy())
                } else {
                    pillScaleY.snapTo(1f)
                }
            }
            Box(
                modifier = Modifier
                    .offset(x = pillOffset.coerceIn(0.dp, maxPillOffset))
                    .width(liveActiveWidth)
                    .fillMaxHeight()
                    .graphicsLayer {
                        scaleY = pillScaleY.value
                    }
                    .clip(CircleShape)
                    .background(colorScheme.primary)
                    .glassTopHighlight(
                        shape = CircleShape,
                        strokeWidth = 1.2.dp,
                        intensity = 0.95f,
                        drawInnerSheen = true
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .selectableGroup(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEachIndexed { index, item ->
                    key(item.value) {
                        val isSelected = index == selectedIndex
                        val normalizedWeight = (animatedWeights[index] / weightSum).coerceIn(0f, 1f)
                        val itemWidth = liveInactiveWidth +
                            (liveActiveWidth - liveInactiveWidth) * normalizedWeight
                        val tint by animateColorAsState(
                            targetValue = if (isSelected) colorScheme.onPrimary
                            else navContentUnselected.copy(alpha = 0.90f),
                            animationSpec = tween(if (glass.reduceMotion) 0 else 160),
                            label = "floating_nav_tint"
                        )
                        val interaction = remember { MutableInteractionSource() }
                        val pressed by interaction.collectIsPressedAsState()
                        var tapTrigger by remember { mutableIntStateOf(0) }

                        Box(
                            modifier = Modifier
                                .width(itemWidth.coerceAtLeast(0.dp))
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .testTag(item.testTag)
                                .semantics { contentDescription = item.label }
                                .selectable(
                                    selected = isSelected,
                                    role = Role.Tab,
                                    interactionSource = interaction,
                                    indication = ripple(color = tint),
                                    onClick = {
                                        if (glass.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (isSelected) tapTrigger++ else onSelect(item.value)
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier
                                    .pressBounce(interaction, enabled = !glass.reduceMotion, targetScale = 0.93f)
                                    .padding(
                                        horizontal = if (isSelected) FloatingNavBarMath.ACTIVE_HORIZONTAL_PAD_DP.dp else 8.dp
                                    ),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val customIcon = item.iconContent
                                if (customIcon != null) {
                                    customIcon(isSelected, tint, pressed, tapTrigger)
                                } else {
                                    Icon(
                                        imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = null,
                                        tint = tint,
                                        modifier = Modifier.size(FloatingNavBarMath.ACTIVE_ICON_DP.dp)
                                    )
                                }
                                AnimatedVisibility(
                                    visible = isSelected,
                                    enter = if (glass.reduceMotion) EnterTransition.None else
                                        fadeIn(tween(durationMillis = 140, delayMillis = 60)),
                                    exit = ExitTransition.None
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Spacer(Modifier.width(FloatingNavBarMath.ACTIVE_ICON_LABEL_GAP_DP.dp))
                                        Text(
                                            text = item.label,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = tint,
                                            maxLines = if (fontScale > 1.3f) 2 else 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.clearAndSetSemantics { }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
