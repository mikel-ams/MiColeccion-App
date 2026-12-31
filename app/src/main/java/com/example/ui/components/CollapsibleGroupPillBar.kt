package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.lerp as lerpFontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.lerp as lerpColor
import com.example.ui.theme.SpaceMonoFontFamily
import com.example.data.local.MediaStorageManager
import com.example.domain.model.CatalogGroup
import com.example.domain.model.Product
import com.example.ui.theme.GlassProfile
import com.example.ui.theme.LocalGlassSettings
import com.example.ui.theme.glassTopHighlight
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import kotlin.math.abs
import kotlin.math.roundToInt

@Immutable
data class GroupTabItem(
    val id: String?,
    val label: String,
    val count: Int,
    val testTag: String
)

@Immutable
data class GroupSelectionView(
    val activeRootId: String?,
    val activeSubgroupId: String?,
    val activeRootName: String?,
    val activeSubgroups: List<CatalogGroup>
)

@Immutable
data class GroupHierarchyIndex(
    val groupsById: Map<String, CatalogGroup>,
    val rootGroups: List<CatalogGroup>,
    val childrenByParent: Map<String, List<CatalogGroup>>,
    val recursiveCounts: Map<String, Int>,
    val totalCount: Int
) {
    fun resolveSelection(selectedGroupId: String?): GroupSelectionView {
        if (selectedGroupId == null || selectedGroupId !in groupsById) {
            return GroupSelectionView(
                activeRootId = null,
                activeSubgroupId = null,
                activeRootName = null,
                activeSubgroups = emptyList()
            )
        }
        val visited = mutableSetOf<String>()
        var current = groupsById[selectedGroupId]
        var root = current
        while (current != null && visited.add(current.id)) {
            val parentId = current.parentId
            val parent = if (parentId != null) groupsById[parentId] else null
            if (parent == null || parent.id in visited) {
                root = current
                break
            }
            current = parent
            root = parent
        }
        val resolvedRoot = root ?: return GroupSelectionView(null, null, null, emptyList())
        val isSubgroup = selectedGroupId != resolvedRoot.id
        val directChildrenOfSelected = childrenByParent[selectedGroupId].orEmpty()
        val activeParentForRow = if (isSubgroup && directChildrenOfSelected.isNotEmpty()) {
            groupsById[selectedGroupId]
        } else if (isSubgroup) {
            groupsById[groupsById[selectedGroupId]?.parentId] ?: resolvedRoot
        } else {
            resolvedRoot
        }
        val subgroupsRow = activeParentForRow?.let { childrenByParent[it.id].orEmpty() }.orEmpty()
        return GroupSelectionView(
            activeRootId = resolvedRoot.id,
            activeSubgroupId = if (isSubgroup) selectedGroupId else null,
            activeRootName = activeParentForRow?.name ?: resolvedRoot.name,
            activeSubgroups = subgroupsRow
        )
    }

    companion object {
        fun build(groups: List<CatalogGroup>, products: List<Product>): GroupHierarchyIndex {
            val sorted = groups.sortedWith(compareBy<CatalogGroup> { it.sortOrder }.thenBy { it.name.lowercase() })
            val byId = sorted.associateBy { it.id }
            val roots = sorted.filter { it.parentId == null || it.parentId !in byId || it.parentId == it.id }
            val children = sorted
                .filter { it.parentId != null && it.parentId in byId && it.parentId != it.id }
                .groupBy { it.parentId!! }

            val directCounts = mutableMapOf<String, Int>()
            products.forEach { product ->
                val gid = product.groupId
                if (gid != null && gid in byId) {
                    directCounts[gid] = (directCounts[gid] ?: 0) + 1
                }
            }

            // Iterative BFS per group with visited set prevents stack overflow or cycles.
            val recursive = mutableMapOf<String, Int>()
            sorted.forEach { group ->
                val seen = mutableSetOf(group.id)
                val queue = ArrayDeque<String>()
                queue.add(group.id)
                var sum = 0
                while (queue.isNotEmpty()) {
                    val curr = queue.removeFirst()
                    sum += directCounts[curr] ?: 0
                    children[curr]?.forEach { child ->
                        if (seen.add(child.id)) {
                            queue.add(child.id)
                        }
                    }
                }
                recursive[group.id] = sum
            }

            return GroupHierarchyIndex(
                groupsById = byId,
                rootGroups = roots,
                childrenByParent = children,
                recursiveCounts = recursive,
                totalCount = products.size
            )
        }
    }
}

/**
 * Pure math helpers driving the SINGLE continuous shared-content morph from expanded
 * fanned group cover cards (0f) into the compact translucent pill tab bar (1f).
 */
object GroupBarMorphMath {
    const val EXPANDED_BAR_HEIGHT_DP = 138f
    const val COLLAPSED_BAR_HEIGHT_DP = 44f
    const val COLLAPSED_TOUCH_HEIGHT_DP = 48f
    const val COLLAPSED_EDGE_ALPHA_MARGIN_DP = 16f

    fun collapseProgress(
        coversItemVisible: Boolean,
        coversItemOffset: Int,
        coversItemSize: Int,
        coversPassed: Boolean,
        hasActiveGroup: Boolean
    ): Float {
        if (hasActiveGroup) return 1f
        if (!coversItemVisible) return if (coversPassed) 1f else 0f
        if (coversItemSize <= 0) return 0f
        val hiddenPx = (-coversItemOffset).toFloat()
        val triggerDistance = (coversItemSize * 0.72f).coerceAtLeast(1f)
        return (hiddenPx / triggerDistance).coerceIn(0f, 1f)
    }

    fun smoothStep(t: Float): Float {
        val x = t.coerceIn(0f, 1f)
        return x * x * (3f - 2f * x)
    }

    fun coversScale(collapseProgress: Float): Float {
        val p = smoothStep(collapseProgress)
        return (1f - 0.16f * p).coerceIn(0.82f, 1f)
    }

    fun coversAlpha(collapseProgress: Float): Float {
        val p = collapseProgress.coerceIn(0f, 1f)
        val t = smoothStep((p / 0.58f).coerceIn(0f, 1f))
        return (1f - t).coerceIn(0f, 1f)
    }

    fun pillReveal(collapseProgress: Float): Float {
        val p = collapseProgress.coerceIn(0f, 1f)
        return smoothStep((p / 0.85f).coerceIn(0f, 1f))
    }

    fun capsuleChromeAlpha(collapseProgress: Float): Float {
        val p = collapseProgress.coerceIn(0f, 1f)
        return smoothStep(((p - 0.04f) / 0.72f).coerceIn(0f, 1f))
    }

    fun itemCardAlpha(collapseProgress: Float): Float {
        val p = collapseProgress.coerceIn(0f, 1f)
        val t = smoothStep((p / 0.68f).coerceIn(0f, 1f))
        return (1f - t).coerceIn(0f, 1f)
    }

    fun coverStackHeightDp(collapseProgress: Float): Float {
        val p = smoothStep(collapseProgress)
        return (78f * (1f - p)).coerceIn(0f, 78f)
    }

    fun barHeightDp(collapseProgress: Float): Float {
        val p = smoothStep(collapseProgress)
        return EXPANDED_BAR_HEIGHT_DP + (COLLAPSED_BAR_HEIGHT_DP - EXPANDED_BAR_HEIGHT_DP) * p
    }

    /**
     * Crisp transparent horizontal inset margin (no fade) keeping scrolled tabs safely
     * away from the rounded capsule edge when collapsed.
     */
    fun edgeAlphaMarginDp(collapseProgress: Float): Float {
        return COLLAPSED_EDGE_ALPHA_MARGIN_DP * smoothStep(collapseProgress)
    }

    /**
     * Concentric capsule corner radius matching the outer pill curvature (CircleShape = barHeight / 2)
     * as the bar morphs into its compact 44dp height.
     */
    fun alphaClipCornerDp(collapseProgress: Float): Float {
        val p = smoothStep(collapseProgress)
        return (COLLAPSED_BAR_HEIGHT_DP / 2f) * p
    }
}

/**
 * Single continuous shared-content groups bar:
 * - At progress = 0f: renders the expanded fanned group cover cards.
 * - As progress moves 0f -> 1f: the EXACT same container, group cards, titles, and
 *   circular count badges morph smoothly in height, width, padding, opacity, and corner
 *   radius into a unified floating frosted pill tab bar with a sliding active highlight.
 * - When a group with subgroups is selected, a compact secondary pill row glides open below.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun UnifiedMorphingGroupBar(
    hierarchy: GroupHierarchyIndex,
    products: List<Product>,
    mediaStorage: MediaStorageManager,
    selectedGroupId: String?,
    collapseProgress: Float,
    onSelectGroup: (String?) -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null
) {
    if (hierarchy.rootGroups.isEmpty()) return
    val p = collapseProgress.coerceIn(0f, 1f)
    val sp = GroupBarMorphMath.smoothStep(p)
    val glass = LocalGlassSettings.current
    val haptics = LocalHapticFeedback.current
    val colorScheme = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val scrollState = rememberScrollState()
    val boundsByKey = remember { mutableStateMapOf<String, TabBounds>() }
    val emptyShape = MaterialShapes.Cookie9Sided.toShape()

    val selection = remember(hierarchy, selectedGroupId) {
        hierarchy.resolveSelection(selectedGroupId)
    }
    val activeRootKey: String? = selection.activeRootId
    val selectedKey = activeRootKey ?: "__ALL__"
    val targetBounds = boundsByKey[selectedKey]

    val productsByRoot = remember(products, hierarchy) {
        val map = mutableMapOf<String, MutableList<Product>>()
        products.forEach { product ->
            val gid = product.groupId ?: return@forEach
            val root = hierarchy.resolveSelection(gid).activeRootId ?: return@forEach
            map.getOrPut(root) { mutableListOf() }.add(product)
        }
        map
    }

    val capsuleAlpha = GroupBarMorphMath.capsuleChromeAlpha(p)
    val cardAlpha = GroupBarMorphMath.itemCardAlpha(p)
    val coverAlpha = GroupBarMorphMath.coversAlpha(p)
    val coverHeight = GroupBarMorphMath.coverStackHeightDp(p).dp
    val barHeight = GroupBarMorphMath.barHeightDp(p).dp
    val touchHeight = maxOf(barHeight, GroupBarMorphMath.COLLAPSED_TOUCH_HEIGHT_DP.dp)
    val alphaClipCorner = GroupBarMorphMath.alphaClipCornerDp(p).dp
    val outerHorizontalPad = lerp(0.dp, 12.dp, sp)
    val rowContentPadH = lerp(16.dp, 12.dp, sp)
    val itemSpacing = lerp(12.dp, 2.dp, sp)
    val allReveal = GroupBarMorphMath.pillReveal(p)
    val profile = glass.effectiveProfile
    val baseSurface = colorScheme.surfaceContainerHigh
    val tintAlpha = when (profile) {
        GlassProfile.LIQUID -> if (glass.isDark) 0.56f else 0.62f
        GlassProfile.FROSTED -> if (glass.isDark) 0.72f else 0.78f
        GlassProfile.FLAT -> 1.0f
    } * capsuleAlpha
    val blurDp = (profile.navBlurDp * 0.85f * capsuleAlpha).dp
    val saturationFilter = remember(profile) {
        FrostedBlurTokens.liquidSaturationFilter(if (profile == GlassProfile.LIQUID) 1.58f else 1.28f)
    }
    val hazeStyle = remember(baseSurface, tintAlpha, blurDp, glass.isDark, saturationFilter) {
        HazeBlurStyle {
            blurEnabled(blurDp > 0.5.dp)
            blurRadius(blurDp)
            backgroundColor(baseSurface)
            colorEffects(
                listOf(
                    HazeColorEffect.colorFilter(saturationFilter),
                    HazeColorEffect.tint(baseSurface.copy(alpha = tintAlpha))
                )
            )
            fallbackColorEffect(
                HazeColorEffect.tint(baseSurface.copy(alpha = (0.96f * capsuleAlpha).coerceIn(0f, 1f)))
            )
            noiseFactor(FrostedBlurTokens.noiseFactor(!glass.isDark))
        }
    }

    val capsuleSurfaceMod = if (capsuleAlpha <= 0.02f) {
        Modifier
    } else if (glass.useGlassEffect && !glass.reduceTransparency && hazeState != null) {
        Modifier
            .shadow(
                elevation = (if (glass.isDark) 10.dp else 6.dp) * capsuleAlpha,
                shape = CircleShape,
                ambientColor = Color.Black.copy(alpha = 0.22f * capsuleAlpha),
                spotColor = Color.Black.copy(alpha = 0.22f * capsuleAlpha)
            )
            .clip(CircleShape)
            .hazeBlur(input = HazeInput.Sources(hazeState), style = hazeStyle)
            .border(
                width = if (profile == GlassProfile.LIQUID) 1.dp else 0.85.dp,
                brush = if (!glass.useRimHighlight) {
                    SolidColor(colorScheme.outlineVariant.copy(alpha = 0.7f * capsuleAlpha))
                } else {
                    Brush.verticalGradient(
                        listOf(
                            (if (glass.isDark) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.68f))
                                .copy(alpha = (if (glass.isDark) 0.22f else 0.68f) * capsuleAlpha),
                            colorScheme.outlineVariant.copy(alpha = 0.35f * capsuleAlpha)
                        )
                    )
                },
                shape = CircleShape
            )
            .glassTopHighlight(
                shape = CircleShape,
                strokeWidth = 1.dp,
                intensity = (if (glass.isDark) 0.55f else 0.85f) * capsuleAlpha
            )
    } else {
        Modifier
            .shadow(
                elevation = 5.dp * capsuleAlpha,
                shape = CircleShape,
                ambientColor = Color.Black.copy(alpha = 0.18f * capsuleAlpha),
                spotColor = Color.Black.copy(alpha = 0.18f * capsuleAlpha)
            )
            .clip(CircleShape)
            .background(
                baseSurface.copy(alpha = if (profile == GlassProfile.FLAT || glass.reduceTransparency) capsuleAlpha else 0.94f * capsuleAlpha),
                CircleShape
            )
            .border(0.9.dp, colorScheme.outlineVariant.copy(alpha = 0.8f * capsuleAlpha), CircleShape)
    }

    LaunchedEffect(selectedKey, targetBounds?.leftPx, targetBounds?.widthPx, scrollState.viewportSize, p > 0.7f) {
        if (p < 0.7f) return@LaunchedEffect
        val bounds = targetBounds ?: return@LaunchedEffect
        val viewport = scrollState.viewportSize
        if (viewport <= 0) return@LaunchedEffect
        val desired = (bounds.leftPx + bounds.widthPx / 2 - viewport / 2)
            .coerceIn(0, scrollState.maxValue)
        if (glass.reduceMotion) {
            scrollState.scrollTo(desired)
        } else {
            scrollState.animateScrollTo(desired, GelMotion.smooth())
        }
    }

    val springIndicatorX by animateFloatAsState(
        targetValue = targetBounds?.leftPx?.toFloat() ?: 0f,
        animationSpec = if (glass.reduceMotion || targetBounds == null) snap() else GelMotion.snappy(),
        label = "unified_pill_indicator_x"
    )
    val springIndicatorWidth by animateDpAsState(
        targetValue = with(density) { (targetBounds?.widthPx ?: 0).toDp() },
        animationSpec = if (glass.reduceMotion || targetBounds == null) snap() else GelMotion.snappy(),
        label = "unified_pill_indicator_w"
    )
    // Lock indicator directly to live layout bounds during scroll morphing so it never lags behind.
    val indicatorX = if (p < 0.92f && targetBounds != null) targetBounds.leftPx.toFloat() else springIndicatorX
    val indicatorWidth = if (p < 0.92f && targetBounds != null) {
        with(density) { targetBounds.widthPx.toDp() }
    } else {
        springIndicatorWidth
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = outerHorizontalPad),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(touchHeight)
                .testTag("collapsible_group_pill_bar"),
            contentAlignment = Alignment.Center
        ) {
            // Full-width visual capsule chrome stays compact at 44dp when collapsed.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(barHeight)
                    .then(capsuleSurfaceMod)
            )
            // Concentric curved alpha fade following the exact outer CircleShape capsule border.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(barHeight)
                    .clip(RoundedCornerShape(alphaClipCorner))
                    .graphicsLayer {
                        if (sp > 0.02f) {
                            compositingStrategy = CompositingStrategy.Offscreen
                        }
                    }
                    .drawWithContent {
                        drawContent()
                        if (sp > 0.02f && size.width > 4f && size.height > 4f) {
                            val w = size.width
                            val h = size.height
                            val r = (h / 2f).coerceAtMost(w / 2f)
                            val core = 0.68f
                            val mid = 0.86f
                            val midAlpha = 0.45f * sp
                            val edgeAlpha = 1f * sp
                            // Left semicircle radial alpha fade (exact concentric arc).
                            drawRect(
                                brush = Brush.radialGradient(
                                    colorStops = arrayOf(
                                        0f to Color.Transparent,
                                        core to Color.Transparent,
                                        mid to Color.Black.copy(alpha = midAlpha),
                                        1f to Color.Black.copy(alpha = edgeAlpha)
                                    ),
                                    center = Offset(r, r),
                                    radius = r
                                ),
                                topLeft = Offset.Zero,
                                size = Size(r, h),
                                blendMode = BlendMode.DstOut
                            )
                            // Right semicircle radial alpha fade (exact concentric arc).
                            drawRect(
                                brush = Brush.radialGradient(
                                    colorStops = arrayOf(
                                        0f to Color.Transparent,
                                        core to Color.Transparent,
                                        mid to Color.Black.copy(alpha = midAlpha),
                                        1f to Color.Black.copy(alpha = edgeAlpha)
                                    ),
                                    center = Offset(w - r, r),
                                    radius = r
                                ),
                                topLeft = Offset(w - r, 0f),
                                size = Size(r, h),
                                blendMode = BlendMode.DstOut
                            )
                            // Seamless top & bottom edge feather connecting both arcs (C1 continuous).
                            if (w > r * 2f) {
                                val edgeBand = (r * (1f - core)).coerceAtLeast(1f)
                                val spanW = w - r * 2f
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        colorStops = arrayOf(
                                            0f to Color.Black.copy(alpha = edgeAlpha),
                                            0.44f to Color.Black.copy(alpha = midAlpha),
                                            1f to Color.Transparent
                                        ),
                                        startY = 0f,
                                        endY = edgeBand
                                    ),
                                    topLeft = Offset(r, 0f),
                                    size = Size(spanW, edgeBand),
                                    blendMode = BlendMode.DstOut
                                )
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        colorStops = arrayOf(
                                            0f to Color.Transparent,
                                            0.56f to Color.Black.copy(alpha = midAlpha),
                                            1f to Color.Black.copy(alpha = edgeAlpha)
                                        ),
                                        startY = h - edgeBand,
                                        endY = h
                                    ),
                                    topLeft = Offset(r, h - edgeBand),
                                    size = Size(spanW, edgeBand),
                                    blendMode = BlendMode.DstOut
                                )
                            }
                        }
                    }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight()
                        .horizontalScroll(scrollState)
                        .padding(horizontal = rowContentPadH),
                    contentAlignment = Alignment.CenterStart
                ) {
                    // Sliding inner active pill stays centered inside the 44dp visual capsule.
                    if (allReveal > 0.02f && targetBounds != null && targetBounds.widthPx > 0) {
                        Box(
                            modifier = Modifier
                                .offset { IntOffset(indicatorX.roundToInt(), 0) }
                                .width(indicatorWidth)
                                .height((barHeight - 8.dp).coerceAtLeast(32.dp))
                                .graphicsLayer { alpha = allReveal }
                                .clip(CircleShape)
                                .background(
                                    color = colorScheme.primary.copy(
                                        alpha = if (glass.isDark) 0.24f else 0.13f
                                    )
                                )
                                .border(
                                    width = if (glass.isDark) 0.75.dp else 0.6.dp,
                                    color = colorScheme.primary.copy(alpha = if (glass.isDark) 0.34f else 0.18f),
                                    shape = CircleShape
                                )
                        )
                    }

                Row(
                    modifier = Modifier
                        .fillMaxHeight()
                        .selectableGroup(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Start
                ) {
                    // "Todos" tab stays composed with 0px layout width at p=0 and glides smoothly
                    // open from the very first pixel of scroll, pushing siblings with zero jump.
                    run {
                        val isAllSelected = activeRootKey == null
                        val allInteraction = remember { MutableInteractionSource() }
                        val allLabelColor by animateColorAsState(
                            targetValue = if (isAllSelected) colorScheme.primary else colorScheme.onSurface.copy(alpha = 0.86f),
                            animationSpec = if (glass.reduceMotion) snap() else tween(150),
                            label = "unified_all_fg"
                        )
                        val allBadgeBg by animateColorAsState(
                            targetValue = if (isAllSelected) colorScheme.primary else colorScheme.surfaceContainerHighest,
                            animationSpec = if (glass.reduceMotion) snap() else tween(160),
                            label = "unified_all_badge_bg"
                        )
                        val allBadgeFg by animateColorAsState(
                            targetValue = if (isAllSelected) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                            animationSpec = if (glass.reduceMotion) snap() else tween(160),
                            label = "unified_all_badge_fg"
                        )
                        val allSemanticsMod = if (allReveal < 0.1f) {
                            Modifier.clearAndSetSemantics {}
                        } else {
                            Modifier
                                .testTag("group_pill_all")
                                .semantics {
                                    contentDescription = "Todos, ${hierarchy.totalCount} productos"
                                }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .layout { measurable, constraints ->
                                    val placeable = measurable.measure(
                                        constraints.copy(minWidth = 0, maxWidth = Constraints.Infinity)
                                    )
                                    val animatedWidth = (placeable.width * allReveal).roundToInt().coerceAtLeast(0)
                                    layout(animatedWidth, placeable.height) {
                                        if (animatedWidth > 0) {
                                            placeable.placeRelativeWithLayer(
                                                x = animatedWidth - placeable.width,
                                                y = 0
                                            ) {
                                                alpha = allReveal
                                                val sc = 0.88f + 0.12f * allReveal
                                                scaleX = sc
                                                scaleY = sc
                                                transformOrigin = TransformOrigin(0.5f, 0.5f)
                                            }
                                        }
                                    }
                                }
                                .onGloballyPositioned { coords ->
                                    if (allReveal > 0.04f && coords.size.width > 0) {
                                        val left = coords.positionInParent().x.roundToInt()
                                        val w = coords.size.width
                                        val prev = boundsByKey["__ALL__"]
                                        if (prev == null || prev.leftPx != left || prev.widthPx != w) {
                                            boundsByKey["__ALL__"] = TabBounds(left, w)
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .fillMaxHeight()
                                    .widthIn(min = 48.dp)
                                    .pressBounce(allInteraction, enabled = !glass.reduceMotion && allReveal > 0.35f, targetScale = 0.94f)
                                    .clip(CircleShape)
                                    .then(allSemanticsMod)
                                    .selectable(
                                        selected = isAllSelected,
                                        enabled = allReveal > 0.35f,
                                        role = Role.Tab,
                                        interactionSource = allInteraction,
                                        indication = ripple(color = colorScheme.primary),
                                        onClick = {
                                            if (glass.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSelectGroup(null)
                                        }
                                    )
                                    .padding(horizontal = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "Todos",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (isAllSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = allLabelColor,
                                    maxLines = 1
                                )
                                if (hierarchy.totalCount > 0) {
                                    Spacer(Modifier.width(6.dp))
                                    GroupCountPill(
                                        count = hierarchy.totalCount,
                                        bg = allBadgeBg,
                                        fg = allBadgeFg,
                                        selected = isAllSelected,
                                        compact = false
                                    )
                                }
                            }
                        }
                        if (allReveal > 0.001f) {
                            Spacer(Modifier.width(itemSpacing * allReveal))
                        }
                    }

                    // Each group item is a SINGLE shared node morphing smoothly from cover card -> pill tab.
                    hierarchy.rootGroups.forEachIndexed { index, group ->
                        if (index > 0) {
                            Spacer(Modifier.width(itemSpacing))
                        }
                        val isSelected = activeRootKey == group.id
                        val count = hierarchy.recursiveCounts[group.id] ?: 0
                        val covers = productsByRoot[group.id].orEmpty()
                        val interaction = remember { MutableInteractionSource() }
                        val itemShape = RoundedCornerShape(lerp(26.dp, 24.dp, sp))
                        val itemCardBg = colorScheme.surfaceContainerHigh.copy(alpha = cardAlpha)
                        val itemCardBorder = colorScheme.outlineVariant.copy(alpha = 0.7f * cardAlpha)
                        val itemBorderWidth = lerp(1.dp, 0.dp, sp)
                        val itemPadH = lerp(12.dp, 13.dp, sp)
                        val itemPadV = lerp(10.dp, 0.dp, sp)
                        val pillT = GroupBarMorphMath.smoothStep((p / 0.80f).coerceIn(0f, 1f))
                        val labelColor = lerpColor(
                            colorScheme.onSurface,
                            if (isSelected) colorScheme.primary else colorScheme.onSurface.copy(alpha = 0.86f),
                            pillT
                        )
                        val badgeBg = lerpColor(
                            colorScheme.secondaryContainer,
                            if (isSelected) colorScheme.primary else colorScheme.surfaceContainerHighest,
                            pillT
                        )
                        val badgeFg = lerpColor(
                            colorScheme.onSecondaryContainer,
                            if (isSelected) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                            pillT
                        )
                        val minCardWidth = lerp(150.dp, 48.dp, sp)
                        val maxCardWidth = lerp(150.dp, 220.dp, sp)
                        val labelFontSize = lerp(14.sp, 13.sp, sp)
                        val labelFontWeight = lerpFontWeight(
                            FontWeight.SemiBold,
                            if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            pillT
                        )
                        val coverSpacerHeight = lerp(8.dp, 0.dp, sp)
                        val borderMod = if (cardAlpha > 0.01f && itemBorderWidth > 0.02.dp) {
                            Modifier.border(itemBorderWidth, itemCardBorder, itemShape)
                        } else {
                            Modifier
                        }

                        Column(
                            modifier = Modifier
                                .onGloballyPositioned { coords ->
                                    val left = coords.positionInParent().x.roundToInt()
                                    val w = coords.size.width
                                    val prev = boundsByKey[group.id]
                                    if (prev == null || prev.leftPx != left || prev.widthPx != w) {
                                        boundsByKey[group.id] = TabBounds(left, w)
                                    }
                                }
                                .widthIn(min = minCardWidth, max = maxCardWidth)
                                .fillMaxHeight()
                                .pressBounce(interaction, enabled = !glass.reduceMotion, targetScale = 0.95f)
                                .clip(itemShape)
                                .background(itemCardBg, itemShape)
                                .then(borderMod)
                                .testTag("group_pill_${group.id}")
                                .semantics {
                                    contentDescription = if (count > 0) "${group.name}, $count productos" else group.name
                                }
                                .selectable(
                                    selected = isSelected,
                                    role = Role.Tab,
                                    interactionSource = interaction,
                                    indication = ripple(color = colorScheme.primary),
                                    onClick = {
                                        if (glass.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (selectedGroupId == group.id) onSelectGroup(null) else onSelectGroup(group.id)
                                    }
                                )
                                .padding(horizontal = itemPadH, vertical = itemPadV),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (coverHeight > 0.1.dp || coverSpacerHeight > 0.1.dp) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(coverHeight)
                                        .graphicsLayer {
                                            alpha = coverAlpha
                                            val sc = GroupBarMorphMath.coversScale(p)
                                            scaleX = sc
                                            scaleY = sc
                                            transformOrigin = TransformOrigin(0.5f, 0.2f)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (covers.isEmpty()) {
                                        Box(
                                            modifier = Modifier
                                                .size(58.dp)
                                                .clip(emptyShape)
                                                .background(colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = group.name.take(1).uppercase(),
                                                style = MaterialTheme.typography.headlineSmall,
                                                color = colorScheme.onPrimaryContainer
                                            )
                                        }
                                    } else {
                                        val stack = covers.take(3).reversed()
                                        val stackCount = stack.size
                                        stack.forEachIndexed { idx, product ->
                                            val relative = idx - (stackCount - 1) / 2f
                                            val spread = 1f - sp * 0.72f
                                            val rotation = relative * 7.5f * spread
                                            val xOffsetPx = with(density) { (relative * 20f * spread).dp.toPx() }
                                            val yOffsetPx = with(density) { (abs(relative) * 4f * spread).dp.toPx() }
                                            ProductCoverImage(
                                                relativePath = product.coverImagePath,
                                                contentDescription = "",
                                                mediaStorage = mediaStorage,
                                                modifier = Modifier
                                                    .graphicsLayer {
                                                        translationX = xOffsetPx
                                                        translationY = yOffsetPx
                                                        rotationZ = rotation
                                                    }
                                                    .size(64.dp)
                                                    .shadow(if (idx == stackCount - 1) 4.dp else 1.dp, RoundedCornerShape(16.dp))
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .border(
                                                        width = 1.5.dp,
                                                        color = colorScheme.surfaceContainerHigh,
                                                        shape = RoundedCornerShape(16.dp)
                                                    )
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(coverSpacerHeight))
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(lerp(6.dp, 5.dp, sp))
                            ) {
                                Text(
                                    text = group.name,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontSize = labelFontSize,
                                        lineHeight = lerp(18.sp, 16.sp, sp),
                                        fontWeight = labelFontWeight
                                    ),
                                    color = labelColor,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                val zeroFade = if (count > 0) 1f else (1f - sp).coerceIn(0f, 1f)
                                if (count > 0 || zeroFade > 0.04f) {
                                    Box(
                                        modifier = Modifier.graphicsLayer {
                                            alpha = zeroFade
                                            val s = 0.72f + 0.28f * zeroFade
                                            scaleX = s
                                            scaleY = s
                                        }
                                    ) {
                                        GroupCountPill(
                                            count = count,
                                            bg = badgeBg,
                                            fg = badgeFg,
                                            selected = isSelected && pillT > 0.5f,
                                            compact = false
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

        // Contextual compact subgroups row directly beneath the single morphing bar.
        val showSubgroups = selection.activeRootId != null && selection.activeSubgroups.isNotEmpty() && p > 0.65f
        AnimatedVisibility(
            visible = showSubgroups,
            enter = if (glass.reduceMotion) fadeIn(snap())
            else expandVertically(GelMotion.smooth()) + fadeIn(tween(180)),
            exit = if (glass.reduceMotion) fadeOut(snap())
            else shrinkVertically(GelMotion.smooth()) + fadeOut(tween(120))
        ) {
            val subTabs = remember(selection, hierarchy) {
                val parentId = selection.activeSubgroups.firstOrNull()?.parentId ?: selection.activeRootId
                buildList {
                    if (parentId != null) {
                        add(
                            GroupTabItem(
                                id = parentId,
                                label = "Todo en ${selection.activeRootName ?: "grupo"}",
                                count = hierarchy.recursiveCounts[parentId] ?: 0,
                                testTag = "subgroup_pill_all"
                            )
                        )
                    }
                    selection.activeSubgroups.forEach { sub ->
                        add(
                            GroupTabItem(
                                id = sub.id,
                                label = sub.name,
                                count = hierarchy.recursiveCounts[sub.id] ?: 0,
                                testTag = "subgroup_pill_${sub.id}"
                            )
                        )
                    }
                }
            }
            val subActiveId = when {
                selection.activeSubgroupId != null && subTabs.any { it.id == selection.activeSubgroupId } ->
                    selection.activeSubgroupId
                else -> subTabs.firstOrNull()?.id
            }

            SlidingUnifiedPillStrip(
                tabs = subTabs,
                activeId = subActiveId,
                onTabClick = { clickedId ->
                    val parentId = selection.activeSubgroups.firstOrNull()?.parentId ?: selection.activeRootId
                    if (clickedId == parentId) {
                        onSelectGroup(parentId)
                    } else if (clickedId == selectedGroupId && parentId != null) {
                        onSelectGroup(parentId)
                    } else {
                        onSelectGroup(clickedId)
                    }
                },
                hazeState = hazeState,
                compact = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("collapsible_subgroup_pill_bar")
            )
        }
    }
}

@Composable
private fun GroupCountPill(
    count: Int,
    bg: Color,
    fg: Color,
    selected: Boolean,
    compact: Boolean
) {
    val glass = LocalGlassSettings.current
    val badgeScale = remember { Animatable(1f) }
    LaunchedEffect(selected, count, glass.reduceMotion) {
        if (selected && !glass.reduceMotion) {
            badgeScale.snapTo(0.84f)
            badgeScale.animateTo(1f, GelMotion.bouncy())
        } else {
            badgeScale.snapTo(1f)
        }
    }
    Box(
        modifier = Modifier
            .graphicsLayer {
                scaleX = badgeScale.value
                scaleY = badgeScale.value
            }
            .height(if (compact) 18.dp else 20.dp)
            .widthIn(min = if (compact) 18.dp else 20.dp)
            .clip(CircleShape)
            .background(bg)
            .padding(horizontal = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = count,
            transitionSpec = {
                if (glass.reduceMotion) fadeIn(snap()) togetherWith fadeOut(snap())
                else (slideInVertically(GelMotion.snappy()) { it / 2 } + fadeIn(tween(120))) togetherWith
                    (slideOutVertically(tween(90)) { -it / 2 } + fadeOut(tween(90)))
            },
            label = "group_count_roll"
        ) { value ->
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = SpaceMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = fg,
                maxLines = 1
            )
        }
    }
}

private data class TabBounds(val leftPx: Int, val widthPx: Int)

@Composable
private fun SlidingUnifiedPillStrip(
    tabs: List<GroupTabItem>,
    activeId: String?,
    onTabClick: (String?) -> Unit,
    hazeState: HazeState?,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    if (tabs.isEmpty()) return
    val glass = LocalGlassSettings.current
    val haptics = LocalHapticFeedback.current
    val colorScheme = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val scrollState = rememberScrollState()
    val boundsByKey = remember { mutableStateMapOf<String, TabBounds>() }

    val selectedKey = activeId ?: "__ALL__"
    val targetBounds = boundsByKey[selectedKey]

    val profile = glass.effectiveProfile
    val baseSurface = colorScheme.surfaceContainerHigh
    val tintAlpha = when (profile) {
        GlassProfile.LIQUID -> if (glass.isDark) 0.56f else 0.62f
        GlassProfile.FROSTED -> if (glass.isDark) 0.72f else 0.78f
        GlassProfile.FLAT -> 1.0f
    }
    val blurDp = if (compact) (profile.navBlurDp * 0.7f).dp else (profile.navBlurDp * 0.85f).dp
    val saturationFilter = remember(profile) {
        FrostedBlurTokens.liquidSaturationFilter(if (profile == GlassProfile.LIQUID) 1.58f else 1.28f)
    }
    val hazeStyle = remember(baseSurface, tintAlpha, blurDp, glass.isDark, saturationFilter) {
        HazeBlurStyle {
            blurEnabled(blurDp > 0.dp)
            blurRadius(blurDp)
            backgroundColor(baseSurface)
            colorEffects(
                listOf(
                    HazeColorEffect.colorFilter(saturationFilter),
                    HazeColorEffect.tint(baseSurface.copy(alpha = tintAlpha))
                )
            )
            fallbackColorEffect(
                HazeColorEffect.tint(baseSurface.copy(alpha = 0.96f))
            )
            noiseFactor(FrostedBlurTokens.noiseFactor(!glass.isDark))
        }
    }

    val containerModifier = if (glass.useGlassEffect && !glass.reduceTransparency && hazeState != null) {
        Modifier
            .clip(CircleShape)
            .hazeBlur(input = HazeInput.Sources(hazeState), style = hazeStyle)
            .border(
                width = if (profile == GlassProfile.LIQUID) 1.dp else 0.85.dp,
                brush = if (!glass.useRimHighlight) {
                    SolidColor(colorScheme.outlineVariant.copy(alpha = 0.7f))
                } else {
                    Brush.verticalGradient(
                        listOf(
                            if (glass.isDark) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.68f),
                            colorScheme.outlineVariant.copy(alpha = 0.35f)
                        )
                    )
                },
                shape = CircleShape
            )
            .glassTopHighlight(
                shape = CircleShape,
                strokeWidth = 1.dp,
                intensity = if (glass.isDark) 0.55f else 0.85f
            )
    } else {
        Modifier
            .clip(CircleShape)
            .background(
                if (profile == GlassProfile.FLAT || glass.reduceTransparency) baseSurface
                else baseSurface.copy(alpha = 0.94f),
                CircleShape
            )
            .border(0.9.dp, colorScheme.outlineVariant.copy(alpha = 0.8f), CircleShape)
    }

    LaunchedEffect(selectedKey, targetBounds?.leftPx, targetBounds?.widthPx, scrollState.viewportSize) {
        val bounds = targetBounds ?: return@LaunchedEffect
        val viewport = scrollState.viewportSize
        if (viewport <= 0) return@LaunchedEffect
        val desired = (bounds.leftPx + bounds.widthPx / 2 - viewport / 2)
            .coerceIn(0, scrollState.maxValue)
        if (glass.reduceMotion) scrollState.scrollTo(desired) else scrollState.animateScrollTo(desired, GelMotion.smooth())
    }

    val indicatorX by animateFloatAsState(
        targetValue = targetBounds?.leftPx?.toFloat() ?: 0f,
        animationSpec = if (glass.reduceMotion || targetBounds == null) snap() else GelMotion.snappy(),
        label = "sub_pill_indicator_x"
    )
    val indicatorWidth by animateDpAsState(
        targetValue = with(density) { (targetBounds?.widthPx ?: 0).toDp() },
        animationSpec = if (glass.reduceMotion || targetBounds == null) snap() else GelMotion.snappy(),
        label = "sub_pill_indicator_w"
    )

    val outerHeight = if (compact) 48.dp else 50.dp
    val pillInnerVPad = if (compact) 5.dp else 4.dp

    Box(
        modifier = modifier
            .shadow(
                elevation = if (glass.isDark) 10.dp else 6.dp,
                shape = CircleShape,
                ambientColor = Color.Black.copy(alpha = if (compact) 0.16f else 0.24f),
                spotColor = Color.Black.copy(alpha = if (compact) 0.16f else 0.24f)
            )
            .then(containerModifier)
            .heightIn(min = outerHeight)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(outerHeight)
                .horizontalScroll(scrollState)
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            if (targetBounds != null && targetBounds.widthPx > 0) {
                Box(
                    modifier = Modifier
                        .offset { IntOffset(indicatorX.roundToInt(), 0) }
                        .width(indicatorWidth)
                        .fillMaxHeight()
                        .padding(vertical = pillInnerVPad)
                        .clip(CircleShape)
                        .background(
                            color = colorScheme.primary.copy(
                                alpha = if (glass.isDark) 0.24f else 0.13f
                            )
                        )
                        .border(
                            width = if (glass.isDark) 0.75.dp else 0.6.dp,
                            color = colorScheme.primary.copy(alpha = if (glass.isDark) 0.34f else 0.18f),
                            shape = CircleShape
                        )
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxHeight()
                    .selectableGroup(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                tabs.forEach { tab ->
                    val tabKey = tab.id ?: "__ALL__"
                    val isSelected = tabKey == selectedKey
                    val interaction = remember { MutableInteractionSource() }
                    val labelColor by animateColorAsState(
                        targetValue = if (isSelected) colorScheme.primary else colorScheme.onSurface.copy(alpha = 0.86f),
                        animationSpec = if (glass.reduceMotion) snap() else tween(150),
                        label = "sub_tab_fg"
                    )
                    val badgeBg by animateColorAsState(
                        targetValue = if (isSelected) colorScheme.primary else colorScheme.surfaceContainerHighest,
                        animationSpec = if (glass.reduceMotion) snap() else tween(160),
                        label = "sub_tab_badge_bg"
                    )
                    val badgeFg by animateColorAsState(
                        targetValue = if (isSelected) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                        animationSpec = if (glass.reduceMotion) snap() else tween(160),
                        label = "sub_tab_badge_fg"
                    )

                    Row(
                        modifier = Modifier
                            .onGloballyPositioned { coords ->
                                val left = coords.positionInParent().x.roundToInt()
                                val w = coords.size.width
                                val prev = boundsByKey[tabKey]
                                if (prev == null || prev.leftPx != left || prev.widthPx != w) {
                                    boundsByKey[tabKey] = TabBounds(left, w)
                                }
                            }
                            .fillMaxHeight()
                            .widthIn(min = 48.dp)
                            .pressBounce(interaction, enabled = !glass.reduceMotion, targetScale = 0.94f)
                            .clip(CircleShape)
                            .testTag(tab.testTag)
                            .semantics {
                                contentDescription = if (tab.count > 0) "${tab.label}, ${tab.count} productos" else tab.label
                            }
                            .selectable(
                                selected = isSelected,
                                role = Role.Tab,
                                interactionSource = interaction,
                                indication = ripple(color = colorScheme.primary),
                                onClick = {
                                    if (glass.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onTabClick(tab.id)
                                }
                            )
                            .padding(horizontal = if (compact) 11.dp else 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = tab.label,
                            style = (if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge).copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = labelColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (tab.count > 0) {
                            Spacer(Modifier.width(6.dp))
                            GroupCountPill(
                                count = tab.count,
                                bg = badgeBg,
                                fg = badgeFg,
                                selected = isSelected,
                                compact = compact
                            )
                        }
                    }
                }
            }
        }
    }
}
