package com.example.data.local

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import com.example.data.repository.CatalogRepository
import com.example.data.zip.ZipCatalogService
import com.example.domain.logic.MarkdownManifestParser
import com.example.domain.model.ProductImage
import com.example.domain.model.ZipImportMode
import com.example.domain.model.ZipImportReport
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.util.Locale

private data class DocEntry(
    val documentId: String,
    val displayName: String,
    val mimeType: String
) {
    val isDirectory: Boolean get() = mimeType == DocumentsContract.Document.MIME_TYPE_DIR
}

/**
 * SAF (`OpenDocumentTree`) workspace service using native `DocumentsContract` (zero extra libs, zero broad storage permissions).
 * Allows users to pick any folder on their phone (either the `datos/` folder itself or a parent folder containing `datos/`),
 * sync products/config/images directly from it, or write updates back in the exact web v1.13.3 format.
 */
class FolderWorkspaceService(
    private val context: Context,
    private val repository: CatalogRepository,
    private val mediaStorage: MediaStorageManager,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    fun persistTreePermission(treeUri: Uri) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching {
            context.contentResolver.takePersistableUriPermission(treeUri, flags)
        }.onFailure {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }
    }

    fun getFolderDisplayName(treeUri: Uri): String {
        val docId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull().orEmpty()
        return docId.substringAfterLast(':').substringAfterLast('/').ifBlank { "Carpeta seleccionada" }
    }

    suspend fun syncFromFolder(
        treeUri: Uri,
        mode: ZipImportMode,
        onProgress: (Float, String) -> Unit
    ): ZipImportReport = withContext(ioDispatcher) {
        val newlyCreatedFiles = mutableListOf<String>()
        val preExistingNames = mediaStorage.mediaDir.list()?.mapTo(mutableSetOf()) { it.lowercase(Locale.ROOT) }.orEmpty()
        var dbCommitted = false
        try {
            onProgress(0.05f, "Explorando carpeta seleccionada…")
            val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val rootChildren = listChildren(treeUri, rootDocId)

            // Support picking either the `datos/` folder itself OR its parent folder
            val datosDir = rootChildren.firstOrNull { it.isDirectory && it.displayName.equals("datos", ignoreCase = true) }
            val activeDocId = datosDir?.documentId ?: rootDocId
            val activeChildren = if (datosDir != null) listChildren(treeUri, activeDocId) else rootChildren

            val configDir = activeChildren.firstOrNull { it.isDirectory && it.displayName.equals("config", ignoreCase = true) }
            val productosDir = activeChildren.firstOrNull { it.isDirectory && it.displayName.equals("productos", ignoreCase = true) }
            val imagenesDir = activeChildren.firstOrNull { it.isDirectory && it.displayName.equals("imagenes", ignoreCase = true) }

            var manifestJson: String? = null
            var gruposJson: String? = null
            var proveedoresJson: String? = null
            var coloresJson: String? = null
            var etiquetasJson: String? = null
            var ordenProductosJson: String? = null
            var ajustesJson: String? = null
            val markdownFiles = linkedMapOf<String, String>()
            val savedImageByBase = mutableMapOf<String, String>()
            val warnings = mutableListOf<String>()
            var importedImages = 0

            if (configDir != null) {
                onProgress(0.12f, "Leyendo configuración (grupos, proveedores, colores)…")
                listChildren(treeUri, configDir.documentId).forEach { entry ->
                    currentCoroutineContext().ensureActive()
                    if (entry.isDirectory) return@forEach
                    val lower = entry.displayName.lowercase(Locale.ROOT)
                    when (lower) {
                        "manifest.json" -> manifestJson = readTextDocument(treeUri, entry.documentId, entry.displayName, warnings)
                        "grupos.json" -> gruposJson = readTextDocument(treeUri, entry.documentId, entry.displayName, warnings)
                        "proveedores.json" -> proveedoresJson = readTextDocument(treeUri, entry.documentId, entry.displayName, warnings)
                        "colores.json" -> coloresJson = readTextDocument(treeUri, entry.documentId, entry.displayName, warnings)
                        "etiquetas.json" -> etiquetasJson = readTextDocument(treeUri, entry.documentId, entry.displayName, warnings)
                        "orden-productos.json" -> ordenProductosJson = readTextDocument(treeUri, entry.documentId, entry.displayName, warnings)
                        "ajustes.json" -> ajustesJson = readTextDocument(treeUri, entry.documentId, entry.displayName, warnings)
                    }
                }
            }

            // Copy images directly from `imagenes/` (streaming straight to disk)
            if (imagenesDir != null) {
                val imgEntries = listChildren(treeUri, imagenesDir.documentId)
                    .filter { !it.isDirectory && ZipCatalogService.isSupportedImage(it.displayName.lowercase(Locale.ROOT)) }
                imgEntries.forEachIndexed { idx, entry ->
                    currentCoroutineContext().ensureActive()
                    val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, entry.documentId)
                    val savedName = try {
                        context.contentResolver.openInputStream(docUri)?.use { input ->
                            mediaStorage.saveStreamToCatalogMedia(input, entry.displayName)
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        warnings.add("Error leyendo imagen ${entry.displayName}: ${e.message ?: "error"}")
                        null
                    }
                    if (savedName != null) {
                        if (savedName.lowercase(Locale.ROOT) !in preExistingNames) {
                            newlyCreatedFiles.add(savedName)
                        }
                        savedImageByBase[entry.displayName.lowercase(Locale.ROOT)] = savedName
                        savedImageByBase[savedName.lowercase(Locale.ROOT)] = savedName
                        importedImages++
                    } else {
                        warnings.add("No se pudo copiar la imagen: ${entry.displayName}")
                    }
                    if (imgEntries.isNotEmpty() && (idx % 10 == 0 || idx == imgEntries.lastIndex)) {
                        val p = 0.16f + 0.42f * ((idx + 1f) / imgEntries.size)
                        onProgress(p, "Sincronizando imagen ${idx + 1}/${imgEntries.size}…")
                    }
                }
            }

            // Read `.md` product files from `productos/` (or root if user picked `productos/` directly)
            val mdEntries = if (productosDir != null) {
                listChildren(treeUri, productosDir.documentId)
                    .filter { !it.isDirectory && it.displayName.lowercase(Locale.ROOT).endsWith(".md") }
            } else {
                activeChildren.filter { !it.isDirectory && it.displayName.lowercase(Locale.ROOT).endsWith(".md") }
            }

            mdEntries.forEachIndexed { idx, entry ->
                currentCoroutineContext().ensureActive()
                val text = readTextDocument(treeUri, entry.documentId, entry.displayName, warnings)
                if (text != null) {
                    markdownFiles["datos/productos/${entry.displayName}"] = text
                }
                if (mdEntries.isNotEmpty() && (idx % 15 == 0 || idx == mdEntries.lastIndex)) {
                    val p = 0.58f + 0.22f * ((idx + 1f) / mdEntries.size)
                    onProgress(p, "Leyendo ficha ${idx + 1}/${mdEntries.size}…")
                }
            }

            currentCoroutineContext().ensureActive()
            onProgress(0.82f, "Interpretando ${markdownFiles.size} productos…")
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

            val remappedProducts = bundle.products.map { prod ->
                val mappedImages = prod.images.mapIndexedNotNull { idx, img ->
                    val baseKey = img.relativePath.substringAfterLast('/').lowercase(Locale.ROOT)
                    val resolved = savedImageByBase[baseKey] ?: img.relativePath.substringAfterLast('/')
                    val localFile = mediaStorage.resolveSafeMediaFile(resolved)
                    if (localFile != null && localFile.exists()) {
                        ProductImage(
                            id = img.id.ifBlank { "${prod.id}_img_$idx" },
                            productId = prod.id,
                            relativePath = resolved,
                            linkedOptionId = img.linkedOptionId,
                            sortOrder = idx
                        )
                    } else null
                }
                prod.copy(images = mappedImages)
            }

            currentCoroutineContext().ensureActive()
            onProgress(0.92f, "Actualizando base de datos local…")
            val (added, updated) = repository.importBundleTransactionally(
                products = remappedProducts,
                groups = bundle.groups,
                providers = bundle.providers,
                mode = mode
            )
            dbCommitted = true

            onProgress(1f, "Carpeta sincronizada correctamente.")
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

    suspend fun exportToFolder(
        treeUri: Uri,
        onProgress: (Float, String) -> Unit
    ): Int = withContext(ioDispatcher) {
        try {
            onProgress(0.08f, "Preparando carpeta de destino…")
            val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val rootChildren = listChildren(treeUri, rootDocId)
            val existingDatos = rootChildren.firstOrNull { it.isDirectory && it.displayName.equals("datos", ignoreCase = true) }
            val hasDirectSubdirs = rootChildren.any {
                it.isDirectory && (it.displayName.equals("productos", ignoreCase = true) || it.displayName.equals("config", ignoreCase = true))
            }
            val datosDocId = when {
                hasDirectSubdirs -> rootDocId
                existingDatos != null -> existingDatos.documentId
                else -> createChildDir(treeUri, rootDocId, "datos")
                    ?: throw IllegalStateException("No se pudo crear la carpeta datos/ (verifica permisos de escritura).")
            }

            val configDocId = ensureChildDir(treeUri, datosDocId, "config")
            val productosDocId = ensureChildDir(treeUri, datosDocId, "productos")
            val imagenesDocId = ensureChildDir(treeUri, datosDocId, "imagenes")

            val products = repository.getAllProductsSnapshot()
            val groups = repository.getAllGroupsSnapshot()
            val providers = repository.getAllProvidersSnapshot()

            onProgress(0.20f, "Guardando configuración…")
            writeOrReplaceFile(treeUri, configDocId, "manifest.json", "application/json", MarkdownManifestParser.toManifestJson(products, groups, providers).toByteArray(Charsets.UTF_8))
            writeOrReplaceFile(treeUri, configDocId, "grupos.json", "application/json", MarkdownManifestParser.toGroupsJson(groups).toByteArray(Charsets.UTF_8))
            writeOrReplaceFile(treeUri, configDocId, "proveedores.json", "application/json", MarkdownManifestParser.toProvidersJson(providers).toByteArray(Charsets.UTF_8))
            writeOrReplaceFile(treeUri, configDocId, "colores.json", "application/json", MarkdownManifestParser.toColorsJson(products).toByteArray(Charsets.UTF_8))
            writeOrReplaceFile(treeUri, configDocId, "etiquetas.json", "application/json", MarkdownManifestParser.toTagsJson(products).toByteArray(Charsets.UTF_8))
            writeOrReplaceFile(treeUri, configDocId, "orden-productos.json", "application/json", MarkdownManifestParser.toProductOrderJson(products).toByteArray(Charsets.UTF_8))
            writeOrReplaceFile(treeUri, configDocId, "ajustes.json", "application/json", MarkdownManifestParser.toSettingsJson().toByteArray(Charsets.UTF_8))

            val existingProducts = listChildren(treeUri, productosDocId).associateBy { it.displayName }
            products.forEachIndexed { idx, prod ->
                currentCoroutineContext().ensureActive()
                val name = "${MarkdownManifestParser.slugify(prod.name)}-${prod.id.take(8)}.md"
                writeOrReplaceFile(
                    treeUri = treeUri,
                    parentDocId = productosDocId,
                    fileName = name,
                    mimeType = "text/markdown",
                    bytes = MarkdownManifestParser.toMarkdown(prod).toByteArray(Charsets.UTF_8),
                    existingDocId = existingProducts[name]?.documentId
                )
                if (products.isNotEmpty() && (idx % 10 == 0 || idx == products.lastIndex)) {
                    onProgress(0.25f + 0.40f * ((idx + 1f) / products.size), "Guardando ficha ${idx + 1}/${products.size}…")
                }
            }

            val existingImages = listChildren(treeUri, imagenesDocId).mapTo(mutableSetOf()) { it.displayName.lowercase(Locale.ROOT) }
            val uniqueImages = products.flatMap { it.images }.map { it.relativePath.substringAfterLast('/') }.distinct()
            uniqueImages.forEachIndexed { idx, relName ->
                if (!existingImages.contains(relName.lowercase(Locale.ROOT))) {
                    val file = mediaStorage.resolveSafeMediaFile(relName)
                    if (file != null && file.exists()) {
                        writeOrReplaceFile(
                            treeUri = treeUri,
                            parentDocId = imagenesDocId,
                            fileName = file.name,
                            mimeType = "image/webp",
                            bytes = file.readBytes()
                        )
                    }
                }
                if (uniqueImages.isNotEmpty() && (idx % 10 == 0 || idx == uniqueImages.lastIndex)) {
                    onProgress(0.65f + 0.30f * ((idx + 1f) / uniqueImages.size), "Verificando imagen ${idx + 1}/${uniqueImages.size}…")
                }
            }

            onProgress(1f, "Carpeta actualizada con éxito.")
            products.size
        } catch (e: CancellationException) {
            throw e
        }
    }

    private fun listChildren(treeUri: Uri, parentDocId: String): List<DocEntry> {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        )
        val result = mutableListOf<DocEntry>()
        context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getString(0) ?: continue
                val name = cursor.getString(1) ?: continue
                val mime = cursor.getString(2).orEmpty()
                result.add(DocEntry(id, name, mime))
            }
        }
        return result
    }

    private fun readTextDocument(
        treeUri: Uri,
        docId: String,
        displayName: String,
        warnings: MutableList<String>
    ): String? {
        val uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
        return try {
            val stream = context.contentResolver.openInputStream(uri)
            if (stream == null) {
                warnings.add("No se pudo abrir $displayName")
                null
            } else {
                stream.use { it.readBytes().toString(Charsets.UTF_8) }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            warnings.add("Error al leer $displayName: ${e.message ?: "error de lectura"}")
            null
        }
    }

    private fun ensureChildDir(treeUri: Uri, parentDocId: String, name: String): String {
        val existing = listChildren(treeUri, parentDocId)
            .firstOrNull { it.isDirectory && it.displayName.equals(name, ignoreCase = true) }
        return existing?.documentId
            ?: createChildDir(treeUri, parentDocId, name)
            ?: throw IllegalStateException("No se pudo crear la subcarpeta '$name'.")
    }

    private fun createChildDir(treeUri: Uri, parentDocId: String, name: String): String? {
        val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
        val created = runCatching {
            DocumentsContract.createDocument(
                context.contentResolver,
                parentUri,
                DocumentsContract.Document.MIME_TYPE_DIR,
                name
            )
        }.getOrNull() ?: return null
        return DocumentsContract.getDocumentId(created)
    }

    private fun writeOrReplaceFile(
        treeUri: Uri,
        parentDocId: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        existingDocId: String? = null
    ) {
        val targetDocId = existingDocId ?: listChildren(treeUri, parentDocId)
            .firstOrNull { !it.isDirectory && it.displayName.equals(fileName, ignoreCase = true) }
            ?.documentId

        val uri = if (targetDocId != null) {
            DocumentsContract.buildDocumentUriUsingTree(treeUri, targetDocId)
        } else {
            val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
            DocumentsContract.createDocument(context.contentResolver, parentUri, mimeType, fileName)
        } ?: return

        context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
            out.write(bytes)
        }
    }
}
