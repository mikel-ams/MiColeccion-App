package com.example.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import com.example.domain.model.AvailabilityStatus
import com.example.domain.model.Product
import com.example.domain.model.ProductCondition
import com.example.ui.theme.LocalGlassSettings
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.theme.PriceMonoLarge
import com.example.ui.theme.PriceMonoMedium
import com.example.ui.theme.liquidGlass

@OptIn(ExperimentalSharedTransitionApi::class)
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
            resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(),
            clipInOverlayDuringTransition = OverlayClip(clipShape)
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
            clipInOverlayDuringTransition = OverlayClip(clipShape)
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
            resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds()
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

    Box(
        modifier = cardMod
            .fillMaxSize()
            .testTag("carousel_card_${product.id}")
            .clickable(onClick = onClick)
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
    sharedKey: String = "grid_${product.id}",
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null
) {
    val shape = RoundedCornerShape(22.dp)
    val imgShape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .optionalSharedCardBounds(sharedKey, sharedTransitionScope, animatedVisibilityScope, shape)
            .liquidGlass(shape = shape, borderWidth = 1.dp)
            .testTag("product_card_${product.id}")
            .clickable(onClick = onClick)
            .padding(10.dp)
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
                ConditionPill(condition = product.condition)
            }
            if (product.options.isNotEmpty()) {
                Surface(
                    color = Color.Black.copy(alpha = 0.65f),
                    contentColor = Color.White,
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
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
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = product.name,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.optionalSharedTitleBounds(sharedKey, sharedTransitionScope, animatedVisibilityScope)
        )
        product.groupName?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = PriceFormatter.format(
                product.displayPrice,
                product.currency,
                prefixFrom = product.hasMultiplePrices
            ),
            style = PriceMonoMedium,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(6.dp))
        AvailabilityBadge(status = product.availability, compact = true)
        if (product.tags.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                product.tags.take(2).forEach { tag ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = tag,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun CatalogListRow(
    product: Product,
    mediaStorage: MediaStorageManager,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    sharedKey: String = "list_${product.id}",
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null
) {
    val rowShape = RoundedCornerShape(20.dp)
    val thumbShape = RoundedCornerShape(14.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .optionalSharedCardBounds(sharedKey, sharedTransitionScope, animatedVisibilityScope, rowShape)
            .liquidGlass(shape = rowShape, borderWidth = 1.dp)
            .testTag("product_row_${product.id}")
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ProductCoverImage(
            relativePath = product.coverImagePath,
            contentDescription = product.name,
            mediaStorage = mediaStorage,
            modifier = Modifier
                .size(76.dp)
                .clip(thumbShape)
                .optionalSharedImageElement(sharedKey, sharedTransitionScope, animatedVisibilityScope, thumbShape)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ConditionPill(condition = product.condition)
                product.groupName?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = product.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.optionalSharedTitleBounds(sharedKey, sharedTransitionScope, animatedVisibilityScope)
            )
            Spacer(modifier = Modifier.height(4.dp))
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
                    style = PriceMonoLarge.copy(fontSize = PriceMonoMedium.fontSize),
                    color = MaterialTheme.colorScheme.primary
                )
                AvailabilityBadge(status = product.availability, compact = true)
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
    sharedKey: String = "compact_${product.id}",
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null
) {
    val compactShape = RoundedCornerShape(16.dp)
    val compactImgShape = RoundedCornerShape(10.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .optionalSharedCardBounds(sharedKey, sharedTransitionScope, animatedVisibilityScope, compactShape)
            .liquidGlass(shape = compactShape, borderWidth = 0.85.dp)
            .testTag("product_compact_${product.id}")
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ProductCoverImage(
            relativePath = product.coverImagePath,
            contentDescription = product.name,
            mediaStorage = mediaStorage,
            modifier = Modifier
                .size(44.dp)
                .clip(compactImgShape)
                .optionalSharedImageElement(sharedKey, sharedTransitionScope, animatedVisibilityScope, compactImgShape)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = product.name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.optionalSharedTitleBounds(sharedKey, sharedTransitionScope, animatedVisibilityScope)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = product.condition.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                product.groupName?.let {
                    Text(
                        text = "· $it",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = PriceFormatter.format(
                    product.displayPrice,
                    product.currency,
                    prefixFrom = product.hasMultiplePrices
                ),
                style = PriceMonoMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1
            )
            AvailabilityBadge(status = product.availability, compact = true)
        }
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
            Text(
                text = trailingText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
