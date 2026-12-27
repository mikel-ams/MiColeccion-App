package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.MediaStorageManager
import com.example.domain.logic.PriceFormatter
import com.example.domain.model.CommercialModality
import com.example.domain.model.MuseExportRecord
import com.example.domain.model.Product
import com.example.ui.components.FloatingTopBlurHeader
import com.example.ui.components.GelMotion
import com.example.ui.components.ProductCoverImage
import com.example.ui.theme.LocalGlassSettings
import com.example.ui.theme.PriceMonoMedium
import com.example.ui.theme.TechMonoStyle
import com.example.ui.theme.glassTopHighlight
import com.example.ui.theme.liquidGlass
import com.example.ui.viewmodel.MuseUiState
import com.example.ui.viewmodel.ZipAndMuseViewModel
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class MuseTab(val label: String) {
    BUILDER("Armar"),
    HISTORY("Historial")
}

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalLayoutApi::class
)
@Composable
fun MuseScreen(
    products: List<Product>,
    uiState: MuseUiState,
    history: List<MuseExportRecord>,
    viewModel: ZipAndMuseViewModel,
    mediaStorage: MediaStorageManager,
    onOpenDrawer: () -> Unit
) {
    var activeTab by remember { mutableStateOf(MuseTab.BUILDER) }
    val glass = LocalGlassSettings.current
    val headerHazeState = rememberHazeState()
    val density = LocalDensity.current
    var headerHeightPx by remember { mutableIntStateOf(0) }
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val measuredHeaderPad = if (headerHeightPx > 0) with(density) { headerHeightPx.toDp() } else statusTop + 62.dp

    val organicShape = MaterialShapes.Cookie9Sided.toShape()

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(headerHazeState)
        ) {
            if (activeTab == MuseTab.BUILDER) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = measuredHeaderPad + 8.dp,
                        bottom = 120.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "muse_expressive_summary") {
                        MuseSummaryCard(
                            uiState = uiState,
                            totalProducts = products.size,
                            organicShape = organicShape,
                            reduceMotion = glass.reduceMotion,
                            onLabelChange = viewModel::updateMuseLabel,
                            onSelectAll = { viewModel.selectAllForMuse(products) },
                            onClearSelection = viewModel::clearMuseSelection,
                            onOpenPreview = { viewModel.setMusePreviewVisible(true, products) },
                            onShareZip = {
                                viewModel.generateMuseZip(
                                    products,
                                    shareImmediately = true,
                                    saveToDownloads = false
                                )
                            },
                            onSaveZip = {
                                viewModel.generateMuseZip(
                                    products,
                                    shareImmediately = false,
                                    saveToDownloads = true
                                )
                            }
                        )
                    }

                    if (products.isEmpty()) {
                        item(key = "muse_empty_products") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(organicShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.FolderZip,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                                Text("Aún no hay productos", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    "Importa un ZIP o crea productos para empaquetar tu lista Muse.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(products, key = { it.id }) { prod ->
                            val isChecked = prod.id in uiState.selectedProductIds
                            MuseProductSelectionCard(
                                product = prod,
                                isChecked = isChecked,
                                selectedOptionIds = uiState.selectedOptionIds,
                                mediaStorage = mediaStorage,
                                reduceMotion = glass.reduceMotion,
                                onToggleProduct = { viewModel.toggleMuseProduct(prod, products) },
                                onToggleOption = { optionId ->
                                    viewModel.toggleMuseOption(prod, optionId, products)
                                }
                            )
                        }
                    }
                }
            } else {
                val fmt = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()) }
                if (history.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = measuredHeaderPad + 32.dp, start = 32.dp, end = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(organicShape)
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Text("Sin exportaciones previas", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Cada ZIP de Muse que generes se guardará aquí.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = measuredHeaderPad + 8.dp,
                            bottom = 120.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(history, key = { it.id }) { record ->
                            MuseHistoryCard(
                                record = record,
                                dateText = fmt.format(Date(record.createdAt)),
                                organicShape = organicShape,
                                onShare = { viewModel.reshareFromHistory(record, products) },
                                onDuplicate = {
                                    viewModel.duplicateFromHistory(record, products)
                                    activeTab = MuseTab.BUILDER
                                },
                                onDelete = { viewModel.deleteMuseHistory(record.id) }
                            )
                        }
                    }
                }
            }
        }

        // Compact single-row floating header with pure progressive blur
        FloatingTopBlurHeader(
            hazeState = headerHazeState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .onSizeChanged { headerHeightPx = it.height }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onOpenDrawer) {
                    Icon(Icons.Rounded.Menu, contentDescription = "Abrir menú")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Muse",
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (activeTab == MuseTab.BUILDER) {
                            "${uiState.selectedProductIds.size} selec. · offline"
                        } else {
                            "${history.size} paquete(s)"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                CompactMuseTabSwitcher(
                    activeTab = activeTab,
                    onSelect = { activeTab = it },
                    reduceMotion = glass.reduceMotion
                )
            }
        }
    }

    if (uiState.isPreviewVisible) {
        ModalBottomSheet(
            onDismissRequest = { viewModel.setMusePreviewVisible(false, products) },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Vista previa unificada Muse", style = MaterialTheme.typography.headlineSmall)
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = uiState.previewMarkdown,
                        style = TechMonoStyle,
                        modifier = Modifier.padding(14.dp)
                    )
                }
                Button(
                    onClick = {
                        viewModel.setMusePreviewVisible(false, products)
                        viewModel.generateMuseZip(products, shareImmediately = true, saveToDownloads = false)
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Generar y compartir ahora")
                }
            }
        }
    }
}

@Composable
private fun CompactMuseTabSwitcher(
    activeTab: MuseTab,
    onSelect: (MuseTab) -> Unit,
    reduceMotion: Boolean
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
        modifier = Modifier.glassTopHighlight(shape = CircleShape, strokeWidth = 0.9.dp, intensity = 0.72f)
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MuseTab.entries.forEach { tab ->
                val selected = activeTab == tab
                val bg by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    animationSpec = if (reduceMotion) tween(0) else GelMotion.snappy(),
                    label = "muse_tab_bg"
                )
                val fg by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = if (reduceMotion) tween(0) else GelMotion.snappy(),
                    label = "muse_tab_fg"
                )
                Box(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(CircleShape)
                        .clickable { onSelect(tab) }
                        .padding(horizontal = 2.dp)
                        .testTag("muse_tab_${tab.name}"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .height(34.dp)
                            .clip(CircleShape)
                            .background(bg)
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = fg,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MuseSummaryCard(
    uiState: MuseUiState,
    totalProducts: Int,
    organicShape: androidx.compose.ui.graphics.Shape,
    reduceMotion: Boolean,
    onLabelChange: (String) -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onOpenPreview: () -> Unit,
    onShareZip: () -> Unit,
    onSaveZip: () -> Unit
) {
    val selectedCount = uiState.selectedProductIds.size
    val optionsCount = uiState.selectedOptionIds.size
    val hasSelection = selectedCount > 0

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlass(shape = RoundedCornerShape(26.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                        Color.Transparent,
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.20f)
                    )
                ),
                shape = RoundedCornerShape(26.dp)
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Expressive header with organic badge + animated counters
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(organicShape)
                    .background(
                        if (hasSelection) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceContainerHighest
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderZip,
                    contentDescription = null,
                    tint = if (hasSelection) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedCounterPill(
                    count = selectedCount,
                    label = "de $totalProducts prod.",
                    emphasized = hasSelection,
                    reduceMotion = reduceMotion
                )
                AnimatedCounterPill(
                    count = optionsCount,
                    label = "variantes",
                    emphasized = optionsCount > 0,
                    reduceMotion = reduceMotion
                )
            }
        }

        OutlinedTextField(
            value = uiState.packageLabel,
            onValueChange = onLabelChange,
            label = { Text("Nombre del paquete") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            leadingIcon = {
                Icon(Icons.Rounded.FolderZip, contentDescription = null, modifier = Modifier.size(18.dp))
            },
            modifier = Modifier.fillMaxWidth()
        )

        // Quick action chips row
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "muse_chip_all") {
                AssistChip(
                    onClick = onSelectAll,
                    label = { Text("Todos") },
                    leadingIcon = { Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
            }
            item(key = "muse_chip_clear") {
                AssistChip(
                    onClick = onClearSelection,
                    enabled = hasSelection,
                    label = { Text("Limpiar") },
                    leadingIcon = { Icon(Icons.Rounded.ClearAll, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
            }
            item(key = "muse_chip_preview") {
                AssistChip(
                    onClick = onOpenPreview,
                    enabled = hasSelection,
                    label = { Text("Vista previa") },
                    leadingIcon = { Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
            }
        }

        // Expressive action buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onShareZip,
                enabled = !uiState.isGenerating && hasSelection,
                shape = CircleShape,
                modifier = Modifier
                    .weight(1.25f)
                    .height(48.dp)
                    .testTag("muse_generate_share_button")
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Compartir ZIP", maxLines = 1)
            }
            FilledTonalButton(
                onClick = onSaveZip,
                enabled = !uiState.isGenerating && hasSelection,
                shape = CircleShape,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("muse_save_downloads_button")
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Guardar", maxLines = 1)
            }
        }

        // M3 Expressive wavy progress indicator during generation
        AnimatedVisibility(visible = uiState.isGenerating) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                LinearWavyProgressIndicator(
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Empaquetando archivo Muse…",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        uiState.statusMessage?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }
        uiState.errorMessage?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
private fun AnimatedCounterPill(
    count: Int,
    label: String,
    emphasized: Boolean,
    reduceMotion: Boolean
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (emphasized) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f)
        }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            AnimatedContent(
                targetState = count,
                transitionSpec = {
                    if (reduceMotion) {
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    } else {
                        (slideInVertically { -it / 2 } + fadeIn(tween(160))) togetherWith
                            (slideOutVertically { it / 2 } + fadeOut(tween(120)))
                    }
                },
                label = "muse_counter_anim"
            ) { value ->
                Text(
                    text = value.toString(),
                    style = PriceMonoMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (emphasized) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (emphasized) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MuseProductSelectionCard(
    product: Product,
    isChecked: Boolean,
    selectedOptionIds: Set<String>,
    mediaStorage: MediaStorageManager,
    reduceMotion: Boolean,
    onToggleProduct: () -> Unit,
    onToggleOption: (String) -> Unit
) {
    val cornerRadius by animateDpAsState(
        targetValue = if (isChecked) 24.dp else 18.dp,
        animationSpec = if (reduceMotion) tween(0) else GelMotion.snappy(),
        label = "muse_card_radius"
    )
    val containerColor by animateColorAsState(
        targetValue = if (isChecked) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.62f)
        },
        animationSpec = if (reduceMotion) tween(0) else GelMotion.snappy(),
        label = "muse_card_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isChecked) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f)
        },
        animationSpec = if (reduceMotion) tween(0) else GelMotion.snappy(),
        label = "muse_card_border"
    )
    val cardShape = RoundedCornerShape(cornerRadius)

    Surface(
        shape = cardShape,
        color = containerColor,
        border = BorderStroke(if (isChecked) 1.3.dp else 0.8.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .clickable(onClick = onToggleProduct)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = isChecked,
                    onCheckedChange = { onToggleProduct() }
                )
                ProductCoverImage(
                    relativePath = product.coverImagePath,
                    contentDescription = product.name,
                    mediaStorage = mediaStorage,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = PriceFormatter.format(
                            product.displayPrice,
                            product.currency,
                            prefixFrom = product.hasMultiplePrices
                        ),
                        style = PriceMonoMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (isChecked) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Seleccionado",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(20.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = product.modality != CommercialModality.SINGLE_PRICE &&
                    product.options.isNotEmpty() && isChecked
            ) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 6.dp, top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    product.options.forEach { opt ->
                        val optSelected = opt.id in selectedOptionIds
                        FilterChip(
                            selected = optSelected,
                            onClick = { onToggleOption(opt.id) },
                            label = {
                                Text(
                                    "${opt.name} · ${PriceFormatter.format(opt.price, product.currency)}",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MuseHistoryCard(
    record: MuseExportRecord,
    dateText: String,
    organicShape: androidx.compose.ui.graphics.Shape,
    onShare: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlass(shape = RoundedCornerShape(24.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(organicShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = record.itemCount.toString(),
                    style = PriceMonoMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    record.fileName,
                    style = TechMonoStyle.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    dateText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Text(
            record.summaryText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = onShare,
                shape = CircleShape,
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Compartir")
            }
            OutlinedButton(
                onClick = onDuplicate,
                shape = CircleShape,
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Duplicar")
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Rounded.Delete,
                    contentDescription = "Eliminar registro",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
