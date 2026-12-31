package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.GlassProfile
import com.example.ui.theme.LocalGlassSettings
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.theme.SpaceMonoFontFamily
import com.example.ui.theme.glassTopHighlight
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import java.util.Locale
import kotlin.math.abs

/**
 * Pure geometry math driving the continuous morph of the Clients/Services top overview card
 * from a 3+2 expanded layout (progress = 0f) into a single 1x5 sticky strip (progress = 1f).
 */
object OverviewBarMorphMath {
    const val EXPANDED_ROW1_HEIGHT_DP = 80f
    const val EXPANDED_ROW2_HEIGHT_DP = 92f
    const val EXPANDED_ROW_GAP_DP = 8f
    const val EXPANDED_PAD_DP = 10f
    const val COLLAPSED_ROW_HEIGHT_DP = 66f
    const val COLLAPSED_PAD_DP = 7f

    const val EXPANDED_CONTENT_HEIGHT_DP =
        EXPANDED_ROW1_HEIGHT_DP + EXPANDED_ROW_GAP_DP + EXPANDED_ROW2_HEIGHT_DP
    const val EXPANDED_HEIGHT_DP = EXPANDED_CONTENT_HEIGHT_DP + EXPANDED_PAD_DP * 2f
    const val COLLAPSED_HEIGHT_DP = COLLAPSED_ROW_HEIGHT_DP + COLLAPSED_PAD_DP * 2f

    private fun extraScale(fontScale: Float): Float =
        (fontScale - 1f).coerceIn(0f, 0.7f)

    fun row1HeightDp(fontScale: Float = 1f): Float =
        EXPANDED_ROW1_HEIGHT_DP + extraScale(fontScale) * 38f

    fun row2HeightDp(fontScale: Float = 1f): Float =
        EXPANDED_ROW2_HEIGHT_DP + extraScale(fontScale) * 48f

    fun collapsedRowHeightDp(fontScale: Float = 1f): Float =
        COLLAPSED_ROW_HEIGHT_DP + extraScale(fontScale) * 30f

    fun expandedHeightDp(fontScale: Float = 1f): Float =
        row1HeightDp(fontScale) + EXPANDED_ROW_GAP_DP + row2HeightDp(fontScale) + EXPANDED_PAD_DP * 2f

    fun collapsedHeightDp(fontScale: Float = 1f): Float =
        collapsedRowHeightDp(fontScale) + COLLAPSED_PAD_DP * 2f

    fun smoothStep(t: Float): Float {
        val x = t.coerceIn(0f, 1f)
        return x * x * (3f - 2f * x)
    }

    fun collapseProgress(
        spacerVisible: Boolean,
        spacerOffsetPx: Int,
        spacerSizePx: Int,
        spacerPassed: Boolean
    ): Float {
        if (!spacerVisible) return if (spacerPassed) 1f else 0f
        if (spacerSizePx <= 0) return 0f
        val scrolledPx = (-spacerOffsetPx).toFloat()
        val triggerPx = (spacerSizePx * 0.72f).coerceAtLeast(1f)
        return (scrolledPx / triggerPx).coerceIn(0f, 1f)
    }

    fun containerHeightDp(progress: Float, fontScale: Float = 1f): Float {
        val p = smoothStep(progress)
        val expanded = expandedHeightDp(fontScale)
        val collapsed = collapsedHeightDp(fontScale)
        return expanded + (collapsed - expanded) * p
    }

    fun subtitleAlpha(progress: Float): Float {
        val p = smoothStep(progress)
        return (1f - (p / 0.30f)).coerceIn(0f, 1f)
    }

    const val TOP_BAR_HEIGHT_DP = 64f
    const val COMPACT_HEADER_FADE_TAIL_DP = 4f

    /**
     * Returns the minimum safe Y offset (dp) for the pinned overview card so it sits
     * strictly below the TopAppBar controls, letting the header blur fade tail flow behind it.
     */
    fun pinnedTopDp(
        measuredHeaderHeightDp: Float,
        statusBarTopDp: Float,
        headerFadeTailDp: Float = 24f,
        topGapDp: Float = COMPACT_HEADER_FADE_TAIL_DP
    ): Float {
        val minFromBar = statusBarTopDp.coerceAtLeast(0f) + TOP_BAR_HEIGHT_DP + topGapDp.coerceAtLeast(0f)
        val fromHeaderBody = (measuredHeaderHeightDp.coerceAtLeast(0f) - headerFadeTailDp.coerceAtLeast(0f)) + topGapDp.coerceAtLeast(0f)
        return maxOf(fromHeaderBody, minFromBar)
    }

    /**
     * Compact USD formatting for the 1x5 collapsed strip so values always fit cleanly.
     */
    fun formatCompactUsd(amount: Double?): String {
        if (amount == null || !amount.isFinite()) return "—"
        val sign = if (amount < 0) "-" else ""
        val mag = abs(amount)
        return when {
            mag >= 10000.0 -> "${sign}$${String.format(Locale.US, "%.0fk", mag / 1000.0)}"
            mag >= 1000.0 -> "${sign}$${String.format(Locale.US, "%.1fk", mag / 1000.0)}"
            mag % 1.0 == 0.0 -> "${sign}$${mag.toLong()}"
            mag >= 100.0 -> "${sign}$${String.format(Locale.US, "%.0f", mag)}"
            else -> "${sign}$${String.format(Locale.US, "%.1f", mag)}"
        }
    }
}

data class OverviewTileSpec(
    val key: String,
    val icon: ImageVector,
    val expandedLabel: String,
    val compactLabel: String,
    val expandedValue: String,
    val compactValue: String,
    val subtitle: String?,
    val containerColor: Color,
    val contentColor: Color,
    val testTag: String,
    val onClick: (() -> Unit)? = null
)

/**
 * Sticky morphing executive card for Services & Clients:
 * - At progress = 0f: 3 clickable status pills on top + 2 read-only monetary cards below.
 * - At progress = 1f: always-visible single 1x5 strip with Icon + Space Mono Value + short Title.
 * - Monthly profit is strictly read-only (no pencil icon or edit tap handler).
 */
@Composable
fun StickyMorphingOverviewCard(
    upToDateCount: Int,
    dueSoonCount: Int,
    overdueCount: Int,
    totalClientsCount: Int,
    totalRevenueUsd: Double?,
    totalRevenueCupText: String?,
    totalProfitUsd: Double?,
    profitSubtitle: String?,
    collapseProgress: Float,
    onOpenUpToDate: () -> Unit,
    onOpenDueSoon: () -> Unit,
    onOpenOverdue: () -> Unit,
    hazeState: HazeState? = null,
    modifier: Modifier = Modifier
) {
    val p = collapseProgress.coerceIn(0f, 1f)
    val sp = OverviewBarMorphMath.smoothStep(p)
    val fontScale = LocalDensity.current.fontScale
    val glass = LocalGlassSettings.current
    val colorScheme = MaterialTheme.colorScheme
    val semantic = LocalSemanticColors.current

    val expandedUsdTotal = totalRevenueUsd?.let { String.format(Locale.US, "$%.2f", it) } ?: "—"
    val expandedProfitText = totalProfitUsd?.let { String.format(Locale.US, "%.2f USD", it) } ?: "Sin costos"

    val tiles = listOf(
        OverviewTileSpec(
            key = "up_to_date",
            icon = Icons.Rounded.CheckCircle,
            expandedLabel = "Al día",
            compactLabel = "Al día",
            expandedValue = upToDateCount.toString(),
            compactValue = upToDateCount.toString(),
            subtitle = null,
            containerColor = semantic.availableContainer,
            contentColor = semantic.available,
            testTag = "clients_overview_pill_up_to_date",
            onClick = onOpenUpToDate
        ),
        OverviewTileSpec(
            key = "due_soon",
            icon = Icons.Rounded.Schedule,
            expandedLabel = "Próximos",
            compactLabel = "Próx.",
            expandedValue = dueSoonCount.toString(),
            compactValue = dueSoonCount.toString(),
            subtitle = null,
            containerColor = semantic.onOrderContainer,
            contentColor = semantic.onOrder,
            testTag = "clients_overview_pill_due_soon",
            onClick = onOpenDueSoon
        ),
        OverviewTileSpec(
            key = "overdue",
            icon = Icons.Rounded.ErrorOutline,
            expandedLabel = "Vencidos",
            compactLabel = "Venc.",
            expandedValue = overdueCount.toString(),
            compactValue = overdueCount.toString(),
            subtitle = null,
            containerColor = semantic.outOfStockContainer,
            contentColor = semantic.outOfStock,
            testTag = "clients_overview_pill_overdue",
            onClick = onOpenOverdue
        ),
        OverviewTileSpec(
            key = "total",
            icon = Icons.Rounded.People,
            expandedLabel = "Total ($totalClientsCount)",
            compactLabel = "Total",
            expandedValue = expandedUsdTotal,
            compactValue = OverviewBarMorphMath.formatCompactUsd(totalRevenueUsd),
            subtitle = totalRevenueCupText,
            containerColor = colorScheme.surfaceContainer,
            contentColor = colorScheme.onSurface,
            testTag = "clients_total_tile",
            onClick = null
        ),
        OverviewTileSpec(
            key = "profit",
            icon = Icons.AutoMirrored.Rounded.TrendingUp,
            expandedLabel = "Ganancia mensual",
            compactLabel = "Gan.",
            expandedValue = expandedProfitText,
            compactValue = OverviewBarMorphMath.formatCompactUsd(totalProfitUsd),
            subtitle = profitSubtitle,
            containerColor = colorScheme.primaryContainer.copy(alpha = 0.85f),
            contentColor = colorScheme.onPrimaryContainer,
            testTag = "clients_profit_tile",
            onClick = null
        )
    )

    val outerCorner = lerp(24.dp, 20.dp, sp)
    val outerShape = RoundedCornerShape(outerCorner)
    val outerPad = lerp(OverviewBarMorphMath.EXPANDED_PAD_DP.dp, OverviewBarMorphMath.COLLAPSED_PAD_DP.dp, sp)
    val outerMarginH = lerp(16.dp, 12.dp, sp)
    val containerHeight = OverviewBarMorphMath.containerHeightDp(p, fontScale).dp

    val profile = glass.effectiveProfile
    val baseSurface = colorScheme.surfaceContainerHigh
    val glassAlpha = when (profile) {
        GlassProfile.LIQUID -> if (glass.isDark) 0.62f else 0.68f
        GlassProfile.FROSTED -> if (glass.isDark) 0.78f else 0.82f
        GlassProfile.FLAT -> 1.0f
    }
    val blurDp = lerp(profile.headerBlurDp.dp, (profile.navBlurDp * 0.9f).dp, sp)
    val satFilter = remember(profile) {
        FrostedBlurTokens.liquidSaturationFilter(if (profile == GlassProfile.LIQUID) 1.55f else 1.28f)
    }
    val hazeStyle = remember(baseSurface, glassAlpha, blurDp, glass.isDark, satFilter) {
        HazeBlurStyle {
            blurEnabled(blurDp > 0.5.dp)
            blurRadius(blurDp)
            backgroundColor(baseSurface)
            colorEffects(
                listOf(
                    HazeColorEffect.colorFilter(satFilter),
                    HazeColorEffect.tint(baseSurface.copy(alpha = glassAlpha))
                )
            )
            fallbackColorEffect(HazeColorEffect.tint(baseSurface.copy(alpha = 0.96f)))
            noiseFactor(FrostedBlurTokens.noiseFactor(!glass.isDark))
        }
    }

    val surfaceModifier = if (glass.useGlassEffect && !glass.reduceTransparency && hazeState != null && sp > 0.08f) {
        Modifier
            .shadow(
                elevation = lerp(4.dp, 10.dp, sp),
                shape = outerShape,
                ambientColor = Color.Black.copy(alpha = 0.22f * sp),
                spotColor = Color.Black.copy(alpha = 0.22f * sp)
            )
            .clip(outerShape)
            .hazeBlur(input = HazeInput.Sources(hazeState), style = hazeStyle)
            .border(
                width = 0.9.dp,
                brush = if (!glass.useRimHighlight) {
                    SolidColor(colorScheme.outlineVariant.copy(alpha = 0.7f))
                } else {
                    Brush.verticalGradient(
                        listOf(
                            if (glass.isDark) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.68f),
                            colorScheme.outlineVariant.copy(alpha = 0.40f)
                        )
                    )
                },
                shape = outerShape
            )
            .glassTopHighlight(shape = outerShape, strokeWidth = 1.dp, intensity = if (glass.isDark) 0.55f else 0.85f)
    } else {
        Modifier
            .shadow(
                elevation = lerp(2.dp, 6.dp, sp),
                shape = outerShape,
                ambientColor = Color.Black.copy(alpha = 0.14f),
                spotColor = Color.Black.copy(alpha = 0.14f)
            )
            .clip(outerShape)
            .background(
                if (profile == GlassProfile.FLAT || glass.reduceTransparency) baseSurface
                else baseSurface.copy(alpha = 0.94f),
                outerShape
            )
            .border(0.85.dp, colorScheme.outlineVariant.copy(alpha = 0.65f), outerShape)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = outerMarginH)
            .height(containerHeight)
            .then(surfaceModifier)
            .padding(outerPad)
            .testTag("clients_top_overview_card")
    ) {
        val innerW = maxWidth
        val expGap = OverviewBarMorphMath.EXPANDED_ROW_GAP_DP.dp
        val colGap = 5.dp
        val w3 = ((innerW - expGap * 2f) / 3f).coerceAtLeast(1.dp)
        val w2 = ((innerW - expGap) / 2f).coerceAtLeast(1.dp)
        val w5 = ((innerW - colGap * 4f) / 5f).coerceAtLeast(1.dp)
        val row1H = OverviewBarMorphMath.row1HeightDp(fontScale).dp
        val row2Y = row1H + expGap
        val row2H = OverviewBarMorphMath.row2HeightDp(fontScale).dp
        val colH = OverviewBarMorphMath.collapsedRowHeightDp(fontScale).dp
        val subtitleAlpha = OverviewBarMorphMath.subtitleAlpha(p)

        tiles.forEachIndexed { index, spec ->
            val startX: Dp
            val startY: Dp
            val startW: Dp
            val startH: Dp
            if (index < 3) {
                startX = (w3 + expGap) * index.toFloat()
                startY = 0.dp
                startW = w3
                startH = row1H
            } else {
                val r2 = index - 3
                startX = (w2 + expGap) * r2.toFloat()
                startY = row2Y
                startW = w2
                startH = row2H
            }
            val endX = (w5 + colGap) * index.toFloat()
            val endY = 0.dp

            val curX = lerp(startX, endX, sp)
            val curY = lerp(startY, endY, sp)
            val curW = lerp(startW, w5, sp)
            val curH = lerp(startH, colH, sp)

            MorphingOverviewTile(
                spec = spec,
                smoothProgress = sp,
                subtitleAlpha = subtitleAlpha,
                modifier = Modifier
                    .offset(x = curX, y = curY)
                    .width(curW)
                    .height(curH)
            )
        }
    }
}

@Composable
private fun MorphingOverviewTile(
    spec: OverviewTileSpec,
    smoothProgress: Float,
    subtitleAlpha: Float,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassSettings.current
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(lerp(16.dp, 13.dp, smoothProgress))
    val iconSize = lerp(17.dp, 14.dp, smoothProgress)
    val bgColor by animateColorAsState(
        targetValue = spec.containerColor,
        animationSpec = if (glass.reduceMotion) snap() else tween(160),
        label = "overview_bg_${spec.key}"
    )

    val clickMod = if (spec.onClick != null) {
        Modifier
            .pressBounce(interaction, enabled = !glass.reduceMotion, targetScale = 0.94f)
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = spec.contentColor),
                role = Role.Button,
                onClick = {
                    if (glass.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    spec.onClick.invoke()
                }
            )
    } else {
        Modifier
    }

    BoxWithConstraints(
        modifier = modifier
            .clip(shape)
            .background(bgColor, shape)
            .border(
                width = 0.65.dp,
                color = spec.contentColor.copy(alpha = 0.16f),
                shape = shape
            )
            .then(clickMod)
            .semantics {
                contentDescription = "${spec.expandedLabel}: ${spec.expandedValue}"
            }
            .testTag(spec.testTag),
        contentAlignment = Alignment.Center
    ) {
        val tileW = maxWidth
        val isCompactCell = smoothProgress >= 0.34f || tileW < 100.dp
        val isVeryNarrow = tileW < 64.dp
        val padH = lerp(8.dp, if (isVeryNarrow) 3.dp else 4.dp, smoothProgress)
        val padV = lerp(7.dp, 5.dp, smoothProgress)
        val baseExpandedValueSp = if (spec.key == "total" || spec.key == "profit") 14.sp else 18.sp
        val compactValueSp = if (isVeryNarrow) 10.5.sp else 12.sp
        val valueSize = lerp(baseExpandedValueSp, compactValueSp, smoothProgress)
        val labelSize = lerp(11.sp, if (isVeryNarrow) 8.5.sp else 9.5.sp, smoothProgress)
        val shownLabel = if (isCompactCell) spec.compactLabel else spec.expandedLabel
        val shownValue = if (isCompactCell) spec.compactValue else spec.expandedValue
        val showSubtitle = spec.subtitle != null && subtitleAlpha > 0.03f && !isCompactCell

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = padH, vertical = padV),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(
                lerp(2.dp, 1.dp, smoothProgress),
                Alignment.CenterVertically
            )
        ) {
            Icon(
                imageVector = spec.icon,
                contentDescription = null,
                tint = spec.contentColor,
                modifier = Modifier.size(iconSize)
            )
            RollingCounterText(
                text = shownValue,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = SpaceMonoFontFamily,
                    fontSize = valueSize,
                    lineHeight = lerp(if (spec.key == "total" || spec.key == "profit") 19.sp else 22.sp, 15.sp, smoothProgress),
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum",
                    letterSpacing = if (isVeryNarrow) (-0.6).sp else (-0.4).sp
                ),
                color = spec.contentColor,
                maxLines = 1
            )
            Text(
                text = shownLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = labelSize,
                    lineHeight = lerp(14.sp, 12.sp, smoothProgress),
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = if (isVeryNarrow) (-0.2).sp else 0.sp
                ),
                color = spec.contentColor.copy(alpha = 0.88f),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            if (showSubtitle) {
                Text(
                    text = spec.subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = SpaceMonoFontFamily,
                        fontSize = 9.5.sp,
                        lineHeight = 13.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = spec.contentColor.copy(alpha = 0.74f * subtitleAlpha),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.graphicsLayer { alpha = subtitleAlpha }
                )
            }
        }
    }
}
