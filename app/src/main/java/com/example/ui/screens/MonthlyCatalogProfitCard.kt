package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.domain.model.*
import java.util.Locale

@Composable
internal fun MonthlyCatalogProfitCard(
    result: MonthlyProfitResult,
    selectedProvider: (String, String) -> String?,
    onSelectProvider: (String, String, String) -> Unit,
    onLinks: () -> Unit,
    modifier: Modifier = Modifier
) {
    val summary = result.summary
    fun usd(value: Double?) = value?.let { String.format(Locale.US, "%.2f USD", it) } ?: "Sin calcular"
    Surface(modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Rentabilidad mensual estimada", style = MaterialTheme.typography.titleLarge)
            Text(if (summary.matchedCostClientsCount == summary.totalClientsCount) "Ganancia mensual" else "Ganancia parcial (faltan costos)")
            Text(usd(summary.totalProfitUsd), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            Text("Ingresos mensuales: ${usd(summary.totalRevenueUsd)} · Costos confirmados: ${usd(summary.totalCostUsd)}")
            Text("${summary.matchedCostClientsCount} de ${summary.totalClientsCount} suscripciones calculadas")
            Text("Estimación de suscripciones vigentes, no cobros históricos. Los importes de varios meses se prorratean.", style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = onLinks) { Text("Configurar vínculos de servicios") }
            result.lines.groupBy { CatalogMonthlyProfit.serviceKey(it.entry.service) }.toSortedMap().forEach { (key, lines) ->
                HorizontalDivider()
                Text(lines.first().entry.service, style = MaterialTheme.typography.titleMedium)
                Text("${lines.size} suscripciones · Ingreso mensual: ${usd(lines.mapNotNull { it.revenue }.sum())}")
                val product = lines.first().product
                if (product != null && product.modality == CommercialModality.SINGLE_PRICE && product.providerPrices.size > 1) {
                    var open by remember(key, product.id) { mutableStateOf(false) }
                    val chosen = product.providerPrices.firstOrNull { it.providerId == selectedProvider(key, product.id) }
                    Box {
                        TextButton(onClick = { open = true }) { Text("Proveedor: ${chosen?.providerName ?: "Seleccionar"}") }
                        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                            product.providerPrices.forEach { provider ->
                                DropdownMenuItem(text = { Text(provider.providerName) }, onClick = {
                                    onSelectProvider(key, product.id, provider.providerId)
                                    open = false
                                })
                            }
                        }
                    }
                }
                val known = lines.filter { it.issue == null && it.cost != null && it.revenue != null }
                if (known.isNotEmpty()) Text("Costo: ${usd(known.sumOf { it.cost!! })} · Ganancia: ${usd(known.sumOf { it.revenue!! - it.cost!! })}")
                lines.mapNotNull { it.issue }.distinct().forEach { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        }
    }
}
