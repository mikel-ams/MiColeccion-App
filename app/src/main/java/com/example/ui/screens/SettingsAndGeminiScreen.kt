package com.example.ui.screens

import com.example.ui.components.InsetGroupColumn
import com.example.ui.components.VisualOptions
import com.example.ui.components.effectSwitch
import com.example.ui.components.insetItemShape

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.example.ui.theme.LocalGlassSettings
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SubdirectoryArrowRight
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.example.data.local.AppPreferences
import com.example.data.remote.GeminiModelOption
import com.example.data.remote.SUPPORTED_GEMINI_MODELS
import com.example.data.security.BiometricStatus
import com.example.data.security.GeminiVault
import com.example.domain.model.CatalogGroup
import com.example.domain.model.CatalogProvider
import com.example.ui.components.CustomSelectDropdown
import com.example.ui.components.FloatingTopBlurHeader
import com.example.ui.components.GelMotion
import com.example.ui.components.ReportBottomBlurVisibility
import com.example.ui.components.SegmentedSlider
import com.example.ui.components.rememberBottomScrollBlurFactor
import com.example.ui.theme.AccentColorVariant
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.theme.TechMonoStyle
import com.example.ui.theme.ThemeMode
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import com.example.domain.model.DEFAULT_TASAS_API_URL
import com.example.domain.model.SubscriptionKind
import com.example.domain.model.SubscriptionPricing
import com.example.ui.theme.glassTopHighlight
import com.example.ui.theme.liquidGlass
import com.example.ui.viewmodel.ClientsUiEffect
import com.example.ui.viewmodel.ClientsViewModel
import com.example.ui.viewmodel.ExportAndSettingsViewModel
import com.example.ui.viewmodel.VaultUiState
import com.example.worker.SubscriptionAlertScheduler
import androidx.compose.ui.text.input.KeyboardType
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@Composable
fun SettingsAndGeminiScreen(
    prefs: AppPreferences,
    vaultState: VaultUiState,
    groups: List<CatalogGroup>,
    providers: List<CatalogProvider>,
    settingsViewModel: ExportAndSettingsViewModel,
    clientsViewModel: ClientsViewModel,
    geminiVault: GeminiVault,
    onImportZip: () -> Unit,
    onExportBackupZip: () -> Unit,
    onSelectWorkspaceFolder: () -> Unit,
    onSyncFromFolder: () -> Unit,
    onExportToFolder: () -> Unit,
    onClearWorkspaceFolder: () -> Unit,
    onAddGroup: (name: String, parentId: String?) -> Unit,
    onMoveGroupUp: (String) -> Unit,
    onMoveGroupDown: (String) -> Unit,
    onDeleteGroup: (String) -> Unit,
    onAddProvider: (String, String) -> Unit,
    onDeleteProvider: (String) -> Unit,
    catalogProducts: List<com.example.domain.model.Product> = emptyList()
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val scope = rememberCoroutineScope()
    var showCatalogHistory by remember { mutableStateOf(false) }
    if (showCatalogHistory) {
        WorkspaceHistoryDialog(context, payments = false, onDismiss = { showCatalogHistory = false },
            onRestore = { settingsViewModel.restoreCatalogSnapshot(it) })
    }
    val headerHazeState = rememberHazeState()
    val density = LocalDensity.current
    var headerHeightPx by remember { mutableIntStateOf(0) }
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val measuredHeaderPad = if (headerHeightPx > 0) with(density) { headerHeightPx.toDp() } else statusTop + 68.dp

    var apiKeyInput by remember { mutableStateOf("") }
    var newGroupInput by remember { mutableStateOf("") }
    val expandedParentIds = remember { mutableStateMapOf<String, Boolean>() }
    val subgroupInputs = remember { mutableStateMapOf<String, String>() }
    var newProviderInput by remember { mutableStateOf("") }
    var newProviderNote by remember { mutableStateOf("") }

    val discoveredModels by settingsViewModel.discoveredModels.collectAsStateWithLifecycle()
    val isLoadingModels by settingsViewModel.isLoadingModels.collectAsStateWithLifecycle()
    val modelsStatusMessage by settingsViewModel.modelsStatusMessage.collectAsStateWithLifecycle()
    val diagnostics by settingsViewModel.diagnostics.collectAsStateWithLifecycle()
    val diagnosticsMessage by settingsViewModel.diagnosticsMessage.collectAsStateWithLifecycle()
    val isDiagnosticsBusy by settingsViewModel.isDiagnosticsBusy.collectAsStateWithLifecycle()

    val clientsState by clientsViewModel.uiState.collectAsStateWithLifecycle()
    var gestionRateUrlInput by remember(prefs.gestionRateUrl) { mutableStateOf(prefs.gestionRateUrl) }
    var transferSurchargeInput by remember(prefs.clientTransferSurchargeCup) {
        mutableStateOf(SubscriptionPricing.formatRate(prefs.clientTransferSurchargeCup))
    }
    var paymentCardInput by remember(prefs.paymentCardNumber) { mutableStateOf(prefs.paymentCardNumber) }
    var paymentPhoneInput by remember(prefs.paymentPhoneNumber) { mutableStateOf(prefs.paymentPhoneNumber) }
    var gestionFeedback by remember { mutableStateOf<String?>(null) }
    var gestionError by remember { mutableStateOf<String?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        scope.launch {
            settingsViewModel.setClientsNotificationsEnabled(granted)
            if (granted) {
                SubscriptionAlertScheduler.scheduleDailyMorningCheck(context)
                gestionFeedback = "Alertas de vencimiento activadas (4 y 2 días antes)."
                gestionError = null
            } else {
                SubscriptionAlertScheduler.cancel(context)
                gestionError = "Permiso de notificaciones denegado. Puedes activarlo en Ajustes del sistema."
            }
        }
    }

    val googleAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            clientsViewModel.onGoogleAuthResult(context, result.data)
        } else {
            val msg = if (result.resultCode == Activity.RESULT_CANCELED) {
                "Autorización de Google cancelada."
            } else {
                "No se recibió respuesta válida de Google (resultado ${result.resultCode})."
            }
            gestionError = msg
            clientsViewModel.onGoogleAuthCancelled(msg)
        }
    }

    LaunchedEffect(clientsViewModel) {
        clientsViewModel.effects.collectLatest { effect ->
            when (effect) {
                is ClientsUiEffect.LaunchGoogleAuth -> {
                    googleAuthLauncher.launch(
                        IntentSenderRequest.Builder(effect.intentSender).build()
                    )
                }
                is ClientsUiEffect.ShowMessage -> {
                    gestionFeedback = effect.message
                    gestionError = null
                }
                else -> Unit
            }
        }
    }

    LaunchedEffect(Unit) {
        settingsViewModel.refreshDiagnostics()
    }

    // Inline expandable accordion cards keep users inside Settings without opening sub-windows.
    var expandedSection by rememberSaveable { mutableStateOf<String?>(null) }
    val reduceMotion = LocalGlassSettings.current.reduceMotion
    val sections = listOf(
        Triple("appearance", "Apariencia y accesibilidad", Icons.Rounded.Palette),
        Triple("folder", "Carpeta de trabajo", Icons.Rounded.FolderOpen),
        Triple("backup", "Datos y respaldo ZIP", Icons.Rounded.FolderZip),
        Triple("gemini", "Gemini IA y bóveda biométrica", Icons.Rounded.AutoAwesome),
        Triple("groups", "Grupos y subgrupos", Icons.Rounded.Groups),
        Triple("providers", "Proveedores", Icons.Rounded.Storefront),
        Triple("services", "Gestión y Suscripciones", Icons.Rounded.People),
        Triple("diagnostics", "Diagnóstico local", Icons.Rounded.Memory)
    )
    val menuScrollState = rememberScrollState()
    val bottomBlurVisibility = rememberBottomScrollBlurFactor(menuScrollState)
    ReportBottomBlurVisibility("SETTINGS", bottomBlurVisibility)
    BackHandler(enabled = expandedSection != null) { expandedSection = null }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(headerHazeState)
                .verticalScroll(menuScrollState)
                .padding(horizontal = 16.dp)
                .padding(top = measuredHeaderPad + 8.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            val groupedSections = listOf(
                "Personalización" to sections.subList(0, 1),
                "Colección" to sections.subList(1, 3),
                "Servicios y organización" to sections.subList(3, 7),
                "Mantenimiento" to sections.subList(7, sections.size)
            )
            groupedSections.forEach { (groupTitle, itemsInGroup) ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = groupTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                    InsetGroupColumn {
                        itemsInGroup.forEachIndexed { localIndex, (id, title, icon) ->
                            val isExpanded = expandedSection == id
                            val shape = insetItemShape(localIndex, itemsInGroup.size)
                            val cardColor by animateColorAsState(
                                targetValue = if (isExpanded) MaterialTheme.colorScheme.surfaceContainerHighest
                                else MaterialTheme.colorScheme.surfaceContainerHigh,
                                animationSpec = if (reduceMotion) snap() else tween(180),
                                label = "settings_card_bg_$id"
                            )
                            val borderColor by animateColorAsState(
                                targetValue = if (isExpanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.36f)
                                else Color.Transparent,
                                animationSpec = if (reduceMotion) snap() else tween(180),
                                label = "settings_card_border_$id"
                            )
                            val chevronRotation by animateFloatAsState(
                                targetValue = if (isExpanded) 180f else 0f,
                                animationSpec = if (reduceMotion) snap() else GelMotion.snappy(),
                                label = "settings_card_chevron_$id"
                            )
                            Surface(
                                color = cardColor,
                                shape = shape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, borderColor, shape)
                                    .clip(shape)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 64.dp)
                                            .testTag("settings_card_$id")
                                            .semantics {
                                                stateDescription = if (isExpanded) "Desplegado" else "Contraído"
                                            }
                                            .clickable {
                                                expandedSection = if (isExpanded) null else id
                                            }
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        SettingSectionIcon(icon, selected = isExpanded)
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = if (isExpanded) FontWeight.SemiBold else FontWeight.Medium
                                            ),
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = if (isExpanded) "Contraer $title" else "Desplegar $title",
                                            tint = if (isExpanded) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.rotate(chevronRotation)
                                        )
                                    }
                                    AnimatedVisibility(
                                        visible = isExpanded,
                                        enter = if (reduceMotion) fadeIn(snap())
                                        else expandVertically(GelMotion.smooth()) + fadeIn(tween(180)),
                                        exit = if (reduceMotion) fadeOut(snap())
                                        else shrinkVertically(GelMotion.smooth()) + fadeOut(tween(120))
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            HorizontalDivider(
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                            )
                                            when (id) {
                                                "appearance" -> {
            // Appearance
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                com.example.LauncherIconPicker()
                SegmentedSlider(
                    options = ThemeMode.entries,
                    selected = prefs.themeMode,
                    labelProvider = {
                        when (it) {
                            ThemeMode.SYSTEM -> "Sistema"
                            ThemeMode.DARK -> "Oscuro"
                            ThemeMode.LIGHT -> "Claro"
                        }
                    },
                    onSelect = { mode -> scope.launch { settingsViewModel.setThemeMode(mode) } },
                    testTagPrefix = "theme_seg"
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Variante de tema",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AccentColorVariant.entries.forEach { variant ->
                            val isSelected = prefs.accentVariant == variant && !prefs.dynamicColor
                            Surface(
                                onClick = {
                                    scope.launch {
                                        if (prefs.dynamicColor) {
                                            settingsViewModel.setDynamicColor(false)
                                        }
                                        settingsViewModel.setAccentVariant(variant)
                                    }
                                },
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) {
                                    variant.swatch.copy(alpha = 0.14f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .border(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) variant.swatch else MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .testTag("accent_variant_${variant.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .background(variant.swatch),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (isSelected) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = "${variant.label} seleccionado",
                                                        tint = variant.onSwatch,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .align(Alignment.CenterVertically)
                                                    .clip(CircleShape)
                                                    .background(variant.secondarySwatch)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .align(Alignment.CenterVertically)
                                                    .clip(CircleShape)
                                                    .background(variant.tertiarySwatch)
                                            )
                                        }
                                        Text(
                                            text = variant.label,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    if (variant == AccentColorVariant.OBSIDIANA_AMBAR) {
                                        Text(
                                            text = "Por defecto",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                SettingSwitchRow(
                    title = "Color dinámico (Material You)",
                    subtitle = "Usa la paleta del fondo de pantalla en Android 12+.",
                    checked = prefs.dynamicColor,
                    onCheckedChange = { scope.launch { settingsViewModel.setDynamicColor(it) } }
                )
                VisualOptions(
                    glassProfile = prefs.glassProfile,
                    animationSpeed = prefs.animationSpeed,
                    reduceMotion = prefs.reduceMotion,
                    hapticsEnabled = prefs.hapticsEnabled,
                    hiddenSections = prefs.hiddenHomeSections,
                    onGlassProfile = { profile -> scope.launch { settingsViewModel.setGlassProfile(profile) } },
                    onAnimationSpeed = { rate -> scope.launch { settingsViewModel.setAnimationSpeed(rate) } },
                    onReduceMotion = { reduced -> scope.launch { settingsViewModel.setReduceMotion(reduced) } },
                    onHapticsEnabled = { enabled -> scope.launch { settingsViewModel.setHapticsEnabled(enabled) } },
                    onToggleSection = { key, visible ->
                        val next = if (visible) prefs.hiddenHomeSections - key else prefs.hiddenHomeSections + key
                        scope.launch { settingsViewModel.setHiddenHomeSections(next) }
                    }
                )
                SettingSwitchRow(
                    title = "Reducir transparencia",
                    subtitle = "Activa superficies sólidas de alto contraste.",
                    checked = prefs.reduceTransparency,
                    onCheckedChange = { scope.launch { settingsViewModel.setReduceTransparency(it) } }
                )
                var showBrandCatalogSheet by remember { mutableStateOf(false) }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showBrandCatalogSheet = true }
                        .testTag("settings_brand_icons_catalog_row")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Iconos de marcas y servicios",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${com.example.domain.model.BrandIconCatalog.all.size} SVG vía Simple Icons CDN con caché local · ${prefs.serviceIconOverrides.size} personalizado(s)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = { showBrandCatalogSheet = true }) {
                                Text("Explorar")
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf("googlegemini", "openai", "spotify", "youtube", "netflix", "canva").forEachIndexed { idx, slug ->
                                com.example.ui.components.BrandIconBadge(
                                    serviceName = slug,
                                    explicitSlug = slug,
                                    size = 36.dp,
                                    shapeIndex = idx
                                )
                            }
                        }
                    }
                }
                if (showBrandCatalogSheet) {
                    com.example.ui.components.BrandIconPickerSheet(
                        targetTitle = "Vista previa del catálogo",
                        currentOverrideSlug = null,
                        detectedBrand = null,
                        onSelectSlug = {},
                        onDismiss = { showBrandCatalogSheet = false }
                    )
                }
            }
                                                }
                                                "folder" -> {
            // Linked phone folder (SAF OpenDocumentTree)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val hasFolder = !prefs.workspaceFolderUri.isNullOrBlank()
                Text(
                    text = if (hasFolder) {
                        "Vinculada: ${prefs.workspaceFolderName ?: "Carpeta seleccionada"}"
                    } else {
                        "Elige tu carpeta datos/ (o su carpeta padre) en el teléfono para leer y guardar productos e imágenes directamente sin comprimir."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (hasFolder) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (hasFolder) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onSyncFromFolder,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .glassTopHighlight(shape = CircleShape, strokeWidth = 1.dp, intensity = 0.85f)
                                .testTag("settings_sync_folder_button")
                        ) {
                            Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sincronizar")
                        }
                        OutlinedButton(
                            onClick = onExportToFolder,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("settings_save_folder_button")
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Exportar")
                        }
                    }
                    TextButton(onClick = { showCatalogHistory = true }) { Text("Historial y restauración") }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = onSelectWorkspaceFolder) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Cambiar carpeta")
                        }
                        TextButton(
                            onClick = onClearWorkspaceFolder,
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) {
                            Icon(Icons.Rounded.LinkOff, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Desvincular")
                        }
                    }
                } else {
                    Button(
                        onClick = onSelectWorkspaceFolder,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .glassTopHighlight(shape = CircleShape, strokeWidth = 1.dp, intensity = 0.85f)
                            .testTag("settings_select_folder_button")
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Elegir carpeta del teléfono")
                    }
                }
            }
                                                }
                                                "backup" -> {
            // Data & ZIP backup
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Compatible con la estructura datos/ v1.13.3 (config JSON, fichas .md e imágenes WebP).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onImportZip,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("settings_import_zip_button")
                    ) {
                        Icon(Icons.Rounded.FolderZip, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Importar")
                    }
                    OutlinedButton(
                        onClick = onExportBackupZip,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("settings_export_zip_button")
                    ) {
                        Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Respaldar")
                    }
                }
            }
                                                }
                                                "gemini" -> {
            // Gemini BYOK & Biometric Vault
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Opcional. Tu API key se cifra localmente con Android Keystore (AES-256-GCM) y queda excluida de copias en la nube. Palette API funciona siempre offline.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val availableModels = remember(discoveredModels, prefs.geminiModel) {
                    val base = discoveredModels.ifEmpty { SUPPORTED_GEMINI_MODELS }
                    if (base.any { it.id == prefs.geminiModel } || prefs.geminiModel.isBlank()) base
                    else listOf(
                        GeminiModelOption(prefs.geminiModel, prefs.geminiModel, "Modelo guardado")
                    ) + base
                }
                val selectedModel = availableModels.firstOrNull { it.id == prefs.geminiModel }
                    ?: availableModels.first()
                CustomSelectDropdown(
                    label = "Modelo",
                    options = availableModels,
                    selected = selectedModel,
                    optionLabel = { it.label },
                    onSelect = { opt -> scope.launch { settingsViewModel.setGeminiModel(opt.id) } },
                    testTag = "gemini_model_select"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        enabled = vaultState.hasKey && !isLoadingModels,
                        onClick = { settingsViewModel.refreshGeminiModels() },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("gemini_refresh_models_button")
                    ) {
                        if (isLoadingModels) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text("Actualizar modelos")
                    }
                    modelsStatusMessage?.let { status ->
                        Text(
                            text = status,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (vaultState.keyInvalidated) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                            Text(
                                "La clave de cifrado del dispositivo cambió o se invalidó. Vuelve a ingresar tu API key.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (vaultState.hasKey) Icons.Rounded.Lock else Icons.Rounded.Key,
                            contentDescription = null,
                            tint = if (vaultState.hasKey) LocalSemanticColors.current.available else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (vaultState.hasKey) "Clave guardada (${vaultState.maskedHint ?: "cifrada"})"
                                else "Sin API key configurada",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = when (vaultState.biometricStatus) {
                                    BiometricStatus.AVAILABLE -> "Protección biométrica disponible."
                                    BiometricStatus.NOT_ENROLLED -> "Sin huella/bloqueo configurado; cifrado local activo."
                                    BiometricStatus.UNAVAILABLE -> "Biometría no disponible en este equipo."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (!vaultState.isUnlocked && vaultState.hasKey && vaultState.biometricStatus == BiometricStatus.AVAILABLE && activity != null) {
                    OutlinedButton(
                        onClick = {
                            geminiVault.promptBiometric(
                                activity = activity,
                                title = "Desbloquear bóveda Gemini",
                                subtitle = "Verifica tu identidad para actualizar o eliminar tu API key",
                                onSuccess = { settingsViewModel.markVaultUnlocked(true) },
                                onError = { msg -> settingsViewModel.setVaultFeedback(null, msg) }
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Fingerprint, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Desbloquear con biometría")
                    }
                } else {
                    OutlinedTextField(
                        value = apiKeyInput,
                        onValueChange = { apiKeyInput = it },
                        label = { Text(if (vaultState.hasKey) "Nueva API key de Gemini" else "Pega tu API key de Gemini") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("gemini_key_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                settingsViewModel.saveApiKey(apiKeyInput)
                                apiKeyInput = ""
                            },
                            enabled = apiKeyInput.trim().length >= 16,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("gemini_save_key_button")
                        ) { Text("Cifrar y guardar") }

                        if (vaultState.hasKey) {
                            OutlinedButton(
                                onClick = { settingsViewModel.clearApiKey() },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier.height(48.dp)
                            ) { Text("Eliminar") }
                        }
                    }
                }

                vaultState.feedbackMessage?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = LocalSemanticColors.current.available)
                }
                vaultState.errorMessage?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
                                                }
                                                "groups" -> {
            // Groups & subgroups management (collapsible parent cards with per-level ordering)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newGroupInput,
                        onValueChange = { newGroupInput = it },
                        placeholder = { Text("Nuevo grupo principal…") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (newGroupInput.isNotBlank()) {
                                onAddGroup(newGroupInput.trim(), null)
                                newGroupInput = ""
                            }
                        },
                        modifier = Modifier.height(52.dp)
                    ) { Icon(Icons.Rounded.Add, contentDescription = "Añadir grupo") }
                }
                val validIds = remember(groups) { groups.mapTo(mutableSetOf()) { it.id } }
                val rootGroups = remember(groups, validIds) {
                    groups.filter { it.parentId == null || it.parentId !in validIds }
                        .sortedWith(compareBy<CatalogGroup> { it.sortOrder }.thenBy { it.name.lowercase() })
                }
                val childrenByParent = remember(groups, validIds) {
                    groups.filter { it.parentId != null && it.parentId in validIds }
                        .groupBy { it.parentId!! }
                        .mapValues { (_, list) ->
                            list.sortedWith(compareBy<CatalogGroup> { it.sortOrder }.thenBy { it.name.lowercase() })
                        }
                }
                if (rootGroups.isEmpty()) {
                    Text(
                        "Aún no hay grupos. Crea un grupo principal o importa tu datos.zip.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                rootGroups.forEachIndexed { idx, parent ->
                    val children = childrenByParent[parent.id].orEmpty()
                    val isExpanded = expandedParentIds[parent.id] ?: false
                    val chevronRot by animateFloatAsState(
                        targetValue = if (isExpanded) 180f else 0f,
                        animationSpec = GelMotion.bouncy(),
                        label = "settings_group_chevron_${parent.id}"
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { expandedParentIds[parent.id] = !isExpanded }
                                    .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = if (isExpanded) "Contraer ${parent.name}" else "Expandir ${parent.name}",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .rotate(chevronRot)
                                )
                                Spacer(Modifier.width(6.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = parent.name,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (children.isEmpty()) "Sin subgrupos"
                                        else "${children.size} subgrupo${if (children.size == 1) "" else "s"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (idx > 0) {
                                    IconButton(onClick = { onMoveGroupUp(parent.id) }) {
                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Subir grupo", modifier = Modifier.size(18.dp))
                                    }
                                }
                                if (idx < rootGroups.lastIndex) {
                                    IconButton(onClick = { onMoveGroupDown(parent.id) }) {
                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Bajar grupo", modifier = Modifier.size(18.dp))
                                    }
                                }
                                IconButton(onClick = { onDeleteGroup(parent.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Eliminar grupo", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                }
                            }
                            AnimatedVisibility(visible = isExpanded) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, end = 10.dp, bottom = 10.dp, top = 2.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    children.forEachIndexed { cIdx, sub ->
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 10.dp, end = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.SubdirectoryArrowRight,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = sub.name,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (cIdx > 0) {
                                                    IconButton(onClick = { onMoveGroupUp(sub.id) }) {
                                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Subir subgrupo", modifier = Modifier.size(16.dp))
                                                    }
                                                }
                                                if (cIdx < children.lastIndex) {
                                                    IconButton(onClick = { onMoveGroupDown(sub.id) }) {
                                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Bajar subgrupo", modifier = Modifier.size(16.dp))
                                                    }
                                                }
                                                IconButton(onClick = { onDeleteGroup(sub.id) }) {
                                                    Icon(Icons.Rounded.Delete, contentDescription = "Eliminar subgrupo", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val subDraft = subgroupInputs[parent.id].orEmpty()
                                        OutlinedTextField(
                                            value = subDraft,
                                            onValueChange = { subgroupInputs[parent.id] = it },
                                            placeholder = { Text("Nuevo subgrupo en ${parent.name}…") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.weight(1f)
                                        )
                                        Button(
                                            onClick = {
                                                if (subDraft.isNotBlank()) {
                                                    onAddGroup(subDraft.trim(), parent.id)
                                                    subgroupInputs[parent.id] = ""
                                                }
                                            },
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = "Añadir subgrupo", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
                                                }
                                                "providers" -> {
            // Providers management
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = newProviderInput,
                    onValueChange = { newProviderInput = it },
                    placeholder = { Text("Nombre del proveedor…") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newProviderNote,
                        onValueChange = { newProviderNote = it },
                        placeholder = { Text("Nota o contacto (opcional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (newProviderInput.isNotBlank()) {
                                onAddProvider(newProviderInput, newProviderNote)
                                newProviderInput = ""; newProviderNote = ""
                            }
                        },
                        modifier = Modifier.height(52.dp)
                    ) { Icon(Icons.Rounded.Add, contentDescription = "Añadir proveedor") }
                }
                providers.forEach { p ->
                    Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(vertical = 8.dp)) {
                                Text(p.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                                if (p.contactNote.isNotBlank()) {
                                    Text(p.contactNote, style = TechMonoStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            IconButton(onClick = { onDeleteProvider(p.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Eliminar proveedor", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
                                                }
                                                "services" -> {
            // Gestión y Suscripciones (Google Sheets API v4 OAuth + payment placeholders)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                var linksOpen by remember { mutableStateOf(false) }
                OutlinedButton(onClick = { linksOpen = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Configurar vínculos de servicios")
                }
                if (linksOpen) {
                    val eligible = remember(catalogProducts, groups) {
                        com.example.domain.model.ServiceProductMatcher.eligibleProducts(catalogProducts, groups)
                    }
                    ServiceLinksManager(clientsViewModel, eligible) { linksOpen = false }
                }
                Text(
                    text = "Conecta tu cuenta de Google para acceder directamente a la pestaña Subscriptores. Al registrar pagos solo se modifica la columna D (la fórmula de la columna E queda intacta).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                        Text(
                            text = if (clientsState.isGoogleConnected) {
                                "Cuenta conectada"
                            } else {
                                "Cuenta de Google sin conectar"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (clientsState.isGoogleConnected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                        Text(
                            text = when {
                                clientsState.connectedEmail.isNotBlank() -> clientsState.connectedEmail
                                clientsState.isGoogleConnected -> "Sesión autorizada en este dispositivo"
                                else -> "El token de acceso vive solo en memoria; no se guarda ninguna contraseña."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                enabled = !clientsState.isAuthorizing,
                                onClick = {
                                    gestionError = null
                                    gestionFeedback = null
                                    clientsViewModel.startGoogleConnect(context)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_google_connect_button")
                            ) {
                                if (clientsState.isAuthorizing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Text(if (clientsState.isGoogleConnected) "Cambiar cuenta" else "Conectar Google")
                                }
                            }
                            if (clientsState.isGoogleConnected) {
                                OutlinedButton(
                                    enabled = !clientsState.isAuthorizing,
                                    onClick = {
                                        gestionError = null
                                        gestionFeedback = null
                                        clientsViewModel.disconnectGoogle(context)
                                    },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("settings_google_disconnect_button")
                                ) {
                                    Text("Desconectar")
                                }
                            }
                        }
                        if (clientsState.allEntries.isNotEmpty()) {
                            TextButton(
                                onClick = { clientsViewModel.clearOfflineCache() },
                                modifier = Modifier.testTag("settings_clear_gestion_cache_button")
                            ) {
                                Text("Limpiar copia local (${clientsState.allEntries.size} filas)")
                            }
                        }
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val liveExtra = SubscriptionPricing.parseFlexibleNumber(transferSurchargeInput)
                        ?: if (transferSurchargeInput.trim() == "0") 0.0 else prefs.clientTransferSurchargeCup
                    val liveBase = clientsState.baseRateCup
                    val liveClientRate = SubscriptionPricing.applicableRateCup(
                        kind = SubscriptionKind.CLIENT,
                        baseRateCup = liveBase,
                        clientSurchargeCup = liveExtra
                    )
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Cambio obtenido de la API",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (liveBase != null) {
                                        val proto = clientsState.rateLastProtocol.ifBlank { "guardada" }
                                        "Base: ${SubscriptionPricing.formatRate(liveBase)} CUP · Clientes: ${SubscriptionPricing.formatRate(liveClientRate)} CUP ($proto)"
                                    } else {
                                        "Sin tasa consultada todavía"
                                    },
                                    style = TechMonoStyle,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            TextButton(
                                enabled = !clientsState.isRefreshingRate,
                                onClick = {
                                    gestionError = null
                                    gestionFeedback = null
                                    clientsViewModel.refreshBaseRateAutomatically()
                                },
                                modifier = Modifier.testTag("settings_refresh_rate_button")
                            ) {
                                if (clientsState.isRefreshingRate) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                Spacer(Modifier.width(4.dp))
                                Text("Consultar")
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Alertas de vencimientos (4 y 2 días)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Revisión diaria por la mañana (aviso y factura)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = prefs.clientsNotificationsEnabled,
                                onCheckedChange = { enable ->
                                    if (!enable) {
                                        scope.launch {
                                            settingsViewModel.setClientsNotificationsEnabled(false)
                                            SubscriptionAlertScheduler.cancel(context)
                                            gestionFeedback = "Alertas de vencimiento desactivadas."
                                        }
                                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                    ) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        scope.launch {
                                            settingsViewModel.setClientsNotificationsEnabled(true)
                                            SubscriptionAlertScheduler.scheduleDailyMorningCheck(context)
                                            gestionFeedback = "Alertas de vencimiento activadas (4 y 2 días antes)."
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("settings_clients_notifications_switch")
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = clientsState.baseRateInput,
                    onValueChange = {
                        clientsViewModel.updateBaseRateInput(it)
                        gestionError = null
                        gestionFeedback = null
                    },
                    label = { Text("Tasa base USD/CUP (manual o API)") },
                    placeholder = { Text("Ej. 970") },
                    supportingText = {
                        val personalRate = SubscriptionPricing.applicableRateCup(
                            kind = SubscriptionKind.PERSONAL,
                            baseRateCup = clientsState.baseRateCup,
                            clientSurchargeCup = prefs.clientTransferSurchargeCup
                        )
                        val clientRate = SubscriptionPricing.applicableRateCup(
                            kind = SubscriptionKind.CLIENT,
                            baseRateCup = clientsState.baseRateCup,
                            clientSurchargeCup = prefs.clientTransferSurchargeCup
                        )
                        Text(
                            if (clientsState.baseRateCup != null) {
                                "Clientes: ${SubscriptionPricing.formatRate(clientRate)} CUP · Servicios: ${SubscriptionPricing.formatRate(personalRate)} CUP"
                            } else {
                                "Puedes escribirla aquí o consultarla desde la API."
                            }
                        )
                    },
                    suffix = { Text("CUP") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_base_rate_input")
                )
                OutlinedTextField(
                    value = gestionRateUrlInput,
                    onValueChange = {
                        gestionRateUrlInput = it
                        gestionError = null
                        gestionFeedback = null
                    },
                    label = { Text("URL API de tasa base (HTTP/3)") },
                    placeholder = { Text(DEFAULT_TASAS_API_URL) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_gestion_rate_url_input")
                )
                OutlinedTextField(
                    value = transferSurchargeInput,
                    onValueChange = {
                        transferSurchargeInput = it
                        gestionError = null
                        gestionFeedback = null
                    },
                    label = { Text("Extra por transferencia (CUP)") },
                    placeholder = { Text("Ej. 20") },
                    supportingText = { Text("Se suma sobre la tasa base para cobrar a clientes.") },
                    suffix = { Text("CUP") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_transfer_surcharge_input")
                )
                OutlinedTextField(
                    value = paymentCardInput,
                    onValueChange = {
                        paymentCardInput = it
                        gestionFeedback = null
                    },
                    label = { Text("Tarjeta para mensajes de pago") },
                    placeholder = { Text("Sin configurar") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_payment_card_input")
                )
                OutlinedTextField(
                    value = paymentPhoneInput,
                    onValueChange = {
                        paymentPhoneInput = it
                        gestionFeedback = null
                    },
                    label = { Text("Teléfono para confirmar pago") },
                    placeholder = { Text("Sin configurar") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_payment_phone_input")
                )
                Button(
                    onClick = {
                        val trimmedRate = gestionRateUrlInput.trim().ifBlank { DEFAULT_TASAS_API_URL }
                        if (!trimmedRate.startsWith("https://", ignoreCase = true)) {
                            gestionError = "La URL de tasa debe comenzar con https://"
                            gestionFeedback = null
                            return@Button
                        }
                        val extraRaw = transferSurchargeInput.trim()
                        val parsedExtra = when {
                            extraRaw.isEmpty() || extraRaw == "0" || extraRaw == "0.0" -> 0.0
                            else -> SubscriptionPricing.parseFlexibleNumber(extraRaw)
                        }
                        if (parsedExtra == null || parsedExtra < 0.0 || parsedExtra > 10_000.0) {
                            gestionError = "Ingresa un extra válido en CUP (0 a 10 000)."
                            gestionFeedback = null
                            return@Button
                        }
                        scope.launch {
                            settingsViewModel.setGestionConfig(
                                rateUrl = trimmedRate,
                                paymentCard = paymentCardInput,
                                paymentPhone = paymentPhoneInput,
                                clientSurchargeCup = parsedExtra
                            )
                            gestionRateUrlInput = trimmedRate
                            transferSurchargeInput = if (parsedExtra == 0.0) "0" else SubscriptionPricing.formatRate(parsedExtra)
                            gestionError = null
                            gestionFeedback = "Configuración de Gestión guardada localmente."
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_save_gestion_button")
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Guardar datos de Gestión")
                }
                gestionError?.let { err ->
                    Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                gestionFeedback?.let { msg ->
                    Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
            }
                                                }
                                                "diagnostics" -> {
            // Internal Diagnostics card (v1.13.3 parity)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Versión: ${com.example.BuildConfig.VERSION_NAME} (build ${com.example.BuildConfig.VERSION_CODE})\nFormato compatible: datos/ v1.13.3",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        enabled = !isDiagnosticsBusy,
                        onClick = { settingsViewModel.refreshDiagnostics() },
                        modifier = Modifier.testTag("settings_diagnostics_refresh_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Actualizar diagnóstico")
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            "Productos: ${diagnostics.productCount} · Índice FTS: ${diagnostics.ftsRowCount}",
                            style = TechMonoStyle
                        )
                        Text(
                            "Grupos: ${diagnostics.groupCount} · Proveedores: ${diagnostics.providerCount}",
                            style = TechMonoStyle
                        )
                        Text(
                            "Fotos en disco: ${diagnostics.mediaFileCount} (${formatBytesShort(diagnostics.mediaDiskBytes)}) · Huérfanas: ${diagnostics.orphanMediaCount}",
                            style = TechMonoStyle
                        )
                        Text(
                            "Caché temporal: ${formatBytesShort(diagnostics.cacheDiskBytes)}",
                            style = TechMonoStyle
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        enabled = !isDiagnosticsBusy,
                        onClick = { settingsViewModel.cleanupOrphans() },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settings_cleanup_orphans_button")
                    ) {
                        Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Huérfanas", maxLines = 1)
                    }
                    OutlinedButton(
                        enabled = !isDiagnosticsBusy,
                        onClick = { settingsViewModel.rebuildFts() },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settings_rebuild_fts_button")
                    ) {
                        Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reindexar", maxLines = 1)
                    }
                }
                OutlinedButton(
                    enabled = !isDiagnosticsBusy,
                    onClick = { settingsViewModel.clearTempCaches() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_clear_caches_button")
                ) {
                    Text("Vaciar cachés temporales")
                }
                diagnosticsMessage?.let { msg ->
                    Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
            }
                                                }
                                            }
                                        }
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
            TopAppBar(
                title = { Text("Ajustes", style = MaterialTheme.typography.headlineMedium) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                windowInsets = WindowInsets(0, 0, 0, 0)
            )
        }
    }
}

@Composable
private fun SettingSectionIcon(
    icon: ImageVector,
    selected: Boolean
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(12.dp).size(24.dp)
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        effectSwitch(checked, onCheckedChange)
    }
}

private fun formatBytesShort(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> String.format(java.util.Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> "${bytes / 1024L} KB"
    else -> "$bytes B"
}
