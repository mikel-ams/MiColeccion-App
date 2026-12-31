package com.example.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.local.MediaStorageManager
import com.example.domain.logic.PriceFormatter
import com.example.domain.logic.ProviderPricingResolver
import com.example.domain.logic.ResolvedProviderOffer
import com.example.domain.model.AvailabilityStatus
import com.example.domain.model.CatalogProvider
import com.example.domain.model.Product
import com.example.domain.model.ProductCondition
import com.example.ui.theme.LocalGlassSettings
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.theme.PriceMonoLarge
import com.example.ui.theme.PriceMonoMedium
import com.example.ui.theme.liquidGlass

@OptIn(ExperimentalSharedTransitionApi::class)
@Suppress("UNUSED_PARAMETER")
@Composable
fun Modifier.optionalSharedCardBounds(
    key: String,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
    clipShape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(22.dp)
): Modifier {
    val reduceMotion = LocalGlassSettings.current.reduceMotion
    if (reduceMotion || sharedTransitionScope == null || animatedVisibilityScope == null) return this
    return with(sharedTransitionScope) {
        this@optionalSharedCardBounds.sharedBounds(
            sharedContentState = rememberSharedContentState(key = "card_$key"),
            animatedVisibilityScope = animatedVisibilityScope,
            boundsTransform = androidx.compose.animation.BoundsTransform { _, _ -> GelMotion.smooth() },
            resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds()
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.optionalSharedImageElement(
    key: String,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
    clipShape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(16.dp)
): Modifier {
    val reduceMotion = LocalGlassSettings.current.reduceMotion
    if (reduceMotion || sharedTransitionScope == null || animatedVisibilityScope == null) return this
    return with(sharedTransitionScope) {
        this@optionalSharedImageElement.sharedElement(
            sharedContentState = rememberSharedContentState(key = "img_$key"),
            animatedVisibilityScope = animatedVisibilityScope,
            boundsTransform = androidx.compose.animation.BoundsTransform { _, _ -> GelMotion.smooth() },
            clipInOverlayDuringTransition = OverlayClip(clipShape),
            zIndexInOverlay = 1f
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.optionalSharedTitleBounds(
    key: String,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?
): Modifier {
    val reduceMotion = LocalGlassSettings.current.reduceMotion
    if (reduceMotion || sharedTransitionScope == null || animatedVisibilityScope == null) return this
    return with(sharedTransitionScope) {
        this@optionalSharedTitleBounds.sharedBounds(
            sharedContentState = rememberSharedContentState(key = "title_$key"),
            animatedVisibilityScope = animatedVisibilityScope,
            boundsTransform = androidx.compose.animation.BoundsTransform { _, _ -> GelMotion.smooth() },
            resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(),
            zIndexInOverlay = 2f
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.optionalSharedPartBounds(
    key: String?,
    part: String,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?
): Modifier {
    if (key == null || LocalGlassSettings.current.reduceMotion || sharedTransitionScope == null || animatedVisibilityScope == null) return this
    return with(sharedTransitionScope) {
        this@optionalSharedPartBounds.sharedBounds(
            sharedContentState = rememberSharedContentState(key = "part_${key}_$part"),
            animatedVisibilityScope = animatedVisibilityScope,
            boundsTransform = androidx.compose.animation.BoundsTransform { _, _ -> GelMotion.smooth() },
            resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(),
            zIndexInOverlay = 2f
        )
    }
}

@Composable
fun ProductCoverImage(
    relativePath: String?,
    contentDescription: String,
    mediaStorage: MediaStorageManager,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current
    val file = remember(relativePath) {
        relativePath?.let { mediaStorage.resolveSafeMediaFile(it) }?.takeIf { it.exists() }
    }

    if (file != null) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(file)
                .crossfade(true)
                .build(),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier.background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.surfaceContainerHigh,
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                )
            ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Inventory2,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.60f),
                modifier = Modifier.size(34.dp)
            )
        }
    }
}

@Composable
fun AvailabilityBadge(
    status: AvailabilityStatus,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val semantic = LocalSemanticColors.current
    val (bg, fg, icon) = when (status) {
        AvailabilityStatus.AVAILABLE -> Triple(semantic.availableContainer, semantic.available, Icons.Rounded.CheckCircle)
        AvailabilityStatus.OUT_OF_STOCK -> Triple(semantic.outOfStockContainer, semantic.outOfStock, Icons.Rounded.Cancel)
        AvailabilityStatus.ON_ORDER -> Triple(semantic.onOrderContainer, semantic.onOrder, Icons.Rounded.Schedule)
    }
    val animBg by animateColorAsState(bg, label = "avail_bg")
    val animFg by animateColorAsState(fg, label = "avail_fg")

    Surface(
        color = animBg,
        contentColor = animFg,
        shape = CircleShape,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 8.dp else 10.dp,
                vertical = if (compact) 3.dp else 4.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = animFg,
                modifier = Modifier.size(if (compact) 12.dp else 14.dp)
            )
            Text(
                text = status.label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = animFg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ConditionPill(condition: ProductCondition, modifier: Modifier = Modifier) {
    val bg = if (condition == ProductCondition.NEW) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }
    val fg = if (condition == ProductCondition.NEW) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }
    Surface(color = bg, contentColor = fg, shape = CircleShape, modifier = modifier) {
        Text(
            text = condition.label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            maxLines = 1
        )
    }
}

internal fun extractProductHighlights(product: Product): List<String> {
    val tags = product.tags
        .map { it.trim() }
        .filter { it.isNotEmpty() }
    return tags.distinctBy { it.lowercase() }
}

private fun resolveProviderOffers(
    product: Product,
    providers: List<CatalogProvider>
): List<ResolvedProviderOffer> = ProviderPricingResolver.resolveOffers(product, providers)

@Composable
fun ProviderPriceChip(
    providerName: String,
    price: Double?,
    currency: String,
    modifier: Modifier = Modifier,
    isCost: Boolean = false
) {
    val label = when {
        price != null && price > 0.0 && isCost -> "$providerName · Costo ${PriceFormatter.format(price, currency)}"
        price != null && price > 0.0 -> "$providerName · ${PriceFormatter.format(price, currency)}"
        isCost -> "$providerName · Sin costo"
        else -> providerName
    }
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f),
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shape = CircleShape,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Storefront,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ProviderCountChip(
    text: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.88f),
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        shape = CircleShape,
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

/**
 * Expressive M3 Carousel card with full-bleed cover image, bottom readability scrim,
 * condition badge, crisp high-contrast title/price, and shared-element support.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun ExpressiveCarouselCard(
    product: Product,
    mediaStorage: MediaStorageManager,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    sharedKey: String? = null,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null
) {
    val carouselShape = RoundedCornerShape(26.dp)
    val cardMod = if (sharedKey != null) {
        modifier.optionalSharedCardBounds(sharedKey, sharedTransitionScope, animatedVisibilityScope, carouselShape)
    } else {
        modifier
    }
    val imgMod = if (sharedKey != null) {
        Modifier
            .fillMaxSize()
            .optionalSharedImageElement(sharedKey, sharedTransitionScope, animatedVisibilityScope, carouselShape)
    } else {
        Modifier.fillMaxSize()
    }
    val titleMod = if (sharedKey != null) {
        Modifier.optionalSharedTitleBounds(sharedKey, sharedTransitionScope, animatedVisibilityScope)
    } else {
        Modifier
    }

    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = cardMod
            .fillMaxSize()
            .pressBounce(interactionSource, targetScale = 0.965f)
            .testTag("carousel_card_${product.id}")
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick
            )
    ) {
        ProductCoverImage(
            relativePath = product.coverImagePath,
            contentDescription = product.name,
            mediaStorage = mediaStorage,
            modifier = imgMod
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.08f),
                        0.45f to Color.Transparent,
                        0.72f to Color.Black.copy(alpha = 0.56f),
                        1.0f to Color.Black.copy(alpha = 0.84f)
                    )
                )
        )
        ConditionPill(
            condition = product.condition,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
                .optionalSharedPartBounds(sharedKey, "condition", sharedTransitionScope, animatedVisibilityScope)
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = product.name,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = titleMod
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = PriceFormatter.format(
                        product.displayPrice,
                        product.currency,
                        prefixFrom = product.hasMultiplePrices
                    ),
                    modifier = Modifier.optionalSharedPartBounds(sharedKey, "price", sharedTransitionScope, animatedVisibilityScope),
                    style = PriceMonoMedium,
                    color = Color(0xFFFFD8A6),
                    maxLines = 1
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalSharedTransitionApi::class)
@Composable
fun CatalogGridCard(
    product: Product,
    mediaStorage: MediaStorageManager,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    providers: List<CatalogProvider> = emptyList(),
    sharedKey: String = "grid_${product.id}",
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    hideInternalCosts: Boolean = false
) {
    val shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
    val imgShape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 12.dp, bottomEnd = 12.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val highlights = remember(product.options, product.tags) { extractProductHighlights(product) }
    val providerOffers = remember(product.providerPrices, product.providerIds, product.primaryPrice, providers) {
        resolveProviderOffers(product, providers)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .pressBounce(interactionSource, targetScale = 0.97f)
            .optionalSharedCardBounds(sharedKey, sharedTransitionScope, animatedVisibilityScope, shape)
            .liquidGlass(shape = shape, borderWidth = 1.dp)
            .testTag("product_card_${product.id}")
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick
            )
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(imgShape)
        ) {
            ProductCoverImage(
                relativePath = product.coverImagePath,
                contentDescription = product.name,
                mediaStorage = mediaStorage,
                modifier = Modifier
                    .fillMaxSize()
                    .optionalSharedImageElement(sharedKey, sharedTransitionScope, animatedVisibilityScope, imgShape)
            )
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ConditionPill(condition = product.condition, modifier = Modifier.optionalSharedPartBounds(sharedKey, "condition", sharedTransitionScope, animatedVisibilityScope))
            }
            if (product.options.isNotEmpty()) {
                Surface(
                    color = Color.Black.copy(alpha = 0.65f),
                    contentColor = Color.White,
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .optionalSharedPartBounds(sharedKey, "options", sharedTransitionScope, animatedVisibilityScope)
                ) {
                    Text(
                        text = "${product.options.size} opc.",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        // 1. Precio
        Text(
            text = PriceFormatter.format(
                product.displayPrice,
                product.currency,
                prefixFrom = product.hasMultiplePrices
            ),
            modifier = Modifier.optionalSharedPartBounds(sharedKey, "price", sharedTransitionScope, animatedVisibilityScope),
            style = PriceMonoLarge.copy(fontWeight = FontWeight.ExtraBold),
            color = MaterialTheme.colorScheme.primary,
            maxLines = 2
        )
        // 2. Título
        Text(
            text = product.name,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.optionalSharedTitleBounds(sharedKey, sharedTransitionScope, animatedVisibilityScope)
        )
        // 3. Features y Características
        if (highlights.isNotEmpty()) {
            Text(
                text = highlights.take(3).joinToString(" · "),
                    modifier = Modifier.optionalSharedPartBounds(sharedKey, "summary", sharedTransitionScope, animatedVisibilityScope),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        } else if (product.description.isNotBlank()) {
            Text(
                text = product.description,
                    modifier = Modifier.optionalSharedPartBounds(sharedKey, "summary", sharedTransitionScope, animatedVisibilityScope),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        // 4. Proveedor chip con icono y precio
        if (providerOffers.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.optionalSharedPartBounds(sharedKey, "providers", sharedTransitionScope, animatedVisibilityScope),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                providerOffers.take(2).forEach { offer ->
                    ProviderPriceChip(
                        providerName = offer.providerName,
                        price = null,
                        currency = product.currency,
                        isCost = false
                    )
                }
                if (providerOffers.size > 2) {
                    ProviderCountChip(text = "+${providerOffers.size - 2} prov.")
                } else if (providerOffers.size > 1) {
                    ProviderCountChip(text = "${providerOffers.size} prov.")
                }
            }
        }
        AvailabilityBadge(status = product.availability, modifier = Modifier.optionalSharedPartBounds(sharedKey, "availability", sharedTransitionScope, animatedVisibilityScope), compact = true)
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalSharedTransitionApi::class)
@Composable
fun CatalogListRow(
    product: Product,
    mediaStorage: MediaStorageManager,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    providers: List<CatalogProvider> = emptyList(),
    sharedKey: String = "list_${product.id}",
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    hideInternalCosts: Boolean = false
) {
    val rowShape = RoundedCornerShape(20.dp)
    val thumbShape = RoundedCornerShape(14.dp)
    val highlights = remember(product.options, product.tags) { extractProductHighlights(product) }
    val providerOffers = remember(product.providerPrices, product.providerIds, product.primaryPrice, providers) {
        resolveProviderOffers(product, providers)
    }

    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .pressBounce(interactionSource, targetScale = 0.975f)
            .optionalSharedCardBounds(sharedKey, sharedTransitionScope, animatedVisibilityScope, rowShape)
            .liquidGlass(shape = rowShape, borderWidth = 1.dp)
            .testTag("product_row_${product.id}")
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick
            )
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ProductCoverImage(
            relativePath = product.coverImagePath,
            contentDescription = product.name,
            mediaStorage = mediaStorage,
            modifier = Modifier
                .size(82.dp)
                .clip(thumbShape)
                .optionalSharedImageElement(sharedKey, sharedTransitionScope, animatedVisibilityScope, thumbShape)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            // 1. Precio
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = PriceFormatter.format(
                        product.displayPrice,
                        product.currency,
                        prefixFrom = product.hasMultiplePrices
                    ),
                    modifier = Modifier.optionalSharedPartBounds(sharedKey, "price", sharedTransitionScope, animatedVisibilityScope),
                    style = PriceMonoLarge.copy(
                        fontSize = PriceMonoMedium.fontSize,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
                AvailabilityBadge(status = product.availability, modifier = Modifier.optionalSharedPartBounds(sharedKey, "availability", sharedTransitionScope, animatedVisibilityScope), compact = true)
            }
            // 2. Título
            Text(
                text = product.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.optionalSharedTitleBounds(sharedKey, sharedTransitionScope, animatedVisibilityScope)
            )
            // 3. Features y Características
            val detailLine = when {
                highlights.isNotEmpty() -> highlights.take(4).joinToString(" · ")
                product.description.isNotBlank() -> product.description
                else -> product.groupName.orEmpty()
            }
            if (detailLine.isNotBlank()) {
                Text(
                    text = detailLine,
                    modifier = Modifier.optionalSharedPartBounds(sharedKey, "summary", sharedTransitionScope, animatedVisibilityScope),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            // 4. Proveedor chip con icono, costo real y conteo
            if (providerOffers.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.optionalSharedPartBounds(sharedKey, "providers", sharedTransitionScope, animatedVisibilityScope),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    providerOffers.take(2).forEach { offer ->
                        ProviderPriceChip(
                            providerName = offer.providerName,
                            price = null,
                            currency = product.currency,
                            isCost = false
                        )
                    }
                    if (providerOffers.size > 2) {
                        ProviderCountChip(text = "+${providerOffers.size - 2} prov.")
                    } else if (providerOffers.size > 1) {
                        ProviderCountChip(text = "${providerOffers.size} prov.")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun CatalogCompactRow(
    product: Product,
    mediaStorage: MediaStorageManager,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    providers: List<CatalogProvider> = emptyList(),
    sharedKey: String = "compact_${product.id}",
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    hideInternalCosts: Boolean = false
) {
    val compactShape = RoundedCornerShape(16.dp)
    val compactImgShape = RoundedCornerShape(10.dp)
    val highlights = remember(product.options, product.tags) { extractProductHighlights(product) }
    val providerOffers = remember(product.providerPrices, product.providerIds, product.primaryPrice, providers) {
        resolveProviderOffers(product, providers)
    }
    val firstProvider = providerOffers.firstOrNull()

    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .pressBounce(interactionSource, targetScale = 0.98f)
            .optionalSharedCardBounds(sharedKey, sharedTransitionScope, animatedVisibilityScope, compactShape)
            .liquidGlass(shape = compactShape, borderWidth = 0.85.dp)
            .testTag("product_compact_${product.id}")
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ProductCoverImage(
            relativePath = product.coverImagePath,
            contentDescription = product.name,
            mediaStorage = mediaStorage,
            modifier = Modifier
                .size(48.dp)
                .clip(compactImgShape)
                .optionalSharedImageElement(sharedKey, sharedTransitionScope, animatedVisibilityScope, compactImgShape)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            // 1. Precio
            Text(
                text = PriceFormatter.format(
                    product.displayPrice,
                    product.currency,
                    prefixFrom = product.hasMultiplePrices
                ),
                modifier = Modifier.optionalSharedPartBounds(sharedKey, "price", sharedTransitionScope, animatedVisibilityScope),
                style = PriceMonoMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1
            )
            // 2. Título
            Text(
                text = product.name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.optionalSharedTitleBounds(sharedKey, sharedTransitionScope, animatedVisibilityScope)
            )
            // 3. Features y Características
            val line = when {
                highlights.isNotEmpty() -> highlights.take(2).joinToString(" · ")
                product.description.isNotBlank() -> product.description
                else -> product.groupName.orEmpty()
            }
            if (line.isNotBlank()) {
                Text(
                    text = line,
                    modifier = Modifier.optionalSharedPartBounds(sharedKey, "summary", sharedTransitionScope, animatedVisibilityScope),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            // 4. Proveedor chip con icono, costo real y conteo
            if (firstProvider != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProviderPriceChip(
                        providerName = firstProvider.providerName,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .optionalSharedPartBounds(sharedKey, "providers", sharedTransitionScope, animatedVisibilityScope),
                        price = null,
                        currency = product.currency,
                        isCost = false
                    )
                    if (providerOffers.size > 1) {
                        ProviderCountChip(text = "+${providerOffers.size - 1}")
                    }
                }
            }
        }
        AvailabilityBadge(status = product.availability, modifier = Modifier.optionalSharedPartBounds(sharedKey, "availability", sharedTransitionScope, animatedVisibilityScope), compact = true)
    }
}

@Composable
fun SectionHeaderRow(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    trailingText: String? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        if (trailingText != null) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                RollingCounterText(
                    text = trailingText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = com.example.ui.theme.SpaceMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}
