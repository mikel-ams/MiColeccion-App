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
import kotlinx.coroutines.flow.first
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

            require(configDir != null || productosDir != null || activeChildren.any { it.displayName.endsWith(".md", true) }) { "La carpeta no contiene una base Mi Colección reconocible." }
            var manifestJson: String? = null
            var gruposJson: String? = null
            var proveedoresJson: String? = null
            var coloresJson: String? = null
            var etiquetasJson: String? = null
            var ordenProductosJson: String? = null
            var ajustesJson: String? = null
            var serviceCostsJson: String? = null
            val markdownFiles = linkedMapOf<String, String>()
            val savedImageByBase = mutableMapOf<String, String>()
            val warnings = mutableListOf<String>()
            var importedImages = 0
            val configHashes = mutableMapOf<String, String>()

            if (configDir != null) {
                onProgress(0.12f, "Leyendo configuración (grupos, proveedores, colores)…")
                listChildren(treeUri, configDir.documentId).forEach { entry ->
                    currentCoroutineContext().ensureActive()
                    if (entry.isDirectory) return@forEach
                    val lower = entry.displayName.lowercase(Locale.ROOT)
                    val configText = readTextDocument(treeUri, entry.documentId, entry.displayName, warnings)
                        ?: error("No se pudo leer configuración: ${entry.displayName}")
                    configHashes[entry.displayName] = digest(configText)
                    when (lower) {
                        "manifest.json" -> manifestJson = configText
                        "grupos.json" -> gruposJson = configText
                        "proveedores.json" -> proveedoresJson = configText
                        "colores.json" -> coloresJson = configText
                        "etiquetas.json" -> etiquetasJson = configText
                        "orden-productos.json" -> ordenProductosJson = configText
                        "service_costs.json" -> serviceCostsJson = configText
                        "ajustes.json" -> ajustesJson = configText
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
            require(markdownFiles.size == mdEntries.size && bundle.products.size >= markdownFiles.size &&
                bundle.warnings.none { it.startsWith("No se pudo interpretar") }) {
                "Hay fichas ilegibles o duplicadas. No se modificó el catálogo."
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

            serviceCostsJson?.let { org.json.JSONObject(it) }
            require(bundle.warnings.none { it.startsWith("No se pudo leer") || it.startsWith("manifest.json no pudo") }) {
                "Configuración inválida. No se modificó el catálogo."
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
            com.example.data.local.SourceCatalogConfig(context).save(
                "colores.json" to coloresJson, "etiquetas.json" to etiquetasJson,
                "orden-productos.json" to ordenProductosJson, "ajustes.json" to ajustesJson
            )
            context.getSharedPreferences("folder_baseline", 0).edit()
                .putStringSet(treeUri.toString(), remappedProducts.mapTo(mutableSetOf()) { it.id })
                .putString(treeUri.toString() + ":hashes", org.json.JSONObject(markdownFiles.mapKeys { it.key.substringAfterLast('/') }.mapValues {
                    java.security.MessageDigest.getInstance("SHA-256").digest(it.value.toByteArray(Charsets.UTF_8)).joinToString("") { byte -> "%02x".format(byte) }
                }).toString()).putString(treeUri.toString() + ":config", org.json.JSONObject(configHashes).toString()).commit()

            serviceCostsJson?.let { raw ->
                org.json.JSONObject(raw) // reject malformed data
                val config = com.example.domain.model.ServiceCostCodec.decodeSnapshot(raw)
                PreferencesRepository(context).saveServiceCostsJson(com.example.domain.model.ServiceCostCodec.encode(config.costs, config.links))
                com.example.domain.model.ServiceCostCodec.writeToAppFolder(context, config.costs, config.links)
            }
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

            val existingProducts = listChildren(treeUri, productosDocId).filter { !it.isDirectory && it.displayName.endsWith(".md", true) }
            val sourceHashes = mutableMapOf<String, String>()
            fun hash(text: String) = java.security.MessageDigest.getInstance("SHA-256")
                .digest(text.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
            val existingById = existingProducts.associateBy { entry ->
                val raw = readTextDocument(treeUri, entry.documentId, entry.displayName, mutableListOf())
                    ?: error("No se pudo leer ${entry.displayName}")
                sourceHashes[entry.displayName] = hash(raw)
                MarkdownManifestParser.parseMarkdownProduct(entry.displayName, raw)?.id
                    ?: error("Ficha inválida: ${entry.displayName}")
            }
            require(existingById.size == existingProducts.size) { "Hay IDs duplicados en la carpeta" }
            val baseline = context.getSharedPreferences("folder_baseline", 0)
            val storedHashes = baseline.getString(treeUri.toString() + ":hashes", null)?.let { org.json.JSONObject(it) }
            if (storedHashes != null) {
                require(sourceHashes.all { (name, value) -> storedHashes.optString(name) == value } &&
                    storedHashes.length() == sourceHashes.size) { "La carpeta fue modificada externamente. Sincroniza antes de exportar." }
            } else require(existingProducts.isEmpty()) { "Sincroniza esta carpeta antes de exportar para evitar sobrescribir fichas externas." }
            val configBaseline = baseline.getString(treeUri.toString() + ":config", null)?.let { org.json.JSONObject(it) }
            if (configBaseline != null) {
                val currentConfigs = listChildren(treeUri, configDocId).filterNot { it.isDirectory }
                require(configBaseline.length() == currentConfigs.size && currentConfigs.all {
                    val raw = readTextDocument(treeUri, it.documentId, it.displayName, mutableListOf())
                        ?: error("Configuración ilegible: ${it.displayName}")
                    configBaseline.optString(it.displayName) == digest(raw)
                }) { "La configuración de la carpeta cambió externamente. Sincroniza antes de exportar." }
            }
            val localIds = products.mapTo(mutableSetOf()) { it.id }
            val outside = existingById.keys.filterNot { it in localIds }
            // Unmatched files can be from a newer external database; never erase them without a known baseline.
            val priorIds = context.getSharedPreferences("folder_baseline", 0).getStringSet(treeUri.toString(), emptySet()).orEmpty()
            require(outside.all { it in priorIds }) { "La carpeta contiene productos no sincronizados. Sincroniza antes de guardar." }
            val actualProducts = products.map { product ->
                val existing = existingById[product.id]
                if (existing == null) product else {
                    val meta = org.json.JSONObject(product.legacyMetaJson.ifBlank { "{}" })
                    meta.put("_androidSourceFile", existing.displayName)
                    product.copy(legacyMetaJson = meta.toString())
                }
            }
            val names = actualProducts.map(MarkdownManifestParser::productFileName)
            require(actualProducts.none { product ->
                existingProducts.any { it.displayName.equals(MarkdownManifestParser.productFileName(product), true) &&
                    it.documentId != existingById[product.id]?.documentId }
            }) { "Nombre de ficha ocupado por otro identificador" }
            require(names.distinctBy { it.lowercase(Locale.ROOT) }.size == names.size) { "Nombres de fichas duplicados" }
            val history = ensureChildDir(treeUri, datosDocId, "historial")
            val snapshotDir = ensureChildDir(treeUri, history, "exportacion-${System.currentTimeMillis()}-${java.util.UUID.randomUUID()}")
            val backupConfig = ensureChildDir(treeUri, snapshotDir, "config")
            val backupProducts = ensureChildDir(treeUri, snapshotDir, "productos")
            fun copyFiles(from: String, to: String) {
                listChildren(treeUri, from).filterNot { it.isDirectory }.forEach { entry ->
                    val src = DocumentsContract.buildDocumentUriUsingTree(treeUri, entry.documentId)
                    val bytes = context.contentResolver.openInputStream(src)?.use { it.readBytes() }
                        ?: error("No se pudo respaldar ${entry.displayName}")
                    writeOrReplaceFile(treeUri, to, entry.displayName, entry.mimeType, bytes)
                }
            }
            copyFiles(configDocId, backupConfig)
            copyFiles(productosDocId, backupProducts)
            val serviceConfig = PreferencesRepository(context).preferencesFlow.first().serviceCostsJson
            if (serviceConfig.isNotBlank()) {
                writeOrReplaceFile(treeUri, configDocId, "service_costs.json", "application/json", serviceConfig.toByteArray(Charsets.UTF_8))
            }
            val configs = listChildren(treeUri, configDocId).associateBy { it.displayName }
            fun previous(name: String): String? = configs[name]?.let {
                readTextDocument(treeUri, it.documentId, name, mutableListOf()) ?: error("Configuración ilegible: $name")
            }
            fun mergeArray(name: String, generated: String): String {
                val old = (previous(name) ?: SourceCatalogConfig(context).read(name))?.let { org.json.JSONArray(it) } ?: org.json.JSONArray()
                val fresh = org.json.JSONArray(generated)
                val known = (0 until old.length()).map { old.get(it) }.toMutableList()
                for (i in 0 until fresh.length()) {
                    val value = fresh.get(i)
                    val id = (value as? org.json.JSONObject)?.optString("id")
                    val idx = known.indexOfFirst { item -> if (id != null) (item as? org.json.JSONObject)?.optString("id") == id else item == value }
                    if (idx < 0) known.add(value)
                }
                return org.json.JSONArray(known).toString(2)
            }
            onProgress(0.20f, "Guardando configuración…")
            writeOrReplaceFile(treeUri, configDocId, "grupos.json", "application/json", MarkdownManifestParser.toGroupsJson(groups).toByteArray(Charsets.UTF_8))
            writeOrReplaceFile(treeUri, configDocId, "proveedores.json", "application/json", MarkdownManifestParser.toProvidersJson(providers).toByteArray(Charsets.UTF_8))
            writeOrReplaceFile(treeUri, configDocId, "colores.json", "application/json", mergeArray("colores.json", MarkdownManifestParser.toColorsJson(products)).toByteArray(Charsets.UTF_8))
            writeOrReplaceFile(treeUri, configDocId, "etiquetas.json", "application/json", mergeArray("etiquetas.json", MarkdownManifestParser.toTagsJson(products)).toByteArray(Charsets.UTF_8))
            writeOrReplaceFile(treeUri, configDocId, "orden-productos.json", "application/json", ((previous("orden-productos.json") ?: SourceCatalogConfig(context).read("orden-productos.json"))?.let { raw ->
                val root = if (raw.trimStart().startsWith("[")) org.json.JSONObject() else org.json.JSONObject(raw)
                val custom = root.optJSONObject("custom") ?: org.json.JSONObject().also { root.put("custom", it) }
                custom.put("all", org.json.JSONObject(MarkdownManifestParser.toProductOrderJson(products)).getJSONObject("custom").getJSONArray("all"))
                root.toString(2)
            } ?: MarkdownManifestParser.toProductOrderJson(products)).toByteArray(Charsets.UTF_8))
            writeOrReplaceFile(treeUri, configDocId, "ajustes.json", "application/json", (previous("ajustes.json") ?: SourceCatalogConfig(context).read("ajustes.json") ?: MarkdownManifestParser.toSettingsJson()).toByteArray(Charsets.UTF_8))

            actualProducts.forEachIndexed { idx, prod ->
                currentCoroutineContext().ensureActive()
                val name = MarkdownManifestParser.productFileName(prod)
                writeOrReplaceFile(
                    treeUri = treeUri,
                    parentDocId = productosDocId,
                    fileName = name,
                    mimeType = "text/markdown",
                    bytes = MarkdownManifestParser.toMarkdown(prod).toByteArray(Charsets.UTF_8),
                    existingDocId = existingById[prod.id]?.documentId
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

            if (outside.isNotEmpty()) {
                val trash = ensureChildDir(treeUri, datosDocId, "papelera")
                for (id in outside) {
                    val entry = existingById.getValue(id)
                    val uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, entry.documentId)
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: error("No se pudo respaldar ${entry.displayName}")
                    writeOrReplaceFile(treeUri, trash, "${System.currentTimeMillis()}-${entry.displayName}", entry.mimeType, bytes)
                    check(DocumentsContract.deleteDocument(context.contentResolver, uri)) { "No se pudo trasladar ${entry.displayName} a papelera" }
                }
            }
            val trashEntries = listChildren(treeUri, datosDocId).firstOrNull { it.isDirectory && it.displayName.equals("papelera", true) }
                ?.let { listChildren(treeUri, it.documentId).filterNot { entry -> entry.isDirectory }.map { entry -> entry.displayName } }.orEmpty()
            val manifest = org.json.JSONObject(MarkdownManifestParser.toManifestJson(actualProducts, groups, providers))
                .put("papelera", org.json.JSONArray(trashEntries))
            writeOrReplaceFile(treeUri, configDocId, "manifest.json", "application/json", manifest.toString(2).toByteArray(Charsets.UTF_8))
            context.getSharedPreferences("folder_baseline", 0).edit().putStringSet(treeUri.toString(), localIds)
                .putString(treeUri.toString() + ":hashes", org.json.JSONObject(actualProducts.associate {
                    MarkdownManifestParser.productFileName(it) to hash(MarkdownManifestParser.toMarkdown(it))
                }).toString()).putString(treeUri.toString() + ":config", org.json.JSONObject(
                    listChildren(treeUri, configDocId).filterNot { it.isDirectory }.associate {
                        it.displayName to digest(readTextDocument(treeUri, it.documentId, it.displayName, mutableListOf()) ?: error("Configuración ilegible"))
                    }).toString()).commit()
            onProgress(1f, "Carpeta actualizada con éxito.")
            products.size
        } catch (e: CancellationException) {
            throw e
        }
    }

    private fun digest(text: String): String =
        java.security.MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    private fun listChildren(treeUri: Uri, parentDocId: String): List<DocEntry> {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        )
        val result = mutableListOf<DocEntry>()
        (context.contentResolver.query(childrenUri, projection, null, null, null)
            ?: throw IllegalStateException("No se pudo listar la carpeta")).use { cursor ->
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
        } ?: throw IllegalStateException("No se pudo crear $fileName")
        val out = context.contentResolver.openOutputStream(uri, "wt")
            ?: throw IllegalStateException("No se pudo escribir $fileName")
        out.use { it.write(bytes) }
        val verified = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        check(verified != null && verified.contentEquals(bytes)) { "No se pudo verificar $fileName" }
    }
}
