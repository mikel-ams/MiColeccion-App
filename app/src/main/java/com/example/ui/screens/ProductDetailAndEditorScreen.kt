package com.example.ui.screens

import com.example.ui.components.VisualPrefs

import com.example.ui.components.PhotoViewer

import androidx.compose.foundation.layout.heightIn
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import com.example.ui.components.ExpressiveAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.carousel.HorizontalCenteredHeroCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.MediaStorageManager
import com.example.domain.logic.PriceFormatter
import com.example.domain.logic.ProfitSource
import com.example.domain.logic.ProviderPricingResolver
import com.example.domain.model.AvailabilityStatus
import com.example.domain.model.CatalogGroup
import com.example.domain.model.CatalogProvider
import com.example.domain.model.CommercialModality
import com.example.domain.model.Product
import com.example.domain.model.ProductCondition
import com.example.ui.components.AvailabilityBadge
import com.example.ui.components.ConditionPill
import com.example.ui.components.CustomSelectDropdown
import com.example.ui.components.FloatingTopBlurHeader
import com.example.ui.components.ImageEditorSheet
import com.example.ui.components.ProductCoverImage
import com.example.ui.components.ProgressiveBottomBlurBand
import com.example.ui.components.ProviderPriceChip
import com.example.ui.components.SegmentedSlider
import com.example.ui.components.optionalSharedPartBounds
import com.example.ui.components.extractProductHighlights
import com.example.ui.components.optionalSharedCardBounds
import com.example.ui.components.optionalSharedImageElement
import com.example.ui.components.optionalSharedTitleBounds
import com.example.ui.components.rememberBottomScrollBlurFactor
import com.example.ui.theme.LocalGlassSettings
import com.example.ui.theme.PriceMonoLarge
import com.example.ui.theme.PriceMonoMedium
import com.example.ui.theme.TechMonoStyle
import com.example.ui.theme.glassTopHighlight
import com.example.ui.theme.liquidGlass
import com.example.ui.viewmodel.EditorUiState
import com.example.ui.viewmodel.EditorViewModel
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

@OptIn(
    ExperimentalLayoutApi::class,
    ExperimentalSharedTransitionApi::class
)
@Composable
fun ProductDetailScreen(
    product: Product,
    providers: List<CatalogProvider>,
    mediaStorage: MediaStorageManager,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onExportImage: () -> Unit,
    onAddToMuse: () -> Unit,
    onDelete: () -> Unit,
    sharedSourceKey: String? = null,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    hideInternalCosts: Boolean = false,
    onToggleHideInternalCosts: () -> Unit = {}
) {
    BackHandler(onBack = onBack)
    var confirmDelete by remember { mutableStateOf(false) }

    val glass = LocalGlassSettings.current
    val density = LocalDensity.current
    val detailHazeState = rememberHazeState()
    val scrollState = rememberScrollState()
    var headerHeightPx by remember { mutableIntStateOf(0) }
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottomPad = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val measuredHeaderPad = if (headerHeightPx > 0) with(density) { headerHeightPx.toDp() } else statusTop + 68.dp
    val edgeBg = MaterialTheme.colorScheme.background
    val haptics = LocalHapticFeedback.current
    val galleryImages = remember(product.images) { product.images.sortedBy { it.sortOrder } }
    val resolvedOffers = remember(product.providerPrices, product.providerIds, product.primaryPrice, providers) {
        ProviderPricingResolver.resolveOffers(product, providers)
    }

    val rootCardMod = if (sharedSourceKey != null) {
        Modifier
            .fillMaxSize()
            .optionalSharedCardBounds(sharedSourceKey, sharedTransitionScope, animatedVisibilityScope)
    } else {
        Modifier.fillMaxSize()
    }

    Box(modifier = rootCardMod.background(edgeBg)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(detailHazeState)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp)
                .padding(top = measuredHeaderPad + 4.dp, bottom = navBottomPad + 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Expressive M3 Centered Hero Carousel with scroll-reactive shape & subtle parallax
            val scrollFraction by remember(scrollState) {
                androidx.compose.runtime.derivedStateOf {
                    (scrollState.value / 420f).coerceIn(0f, 1f)
                }
            }
            val heroCornerDp = if (glass.reduceMotion) 28f else (32f - 14f * scrollFraction)
            val heroScale = if (glass.reduceMotion) 1f else (1f - 0.035f * scrollFraction)
            val heroShape = RoundedCornerShape(heroCornerDp.dp)
            var photo by remember(product.id) { mutableStateOf<Int?>(null) }
            photo?.let { index ->
                val paths = if (galleryImages.size > 1) galleryImages.mapNotNull { it.relativePath }
                    else listOfNotNull(product.coverImagePath)
                PhotoViewer(paths, index, product.name, mediaStorage) { photo = null }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = heroScale
                        scaleY = heroScale
                        if (!glass.reduceMotion) {
                            translationY = scrollState.value * 0.08f
                        }
                    }
            ) {
                if (galleryImages.size > 1) {
                    val galleryState = rememberCarouselState { galleryImages.size }
                    HorizontalCenteredHeroCarousel(
                        state = galleryState,
                        itemSpacing = 10.dp,
                        contentPadding = PaddingValues(horizontal = 4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(268.dp)
                    ) { index ->
                        val img = galleryImages[index]
                        val imgMod = if (index == 0 && sharedSourceKey != null) {
                            Modifier
                                .fillMaxSize()
                                .maskClip(heroShape)
                                .optionalSharedImageElement(sharedSourceKey, sharedTransitionScope, animatedVisibilityScope, heroShape)
                                .glassTopHighlight(shape = heroShape, strokeWidth = 1.dp, intensity = 0.7f)
                        } else {
                            Modifier
                                .fillMaxSize()
                                .maskClip(heroShape)
                                .glassTopHighlight(shape = heroShape, strokeWidth = 1.dp, intensity = 0.7f)
                        }
                        ProductCoverImage(
                            relativePath = img.relativePath,
                            contentDescription = product.name,
                            mediaStorage = mediaStorage,
                            modifier = imgMod.clickable { photo = index }
                        )
                    }
                } else {
                    val imgMod = if (sharedSourceKey != null) {
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(1.18f)
                            .clip(heroShape)
                            .optionalSharedImageElement(sharedSourceKey, sharedTransitionScope, animatedVisibilityScope, heroShape)
                            .glassTopHighlight(shape = heroShape, strokeWidth = 1.dp, intensity = 0.7f)
                    } else {
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(1.18f)
                            .clip(heroShape)
                            .glassTopHighlight(shape = heroShape, strokeWidth = 1.dp, intensity = 0.7f)
                    }
                    ProductCoverImage(
                        relativePath = product.coverImagePath,
                        contentDescription = product.name,
                        mediaStorage = mediaStorage,
                        modifier = imgMod.clickable(enabled = !product.coverImagePath.isNullOrBlank()) { photo = 0 }
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ConditionPill(product.condition, modifier = Modifier.optionalSharedPartBounds(sharedSourceKey, "condition", sharedTransitionScope, animatedVisibilityScope))
                AvailabilityBadge(product.availability, modifier = Modifier.optionalSharedPartBounds(sharedSourceKey, "availability", sharedTransitionScope, animatedVisibilityScope))
                Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = CircleShape) {
                    Text(
                        text = product.modality.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = PriceFormatter.format(
                    product.displayPrice,
                    product.currency,
                    prefixFrom = product.hasMultiplePrices
                ),
                modifier = Modifier.optionalSharedPartBounds(sharedSourceKey, "price", sharedTransitionScope, animatedVisibilityScope),
                style = PriceMonoLarge.copy(fontSize = PriceMonoLarge.fontSize * 1.15f),
                color = MaterialTheme.colorScheme.primary
            )

            Text(
                text = product.name,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = if (sharedSourceKey != null) {
                    Modifier.optionalSharedTitleBounds(sharedSourceKey, sharedTransitionScope, animatedVisibilityScope)
                } else {
                    Modifier
                }
            )

            val highlights = remember(product.options, product.tags) { extractProductHighlights(product) }
            if (highlights.isNotEmpty()) {
                Text(
                    text = highlights.joinToString(" · "),
                    modifier = Modifier.optionalSharedPartBounds(sharedSourceKey, "summary", sharedTransitionScope, animatedVisibilityScope),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (product.description.isNotBlank()) {
                Text(
                    text = product.description,
                    modifier = if (highlights.isEmpty()) Modifier.optionalSharedPartBounds(sharedSourceKey, "summary", sharedTransitionScope, animatedVisibilityScope) else Modifier,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onExportImage,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .optionalSharedCardBounds("export_${product.id}", sharedTransitionScope, animatedVisibilityScope, CircleShape)
                        .testTag("detail_export_button")
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Exportar ficha")
                }
                OutlinedButton(
                    onClick = onAddToMuse,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("detail_muse_button")
                ) {
                    Icon(Icons.Rounded.Inventory2, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Lista Zips")
                }
            }

            if (product.tags.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Características", style = MaterialTheme.typography.titleMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        product.tags.forEach { tag ->
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Text(
                                    text = tag,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (product.modality != CommercialModality.SINGLE_PRICE && product.options.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (product.modality == CommercialModality.PLANS) "Planes / Perfiles" else "Variantes",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Surface(
                            modifier = Modifier.optionalSharedPartBounds(sharedSourceKey, "options", sharedTransitionScope, animatedVisibilityScope),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = CircleShape
                        ) {
                            Text("${product.options.size} opc.", modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    product.options.forEach { opt ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlass(shape = RoundedCornerShape(18.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(opt.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    PriceFormatter.format(opt.price, product.currency),
                                    style = PriceMonoMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            opt.stock?.let {
                                Text("Stock: $it", style = TechMonoStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (opt.features.isNotEmpty()) {
                                Text(
                                    opt.features.joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (!hideInternalCosts) {
                                val optPricing = remember(opt) { ProviderPricingResolver.resolveOptionPricing(opt) }
                                if (optPricing.costPrice != null || optPricing.savedCommission != null) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = optPricing.costPrice?.let { "Costo: ${PriceFormatter.format(it, product.currency)}" }
                                                ?: "Costo: Sin costo",
                                            style = TechMonoStyle,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        optPricing.profit?.let { prof ->
                                            val sourceHint = if (optPricing.profitSource == ProfitSource.SAVED_COMMISSION) "com." else "est."
                                            Text(
                                                text = "Ganancia ($sourceHint): ${PriceFormatter.formatSigned(prof, product.currency)}",
                                                style = TechMonoStyle,
                                                color = if (prof < 0.0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Internal provider breakdown card (hidden in client/privacy mode)
            AnimatedVisibility(visible = !hideInternalCosts && resolvedOffers.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .optionalSharedPartBounds(sharedSourceKey, "providers", sharedTransitionScope, animatedVisibilityScope),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Proveedores (${resolvedOffers.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    resolvedOffers.forEach { offer ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Storefront,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = offer.providerName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Costo proveedor",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = offer.costPrice?.let { PriceFormatter.format(it, product.currency) }
                                                ?: "Sin costo",
                                            style = TechMonoStyle.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (offer.costPrice != null) MaterialTheme.colorScheme.onSurface
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (offer.usesProductPrimaryPrice) "Venta (producto)" else "Venta (oferta)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = offer.salePrice?.let { PriceFormatter.format(it, product.currency) }
                                                ?: "Sin venta",
                                            style = TechMonoStyle.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                                Surface(
                                    color = if ((offer.profit ?: 0.0) < 0.0) {
                                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
                                    } else if (offer.profit != null) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHighest
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Ganancia",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if ((offer.profit ?: 0.0) < 0.0) MaterialTheme.colorScheme.onErrorContainer
                                                else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = offer.profitSource?.label ?: "Falta costo o comisión",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if ((offer.profit ?: 0.0) < 0.0) MaterialTheme.colorScheme.onErrorContainer
                                                else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = PriceFormatter.formatSigned(offer.profit, product.currency),
                                            style = PriceMonoMedium.copy(fontWeight = FontWeight.Bold),
                                            color = when {
                                                offer.profit == null -> MaterialTheme.colorScheme.onSurfaceVariant
                                                offer.profit < 0.0 -> MaterialTheme.colorScheme.error
                                                else -> MaterialTheme.colorScheme.primary
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            product.detectedColorName?.let { colorName ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(shape = RoundedCornerShape(16.dp))
                        .padding(12.dp)
                ) {
                    val dotColor = remember(product.detectedColorHex) {
                        runCatching { Color(android.graphics.Color.parseColor(product.detectedColorHex)) }
                            .getOrDefault(Color.Gray)
                    }
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                    Text("Color detectado: $colorName", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        FloatingTopBlurHeader(
            hazeState = detailHazeState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .onSizeChanged { headerHeightPx = it.height }
        ) {
            TopAppBar(
                title = {
                    Text(
                        product.groupName ?: "Detalle",
                        maxLines = 1,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Volver",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            if (VisualPrefs.tactile) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleHideInternalCosts()
                        },
                        modifier = Modifier.testTag("detail_privacy_toggle")
                    ) {
                        Icon(
                            imageVector = if (hideInternalCosts) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (hideInternalCosts) "Mostrar costos y ganancias" else "Ocultar costos y ganancias",
                            tint = if (hideInternalCosts) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = onEdit, modifier = Modifier.optionalSharedCardBounds("edit_${product.id}", sharedTransitionScope, animatedVisibilityScope, CircleShape).testTag("detail_edit_button")) {
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = "Editar producto",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = { confirmDelete = true }, modifier = Modifier.testTag("detail_delete_button")) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Eliminar producto", tint = MaterialTheme.colorScheme.error)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                windowInsets = WindowInsets(0, 0, 0, 0)
            )
        }

        ProgressiveBottomBlurBand(
            hazeState = detailHazeState,
            targetVisibility = rememberBottomScrollBlurFactor(scrollState),
            height = navBottomPad + 42.dp,
            edgeBg = edgeBg
        )
    }

    if (confirmDelete) {
        ExpressiveAlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Eliminar producto") },
            text = { Text("¿Deseas eliminar \"${product.name}\" de tu catálogo local?") },
            confirmButton = {
                TextButton(
                    onClick = { close {
                        confirmDelete = false
                        onDelete()
                    } },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { close { confirmDelete = false } }) { Text("Cancelar") }
            }
        )
    }
}

@OptIn(
    ExperimentalLayoutApi::class,
    ExperimentalSharedTransitionApi::class
)
@Composable
fun ProductEditorScreen(
    uiState: EditorUiState,
    viewModel: EditorViewModel,
    groups: List<CatalogGroup>,
    providers: List<CatalogProvider>,
    mediaStorage: MediaStorageManager,
    onBack: () -> Unit,
    allCatalogTags: List<String> = emptyList(),
    useFabSharedBounds: Boolean = false,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null
) {
    val handleBack = {
        viewModel.cleanupUnsavedImagesOnDiscard()
        onBack()
    }
    BackHandler(onBack = handleBack)
    val haptics = LocalHapticFeedback.current
    val reduceMotion = LocalGlassSettings.current.reduceMotion

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(6)
    ) { uris ->
        uris.forEach { viewModel.addImageFromUri(it) }
    }

    var newTagInput by remember { mutableStateOf("") }
    var editingTagIndex by remember { mutableIntStateOf(-1) }
    var editingTagValue by remember { mutableStateOf("") }
    var selectedImageIndex by remember { mutableIntStateOf(0) }
    var editingImagePath by remember { mutableStateOf<String?>(null) }

    var optEditingId by remember { mutableStateOf<String?>(null) }
    var optCost by remember { mutableStateOf("") }
    var optCommission by remember { mutableStateOf("") }
    var optName by remember { mutableStateOf("") }
    var optPrice by remember { mutableStateOf("") }
    var optStock by remember { mutableStateOf("") }
    var optFeatures by remember { mutableStateOf("") }

    val glass = LocalGlassSettings.current
    val density = LocalDensity.current
    val editorHazeState = rememberHazeState()
    val editorScrollState = rememberScrollState()
    var editorHeaderHeightPx by remember { mutableIntStateOf(0) }
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottomPad = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val isModalNewProduct = useFabSharedBounds && !uiState.isEditingExisting
    var scrimVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { scrimVisible = true }
    val scrimAlpha by animateFloatAsState(
        targetValue = if (scrimVisible) 0.56f else 0f,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 220),
        label = "new_product_modal_scrim"
    )

    val modalShape = RoundedCornerShape(28.dp)
    val measuredHeaderPad = when {
        isModalNewProduct -> 68.dp
        editorHeaderHeightPx > 0 -> with(density) { editorHeaderHeightPx.toDp() }
        else -> statusTop + 68.dp
    }
    val edgeBg = MaterialTheme.colorScheme.background

    val editorCardSharedMod = if (useFabSharedBounds && !reduceMotion && sharedTransitionScope != null && animatedVisibilityScope != null) {
        with(sharedTransitionScope) {
            Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState(key = "fab_new_product"),
                animatedVisibilityScope = animatedVisibilityScope,
                resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
                clipInOverlayDuringTransition = OverlayClip(modalShape)
            )
        }
    } else if (uiState.isEditingExisting) {
        Modifier.optionalSharedCardBounds("edit_${uiState.productId}", sharedTransitionScope, animatedVisibilityScope, modalShape)
    } else {
        Modifier
    }

    val modalOuterMod = if (isModalNewProduct) {
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = scrimAlpha))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = handleBack
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .imePadding()
            .padding(horizontal = 12.dp, vertical = 14.dp)
    } else {
        Modifier
            .fillMaxSize()
            .imePadding()
    }

    val modalSurfaceColor = MaterialTheme.colorScheme.surface
    val modalCardMod = if (isModalNewProduct) {
        Modifier
            .fillMaxWidth()
            .widthIn(max = 580.dp)
            .then(editorCardSharedMod)
            .clip(modalShape)
            .background(modalSurfaceColor, modalShape)
            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modalShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
    } else {
        Modifier
            .fillMaxSize()
            .then(editorCardSharedMod)
    }

    Box(
        modifier = modalOuterMod,
        contentAlignment = if (isModalNewProduct) Alignment.Center else Alignment.TopStart
    ) {
        Box(modifier = modalCardMod) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(editorHazeState)
                    .verticalScroll(editorScrollState)
                    .padding(horizontal = 16.dp)
                    .padding(
                        top = measuredHeaderPad + 4.dp,
                        bottom = if (isModalNewProduct) 28.dp else navBottomPad + 48.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
            // Auto draft recovery banner
            AnimatedVisibility(visible = uiState.recoveredDraftAvailable) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Borrador recuperado automáticamente",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = viewModel::discardRecoveredDraft) { Text("Descartar") }
                        Button(onClick = viewModel::applyRecoveredDraft) { Text("Restaurar") }
                    }
                }
            }

            uiState.errorMessage?.let { err ->
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(err, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall)
                }
            }

            uiState.infoMessage?.let { info ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(info, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        IconButton(onClick = viewModel::clearFeedback) {
                            Icon(Icons.Rounded.Close, contentDescription = "Ocultar aviso", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            AnimatedVisibility(visible = uiState.isAiBusy) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text(
                            "Procesando con IA…",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = { viewModel.cancelAiRequest() },
                            modifier = Modifier.testTag("editor_cancel_ai_button")
                        ) {
                            Text("Cancelar")
                        }
                    }
                }
            }

            // Images strip + Photo Picker (zero broad storage permissions)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Imágenes y datos", style = MaterialTheme.typography.headlineSmall)
                    TextButton(
                        onClick = viewModel::detectColorNow,
                        enabled = !uiState.isAiBusy && uiState.imagePaths.isNotEmpty()
                    ) {
                        Icon(Icons.Rounded.ColorLens, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(uiState.detectedColorName ?: "Detectar color")
                    }
                }
                val safeSelectedIndex = selectedImageIndex.coerceIn(0, (uiState.imagePaths.size - 1).coerceAtLeast(0))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        Surface(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .size(92.dp)
                                .testTag("editor_add_photo_button")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = "Añadir foto", tint = MaterialTheme.colorScheme.primary)
                                Text("Añadir", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    items(uiState.imagePaths.size, key = { idx -> "${uiState.imagePaths[idx]}_$idx" }) { idx ->
                        val path = uiState.imagePaths[idx]
                        val isSelected = idx == safeSelectedIndex
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { selectedImageIndex = idx }
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                ProductCoverImage(
                                    relativePath = path,
                                    contentDescription = if (idx == 0) "Portada del producto" else "Foto ${idx + 1}",
                                    mediaStorage = mediaStorage,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            if (idx == 0) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = RoundedCornerShape(bottomEnd = 10.dp),
                                    modifier = Modifier.align(Alignment.TopStart)
                                ) {
                                    Text(
                                        "Portada",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Selected image action strip (all 48.dp touch targets)
                if (uiState.imagePaths.isNotEmpty()) {
                    val selectedPath = uiState.imagePaths[safeSelectedIndex]
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(
                                enabled = safeSelectedIndex > 0,
                                onClick = {
                                    viewModel.moveImageUp(safeSelectedIndex)
                                    selectedImageIndex = (safeSelectedIndex - 1).coerceAtLeast(0)
                                }
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Mover imagen antes")
                            }
                            IconButton(
                                enabled = safeSelectedIndex < uiState.imagePaths.lastIndex,
                                onClick = {
                                    viewModel.moveImageDown(safeSelectedIndex)
                                    selectedImageIndex = (safeSelectedIndex + 1).coerceAtMost(uiState.imagePaths.lastIndex)
                                }
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Mover imagen después")
                            }
                            IconButton(
                                enabled = safeSelectedIndex > 0,
                                onClick = {
                                    viewModel.setCoverImage(safeSelectedIndex)
                                    selectedImageIndex = 0
                                }
                            ) {
                                Icon(Icons.Rounded.Star, contentDescription = "Usar como portada")
                            }
                            IconButton(
                                onClick = { editingImagePath = selectedPath },
                                modifier = Modifier.testTag("editor_open_webp_sheet_button")
                            ) {
                                Icon(Icons.Rounded.Tune, contentDescription = "Editar WebP")
                            }
                            IconButton(
                                onClick = {
                                    viewModel.removeImage(selectedPath)
                                    selectedImageIndex = (safeSelectedIndex - 1).coerceAtLeast(0)
                                }
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Quitar imagen", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            // Basic info
            OutlinedTextField(
                value = uiState.name,
                onValueChange = viewModel::updateName,
                label = { Text("Nombre del producto *") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_name_input")
            )

            // Brand icon auto-detection & manual picker (CDN + local cache)
            val editorOverrides = com.example.ui.components.LocalBrandIconOverrides.current
            val editorIconSaver = com.example.ui.components.LocalBrandIconOverrideSaver.current
            var showEditorIconPicker by remember { mutableStateOf(false) }
            val editorIconKey = remember(uiState.productId, uiState.name) {
                uiState.productId?.let { com.example.domain.model.BrandIconCatalog.overrideKeyForProduct(it) }
                    ?: com.example.domain.model.BrandIconCatalog.overrideKeyForService(uiState.name)
            }
            val detectedEditorBrand = remember(uiState.name) {
                com.example.domain.model.BrandIconCatalog.resolve(uiState.name)
            }
            val activeEditorSlug = editorOverrides[editorIconKey]
            val resolvedEditorBrand = remember(activeEditorSlug, detectedEditorBrand) {
                activeEditorSlug?.let(com.example.domain.model.BrandIconCatalog.bySlug::get) ?: detectedEditorBrand
            }
            if (editorIconSaver != null) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showEditorIconPicker = true }
                        .testTag("editor_brand_icon_row")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        com.example.ui.components.BrandIconBadge(
                            serviceName = uiState.name.ifBlank { "Servicio" },
                            productId = uiState.productId,
                            explicitSlug = activeEditorSlug,
                            size = 42.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = resolvedEditorBrand?.displayName ?: "Icono de marca automático",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = when {
                                    activeEditorSlug != null -> "Personalizado · toca para cambiar o restaurar"
                                    detectedEditorBrand != null -> "Detectado automáticamente · toca para elegir otro"
                                    else -> "Toca para elegir entre ${com.example.domain.model.BrandIconCatalog.all.size} marcas"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = { showEditorIconPicker = true }) {
                            Text("Cambiar")
                        }
                    }
                }
            }
            if (showEditorIconPicker && editorIconSaver != null) {
                com.example.ui.components.BrandIconPickerSheet(
                    targetTitle = uiState.name.ifBlank { "Producto" },
                    currentOverrideSlug = activeEditorSlug,
                    detectedBrand = detectedEditorBrand,
                    onSelectSlug = { slug -> editorIconSaver(editorIconKey, slug) },
                    onDismiss = { showEditorIconPicker = false }
                )
            }

            // Suppliers at top section (mandatory business rule)
            if (providers.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Proveedores (selección general)", style = MaterialTheme.typography.titleMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        providers.forEach { prov ->
                            val selected = prov.id in uiState.selectedProviderIds
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.toggleProvider(prov.id) },
                                label = { Text(prov.name) }
                            )
                        }
                    }
                }
            }

            // Group dropdown + Gemini group assistant
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CustomSelectDropdown(
                    label = "Grupo",
                    options = groups,
                    selected = groups.firstOrNull { it.id == uiState.groupId },
                    optionLabel = { it.name },
                    onSelect = { viewModel.updateGroup(it.id) },
                    placeholder = "Sin grupo seleccionado",
                    modifier = Modifier.weight(1f),
                    testTag = "editor_group_select"
                )
                IconButton(
                    onClick = viewModel::suggestGroupWithAi,
                    enabled = !uiState.isAiBusy,
                    modifier = Modifier
                        .liquidGlass(shape = RoundedCornerShape(16.dp))
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = "Sugerir grupo con IA", tint = MaterialTheme.colorScheme.primary)
                }
            }

            // General Description + Gemini description generator
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Descripción general", style = MaterialTheme.typography.titleMedium)
                    TextButton(
                        onClick = viewModel::generateDescriptionWithAi,
                        enabled = !uiState.isAiBusy
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (uiState.isAiBusy) "Generando…" else "Mejorar con IA")
                    }
                }
                OutlinedTextField(
                    value = uiState.description,
                    onValueChange = viewModel::updateDescription,
                    placeholder = { Text("Describe el producto, estado y detalles clave…") },
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("editor_description_input")
                )
            }

            // Condition & Availability selectors
            Text("Condición", style = MaterialTheme.typography.titleMedium)
            SegmentedSlider(
                options = ProductCondition.entries,
                selected = uiState.condition,
                labelProvider = { it.label },
                onSelect = viewModel::updateCondition,
                testTagPrefix = "condition_seg"
            )

            Text("Disponibilidad", style = MaterialTheme.typography.titleMedium)
            SegmentedSlider(
                options = AvailabilityStatus.entries,
                selected = uiState.availability,
                labelProvider = { it.label },
                onSelect = viewModel::updateAvailability,
                testTagPrefix = "avail_seg"
            )

            // Commercial modality (mandatory business rules!)
            Text("Modalidad comercial", style = MaterialTheme.typography.headlineSmall)
            SegmentedSlider(
                options = CommercialModality.entries,
                selected = uiState.modality,
                labelProvider = {
                    when (it) {
                        CommercialModality.SINGLE_PRICE -> "Único"
                        CommercialModality.VARIANTS -> "Variantes"
                        CommercialModality.PLANS -> "Planes"
                    }
                },
                onSelect = viewModel::updateModality,
                testTagPrefix = "modality_seg"
            )

            var showNumericPad by remember { mutableStateOf(false) }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = uiState.primaryPriceText,
                    onValueChange = viewModel::updatePrimaryPrice,
                    label = {
                        Text(
                            if (uiState.modality == CommercialModality.SINGLE_PRICE) "Precio principal *"
                            else "Precio base (opcional)"
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1.7f)
                        .testTag("editor_price_input")
                )
                IconButton(
                    onClick = { showNumericPad = true },
                    modifier = Modifier
                        .size(48.dp)
                        .liquidGlass(shape = RoundedCornerShape(16.dp))
                        .testTag("editor_open_numpad_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Dialpad,
                        contentDescription = "Abrir teclado numérico Expressive",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                OutlinedTextField(
                    value = uiState.currency,
                    onValueChange = viewModel::updateCurrency,
                    label = { Text("Moneda") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                )
            }
            if (showNumericPad) {
                com.example.ui.components.ExpressiveNumericPadSheet(
                    title = "Precio principal",
                    initialValue = uiState.primaryPriceText,
                    suffixLabel = uiState.currency.ifBlank { "USD" },
                    onConfirm = { newVal -> viewModel.updatePrimaryPrice(newVal) },
                    onDismiss = { showNumericPad = false }
                )
            }

            // Provider sale price, real cost, and saved commission (preserved in state/DB when hidden)
            AnimatedVisibility(visible = uiState.showProviderPrices && uiState.selectedProviderIds.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(shape = RoundedCornerShape(20.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Costos, venta y ganancia por proveedor", style = MaterialTheme.typography.titleSmall)
                    uiState.selectedProviderIds.forEach { pId ->
                        val pName = providers.firstOrNull { it.id == pId }?.name ?: pId
                        val costRaw = uiState.providerCostTexts[pId].orEmpty()
                        val saleRaw = uiState.providerPriceTexts[pId].orEmpty()
                        val commRaw = uiState.providerCommissionTexts[pId].orEmpty()
                        val parsedCost = PriceFormatter.parsePositiveDouble(costRaw)
                        val parsedSale = PriceFormatter.parsePositiveDouble(saleRaw)
                            ?: PriceFormatter.parsePositiveDouble(uiState.primaryPriceText)
                        val parsedComm = PriceFormatter.parseNonNegativeAmount(commRaw)
                        val (previewProfit, previewSource) = ProviderPricingResolver.computeProfit(
                            salePrice = parsedSale,
                            costPrice = parsedCost,
                            savedCommission = parsedComm
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(pName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = costRaw,
                                        onValueChange = { viewModel.updateProviderCost(pId, it) },
                                        label = { Text("Costo prov.") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.weight(1f).testTag("editor_provider_cost_$pId")
                                    )
                                    OutlinedTextField(
                                        value = saleRaw,
                                        onValueChange = { viewModel.updateProviderPrice(pId, it) },
                                        label = { Text("Venta oferta") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.weight(1f).testTag("editor_provider_sale_$pId")
                                    )
                                }
                                OutlinedTextField(
                                    value = commRaw,
                                    onValueChange = { viewModel.updateProviderCommission(pId, it) },
                                    label = { Text("Comisión / ganancia guardada (opcional)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("editor_provider_commission_$pId")
                                )
                                Text(
                                    text = if (previewProfit != null && previewSource != null) {
                                        "Ganancia vista previa (${previewSource.label}): ${PriceFormatter.formatSigned(previewProfit, uiState.currency)}"
                                    } else {
                                        "Ganancia vista previa: Sin calcular (falta costo o comisión)"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when {
                                        previewProfit == null -> MaterialTheme.colorScheme.onSurfaceVariant
                                        previewProfit < 0.0 -> MaterialTheme.colorScheme.error
                                        else -> MaterialTheme.colorScheme.primary
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Variants / Plans editor (internal costs shown in editor only when present)
            AnimatedVisibility(visible = uiState.modality != CommercialModality.SINGLE_PRICE) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(shape = RoundedCornerShape(20.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (uiState.modality == CommercialModality.PLANS) "Planes / Perfiles" else "Variantes",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Los precios y costos por proveedor se ocultan en esta modalidad, pero se conservan guardados por si vuelves a Precio único.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    uiState.options.forEach { opt ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(opt.name, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        PriceFormatter.format(opt.price, uiState.currency) +
                                            (opt.stock?.let { " · Stock $it" }.orEmpty()),
                                        style = TechMonoStyle,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    val optPricing = remember(opt) { ProviderPricingResolver.resolveOptionPricing(opt) }
                                    if (optPricing.costPrice != null || optPricing.savedCommission != null) {
                                        Text(
                                            text = buildString {
                                                append("Costo: ")
                                                append(optPricing.costPrice?.let { PriceFormatter.format(it, uiState.currency) } ?: "Sin costo")
                                                optPricing.profit?.let { prof ->
                                                    append(" · Ganancia: ")
                                                    append(PriceFormatter.formatSigned(prof, uiState.currency))
                                                }
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (opt.features.isNotEmpty()) {
                                        Text(opt.features.joinToString(" • "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                IconButton(onClick = {
                                    optEditingId = opt.id
                                    optName = opt.name
                                    optPrice = PriceFormatter.formatInput(opt.price)
                                    optStock = opt.stock?.toString().orEmpty()
                                    optFeatures = opt.features.joinToString(", ")
                                    optCost = opt.costText
                                    optCommission = opt.commissionText
                                }) { Icon(Icons.Rounded.Edit, contentDescription = "Editar opción") }
                                IconButton(onClick = { viewModel.removeOption(opt.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Eliminar opción", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = optName,
                        onValueChange = { optName = it },
                        label = { Text(if (uiState.modality == CommercialModality.PLANS) "Nombre del plan" else "Nombre de variante") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = optPrice,
                            onValueChange = { optPrice = it },
                            label = { Text("Precio") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = optStock,
                            onValueChange = { optStock = it },
                            label = { Text("Stock") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(0.8f)
                        )
                    }
                    OutlinedTextField(
                        value = optFeatures,
                        onValueChange = { optFeatures = it },
                        label = { Text("Características (separadas por coma)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(optCost, { optCost = it }, label = { Text("Costo proveedor") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                        OutlinedTextField(optCommission, { optCommission = it }, label = { Text("Comisión") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    }
                    if (optEditingId != null) TextButton(onClick = {
                        optEditingId = null; optName = ""; optPrice = ""; optStock = ""; optFeatures = ""; optCost = ""; optCommission = ""
                    }) { Text("Cancelar edición") }
                    OutlinedButton(
                        onClick = {
                            if (viewModel.addOption(optName, optPrice, optStock, optFeatures, optCost, optCommission, optEditingId)) {
                                optEditingId = null; optName = ""; optPrice = ""; optStock = ""; optFeatures = ""; optCost = ""; optCommission = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (optEditingId != null) "Guardar opción" else if (uiState.modality == CommercialModality.PLANS) "Añadir plan" else "Añadir variante")
                    }
                }
            }

            // Inline editable feature capsule tags (feature-tags.js equivalent)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Etiquetas editables", style = MaterialTheme.typography.headlineSmall)
                    TextButton(
                        enabled = !uiState.isAiBusy,
                        onClick = { viewModel.suggestTagsWithAi(allCatalogTags) },
                        modifier = Modifier.testTag("editor_suggest_tags_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Sugerir etiquetas")
                    }
                }
                if (uiState.suggestedTags.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        uiState.suggestedTags.forEach { suggested ->
                            FilterChip(
                                selected = false,
                                onClick = { viewModel.addTag(suggested) },
                                label = { Text("+ $suggested") }
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newTagInput,
                        onValueChange = { newTagInput = it },
                        placeholder = { Text("Ej: Garantía 6 meses") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            if (newTagInput.isNotBlank()) {
                                viewModel.addTag(newTagInput)
                                newTagInput = ""
                                if (VisualPrefs.tactile) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (newTagInput.isNotBlank()) {
                                viewModel.addTag(newTagInput)
                                newTagInput = ""
                                if (VisualPrefs.tactile) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        },
                        modifier = Modifier.height(52.dp)
                    ) { Icon(Icons.Rounded.Add, contentDescription = "Añadir etiqueta") }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    uiState.tags.forEachIndexed { index, tag ->
                        if (editingTagIndex == index) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(start = 10.dp, end = 2.dp)
                                ) {
                                    BasicTextField(
                                        value = editingTagValue,
                                        onValueChange = { editingTagValue = it },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.labelLarge.copy(
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        ),
                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(onDone = {
                                            viewModel.updateTag(index, editingTagValue)
                                            editingTagIndex = -1
                                            if (VisualPrefs.tactile) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }),
                                        modifier = Modifier.width(104.dp)
                                    )
                                    IconButton(
                                        enabled = index > 0,
                                        onClick = {
                                            viewModel.moveTagUp(index)
                                            editingTagIndex = (index - 1).coerceAtLeast(0)
                                        }
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Mover etiqueta antes", modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(
                                        enabled = index < uiState.tags.lastIndex,
                                        onClick = {
                                            viewModel.moveTagDown(index)
                                            editingTagIndex = (index + 1).coerceAtMost(uiState.tags.lastIndex)
                                        }
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Mover etiqueta después", modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(onClick = {
                                        viewModel.updateTag(index, editingTagValue)
                                        editingTagIndex = -1
                                        if (VisualPrefs.tactile) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }) {
                                        Icon(Icons.Rounded.Check, contentDescription = "Confirmar etiqueta", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { editingTagIndex = -1 }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Cancelar edición", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        } else {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.clickable {
                                    editingTagIndex = index
                                    editingTagValue = tag
                                }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                                ) {
                                    Text(
                                        text = tag,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    IconButton(onClick = { viewModel.removeTag(index) }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Quitar etiqueta", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isModalNewProduct) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
            ) {
                TopAppBar(
                    title = {
                        Text(
                            text = "Nuevo producto",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = handleBack, modifier = Modifier.testTag("editor_back_button")) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Cerrar",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    },
                    actions = {
                        Button(
                            onClick = {
                                if (VisualPrefs.tactile) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.saveProduct(providers)
                            },
                            enabled = !uiState.isSaving,
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .height(48.dp)
                                .testTag("editor_save_button")
                        ) {
                            if (uiState.isSaving) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Guardar")
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                    windowInsets = WindowInsets(0, 0, 0, 0)
                )
            }
        } else {
            FloatingTopBlurHeader(
                hazeState = editorHazeState,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .onSizeChanged { editorHeaderHeightPx = it.height }
            ) {
                TopAppBar(
                    title = {
                        Text(
                            if (uiState.isEditingExisting) "Editar producto" else "Nuevo producto",
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = handleBack, modifier = Modifier.testTag("editor_back_button")) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Volver",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    },
                    actions = {
                        Button(
                            onClick = {
                                if (VisualPrefs.tactile) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.saveProduct(providers)
                            },
                            enabled = !uiState.isSaving,
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .height(48.dp)
                                .testTag("editor_save_button")
                        ) {
                            if (uiState.isSaving) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Guardar")
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                    windowInsets = WindowInsets(0, 0, 0, 0)
                )
            }

            ProgressiveBottomBlurBand(
                hazeState = editorHazeState,
                targetVisibility = rememberBottomScrollBlurFactor(editorScrollState),
                height = navBottomPad + 42.dp,
                edgeBg = edgeBg
            )

            val editorFocusManager = androidx.compose.ui.platform.LocalFocusManager.current
            val editorKeyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
            val isEditorImeOpen = WindowInsets.ime.getBottom(density) > 0
            com.example.ui.components.ExpressiveImeAccessoryBar(
                visible = isEditorImeOpen,
                quickChips = listOf("Pro", "Plus", "Premium", "Family", "4K", "1 mes"),
                onQuickChip = { suffix ->
                    val curr = uiState.name.trimEnd()
                    if (!curr.contains(suffix, ignoreCase = true)) {
                        viewModel.updateName(if (curr.isEmpty()) suffix else "$curr $suffix")
                    }
                },
                onDone = {
                    editorKeyboard?.hide()
                    editorFocusManager.clearFocus()
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
        }
    }

    editingImagePath?.let { path ->
        ImageEditorSheet(
            relativePath = path,
            mediaStorage = mediaStorage,
            onDismiss = { editingImagePath = null },
            onApply = { tempFile ->
                viewModel.applyEditedImage(path, tempFile)
                editingImagePath = null
            }
        )
    }
}
