package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed as lazyRowItemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.domain.model.BrandIconCatalog
import com.example.domain.model.BrandIconCategory
import com.example.domain.model.BrandIconDef
import com.example.ui.theme.LocalGlassSettings
import com.example.ui.theme.SpaceMonoFontFamily
import com.example.ui.theme.glassTopHighlight
import java.util.Locale

/**
 * Provides manual brand icon overrides persisted in DataStore to all UI subtrees.
 */
val LocalBrandIconOverrides = compositionLocalOf<Map<String, String>> { emptyMap() }

/**
 * Callback allowing any brand badge/service row to launch the brand icon picker sheet.
 */
val LocalBrandIconOverrideSaver = compositionLocalOf<((key: String, slug: String?) -> Unit)?> { null }

fun parseBrandColor(hex: String, fallback: Color): Color {
    val clean = hex.removePrefix("#").trim()
    if (clean.length != 6) return fallback
    return runCatching {
        Color(android.graphics.Color.parseColor("#$clean"))
    }.getOrDefault(fallback)
}

private enum class SvgLoadState {
    IDLE,
    LOADING,
    SUCCESS,
    ERROR
}

/**
 * Soft M3 Expressive organic badge displaying an official brand SVG icon fetched from
 * Simple Icons CDN with persistent Coil memory + disk cache and contrast-safe colors.
 * Falls back gracefully to the service initial inside the same tinted shape when offline
 * or when no brand matches.
 */
@Composable
fun BrandIconBadge(
    serviceName: String,
    modifier: Modifier = Modifier,
    productId: String? = null,
    explicitSlug: String? = null,
    size: Dp = 42.dp,
    shapeIndex: Int = 0,
    shapeOverride: Shape? = null,
    activeRotation: Float = 0f,
    fallbackContainerColor: Color? = null,
    fallbackContentColor: Color? = null,
    retryToken: Int = 0,
    onLoadStateChange: ((isLoading: Boolean, isError: Boolean, isSuccess: Boolean) -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    val glass = LocalGlassSettings.current
    val overrides = LocalBrandIconOverrides.current
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme

    val brand = remember(serviceName, productId, explicitSlug, overrides) {
        if (!explicitSlug.isNullOrBlank()) {
            BrandIconCatalog.bySlug[explicitSlug]
        } else {
            BrandIconCatalog.resolve(name = serviceName, overrides = overrides, productId = productId)
        }
    }

    val shape = shapeOverride ?: expressivePolygonShape(shapeIndex)
    val brandColor = remember(brand, glass.isDark, colorScheme.primary) {
        brand?.let { parseBrandColor(it.effectiveHex(glass.isDark), colorScheme.primary) }
    }
    val containerColor = brandColor?.copy(alpha = if (glass.isDark) 0.20f else 0.14f)
        ?: fallbackContainerColor
        ?: colorScheme.primaryContainer
    val borderColor = brandColor?.copy(alpha = if (glass.isDark) 0.44f else 0.28f)
        ?: colorScheme.outlineVariant.copy(alpha = 0.4f)
    val letterColor = brandColor ?: fallbackContentColor ?: colorScheme.onPrimaryContainer

    val animRot by animateFloatAsState(
        targetValue = if (glass.reduceMotion) 0f else activeRotation,
        animationSpec = if (glass.reduceMotion) snap() else GelMotion.bouncy(),
        label = "brand_badge_rot"
    )
    val animBg by animateColorAsState(
        targetValue = containerColor,
        animationSpec = if (glass.reduceMotion) snap() else tween(180),
        label = "brand_badge_bg"
    )

    val interaction = remember { MutableInteractionSource() }
    val baseModifier = modifier
        .let { m -> if (onClick != null) m.size(size.coerceAtLeast(48.dp)) else m.size(size) }
        .graphicsLayer { rotationZ = animRot }
        .let { m -> if (onClick != null) m.pressBounce(interaction, targetScale = 0.90f) else m }
        .clip(shape)
        .background(animBg)
        .border(width = 0.9.dp, color = borderColor, shape = shape)
        .semantics {
            contentDescription = if (brand != null) {
                "Icono de ${brand.displayName}"
            } else {
                "Inicial de ${serviceName.ifBlank { "servicio" }}"
            }
        }
        .let { m ->
            if (onClick != null) {
                m.clickable(
                    interactionSource = interaction,
                    indication = ripple(color = letterColor),
                    onClick = {
                        if (glass.hapticsEnabled) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onClick()
                    }
                )
            } else m
        }

    val initial = remember(serviceName, brand) {
        (brand?.displayName ?: serviceName).trim().take(1).uppercase(Locale.ROOT).ifEmpty { "•" }
    }

    Box(modifier = baseModifier, contentAlignment = Alignment.Center) {
        if (brand != null) {
            val baseUrl = remember(brand.slug, glass.isDark) { brand.cdnUrl(glass.isDark) }
            val url = remember(baseUrl, retryToken) {
                if (retryToken > 0) "$baseUrl?retry=$retryToken" else baseUrl
            }
            val innerSize = (size * 0.56f).coerceIn(14.dp, 38.dp)
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(context)
                    .data(url)
                    .diskCachePolicy(if (retryToken > 0) CachePolicy.WRITE_ONLY else CachePolicy.ENABLED)
                    .memoryCachePolicy(if (retryToken > 0) CachePolicy.WRITE_ONLY else CachePolicy.ENABLED)
                    .networkCachePolicy(CachePolicy.ENABLED)
                    .crossfade(!glass.reduceMotion)
                    .build(),
                contentDescription = brand.displayName,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(innerSize),
                onLoading = { onLoadStateChange?.invoke(true, false, false) },
                onSuccess = { onLoadStateChange?.invoke(false, false, true) },
                onError = { onLoadStateChange?.invoke(false, true, false) },
                loading = {
                    BrandInitialGlyph(initial = initial, color = letterColor)
                },
                error = {
                    BrandInitialGlyph(initial = initial, color = letterColor)
                }
            )
        } else {
            BrandInitialGlyph(initial = initial, color = letterColor)
        }
    }
}

@Composable
private fun BrandInitialGlyph(initial: String, color: Color) {
    Text(
        text = initial,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = color,
        maxLines = 1
    )
}

/**
 * Searchable M3 Expressive bottom sheet showcasing the 300+ Simple Icons brand catalog
 * with live large SVG preview, download/error status + Retry, smart suggestions on top,
 * and a quick "Manuales" filter chip.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrandIconPickerSheet(
    targetTitle: String,
    currentOverrideSlug: String?,
    detectedBrand: BrandIconDef?,
    onSelectSlug: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val glass = LocalGlassSettings.current
    val haptics = LocalHapticFeedback.current
    val overrides = LocalBrandIconOverrides.current

    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<BrandIconCategory?>(null) }
    var onlyManual by remember { mutableStateOf(false) }
    var previewSlug by remember(currentOverrideSlug, detectedBrand?.slug) {
        mutableStateOf(currentOverrideSlug ?: detectedBrand?.slug)
    }
    var retryToken by remember { mutableIntStateOf(0) }
    var svgLoadState by remember(previewSlug, retryToken) {
        mutableStateOf(if (previewSlug != null) SvgLoadState.LOADING else SvgLoadState.IDLE)
    }

    val previewBrand = previewSlug?.let { BrandIconCatalog.bySlug[it] }
    val manualCount = remember(overrides) { overrides.values.toSet().size }
    val suggestions = remember(targetTitle, query) {
        if (query.isBlank() && targetTitle.isNotBlank()) BrandIconCatalog.suggest(targetTitle, limit = 8)
        else emptyList()
    }
    val filtered = remember(query, selectedCategory, overrides, onlyManual) {
        BrandIconCatalog.filter(query, selectedCategory, overrides, onlyManual)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Elegir icono de marca",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = targetTitle.ifBlank { "Servicio" } + " · ${filtered.size} visibles",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cerrar selector")
                }
            }

            // Large live SVG preview with real download/error status & Retry
            val previewAccent = remember(previewBrand, glass.isDark) {
                previewBrand?.let { parseBrandColor(it.effectiveHex(glass.isDark), Color.Gray) }
            } ?: MaterialTheme.colorScheme.primary
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, previewAccent.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .glassTopHighlight(shape = RoundedCornerShape(24.dp), intensity = 0.65f)
                    .testTag("brand_picker_preview_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AnimatedContent(
                        targetState = previewSlug,
                        transitionSpec = {
                            if (glass.reduceMotion) fadeIn(snap()) togetherWith fadeOut(snap())
                            else (fadeIn(tween(150)) + scaleIn(initialScale = 0.8f, animationSpec = GelMotion.bouncy())) togetherWith
                                (fadeOut(tween(100)) + scaleOut(targetScale = 0.85f))
                        },
                        label = "brand_preview_badge"
                    ) { slug ->
                        BrandIconBadge(
                            serviceName = previewBrand?.displayName ?: targetTitle,
                            explicitSlug = slug,
                            size = 64.dp,
                            shapeIndex = (slug?.hashCode() ?: 0).let { kotlin.math.abs(it) },
                            retryToken = retryToken,
                            onLoadStateChange = { loading, error, success ->
                                svgLoadState = when {
                                    error -> SvgLoadState.ERROR
                                    success -> SvgLoadState.SUCCESS
                                    loading -> SvgLoadState.LOADING
                                    else -> SvgLoadState.IDLE
                                }
                            }
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = previewBrand?.displayName ?: "Inicial automática",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (previewBrand != null) {
                            Text(
                                text = "${previewBrand.slug} · #${previewBrand.effectiveHex(glass.isDark).uppercase(Locale.ROOT)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = SpaceMonoFontFamily,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                when (svgLoadState) {
                                    SvgLoadState.LOADING -> {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(12.dp),
                                            strokeWidth = 1.8.dp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "Cargando SVG…",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    SvgLoadState.SUCCESS -> {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "SVG listo (caché local)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    SvgLoadState.ERROR -> {
                                        Icon(
                                            Icons.Rounded.ErrorOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "Sin conexión o error CDN",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.weight(1f, fill = false),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    SvgLoadState.IDLE -> Unit
                                }
                                if (svgLoadState == SvgLoadState.ERROR) {
                                    TextButton(
                                        onClick = {
                                            svgLoadState = SvgLoadState.LOADING
                                            retryToken++
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                        modifier = Modifier
                                            .heightIn(min = 36.dp)
                                            .testTag("brand_preview_retry_button")
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(3.dp))
                                        Text("Reintentar", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = "Toca una marca para previsualizar el SVG",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Buscar Gemini, ChatGPT, Netflix, música, VPN…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Limpiar")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("brand_icon_search_input")
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                item(key = "cat_all") {
                    ExpressiveMorphChip(
                        selected = selectedCategory == null && !onlyManual,
                        label = "Todas",
                        onClick = {
                            selectedCategory = null
                            onlyManual = false
                        }
                    )
                }
                item(key = "cat_manual") {
                    ExpressiveMorphChip(
                        selected = onlyManual,
                        label = "Manuales",
                        badgeCount = manualCount.takeIf { it > 0 },
                        leadingIcon = Icons.Rounded.BookmarkAdded,
                        onClick = {
                            onlyManual = !onlyManual
                            if (onlyManual) selectedCategory = null
                        },
                        modifier = Modifier.testTag("brand_filter_manual_chip")
                    )
                }
                items(BrandIconCategory.entries, key = { it.name }) { cat ->
                    ExpressiveMorphChip(
                        selected = selectedCategory == cat && !onlyManual,
                        label = cat.label,
                        onClick = {
                            onlyManual = false
                            selectedCategory = if (selectedCategory == cat) null else cat
                        }
                    )
                }
            }

            if (suggestions.isNotEmpty() && !onlyManual) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Sugerencias parecidas",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 2.dp)
                    ) {
                        lazyRowItemsIndexed(suggestions, key = { _, it -> "sug_${it.slug}" }) { idx, item ->
                            val isPreviewed = item.slug == previewSlug
                            val interaction = remember { MutableInteractionSource() }
                            Surface(
                                shape = CircleShape,
                                color = if (isPreviewed) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(
                                    width = if (isPreviewed) 1.4.dp else 0.8.dp,
                                    color = if (isPreviewed) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .pressBounce(interaction, targetScale = 0.93f)
                                    .clip(CircleShape)
                                    .clickable(
                                        interactionSource = interaction,
                                        indication = ripple(),
                                        onClick = {
                                            if (glass.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            previewSlug = item.slug
                                            retryToken = 0
                                        }
                                    )
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 6.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    BrandIconBadge(
                                        serviceName = item.displayName,
                                        explicitSlug = item.slug,
                                        size = 30.dp,
                                        shapeIndex = idx
                                    )
                                    Text(
                                        text = item.displayName,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isPreviewed) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (onlyManual) "Aún no tienes iconos asignados manualmente."
                        else "No se encontraron marcas para «$query».",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 86.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 180.dp, max = 300.dp)
                ) {
                    itemsIndexed(filtered, key = { _, item -> item.slug }) { index, item ->
                        val isPreviewed = item.slug == previewSlug
                        val interaction = remember { MutableInteractionSource() }
                        val shape = RoundedCornerShape(18.dp)
                        val brandColor = remember(item.slug, glass.isDark) {
                            parseBrandColor(item.effectiveHex(glass.isDark), Color.Gray)
                        }

                        Surface(
                            shape = shape,
                            color = if (isPreviewed) brandColor.copy(alpha = if (glass.isDark) 0.24f else 0.14f)
                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(
                                width = if (isPreviewed) 1.5.dp else 0.8.dp,
                                color = if (isPreviewed) brandColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 84.dp)
                                .pressBounce(interaction, targetScale = 0.93f)
                                .clip(shape)
                                .clickable(
                                    interactionSource = interaction,
                                    indication = ripple(color = brandColor),
                                    onClick = {
                                        if (glass.hapticsEnabled) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        previewSlug = item.slug
                                        retryToken = 0
                                    }
                                )
                                .testTag("brand_pick_${item.slug}")
                        ) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                if (isPreviewed) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(brandColor),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = "Seleccionado",
                                            tint = if (BrandIconCatalog.relativeLuminance(item.effectiveHex(glass.isDark)) > 0.55) Color.Black else Color.White,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    BrandIconBadge(
                                        serviceName = item.displayName,
                                        explicitSlug = item.slug,
                                        size = 38.dp,
                                        shapeIndex = index
                                    )
                                    Text(
                                        text = item.displayName,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isPreviewed) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = {
                        if (glass.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectSlug(null)
                        onDismiss()
                    },
                    enabled = currentOverrideSlug != null || previewSlug != detectedBrand?.slug,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Automático", maxLines = 1)
                }
                Button(
                    onClick = {
                        if (glass.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectSlug(previewSlug)
                        onDismiss()
                    },
                    enabled = previewSlug != null,
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = 48.dp)
                        .testTag("brand_apply_button")
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Aplicar icono", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
