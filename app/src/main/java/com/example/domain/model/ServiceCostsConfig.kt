package com.example.domain.model

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.Normalizer
import java.util.Locale

/**
 * Stores manual cost prices per subscription service so the Servicios overview can
 * compute real net profit (client price - service cost) without hardcoding estimates.
 *
 * Persisted both in DataStore (PreferencesRepository) and mirrored as a readable JSON file
 * (`service_costs.json`) inside the app's private files directory so future catalog lists
 * can be dropped in cleanly.
 */
data class ServiceCostEntry(
    val serviceName: String,
    val costUsd: Double
) {
    val normalizedKey: String
        get() = normalizeServiceKey(serviceName)
}

/**
 * Stores an explicit user-confirmed link between a subscription service name (from Google Sheets
 * or newly created client) and a catalog [Product] inside the Cuentas or Streaming groups
 * (or any of their subgroups), kept separate from cost entries so linking never fabricates a
 * fake $0.00 provider cost.
 */
data class ServiceProductLink(
    val serviceName: String,
    val productId: String,
    val overridePriceUsd: Double? = null
) {
    val normalizedKey: String
        get() = normalizeServiceKey(serviceName)
}

data class ServiceConfigSnapshot(
    val costs: List<ServiceCostEntry> = emptyList(),
    val links: List<ServiceProductLink> = emptyList()
)

data class EligibleServiceProduct(
    val product: Product,
    val groupPath: String
) {
    val normalizedName: String
        get() = normalizeServiceKey(product.name)
}

data class ResolvedServiceMatch(
    val item: EligibleServiceProduct,
    val isManualLink: Boolean,
    val effectivePriceUsd: Double?
)

data class ServiceProfitSummary(
    val totalClientsCount: Int,
    val totalRevenueUsd: Double?,
    val totalRevenueCup: Double?,
    val matchedCostClientsCount: Int,
    val totalCostUsd: Double?,
    val totalProfitUsd: Double?,
    val totalProfitCup: Double?,
    val missingServices: List<String>
) {
    val hasAnyConfiguredProfit: Boolean
        get() = matchedCostClientsCount > 0 && totalProfitUsd != null
}

object ServiceCostDefaults {
    /**
     * Intentionally empty until the user supplies the full provider cost table.
     * Costs are added/edited manually inside the app and persisted locally.
     */
    val initialCosts: List<ServiceCostEntry> = emptyList()
}

fun normalizeServiceKey(raw: String): String {
    val decomposed = Normalizer.normalize(raw.trim(), Normalizer.Form.NFD)
    val withoutMarks = decomposed.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
    return withoutMarks
        .lowercase(Locale.ROOT)
        .replace(Regex("\\s+"), " ")
        .trim()
}

object ServiceProductMatcher {
    private val ROOT_GROUP_PATTERN = Regex("\\b(cuentas?|streaming)\\b")

    /**
     * Resolves IDs for groups matching "Cuentas" or "Streaming" (case/accent-insensitive)
     * plus every recursive descendant subgroup via [CatalogGroup.parentId].
     */
    fun eligibleGroupIds(groups: List<CatalogGroup>): Set<String> {
        if (groups.isEmpty()) return emptySet()
        val childrenByParent = groups
            .filter { !it.parentId.isNullOrBlank() }
            .groupBy { it.parentId!!.trim() }

        val seeds = groups.filter { group ->
            val norm = normalizeServiceKey(group.name)
            ROOT_GROUP_PATTERN.containsMatchIn(norm)
        }
        if (seeds.isEmpty()) return emptySet()

        val visited = linkedSetOf<String>()
        val queue = ArrayDeque<String>()
        seeds.forEach { seed ->
            if (visited.add(seed.id)) queue.add(seed.id)
        }
        while (queue.isNotEmpty()) {
            val currentId = queue.removeFirst()
            val children = childrenByParent[currentId].orEmpty()
            children.forEach { child ->
                if (visited.add(child.id)) {
                    queue.add(child.id)
                }
            }
        }
        return visited
    }

    /**
     * Builds readable hierarchy path like "Streaming › Netflix" with cycle protection.
     */
    fun buildGroupPath(groupId: String?, groupsById: Map<String, CatalogGroup>): String {
        if (groupId.isNullOrBlank()) return ""
        val parts = mutableListOf<String>()
        val seen = mutableSetOf<String>()
        var curr = groupsById[groupId]
        while (curr != null && seen.add(curr.id)) {
            parts.add(curr.name.trim())
            val parentId = curr.parentId
            curr = if (!parentId.isNullOrBlank()) groupsById[parentId] else null
        }
        return parts.asReversed().filter { it.isNotBlank() }.joinToString(" › ")
    }

    fun eligibleProducts(
        products: List<Product>,
        groups: List<CatalogGroup>
    ): List<EligibleServiceProduct> {
        val allowedIds = eligibleGroupIds(groups)
        if (allowedIds.isEmpty()) return emptyList()
        val groupsById = groups.associateBy { it.id }

        return products
            .filter { product -> product.groupId != null && product.groupId in allowedIds }
            .map { product ->
                EligibleServiceProduct(
                    product = product,
                    groupPath = buildGroupPath(product.groupId, groupsById)
                        .ifBlank { product.groupName.orEmpty() }
                )
            }
            .sortedWith(
                compareBy<EligibleServiceProduct> { normalizeServiceKey(it.groupPath) }
                    .thenBy { normalizeServiceKey(it.product.name) }
            )
    }

    /**
     * Attempts automatic name match against eligible Cuentas/Streaming products.
     * Exact normalized matches win; otherwise longest meaningful containment match (>= 3 chars).
     */
    fun autoMatch(
        serviceName: String,
        eligible: List<EligibleServiceProduct>
    ): EligibleServiceProduct? {
        val query = normalizeServiceKey(serviceName)
        if (query.length < 2 || eligible.isEmpty()) return null

        val exact = eligible.filter { CatalogMonthlyProfit.serviceKey(it.product.name) == CatalogMonthlyProfit.serviceKey(serviceName) }
        if (exact.isNotEmpty()) return exact.singleOrNull()

        return eligible
            .filter { item ->
                val prodName = item.normalizedName
                prodName.length >= 3 && (query.contains(prodName) || (query.length >= 3 && prodName.contains(query)))
            }
            .maxByOrNull { item ->
                val prodName = item.normalizedName
                if (query.contains(prodName)) prodName.length else query.length
            }
    }

    /**
     * Resolves a service name to a product, prioritizing an explicit manual [ServiceProductLink]
     * over automatic name matching.
     */
    fun resolve(
        serviceName: String,
        links: List<ServiceProductLink>,
        eligible: List<EligibleServiceProduct>
    ): ResolvedServiceMatch? {
        val key = normalizeServiceKey(serviceName)
        if (key.isEmpty() || eligible.isEmpty()) return null

        val manual = links.firstOrNull { CatalogMonthlyProfit.serviceKey(it.serviceName) == CatalogMonthlyProfit.serviceKey(serviceName) }
        if (manual != null) {
            val found = eligible.firstOrNull { it.product.id == manual.productId }
            if (found != null) {
                val price = manual.overridePriceUsd?.takeIf { it.isFinite() && it > 0.0 }
                    ?: found.product.displayPrice?.takeIf { it.isFinite() && it > 0.0 }
                return ResolvedServiceMatch(
                    item = found,
                    isManualLink = true,
                    effectivePriceUsd = price
                )
            }
        }

        val auto = autoMatch(serviceName, eligible) ?: return null
        return ResolvedServiceMatch(
            item = auto,
            isManualLink = false,
            effectivePriceUsd = auto.product.displayPrice?.takeIf { it.isFinite() && it > 0.0 }
        )
    }
}

object ServiceCostCodec {
    private const val FILE_NAME = "service_costs.json"

    fun encode(
        entries: List<ServiceCostEntry>,
        links: List<ServiceProductLink> = emptyList()
    ): String {
        val cleaned = entries
            .filter { it.serviceName.isNotBlank() && it.costUsd.isFinite() && it.costUsd >= 0.0 }
            .distinctBy { it.normalizedKey }
            .sortedBy { it.normalizedKey }

        val arr = JSONArray()
        cleaned.forEach { entry ->
            arr.put(JSONObject().apply {
                put("service", entry.serviceName.trim())
                put("costUsd", entry.costUsd)
            })
        }

        val cleanedLinks = links
            .filter { it.serviceName.isNotBlank() && it.productId.isNotBlank() }
            .distinctBy { it.normalizedKey }
            .sortedBy { it.normalizedKey }

        val linksArr = JSONArray()
        cleanedLinks.forEach { link ->
            linksArr.put(JSONObject().apply {
                put("service", link.serviceName.trim())
                put("productId", link.productId.trim())
                link.overridePriceUsd?.takeIf { it.isFinite() && it > 0.0 }?.let {
                    put("overridePriceUsd", it)
                }
            })
        }

        return JSONObject().apply {
            put("version", 2)
            put("currency", "USD")
            put("services", arr)
            if (linksArr.length() > 0) {
                put("links", linksArr)
            }
        }.toString(2)
    }

    fun decode(rawJson: String): List<ServiceCostEntry> = decodeSnapshot(rawJson).costs

    fun decodeSnapshot(rawJson: String): ServiceConfigSnapshot {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return ServiceConfigSnapshot()
        return runCatching {
            val root = JSONObject(trimmed)
            val arr = root.optJSONArray("services")
            val costs = if (arr != null) {
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val name = obj.optString("service").trim()
                        val cost = obj.optDouble("costUsd", Double.NaN)
                        if (name.isNotBlank() && cost.isFinite() && cost >= 0.0 && cost < 100_000.0) {
                            add(ServiceCostEntry(serviceName = name, costUsd = cost))
                        }
                    }
                }.distinctBy { it.normalizedKey }
            } else {
                emptyList()
            }

            val linksArr = root.optJSONArray("links")
            val links = if (linksArr != null) {
                buildList {
                    for (i in 0 until linksArr.length()) {
                        val obj = linksArr.optJSONObject(i) ?: continue
                        val name = obj.optString("service").trim()
                        val productId = obj.optString("productId").trim()
                        val overridePrice = if (obj.has("overridePriceUsd") && !obj.isNull("overridePriceUsd")) {
                            obj.optDouble("overridePriceUsd", Double.NaN)
                                .takeIf { it.isFinite() && it > 0.0 && it < 1_000_000.0 }
                        } else {
                            null
                        }
                        if (name.isNotBlank() && productId.isNotBlank()) {
                            add(
                                ServiceProductLink(
                                    serviceName = name,
                                    productId = productId,
                                    overridePriceUsd = overridePrice
                                )
                            )
                        }
                    }
                }.distinctBy { it.normalizedKey }
            } else {
                emptyList()
            }

            ServiceConfigSnapshot(costs = costs, links = links)
        }.getOrDefault(ServiceConfigSnapshot())
    }

    fun writeToAppFolder(
        context: Context,
        entries: List<ServiceCostEntry>,
        links: List<ServiceProductLink> = emptyList()
    ): File? =
        runCatching {
            val file = File(context.applicationContext.filesDir, FILE_NAME)
            file.writeText(encode(entries, links))
            file
        }.getOrNull()

    fun readFromAppFolder(context: Context): List<ServiceCostEntry> =
        readSnapshotFromAppFolder(context).costs

    fun readSnapshotFromAppFolder(context: Context): ServiceConfigSnapshot =
        runCatching {
            val file = File(context.applicationContext.filesDir, FILE_NAME)
            if (!file.exists()) return ServiceConfigSnapshot()
            decodeSnapshot(file.readText())
        }.getOrDefault(ServiceConfigSnapshot())

    fun filePathHint(context: Context): String =
        File(context.applicationContext.filesDir, FILE_NAME).name
}

object ServiceProfitCalculator {
    fun summarize(
        entries: List<SubscriptionEntry>,
        serviceCosts: List<ServiceCostEntry>,
        baseRateCup: Double?,
        clientSurchargeCup: Double = SubscriptionPricing.DEFAULT_CLIENT_SURCHARGE_CUP
    ): ServiceProfitSummary {
        val activeClients = entries.filter { it.kind == SubscriptionKind.CLIENT }
        val costMap = serviceCosts.associateBy { it.normalizedKey }

        var revenueUsd = 0.0
        var hasRevenue = false
        var matchedCount = 0
        var matchedCostUsd = 0.0
        var matchedProfitUsd = 0.0
        val missingSet = linkedMapOf<String, String>()

        activeClients.forEach { entry ->
            val priceUsd = entry.amountUsd?.takeIf { it.isFinite() && it > 0.0 }
            if (priceUsd != null) {
                revenueUsd += priceUsd
                hasRevenue = true
            }
            val rawService = entry.service.trim()
            if (rawService.isEmpty()) return@forEach

            val key = normalizeServiceKey(rawService)
            val matchedCost = costMap[key] ?: serviceCosts.firstOrNull { cost ->
                cost.normalizedKey.isNotBlank() &&
                    (key.contains(cost.normalizedKey) || cost.normalizedKey.contains(key))
            }

            if (matchedCost != null && priceUsd != null) {
                val months = entry.durationMonths?.takeIf { it > 0 } ?: 1
                val totalEntryCost = matchedCost.costUsd * months
                matchedCount += 1
                matchedCostUsd += totalEntryCost
                matchedProfitUsd += (priceUsd - totalEntryCost)
            } else if (matchedCost == null) {
                missingSet.putIfAbsent(key, rawService)
            }
        }

        val clientRate = SubscriptionPricing.applicableRateCup(
            kind = SubscriptionKind.CLIENT,
            baseRateCup = baseRateCup,
            clientSurchargeCup = clientSurchargeCup
        )
        val totalRevUsd = if (hasRevenue) revenueUsd else null
        val totalRevCup = if (totalRevUsd != null && clientRate != null) totalRevUsd * clientRate else null
        val totalProfitUsd = if (matchedCount > 0) matchedProfitUsd else null
        val totalProfitCup = if (totalProfitUsd != null && clientRate != null) totalProfitUsd * clientRate else null

        return ServiceProfitSummary(
            totalClientsCount = activeClients.size,
            totalRevenueUsd = totalRevUsd,
            totalRevenueCup = totalRevCup,
            matchedCostClientsCount = matchedCount,
            totalCostUsd = if (matchedCount > 0) matchedCostUsd else null,
            totalProfitUsd = totalProfitUsd,
            totalProfitCup = totalProfitCup,
            missingServices = missingSet.values.toList().sortedBy { it.lowercase(Locale.ROOT) }
        )
    }
}
