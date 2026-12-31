package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AppDatabase
import com.example.data.local.CatalogDao
import com.example.data.local.ColorCacheEntity
import com.example.data.local.DailySuggestionHistoryEntity
import com.example.data.local.GroupEntity
import com.example.data.local.MuseHistoryEntity
import com.example.data.local.ProductEntity
import com.example.data.local.ProductFtsEntity
import com.example.data.local.ProductImageEntity
import com.example.data.local.ProductOptionEntity
import com.example.data.local.ProductTagEntity
import com.example.data.local.ProviderEntity
import com.example.data.local.ProviderPriceEntity
import com.example.domain.logic.MarkdownManifestParser
import com.example.domain.model.AvailabilityStatus
import com.example.domain.model.CatalogGroup
import com.example.domain.model.CatalogProvider
import com.example.domain.model.CommercialModality
import com.example.domain.model.MuseExportRecord
import com.example.domain.model.Product
import com.example.domain.model.ProductCondition
import com.example.domain.model.ProductImage
import com.example.domain.model.ProductOption
import com.example.domain.model.ProviderPrice
import com.example.domain.model.ZipImportMode
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.util.UUID

class CatalogRepository(
    private val database: AppDatabase,
    private val dao: CatalogDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val history: com.example.data.local.WorkspaceHistory? = null
) {
    val groupsFlow: Flow<List<CatalogGroup>> = dao.observeGroups().map { list ->
        list.map { CatalogGroup(it.id, it.name, it.sortOrder, it.parentId, it.iconName) }
    }

    val providersFlow: Flow<List<CatalogProvider>> = dao.observeProviders().map { list ->
        list.map { CatalogProvider(it.id, it.name, it.contactNote, it.sortOrder, it.iconName, it.accentHex) }
    }

    val museHistoryFlow: Flow<List<MuseExportRecord>> = dao.observeMuseHistory().map { list ->
        list.map {
            MuseExportRecord(
                id = it.id,
                fileName = it.fileName,
                createdAt = it.createdAt,
                itemCount = it.itemCount,
                selectedProductIds = parseJsonStringList(it.selectedProductIdsJson),
                selectedOptionIds = parseJsonStringList(it.selectedOptionIdsJson),
                summaryText = it.summaryText,
                deliveredAt = it.deliveredAt,
                isArchived = it.isArchived
            )
        }
    }

    val productsFlow: Flow<List<Product>> = combine(
        dao.observeProducts(),
        dao.observeAllOptions(),
        dao.observeAllProviderPrices(),
        dao.observeAllImages(),
        dao.observeAllTags()
    ) { products, options, prices, images, tags ->
        Triple(products, options to prices, images to tags)
    }.combine(dao.observeGroups()) { bundle, groups ->
        val (products, optAndPrices, imgAndTags) = bundle
        val (options, prices) = optAndPrices
        val (images, tags) = imgAndTags
        val groupMap = groups.associateBy { it.id }
        val optionsByProduct = options.groupBy { it.productId }
        val pricesByProduct = prices.groupBy { it.productId }
        val imagesByProduct = images.groupBy { it.productId }
        val tagsByProduct = tags.groupBy { it.productId }

        products.map { entity ->
            mapProduct(
                entity = entity,
                groupName = entity.groupId?.let { groupMap[it]?.name },
                options = optionsByProduct[entity.id].orEmpty(),
                prices = pricesByProduct[entity.id].orEmpty(),
                images = imagesByProduct[entity.id].orEmpty(),
                tags = tagsByProduct[entity.id].orEmpty()
            )
        }
    }

    suspend fun getAllProductsSnapshot(): List<Product> = withContext(ioDispatcher) {
        val groups = dao.getAllGroups().associateBy { it.id }
        val products = dao.getAllProducts()
        val options = dao.getAllOptions().groupBy { it.productId }
        val prices = dao.getAllProviderPrices().groupBy { it.productId }
        val images = dao.getAllImages().groupBy { it.productId }
        val tags = dao.getAllTags().groupBy { it.productId }
        products.map { entity ->
            mapProduct(
                entity = entity,
                groupName = entity.groupId?.let { groups[it]?.name },
                options = options[entity.id].orEmpty(),
                prices = prices[entity.id].orEmpty(),
                images = images[entity.id].orEmpty(),
                tags = tags[entity.id].orEmpty()
            )
        }
    }

    suspend fun getAllGroupsSnapshot(): List<CatalogGroup> = withContext(ioDispatcher) {
        dao.getAllGroups().map { CatalogGroup(it.id, it.name, it.sortOrder, it.parentId, it.iconName) }
    }

    suspend fun getAllProvidersSnapshot(): List<CatalogProvider> = withContext(ioDispatcher) {
        dao.getAllProviders().map { CatalogProvider(it.id, it.name, it.contactNote, it.sortOrder, it.iconName, it.accentHex) }
    }

    suspend fun searchIdsFts(rawQuery: String): Set<String> = withContext(ioDispatcher) {
        val tokens = rawQuery.trim()
            .split(Regex("\\s+"))
            .map { it.replace(Regex("[^\\p{L}\\p{N}]"), "") }
            .filter { it.isNotBlank() }
        if (tokens.isEmpty()) return@withContext emptySet()
        val matchExpr = tokens.joinToString(" AND ") { "$it*" }
        runCatching { dao.searchProductIdsFts(matchExpr).toSet() }.getOrDefault(emptySet())
    }

    private suspend fun snapshot(action: String, proposed: Product? = null) {
        history?.catalogSnapshot(action, getAllProductsSnapshot(), getAllGroupsSnapshot(), getAllProvidersSnapshot(), proposed)
    }

    suspend fun restoreCatalogSnapshot(raw: org.json.JSONObject) {
        require(raw.optString("type") == "catalogo") { "Registro no restaurable" }
        val files = raw.getJSONObject("products")
        val bundle = MarkdownManifestParser.parseBundle(null, files.keys().asSequence().associateWith { files.getString(it) },
            gruposJson = raw.getString("groups"), proveedoresJson = raw.getString("providers"), coloresJson = raw.getString("colors"))
        require(bundle.warnings.isEmpty() && bundle.products.size == files.length()) { "Snapshot inválido" }
        importBundleTransactionally(bundle.products, bundle.groups, bundle.providers, ZipImportMode.REPLACE)
    }

    suspend fun saveProduct(product: Product) = withContext(ioDispatcher) {
        snapshot("Editar / crear producto: ${product.name}", product)
        val groupName = product.groupId?.let { gid ->
            dao.getAllGroups().firstOrNull { it.id == gid }?.name ?: product.groupName.orEmpty()
        }.orEmpty()

        val entity = ProductEntity(
            id = product.id,
            name = product.name.trim(),
            description = product.description.trim(),
            conditionCode = product.condition.code,
            modalityCode = product.modality.code,
            primaryPrice = product.primaryPrice,
            currency = product.currency.uppercase(),
            availabilityCode = product.availability.code,
            groupId = product.groupId,
            providerIdsJson = JSONArray(product.providerIds.distinct()).toString(),
            detectedColorHex = product.detectedColorHex,
            detectedColorName = product.detectedColorName,
            sortOrder = product.sortOrder,
            createdAt = product.createdAt,
            updatedAt = System.currentTimeMillis(),
            revision = product.revision + 1,
            colorIdsJson = JSONArray(product.colorIds.distinct()).toString(),
            legacyMetaJson = product.legacyMetaJson
        )
        val optEntities = product.options.mapIndexed { idx, opt ->
            ProductOptionEntity(
                id = opt.id.ifBlank { "${product.id}_opt_$idx" },
                productId = product.id,
                name = opt.name.trim(),
                price = opt.price,
                stock = opt.stock,
                featuresJson = JSONArray(opt.features.filter { it.isNotBlank() }).toString(),
                sortOrder = idx,
                isPlan = product.modality == CommercialModality.PLANS || opt.isPlan,
                costText = opt.costText,
                commissionText = opt.commissionText,
                legacyProviderId = opt.legacyProviderId
            )
        }
        val priceEntities = product.providerPrices.map { pp ->
            ProviderPriceEntity(
                productId = product.id,
                providerId = pp.providerId,
                providerName = pp.providerName,
                price = pp.price,
                costText = pp.costText,
                commissionText = pp.commissionText
            )
        }
        val imageEntities = product.images.mapIndexed { idx, img ->
            ProductImageEntity(
                id = img.id.ifBlank { "${product.id}_img_$idx" },
                productId = product.id,
                relativePath = img.relativePath,
                linkedOptionId = img.linkedOptionId,
                sortOrder = idx
            )
        }
        val tagEntities = product.tags
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .mapIndexed { idx, tag ->
                ProductTagEntity(productId = product.id, tag = tag, sortOrder = idx)
            }

        dao.saveProductGraph(
            product = entity,
            options = optEntities,
            providerPrices = priceEntities,
            images = imageEntities,
            tags = tagEntities,
            groupName = groupName
        )
    }

    suspend fun deleteProduct(productId: String) = withContext(ioDispatcher) {
        snapshot("Eliminar producto: $productId")
        dao.deleteProductGraph(productId)
    }

    suspend fun addOrUpdateGroup(
        name: String,
        existingId: String? = null,
        parentId: String? = null
    ): CatalogGroup =
        withContext(ioDispatcher) {
            snapshot("Editar / crear grupo: $name")
            val clean = name.trim()
            val groups = dao.getAllGroups()
            val id = existingId ?: MarkdownManifestParser.slugify(clean)
            val existing = groups.firstOrNull { it.id == id }
            val resolvedParent = parentId?.takeIf { it != id && groups.any { g -> g.id == it } }
                ?: existing?.parentId?.takeIf { it != id && groups.any { g -> g.id == it } }
            val siblings = groups.filter { it.parentId == resolvedParent }
            val order = existing?.sortOrder ?: siblings.size
            val entity = GroupEntity(id, clean, order, resolvedParent, existing?.iconName ?: "Folder")
            dao.upsertGroups(listOf(entity))
            CatalogGroup(entity.id, entity.name, entity.sortOrder, entity.parentId, entity.iconName)
        }

    suspend fun reorderGroups(orderedGroups: List<CatalogGroup>) = withContext(ioDispatcher) {
        snapshot("Reordenar grupos")
        dao.upsertGroups(orderedGroups.mapIndexed { idx, g -> GroupEntity(g.id, g.name, idx, g.parentId, g.iconName) })
    }

    suspend fun deleteGroup(id: String) = withContext(ioDispatcher) {
        snapshot("Eliminar grupo: $id")
        database.withTransaction {
            dao.promoteChildGroupsToRoot(id)
            dao.deleteGroupById(id)
        }
    }

    suspend fun addOrUpdateProvider(name: String, note: String = "", existingId: String? = null): CatalogProvider =
        withContext(ioDispatcher) {
            snapshot("Editar / crear proveedor: $name")
            val clean = name.trim()
            val providers = dao.getAllProviders()
            val id = existingId ?: MarkdownManifestParser.slugify(clean)
            val existing = providers.firstOrNull { it.id == id }
            val order = existing?.sortOrder ?: providers.size
            val entity = ProviderEntity(id, clean, note.trim(), order, existing?.iconName ?: "Store", existing?.accentHex)
            dao.upsertProviders(listOf(entity))
            CatalogProvider(entity.id, entity.name, entity.contactNote, entity.sortOrder, entity.iconName, entity.accentHex)
        }

    suspend fun deleteProvider(id: String) = withContext(ioDispatcher) {
        snapshot("Eliminar proveedor: $id")
        dao.deleteProviderById(id)
    }

    suspend fun reorderProducts(orderedProductIds: List<String>) = withContext(ioDispatcher) {
        snapshot("Reordenar productos")
        database.withTransaction {
            orderedProductIds.forEachIndexed { idx, id ->
                dao.updateProductSortOrder(id, idx)
            }
        }
    }

    suspend fun recordMuseExport(record: MuseExportRecord) = withContext(ioDispatcher) {
        dao.insertMuseHistory(
            MuseHistoryEntity(
                id = record.id.ifBlank { UUID.randomUUID().toString() },
                fileName = record.fileName,
                createdAt = record.createdAt,
                itemCount = record.itemCount,
                selectedProductIdsJson = JSONArray(record.selectedProductIds).toString(),
                selectedOptionIdsJson = JSONArray(record.selectedOptionIds).toString(),
                summaryText = record.summaryText,
                deliveredAt = record.deliveredAt,
                isArchived = record.isArchived
            )
        )
    }

    suspend fun markMuseDelivered(id: String, delivered: Boolean) = withContext(ioDispatcher) {
        dao.setMuseDeliveredAt(id, if (delivered) System.currentTimeMillis() else null)
    }

    suspend fun setMuseArchived(id: String, archived: Boolean) = withContext(ioDispatcher) {
        dao.setMuseArchived(id, archived)
    }

    suspend fun deleteMuseHistory(id: String) = withContext(ioDispatcher) {
        dao.deleteMuseHistoryById(id)
    }

    suspend fun getColorCache(signature: String): ColorCacheEntity? = withContext(ioDispatcher) {
        dao.getColorCache(signature)
    }

    suspend fun saveColorCache(entry: ColorCacheEntity) = withContext(ioDispatcher) {
        dao.upsertColorCache(entry)
    }

    suspend fun clearColorCache() = withContext(ioDispatcher) {
        dao.clearColorCache()
    }

    suspend fun getRecentSuggestedProductIds(sinceDateKey: String, beforeDateKey: String): Set<String> =
        withContext(ioDispatcher) {
            dao.getSuggestedProductIdsBetween(sinceDateKey, beforeDateKey).toSet()
        }

    suspend fun recordDailySuggestions(dateKey: String, productIds: List<String>, pruneBeforeDateKey: String) =
        withContext(ioDispatcher) {
            if (productIds.isEmpty()) return@withContext
            database.withTransaction {
                dao.insertDailySuggestions(productIds.distinct().map { DailySuggestionHistoryEntity(dateKey, it) })
                dao.pruneDailySuggestionsBefore(pruneBeforeDateKey)
            }
        }

    suspend fun getFtsRowCount(): Int = withContext(ioDispatcher) {
        runCatching { dao.getFtsRowCount() }.getOrDefault(0)
    }

    suspend fun rebuildFtsIndex(): Int = withContext(ioDispatcher) {
        database.withTransaction {
            val groups = dao.getAllGroups().associate { it.id to it.name }
            val products = dao.getAllProducts()
            val tagsByProduct = dao.getAllTags().groupBy { it.productId }
            dao.clearFts()
            val entries = products.map { p ->
                ProductFtsEntity(
                    productId = p.id,
                    name = p.name,
                    description = p.description,
                    groupName = p.groupId?.let { groups[it] }.orEmpty(),
                    tagsText = tagsByProduct[p.id].orEmpty().joinToString(" ") { it.tag }
                )
            }
            if (entries.isNotEmpty()) dao.insertFtsEntries(entries)
            entries.size
        }
    }

    /**
     * Atomically imports groups, providers, and products inside a single Room transaction.
     * Returns pair of (importedNewCount, updatedCount).
     */
    suspend fun importBundleTransactionally(
        products: List<Product>,
        groups: List<CatalogGroup>,
        providers: List<CatalogProvider>,
        mode: ZipImportMode
    ): Pair<Int, Int> = withContext(ioDispatcher) {
        snapshot("Importar / sincronizar / restaurar catálogo")
        database.withTransaction {
            val existingIds = if (mode == ZipImportMode.MERGE) {
                dao.getAllProductIds().toSet()
            } else {
                dao.clearFts()
                dao.clearProducts()
                dao.clearGroups()
                dao.clearProviders()
                emptySet()
            }

            if (groups.isNotEmpty()) {
                val validIds = groups.mapTo(mutableSetOf()) { it.id }
                dao.upsertGroups(
                    groups.map {
                        val safeParent = it.parentId?.takeIf { pid -> pid != it.id && pid in validIds }
                        GroupEntity(it.id, it.name, it.sortOrder, safeParent, it.iconName)
                    }
                )
            }
            if (providers.isNotEmpty()) {
                dao.upsertProviders(
                    providers.map {
                        ProviderEntity(it.id, it.name, it.contactNote, it.sortOrder, it.iconName, it.accentHex)
                    }
                )
            }

            val groupNameMap = dao.getAllGroups().associate { it.id to it.name }
            var added = 0
            var updated = 0

            val ftsBatch = mutableListOf<ProductFtsEntity>()
            products.forEach { prod ->
                if (existingIds.contains(prod.id)) updated++ else added++
                val entity = ProductEntity(
                    id = prod.id,
                    name = prod.name.trim(),
                    description = prod.description.trim(),
                    conditionCode = prod.condition.code,
                    modalityCode = prod.modality.code,
                    primaryPrice = prod.primaryPrice,
                    currency = prod.currency.uppercase(),
                    availabilityCode = prod.availability.code,
                    groupId = prod.groupId,
                    providerIdsJson = JSONArray(prod.providerIds.distinct()).toString(),
                    detectedColorHex = prod.detectedColorHex,
                    detectedColorName = prod.detectedColorName,
                    sortOrder = prod.sortOrder,
                    createdAt = prod.createdAt,
                    updatedAt = prod.updatedAt,
                    revision = prod.revision,
                    colorIdsJson = JSONArray(prod.colorIds.distinct()).toString(),
                    legacyMetaJson = prod.legacyMetaJson
                )
                val opts = prod.options.mapIndexed { idx, opt ->
                    ProductOptionEntity(
                        id = opt.id.ifBlank { "${prod.id}_opt_$idx" },
                        productId = prod.id,
                        name = opt.name,
                        price = opt.price,
                        stock = opt.stock,
                        featuresJson = JSONArray(opt.features).toString(),
                        sortOrder = idx,
                        isPlan = prod.modality == CommercialModality.PLANS || opt.isPlan,
                        costText = opt.costText,
                        commissionText = opt.commissionText,
                        legacyProviderId = opt.legacyProviderId
                    )
                }
                val pp = prod.providerPrices.map {
                    ProviderPriceEntity(prod.id, it.providerId, it.providerName, it.price, it.costText, it.commissionText)
                }
                val imgs = prod.images.mapIndexed { idx, img ->
                    ProductImageEntity(
                        id = img.id.ifBlank { "${prod.id}_img_$idx" },
                        productId = prod.id,
                        relativePath = img.relativePath,
                        linkedOptionId = img.linkedOptionId,
                        sortOrder = idx
                    )
                }
                val tags = prod.tags.distinct().mapIndexed { idx, tag ->
                    ProductTagEntity(prod.id, tag, idx)
                }

                dao.upsertProduct(entity)
                dao.deleteOptionsForProduct(prod.id)
                if (opts.isNotEmpty()) dao.insertOptions(opts)
                dao.deleteProviderPricesForProduct(prod.id)
                if (pp.isNotEmpty()) dao.insertProviderPrices(pp)
                dao.deleteImagesForProduct(prod.id)
                if (imgs.isNotEmpty()) dao.insertImages(imgs)
                dao.deleteTagsForProduct(prod.id)
                if (tags.isNotEmpty()) dao.insertTags(tags)

                if (mode == ZipImportMode.MERGE) {
                    dao.deleteFtsForProduct(prod.id)
                }
                ftsBatch.add(
                    ProductFtsEntity(
                        productId = prod.id,
                        name = entity.name,
                        description = entity.description,
                        groupName = entity.groupId?.let { groupNameMap[it] } ?: prod.groupName.orEmpty(),
                        tagsText = tags.joinToString(" ") { it.tag }
                    )
                )
            }
            if (ftsBatch.isNotEmpty()) {
                dao.insertFtsEntries(ftsBatch)
            }
            added to updated
        }
    }

    private fun mapProduct(
        entity: ProductEntity,
        groupName: String?,
        options: List<ProductOptionEntity>,
        prices: List<ProviderPriceEntity>,
        images: List<ProductImageEntity>,
        tags: List<ProductTagEntity>
    ): Product = Product(
        id = entity.id,
        name = entity.name,
        description = entity.description,
        condition = ProductCondition.fromCode(entity.conditionCode),
        modality = CommercialModality.fromCode(entity.modalityCode),
        primaryPrice = entity.primaryPrice,
        currency = entity.currency,
        availability = AvailabilityStatus.fromCode(entity.availabilityCode),
        groupId = entity.groupId,
        groupName = groupName,
        providerIds = parseJsonStringList(entity.providerIdsJson),
        providerPrices = prices.map { ProviderPrice(it.providerId, it.providerName, it.price, it.costText, it.commissionText) },
        options = options.sortedBy { it.sortOrder }.map {
            ProductOption(
                id = it.id,
                productId = it.productId,
                name = it.name,
                price = it.price,
                stock = it.stock,
                features = parseJsonStringList(it.featuresJson),
                sortOrder = it.sortOrder,
                isPlan = it.isPlan,
                costText = it.costText,
                commissionText = it.commissionText,
                legacyProviderId = it.legacyProviderId
            )
        },
        tags = tags.sortedBy { it.sortOrder }.map { it.tag },
        images = images.sortedBy { it.sortOrder }.map {
            ProductImage(it.id, it.productId, it.relativePath, it.linkedOptionId, it.sortOrder)
        },
        detectedColorHex = entity.detectedColorHex,
        detectedColorName = entity.detectedColorName,
        sortOrder = entity.sortOrder,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
        revision = entity.revision,
        colorIds = parseJsonStringList(entity.colorIdsJson),
        legacyMetaJson = entity.legacyMetaJson
    )

    private fun parseJsonStringList(raw: String): List<String> = runCatching {
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
    }.getOrDefault(emptyList())
}
