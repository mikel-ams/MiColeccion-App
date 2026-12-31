package com.example.ui.screens

import com.example.ui.components.expressivePolygonShape
import com.example.ui.components.rangeSelect
import com.example.ui.components.viewportMorphCard
import com.example.ui.components.selectionPulse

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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroupDefaults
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
import com.example.ui.components.rememberExpressiveSheetClose
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.toShape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.launch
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
import com.example.domain.model.CatalogLimits
import com.example.domain.model.CommercialModality
import com.example.domain.model.MuseExportRecord
import com.example.domain.model.Product
import com.example.ui.components.FloatingTopBlurHeader
import com.example.ui.components.GelMotion
import com.example.ui.components.ProductCoverImage
import com.example.ui.components.ReportBottomBlurVisibility
import com.example.ui.components.rememberBottomScrollBlurFactor
import com.example.ui.theme.LocalGlassSettings
import com.example.ui.theme.PriceMonoMedium
import com.example.ui.theme.TechMonoStyle
import com.example.ui.theme.glassTopHighlight
import com.example.ui.theme.liquidGlass
import com.example.ui.viewmodel.MuseHistoryFilter
import com.example.ui.viewmodel.MuseUiState
import com.example.ui.viewmodel.ZipAndMuseViewModel
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class MuseTab(val label: String) {
    BUILDER("Zip"),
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
    mediaStorage: MediaStorageManager
) {
    var activeTab by remember { mutableStateOf(MuseTab.BUILDER) }
    val glass = LocalGlassSettings.current
    val headerHazeState = rememberHazeState()
    val builderListState = rememberLazyListState()
    val historyListState = rememberLazyListState()
    val density = LocalDensity.current
    var headerHeightPx by remember { mutableIntStateOf(0) }
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val measuredHeaderPad = if (headerHeightPx > 0) with(density) { headerHeightPx.toDp() } else statusTop + 62.dp

    val builderBlurFactor = rememberBottomScrollBlurFactor(builderListState)
    val historyBlurFactor = rememberBottomScrollBlurFactor(historyListState)
    val bottomBlurVisibility = if (activeTab == MuseTab.BUILDER) builderBlurFactor else historyBlurFactor
    ReportBottomBlurVisibility(screenKey = "MUSE", visibility = bottomBlurVisibility)

    val organicShape = MaterialShapes.Cookie9Sided.toShape()

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(headerHazeState)
        ) {
            if (activeTab == MuseTab.BUILDER) {
                val displayProducts = remember(products, uiState.searchQuery) {
                    val q = uiState.searchQuery.trim().lowercase(Locale.ROOT)
                    val filtered = if (q.isEmpty()) products else products.filter { prod ->
                        prod.name.lowercase(Locale.ROOT).contains(q) ||
                            prod.description.lowercase(Locale.ROOT).contains(q) ||
                            (prod.groupName?.lowercase(Locale.ROOT)?.contains(q) == true) ||
                            prod.tags.any { it.lowercase(Locale.ROOT).contains(q) }
                    }
                    // Keep rows stable while a gesture crosses them.
                    filtered
                }
                LazyColumn(
                    state = builderListState,
                    modifier = Modifier.fillMaxSize()
                        .rangeSelect(builderListState, displayProducts, uiState.selectedProductIds) {
                            viewModel.toggleMuseProduct(it, products)
                        },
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

                    item(key = "muse_search_field") {
                        OutlinedTextField(
                            value = uiState.searchQuery,
                            onValueChange = viewModel::updateMuseSearchQuery,
                            placeholder = { Text("Buscar en Zips…") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = if (uiState.searchQuery.isNotEmpty()) {
                                {
                                    IconButton(onClick = { viewModel.updateMuseSearchQuery("") }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Limpiar búsqueda")
                                    }
                                }
                            } else null,
                            singleLine = true,
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("muse_search_input")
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
                                    "Importa un ZIP o crea productos para empaquetar tu lista de Zips.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else if (displayProducts.isEmpty()) {
                        item(key = "muse_no_search_results") {
                            Text(
                                text = "Ningún producto coincide con \"${uiState.searchQuery}\".",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 20.dp)
                            )
                        }
                    } else {
                        items(displayProducts, key = { it.id }) { prod ->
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
                val filteredHistory = remember(history, uiState.historyFilter) {
                    when (uiState.historyFilter) {
                        MuseHistoryFilter.ALL -> history.filterNot { it.isArchived }
                        MuseHistoryFilter.PENDING -> history.filter { !it.isArchived && !it.isDelivered }
                        MuseHistoryFilter.DELIVERED -> history.filter { !it.isArchived && it.isDelivered }
                        MuseHistoryFilter.ARCHIVED -> history.filter { it.isArchived }
                    }
                }
                LazyColumn(
                    state = historyListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = measuredHeaderPad + 8.dp,
                        bottom = 120.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "muse_history_filters") {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(MuseHistoryFilter.entries, key = { it.name }) { filter ->
                                FilterChip(
                                    selected = uiState.historyFilter == filter,
                                    onClick = { viewModel.updateMuseHistoryFilter(filter) },
                                    label = { Text(filter.label) },
                                    modifier = Modifier.testTag("muse_history_filter_${filter.name.lowercase(Locale.ROOT)}")
                                )
                            }
                        }
                    }

                    item(key = "muse_history_notice") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "El historial guarda metadatos y la selección (no copias permanentes del ZIP). Al compartir se vuelve a generar si ya no está en caché.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (filteredHistory.isEmpty()) {
                        item(key = "muse_history_empty") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp, horizontal = 16.dp),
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
                                Text("Sin registros en esta vista", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    "Genera un paquete en Zips y confirma su entrega manualmente cuando lo envíes.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(filteredHistory, key = { it.id }) { record ->
                            val badgeIndex = remember(record.id) { record.id.hashCode() }
                            Box(
                                modifier = Modifier.viewportMorphCard(
                                    listState = historyListState,
                                    itemKey = record.id,
                                    intensity = 0.85f,
                                    tiltEnabled = true
                                )
                            ) {
                                MuseHistoryCard(
                                    record = record,
                                    dateText = fmt.format(Date(record.createdAt)),
                                    deliveredDateText = record.deliveredAt?.let { fmt.format(Date(it)) },
                                    organicShape = expressivePolygonShape(badgeIndex),
                                    onToggleDelivered = {
                                        viewModel.markMuseDelivered(record.id, !record.isDelivered)
                                    },
                                    onToggleArchived = {
                                        viewModel.setMuseArchived(record.id, !record.isArchived)
                                    },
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
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Zips",
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (activeTab == MuseTab.BUILDER) {
                            "${uiState.selectedProductIds.size} / ${CatalogLimits.MAX_MUSE_PRODUCTS} máx."
                        } else {
                            "${history.count { !it.isArchived }} activos · ${history.count { it.isArchived }} arch."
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
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val closeSheet = rememberExpressiveSheetClose(sheetState)
        ModalBottomSheet(
            sheetState = sheetState,
            onDismissRequest = { viewModel.setMusePreviewVisible(false, products) },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            scrimColor = MaterialTheme.colorScheme.scrim.copy(alpha = .38f),
        dragHandle = { androidx.compose.material3.BottomSheetDefaults.DragHandle(
            width = 54.dp, height = 6.dp, color = MaterialTheme.colorScheme.primary) },
        shape = RoundedCornerShape(topStart = 42.dp, topEnd = 42.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Vista previa unificada de Zips", style = MaterialTheme.typography.headlineMedium)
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
                        closeSheet {
                            viewModel.setMusePreviewVisible(false, products)
                            viewModel.generateMuseZip(products, shareImmediately = true, saveToDownloads = false)
                        }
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CompactMuseTabSwitcher(
    activeTab: MuseTab,
    onSelect: (MuseTab) -> Unit,
    reduceMotion: Boolean
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MuseTab.entries.forEachIndexed { index, tab ->
            val selected = activeTab == tab
            val shapes = if (index == 0) {
                ButtonGroupDefaults.connectedLeadingButtonShapes()
            } else {
                ButtonGroupDefaults.connectedTrailingButtonShapes()
            }
            ToggleButton(
                checked = selected,
                onCheckedChange = { onSelect(tab) },
                shapes = shapes,
                contentPadding = PaddingValues(horizontal = 11.dp, vertical = 0.dp),
                colors = ToggleButtonDefaults.colors(
                    containerColor = colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                    contentColor = colorScheme.onSurfaceVariant,
                    checkedContainerColor = colorScheme.primary,
                    checkedContentColor = colorScheme.onPrimary
                ),
                modifier = Modifier
                    .height(48.dp)
                    .semantics { role = Role.RadioButton }
                    .testTag("muse_tab_${tab.name}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = if (tab == MuseTab.BUILDER) Icons.Rounded.Inventory2 else Icons.Rounded.History,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        maxLines = 1
                    )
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
                    label = "de $totalProducts (máx ${CatalogLimits.MAX_MUSE_PRODUCTS})",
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
                Text(when {
                    uiState.isGenerating -> "Creando…"
                    uiState.errorMessage != null -> "Reintentar"
                    uiState.statusMessage?.startsWith("ZIP creado") == true -> "Compartir de nuevo"
                    else -> "Compartir ZIP"
                }, maxLines = 1)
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
                    text = "Empaquetando archivo ZIP…",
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
                    modifier = selectionPulse(isChecked),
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MuseHistoryCard(
    record: MuseExportRecord,
    dateText: String,
    deliveredDateText: String?,
    organicShape: androidx.compose.ui.graphics.Shape,
    onToggleDelivered: () -> Unit,
    onToggleArchived: () -> Unit,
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
                    .background(
                        if (record.isDelivered) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.secondaryContainer
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = record.itemCount.toString(),
                    style = PriceMonoMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (record.isDelivered) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSecondaryContainer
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
                    text = if (deliveredDateText != null) "Creado: $dateText · Entregado: $deliveredDateText"
                    else "Creado: $dateText",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Icon + text status badge (never relies on color alone)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (record.isDelivered) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (record.isDelivered) Icons.Rounded.CheckCircle else Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = if (record.isDelivered) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (record.isDelivered) "Entregado" else "Pendiente",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (record.isDelivered) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (record.isArchived) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Archive, contentDescription = null, modifier = Modifier.size(14.dp))
                        Text("Archivado", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        Text(
            record.summaryText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilledTonalButton(
                onClick = onToggleDelivered,
                shape = CircleShape,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("muse_delivery_toggle_${record.id}")
            ) {
                Icon(
                    if (record.isDelivered) Icons.Rounded.Schedule else Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(if (record.isDelivered) "Desmarcar" else "Marcar entregado")
            }
            OutlinedButton(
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
            IconButton(
                onClick = onToggleArchived,
                modifier = Modifier.testTag("muse_archive_toggle_${record.id}")
            ) {
                Icon(
                    if (record.isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                    contentDescription = if (record.isArchived) "Restaurar registro" else "Archivar registro",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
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
