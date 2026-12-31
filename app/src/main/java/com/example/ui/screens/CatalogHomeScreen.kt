package com.example.ui.screens

import com.example.ui.components.GroupCovers
import com.example.ui.components.CatalogSkeleton
import com.example.ui.components.BloomShape
import com.example.ui.components.liftRow
import com.example.ui.components.VisualPrefs
import com.example.ui.components.responsiveTitle

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Recycling
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import com.example.ui.components.ExpressiveAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.MediaStorageManager
import com.example.domain.logic.AdFormatCodec
import com.example.domain.logic.ParsedAdProduct
import com.example.domain.logic.PriceFormatter
import com.example.domain.model.AvailabilityStatus
import com.example.domain.model.CatalogViewMode
import com.example.domain.model.CommercialModality
import com.example.domain.model.Product
import com.example.domain.model.ProductCondition
import com.example.domain.model.SortOption
import com.example.ui.components.AvailabilityBadge
import com.example.ui.components.CatalogCompactRow
import com.example.ui.components.CatalogGridCard
import com.example.ui.components.CatalogListRow
import com.example.ui.components.DailyGlowCard
import com.example.ui.components.ExpressiveCarouselCard
import com.example.ui.components.FloatingTopBlurHeader
import com.example.ui.components.ProductCoverImage
import com.example.ui.components.ReportBottomBlurVisibility
import com.example.ui.components.rememberBottomScrollBlurFactor
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.optionalSharedCardBounds
import com.example.ui.components.optionalSharedImageElement
import com.example.ui.components.optionalSharedPartBounds
import com.example.ui.components.optionalSharedTitleBounds
import com.example.ui.theme.LocalGlassSettings
import com.example.ui.theme.PriceMonoMedium
import com.example.ui.theme.glassTopHighlight
import com.example.ui.theme.liquidGlass
import com.example.ui.viewmodel.CatalogUiState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

@OptIn(
    ExperimentalLayoutApi::class,
    ExperimentalSharedTransitionApi::class
)
@Composable
fun CatalogHomeScreen(
    uiState: CatalogUiState,
    mediaStorage: MediaStorageManager,
    onOpenDrawer: () -> Unit,
    onOpenProduct: (Product, String) -> Unit,
    onNewProduct: () -> Unit,
    onLaunchImportZip: () -> Unit,
    onSelectWorkspaceFolder: () -> Unit,
    onQueryChange: (String) -> Unit,
    onCommitQuery: (String) -> Unit,
    onClearSearchHistory: () -> Unit,
    onSelectGroup: (String?) -> Unit,
    onSelectProvider: (String?) -> Unit,
    onSelectAvailability: (AvailabilityStatus?) -> Unit,
    onSelectModality: (CommercialModality?) -> Unit,
    onSelectColor: (String?) -> Unit,
    onSelectSort: (SortOption) -> Unit,
    onClearFilters: () -> Unit,
    onToggleLayout: () -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    onSearchOpenChange: (Boolean) -> Unit = {},
    onMoveProductUp: (String) -> Unit = {},
    onMoveProductDown: (String) -> Unit = {},
    onImportAdProduct: (ParsedAdProduct) -> Unit = {},
    restoreSearchOnEntry: Boolean = false,
    hideInternalCosts: Boolean = false,
    onToggleHideInternalCosts: () -> Unit = {}
) {
    val haptics = LocalHapticFeedback.current
    val glass = LocalGlassSettings.current
    var showFiltersPanel by remember { mutableStateOf(false) }
    var sortMenuOpen by remember { mutableStateOf(false) }
    var isSearchOpen by remember { mutableStateOf(restoreSearchOnEntry) }
    var searchOriginIsHeader by remember { mutableStateOf(false) }
    var hasObservedHeaderSwap by remember { mutableStateOf(false) }
    var showAdImportDialog by remember { mutableStateOf(false) }
    var adImportText by remember { mutableStateOf("") }
    var adImportError by remember { mutableStateOf<String?>(null) }

    val isInlineSearchVisible by remember(listState) {
        derivedStateOf {
            val info = listState.layoutInfo
            if (info.visibleItemsInfo.isEmpty()) {
                listState.firstVisibleItemIndex == 0
            } else {
                val item = info.visibleItemsInfo
                    .firstOrNull { it.key == "catalog_inline_search_bar" }
                item != null && (item.offset + item.size) > 0
            }
        }
    }
    val showFolderInHeader = uiState.isEmptyCatalog || uiState.isLoading || isInlineSearchVisible
    val useHeaderShared = if (isSearchOpen) searchOriginIsHeader else !showFolderInHeader
    val headerSwapBlur = remember { Animatable(0f) }
    LaunchedEffect(showFolderInHeader, glass.reduceMotion) {
        if (!hasObservedHeaderSwap) {
            hasObservedHeaderSwap = true
            return@LaunchedEffect
        }
        if (!glass.reduceMotion && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            headerSwapBlur.snapTo(10f)
            headerSwapBlur.animateTo(0f, tween(durationMillis = VisualPrefs.ms(260)))
        } else {
            headerSwapBlur.snapTo(0f)
        }
    }

    LaunchedEffect(isSearchOpen) {
        onSearchOpenChange(isSearchOpen)
    }
    DisposableEffect(Unit) {
        onDispose { onSearchOpenChange(false) }
    }
    BackHandler(enabled = isSearchOpen) {
        isSearchOpen = false
    }

    val popularTags = remember(uiState.allProducts) {
        uiState.allProducts
            .flatMap { it.tags }
            .map { it.trim() }
            .filter { it.length in 3..22 }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(6)
            .map { it.key }
    }

    val headerHazeState = rememberHazeState()
    val density = LocalDensity.current
    var headerHeightPx by remember { mutableIntStateOf(0) }
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val measuredHeaderPad = if (headerHeightPx > 0) with(density) { headerHeightPx.toDp() } else statusTop + 68.dp

    val topHeaderContent: @Composable () -> Unit = {
        TopAppBar(
            title = {
                Column {
                    Text(
                        text = "Mi Colección",
                        style = responsiveTitle(listState),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (!uiState.isEmptyCatalog && !uiState.isLoading) {
                        Text(
                            text = "${uiState.allProducts.size} productos · ${uiState.viewMode.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            navigationIcon = {
                IconButton(
                    onClick = onOpenDrawer,
                    modifier = Modifier.testTag("open_drawer_button")
                ) {
                    Icon(
                        Icons.Rounded.Menu,
                        contentDescription = "Abrir menú",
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
                    modifier = Modifier.testTag("catalog_privacy_toggle")
                ) {
                    Icon(
                        imageVector = if (hideInternalCosts) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = if (hideInternalCosts) "Mostrar costos y ganancias" else "Ocultar costos y ganancias",
                        tint = if (hideInternalCosts) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                }
                AnimatedContent(
                    targetState = showFolderInHeader,
                    transitionSpec = {
                        val dur = if (glass.reduceMotion) 0 else 220
                        fadeIn(tween(dur)) togetherWith fadeOut(tween(dur)) using SizeTransform(clip = false)
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .let { base ->
                            if (!glass.reduceMotion && VisualPrefs.blur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && headerSwapBlur.value > 0.2f) {
                                base.blur(headerSwapBlur.value.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                            } else {
                                base
                            }
                        },
                    label = "header_folder_search_swap"
                ) { showFolder ->
                    if (showFolder) {
                        IconButton(
                            onClick = onLaunchImportZip,
                            modifier = Modifier.testTag("top_import_zip_button")
                        ) {
                            Icon(
                                Icons.Rounded.FolderZip,
                                contentDescription = "Importar ZIP",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    } else {
                        AnimatedVisibility(
                            visible = !isSearchOpen,
                            enter = fadeIn(tween(if (glass.reduceMotion) 0 else 160)),
                            exit = fadeOut(tween(if (glass.reduceMotion) 0 else 120))
                        ) {
                            val hasQuery = uiState.filter.query.isNotBlank()
                            val sharedBtnMod = if (useHeaderShared && !glass.reduceMotion && sharedTransitionScope != null) {
                                with(sharedTransitionScope) {
                                    Modifier.sharedBounds(
                                        sharedContentState = rememberSharedContentState(key = "catalog_search_container"),
                                        animatedVisibilityScope = this@AnimatedVisibility,
                                        clipInOverlayDuringTransition = OverlayClip(CircleShape)
                                    )
                                }
                            } else {
                                Modifier
                            }
                            IconButton(
                                onClick = {
                                    if (VisualPrefs.tactile) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    searchOriginIsHeader = true
                                    isSearchOpen = true
                                },
                                modifier = Modifier
                                    .then(sharedBtnMod)
                                    .testTag("open_search_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = if (hasQuery) "Buscar (${uiState.filter.query})" else "Buscar",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
                if (!uiState.isEmptyCatalog && !uiState.isLoading) {
                    IconButton(
                        onClick = {
                            if (VisualPrefs.tactile) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleLayout()
                        },
                        modifier = Modifier.testTag("toggle_layout_button")
                    ) {
                        val (icon, desc) = when (uiState.viewMode) {
                            CatalogViewMode.GRID -> Icons.Rounded.GridView to "Vista: Cuadrícula (toca para Lista)"
                            CatalogViewMode.LIST -> Icons.Rounded.ViewAgenda to "Vista: Lista (toca para Compacto)"
                            CatalogViewMode.COMPACT -> Icons.Rounded.ViewList to "Vista: Compacto (toca para Cuadrícula)"
                        }
                        Icon(
                            imageVector = icon,
                            contentDescription = desc,
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            windowInsets = WindowInsets(0, 0, 0, 0)
        )
    }

    val listBottomBlurFactor = rememberBottomScrollBlurFactor(listState)
    val bottomBlurVisibility = if (uiState.isLoading || uiState.isEmptyCatalog) 0f else listBottomBlurFactor
    ReportBottomBlurVisibility(screenKey = "CATALOG", visibility = bottomBlurVisibility)

    if (uiState.isLoading) {
        Box(modifier = modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CatalogSkeleton()
            }
            FloatingTopBlurHeader(
                hazeState = headerHazeState,
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                topHeaderContent()
            }
        }
        return
    }

    if (uiState.isEmptyCatalog) {
        Box(modifier = modifier.fillMaxSize()) {
            EmptyCatalogWelcome(
                onLaunchImportZip = onLaunchImportZip,
                onSelectWorkspaceFolder = onSelectWorkspaceFolder,
                onNewProduct = onNewProduct,
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(headerHazeState)
            )
            FloatingTopBlurHeader(
                hazeState = headerHazeState,
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                topHeaderContent()
            }
        }
        return
    }

    Box(modifier = modifier.fillMaxSize()) {
        val hiddenSections = VisualPrefs.hidden
        val showDiscoverySections = uiState.viewMode == CatalogViewMode.GRID &&
            uiState.filter.query.isBlank() && uiState.activeFilterCount == 0

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(headerHazeState),
            contentPadding = PaddingValues(top = measuredHeaderPad + 4.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(if (uiState.viewMode == CatalogViewMode.COMPACT) 8.dp else 12.dp)
        ) {
            item(key = "catalog_inline_search_bar") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(50.dp)
                ) {
                    AnimatedVisibility(
                        visible = !isSearchOpen,
                        enter = fadeIn(tween(if (glass.reduceMotion) 0 else 160)),
                        exit = fadeOut(tween(if (glass.reduceMotion) 0 else 120))
                    ) {
                        val hasQuery = uiState.filter.query.isNotBlank()
                        val inlineSharedMod = if (!useHeaderShared && !glass.reduceMotion && sharedTransitionScope != null) {
                            with(sharedTransitionScope) {
                                Modifier.sharedBounds(
                                    sharedContentState = rememberSharedContentState(key = "catalog_search_container"),
                                    animatedVisibilityScope = this@AnimatedVisibility,
                                    clipInOverlayDuringTransition = OverlayClip(CircleShape)
                                )
                            }
                        } else {
                            Modifier
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .then(inlineSharedMod)
                                .clip(CircleShape)
                                .glassTopHighlight(shape = CircleShape, strokeWidth = 1.dp, intensity = 0.85f)
                                .clickable {
                                    if (VisualPrefs.tactile) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    searchOriginIsHeader = false
                                    isSearchOpen = true
                                }
                                .testTag("inline_search_bar")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(start = 16.dp, end = if (hasQuery) 4.dp else 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = if (hasQuery) uiState.filter.query else "Buscar productos, grupos o etiquetas…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (hasQuery) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (hasQuery) {
                                    IconButton(
                                        onClick = { onQueryChange("") },
                                        modifier = Modifier.testTag("inline_search_clear_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Limpiar búsqueda",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "catalog_filters_and_recents_row") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item(key = "chip_filters") {
                            FilterChip(
                                selected = showFiltersPanel || uiState.activeFilterCount > 0,
                                onClick = { showFiltersPanel = !showFiltersPanel },
                                label = {
                                    Text(
                                        if (uiState.activeFilterCount > 0) "Filtros (${uiState.activeFilterCount})"
                                        else "Filtros"
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.FilterList,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                modifier = Modifier.testTag("toggle_filters_chip")
                            )
                        }
                        item(key = "chip_sort") {
                            Box {
                                FilterChip(
                                    selected = uiState.filter.sortOption != SortOption.UPDATED_DESC,
                                    onClick = { sortMenuOpen = true },
                                    label = { Text(uiState.filter.sortOption.label, maxLines = 1) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.Sort,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                )
                                DropdownMenu(
                                    expanded = sortMenuOpen,
                                    onDismissRequest = { sortMenuOpen = false }
                                ) {
                                    SortOption.entries.forEach { option ->
                                        DropdownMenuItem(
                                            text = { Text(option.label, color = MaterialTheme.colorScheme.onSurface) },
                                            onClick = {
                                                sortMenuOpen = false
                                                onSelectSort(option)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        item(key = "chip_import_ad") {
                            FilterChip(
                                selected = false,
                                onClick = {
                                    adImportError = null
                                    showAdImportDialog = true
                                },
                                label = { Text("Importar anuncio", maxLines = 1) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.ContentPaste,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                modifier = Modifier.testTag("import_ad_chip")
                            )
                        }
                        if (uiState.filter.query.isNotBlank()) {
                            item(key = "chip_active_query") {
                                FilterChip(
                                    selected = true,
                                    onClick = { onQueryChange("") },
                                    label = { Text("«${uiState.filter.query}»", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    trailingIcon = {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = "Quitar búsqueda",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                )
                            }
                        }
                        if (uiState.activeFilterCount > 0) {
                            item(key = "chip_clear_filters") {
                                TextButton(onClick = onClearFilters) {
                                    Text("Limpiar")
                                }
                            }
                        }
                        if (uiState.searchHistory.isNotEmpty()) {
                            items(
                                items = uiState.searchHistory.take(6),
                                key = { "recent_$it" }
                            ) { term ->
                                FilterChip(
                                    selected = uiState.filter.query.equals(term, ignoreCase = true),
                                    onClick = {
                                        if (uiState.filter.query.equals(term, ignoreCase = true)) {
                                            onQueryChange("")
                                        } else {
                                            onQueryChange(term)
                                            onCommitQuery(term)
                                        }
                                    },
                                    label = { Text(term, maxLines = 1) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.History,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = showFiltersPanel) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .padding(top = 8.dp)
                                .liquidGlass(shape = RoundedCornerShape(18.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (uiState.groups.isNotEmpty()) {
                                Text("Grupos", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(uiState.groups, key = { it.id }) { g ->
                                        FilterChip(
                                            selected = uiState.filter.groupId == g.id,
                                            onClick = { onSelectGroup(g.id) },
                                            label = { Text(g.name) }
                                        )
                                    }
                                }
                            }
                            if (uiState.providers.isNotEmpty()) {
                                Text("Proveedores", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(uiState.providers, key = { it.id }) { p ->
                                        FilterChip(
                                            selected = uiState.filter.providerId == p.id,
                                            onClick = { onSelectProvider(p.id) },
                                            label = { Text(p.name) }
                                        )
                                    }
                                }
                            }
                            Text("Disponibilidad", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(AvailabilityStatus.entries) { st ->
                                    FilterChip(
                                        selected = uiState.filter.availability == st,
                                        onClick = { onSelectAvailability(st) },
                                        label = { Text(st.label) }
                                    )
                                }
                            }
                            Text("Modalidad", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(CommercialModality.entries) { m ->
                                    FilterChip(
                                        selected = uiState.filter.modality == m,
                                        onClick = { onSelectModality(m) },
                                        label = { Text(m.label) }
                                    )
                                }
                            }
                            if (uiState.availableColors.isNotEmpty()) {
                                Text("Color detectado", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(uiState.availableColors) { col ->
                                        FilterChip(
                                            selected = uiState.filter.colorName == col,
                                            onClick = { onSelectColor(col) },
                                            label = { Text(col) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (showDiscoverySections && "groups" !in hiddenSections && uiState.groups.isNotEmpty()) {
                item(key = "group_covers") {
                    GroupCovers(uiState.allProducts, uiState.groups, mediaStorage, onSelectGroup)
                }
            }
            if (showDiscoverySections && "daily" !in hiddenSections && uiState.dailySuggestions.isNotEmpty()) {
                item(key = "daily_suggestions_card") {
                    DailyGlowCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Sugerencias del día",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            uiState.dailySuggestions.forEach { suggestion ->
                                val key = "suggestion_${suggestion.product.id}"
                                val suggShape = RoundedCornerShape(24.dp)
                                val suggImgShape = RoundedCornerShape(18.dp)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .optionalSharedCardBounds(key, sharedTransitionScope, animatedVisibilityScope, suggShape)
                                        .clip(suggShape)
                                        .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.75f))
                                        .clickable { onOpenProduct(suggestion.product, key) }
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ProductCoverImage(
                                        relativePath = suggestion.product.coverImagePath,
                                        contentDescription = suggestion.product.name,
                                        mediaStorage = mediaStorage,
                                        modifier = Modifier
                                            .size(76.dp)
                                            .clip(suggImgShape)
                                            .optionalSharedImageElement(key, sharedTransitionScope, animatedVisibilityScope, suggImgShape)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = suggestion.product.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.optionalSharedTitleBounds(key, sharedTransitionScope, animatedVisibilityScope)
                                        )
                                        Text(
                                            text = suggestion.reason,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = PriceFormatter.format(
                                                suggestion.product.displayPrice,
                                                suggestion.product.currency,
                                                prefixFrom = suggestion.product.hasMultiplePrices
                                            ),
                                            modifier = Modifier.optionalSharedPartBounds(key, "price", sharedTransitionScope, animatedVisibilityScope),
                                            style = PriceMonoMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    AvailabilityBadge(status = suggestion.product.availability, modifier = Modifier.optionalSharedPartBounds(key, "availability", sharedTransitionScope, animatedVisibilityScope), compact = true)
                                }
                            }
                        }
                    }
                }
            }

            if (showDiscoverySections && "new" !in hiddenSections && uiState.newProducts.isNotEmpty()) {
                item(key = "section_new_header") {
                    SectionHeaderRow(
                        title = "Nuevos",
                        icon = Icons.Rounded.NewReleases,
                        trailingText = "${uiState.newProducts.size}"
                    )
                }
                item(key = "carousel_new") {
                    val itemsNew = remember(uiState.newProducts) { uiState.newProducts.take(14) }
                    val carouselState = rememberCarouselState { itemsNew.size }
                    HorizontalMultiBrowseCarousel(
                        state = carouselState,
                        preferredItemWidth = 228.dp,
                        itemSpacing = 10.dp,
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(212.dp)
                    ) { index ->
                        val product = itemsNew[index]
                        val key = "new_carousel_${product.id}"
                        ExpressiveCarouselCard(
                            product = product,
                            mediaStorage = mediaStorage,
                            onClick = { onOpenProduct(product, key) },
                            sharedKey = key,
                            sharedTransitionScope = sharedTransitionScope,
                            animatedVisibilityScope = animatedVisibilityScope,
                            modifier = Modifier
                                .height(212.dp)
                                .maskClip(RoundedCornerShape(26.dp))
                                .glassTopHighlight(shape = RoundedCornerShape(26.dp), strokeWidth = 1.dp, intensity = 0.72f)
                        )
                    }
                }
            }

            if (showDiscoverySections && "used" !in hiddenSections && uiState.usedProducts.isNotEmpty()) {
                item(key = "section_used_header") {
                    SectionHeaderRow(
                        title = "2da Mano",
                        icon = Icons.Rounded.Recycling,
                        trailingText = "${uiState.usedProducts.size}"
                    )
                }
                item(key = "carousel_used") {
                    val itemsUsed = remember(uiState.usedProducts) { uiState.usedProducts.take(14) }
                    val carouselState = rememberCarouselState { itemsUsed.size }
                    HorizontalMultiBrowseCarousel(
                        state = carouselState,
                        preferredItemWidth = 228.dp,
                        itemSpacing = 10.dp,
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(212.dp)
                    ) { index ->
                        val product = itemsUsed[index]
                        val key = "used_carousel_${product.id}"
                        ExpressiveCarouselCard(
                            product = product,
                            mediaStorage = mediaStorage,
                            onClick = { onOpenProduct(product, key) },
                            sharedKey = key,
                            sharedTransitionScope = sharedTransitionScope,
                            animatedVisibilityScope = animatedVisibilityScope,
                            modifier = Modifier
                                .height(212.dp)
                                .maskClip(RoundedCornerShape(26.dp))
                                .glassTopHighlight(shape = RoundedCornerShape(26.dp), strokeWidth = 1.dp, intensity = 0.72f)
                        )
                    }
                }
            }

            item(key = "catalog_header") {
                SectionHeaderRow(
                    title = if (uiState.filter.query.isNotBlank() || uiState.activeFilterCount > 0) "Resultados" else "Todo el catálogo",
                    icon = Icons.Rounded.GridView,
                    trailingText = "${uiState.filteredProducts.size}"
                )
            }

            val canManualReorder = uiState.filter.sortOption == SortOption.MANUAL &&
                uiState.filter.query.isBlank() &&
                uiState.activeFilterCount == 0

            if (canManualReorder && uiState.viewMode == CatalogViewMode.GRID && uiState.filteredProducts.isNotEmpty()) {
                item(key = "manual_reorder_grid_hint") {
                    Text(
                        text = "Orden manual activo: cambia a vista Lista o Compacto para subir o bajar productos.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            if (uiState.filteredProducts.isEmpty()) {
                item(key = "no_matches") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Sin coincidencias",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Prueba con otro término o limpia los filtros activos.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        TextButton(onClick = {
                            onQueryChange("")
                            onClearFilters()
                        }) { Text("Restablecer búsqueda") }
                    }
                }
            } else {
                when (uiState.viewMode) {
                    CatalogViewMode.GRID -> {
                        val rows = uiState.filteredProducts.chunked(2)
                        items(rows, key = { row -> row.joinToString("_") { it.id } }) { pair ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                pair.forEach { product ->
                                    val key = "grid_${product.id}"
                                    CatalogGridCard(
                                        product = product,
                                        mediaStorage = mediaStorage,
                                        onClick = { onOpenProduct(product, key) },
                                        providers = uiState.providers,
                                        sharedKey = key,
                                        sharedTransitionScope = sharedTransitionScope,
                                        animatedVisibilityScope = animatedVisibilityScope,
                                        hideInternalCosts = hideInternalCosts,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    CatalogViewMode.LIST -> {
                        itemsIndexed(uiState.filteredProducts, key = { _, it -> "list_${it.id}" }) { index, product ->
                            val key = "list_${product.id}"
                            Row(
                                modifier = Modifier
                                    .liftRow(canManualReorder, { onMoveProductUp(product.id) }, { onMoveProductDown(product.id) })
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CatalogListRow(
                                    product = product,
                                    mediaStorage = mediaStorage,
                                    onClick = { onOpenProduct(product, key) },
                                    providers = uiState.providers,
                                    sharedKey = key,
                                    sharedTransitionScope = sharedTransitionScope,
                                    animatedVisibilityScope = animatedVisibilityScope,
                                    hideInternalCosts = hideInternalCosts,
                                    modifier = Modifier.weight(1f)
                                )
                                if (canManualReorder) {
                                    Column {
                                        IconButton(
                                            onClick = { onMoveProductUp(product.id) },
                                            enabled = index > 0,
                                            modifier = Modifier.testTag("move_product_up_${product.id}")
                                        ) {
                                            Icon(
                                                Icons.Rounded.ArrowUpward,
                                                contentDescription = "Subir ${product.name}",
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { onMoveProductDown(product.id) },
                                            enabled = index < uiState.filteredProducts.lastIndex,
                                            modifier = Modifier.testTag("move_product_down_${product.id}")
                                        ) {
                                            Icon(
                                                Icons.Rounded.ArrowDownward,
                                                contentDescription = "Bajar ${product.name}",
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    CatalogViewMode.COMPACT -> {
                        itemsIndexed(uiState.filteredProducts, key = { _, it -> "compact_${it.id}" }) { index, product ->
                            val key = "compact_${product.id}"
                            Row(
                                modifier = Modifier
                                    .liftRow(canManualReorder, { onMoveProductUp(product.id) }, { onMoveProductDown(product.id) })
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CatalogCompactRow(
                                    product = product,
                                    mediaStorage = mediaStorage,
                                    onClick = { onOpenProduct(product, key) },
                                    providers = uiState.providers,
                                    sharedKey = key,
                                    sharedTransitionScope = sharedTransitionScope,
                                    animatedVisibilityScope = animatedVisibilityScope,
                                    hideInternalCosts = hideInternalCosts,
                                    modifier = Modifier.weight(1f)
                                )
                                if (canManualReorder) {
                                    IconButton(
                                        onClick = { onMoveProductUp(product.id) },
                                        enabled = index > 0,
                                        modifier = Modifier.testTag("move_compact_up_${product.id}")
                                    ) {
                                        Icon(
                                            Icons.Rounded.ArrowUpward,
                                            contentDescription = "Subir ${product.name}",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onMoveProductDown(product.id) },
                                        enabled = index < uiState.filteredProducts.lastIndex,
                                        modifier = Modifier.testTag("move_compact_down_${product.id}")
                                    ) {
                                        Icon(
                                            Icons.Rounded.ArrowDownward,
                                            contentDescription = "Bajar ${product.name}",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingTopBlurHeader(
            hazeState = headerHazeState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .onSizeChanged { headerHeightPx = it.height }
        ) {
            topHeaderContent()
        }

        // Solid full-screen search overlay morphed from the circular header button
        AnimatedVisibility(
            visible = isSearchOpen,
            enter = fadeIn(tween(if (glass.reduceMotion) 0 else 180)),
            exit = fadeOut(tween(if (glass.reduceMotion) 0 else 150)),
            modifier = Modifier.fillMaxSize()
        ) {
            val focusRequester = remember { FocusRequester() }
            val keyboardController = LocalSoftwareKeyboardController.current
            LaunchedEffect(Unit) {
                if (!restoreSearchOnEntry) focusRequester.requestFocus()
            }
            val sharedOverlayMod = if (!glass.reduceMotion && sharedTransitionScope != null) {
                with(sharedTransitionScope) {
                    Modifier.sharedBounds(
                        sharedContentState = rememberSharedContentState(key = "catalog_search_container"),
                        animatedVisibilityScope = this@AnimatedVisibility,
                        clipInOverlayDuringTransition = OverlayClip(RoundedCornerShape(0.dp))
                    )
                }
            } else {
                Modifier
            }
            val activeQuery = uiState.filter.query.trim()
            val liveMatches = remember(activeQuery, uiState.allProducts) {
                if (activeQuery.isBlank()) emptyList()
                else {
                    val lower = activeQuery.lowercase()
                    uiState.allProducts.filter { p ->
                        p.name.lowercase().contains(lower) ||
                            (p.groupName?.lowercase()?.contains(lower) == true) ||
                            p.tags.any { it.lowercase().contains(lower) } ||
                            p.description.lowercase().contains(lower)
                    }.take(18)
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxSize()
                    .then(sharedOverlayMod)
                    .testTag("catalog_fullscreen_search_overlay")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .imePadding()
                ) {
                    // Solid search input row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .glassTopHighlight(shape = CircleShape, strokeWidth = 1.15.dp, intensity = 0.90f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        keyboardController?.hide()
                                        isSearchOpen = false
                                    },
                                    modifier = Modifier.testTag("close_search_button")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "Cerrar búsqueda",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 4.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (uiState.filter.query.isEmpty()) {
                                        Text(
                                            "Buscar productos, grupos o etiquetas…",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    BasicTextField(
                                        value = uiState.filter.query,
                                        onValueChange = onQueryChange,
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                        keyboardActions = KeyboardActions(
                                            onSearch = {
                                                val trimmed = uiState.filter.query.trim()
                                                if (trimmed.isNotEmpty()) {
                                                    onCommitQuery(trimmed)
                                                }
                                                keyboardController?.hide()
                                                isSearchOpen = false
                                            }
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .focusRequester(focusRequester)
                                            .testTag("catalog_search_input")
                                    )
                                }
                                if (uiState.filter.query.isNotEmpty()) {
                                    IconButton(
                                        onClick = { onQueryChange("") },
                                        modifier = Modifier.testTag("clear_search_button")
                                    ) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = "Limpiar búsqueda",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        if (activeQuery.isEmpty()) {
                            if (uiState.searchHistory.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.History,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                "Recientes",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        TextButton(onClick = onClearSearchHistory) {
                                            Text("Limpiar", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        uiState.searchHistory.take(8).forEach { term ->
                                            FilterChip(
                                                selected = false,
                                                onClick = {
                                                    onQueryChange(term)
                                                    onCommitQuery(term)
                                                    keyboardController?.hide()
                                                    isSearchOpen = false
                                                },
                                                label = { Text(term, color = MaterialTheme.colorScheme.onSurface) },
                                                leadingIcon = {
                                                    Icon(
                                                        Icons.Rounded.History,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp),
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            if (uiState.groups.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Groups,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            "Grupos",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        uiState.groups.take(14).forEach { group ->
                                            FilterChip(
                                                selected = uiState.filter.groupId == group.id,
                                                onClick = {
                                                    onSelectGroup(group.id)
                                                    keyboardController?.hide()
                                                    isSearchOpen = false
                                                },
                                                label = { Text(group.name) }
                                            )
                                        }
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        "Sugerencias rápidas",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = uiState.filter.availability == AvailabilityStatus.AVAILABLE,
                                        onClick = {
                                            onSelectAvailability(AvailabilityStatus.AVAILABLE)
                                            keyboardController?.hide()
                                            isSearchOpen = false
                                        },
                                        label = { Text("Disponibles") }
                                    )
                                    FilterChip(
                                        selected = uiState.filter.availability == AvailabilityStatus.ON_ORDER,
                                        onClick = {
                                            onSelectAvailability(AvailabilityStatus.ON_ORDER)
                                            keyboardController?.hide()
                                            isSearchOpen = false
                                        },
                                        label = { Text("Por encargo") }
                                    )
                                    FilterChip(
                                        selected = false,
                                        onClick = { onQueryChange(ProductCondition.NEW.label) },
                                        label = { Text("Nuevos") }
                                    )
                                    FilterChip(
                                        selected = false,
                                        onClick = { onQueryChange("2da Mano") },
                                        label = { Text("2da Mano") }
                                    )
                                    popularTags.forEach { tag ->
                                        FilterChip(
                                            selected = false,
                                            onClick = {
                                                onQueryChange(tag)
                                                onCommitQuery(tag)
                                                keyboardController?.hide()
                                                isSearchOpen = false
                                            },
                                            label = { Text(tag) }
                                        )
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = "${liveMatches.size} coincidencia(s)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (liveMatches.isEmpty()) {
                                Text(
                                    text = "Sin resultados para «$activeQuery».",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    liveMatches.forEach { product ->
                                        CatalogCompactRow(
                                            product = product,
                                            mediaStorage = mediaStorage,
                                            providers = uiState.providers,
                                            onClick = {
                                                onCommitQuery(activeQuery)
                                                keyboardController?.hide()
                                                onOpenProduct(product, "search_${product.id}")
                                            },
                                            sharedKey = "search_${product.id}",
                                            sharedTransitionScope = sharedTransitionScope,
                                            animatedVisibilityScope = animatedVisibilityScope,
                                            hideInternalCosts = hideInternalCosts
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                    }
                }
            }
        }

        if (showAdImportDialog) {
            ExpressiveAlertDialog(
                onDismissRequest = { showAdImportDialog = false },
                title = { Text("Importar anuncio") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Pega uno o varios bloques con formato:\n\$15 USD\nProducto. característica 1, característica 2.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = adImportText,
                            onValueChange = {
                                adImportText = it
                                adImportError = null
                            },
                            label = { Text("Texto del anuncio") },
                            minLines = 4,
                            maxLines = 8,
                            isError = adImportError != null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("import_ad_textfield")
                        )
                        adImportError?.let { msg ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            AdFormatCodec.parse(adImportText)
                                .onSuccess { parsed ->
                                    close {
                                        showAdImportDialog = false
                                        adImportText = ""
                                        adImportError = null
                                        onImportAdProduct(parsed)
                                    }
                                }
                                .onFailure { err ->
                                    adImportError = err.message ?: "Formato de anuncio inválido."
                                }
                        },
                        modifier = Modifier.testTag("confirm_import_ad_button")
                    ) { Text("Cargar en editor") }
                },
                dismissButton = {
                    TextButton(onClick = { close { showAdImportDialog = false } }) { Text("Cancelar") }
                }
            )
        }
    }
}

@Composable
private fun EmptyCatalogWelcome(
    onLaunchImportZip: () -> Unit,
    onSelectWorkspaceFolder: () -> Unit,
    onNewProduct: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        DailyGlowCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(BloomShape)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.secondary
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderZip,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(36.dp)
                    )
                }
                Text(
                    text = "Crea tu primera colección",
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Vincula la carpeta datos/ del teléfono, importa un ZIP o añade un producto sin conexión.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onSelectWorkspaceFolder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .glassTopHighlight(shape = CircleShape, strokeWidth = 1.1.dp, intensity = 0.9f)
                        .testTag("empty_select_folder_button")
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Usar carpeta del teléfono", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onLaunchImportZip,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .glassTopHighlight(shape = CircleShape, strokeWidth = 0.9.dp, intensity = 0.7f, drawInnerSheen = false)
                        .testTag("empty_import_zip_button")
                ) {
                    Icon(Icons.Rounded.FolderZip, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Importar datos (.zip)")
                }
                TextButton(
                    onClick = onNewProduct,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("empty_new_product_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Crear primer producto")
                }
            }
        }
    }
}
