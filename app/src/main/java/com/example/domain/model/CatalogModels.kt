package com.example.domain.model

import androidx.compose.runtime.Immutable

enum class ProductCondition(val code: String, val label: String) {
    NEW("new", "Nuevo"),
    USED("used", "2da Mano");

    companion object {
        fun fromCode(raw: String?): ProductCondition = when (raw?.trim()?.lowercase()) {
            "used", "usado", "2da mano", "2da_mano", "segunda mano", "second_hand" -> USED
            else -> NEW
        }
    }
}

enum class CommercialModality(val code: String, val label: String) {
    SINGLE_PRICE("single", "Precio único"),
    VARIANTS("variants", "Variantes"),
    PLANS("plans", "Planes / Perfiles");

    companion object {
        fun fromCode(raw: String?): CommercialModality = when (raw?.trim()?.lowercase()) {
            "variants", "variantes" -> VARIANTS
            "plans", "planes", "perfiles", "service_plans" -> PLANS
            else -> SINGLE_PRICE
        }
    }
}

enum class AvailabilityStatus(val code: String, val label: String) {
    AVAILABLE("available", "Disponible"),
    OUT_OF_STOCK("out_of_stock", "Agotado"),
    ON_ORDER("on_order", "Bajo pedido");

    companion object {
        fun fromCode(raw: String?): AvailabilityStatus = when (raw?.trim()?.lowercase()) {
            "out_of_stock", "agotado", "sin stock", "unavailable" -> OUT_OF_STOCK
            "on_order", "bajo pedido", "encargo", "preorder" -> ON_ORDER
            else -> AVAILABLE
        }
    }
}

enum class SortOption(val label: String) {
    MANUAL("Orden manual"),
    UPDATED_DESC("Recientes"),
    NAME_ASC("Nombre A–Z"),
    PRICE_ASC("Menor precio"),
    PRICE_DESC("Mayor precio"),
    AVAILABILITY("Disponibilidad")
}

enum class CatalogViewMode(val label: String) {
    GRID("Cuadrícula"),
    LIST("Lista"),
    COMPACT("Compacto");

    fun next(): CatalogViewMode = when (this) {
        GRID -> LIST
        LIST -> COMPACT
        COMPACT -> GRID
    }
}

@Immutable
data class ProductOption(
    val id: String,
    val productId: String,
    val name: String,
    val price: Double,
    val stock: Int? = null,
    val features: List<String> = emptyList(),
    val sortOrder: Int = 0,
    val isPlan: Boolean = false,
    val costText: String = "",
    val commissionText: String = "",
    val legacyProviderId: String? = null
)

@Immutable
data class ProviderPrice(
    val providerId: String,
    val providerName: String,
    val price: Double,
    val costText: String = "",
    val commissionText: String = ""
)

@Immutable
data class ProductImage(
    val id: String,
    val productId: String,
    val relativePath: String,
    val linkedOptionId: String? = null,
    val sortOrder: Int = 0
)

@Immutable
data class CatalogGroup(
    val id: String,
    val name: String,
    val sortOrder: Int = 0,
    val parentId: String? = null,
    val iconName: String = "Folder"
)

@Immutable
data class CatalogProvider(
    val id: String,
    val name: String,
    val contactNote: String = "",
    val sortOrder: Int = 0,
    val iconName: String = "Store",
    val accentHex: String? = null
)

@Immutable
data class Product(
    val id: String,
    val name: String,
    val description: String = "",
    val condition: ProductCondition = ProductCondition.NEW,
    val modality: CommercialModality = CommercialModality.SINGLE_PRICE,
    val primaryPrice: Double? = null,
    val currency: String = "USD",
    val availability: AvailabilityStatus = AvailabilityStatus.AVAILABLE,
    val groupId: String? = null,
    val groupName: String? = null,
    val providerIds: List<String> = emptyList(),
    val providerPrices: List<ProviderPrice> = emptyList(),
    val options: List<ProductOption> = emptyList(),
    val tags: List<String> = emptyList(),
    val images: List<ProductImage> = emptyList(),
    val detectedColorHex: String? = null,
    val detectedColorName: String? = null,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val revision: Int = 0,
    val colorIds: List<String> = emptyList(),
    val legacyMetaJson: String = ""
) {
    /**
     * Effective display price for listings (never reveals internal margins/profits).
     */
    val displayPrice: Double?
        get() = when (modality) {
            CommercialModality.SINGLE_PRICE -> (providerPrices.map { it.price } + listOfNotNull(primaryPrice)).filter { it.isFinite() && it > 0 }.maxOrNull()
            CommercialModality.VARIANTS, CommercialModality.PLANS -> {
                options.filter { it.price > 0.0 && it.stock != 0 }.minOfOrNull { it.price } ?: options.filter { it.price > 0.0 }.minOfOrNull { it.price } ?: primaryPrice
            }
        }

    val hasMultiplePrices: Boolean
        get() = modality != CommercialModality.SINGLE_PRICE &&
            options.size > 1

    val catalogColorNames: List<String>
        get() {
            val stored = runCatching { org.json.JSONObject(legacyMetaJson).optJSONObject("_androidColors") }.getOrNull()
            return (listOfNotNull(detectedColorName) + colorIds.map { stored?.optString(it)?.takeIf { n -> n.isNotBlank() } ?: it })
                .distinct()
        }

    val coverImagePath: String?
        get() = images.minByOrNull { it.sortOrder }?.relativePath
}

@Immutable
data class MuseExportRecord(
    val id: String,
    val fileName: String,
    val createdAt: Long,
    val itemCount: Int,
    val selectedProductIds: List<String>,
    val selectedOptionIds: List<String>,
    val summaryText: String,
    val deliveredAt: Long? = null,
    val isArchived: Boolean = false
) {
    val isDelivered: Boolean get() = deliveredAt != null
}

@Immutable
data class CatalogDiagnostics(
    val productCount: Int = 0,
    val imageRefCount: Int = 0,
    val groupCount: Int = 0,
    val providerCount: Int = 0,
    val ftsRowCount: Int = 0,
    val mediaFileCount: Int = 0,
    val mediaDiskBytes: Long = 0L,
    val cacheDiskBytes: Long = 0L,
    val orphanMediaCount: Int = 0
)

object CatalogLimits {
    const val MAX_MUSE_PRODUCTS = 200
}

@Immutable
data class CatalogFilter(
    val query: String = "",
    val groupId: String? = null,
    val providerId: String? = null,
    val availability: AvailabilityStatus? = null,
    val modality: CommercialModality? = null,
    val colorName: String? = null,
    val sortOption: SortOption = SortOption.UPDATED_DESC
)

enum class ZipImportMode {
    MERGE,
    REPLACE
}

@Immutable
data class ZipInspectionSummary(
    val sourceName: String,
    val hasManifest: Boolean,
    val productCount: Int,
    val imageCount: Int,
    val groupCount: Int,
    val providerCount: Int,
    val warnings: List<String> = emptyList(),
    val totalEntries: Int = 0
)

@Immutable
data class ZipImportReport(
    val importedProducts: Int,
    val updatedProducts: Int,
    val importedImages: Int,
    val importedGroups: Int,
    val importedProviders: Int,
    val warnings: List<String> = emptyList(),
    val mode: ZipImportMode
)

@Immutable
data class DailySuggestion(
    val product: Product,
    val reason: String
)

@Immutable
data class EditorDraft(
    val productId: String?,
    val name: String,
    val description: String,
    val condition: ProductCondition,
    val modality: CommercialModality,
    val primaryPriceText: String,
    val currency: String,
    val availability: AvailabilityStatus,
    val groupId: String?,
    val selectedProviderIds: List<String>,
    val providerPriceTexts: Map<String, String>,
    val options: List<ProductOption>,
    val tags: List<String>,
    val imagePaths: List<String>,
    val detectedColorHex: String?,
    val detectedColorName: String?,
    val savedAt: Long = System.currentTimeMillis(),
    val providerCostTexts: Map<String, String>? = null,
    val providerCommissionTexts: Map<String, String>? = null
)
