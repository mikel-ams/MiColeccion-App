package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "groups")
data class GroupEntity(
    @PrimaryKey val id: String,
    val name: String,
    val sortOrder: Int = 0,
    val parentId: String? = null
)

@Entity(tableName = "providers")
data class ProviderEntity(
    @PrimaryKey val id: String,
    val name: String,
    val contactNote: String = "",
    val sortOrder: Int = 0
)

@Entity(
    tableName = "products",
    indices = [
        Index("groupId"),
        Index("conditionCode"),
        Index("availabilityCode"),
        Index("updatedAt")
    ]
)
data class ProductEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String = "",
    val conditionCode: String = "new",
    val modalityCode: String = "single",
    val primaryPrice: Double? = null,
    val currency: String = "USD",
    val availabilityCode: String = "available",
    val groupId: String? = null,
    val providerIdsJson: String = "[]",
    val detectedColorHex: String? = null,
    val detectedColorName: String? = null,
    val sortOrder: Int = 0,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

@Entity(
    tableName = "product_options",
    foreignKeys = [
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["productId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("productId")]
)
data class ProductOptionEntity(
    @PrimaryKey val id: String,
    val productId: String,
    val name: String,
    val price: Double,
    val stock: Int? = null,
    val featuresJson: String = "[]",
    val sortOrder: Int = 0,
    val isPlan: Boolean = false
)

@Entity(
    tableName = "product_provider_prices",
    primaryKeys = ["productId", "providerId"],
    foreignKeys = [
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["productId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("productId"), Index("providerId")]
)
data class ProviderPriceEntity(
    val productId: String,
    val providerId: String,
    val providerName: String,
    val price: Double
)

@Entity(
    tableName = "product_images",
    foreignKeys = [
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["productId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("productId")]
)
data class ProductImageEntity(
    @PrimaryKey val id: String,
    val productId: String,
    val relativePath: String,
    val linkedOptionId: String? = null,
    val sortOrder: Int = 0
)

@Entity(
    tableName = "product_tags",
    primaryKeys = ["productId", "tag"],
    foreignKeys = [
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["productId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("productId")]
)
data class ProductTagEntity(
    val productId: String,
    val tag: String,
    val sortOrder: Int = 0
)

@Entity(tableName = "muse_history")
data class MuseHistoryEntity(
    @PrimaryKey val id: String,
    val fileName: String,
    val createdAt: Long,
    val itemCount: Int,
    val selectedProductIdsJson: String,
    val selectedOptionIdsJson: String,
    val summaryText: String
)

@Fts4
@Entity(tableName = "products_fts")
data class ProductFtsEntity(
    @ColumnInfo(name = "productId") val productId: String,
    val name: String,
    val description: String,
    val groupName: String,
    val tagsText: String
)
