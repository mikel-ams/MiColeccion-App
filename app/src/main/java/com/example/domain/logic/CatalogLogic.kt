package com.example.domain.logic

import com.example.domain.model.AvailabilityStatus
import com.example.domain.model.CatalogFilter
import com.example.domain.model.CatalogGroup
import com.example.domain.model.CommercialModality
import com.example.domain.model.DailySuggestion
import com.example.domain.model.Product
import com.example.domain.model.ProductCondition
import com.example.domain.model.ProductOption
import com.example.domain.model.SortOption
import java.text.NumberFormat
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.math.abs

object PriceFormatter {
    fun format(price: Double?, currency: String = "USD", prefixFrom: Boolean = false): String {
        if (price == null || !price.isFinite() || price <= 0.0) return "Sin precio"
        val nf = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = if (price % 1.0 == 0.0) 0 else 2
            maximumFractionDigits = 2
        }
        val formatted = "${nf.format(price)} ${currency.uppercase(Locale.US)}"
        return if (prefixFrom) "Desde $formatted" else formatted
    }

    fun parsePositiveDouble(raw: String): Double? {
        val cleaned = raw.trim()
            .replace(" ", "")
            .replace(",", ".")
        if (cleaned.isEmpty()) return null
        val value = cleaned.toDoubleOrNull() ?: return null
        return if (value.isFinite() && value > 0.0 && value < 1_000_000_000.0) value else null
    }
}

object CommercialRules {
    /**
     * Validates that a product satisfies the business rules:
     * - Non-blank name.
     * - Primary price is mandatory until at least one valid variant/plan exists.
     */
    fun validateProductForSave(
        name: String,
        modality: CommercialModality,
        primaryPriceText: String,
        options: List<ProductOption>
    ): String? {
        if (name.isBlank()) return "El nombre del producto es obligatorio."
        val primaryPrice = PriceFormatter.parsePositiveDouble(primaryPriceText)
        val validOptions = options.filter { it.name.isNotBlank() && it.price.isFinite() && it.price > 0.0 }

        return when (modality) {
            CommercialModality.SINGLE_PRICE -> {
                if (primaryPrice == null) "Ingresa un precio principal válido mayor que 0."
                else null
            }
            CommercialModality.VARIANTS -> {
                if (validOptions.isEmpty() && primaryPrice == null) {
                    "Agrega al menos una variante válida o mantén un precio principal."
                } else null
            }
            CommercialModality.PLANS -> {
                if (validOptions.isEmpty() && primaryPrice == null) {
                    "Agrega al menos un plan o perfil válido o mantén un precio principal."
                } else null
            }
        }
    }

    fun shouldShowProviderPrices(modality: CommercialModality): Boolean =
        modality == CommercialModality.SINGLE_PRICE
}

object CatalogSorter {
    fun filterAndSort(products: List<Product>, filter: CatalogFilter): List<Product> {
        val q = filter.query.trim().lowercase(Locale.ROOT)
        val filtered = products.filter { product ->
            val matchesQuery = q.isEmpty() ||
                product.name.lowercase(Locale.ROOT).contains(q) ||
                product.description.lowercase(Locale.ROOT).contains(q) ||
                (product.groupName?.lowercase(Locale.ROOT)?.contains(q) == true) ||
                product.tags.any { it.lowercase(Locale.ROOT).contains(q) } ||
                product.options.any { it.name.lowercase(Locale.ROOT).contains(q) }

            val matchesGroup = filter.groupId == null || product.groupId == filter.groupId
            val matchesProvider = filter.providerId == null || product.providerIds.contains(filter.providerId)
            val matchesAvailability = filter.availability == null || product.availability == filter.availability
            val matchesModality = filter.modality == null || product.modality == filter.modality
            val matchesColor = filter.colorName == null ||
                product.detectedColorName.equals(filter.colorName, ignoreCase = true)

            matchesQuery && matchesGroup && matchesProvider && matchesAvailability && matchesModality && matchesColor
        }

        return sortProducts(filtered, filter.sortOption)
    }

    fun sortProducts(products: List<Product>, sortOption: SortOption): List<Product> = when (sortOption) {
        SortOption.MANUAL -> products.sortedWith(compareBy<Product> { it.sortOrder }.thenByDescending { it.updatedAt })
        SortOption.UPDATED_DESC -> products.sortedByDescending { it.updatedAt }
        SortOption.NAME_ASC -> products.sortedBy { it.name.lowercase(Locale.ROOT) }
        SortOption.PRICE_ASC -> products.sortedWith(compareBy<Product> { it.displayPrice ?: Double.MAX_VALUE }.thenBy { it.name })
        SortOption.PRICE_DESC -> products.sortedWith(compareByDescending<Product> { it.displayPrice ?: -1.0 }.thenBy { it.name })
        SortOption.AVAILABILITY -> products.sortedWith(
            compareBy<Product> {
                when (it.availability) {
                    AvailabilityStatus.AVAILABLE -> 0
                    AvailabilityStatus.ON_ORDER -> 1
                    AvailabilityStatus.OUT_OF_STOCK -> 2
                }
            }.thenByDescending { it.updatedAt }
        )
    }

    fun sortGroups(groups: List<CatalogGroup>): List<CatalogGroup> =
        groups.sortedWith(compareBy<CatalogGroup> { it.sortOrder }.thenBy { it.name.lowercase(Locale.ROOT) })
}

/**
 * Deterministic daily suggestions engine (Compose port of daily-suggestions.js).
 * Uses `America/Havana` calendar days and penalizes products suggested on recent days.
 */
object DailySuggestionsEngine {
    val HAVANA_ZONE: ZoneId = ZoneId.of("America/Havana")

    fun suggestForDate(
        products: List<Product>,
        date: LocalDate = LocalDate.now(HAVANA_ZONE),
        maxItems: Int = 3,
        recentlyShownIds: Set<String> = emptySet()
    ): List<DailySuggestion> {
        if (products.isEmpty() || maxItems <= 0) return emptyList()
        val eligible = products.filter { it.availability != AvailabilityStatus.OUT_OF_STOCK }
            .ifEmpty { products }

        val seed = date.toEpochDay() * 31L
        val ranked = eligible.sortedByDescending { product ->
            val hashScore = abs((product.id.hashCode().toLong() * 1103515245L + seed) % 1000L)
            val imageBonus = if (product.coverImagePath != null) 250L else 0L
            val variantBonus = if (product.options.isNotEmpty()) 120L else 0L
            val availableBonus = if (product.availability == AvailabilityStatus.AVAILABLE) 180L else 40L
            val repeatPenalty = if (product.id in recentlyShownIds) -900L else 0L
            hashScore + imageBonus + variantBonus + availableBonus + repeatPenalty
        }

        return ranked.take(maxItems).mapIndexed { idx, product ->
            val reason = when {
                product.condition == ProductCondition.NEW && product.options.size >= 2 -> "Nuevo con ${product.options.size} opciones"
                product.condition == ProductCondition.USED -> "Oportunidad 2da mano"
                product.coverImagePath != null && idx == 0 -> "Destacado visual del día"
                product.availability == AvailabilityStatus.AVAILABLE -> "Listo para compartir hoy"
                else -> "Selección curada del día"
            }
            DailySuggestion(product = product, reason = reason)
        }
    }
}
