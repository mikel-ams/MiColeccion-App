package com.example.domain.model

import com.example.domain.logic.PriceFormatter
import java.time.LocalDate

data class MonthlyProfitLine(
    val entry: SubscriptionEntry,
    val product: Product?,
    val revenue: Double?,
    val cost: Double?,
    val issue: String?
)

data class MonthlyProfitResult(val lines: List<MonthlyProfitLine>, val summary: ServiceProfitSummary)

object CatalogMonthlyProfit {
    fun serviceKey(name: String): String = when (val key = normalizeServiceKey(name)) {
        "gemini pro", "google ai pro", "google ia pro" -> "google ia pro"
        "perfil netflix", "netflix perfil personal", "netflix (1 perfil)", "netflix 1 perfil" -> "netflix (1 perfil)"
        "surfshark", "surfshark vpn", "surfshark vpn (2 perfiles)", "vpn surfshark", "surfshark (2 perfiles)", "surfshark 2 perfiles" -> "vpn surfshark"
        "capcut pro", "capcut" -> "capcut"
        "chatgpt personal", "chatgpt plus personal" -> "chatgpt plus personal"
        "chatgpt compartido", "chatgpt plus compartido" -> "chatgpt plus compartido"
        "oleadatv personal", "oleadatv" -> "oleadatv"
        "spotify perfil premium", "spotify" -> "spotify"
        "canva", "canva pro" -> "canva pro"
        "xuper", "xupertv" -> "xupertv"
        else -> key
    }

    fun calculate(
        entries: List<SubscriptionEntry>, links: List<ServiceProductLink>,
        products: List<EligibleServiceProduct>, manualCosts: List<ServiceCostEntry>,
        today: LocalDate, baseRate: Double?, surcharge: Double,
        selectedProvider: (String, String) -> String? = { _, _ -> null }
    ): MonthlyProfitResult {
        val active = entries.filter { entry ->
            entry.kind == SubscriptionKind.CLIENT && !entry.isDemo &&
                entry.dueDate?.isAfter(today) == true &&
                SubscriptionDateParser.parseFlexibleDate(entry.startDateRaw)?.isAfter(today) == false
        }
        fun usd(raw: String, currency: String): Double? {
            val value = PriceFormatter.parseNonNegativeAmount(raw) ?: return null
            return when (currency.uppercase(java.util.Locale.ROOT)) {
                "USD" -> value
                "CUP" -> baseRate?.takeIf { it.isFinite() && it > 0 }?.let { value / it }
                else -> null
            }
        }
        val lines = active.map { entry ->
            val key = serviceKey(entry.service)
            val months = entry.durationMonths?.takeIf { it > 0 }
            val revenue = entry.amountUsd?.takeIf { it.isFinite() && it > 0 }?.let { amount -> months?.let { amount / it } }
            val matchingLinks = links.filter { serviceKey(it.serviceName) == key }.map { it.productId }.distinct()
            val product = if (matchingLinks.isNotEmpty()) {
                matchingLinks.singleOrNull()?.let { id -> products.singleOrNull { it.product.id == id }?.product }
            } else {
                products.singleOrNull { serviceKey(it.product.name) == key }?.product
            }
            val manualValues = manualCosts.filter { serviceKey(it.serviceName) == key }.map { it.costUsd }.distinct()
            val manual = manualValues.singleOrNull()?.takeIf { it.isFinite() && it >= 0 }
            var cost: Double? = null
            var issue: String? = null
            when {
                revenue == null -> issue = "Importe o duración inválidos"
                manualValues.size > 1 -> issue = "Costos manuales contradictorios"
                // Confirmed by owner: profiles are supplied from an existing personal subscription.
                key == "vpn surfshark" -> cost = 0.0
                product == null -> issue = "Vínculo de catálogo pendiente o ambiguo"
                product.modality != CommercialModality.SINGLE_PRICE -> {
                    val option = if (key == "spotify") {
                        val planName = when (months) { 1 -> "plan individual"; 3 -> "oferta 3 meses"; else -> "" }
                        product.options.singleOrNull { normalizeServiceKey(it.name) == planName }
                    } else product.options.singleOrNull()
                    if (option == null) issue = "Plan del proveedor sin identificar"
                    else {
                        val planMonths = if (key == "spotify" && normalizeServiceKey(option.name) == "oferta 3 meses") 3 else 1
                        cost = usd(option.costText, product.currency)?.div(planMonths)
                        if (cost == null) issue = "Sin costo del plan: editar producto"
                    }
                }
                else -> {
                    val offers = product.providerPrices
                    val providerId = selectedProvider(key, product.id)
                    val provider = if (providerId == null) offers.singleOrNull() else offers.singleOrNull { it.providerId == providerId }
                    cost = provider?.let { usd(it.costText, product.currency) }
                    if (cost == null) issue = if (offers.size > 1 && provider == null) "Selecciona proveedor" else "Sin costo de proveedor: editar producto"
                }
            }
            if (cost == null && revenue != null && manual != null && manualValues.size == 1 && matchingLinks.size <= 1) {
                cost = manual
                issue = null
            }
            MonthlyProfitLine(entry, product, revenue, cost, issue)
        }
        val known = lines.filter { it.issue == null && it.cost != null && it.revenue != null }
        val income = lines.mapNotNull { it.revenue }.sum().takeIf { lines.any { it.revenue != null } }
        val cost = known.sumOf { it.cost!! }.takeIf { known.isNotEmpty() }
        val profit = cost?.let { known.sumOf { it.revenue!! } - it }
        val rate = SubscriptionPricing.applicableRateCup(SubscriptionKind.CLIENT, baseRate, surcharge)
        val profitCup = if (cost != null && rate != null && baseRate != null)
            known.sumOf { it.revenue!! } * rate - cost * baseRate else null
        return MonthlyProfitResult(lines, ServiceProfitSummary(
            active.size, income, income?.let { v -> rate?.let { v * it } }, known.size, cost,
            profit, profitCup, lines.filter { it.issue != null }.map { it.entry.service }.distinct().sorted()
        ))
    }
}
