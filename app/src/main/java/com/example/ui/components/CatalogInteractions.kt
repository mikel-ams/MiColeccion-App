package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.example.data.local.MediaStorageManager
import com.example.domain.model.CatalogGroup
import com.example.domain.model.Product
import com.example.ui.theme.LocalGlassSettings
import com.example.ui.theme.glassTopHighlight
import kotlin.math.abs

/**
 * Progressive tonal swipe actions for active client rows:
 * right swipe opens payment dialog, left swipe opens WhatsApp.
 * Triggers a single haptic click when crossing the activation threshold.
 */
@Composable
internal fun SwipeActions(
    payment: () -> Unit,
    contact: () -> Unit,
    content: @Composable () -> Unit
) {
    var drag by remember { mutableFloatStateOf(0f) }
    var crossedThreshold by remember { mutableStateOf(false) }
    val limit = with(LocalDensity.current) { 88.dp.toPx() }
    val pay by rememberUpdatedState(payment)
    val chat by rememberUpdatedState(contact)
    val haptics = LocalHapticFeedback.current
    val glass = LocalGlassSettings.current

    val offset by animateFloatAsState(
        targetValue = drag,
        animationSpec = if (drag != 0f || glass.reduceMotion) snap() else GelMotion.snappy(),
        label = "swipe_actions_offset"
    )
    val isPaymentSide = offset >= 0f
    val pastThreshold = abs(offset) >= limit
    val iconScale by animateFloatAsState(
        targetValue = if (pastThreshold) 1.18f else 0.92f,
        animationSpec = if (glass.reduceMotion) snap() else GelMotion.bouncy(),
        label = "swipe_icon_scale"
    )
    val bgColor by animateColorAsState(
        targetValue = when {
            isPaymentSide && pastThreshold -> MaterialTheme.colorScheme.primaryContainer
            !isPaymentSide && pastThreshold -> MaterialTheme.colorScheme.tertiaryContainer
            else -> MaterialTheme.colorScheme.surfaceContainerHighest
        },
        animationSpec = if (glass.reduceMotion) snap() else tween(140),
        label = "swipe_bg_color"
    )
    val fgColor = when {
        isPaymentSide && pastThreshold -> MaterialTheme.colorScheme.onPrimaryContainer
        !isPaymentSide && pastThreshold -> MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .pointerInput(limit, glass.hapticsEnabled) {
                detectHorizontalDragGestures(
                    onDragCancel = {
                        drag = 0f
                        crossedThreshold = false
                    },
                    onDragEnd = {
                        val end = drag
                        drag = 0f
                        crossedThreshold = false
                        if (end >= limit) pay() else if (end <= -limit) chat()
                    }
                ) { change, delta ->
                    change.consume()
                    val next = (drag + delta).coerceIn(-1.45f * limit, 1.45f * limit)
                    val nowCrossed = abs(next) >= limit
                    if (nowCrossed && !crossedThreshold && glass.hapticsEnabled) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    crossedThreshold = nowCrossed
                    drag = next
                }
            }
    ) {
        if (abs(offset) > 2f) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(bgColor)
                    .padding(horizontal = 22.dp),
                contentAlignment = if (isPaymentSide) Alignment.CenterStart else Alignment.CenterEnd
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.graphicsLayer {
                        scaleX = iconScale
                        scaleY = iconScale
                    }
                ) {
                    if (isPaymentSide) {
                        Icon(
                            imageVector = Icons.Rounded.Payments,
                            contentDescription = "Registrar pago",
                            tint = fgColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Pago",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = fgColor
                        )
                    } else {
                        Text(
                            text = "WhatsApp",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = fgColor
                        )
                        Icon(
                            imageVector = Icons.Rounded.Chat,
                            contentDescription = "Abrir WhatsApp",
                            tint = fgColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
        Box(Modifier.graphicsLayer { translationX = offset }) { content() }
    }
}

/**
 * Long-press drag-to-reorder modifier with lift scale, shadow elevation, zIndex, and haptic feedback.
 */
@Composable
internal fun Modifier.liftRow(
    enabled: Boolean,
    up: () -> Unit,
    down: () -> Unit
): Modifier {
    if (!enabled) return this
    var drag by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    val previous by rememberUpdatedState(up)
    val next by rememberUpdatedState(down)
    val haptics = LocalHapticFeedback.current
    val glass = LocalGlassSettings.current

    val y by animateFloatAsState(
        targetValue = drag,
        animationSpec = if (drag != 0f || glass.reduceMotion) snap() else GelMotion.snappy(),
        label = "reorder_offset"
    )
    val scale by animateFloatAsState(
        targetValue = if (isDragging) 1.03f else 1f,
        animationSpec = if (glass.reduceMotion) snap() else GelMotion.snappy(),
        label = "reorder_scale"
    )
    val elevation by animateDpAsState(
        targetValue = if (isDragging) 10.dp else 0.dp,
        animationSpec = if (glass.reduceMotion) snap() else GelMotion.smooth(),
        label = "reorder_elevation"
    )

    return zIndex(if (isDragging) 10f else 0f)
        .graphicsLayer {
            translationY = y
            scaleX = scale
            scaleY = scale
        }
        .shadow(elevation, RoundedCornerShape(24.dp), clip = false)
        .pointerInput(glass.hapticsEnabled) {
            val threshold = 44.dp.toPx()
            detectDragGesturesAfterLongPress(
                onDragStart = {
                    isDragging = true
                    if (glass.hapticsEnabled) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                },
                onDragCancel = {
                    drag = 0f
                    isDragging = false
                },
                onDragEnd = {
                    val end = drag
                    drag = 0f
                    isDragging = false
                    if (end >= threshold) next() else if (end <= -threshold) previous()
                }
            ) { change, delta ->
                change.consume()
                drag = (drag + delta.y).coerceIn(-threshold * 1.35f, threshold * 1.35f)
            }
        }
}

/**
 * Long-press sweep selection for ZIP export rows with subtle per-item haptic pulse.
 */
@Composable
internal fun Modifier.rangeSelect(
    state: LazyListState,
    products: List<Product>,
    selected: Set<String>,
    toggle: (Product) -> Unit
): Modifier {
    val latest by rememberUpdatedState(selected)
    val onToggle by rememberUpdatedState(toggle)
    val haptics = LocalHapticFeedback.current
    val glass = LocalGlassSettings.current

    return pointerInput(state, products, glass.hapticsEnabled) {
        var initial = emptySet<String>()
        val byId = products.associateBy { it.id }
        val seen = mutableSetOf<String>()
        var add: Boolean? = null
        var lastY = 0f
        fun visit(y: Float) {
            val layout = state.layoutInfo
            val start = minOf(y, lastY) + layout.viewportStartOffset
            val end = maxOf(y, lastY) + layout.viewportStartOffset
            layout.visibleItemsInfo.forEach { row ->
                if (row.offset <= end && row.offset + row.size > start) {
                    val product = byId[row.key as? String ?: return@forEach] ?: return@forEach
                    if (seen.add(product.id)) {
                        val checked = product.id in initial
                        if (add == null) add = !checked
                        if (checked != add) {
                            if (glass.hapticsEnabled) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onToggle(product)
                        }
                    }
                }
            }
            lastY = y
        }
        detectDragGesturesAfterLongPress(
            onDragStart = {
                initial = latest
                seen.clear()
                add = null
                lastY = it.y
                visit(it.y)
            }
        ) { change, _ ->
            change.consume()
            visit(change.position.y)
        }
    }
}

/**
 * Editorial fanned cover stack for catalog groups with organic Cookie9Sided placeholder
 * and crisp count pill.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun GroupCovers(
    products: List<Product>,
    groups: List<CatalogGroup>,
    storage: MediaStorageManager,
    select: (String?) -> Unit,
    countOverrides: Map<String, Int>? = null
) {
    val buckets = remember(products) { products.groupBy { it.groupId } }
    val emptyShape = MaterialShapes.Cookie9Sided.toShape()
    val glass = LocalGlassSettings.current
    val haptics = LocalHapticFeedback.current

    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(groups, key = { it.id }) { group ->
            val covers = buckets[group.id].orEmpty()
            val displayCount = countOverrides?.get(group.id) ?: covers.size
            val cardShape = RoundedCornerShape(26.dp)
            val interactionSource = remember { MutableInteractionSource() }

            Surface(
                shape = cardShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                ),
                modifier = Modifier
                    .width(152.dp)
                    .pressBounce(interactionSource, targetScale = 0.96f)
                    .glassTopHighlight(
                        shape = cardShape,
                        intensity = glass.effectiveRimIntensity * 0.8f,
                        drawInnerSheen = glass.effectiveProfile.auraEnabled
                    )
                    .clip(cardShape)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.material3.ripple()
                    ) {
                        if (glass.hapticsEnabled) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        select(group.id)
                    }
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(82.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (covers.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(emptyShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = group.name.take(1).uppercase(),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        } else {
                            val stack = covers.take(3).reversed()
                            val count = stack.size
                            stack.forEachIndexed { idx, product ->
                                val relative = idx - (count - 1) / 2f
                                val rotation = relative * 7.5f
                                val xOffset = (relative * 20f).dp
                                val yOffset = (abs(relative) * 4f).dp
                                ProductCoverImage(
                                    relativePath = product.coverImagePath,
                                    contentDescription = product.name,
                                    mediaStorage = storage,
                                    modifier = Modifier
                                        .offset(x = xOffset, y = yOffset)
                                        .graphicsLayer { rotationZ = rotation }
                                        .size(68.dp)
                                        .shadow(if (idx == count - 1) 4.dp else 1.dp, RoundedCornerShape(16.dp))
                                        .clip(RoundedCornerShape(16.dp))
                                        .border(
                                            width = 1.5.dp,
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            shape = RoundedCornerShape(16.dp)
                                        )
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = group.name,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "$displayCount",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full-screen photo viewer with clean gesture separation:
 * - Single tap toggles overlay chrome (does not accidentally close).
 * - Double tap springs smoothly between 1× and 2.5× zoom.
 * - Pinch and pan clamped to image bounds; resets automatically when changing pages.
 */
@Composable
internal fun PhotoViewer(
    paths: List<String>,
    initial: Int,
    name: String,
    storage: MediaStorageManager,
    close: () -> Unit
) {
    if (paths.isEmpty()) return
    val pager = rememberPagerState(initialPage = initial.coerceIn(paths.indices)) { paths.size }
    var targetZoom by remember { mutableFloatStateOf(1f) }
    var targetPan by remember { mutableStateOf(Offset.Zero) }
    var isGesturing by remember { mutableStateOf(false) }
    var showChrome by remember { mutableStateOf(true) }
    val glass = LocalGlassSettings.current
    val haptics = LocalHapticFeedback.current

    LaunchedEffect(pager.currentPage) {
        targetZoom = 1f
        targetPan = Offset.Zero
        isGesturing = false
    }

    val animatedZoom by animateFloatAsState(
        targetValue = targetZoom,
        animationSpec = if (isGesturing || glass.reduceMotion) snap() else GelMotion.snappy(),
        label = "viewer_zoom"
    )
    val animatedPanX by animateFloatAsState(
        targetValue = targetPan.x,
        animationSpec = if (isGesturing || glass.reduceMotion) snap() else GelMotion.snappy(),
        label = "viewer_pan_x"
    )
    val animatedPanY by animateFloatAsState(
        targetValue = targetPan.y,
        animationSpec = if (isGesturing || glass.reduceMotion) snap() else GelMotion.snappy(),
        label = "viewer_pan_y"
    )

    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            HorizontalPager(
                state = pager,
                modifier = Modifier.fillMaxSize(),
                userScrollEnabled = targetZoom <= 1.02f
            ) { page ->
                ProductCoverImage(
                    relativePath = paths[page],
                    contentDescription = name,
                    mediaStorage = storage,
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(page) {
                            detectTapGestures(
                                onTap = { showChrome = !showChrome },
                                onDoubleTap = {
                                    isGesturing = false
                                    if (glass.hapticsEnabled) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    if (targetZoom > 1.1f) {
                                        targetZoom = 1f
                                        targetPan = Offset.Zero
                                    } else {
                                        targetZoom = 2.5f
                                        targetPan = Offset.Zero
                                    }
                                }
                            )
                        }
                        .pointerInput(page) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                var changed = false
                                do {
                                    val event = awaitPointerEvent()
                                    val zoomDelta = event.calculateZoom()
                                    val panDelta = event.calculatePan()
                                    if (event.changes.size > 1 || (targetZoom > 1.02f && panDelta != Offset.Zero)) {
                                        changed = true
                                        isGesturing = true
                                        val nextZoom = (targetZoom * zoomDelta).coerceIn(1f, 5f)
                                        val maxX = size.width * (nextZoom - 1f) / 2f
                                        val maxY = size.height * (nextZoom - 1f) / 2f
                                        targetZoom = nextZoom
                                        targetPan = if (nextZoom <= 1.02f) {
                                            Offset.Zero
                                        } else {
                                            val delta = targetPan + panDelta
                                            Offset(delta.x.coerceIn(-maxX, maxX), delta.y.coerceIn(-maxY, maxY))
                                        }
                                        event.changes.forEach { it.consume() }
                                    }
                                } while (event.changes.any { it.pressed })
                                if (changed) {
                                    isGesturing = false
                                    if (targetZoom <= 1.05f) {
                                        targetZoom = 1f
                                        targetPan = Offset.Zero
                                    }
                                }
                            }
                        }
                        .graphicsLayer {
                            if (page == pager.currentPage) {
                                scaleX = animatedZoom
                                scaleY = animatedZoom
                                translationX = animatedPanX
                                translationY = animatedPanY
                            }
                        },
                    contentScale = ContentScale.Fit
                )
            }

            AnimatedVisibility(
                visible = showChrome,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(160)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.58f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
                    ) {
                        Text(
                            text = "${pager.currentPage + 1} / ${paths.size}",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }

                    IconButton(
                        onClick = close,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = Color.Black.copy(alpha = 0.58f),
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape)
                            .testTag("photo_viewer_close")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cerrar visor de fotos"
                        )
                    }
                }
            }

            if (paths.size > 1) {
                AnimatedVisibility(
                    visible = showChrome,
                    enter = fadeIn(tween(180)),
                    exit = fadeOut(tween(160)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 24.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(paths.size) { dot ->
                                val active = dot == pager.currentPage
                                val width by animateDpAsState(
                                    targetValue = if (active) 20.dp else 7.dp,
                                    animationSpec = if (glass.reduceMotion) snap() else GelMotion.snappy(),
                                    label = "viewer_dot"
                                )
                                Box(
                                    Modifier
                                        .height(7.dp)
                                        .width(width)
                                        .clip(CircleShape)
                                        .background(if (active) Color.White else Color.White.copy(alpha = 0.4f))
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Diagonal shimmer skeleton matching the catalog's card geometry.
 * Automatically degrades to a calm static tonal block when reduceMotion is active.
 */
@Composable
internal fun CatalogSkeleton() {
    val reduced = LocalGlassSettings.current.reduceMotion
    val base = MaterialTheme.colorScheme.surfaceContainerHigh
    val highlight = MaterialTheme.colorScheme.surfaceContainerHighest

    val shimmerBrush = if (reduced) {
        Brush.linearGradient(listOf(base, base))
    } else {
        val transition = rememberInfiniteTransition(label = "catalog_shimmer")
        val shift by transition.animateFloat(
            initialValue = -400f,
            targetValue = 1200f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = VisualPrefs.ms(1250), easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "shimmer_shift"
        )
        Brush.linearGradient(
            colors = listOf(base, highlight, base),
            start = Offset(shift, shift * 0.4f),
            end = Offset(shift + 380f, shift * 0.4f + 260f)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        repeat(2) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(2) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(26.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(132.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(shimmerBrush)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(14.dp)
                                .clip(CircleShape)
                                .background(shimmerBrush)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.45f)
                                .height(12.dp)
                                .clip(CircleShape)
                                .background(shimmerBrush)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Animated financial profit display with tabular numerals and expressive wavy coverage bar.
 * Preserves exact amount formatting and cost coverage text unchanged.
 */
@Composable
internal fun ProfitMeter(amount: String, matched: Int, total: Int) {
    val reduced = LocalGlassSettings.current.reduceMotion
    val progress = (matched.toFloat() / total.coerceAtLeast(1)).coerceIn(0f, 1f)

    AnimatedContent(
        targetState = amount,
        transitionSpec = {
            if (reduced) {
                EnterTransition.None togetherWith ExitTransition.None
            } else {
                (slideInVertically(GelMotion.smooth()) { it / 2 } + fadeIn(tween(180))) togetherWith
                    (slideOutVertically(GelMotion.smooth()) { -it / 2 } + fadeOut(tween(140)))
            }
        },
        label = "profit_amount_roll"
    ) { current ->
        Text(
            text = current,
            style = com.example.ui.theme.PriceMonoLarge.copy(
                fontSize = androidx.compose.ui.unit.TextUnit(25f, androidx.compose.ui.unit.TextUnitType.Sp),
                lineHeight = androidx.compose.ui.unit.TextUnit(30f, androidx.compose.ui.unit.TextUnitType.Sp)
            ),
            color = MaterialTheme.colorScheme.primary
        )
    }
    Spacer(Modifier.height(4.dp))
    ExpressiveWavyProgress(
        progress = progress,
        height = 10.dp
    )
    Spacer(Modifier.height(2.dp))
    Text(
        text = "Costos identificados · $matched de $total",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
