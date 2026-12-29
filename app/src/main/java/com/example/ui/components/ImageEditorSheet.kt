package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import kotlinx.coroutines.launch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.ImageEditOptions
import com.example.data.local.ImageEditPreview
import com.example.data.local.ImageMeta
import com.example.data.local.MediaStorageManager
import com.example.data.local.SquarePaddingMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Compact offline WebP image editor modal.
 * Renders previews to `cacheDir/image_edit/` and only commits on explicit Apply.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageEditorSheet(
    relativePath: String,
    mediaStorage: MediaStorageManager,
    onDismiss: () -> Unit,
    onApply: (File) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val closeSheet = rememberExpressiveSheetClose(sheetState)
    var rotationDegrees by remember(relativePath) { mutableIntStateOf(0) }
    var paddingMode by remember(relativePath) { mutableStateOf(SquarePaddingMode.NONE) }
    var webpQuality by remember(relativePath) { mutableIntStateOf(84) }
    var originalMeta by remember(relativePath) { mutableStateOf<ImageMeta?>(null) }
    var preview by remember(relativePath) { mutableStateOf<ImageEditPreview?>(null) }
    var isRendering by remember(relativePath) { mutableStateOf(false) }
    var renderError by remember(relativePath) { mutableStateOf<String?>(null) }
    var applied by remember(relativePath) { mutableStateOf(false) }

    val previousTempFiles = remember(relativePath) { mutableListOf<File>() }

    LaunchedEffect(relativePath) {
        originalMeta = mediaStorage.getImageMeta(relativePath)
    }

    LaunchedEffect(relativePath, rotationDegrees, paddingMode, webpQuality) {
        isRendering = true
        renderError = null
        delay(120)
        try {
            val rendered = mediaStorage.renderEditedPreview(
                relativePath = relativePath,
                options = ImageEditOptions(
                    rotationDegrees = rotationDegrees,
                    squarePadding = paddingMode,
                    webpQuality = webpQuality
                )
            )
            if (rendered != null) {
                preview?.tempFile?.let { old -> previousTempFiles.add(old) }
                preview = rendered
                // Clean older discarded previews promptly
                val iterator = previousTempFiles.iterator()
                while (iterator.hasNext()) {
                    val f = iterator.next()
                    if (f != rendered.tempFile) f.delete()
                    iterator.remove()
                }
            } else {
                renderError = "No se pudo generar la vista previa WebP."
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            renderError = "Error al procesar la imagen."
        } finally {
            isRendering = false
        }
    }

    DisposableEffect(relativePath) {
        onDispose {
            if (!applied) {
                preview?.tempFile?.delete()
            }
            previousTempFiles.forEach { it.delete() }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Editor WebP",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold
                )
                IconButton(
                    onClick = { closeSheet(onDismiss) },
                    modifier = Modifier.testTag("image_editor_close_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cerrar editor")
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp)
                    .aspectRatio(1.15f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center
            ) {
                val modelFile = preview?.tempFile ?: mediaStorage.resolveSafeMediaFile(relativePath)
                if (modelFile != null) {
                    AsyncImage(
                        model = modelFile,
                        contentDescription = "Vista previa de imagen editada",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (isRendering) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Text("Procesando…", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            // Dimensions & size comparison
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val orig = originalMeta
                    val next = preview?.meta
                    Text(
                        text = if (orig != null) "Original: ${orig.width}×${orig.height} · ${formatBytes(orig.sizeBytes)}"
                        else "Original: —",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (next != null) "WebP: ${next.width}×${next.height} · ${formatBytes(next.sizeBytes)}"
                        else "WebP: —",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            renderError?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            // Rotation + Square padding chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { rotationDegrees = (rotationDegrees + 90) % 360 },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("image_editor_rotate_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.RotateRight,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Girar 90° ($rotationDegrees°)")
                }

                SquarePaddingMode.entries.forEach { mode ->
                    FilterChip(
                        selected = paddingMode == mode,
                        onClick = { paddingMode = mode },
                        label = { Text(mode.label) },
                        leadingIcon = if (paddingMode == mode) {
                            { Icon(Icons.Rounded.CropSquare, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("image_editor_pad_${mode.name.lowercase(Locale.ROOT)}")
                    )
                }
            }

            // WebP quality slider
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Calidad WebP", style = MaterialTheme.typography.labelLarge)
                    Text(
                        "$webpQuality%",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Slider(
                    value = webpQuality.toFloat(),
                    onValueChange = { webpQuality = it.roundToInt().coerceIn(70, 92) },
                    valueRange = 70f..92f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("image_editor_quality_slider")
                )
            }

            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { closeSheet(onDismiss) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("image_editor_cancel_button")
                ) {
                    Text("Cancelar")
                }
                Button(
                    enabled = !isRendering && preview?.tempFile?.exists() == true,
                    onClick = {
                        val temp = preview?.tempFile ?: return@Button
                        closeSheet {
                            applied = true
                            onApply(temp)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("image_editor_apply_button")
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Aplicar")
                }
            }
        }
    }
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1024 * 1024 -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
    bytes >= 1024 -> "${(bytes / 1024.0).roundToInt()} KB"
    else -> "$bytes B"
}
