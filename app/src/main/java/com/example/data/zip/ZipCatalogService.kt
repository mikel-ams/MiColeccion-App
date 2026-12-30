package com.example.data.zip

import android.content.Context
import android.net.Uri
import com.example.data.local.MediaStorageManager
import com.example.data.repository.CatalogRepository
import com.example.domain.logic.MarkdownManifestParser
import com.example.domain.model.ProductImage
import com.example.domain.model.ZipImportMode
import com.example.domain.model.ZipImportReport
import com.example.domain.model.ZipInspectionSummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Safely inspects, imports, and exports Mi Colección v1.13.3 `datos/` ZIP archives.
 * - Reads separate config files: `grupos.json`, `proveedores.json`, `colores.json`, `manifest.json`.
 * - Scans ALL `.md` files in `productos/` (never skips items missing from `manifest.json`, and ignores `papelera/`).
 * - Streams images directly to disk to prevent OOM on large collections (300+ photos).
 * - Guards against ZipSlip (path traversal) and decompression bombs.
 */
class ZipCatalogService(
    private val context: Context,
    private val repository: CatalogRepository,
    private val mediaStorage: MediaStorageManager,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    suspend fun inspectZip(uri: Uri, sourceName: String): ZipInspectionSummary =
        withContext(ioDispatcher) {
            val stream = context.contentResolver.openInputStream(uri)
                ?: throw IllegalStateException("No se pudo abrir el archivo ZIP seleccionado.")
            stream.use { inspectStream(it, sourceName) }
        }

    fun inspectStream(inputStream: InputStream, sourceName: String): ZipInspectionSummary {
        var manifestJson: String? = null
        var gruposJson: String? = null
        var proveedoresJson: String? = null
        var coloresJson: String? = null
        var etiquetasJson: String? = null
        var ordenProductosJson: String? = null
        var ajustesJson: String? = null
        val markdownFiles = linkedMapOf<String, String>()
        val imageEntries = mutableSetOf<String>()
        val warnings = mutableListOf<String>()
        var totalEntries = 0
        var totalBytesRead = 0L

        ZipInputStream(inputStream.buffered()).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                totalEntries++
                if (totalEntries > MAX_ENTRIES) {
                    warnings.add("El archivo supera el límite de $MAX_ENTRIES entradas; se detuvo la lectura.")
                    break
                }
                val safeName = sanitizeEntryName(entry.name)
                if (safeName == null) {
                    warnings.add("Se omitió una entrada con ruta insegura: ${entry.name}")
                    zis.closeEntry()
                    entry = zis.nextEntry
                    continue
                }
                if (!entry.isDirectory && !MarkdownManifestParser.isTrashPath(safeName)) {
                    val lower = safeName.lowercase(Locale.ROOT)
                    when {
                        lower.endsWith("config/manifest.json") || lower == "manifest.json" -> {
                            readEntryBounded(zis, MAX_TEXT_ENTRY_BYTES, totalBytesRead)?.let {
                                totalBytesRead += it.size
                                manifestJson = it.toString(Charsets.UTF_8)
                            }
                        }
                        lower.endsWith("config/grupos.json") || lower == "grupos.json" -> {
                            readEntryBounded(zis, MAX_TEXT_ENTRY_BYTES, totalBytesRead)?.let {
                                totalBytesRead += it.size
                                gruposJson = it.toString(Charsets.UTF_8)
                            }
                        }
                        lower.endsWith("config/proveedores.json") || lower == "proveedores.json" -> {
                            readEntryBounded(zis, MAX_TEXT_ENTRY_BYTES, totalBytesRead)?.let {
                                totalBytesRead += it.size
                                proveedoresJson = it.toString(Charsets.UTF_8)
                            }
                        }
                        lower.endsWith("config/colores.json") || lower == "colores.json" -> {
                            readEntryBounded(zis, MAX_TEXT_ENTRY_BYTES, totalBytesRead)?.let {
                                totalBytesRead += it.size
                                coloresJson = it.toString(Charsets.UTF_8)
                            }
                        }
                        lower.endsWith("config/etiquetas.json") || lower == "etiquetas.json" -> {
                            readEntryBounded(zis, MAX_TEXT_ENTRY_BYTES, totalBytesRead)?.let {
                                totalBytesRead += it.size
                                etiquetasJson = it.toString(Charsets.UTF_8)
                            }
                        }
                        lower.endsWith("config/orden-productos.json") || lower == "orden-productos.json" -> {
                            readEntryBounded(zis, MAX_TEXT_ENTRY_BYTES, totalBytesRead)?.let {
                                totalBytesRead += it.size
                                ordenProductosJson = it.toString(Charsets.UTF_8)
                            }
                        }
                        lower.endsWith("config/ajustes.json") || lower == "ajustes.json" -> {
                            readEntryBounded(zis, MAX_TEXT_ENTRY_BYTES, totalBytesRead)?.let {
                                totalBytesRead += it.size
                                ajustesJson = it.toString(Charsets.UTF_8)
                            }
                        }
                        lower.endsWith(".md") -> {
                            readEntryBounded(zis, MAX_TEXT_ENTRY_BYTES, totalBytesRead)?.let {
                                totalBytesRead += it.size
                                markdownFiles[safeName] = it.toString(Charsets.UTF_8)
                            }
                        }
                        isSupportedImage(lower) -> {
                            imageEntries.add(safeName)
                        }
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val parsed = MarkdownManifestParser.parseBundle(
            manifestJson = manifestJson,
            markdownFiles = markdownFiles,
            knownImagePaths = imageEntries,
            gruposJson = gruposJson,
            proveedoresJson = proveedoresJson,
            coloresJson = coloresJson,
            etiquetasJson = etiquetasJson,
            ordenProductosJson = ordenProductosJson,
            ajustesJson = ajustesJson
        )
        warnings.addAll(parsed.warnings)

        return ZipInspectionSummary(
            sourceName = sourceName,
            hasManifest = manifestJson != null || gruposJson != null || proveedoresJson != null,
            productCount = parsed.products.size,
            imageCount = imageEntries.size,
            groupCount = parsed.groups.size,
            providerCount = parsed.providers.size,
            warnings = warnings.distinct(),
            totalEntries = totalEntries
        )
    }

    suspend fun importZip(
        uri: Uri,
        mode: ZipImportMode,
        onProgress: (Float, String) -> Unit
    ): ZipImportReport = withContext(ioDispatcher) {
        onProgress(0.05f, "Abriendo y leyendo archivo ZIP…")
        var manifestJson: String? = null
        var gruposJson: String? = null
        var proveedoresJson: String? = null
        var coloresJson: String? = null
        var etiquetasJson: String? = null
        var ordenProductosJson: String? = null
        var ajustesJson: String? = null
        val markdownFiles = linkedMapOf<String, String>()
        val savedImageByBase = mutableMapOf<String, String>()
        val newlyCreatedFiles = mutableListOf<String>()
        val preExistingNames = mediaStorage.mediaDir.list()?.mapTo(mutableSetOf()) { it.lowercase(Locale.ROOT) }.orEmpty()
        val warnings = mutableListOf<String>()
        var importedImages = 0
        var totalEntries = 0
        var totalBytesRead = 0L
        var dbCommitted = false

        val stream = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("No se pudo abrir el archivo ZIP seleccionado.")

        try {
            stream.use { raw ->
                ZipInputStream(raw.buffered()).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        currentCoroutineContext().ensureActive()
                        totalEntries++
                        if (totalEntries > MAX_ENTRIES) {
                            warnings.add("Límite de entradas alcanzado ($MAX_ENTRIES).")
                            break
                        }
                        val safeName = sanitizeEntryName(entry.name)
                        if (safeName == null) {
                            warnings.add("Entrada insegura omitida: ${entry.name}")
                            zis.closeEntry()
                            entry = zis.nextEntry
                            continue
                        }
                        if (!entry.isDirectory && !MarkdownManifestParser.isTrashPath(safeName)) {
                            val lower = safeName.lowercase(Locale.ROOT)
                            when {
                                lower.endsWith("config/manifest.json") || lower == "manifest.json" -> {
                                    readEntryBounded(zis, MAX_TEXT_ENTRY_BYTES, totalBytesRead)?.let {
                                        totalBytesRead += it.size
                                        manifestJson = it.toString(Charsets.UTF_8)
                                    }
                                }
                                lower.endsWith("config/grupos.json") || lower == "grupos.json" -> {
                                    readEntryBounded(zis, MAX_TEXT_ENTRY_BYTES, totalBytesRead)?.let {
                                        totalBytesRead += it.size
                                        gruposJson = it.toString(Charsets.UTF_8)
                                    }
                                }
                                lower.endsWith("config/proveedores.json") || lower == "proveedores.json" -> {
                                    readEntryBounded(zis, MAX_TEXT_ENTRY_BYTES, totalBytesRead)?.let {
                                        totalBytesRead += it.size
                                        proveedoresJson = it.toString(Charsets.UTF_8)
                                    }
                                }
                                lower.endsWith("config/colores.json") || lower == "colores.json" -> {
                                    readEntryBounded(zis, MAX_TEXT_ENTRY_BYTES, totalBytesRead)?.let {
                                        totalBytesRead += it.size
                                        coloresJson = it.toString(Charsets.UTF_8)
                                    }
                                }
                                lower.endsWith("config/etiquetas.json") || lower == "etiquetas.json" -> {
                                    readEntryBounded(zis, MAX_TEXT_ENTRY_BYTES, totalBytesRead)?.let {
                                        totalBytesRead += it.size
                                        etiquetasJson = it.toString(Charsets.UTF_8)
                                    }
                                }
                                lower.endsWith("config/orden-productos.json") || lower == "orden-productos.json" -> {
                                    readEntryBounded(zis, MAX_TEXT_ENTRY_BYTES, totalBytesRead)?.let {
                                        totalBytesRead += it.size
                                        ordenProductosJson = it.toString(Charsets.UTF_8)
                                    }
                                }
                                lower.endsWith("config/ajustes.json") || lower == "ajustes.json" -> {
                                    readEntryBounded(zis, MAX_TEXT_ENTRY_BYTES, totalBytesRead)?.let {
                                        totalBytesRead += it.size
                                        ajustesJson = it.toString(Charsets.UTF_8)
                                    }
                                }
                                lower.endsWith(".md") -> {
                                    readEntryBounded(zis, MAX_TEXT_ENTRY_BYTES, totalBytesRead)?.let {
                                        totalBytesRead += it.size
                                        markdownFiles[safeName] = it.toString(Charsets.UTF_8)
                                    }
                                }
                                isSupportedImage(lower) -> {
                                    val baseName = safeName.substringAfterLast('/')
                                    val savedName = mediaStorage.saveStreamToCatalogMedia(zis, baseName)
                                    if (savedName != null) {
                                        if (savedName.lowercase(Locale.ROOT) !in preExistingNames) {
                                            newlyCreatedFiles.add(savedName)
                                        }
                                        savedImageByBase[baseName.lowercase(Locale.ROOT)] = savedName
                                        savedImageByBase[savedName.lowercase(Locale.ROOT)] = savedName
                                        importedImages++
                                        if (importedImages % 15 == 0) {
                                            val p = (0.10f + (importedImages.toFloat() / 350f) * 0.60f).coerceAtMost(0.72f)
                                            onProgress(p, "Copiando imágenes ($importedImages)…")
                                        }
                                    } else {
                                        warnings.add("No se pudo guardar la imagen: $baseName")
                                    }
                                }
                            }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
            }

            currentCoroutineContext().ensureActive()
            onProgress(0.76f, "Interpretando ${markdownFiles.size} fichas de producto…")
            val bundle = MarkdownManifestParser.parseBundle(
                manifestJson = manifestJson,
                markdownFiles = markdownFiles,
                knownImagePaths = savedImageByBase.values.toSet(),
                gruposJson = gruposJson,
                proveedoresJson = proveedoresJson,
                coloresJson = coloresJson,
                etiquetasJson = etiquetasJson,
                ordenProductosJson = ordenProductosJson,
                ajustesJson = ajustesJson
            )
            warnings.addAll(bundle.warnings)
            require(bundle.products.size >= markdownFiles.size && bundle.warnings.none { it.startsWith("No se pudo interpretar") }) {
                "El ZIP contiene fichas ilegibles o duplicadas. No se modificó el catálogo."
            }

            val remappedProducts = bundle.products.map { prod ->
                val mappedImages = prod.images.mapIndexed { idx, img ->
                    val baseKey = img.relativePath.substringAfterLast('/').lowercase(Locale.ROOT)
                    val resolved = savedImageByBase[baseKey] ?: img.relativePath.substringAfterLast('/')
                    val localFile = mediaStorage.resolveSafeMediaFile(resolved)
                    if (localFile == null || !localFile.exists()) warnings.add("Imagen ausente: $resolved")
                    run {
                        ProductImage(
                            id = img.id.ifBlank { "${prod.id}_img_$idx" },
                            productId = prod.id,
                            relativePath = resolved,
                            linkedOptionId = img.linkedOptionId,
                            sortOrder = idx
                        )
                    }
                }
                prod.copy(images = mappedImages)
            }

            currentCoroutineContext().ensureActive()
            onProgress(0.90f, "Guardando ${remappedProducts.size} productos en Room…")
            val (added, updated) = repository.importBundleTransactionally(
                products = remappedProducts,
                groups = bundle.groups,
                providers = bundle.providers,
                mode = mode
            )
            dbCommitted = true
            com.example.data.local.SourceCatalogConfig(context).save(
                "colores.json" to coloresJson, "etiquetas.json" to etiquetasJson,
                "orden-productos.json" to ordenProductosJson, "ajustes.json" to ajustesJson
            )

            onProgress(1f, "Importación completada.")
            ZipImportReport(
                importedProducts = added,
                updatedProducts = updated,
                importedImages = importedImages,
                importedGroups = bundle.groups.size,
                importedProviders = bundle.providers.size,
                warnings = warnings.distinct(),
                mode = mode
            )
        } catch (e: CancellationException) {
            if (!dbCommitted) cleanupFiles(newlyCreatedFiles)
            throw e
        } catch (e: Exception) {
            if (!dbCommitted) cleanupFiles(newlyCreatedFiles)
            throw e
        }
    }

    private fun cleanupFiles(fileNames: List<String>) {
        fileNames.distinct().forEach { name ->
            runCatching { mediaStorage.resolveSafeMediaFile(name)?.delete() }
        }
    }

    suspend fun exportBackupZip(outputUri: Uri, onProgress: (Float, String) -> Unit): Int =
        withContext(ioDispatcher) {
            onProgress(0.1f, "Recopilando catálogo local…")
            val products = repository.getAllProductsSnapshot()
            val groups = repository.getAllGroupsSnapshot()
            val providers = repository.getAllProvidersSnapshot()

            val sourceConfig = com.example.data.local.SourceCatalogConfig(context)
            val outStream = context.contentResolver.openOutputStream(outputUri)
                ?: throw IllegalStateException("No se pudo crear el archivo de respaldo.")

            outStream.use { raw ->
                ZipOutputStream(raw.buffered()).use { zos ->
                    onProgress(0.20f, "Escribiendo archivos de configuración…")
                    writeZipText(zos, "datos/config/manifest.json", MarkdownManifestParser.toManifestJson(products, groups, providers))
                    writeZipText(zos, "datos/config/grupos.json", MarkdownManifestParser.toGroupsJson(groups))
                    writeZipText(zos, "datos/config/proveedores.json", MarkdownManifestParser.toProvidersJson(providers))
                    writeZipText(zos, "datos/config/colores.json", sourceConfig.merge("colores.json", MarkdownManifestParser.toColorsJson(products)))
                    writeZipText(zos, "datos/config/etiquetas.json", sourceConfig.merge("etiquetas.json", MarkdownManifestParser.toTagsJson(products)))
                    writeZipText(zos, "datos/config/orden-productos.json", sourceConfig.merge("orden-productos.json", MarkdownManifestParser.toProductOrderJson(products)))
                    writeZipText(zos, "datos/config/ajustes.json", sourceConfig.merge("ajustes.json", MarkdownManifestParser.toSettingsJson()))

                    products.forEachIndexed { idx, prod ->
                        currentCoroutineContext().ensureActive()
                        val mdName = "datos/productos/${MarkdownManifestParser.productFileName(prod)}"
                        writeZipText(zos, mdName, MarkdownManifestParser.toMarkdown(prod))
                        if (products.isNotEmpty() && (idx % 10 == 0 || idx == products.lastIndex)) {
                            onProgress(0.22f + 0.38f * ((idx + 1f) / products.size), "Exportando ${prod.name}…")
                        }
                    }

                    val allImages = products.flatMap { it.images }.map { it.relativePath }.distinct()
                    allImages.forEachIndexed { idx, relPath ->
                        currentCoroutineContext().ensureActive()
                        val file = mediaStorage.resolveSafeMediaFile(relPath)
                        if (file != null && file.exists()) {
                            zos.putNextEntry(ZipEntry("datos/imagenes/${file.name}"))
                            file.inputStream().use { input -> input.copyTo(zos) }
                            zos.closeEntry()
                        }
                        if (allImages.isNotEmpty() && (idx % 15 == 0 || idx == allImages.lastIndex)) {
                            onProgress(0.60f + 0.36f * ((idx + 1f) / allImages.size), "Empaquetando foto ${idx + 1}/${allImages.size}…")
                        }
                    }
                }
            }
            onProgress(1f, "Respaldo completado.")
            products.size
        }

    private fun writeZipText(zos: ZipOutputStream, path: String, content: String) {
        zos.putNextEntry(ZipEntry(path))
        zos.write(content.toByteArray(Charsets.UTF_8))
        zos.closeEntry()
    }

    companion object {
        private const val MAX_ENTRIES = 2500
        private const val MAX_TEXT_ENTRY_BYTES = 10 * 1024 * 1024
        private const val MAX_TOTAL_BYTES = 350L * 1024L * 1024L

        fun sanitizeEntryName(raw: String): String? {
            if (raw.contains('\u0000')) return null
            val normalized = raw.replace('\\', '/')
            if (normalized.isBlank() || normalized.startsWith("/")) return null
            if (normalized.startsWith("__MACOSX/", ignoreCase = true)) return null
            val segments = normalized.split('/')
            if (segments.any { it == ".." }) return null
            if (Regex("^[a-zA-Z]:").containsMatchIn(normalized)) return null
            return normalized
        }

        fun isSupportedImage(lowerName: String): Boolean =
            lowerName.endsWith(".webp") || lowerName.endsWith(".png") ||
                lowerName.endsWith(".jpg") || lowerName.endsWith(".jpeg")

        private fun readEntryBounded(
            zis: ZipInputStream,
            maxEntryBytes: Int,
            alreadyReadBytes: Long
        ): ByteArray? {
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            var count = 0
            while (true) {
                val read = zis.read(buffer)
                if (read == -1) break
                count += read
                if (count > maxEntryBytes || alreadyReadBytes + count > MAX_TOTAL_BYTES) {
                    return null
                }
                out.write(buffer, 0, read)
            }
            return out.toByteArray()
        }
    }
}
