package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AppDatabase
import com.example.data.local.CatalogDao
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
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    val groupsFlow: Flow<List<CatalogGroup>> = dao.observeGroups().map { list ->
        list.map { CatalogGroup(it.id, it.name, it.sortOrder, it.parentId) }
    }

    val providersFlow: Flow<List<CatalogProvider>> = dao.observeProviders().map { list ->
        list.map { CatalogProvider(it.id, it.name, it.contactNote, it.sortOrder) }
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
                summaryText = it.summaryText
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
        dao.getAllGroups().map { CatalogGroup(it.id, it.name, it.sortOrder, it.parentId) }
    }

    suspend fun getAllProvidersSnapshot(): List<CatalogProvider> = withContext(ioDispatcher) {
        dao.getAllProviders().map { CatalogProvider(it.id, it.name, it.contactNote, it.sortOrder) }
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

    suspend fun saveProduct(product: Product) = withContext(ioDispatcher) {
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
            updatedAt = System.currentTimeMillis()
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
                isPlan = product.modality == CommercialModality.PLANS || opt.isPlan
            )
        }
        val priceEntities = product.providerPrices.map { pp ->
            ProviderPriceEntity(
                productId = product.id,
                providerId = pp.providerId,
                providerName = pp.providerName,
                price = pp.price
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
        dao.deleteProductGraph(productId)
    }

    suspend fun addOrUpdateGroup(
        name: String,
        existingId: String? = null,
        parentId: String? = null
    ): CatalogGroup =
        withContext(ioDispatcher) {
            val clean = name.trim()
            val groups = dao.getAllGroups()
            val id = existingId ?: MarkdownManifestParser.slugify(clean)
            val existing = groups.firstOrNull { it.id == id }
            val resolvedParent = parentId?.takeIf { it != id && groups.any { g -> g.id == it } }
                ?: existing?.parentId?.takeIf { it != id && groups.any { g -> g.id == it } }
            val siblings = groups.filter { it.parentId == resolvedParent }
            val order = existing?.sortOrder ?: siblings.size
            val entity = GroupEntity(id, clean, order, resolvedParent)
            dao.upsertGroups(listOf(entity))
            CatalogGroup(entity.id, entity.name, entity.sortOrder, entity.parentId)
        }

    suspend fun reorderGroups(orderedGroups: List<CatalogGroup>) = withContext(ioDispatcher) {
        dao.upsertGroups(orderedGroups.mapIndexed { idx, g -> GroupEntity(g.id, g.name, idx, g.parentId) })
    }

    suspend fun deleteGroup(id: String) = withContext(ioDispatcher) {
        database.withTransaction {
            dao.promoteChildGroupsToRoot(id)
            dao.deleteGroupById(id)
        }
    }

    suspend fun addOrUpdateProvider(name: String, note: String = "", existingId: String? = null): CatalogProvider =
        withContext(ioDispatcher) {
            val clean = name.trim()
            val providers = dao.getAllProviders()
            val id = existingId ?: MarkdownManifestParser.slugify(clean)
            val order = providers.firstOrNull { it.id == id }?.sortOrder ?: providers.size
            val entity = ProviderEntity(id, clean, note.trim(), order)
            dao.upsertProviders(listOf(entity))
            CatalogProvider(entity.id, entity.name, entity.contactNote, entity.sortOrder)
        }

    suspend fun deleteProvider(id: String) = withContext(ioDispatcher) {
        dao.deleteProviderById(id)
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
                summaryText = record.summaryText
            )
        )
    }

    suspend fun deleteMuseHistory(id: String) = withContext(ioDispatcher) {
        dao.deleteMuseHistoryById(id)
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
                        GroupEntity(it.id, it.name, it.sortOrder, safeParent)
                    }
                )
            }
            if (providers.isNotEmpty()) {
                dao.upsertProviders(providers.map { ProviderEntity(it.id, it.name, it.contactNote, it.sortOrder) })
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
                    updatedAt = prod.updatedAt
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
                        isPlan = prod.modality == CommercialModality.PLANS || opt.isPlan
                    )
                }
                val pp = prod.providerPrices.map {
                    ProviderPriceEntity(prod.id, it.providerId, it.providerName, it.price)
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
        providerPrices = prices.map { ProviderPrice(it.providerId, it.providerName, it.price) },
        options = options.sortedBy { it.sortOrder }.map {
            ProductOption(
                id = it.id,
                productId = it.productId,
                name = it.name,
                price = it.price,
                stock = it.stock,
                features = parseJsonStringList(it.featuresJson),
                sortOrder = it.sortOrder,
                isPlan = it.isPlan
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
        updatedAt = entity.updatedAt
    )

    private fun parseJsonStringList(raw: String): List<String> = runCatching {
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
    }.getOrDefault(emptyList())
}
