package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
    val testTag: String
)

/**
 * Floating M3 Expressive bottom navigation pill with strong full-bleed Haze backdrop blur,
 * crisp translucent crystal tint, exact-shape 2.5D top highlight, and elastic indicator.
 */
@Composable
fun <T> FloatingBottomNavBar(
    items: List<FloatingNavItem<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null
) {
    val haptics = LocalHapticFeedback.current
    val glass = LocalGlassSettings.current
    val colorScheme = MaterialTheme.colorScheme
    val selectedIndex = items.indexOfFirst { it.value == selected }.coerceAtLeast(0)

    val crystalTint = if (glass.isDark) {
        colorScheme.surfaceContainerHigh.copy(alpha = 0.28f)
    } else {
        colorScheme.surfaceContainerLowest.copy(alpha = 0.38f)
    }
    val saturationFilter = remember {
        ColorFilter.colorMatrix(
            ColorMatrix().apply { setToSaturation(1.20f) }
        )
    }
    val hazeStyle = remember(crystalTint, colorScheme.background, glass.isDark, saturationFilter) {
        HazeBlurStyle {
            blurEnabled(true)
            blurRadius(25.dp)
            backgroundColor(colorScheme.background)
            colorEffects(
                listOf(
                    HazeColorEffect.colorFilter(saturationFilter),
                    HazeColorEffect.tint(crystalTint)
                )
            )
            noiseFactor(if (glass.isDark) 0.035f else 0.02f)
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
                        Color.White.copy(alpha = if (glass.isDark) 0.40f else 0.90f),
                        colorScheme.primary.copy(alpha = 0.22f),
                        Color.White.copy(alpha = if (glass.isDark) 0.10f else 0.32f)
                    )
                ),
                shape = CircleShape
            )
            .glassTopHighlight(shape = CircleShape, strokeWidth = 1.3.dp, intensity = 1.0f)
    } else if (!glass.useGlassEffect) {
        Modifier
            .clip(CircleShape)
            .background(colorScheme.surfaceContainerHigh, CircleShape)
            .border(1.dp, colorScheme.outlineVariant, CircleShape)
    } else {
        Modifier
            .clip(CircleShape)
            .background(
                if (glass.isDark) colorScheme.surfaceContainerHigh.copy(alpha = 0.90f)
                else colorScheme.surfaceContainerLowest.copy(alpha = 0.92f),
                CircleShape
            )
            .border(1.dp, colorScheme.outlineVariant.copy(alpha = 0.6f), CircleShape)
            .glassTopHighlight(shape = CircleShape, strokeWidth = 1.25.dp, intensity = 0.95f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 460.dp)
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
            val count = items.size.coerceAtLeast(1)
            val itemWidth = maxWidth / count
            val pillOffset by animateDpAsState(
                targetValue = itemWidth * selectedIndex,
                animationSpec = if (glass.reduceMotion) tween(0) else GelMotion.bouncy(),
                label = "floating_nav_pill_offset"
            )

            // Elastic active pill indicator matching the FAB color and crystal reflection
            Box(
                modifier = Modifier
                    .offset(x = pillOffset)
                    .width(itemWidth)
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
                    .fillMaxHeight(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEachIndexed { index, item ->
                    val isSelected = index == selectedIndex
                    val tint by animateColorAsState(
                        targetValue = if (isSelected) colorScheme.onPrimary
                        else colorScheme.onSurface.copy(alpha = 0.86f),
                        animationSpec = tween(180),
                        label = "floating_nav_tint"
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .testTag(item.testTag)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                if (!isSelected) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(item.value)
                                }
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                            contentDescription = item.label,
                            tint = tint,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = tint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
