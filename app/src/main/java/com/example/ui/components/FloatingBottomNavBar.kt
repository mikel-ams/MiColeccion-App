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
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.Spacer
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

/**
 * Floating M3 Expressive bottom navigation pill with strong full-bleed Haze backdrop blur,
 * crisp translucent crystal tint, exact-shape 2.5D top highlight, and an expanding selected tab.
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

    // Approved medium floating bar: tonal glass in the active theme.
    val navSurfaceBase = colorScheme.surfaceContainerHigh
    val navSurfaceSolid = colorScheme.surfaceContainerHigh
    val navContentUnselected = colorScheme.onSurface

    val crystalTint = navSurfaceBase.copy(
        alpha = if (glass.isDark) 0.69f else 0.70f
    )
    val saturationFilter = remember { FrostedBlurTokens.gentleSaturationFilter() }
    val contrastFilter = remember { FrostedBlurTokens.navBackdropContrastFilter() }
    val hazeStyle = remember(crystalTint, navSurfaceBase, glass.isDark, saturationFilter, contrastFilter) {
        HazeBlurStyle {
            blurEnabled(true)
            blurRadius(FrostedBlurTokens.NavPillBlurRadius)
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

    val surfaceModifier = if (glass.useGlassEffect && hazeState != null) {
        Modifier
            .clip(CircleShape)
            .hazeBlur(
                input = HazeInput.Sources(hazeState),
                style = hazeStyle
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        if (glass.isDark) Color.Black.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.28f),
                        colorScheme.primary.copy(alpha = 0.28f),
                        if (glass.isDark) Color.Black.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.10f)
                    )
                ),
                shape = CircleShape
            )
            .glassTopHighlight(shape = CircleShape, strokeWidth = 1.2.dp, intensity = if (glass.isDark) 0.55f else 0.85f)
    } else if (!glass.useGlassEffect) {
        Modifier
            .clip(CircleShape)
            .background(navSurfaceSolid, CircleShape)
            .border(1.dp, colorScheme.outlineVariant, CircleShape)
    } else {
        Modifier
            .clip(CircleShape)
            .background(navSurfaceBase.copy(alpha = 0.94f), CircleShape)
            .border(1.dp, colorScheme.outlineVariant, CircleShape)
            .glassTopHighlight(shape = CircleShape, strokeWidth = 1.15.dp, intensity = if (glass.isDark) 0.55f else 0.85f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 340.dp)
                .fillMaxWidth()
                .height(66.dp)
                .shadow(
                    elevation = if (glass.isDark) 22.dp else 14.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.42f),
                    spotColor = Color.Black.copy(alpha = 0.42f)
                )
                .then(surfaceModifier)
                .padding(5.dp)
        ) {
            val count = items.size
            val fontScale = LocalDensity.current.fontScale
            // The inactive tabs reserve their own touch targets; only the active tab gets a label.
            val targetLabelWidth = if (fontScale > 1.3f) 156.dp else 112.dp
            val compactWidth = if (count > 1) {
                minOf(
                    60.dp,
                    maxOf(48.dp, (maxWidth - targetLabelWidth) / (count - 1).toFloat()),
                    maxWidth / count.toFloat()
                )
            } else maxWidth
            val expandedWidth = maxWidth - compactWidth * (count - 1)
            // All widths and the indicator use the same bounded curve, so their edges stay aligned
            // even when the user taps another destination before the current transition finishes.
            val widthSpec = tween<Dp>(
                durationMillis = if (glass.reduceMotion) 0 else 240,
                easing = FastOutSlowInEasing
            )
            val pillOffset by animateDpAsState(
                targetValue = compactWidth * selectedIndex,
                animationSpec = widthSpec,
                label = "floating_nav_pill_offset"
            )

            Box(
                modifier = Modifier
                    .offset(x = pillOffset.coerceIn(0.dp, compactWidth * (count - 1)))
                    .width(expandedWidth)
                    .fillMaxHeight()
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
                        val itemWidth by animateDpAsState(
                            targetValue = if (isSelected) expandedWidth else compactWidth,
                            animationSpec = widthSpec,
                            label = "floating_nav_item_width"
                        )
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
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (isSelected) tapTrigger++ else onSelect(item.value)
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp),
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
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                AnimatedVisibility(
                                    visible = isSelected,
                                    enter = if (glass.reduceMotion) EnterTransition.None else
                                        fadeIn(tween(durationMillis = 140, delayMillis = 70)),
                                    exit = ExitTransition.None
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = item.label,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.SemiBold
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
