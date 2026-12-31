package com.example

import com.example.ui.components.ExpressiveTransitions
import com.example.ui.components.ExpressiveNavIcon
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.mutableIntStateOf
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import com.example.ui.components.ExpressiveAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallExtendedFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.example.domain.model.ZipImportMode
import com.example.ui.components.AnimatedCatalogNavIcon
import com.example.ui.components.AnimatedClientsNavIcon
import com.example.ui.components.AnimatedSettingsNavIcon
import com.example.ui.components.AnimatedZipsNavIcon
import com.example.ui.components.BottomBlurRegistry
import com.example.ui.components.FloatingBottomNavBar
import com.example.ui.components.FloatingNavItem
import com.example.ui.components.FrostedBlurTokens
import com.example.ui.components.GelMotion
import com.example.ui.components.LocalBottomBlurRegistry
import com.example.ui.components.ProgressiveBottomBlurBand
import com.example.ui.theme.glassTopHighlight
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppContainer
import com.example.ui.screens.CatalogHomeScreen
import com.example.ui.screens.ClientsScreen
import com.example.ui.screens.ExportImageScreen
import com.example.ui.screens.MuseScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.ProductEditorScreen
import com.example.ui.screens.SettingsAndGeminiScreen
import com.example.ui.screens.ZipImportSheet
import com.example.ui.theme.AmbientAtmosphereBackdrop
import com.example.ui.theme.MiColeccionTheme
import com.example.ui.viewmodel.CatalogViewModel
import com.example.ui.viewmodel.ClientsViewModel
import com.example.ui.viewmodel.EditorViewModel
import com.example.ui.viewmodel.ExportAndSettingsViewModel
import com.example.ui.viewmodel.ShareUiEffect
import com.example.ui.viewmodel.ZipAndMuseViewModel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
    val navDrawable: Int
) {
    CATALOG("Catálogo", Icons.Rounded.CollectionsBookmark, Icons.Outlined.CollectionsBookmark, "nav_catalog", R.drawable.nav_library_big),
    MUSE("Zips", Icons.Rounded.FolderZip, Icons.Outlined.FolderZip, "nav_muse", R.drawable.nav_file_archive),
    CLIENTS("Servicios", Icons.Rounded.People, Icons.Outlined.People, "nav_clients", R.drawable.nav_users),
    SETTINGS("Ajustes", Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings", R.drawable.nav_settings)
}

private sealed interface SubRoute {
    data object None : SubRoute
    data class Detail(val productId: String) : SubRoute
    data object Editor : SubRoute
    data class ExportImage(val returnProductId: String? = null) : SubRoute
}

class MainActivity : FragmentActivity() {
    private val pendingClientKey = mutableStateOf<String?>(null)
    private val pendingAlertStage = mutableStateOf<String?>(null)
    private val openClientsTrigger = mutableStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        consumeAlertIntent(intent)
        val container = (application as MiColeccionApp).container
        setContent {
            MiColeccionRoot(
                container = container,
                openClientsTrigger = openClientsTrigger.value,
                pendingClientKey = pendingClientKey.value,
                pendingAlertStage = pendingAlertStage.value,
                onConsumePendingClient = {
                    pendingClientKey.value = null
                    pendingAlertStage.value = null
                }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeAlertIntent(intent)
    }

    private fun consumeAlertIntent(intent: Intent?) {
        val targetTab = intent?.getStringExtra(com.example.worker.SubscriptionAlertWorker.EXTRA_OPEN_TAB)
        if (targetTab == com.example.worker.SubscriptionAlertWorker.TAB_CLIENTS) {
            pendingClientKey.value = intent.getStringExtra(com.example.worker.SubscriptionAlertWorker.EXTRA_CLIENT_STABLE_KEY)
            pendingAlertStage.value = intent.getStringExtra(com.example.worker.SubscriptionAlertWorker.EXTRA_ALERT_STAGE)
            openClientsTrigger.value += 1
        }
    }
}

@Composable
private fun MiColeccionRoot(
    container: AppContainer,
    openClientsTrigger: Int = 0,
    pendingClientKey: String? = null,
    pendingAlertStage: String? = null,
    onConsumePendingClient: () -> Unit = {}
) {
    val factory = remember(container) { SimpleViewModelFactory(container) }
    val catalogVm: CatalogViewModel = viewModel(factory = factory)
    val editorVm: EditorViewModel = viewModel(factory = factory)
    val zipMuseVm: ZipAndMuseViewModel = viewModel(factory = factory)
    val clientsVm: ClientsViewModel = viewModel(factory = factory)
    val settingsVm: ExportAndSettingsViewModel = viewModel(factory = factory)

    val prefs by settingsVm.preferencesState.collectAsStateWithLifecycle()
    val catalogState by catalogVm.uiState.collectAsStateWithLifecycle()
    val editorState by editorVm.state.collectAsStateWithLifecycle()
    val zipState by zipMuseVm.zipState.collectAsStateWithLifecycle()
    val museState by zipMuseVm.museState.collectAsStateWithLifecycle()
    val museHistory by zipMuseVm.museHistory.collectAsStateWithLifecycle()
    val exportState by settingsVm.exportState.collectAsStateWithLifecycle()
    val vaultState by settingsVm.vaultState.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeTab by remember { mutableStateOf(MainTab.CATALOG) }
    LaunchedEffect(openClientsTrigger) {
        if (openClientsTrigger > 0) {
            activeTab = MainTab.CLIENTS
        }
    }
    var subRoute by remember { mutableStateOf<SubRoute>(SubRoute.None) }
    var restoreSearch by remember { mutableStateOf(false) }
    var lastOpenedSourceKey by remember { mutableStateOf<String?>(null) }
    var openedEditorFromFab by remember { mutableStateOf(false) }
    var isCatalogSearchOpen by remember { mutableStateOf(false) }
    var isClientsSearchOpen by remember { mutableStateOf(false) }
    val isAnySearchOpen = isCatalogSearchOpen || isClientsSearchOpen
    var pendingFolderSyncUri by remember { mutableStateOf<Uri?>(null) }

    val hazeState = rememberHazeState()
    val catalogListState = rememberLazyListState()
    var isFabExpanded by remember { mutableStateOf(true) }
    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0

    // Contract SmallExtendedFloatingActionButton on downward scroll, expand on upward scroll or at top
    LaunchedEffect(catalogListState) {
        var prevIndex = catalogListState.firstVisibleItemIndex
        var prevOffset = catalogListState.firstVisibleItemScrollOffset
        snapshotFlow {
            catalogListState.firstVisibleItemIndex to catalogListState.firstVisibleItemScrollOffset
        }.collect { (index, offset) ->
            if (index == 0 && offset <= 16) {
                isFabExpanded = true
            } else if (index > prevIndex || (index == prevIndex && offset > prevOffset + 12)) {
                isFabExpanded = false
            } else if (index < prevIndex || (index == prevIndex && offset < prevOffset - 12)) {
                isFabExpanded = true
            }
            prevIndex = index
            prevOffset = offset
        }
    }

    // Navigate back to detail/catalog once product is saved
    LaunchedEffect(editorState.savedProductId) {
        val savedId = editorState.savedProductId ?: return@LaunchedEffect
        editorVm.consumeSavedSignal()
        subRoute = SubRoute.Detail(savedId)
        Toast.makeText(context, "Producto guardado", Toast.LENGTH_SHORT).show()
    }

    // Handle one-off Share / Toast effects from Muse ZIP generator
    LaunchedEffect(Unit) {
        zipMuseVm.effects.collectLatest { effect ->
            when (effect) {
                is ShareUiEffect.ShareZipFile -> {
                    val uri = container.mediaStorageManager.getShareUri(effect.file)
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/zip"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_SUBJECT, effect.fileName)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(intent, "Compartir paquete Zips"))
                }
                is ShareUiEffect.ShowToast -> {
                    Toast.makeText(context, effect.message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    // SAF OpenDocument for importing ZIP
    val importZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val fileName = queryDisplayName(context, uri) ?: "coleccion.zip"
            zipMuseVm.inspectZipUri(uri, fileName)
        }
    }

    // SAF CreateDocument for exporting full datos/ backup ZIP
    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            zipMuseVm.exportBackupZip(uri)
        }
    }

    // SAF OpenDocumentTree for linking a working folder on the phone
    val selectFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            container.folderWorkspaceService.persistTreePermission(uri)
            val folderName = container.folderWorkspaceService.getFolderDisplayName(uri)
            scope.launch {
                settingsVm.setWorkspaceFolder(uri.toString(), folderName)
            }
            if (catalogState.isEmptyCatalog) {
                zipMuseVm.syncFromWorkspaceFolder(uri, ZipImportMode.MERGE)
            } else {
                pendingFolderSyncUri = uri
            }
        }
    }

    val launchImportZip = {
        importZipLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream"))
    }
    val launchExportBackup = {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        exportBackupLauncher.launch("mi_coleccion_respaldo_$stamp.zip")
    }
    val launchSelectFolder = {
        selectFolderLauncher.launch(null)
    }
    val launchSyncLinkedFolder = {
        val raw = prefs.workspaceFolderUri
        if (raw.isNullOrBlank()) {
            launchSelectFolder()
        } else {
            val uri = Uri.parse(raw)
            if (catalogState.isEmptyCatalog) {
                zipMuseVm.syncFromWorkspaceFolder(uri, ZipImportMode.MERGE)
            } else {
                pendingFolderSyncUri = uri
            }
        }
    }
    val launchExportLinkedFolder = {
        val raw = prefs.workspaceFolderUri
        if (raw.isNullOrBlank()) {
            launchSelectFolder()
        } else {
            zipMuseVm.exportToWorkspaceFolder(Uri.parse(raw))
        }
    }
    val clearLinkedFolder = {
        val raw = prefs.workspaceFolderUri
        if (!raw.isNullOrBlank()) {
            runCatching {
                context.contentResolver.releasePersistableUriPermission(
                    Uri.parse(raw),
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
        }
        scope.launch { settingsVm.setWorkspaceFolder(null, null) }
        Toast.makeText(context, "Carpeta desvinculada", Toast.LENGTH_SHORT).show()
    }
    val toggleHideInternalCosts: () -> Unit = {
        val nextHidden = !prefs.hideInternalCosts
        scope.launch { container.preferencesRepository.setHideInternalCosts(nextHidden) }
    }

    MiColeccionTheme(
        themeMode = prefs.themeMode,
        accentVariant = prefs.accentVariant,
        dynamicColor = prefs.dynamicColor,
        reduceTransparency = prefs.reduceTransparency,
        glassProfile = prefs.glassProfile,
        animationSpeed = prefs.animationSpeed,
        reduceMotionPreference = prefs.reduceMotion,
        hapticsEnabled = prefs.hapticsEnabled,
        hiddenHomeSections = prefs.hiddenHomeSections
    ) {
        val bottomBlurRegistry = remember { BottomBlurRegistry() }
        val saveBrandIconOverride: (String, String?) -> Unit = remember(scope, container) {
            { key, slug ->
                scope.launch { container.preferencesRepository.setServiceIconOverride(key, slug) }
            }
        }
        CompositionLocalProvider(
            LocalBottomBlurRegistry provides bottomBlurRegistry,
            com.example.ui.components.LocalBrandIconOverrides provides prefs.serviceIconOverrides,
            com.example.ui.components.LocalBrandIconOverrideSaver provides saveBrandIconOverride
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                Box(modifier = Modifier.fillMaxSize()) {
                    // Full-bleed Haze capture source covering ambient backdrop + ALL scrollable content
                    AmbientAtmosphereBackdrop(
                        modifier = Modifier
                            .fillMaxSize()
                            .hazeSource(hazeState)
                    ) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            if (useRail && subRoute is SubRoute.None) {
                                NavigationRail(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.90f),
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                                ) {
                                    Spacer(Modifier.height(16.dp))
                                    MainTab.entries.forEach { tab ->
                                        val selected = activeTab == tab
                                        val railInteraction = remember { MutableInteractionSource() }
                                        val railPressed by railInteraction.collectIsPressedAsState()
                                        var railTapTrigger by remember { mutableIntStateOf(0) }
                                        NavigationRailItem(
                                            selected = selected,
                                            interactionSource = railInteraction,
                                            onClick = {
                                                if (selected) railTapTrigger++ else activeTab = tab
                                            },
                                            icon = {
                                                ExpressiveNavIcon(
                                                    drawable = tab.navDrawable,
                                                    selected = selected,
                                                    tint = LocalContentColor.current,
                                                    reduceMotion = com.example.ui.theme.LocalGlassSettings.current.reduceMotion,
                                                    pressed = railPressed,
                                                    tapTrigger = railTapTrigger,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                            },
                                            label = { Text(tab.label) },
                                            modifier = Modifier.testTag(tab.testTag)
                                        )
                                    }
                                }
                            }

                            Scaffold(
                                containerColor = Color.Transparent,
                                contentColor = MaterialTheme.colorScheme.onBackground,
                                contentWindowInsets = WindowInsets(0, 0, 0, 0)
                            ) { _ ->
                                val reduceMotion = com.example.ui.theme.LocalGlassSettings.current.reduceMotion
                                @OptIn(ExperimentalSharedTransitionApi::class)
                                SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
                                    AnimatedContent(
                                        targetState = Pair(subRoute, activeTab),
                                        transitionSpec = {
                                            val shared = initialState.first != SubRoute.None || targetState.first != SubRoute.None
                                            val forward = if (initialState.second != targetState.second) {
                                                targetState.second.ordinal > initialState.second.ordinal
                                            } else targetState.first != SubRoute.None
                                            ExpressiveTransitions.window(reduceMotion, forward, shared)
                                                .using(SizeTransform(clip = false))
                                        },
                                        label = "main_nav_transition",
                                        modifier = Modifier.fillMaxSize()
                                    ) { (currentSub, currentTab) ->
                                        when (currentSub) {
                                            is SubRoute.Detail -> {
                                                val product = catalogState.allProducts.firstOrNull { it.id == currentSub.productId }
                                                if (product != null) {
                                                    ProductDetailScreen(
                                                        product = product,
                                                        providers = catalogState.providers,
                                                        mediaStorage = container.mediaStorageManager,
                                                        onBack = { subRoute = SubRoute.None },
                                                        onEdit = {
                                                            openedEditorFromFab = false
                                                            editorVm.loadProduct(product)
                                                            subRoute = SubRoute.Editor
                                                        },
                                                        onExportImage = {
                                                            settingsVm.selectExportProduct(product.id, product.options.firstOrNull()?.id)
                                                            subRoute = SubRoute.ExportImage(returnProductId = product.id)
                                                        },
                                                        onAddToMuse = {
                                                            zipMuseVm.toggleMuseProduct(product, catalogState.allProducts)
                                                            activeTab = MainTab.MUSE
                                                            subRoute = SubRoute.None
                                                        },
                                                        onDelete = {
                                                            catalogVm.deleteProduct(product.id)
                                                            subRoute = SubRoute.None
                                                        },
                                                        sharedSourceKey = lastOpenedSourceKey,
                                                        sharedTransitionScope = this@SharedTransitionLayout,
                                                        animatedVisibilityScope = this@AnimatedContent,
                                                        hideInternalCosts = prefs.hideInternalCosts,
                                                        onToggleHideInternalCosts = toggleHideInternalCosts
                                                    )
                                                } else {
                                                    subRoute = SubRoute.None
                                                }
                                            }

                                            SubRoute.Editor -> {
                                                val allCatalogTags = remember(catalogState.allProducts) {
                                                    catalogState.allProducts.flatMap { it.tags }.distinct().sorted()
                                                }
                                                ProductEditorScreen(
                                                    uiState = editorState,
                                                    viewModel = editorVm,
                                                    groups = catalogState.groups,
                                                    providers = catalogState.providers,
                                                    mediaStorage = container.mediaStorageManager,
                                                    onBack = { subRoute = SubRoute.None },
                                                    useFabSharedBounds = openedEditorFromFab && !editorState.isEditingExisting,
                                                    sharedTransitionScope = this@SharedTransitionLayout,
                                                    animatedVisibilityScope = this@AnimatedContent,
                                                    allCatalogTags = allCatalogTags
                                                )
                                            }

                                            is SubRoute.ExportImage -> {
                                                ExportImageScreen(
                                                    products = catalogState.allProducts,
                                                    exportState = exportState,
                                                    viewModel = settingsVm,
                                                    mediaStorage = container.mediaStorageManager,
                                                    onBack = {
                                                        subRoute = currentSub.returnProductId?.let { SubRoute.Detail(it) } ?: SubRoute.None
                                                    },
                                                    sharedTransitionScope = this@SharedTransitionLayout,
                                                    animatedVisibilityScope = this@AnimatedContent,
                                                    sharedProductId = currentSub.returnProductId
                                                )
                                            }

                                            SubRoute.None -> when (currentTab) {
                                                MainTab.CATALOG -> Box(modifier = Modifier.fillMaxSize()) {
                                                    CatalogHomeScreen(
                                                        uiState = catalogState,
                                                        mediaStorage = container.mediaStorageManager,
                                                        onOpenProduct = { p, sourceKey ->
                                                            restoreSearch = sourceKey.startsWith("search_")
                                                            lastOpenedSourceKey = sourceKey
                                                            subRoute = SubRoute.Detail(p.id)
                                                        },
                                                        onNewProduct = {
                                                            openedEditorFromFab = false
                                                            editorVm.prepareNewProduct()
                                                            subRoute = SubRoute.Editor
                                                        },
                                                        onLaunchImportZip = launchImportZip,
                                                        onSelectWorkspaceFolder = launchSelectFolder,
                                                        onQueryChange = catalogVm::updateQuery,
                                                        onCommitQuery = catalogVm::commitSearchToHistory,
                                                        onClearSearchHistory = catalogVm::clearSearchHistory,
                                                        onSelectGroup = catalogVm::selectGroup,
                                                        onSelectProvider = catalogVm::selectProvider,
                                                        onSelectAvailability = catalogVm::selectAvailability,
                                                        onSelectModality = catalogVm::selectModality,
                                                        onSelectColor = catalogVm::selectColor,
                                                        onSelectSort = catalogVm::selectSort,
                                                        onClearFilters = catalogVm::clearFilters,
                                                        onToggleLayout = catalogVm::toggleGridLayout,
                                                        listState = catalogListState,
                                                        sharedTransitionScope = this@SharedTransitionLayout,
                                                        animatedVisibilityScope = this@AnimatedContent,
                                                        restoreSearchOnEntry = restoreSearch,
                                                        onSearchOpenChange = { isCatalogSearchOpen = it; if (it) restoreSearch = false },
                                                        onMoveProductUp = catalogVm::moveProductUp,
                                                        onMoveProductDown = catalogVm::moveProductDown,
                                                        onImportAdProduct = { ad ->
                                                            openedEditorFromFab = false
                                                            editorVm.prepareFromParsedAd(ad)
                                                            subRoute = SubRoute.Editor
                                                        },
                                                        hideInternalCosts = prefs.hideInternalCosts,
                                                        onToggleHideInternalCosts = toggleHideInternalCosts
                                                    )

                                                    if (!catalogState.isEmptyCatalog && !isCatalogSearchOpen) {
                                                        val fabBottomPad by animateDpAsState(
                                                            targetValue = if (!useRail && !isImeVisible) 80.dp else 20.dp,
                                                            animationSpec = GelMotion.snappy(),
                                                            label = "fab_ime_bottom_pad"
                                                        )
                                                        val reduceMotion = com.example.ui.theme.LocalGlassSettings.current.reduceMotion
                                                        val fabCorner by animateDpAsState(
                                                            targetValue = if (isFabExpanded || isImeVisible) 28.dp else 18.dp,
                                                            animationSpec = if (reduceMotion) androidx.compose.animation.core.snap() else GelMotion.snappy(),
                                                            label = "fab_corner_morph"
                                                        )
                                                        val fabShape = RoundedCornerShape(fabCorner)
                                                        val fabSharedMod = if (!reduceMotion) {
                                                            with(this@SharedTransitionLayout) {
                                                                Modifier.sharedBounds(
                                                                    sharedContentState = rememberSharedContentState(key = "fab_new_product"),
                                                                    animatedVisibilityScope = this@AnimatedContent,
                                                                    resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
                                                                    clipInOverlayDuringTransition = OverlayClip(fabShape)
                                                                )
                                                            }
                                                        } else {
                                                            Modifier
                                                        }
                                                        SmallExtendedFloatingActionButton(
                                                            text = { Text("Nuevo") },
                                                            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                                                            onClick = {
                                                                openedEditorFromFab = true
                                                                editorVm.prepareNewProduct()
                                                                subRoute = SubRoute.Editor
                                                            },
                                                            expanded = isFabExpanded || isImeVisible,
                                                            shape = fabShape,
                                                            containerColor = MaterialTheme.colorScheme.primary,
                                                            contentColor = MaterialTheme.colorScheme.onPrimary,
                                                            modifier = Modifier
                                                                .align(androidx.compose.ui.Alignment.BottomEnd)
                                                                .windowInsetsPadding(WindowInsets.navigationBars)
                                                                .padding(end = 16.dp, bottom = fabBottomPad)
                                                                .then(fabSharedMod)
                                                                .glassTopHighlight(
                                                                    shape = fabShape,
                                                                    strokeWidth = 1.2.dp,
                                                                    intensity = 0.95f
                                                                )
                                                                .testTag("fab_new_product")
                                                        )
                                                    }
                                                }

                                                MainTab.MUSE -> MuseScreen(
                                                    products = catalogState.allProducts,
                                                    uiState = museState,
                                                    history = museHistory,
                                                    viewModel = zipMuseVm,
                                                    mediaStorage = container.mediaStorageManager
                                                )

                                                MainTab.CLIENTS -> ClientsScreen(
                                                    viewModel = clientsVm,
                                                    onOpenSettings = {
                                                        activeTab = MainTab.SETTINGS
                                                        subRoute = SubRoute.None
                                                    },
                                                    useRail = useRail,
                                                    initialClientKey = pendingClientKey,
                                                    initialAlertStage = pendingAlertStage,
                                                    onConsumeInitialClient = onConsumePendingClient,
                                                    onSearchOpenChange = { isClientsSearchOpen = it },
                                                    catalogProducts = catalogState.allProducts,
                                                    catalogGroups = catalogState.groups
                                                )

                                                MainTab.SETTINGS -> SettingsAndGeminiScreen(
                                                    prefs = prefs,
                                                    vaultState = vaultState,
                                                    groups = catalogState.groups,
                                                    providers = catalogState.providers,
                                                    settingsViewModel = settingsVm,
                                                    clientsViewModel = clientsVm,
                                                    catalogProducts = catalogState.allProducts,
                                                    geminiVault = container.geminiVault,
                                                    onImportZip = launchImportZip,
                                                    onExportBackupZip = launchExportBackup,
                                                    onSelectWorkspaceFolder = launchSelectFolder,
                                                    onSyncFromFolder = launchSyncLinkedFolder,
                                                    onExportToFolder = launchExportLinkedFolder,
                                                    onClearWorkspaceFolder = clearLinkedFolder,
                                                    onAddGroup = { name, parentId -> catalogVm.saveGroup(name, parentId = parentId) },
                                                    onMoveGroupUp = { catalogVm.moveGroupUp(it) },
                                                    onMoveGroupDown = { catalogVm.moveGroupDown(it) },
                                                    onDeleteGroup = { catalogVm.deleteGroup(it) },
                                                    onAddProvider = { name, note -> catalogVm.saveProvider(name, note) },
                                                    onDeleteProvider = { catalogVm.deleteProvider(it) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Scroll-aware frosted blur band along bottom viewport edge (hides completely at scroll end)
                    if (subRoute is SubRoute.None && !isAnySearchOpen && !isImeVisible) {
                        val navBottomPad = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                        ProgressiveBottomBlurBand(
                            hazeState = hazeState,
                            targetVisibility = bottomBlurRegistry.visibilityFor(activeTab.name),
                            height = if (useRail) navBottomPad + 42.dp else navBottomPad + 84.dp
                        )
                    }

                    // FloatingBottomNavBar rendered as a sibling ABOVE hazeSource so Haze blurs the FULL scene underneath
                    androidx.compose.animation.AnimatedVisibility(
                        visible = !useRail && subRoute is SubRoute.None && !isImeVisible && !isAnySearchOpen,
                        enter = if (com.example.ui.theme.LocalGlassSettings.current.reduceMotion) androidx.compose.animation.EnterTransition.None else slideInVertically(GelMotion.snappy()) { it } + fadeIn(tween(180)),
                        exit = if (com.example.ui.theme.LocalGlassSettings.current.reduceMotion) androidx.compose.animation.ExitTransition.None else slideOutVertically { it } + fadeOut(tween(140)),
                        modifier = Modifier.align(androidx.compose.ui.Alignment.BottomCenter)
                    ) {
                        val reduceMotion = com.example.ui.theme.LocalGlassSettings.current.reduceMotion
                        val navItems = remember(reduceMotion) {
                            MainTab.entries.map { tab ->
                                FloatingNavItem(
                                    value = tab,
                                    label = tab.label,
                                    selectedIcon = tab.selectedIcon,
                                    unselectedIcon = tab.unselectedIcon,
                                    testTag = tab.testTag,
                                    iconContent = { isSelected, tint, pressed, tapTrigger ->
                                        ExpressiveNavIcon(
                                            drawable = tab.navDrawable,
                                            selected = isSelected,
                                            tint = tint,
                                            reduceMotion = reduceMotion,
                                            pressed = pressed,
                                            tapTrigger = tapTrigger,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                )
                            }
                        }
                        FloatingBottomNavBar(
                            items = navItems,
                            selected = activeTab,
                            onSelect = { activeTab = it },
                            hazeState = hazeState
                        )
                    }
                }
            }

            ZipImportSheet(
                state = zipState,
                onConfirmImport = { uri, mode -> zipMuseVm.confirmImport(uri, mode) },
                onDismiss = zipMuseVm::dismissZipModal
            )

            pendingFolderSyncUri?.let { folderUri ->
                ExpressiveAlertDialog(
                    onDismissRequest = { pendingFolderSyncUri = null },
                    title = { Text("Sincronizar carpeta") },
                    text = {
                        Text(
                            "Ya tienes productos en el catálogo. ¿Deseas fusionar/actualizar con la carpeta «${prefs.workspaceFolderName ?: "seleccionada"}» o reemplazar la colección local?"
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = { close {
                                pendingFolderSyncUri = null
                                zipMuseVm.syncFromWorkspaceFolder(folderUri, ZipImportMode.MERGE)
                            } }
                        ) { Text("Fusionar") }
                    },
                    dismissButton = {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(
                                onClick = { close { pendingFolderSyncUri = null } }
                            ) { Text("Cancelar") }
                            TextButton(
                                onClick = { close {
                                    pendingFolderSyncUri = null
                                    zipMuseVm.syncFromWorkspaceFolder(folderUri, ZipImportMode.REPLACE)
                                } }
                            ) { Text("Reemplazar", color = MaterialTheme.colorScheme.error) }
                        }
                    }
                )
            }
        }
    }
}

private class SimpleViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
        modelClass.isAssignableFrom(CatalogViewModel::class.java) ->
            CatalogViewModel(container.catalogRepository, container.preferencesRepository) as T
        modelClass.isAssignableFrom(EditorViewModel::class.java) ->
            EditorViewModel(
                container.catalogRepository,
                container.preferencesRepository,
                container.mediaStorageManager,
                container.geminiVault,
                container.geminiApiClient
            ) as T
        modelClass.isAssignableFrom(ZipAndMuseViewModel::class.java) ->
            ZipAndMuseViewModel(
                container.catalogRepository,
                container.zipCatalogService,
                container.folderWorkspaceService,
                container.museZipGenerator,
                container.mediaStorageManager
            ) as T
        modelClass.isAssignableFrom(ClientsViewModel::class.java) ->
            ClientsViewModel(
                container.gestionSheetsClient,
                container.googleSheetsAuthManager,
                container.preferencesRepository,
                container.http3RateClient
            ) as T
        modelClass.isAssignableFrom(ExportAndSettingsViewModel::class.java) ->
            ExportAndSettingsViewModel(
                container.preferencesRepository,
                container.geminiVault,
                container.catalogRepository,
                container.mediaStorageManager,
                container.geminiApiClient
            ) as T
        else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}

private fun queryDisplayName(context: android.content.Context, uri: android.net.Uri): String? {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()
}
