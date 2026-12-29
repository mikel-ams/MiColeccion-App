package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.domain.logic.PriceFormatter
import com.example.domain.logic.ProviderPricingResolver
import com.example.domain.model.*
import java.time.LocalDate
import java.util.Locale

@Composable
internal fun MonthlyCatalogProfitCard(
    entries: List<SubscriptionEntry>,
    links: List<ServiceProductLink>,
    products: List<Product>,
    today: LocalDate,
    baseRate: Double?,
    surcharge: Double,
    onLinks: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("monthly_profit_provider", 0) }
    var revision by remember { mutableIntStateOf(0) }
    val active = entries.filter { it.kind == SubscriptionKind.CLIENT && !it.isDemo &&
        it.dueDate?.isAfter(today) == true &&
        SubscriptionDateParser.parseFlexibleDate(it.startDateRaw)?.let { start -> !start.isAfter(today) } == true }
    val groups = active.groupBy { normalizeServiceKey(it.service) }
    val productMap = products.associateBy { it.id }
    val linkMap = links.associateBy { it.normalizedKey }
    val rows = groups.map { (key, clients) ->
        val product = linkMap[key]?.let { productMap[it.productId] }
        val candidates = product?.providerPrices.orEmpty()
        val stored = prefs.getString("$key:${product?.id}", null).also { revision }
        val provider = if (stored == null) candidates.singleOrNull() else candidates.singleOrNull { it.providerId == stored }
        // Read real provider cost (costText) and saved commission (commissionText); never treat sale price as cost.
        val cost = product?.let { ProviderPricingResolver.resolveCatalogUnitCostUsd(it.currency, provider, baseRate) }
        val savedCommission = product?.let { ProviderPricingResolver.resolveCatalogUnitCommissionUsd(it.currency, provider, baseRate) }
        val revenue = clients.map { entry ->
            val months = entry.durationMonths?.takeIf { it > 0 }
            entry.amountUsd?.takeIf { it.isFinite() && it > 0 }?.let { amount -> months?.let { amount / it } }
        }
        val revenueSum = revenue.filterNotNull().sum()
        // A shared account cannot safely be treated as a separate provider purchase per customer.
        val shared = clients.any { it.accountEmail.isBlank() } || clients.map { it.accountEmail.trim().lowercase(Locale.ROOT) }.distinct().size != clients.size
        val reason = when {
            product == null -> "Vínculo de catálogo pendiente"
            candidates.isEmpty() -> "Sin precio de proveedor: editar producto en la base de datos seleccionada"
            provider == null -> "Selecciona proveedor"
            savedCommission == null && cost == null -> "Sin costo de proveedor registrado: editar producto en el catálogo (no se usa precio de venta)"
            shared -> "Cuenta compartida o sin identificar: costo por cliente sin confirmar"
            savedCommission == null && revenue.any { it == null } -> "Importe o duración pendiente"
            else -> null
        }
        MonthlyProfitRow(
            key = key,
            name = clients.first().service,
            product = product,
            count = clients.size,
            revenue = revenueSum,
            unitCost = cost,
            unitSavedCommission = savedCommission,
            reason = reason
        )
    }
    val known = rows.filter { it.reason == null }
    val income = known.sumOf { it.revenue }
    val costs = known.sumOf { (it.unitCost ?: 0.0) * it.count }
    val totalProfit = known.sumOf { row ->
        val saved = row.unitSavedCommission
        if (saved != null) saved * row.count else row.revenue - (row.unitCost ?: 0.0) * row.count
    }
    val hasSavedCommissionRows = known.any { it.unitSavedCommission != null }
    val knownWithCostCount = known.count { it.unitCost != null }
    fun usd(value: Double) = String.format(Locale.US, "%.2f USD", value)
    Surface(modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Rentabilidad mensual estimada", style = MaterialTheme.typography.titleLarge)
            Text("Ganancia bruta conocida", style = MaterialTheme.typography.labelLarge)
            Text(if (known.isEmpty()) "Sin calcular" else usd(totalProfit), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            Text(
                if (known.isNotEmpty() && knownWithCostCount < known.size) {
                    "Ingresos conocidos: ${usd(income)} · Costos registrados: ${usd(costs)}"
                } else {
                    "Ingresos conocidos: ${usd(income)} · Costos conocidos: ${usd(costs)}"
                }
            )
            Text("${known.sumOf { it.count }} de ${active.size} suscripciones con ganancia calculable")
            Text(
                if (hasSavedCommissionRows) {
                    "Estimación mensual de suscripciones vigentes. Prioriza comisión guardada cuando existe; si no, usa venta − costo del proveedor."
                } else {
                    "Estimación mensual de suscripciones vigentes, no cobros históricos. Costo real de proveedor supuesto mensual por cuenta individual."
                },
                style = MaterialTheme.typography.bodySmall
            )
            if (baseRate != null && baseRate.isFinite() && baseRate > 0 && known.isNotEmpty()) {
                val estimatedCup = known.sumOf { row ->
                    val saved = row.unitSavedCommission
                    if (saved != null) saved * row.count * baseRate
                    else row.revenue * (baseRate + surcharge) - (row.unitCost ?: 0.0) * row.count * baseRate
                }
                Text(String.format(Locale.US, "Equivalente estimado: %.2f CUP", estimatedCup))
            }
            OutlinedButton(onClick = onLinks) { Text("Configurar vínculos de servicios") }
            rows.sortedBy { it.name.lowercase(Locale.ROOT) }.forEach { row ->
                HorizontalDivider()
                Text(row.name, style = MaterialTheme.typography.titleMedium)
                Text("${row.count} suscripciones · Ingreso mensual: ${usd(row.revenue)}")
                row.product?.let { product ->
                    var open by remember(row.key, product.id) { mutableStateOf(false) }
                    val selectedProvider = prefs.getString("${row.key}:${product.id}", null)
                        ?.let { id -> product.providerPrices.firstOrNull { it.providerId == id } }
                        ?: product.providerPrices.singleOrNull()
                    val selectedLabel = selectedProvider?.let { p ->
                        p.providerName.ifBlank { p.providerId }
                    } ?: "Seleccionar"
                    Box {
                        TextButton(onClick = { open = true }) { Text("Proveedor: $selectedLabel") }
                        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                            product.providerPrices.forEach { provider ->
                                val parsedCost = PriceFormatter.parsePositiveDouble(provider.costText)
                                val parsedComm = PriceFormatter.parseNonNegativeAmount(provider.commissionText)
                                val detailText = when {
                                    parsedCost != null && parsedComm != null ->
                                        "Costo ${PriceFormatter.format(parsedCost, product.currency)} · Com. ${PriceFormatter.formatSigned(parsedComm, product.currency)}"
                                    parsedCost != null ->
                                        "Costo ${PriceFormatter.format(parsedCost, product.currency)}"
                                    parsedComm != null ->
                                        "Comisión ${PriceFormatter.formatSigned(parsedComm, product.currency)}"
                                    else -> "Sin costo registrado"
                                }
                                DropdownMenuItem(
                                    text = { Text("${provider.providerName.ifBlank { provider.providerId }} · $detailText") },
                                    onClick = {
                                        prefs.edit().putString("${row.key}:${product.id}", provider.providerId).apply()
                                        revision++
                                        open = false
                                    }
                                )
                            }
                        }
                    }
                }
                if (row.reason != null) {
                    Text(row.reason, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                } else {
                    val unitComm = row.unitSavedCommission
                    val unitCost = row.unitCost
                    if (unitComm != null) {
                        val commTotal = unitComm * row.count
                        val costPart = unitCost?.let { "Costo mensual: ${usd(it * row.count)} · " }.orEmpty()
                        Text("${costPart}Ganancia: ${usd(commTotal)} (comisión guardada)")
                    } else if (unitCost != null) {
                        val totalCost = unitCost * row.count
                        Text("Costo mensual: ${usd(totalCost)} · Ganancia: ${usd(row.revenue - totalCost)}")
                    }
                }
            }
        }
    }
}

private data class MonthlyProfitRow(
    val key: String,
    val name: String,
    val product: Product?,
    val count: Int,
    val revenue: Double,
    val unitCost: Double?,
    val unitSavedCommission: Double?,
    val reason: String?
)
