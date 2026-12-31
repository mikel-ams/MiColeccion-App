package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalGlassSettings
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Shared frosted-glass tuning constants so top headers, bottom edges, the floating
 * navigation pill, and the modal drawer blur text and photos cleanly without halos.
 */
object FrostedBlurTokens {
    val NavPillBlurRadius: Dp = 28.dp
    val HeaderBlurRadius: Dp = NavPillBlurRadius / 2f
    val HeaderFadeTail: Dp = 24.dp
    val BottomEdgeBlurRadius: Dp = NavPillBlurRadius / 2f
    val DrawerBlurRadius: Dp = 30.dp
    val BottomFadeDistance: Dp = 96.dp

    fun noiseFactor(isDark: Boolean): Float = if (isDark) 0.015f else 0.01f

    fun headerTopTintAlpha(isDark: Boolean): Float = if (isDark) 0.78f else 0.82f
    fun headerMidTintAlpha(isDark: Boolean): Float = if (isDark) 0.44f else 0.48f

    fun bottomMidTintAlpha(isDark: Boolean): Float = if (isDark) 0.36f else 0.42f
    fun bottomEdgeTintAlpha(isDark: Boolean): Float = if (isDark) 0.70f else 0.76f

    fun navPillTintAlpha(isDark: Boolean): Float = if (isDark) 0.72f else 0.76f
    fun drawerTintAlpha(): Float = 0.88f

    // Contrast around the mid-point, on the captured background only. Alpha is unchanged.
    fun navBackdropContrastFilter(): ColorFilter {
        val contrast = 1.18f
        val offset = 128f * (1f - contrast)
        return ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
            contrast, 0f, 0f, 0f, offset,
            0f, contrast, 0f, 0f, offset,
            0f, 0f, contrast, 0f, offset,
            0f, 0f, 0f, 1f, 0f
        )))
    }

    fun liquidSaturationFilter(saturation: Float = 1.48f): ColorFilter = ColorFilter.colorMatrix(
        ColorMatrix().apply { setToSaturation(saturation) }
    )

    fun gentleSaturationFilter(): ColorFilter = liquidSaturationFilter(1.42f)
}

/**
 * Tracks per-screen bottom scroll remaining visibility (`0f..1f`) so the global bottom
 * blur band inside MainActivity never lingers after reaching the end of a screen or
 * leaks across tab switches during AnimatedContent transitions.
 */
@Stable
class BottomBlurRegistry {
    private val visibilities = mutableStateMapOf<String, Float>()

    fun report(key: String, visibility: Float) {
        val clamped = visibility.coerceIn(0f, 1f)
        if (visibilities[key] != clamped) {
            visibilities[key] = clamped
        }
    }

    fun visibilityFor(key: String): Float = visibilities[key] ?: 0f
}

val LocalBottomBlurRegistry = staticCompositionLocalOf<BottomBlurRegistry?> { null }

/**
 * Computes `0f..1f` visibility for a bottom edge blur band based on how many pixels
 * of actual list content remain below the viewport bottom (ignoring trailing contentPadding).
 */
@Composable
fun rememberBottomScrollBlurFactor(
    listState: LazyListState,
    fadeDistance: Dp = FrostedBlurTokens.BottomFadeDistance
): Float {
    val density = LocalDensity.current
    val fadePx = with(density) { fadeDistance.toPx() }.coerceAtLeast(1f)
    val factor by remember(listState, fadePx) {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            if (totalItems == 0 || !listState.canScrollForward) return@derivedStateOf 0f
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull() ?: return@derivedStateOf 0f
            if (lastVisible.index >= totalItems - 1) {
                val contentViewportEnd = layoutInfo.viewportEndOffset - layoutInfo.afterContentPadding
                val remainingPx = (lastVisible.offset + lastVisible.size - contentViewportEnd).coerceAtLeast(0)
                (remainingPx / fadePx).coerceIn(0f, 1f)
            } else {
                1f
            }
        }
    }
    return factor
}

/**
 * Computes `0f..1f` visibility for a bottom edge blur band from a vertical [ScrollState].
 */
@Composable
fun rememberBottomScrollBlurFactor(
    scrollState: ScrollState,
    fadeDistance: Dp = FrostedBlurTokens.BottomFadeDistance
): Float {
    val density = LocalDensity.current
    val fadePx = with(density) { fadeDistance.toPx() }.coerceAtLeast(1f)
    val factor by remember(scrollState, fadePx) {
        derivedStateOf {
            if (scrollState.maxValue <= 0 || !scrollState.canScrollForward) 0f
            else ((scrollState.maxValue - scrollState.value) / fadePx).coerceIn(0f, 1f)
        }
    }
    return factor
}

/**
 * Publishes a screen's bottom scroll blur visibility factor to the enclosing [BottomBlurRegistry].
 */
@Composable
fun ReportBottomBlurVisibility(
    screenKey: String,
    visibility: Float
) {
    val registry = LocalBottomBlurRegistry.current ?: return
    LaunchedEffect(registry, screenKey, visibility) {
        snapshotFlow { visibility }
            .distinctUntilChanged()
            .collect { value ->
                registry.report(screenKey, value)
            }
    }
}

/**
 * Clean frosted progressive bottom blur band that hides and unmounts completely once
 * the user reaches the end of scroll content (or when the content fits on screen).
 * Uses Haze quality progressive mode with opaque backgroundColor and matching gradient
 * tint (no flat overlay gradient stacked on top of the blur).
 */
@Composable
fun BoxScope.ProgressiveBottomBlurBand(
    hazeState: HazeState,
    targetVisibility: Float,
    height: Dp,
    modifier: Modifier = Modifier,
    edgeBg: Color = MaterialTheme.colorScheme.background,
    blurRadius: Dp = FrostedBlurTokens.BottomEdgeBlurRadius
) {
    val glass = LocalGlassSettings.current
    val effectiveBlur = if (blurRadius == FrostedBlurTokens.BottomEdgeBlurRadius) {
        glass.effectiveProfile.headerBlurDp.dp
    } else {
        blurRadius
    }
    val animatedVisibility by animateFloatAsState(
        targetValue = targetVisibility.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = if (glass.reduceMotion) 0 else 180),
        label = "progressive_bottom_blur"
    )

    if (animatedVisibility <= 0.01f) return
    if (!glass.useGlassEffect || glass.reduceTransparency || effectiveBlur <= 0.dp) {
        Box(modifier.align(Alignment.BottomCenter).fillMaxWidth().height(height)
            .graphicsLayer { alpha = animatedVisibility }
            .background(Brush.verticalGradient(listOf(edgeBg.copy(alpha = 0f), edgeBg))))
        return
    }

    val bottomEdgeStyle = remember(edgeBg, glass.isDark, effectiveBlur) {
        val endAlpha = FrostedBlurTokens.bottomEdgeTintAlpha(glass.isDark)
        HazeBlurStyle {
            blurEnabled(true)
            blurRadius(effectiveBlur)
            backgroundColor(edgeBg)
            noiseFactor(FrostedBlurTokens.noiseFactor(glass.isDark))
            val satFilter = FrostedBlurTokens.liquidSaturationFilter(1.20f)
            colorEffects(
                listOf(
                    HazeColorEffect.colorFilter(satFilter),
                    HazeColorEffect.tint(edgeBg.copy(alpha = endAlpha))
                )
            )
            fallbackColorEffect(
                HazeColorEffect.tint(
                    Brush.verticalGradient(
                        0.00f to edgeBg.copy(alpha = 0f),
                        0.35f to edgeBg.copy(alpha = 0.24f),
                        0.70f to edgeBg.copy(alpha = 0.62f),
                        1.00f to edgeBg.copy(alpha = 0.90f)
                    )
                )
            )
            progressive(
                HazeProgressive.verticalGradient(
                    easing = androidx.compose.animation.core.FastOutSlowInEasing,
                    startY = 0f,
                    startIntensity = 0f,
                    endY = Float.POSITIVE_INFINITY,
                    endIntensity = 1f
                )
            )
        }
    }

    Box(
        modifier = modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .height(height)
            .graphicsLayer { alpha = animatedVisibility }
            .hazeBlur(
                input = HazeInput.Sources(hazeState),
                style = bottomEdgeStyle,
                performanceMode = HazePerformanceMode.Quality
            )
    )
}
