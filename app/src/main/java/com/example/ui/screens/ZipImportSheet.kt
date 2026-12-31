package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Merge
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.example.ui.components.rememberExpressiveSheetClose
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import kotlinx.coroutines.launch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.ZipImportMode
import com.example.ui.components.ExpressiveWavyProgress
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.theme.TechMonoStyle
import com.example.ui.viewmodel.ZipModalState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZipImportSheet(
    state: ZipModalState,
    onConfirmImport: (Uri, ZipImportMode) -> Unit,
    onDismiss: () -> Unit
) {
    if (state is ZipModalState.Hidden) return

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val closeSheet = rememberExpressiveSheetClose(sheetState)
    var selectedMode by remember { mutableStateOf(ZipImportMode.MERGE) }
    var confirmReplaceStep by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = {
            if (state !is ZipModalState.Working) onDismiss()
        },
        sheetState = sheetState,
        scrimColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.38f),
        dragHandle = {
            androidx.compose.material3.BottomSheetDefaults.DragHandle(
                width = 54.dp,
                height = 6.dp,
                color = MaterialTheme.colorScheme.primary
            )
        },
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 42.dp, topEnd = 42.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (state) {
                is ZipModalState.Inspecting -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.padding(vertical = 24.dp)
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                        Column {
                            Text(
                                text = "Inspeccionando archivo ZIP…",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "Detectando manifest.json, productos .md e imágenes en segundo plano.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                is ZipModalState.Ready -> {
                    val summary = state.summary
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderZip,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Resumen de importación",
                                style = MaterialTheme.typography.headlineMedium
                            )
                            Text(
                                text = summary.sourceName,
                                style = TechMonoStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SummaryStatChip("Productos", summary.productCount.toString(), Icons.Rounded.Inventory2, Modifier.weight(1f))
                        SummaryStatChip("Imágenes", summary.imageCount.toString(), Icons.Rounded.Image, Modifier.weight(1f))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SummaryStatChip("Grupos", summary.groupCount.toString(), Icons.Rounded.Groups, Modifier.weight(1f))
                        SummaryStatChip("Proveedores", summary.providerCount.toString(), Icons.Rounded.Storefront, Modifier.weight(1f))
                    }

                    Text(
                        text = if (summary.hasManifest) {
                            "Se detectó datos/config/manifest.json compatible."
                        } else {
                            "Sin manifest.json: se leerán directamente las fichas .md e imágenes."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (summary.warnings.isNotEmpty()) {
                        Surface(
                            color = LocalSemanticColors.current.onOrderContainer,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = LocalSemanticColors.current.onOrder, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "${summary.warnings.size} advertencia(s) detectada(s)",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = LocalSemanticColors.current.onOrder
                                    )
                                }
                                summary.warnings.take(4).forEach { w ->
                                    Text("• $w", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }

                    Text("Modo de importación", style = MaterialTheme.typography.titleMedium)

                    ModeOptionCard(
                        selected = selectedMode == ZipImportMode.MERGE,
                        title = "Fusionar / Actualizar",
                        subtitle = "Mantiene datos locales y agrega o actualiza por ID.",
                        icon = Icons.Rounded.Merge,
                        onClick = {
                            selectedMode = ZipImportMode.MERGE
                            confirmReplaceStep = false
                        }
                    )
                    ModeOptionCard(
                        selected = selectedMode == ZipImportMode.REPLACE,
                        title = "Reemplazar colección",
                        subtitle = "Limpia el catálogo actual y carga únicamente este ZIP.",
                        icon = Icons.Rounded.SwapHoriz,
                        onClick = {
                            selectedMode = ZipImportMode.REPLACE
                            confirmReplaceStep = false
                        }
                    )

                    if (confirmReplaceStep) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Confirmación requerida: esta acción borrará los productos locales actuales antes de importar el ZIP.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { closeSheet(onDismiss) },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Cancelar") }

                        Button(
                            onClick = {
                                if (selectedMode == ZipImportMode.REPLACE && !confirmReplaceStep) {
                                    confirmReplaceStep = true
                                } else {
                                    onConfirmImport(state.uri, selectedMode)
                                }
                            },
                            colors = if (confirmReplaceStep) {
                                ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            } else ButtonDefaults.buttonColors(),
                            modifier = Modifier
                                .weight(1.3f)
                                .height(48.dp)
                                .testTag("zip_confirm_import_button")
                        ) {
                            Text(if (confirmReplaceStep) "Sí, reemplazar" else "Importar ahora")
                        }
                    }
                }

                is ZipModalState.Working -> {
                    val heading = when {
                        state.isFolder && state.isExport -> "Guardando en carpeta…"
                        state.isFolder -> "Sincronizando carpeta…"
                        state.isExport -> "Exportando respaldo…"
                        else -> "Importando colección…"
                    }
                    Text(
                        text = heading,
                        style = MaterialTheme.typography.headlineSmall
                    )
                    ExpressiveWavyProgress(progress = state.progress)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = state.statusMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${(state.progress * 100).toInt()}%",
                            style = TechMonoStyle,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                is ZipModalState.Completed -> {
                    val r = state.report
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = LocalSemanticColors.current.available, modifier = Modifier.size(30.dp))
                        Text(
                            text = if (state.isFolder) "Carpeta sincronizada" else "Importación completada",
                            style = MaterialTheme.typography.headlineSmall
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Nuevos productos: ${r.importedProducts}", style = MaterialTheme.typography.bodyMedium)
                            Text("Productos actualizados: ${r.updatedProducts}", style = MaterialTheme.typography.bodyMedium)
                            Text("Imágenes procesadas: ${r.importedImages}", style = MaterialTheme.typography.bodyMedium)
                            Text("Grupos / Proveedores: ${r.importedGroups} / ${r.importedProviders}", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    if (r.warnings.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Advertencias (${r.warnings.size}):",
                                style = MaterialTheme.typography.labelLarge,
                                color = LocalSemanticColors.current.onOrder
                            )
                            r.warnings.take(4).forEach { w ->
                                Text(
                                    text = "• $w",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Button(
                        onClick = { closeSheet(onDismiss) },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Listo") }
                }

                is ZipModalState.ExportCompleted -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = LocalSemanticColors.current.available, modifier = Modifier.size(30.dp))
                        Text(
                            text = if (state.isFolder) "Carpeta actualizada" else "Respaldo exportado",
                            style = MaterialTheme.typography.headlineSmall
                        )
                    }
                    Text(
                        text = if (state.isFolder) {
                            "Se guardaron ${state.count} producto(s) en la carpeta vinculada con formato compatible datos/ (config JSON, fichas .md e imágenes)."
                        } else {
                            "Se guardaron ${state.count} producto(s) con estructura compatible datos/ (config JSON, fichas .md e imágenes)."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { closeSheet(onDismiss) },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Listo") }
                }

                is ZipModalState.Error -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(30.dp))
                        Text("No se pudo completar", style = MaterialTheme.typography.headlineSmall)
                    }
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = { closeSheet(onDismiss) },
                        modifier = Modifier.align(Alignment.End)
                    ) { Text("Cerrar") }
                }

                ZipModalState.Hidden -> Unit
            }
        }
    }
}

@Composable
private fun SummaryStatChip(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Column {
                Text(value, style = com.example.ui.theme.PriceMonoLarge, color = MaterialTheme.colorScheme.onSurface)
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ModeOptionCard(
    selected: Boolean,
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
