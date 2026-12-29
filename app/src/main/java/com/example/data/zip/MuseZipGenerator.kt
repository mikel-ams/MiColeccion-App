package com.example.data.zip

import com.example.data.local.MediaStorageManager
import com.example.domain.logic.MarkdownManifestParser
import com.example.domain.logic.PriceFormatter
import com.example.domain.model.CommercialModality
import com.example.domain.model.Product
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class MuseGeneratedPackage(
    val zipFile: File,
    val fileName: String,
    val itemCount: Int,
    val unifiedPreviewText: String,
    val imageCount: Int
)

/**
 * Generates offline Muse unified list `.zip` packages with clean image filenames.
 */
class MuseZipGenerator(
    private val mediaStorage: MediaStorageManager,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    fun buildUnifiedPreview(
        selectedProducts: List<Product>,
        selectedOptionIds: Set<String>
    ): String {
        if (selectedProducts.isEmpty()) return "Selecciona al menos un producto o variante para generar la vista previa."
        val sb = StringBuilder()
        sb.appendLine("# Lista Unificada Zips")
        sb.appendLine()
        selectedProducts.forEachIndexed { idx, prod ->
            sb.appendLine("## ${idx + 1}. ${prod.name}")
            val metaParts = buildList {
                add(prod.condition.label)
                add(prod.availability.label)
                prod.groupName?.let(this::add)
            }
            sb.appendLine(metaParts.joinToString(" · "))

            val matchingOptions = if (prod.modality != CommercialModality.SINGLE_PRICE && prod.options.isNotEmpty()) {
                val chosen = prod.options.filter { selectedOptionIds.contains(it.id) }
                chosen.ifEmpty { prod.options }
            } else emptyList()

            if (matchingOptions.isNotEmpty()) {
                matchingOptions.forEach { opt ->
                    val priceTxt = PriceFormatter.format(opt.price, prod.currency)
                    val stockTxt = opt.stock?.let { " (stock: $it)" }.orEmpty()
                    sb.appendLine("- **${opt.name}**: $priceTxt$stockTxt")
                    if (opt.features.isNotEmpty()) {
                        sb.appendLine("  ${opt.features.joinToString(" • ")}")
                    }
                }
            } else {
                sb.appendLine("- **Precio**: ${PriceFormatter.format(prod.primaryPrice, prod.currency)}")
            }

            if (prod.description.isNotBlank()) {
                sb.appendLine(prod.description.trim())
            }
            if (prod.tags.isNotEmpty()) {
                sb.appendLine("Etiquetas: ${prod.tags.joinToString(", ")}")
            }
            sb.appendLine()
        }
        return sb.toString().trim()
    }

    suspend fun generateZip(
        selectedProducts: List<Product>,
        selectedOptionIds: Set<String>,
        packageLabel: String = "muse_lista"
    ): MuseGeneratedPackage = withContext(ioDispatcher) {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val safeLabel = MarkdownManifestParser.slugify(packageLabel).ifBlank { "muse_lista" }
        val fileName = "${safeLabel}_${stamp}.zip"
        val outFile = File(mediaStorage.museCacheDir, fileName)
        val previewMd = buildUnifiedPreview(selectedProducts, selectedOptionIds)

        val itemsArray = JSONArray()
        val imagesToPack = linkedMapOf<String, File>()
        var totalItems = 0

        selectedProducts.forEach { prod ->
            val cleanStem = MarkdownManifestParser.slugify(prod.name)
            val packedImages = mutableListOf<String>()
            prod.images.forEachIndexed { i, img ->
                val src = mediaStorage.resolveSafeMediaFile(img.relativePath)
                if (src != null && src.exists()) {
                    val ext = src.extension.ifBlank { "webp" }
                    val cleanName = if (i == 0) "$cleanStem.$ext" else "${cleanStem}_${i + 1}.$ext"
                    imagesToPack[cleanName] = src
                    packedImages.add("imagenes/$cleanName")
                }
            }

            val optionsList = if (prod.modality != CommercialModality.SINGLE_PRICE && prod.options.isNotEmpty()) {
                val filtered = prod.options.filter { selectedOptionIds.contains(it.id) }
                filtered.ifEmpty { prod.options }
            } else emptyList()

            if (optionsList.isNotEmpty()) {
                totalItems += optionsList.size
            } else {
                totalItems += 1
            }

            itemsArray.put(
                JSONObject().apply {
                    put("id", prod.id)
                    put("name", prod.name)
                    put("description", prod.description)
                    put("condition", prod.condition.code)
                    put("modality", prod.modality.code)
                    put("availability", prod.availability.code)
                    prod.groupName?.let { put("group", it) }
                    prod.primaryPrice?.let { put("price", it) }
                    put("currency", prod.currency)
                    put("tags", JSONArray(prod.tags))
                    put("images", JSONArray(packedImages))
                    if (optionsList.isNotEmpty()) {
                        put("options", JSONArray().apply {
                            optionsList.forEach { opt ->
                                put(JSONObject().apply {
                                    put("id", opt.id)
                                    put("name", opt.name)
                                    put("price", opt.price)
                                    opt.stock?.let { put("stock", it) }
                                    put("features", JSONArray(opt.features))
                                })
                            }
                        })
                    }
                }
            )
        }

        val manifestJson = JSONObject().apply {
            put("format", "muse-unified-list")
            put("version", "1.13.3")
            put("generatedAt", System.currentTimeMillis())
            put("itemCount", totalItems)
            put("items", itemsArray)
        }.toString(2)

        FileOutputStream(outFile).use { fos ->
            ZipOutputStream(fos.buffered()).use { zos ->
                zos.putNextEntry(ZipEntry("lista_unificada.json"))
                zos.write(manifestJson.toByteArray(Charsets.UTF_8))
                zos.closeEntry()

                zos.putNextEntry(ZipEntry("lista_unificada.md"))
                zos.write(previewMd.toByteArray(Charsets.UTF_8))
                zos.closeEntry()

                imagesToPack.forEach { (cleanName, file) ->
                    zos.putNextEntry(ZipEntry("imagenes/$cleanName"))
                    file.inputStream().use { input -> input.copyTo(zos) }
                    zos.closeEntry()
                }
            }
        }

        MuseGeneratedPackage(
            zipFile = outFile,
            fileName = fileName,
            itemCount = totalItems,
            unifiedPreviewText = previewMd,
            imageCount = imagesToPack.size
        )
    }
}
