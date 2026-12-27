package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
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
import com.example.ui.components.SegmentedSlider
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.theme.TechMonoStyle
import com.example.ui.theme.ThemeMode
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import com.example.ui.theme.glassTopHighlight
import com.example.ui.theme.liquidGlass
import com.example.ui.viewmodel.ExportAndSettingsViewModel
import com.example.ui.viewmodel.VaultUiState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.launch

@Composable
fun SettingsAndGeminiScreen(
    prefs: AppPreferences,
    vaultState: VaultUiState,
    groups: List<CatalogGroup>,
    providers: List<CatalogProvider>,
    settingsViewModel: ExportAndSettingsViewModel,
    geminiVault: GeminiVault,
    onOpenDrawer: () -> Unit,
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
    onDeleteProvider: (String) -> Unit
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val scope = rememberCoroutineScope()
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

    LaunchedEffect(Unit) {
        settingsViewModel.refreshDiagnostics()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(headerHazeState)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = measuredHeaderPad + 8.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Appearance
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(shape = RoundedCornerShape(22.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Apariencia y accesibilidad", style = MaterialTheme.typography.titleLarge)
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
                SettingSwitchRow(
                    title = "Color dinámico (Material You)",
                    subtitle = "Usa la paleta del fondo de pantalla en Android 12+.",
                    checked = prefs.dynamicColor,
                    onCheckedChange = { scope.launch { settingsViewModel.setDynamicColor(it) } }
                )
                SettingSwitchRow(
                    title = "Reducir transparencia (LiquidGlass)",
                    subtitle = "Activa superficies sólidas de alto contraste.",
                    checked = prefs.reduceTransparency,
                    onCheckedChange = { scope.launch { settingsViewModel.setReduceTransparency(it) } }
                )
            }

            // Linked phone folder (SAF OpenDocumentTree)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(shape = RoundedCornerShape(22.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val hasFolder = !prefs.workspaceFolderUri.isNullOrBlank()
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Carpeta de trabajo", style = MaterialTheme.typography.titleLarge)
                }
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
                            Text("Guardar")
                        }
                    }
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

            // Data & ZIP backup
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(shape = RoundedCornerShape(22.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.FolderZip, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Datos y respaldo ZIP", style = MaterialTheme.typography.titleLarge)
                }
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

            // Gemini BYOK & Biometric Vault
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(shape = RoundedCornerShape(22.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Gemini IA y bóveda biométrica", style = MaterialTheme.typography.titleLarge)
                }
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

            // Groups & subgroups management (collapsible parent cards with per-level ordering)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(shape = RoundedCornerShape(22.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Grupos y orden", style = MaterialTheme.typography.titleLarge)
                }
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

            // Providers management
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(shape = RoundedCornerShape(22.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Proveedores", style = MaterialTheme.typography.titleLarge)
                }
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

            // Internal Diagnostics card (v1.13.3 parity)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(shape = RoundedCornerShape(22.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Memory, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Diagnóstico local", style = MaterialTheme.typography.titleLarge)
                    }
                    IconButton(
                        enabled = !isDiagnosticsBusy,
                        onClick = { settingsViewModel.refreshDiagnostics() },
                        modifier = Modifier.testTag("settings_diagnostics_refresh_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Actualizar diagnóstico")
                    }
                }
                Text(
                    "Formato compatible: datos/ v1.13.3",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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

        FloatingTopBlurHeader(
            hazeState = headerHazeState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .onSizeChanged { headerHeightPx = it.height }
        ) {
            TopAppBar(
                title = { Text("Ajustes", style = MaterialTheme.typography.headlineMedium) },
                navigationIcon = {
                    IconButton(onClick = onOpenDrawer) {
                        Icon(Icons.Rounded.Menu, contentDescription = "Abrir menú")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                windowInsets = WindowInsets(0, 0, 0, 0)
            )
        }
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
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private fun formatBytesShort(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> String.format(java.util.Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> "${bytes / 1024L} KB"
    else -> "$bytes B"
}
