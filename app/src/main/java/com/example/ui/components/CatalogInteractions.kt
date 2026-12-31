package com.example.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.pager.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.MediaStorageManager
import com.example.domain.model.CatalogGroup
import com.example.domain.model.Product
import com.example.ui.theme.LocalGlassSettings

@Composable
internal fun SwipeActions(payment: () -> Unit, contact: () -> Unit, content: @Composable () -> Unit) {
    var drag by remember { mutableFloatStateOf(0f) }
    val limit = with(LocalDensity.current) { 88.dp.toPx() }
    val pay by rememberUpdatedState(payment)
    val chat by rememberUpdatedState(contact)
    val offset by animateFloatAsState(drag, if (drag != 0f || LocalGlassSettings.current.reduceMotion)
        snap() else GelMotion.snappy(), label = "actions")
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).pointerInput(limit) {
        detectHorizontalDragGestures(onDragCancel = { drag = 0f }, onDragEnd = {
            val end = drag
            drag = 0f
            if (end >= limit) pay() else if (end <= -limit) chat()
        }) { change, delta ->
            change.consume()
            drag = (drag + delta).coerceIn(-1.5f * limit, 1.5f * limit)
        }
    }) {
        if (offset != 0f) Box(Modifier.matchParentSize().background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(horizontal = 20.dp), contentAlignment = if (offset > 0) Alignment.CenterStart else Alignment.CenterEnd) {
            Text(if (offset > 0) "Pago" else "WhatsApp", color = MaterialTheme.colorScheme.onSecondaryContainer)
        }
        Box(Modifier.graphicsLayer { translationX = offset }) { content() }
    }
}

@Composable
internal fun Modifier.liftRow(enabled: Boolean, up: () -> Unit, down: () -> Unit): Modifier {
    if (!enabled) return this
    var drag by remember { mutableFloatStateOf(0f) }
    val previous by rememberUpdatedState(up)
    val next by rememberUpdatedState(down)
    val y by animateFloatAsState(drag, if (drag != 0f || LocalGlassSettings.current.reduceMotion)
        snap() else GelMotion.snappy(), label = "reorder")
    return graphicsLayer { translationY = y }.pointerInput(Unit) {
        val threshold = 44.dp.toPx()
        detectDragGesturesAfterLongPress(onDragCancel = { drag = 0f }, onDragEnd = {
            val end = drag
            drag = 0f
            if (end >= threshold) next() else if (end <= -threshold) previous()
        }) { change, delta ->
            change.consume()
            drag = (drag + delta.y).coerceIn(-threshold * 1.3f, threshold * 1.3f)
        }
    }
}

@Composable
internal fun Modifier.rangeSelect(state: LazyListState, products: List<Product>, selected: Set<String>,
    toggle: (Product) -> Unit): Modifier {
    val latest by rememberUpdatedState(selected)
    val onToggle by rememberUpdatedState(toggle)
    return pointerInput(state, products) {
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
                        if (checked != add) onToggle(product)
                    }
                }
            }
            lastY = y
        }
        detectDragGesturesAfterLongPress(onDragStart = {
            initial = latest
            seen.clear()
            add = null
            lastY = it.y
            visit(it.y)
        }) { change, _ -> change.consume(); visit(change.position.y) }
    }
}

@Composable
internal fun GroupCovers(products: List<Product>, groups: List<CatalogGroup>,
    storage: MediaStorageManager, select: (String?) -> Unit) {
    val buckets = remember(products) { products.groupBy { it.groupId } }
    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(groups, key = { it.id }) { group ->
            val covers = buckets[group.id].orEmpty()
            Column(Modifier.width(138.dp).clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh).clickable { select(group.id) }.padding(10.dp)) {
                Box(Modifier.fillMaxWidth().height(76.dp), contentAlignment = Alignment.Center) {
                    if (covers.isEmpty()) Text(group.name.take(1), style = MaterialTheme.typography.headlineLarge)
                    covers.take(3).reversed().forEachIndexed { i, product ->
                        ProductCoverImage(product.coverImagePath, product.name, storage,
                            Modifier.offset(x = ((i - (minOf(3,covers.size)-1)/2f)*21).dp)
                                .size(68.dp).clip(RoundedCornerShape(16.dp)))
                    }
                }
                Text(group.name, maxLines = 1, style = MaterialTheme.typography.titleSmall)
                Text("${covers.size} productos", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
internal fun PhotoViewer(paths: List<String>, initial: Int, name: String, storage: MediaStorageManager, close: () -> Unit) {
    if (paths.isEmpty()) return
    val pager = rememberPagerState(initialPage = initial.coerceIn(paths.indices)) { paths.size }
    var zoom by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            HorizontalPager(pager, Modifier.fillMaxSize(), userScrollEnabled = zoom <= 1f) { page ->
                ProductCoverImage(paths[page], name, storage, Modifier.fillMaxSize()
                    .pointerInput(page) {
                        detectTapGestures(onDoubleTap = {
                            zoom = if (zoom > 1f) 1f else 2.5f
                            pan = Offset.Zero
                        }, onTap = { close() })
                    }.pointerInput(page) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            do {
                                val event = awaitPointerEvent()
                                if (event.changes.size > 1 || (zoom > 1f && event.calculatePan() != Offset.Zero)) {
                                    zoom = (zoom * event.calculateZoom()).coerceIn(1f, 5f)
                                    val delta = pan + event.calculatePan()
                                    val x = size.width * (zoom - 1f) / 2f
                                    val y = size.height * (zoom - 1f) / 2f
                                    pan = Offset(delta.x.coerceIn(-x,x), delta.y.coerceIn(-y,y))
                                    event.changes.forEach { it.consume() }
                                }
                            } while (event.changes.any { it.pressed })
                        }
                    }.graphicsLayer {
                        if (page == pager.currentPage) {
                            scaleX = zoom; scaleY = zoom
                            translationX = pan.x; translationY = pan.y
                        }
                    }, ContentScale.Fit)
            }
            TextButton(onClick = close, modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding()) {
                Text("Cerrar  ·  ${pager.currentPage + 1}/${paths.size}", color = Color.White)
            }
        }
    }
}

@Composable
internal fun CatalogSkeleton() {
    val reduced = LocalGlassSettings.current.reduceMotion
    val opacity = if (reduced) .7f else rememberInfiniteTransition(label = "load")
        .animateFloat(.42f, .94f, infiniteRepeatable(tween(VisualPrefs.ms(740)), RepeatMode.Reverse), label = "pulse").value
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        repeat(2) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(2) {
                    Box(Modifier.weight(1f).height(180.dp).background(
                        MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = opacity), RoundedCornerShape(28.dp)))
                }
            }
        }
    }
}

@Composable
internal fun ProfitMeter(amount: String, matched: Int, total: Int) {
    val reduced = LocalGlassSettings.current.reduceMotion
    val progress by animateFloatAsState((matched.toFloat() / total.coerceAtLeast(1)).coerceIn(0f, 1f),
        if (reduced) snap() else GelMotion.smooth(), label = "coverage")
    AnimatedContent(amount, transitionSpec = {
        if (reduced) EnterTransition.None togetherWith ExitTransition.None
        else (slideInVertically(GelMotion.smooth()) { it } + fadeIn()) togetherWith
            (slideOutVertically(GelMotion.smooth()) { -it } + fadeOut())
    }, label = "profit") {
        Text(it, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
    }
    LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
    Text("Costos identificados · $matched de $total", style = MaterialTheme.typography.labelMedium)
}
