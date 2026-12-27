package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface CatalogDao {

    @Query("SELECT * FROM groups ORDER BY sortOrder ASC, name COLLATE NOCASE ASC")
    fun observeGroups(): Flow<List<GroupEntity>>

    @Query("SELECT * FROM groups ORDER BY sortOrder ASC, name COLLATE NOCASE ASC")
    suspend fun getAllGroups(): List<GroupEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGroups(groups: List<GroupEntity>)

    @Query("DELETE FROM groups WHERE id = :id")
    suspend fun deleteGroupById(id: String)

    @Query("UPDATE groups SET parentId = NULL WHERE parentId = :parentId")
    suspend fun promoteChildGroupsToRoot(parentId: String)

    @Query("DELETE FROM groups")
    suspend fun clearGroups()

    @Query("SELECT * FROM providers ORDER BY sortOrder ASC, name COLLATE NOCASE ASC")
    fun observeProviders(): Flow<List<ProviderEntity>>

    @Query("SELECT * FROM providers ORDER BY sortOrder ASC, name COLLATE NOCASE ASC")
    suspend fun getAllProviders(): List<ProviderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProviders(providers: List<ProviderEntity>)

    @Query("DELETE FROM providers WHERE id = :id")
    suspend fun deleteProviderById(id: String)

    @Query("DELETE FROM providers")
    suspend fun clearProviders()

    @Query("SELECT * FROM products ORDER BY sortOrder ASC, updatedAt DESC")
    fun observeProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products ORDER BY sortOrder ASC, updatedAt DESC")
    suspend fun getAllProducts(): List<ProductEntity>

    @Query("SELECT id FROM products")
    suspend fun getAllProductIds(): List<String>

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getProductById(id: String): ProductEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProduct(product: ProductEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProducts(products: List<ProductEntity>)

    @Query("DELETE FROM products WHERE id = :id")
    suspend fun deleteProductById(id: String)

    @Query("DELETE FROM products")
    suspend fun clearProducts()

    @Query("SELECT * FROM product_options ORDER BY sortOrder ASC")
    fun observeAllOptions(): Flow<List<ProductOptionEntity>>

    @Query("SELECT * FROM product_options ORDER BY sortOrder ASC")
    suspend fun getAllOptions(): List<ProductOptionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOptions(options: List<ProductOptionEntity>)

    @Query("DELETE FROM product_options WHERE productId = :productId")
    suspend fun deleteOptionsForProduct(productId: String)

    @Query("SELECT * FROM product_provider_prices")
    fun observeAllProviderPrices(): Flow<List<ProviderPriceEntity>>

    @Query("SELECT * FROM product_provider_prices")
    suspend fun getAllProviderPrices(): List<ProviderPriceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProviderPrices(prices: List<ProviderPriceEntity>)

    @Query("DELETE FROM product_provider_prices WHERE productId = :productId")
    suspend fun deleteProviderPricesForProduct(productId: String)

    @Query("SELECT * FROM product_images ORDER BY sortOrder ASC")
    fun observeAllImages(): Flow<List<ProductImageEntity>>

    @Query("SELECT * FROM product_images ORDER BY sortOrder ASC")
    suspend fun getAllImages(): List<ProductImageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertImages(images: List<ProductImageEntity>)

    @Query("DELETE FROM product_images WHERE productId = :productId")
    suspend fun deleteImagesForProduct(productId: String)

    @Query("SELECT * FROM product_tags ORDER BY sortOrder ASC")
    fun observeAllTags(): Flow<List<ProductTagEntity>>

    @Query("SELECT * FROM product_tags ORDER BY sortOrder ASC")
    suspend fun getAllTags(): List<ProductTagEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTags(tags: List<ProductTagEntity>)

    @Query("DELETE FROM product_tags WHERE productId = :productId")
    suspend fun deleteTagsForProduct(productId: String)

    @Query("DELETE FROM products_fts WHERE productId = :productId")
    suspend fun deleteFtsForProduct(productId: String)

    @Query("DELETE FROM products_fts")
    suspend fun clearFts()

    @Insert
    suspend fun insertFtsEntries(entries: List<ProductFtsEntity>)

    @Query("SELECT productId FROM products_fts WHERE products_fts MATCH :matchQuery")
    suspend fun searchProductIdsFts(matchQuery: String): List<String>

    @Query("SELECT * FROM muse_history ORDER BY createdAt DESC")
    fun observeMuseHistory(): Flow<List<MuseHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMuseHistory(record: MuseHistoryEntity)

    @Query("DELETE FROM muse_history WHERE id = :id")
    suspend fun deleteMuseHistoryById(id: String)

    @Query("UPDATE muse_history SET deliveredAt = :deliveredAt WHERE id = :id")
    suspend fun setMuseDeliveredAt(id: String, deliveredAt: Long?)

    @Query("UPDATE muse_history SET isArchived = :archived WHERE id = :id")
    suspend fun setMuseArchived(id: String, archived: Boolean)

    @Query("UPDATE products SET sortOrder = :sortOrder WHERE id = :id")
    suspend fun updateProductSortOrder(id: String, sortOrder: Int)

    @Query("SELECT COUNT(*) FROM products_fts")
    suspend fun getFtsRowCount(): Int

    @Query("SELECT * FROM color_cache WHERE signature = :signature LIMIT 1")
    suspend fun getColorCache(signature: String): ColorCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertColorCache(entry: ColorCacheEntity)

    @Query("DELETE FROM color_cache")
    suspend fun clearColorCache()

    @Query("SELECT productId FROM daily_suggestion_history WHERE dateKey >= :sinceDateKey AND dateKey < :beforeDateKey")
    suspend fun getSuggestedProductIdsBetween(sinceDateKey: String, beforeDateKey: String): List<String>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDailySuggestions(entries: List<DailySuggestionHistoryEntity>)

    @Query("DELETE FROM daily_suggestion_history WHERE dateKey < :cutoffDateKey")
    suspend fun pruneDailySuggestionsBefore(cutoffDateKey: String)

    @Transaction
    suspend fun saveProductGraph(
        product: ProductEntity,
        options: List<ProductOptionEntity>,
        providerPrices: List<ProviderPriceEntity>,
        images: List<ProductImageEntity>,
        tags: List<ProductTagEntity>,
        groupName: String
    ) {
        upsertProduct(product)
        deleteOptionsForProduct(product.id)
        if (options.isNotEmpty()) insertOptions(options)
        deleteProviderPricesForProduct(product.id)
        if (providerPrices.isNotEmpty()) insertProviderPrices(providerPrices)
        deleteImagesForProduct(product.id)
        if (images.isNotEmpty()) insertImages(images)
        deleteTagsForProduct(product.id)
        if (tags.isNotEmpty()) insertTags(tags)
        deleteFtsForProduct(product.id)
        insertFtsEntries(
            listOf(
                ProductFtsEntity(
                    productId = product.id,
                    name = product.name,
                    description = product.description,
                    groupName = groupName,
                    tagsText = tags.joinToString(" ") { it.tag }
                )
            )
        )
    }

    @Transaction
    suspend fun deleteProductGraph(productId: String) {
        deleteProductById(productId)
        deleteFtsForProduct(productId)
    }
}
