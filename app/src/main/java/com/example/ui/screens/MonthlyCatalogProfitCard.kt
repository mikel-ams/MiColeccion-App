package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.CatalogMonthlyProfit
import com.example.domain.model.CommercialModality
import com.example.domain.model.MonthlyProfitLine
import com.example.domain.model.MonthlyProfitResult
import com.example.ui.components.BrandIconBadge
import com.example.ui.components.ExpressiveExpandableCard
import com.example.ui.components.ExpressiveMorphChip
import com.example.ui.components.InsetGroupColumn
import com.example.ui.components.ProfitMeter
import com.example.ui.components.RollingCounterText
import com.example.ui.components.insetItemShape
import com.example.ui.theme.LocalGlassSettings
import com.example.ui.theme.SpaceMonoFontFamily
import com.example.ui.theme.glassTopHighlight
import com.example.ui.theme.liquidGlass
import java.util.Locale

private enum class ProfitServiceFilter(val label: String) {
    ALL("Todos"),
    COMPLETE("Completos"),
    ISSUES("Pendientes")
}

private data class ServiceProfitGroup(
    val key: String,
    val displayName: String,
    val lines: List<MonthlyProfitLine>,
    val totalRevenue: Double,
    val knownCost: Double?,
    val knownProfit: Double?,
    val issues: List<String>,
    val completeCount: Int
) {
    val hasIssues: Boolean get() = issues.isNotEmpty() || completeCount < lines.size
}

/**
 * Redesigned Mornye/Expressive monthly profitability breakdown.
 * Keeps all financial formulas untouched while replacing the old stacked flat text
 * with clear KPI pills, filter chips, expandable per-service cards, margin bars,
 * and readable per-client rows.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MonthlyCatalogProfitCard(
    result: MonthlyProfitResult,
    selectedProvider: (String, String) -> String?,
    onSelectProvider: (String, String, String) -> Unit,
    onLinks: () -> Unit,
    modifier: Modifier = Modifier
) {
    val summary = result.summary
    val glass = LocalGlassSettings.current
    var activeFilter by rememberSaveable { mutableStateOf(ProfitServiceFilter.ALL) }
    var expandedKeys by remember { mutableStateOf(setOf<String>()) }

    fun usd(value: Double?) = value?.let { String.format(Locale.US, "%.2f USD", it) } ?: "—"
    val isComplete = summary.matchedCostClientsCount == summary.totalClientsCount && summary.totalClientsCount > 0

    val allGroups = remember(result.lines) {
        result.lines
            .groupBy { CatalogMonthlyProfit.serviceKey(it.entry.service) }
            .map { (key, lines) ->
                val known = lines.filter { it.issue == null && it.cost != null && it.revenue != null }
                val totalRev = lines.mapNotNull { it.revenue }.sum()
                val knownCost = if (known.isNotEmpty()) known.sumOf { it.cost!! } else null
                val knownProfit = if (known.isNotEmpty()) known.sumOf { it.revenue!! - it.cost!! } else null
                val issues = lines.mapNotNull { it.issue }.distinct()
                ServiceProfitGroup(
                    key = key,
                    displayName = lines.first().entry.service.ifBlank { key },
                    lines = lines.sortedBy { it.entry.clientName.lowercase(Locale.ROOT) },
                    totalRevenue = totalRev,
                    knownCost = knownCost,
                    knownProfit = knownProfit,
                    issues = issues,
                    completeCount = known.size
                )
            }
            .sortedWith(
                compareByDescending<ServiceProfitGroup> { it.hasIssues }
                    .thenByDescending { it.knownProfit ?: Double.NEGATIVE_INFINITY }
                    .thenBy { it.displayName.lowercase(Locale.ROOT) }
            )
    }

    val issuesCount = remember(allGroups) { allGroups.count { it.hasIssues } }
    val completeGroupsCount = remember(allGroups) { allGroups.count { !it.hasIssues } }
    val visibleGroups = remember(allGroups, activeFilter) {
        when (activeFilter) {
            ProfitServiceFilter.ALL -> allGroups
            ProfitServiceFilter.COMPLETE -> allGroups.filter { !it.hasIssues }
            ProfitServiceFilter.ISSUES -> allGroups.filter { it.hasIssues }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Summary KPI card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlass(shape = RoundedCornerShape(28.dp))
                .glassTopHighlight(shape = RoundedCornerShape(28.dp), intensity = 0.7f)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Rentabilidad mensual",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Estimación de suscripciones vigentes (prorrateo mensual).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = CircleShape,
                        color = if (isComplete) MaterialTheme.colorScheme.tertiaryContainer
                        else MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isComplete) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = if (isComplete) MaterialTheme.colorScheme.onTertiaryContainer
                                else MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (isComplete) "Completo" else "Parcial",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isComplete) MaterialTheme.colorScheme.onTertiaryContainer
                                else MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }

                ProfitMeter(
                    amount = usd(summary.totalProfitUsd),
                    matched = summary.matchedCostClientsCount,
                    total = summary.totalClientsCount
                )

                // 3 balanced KPI pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ProfitKpiTile(
                        label = "Ingresos",
                        value = usd(summary.totalRevenueUsd),
                        container = MaterialTheme.colorScheme.surfaceContainerHigh,
                        content = MaterialTheme.colorScheme.onSurface,
                        shape = insetItemShape(0, 3, outerCorner = 20.dp, innerCorner = 10.dp),
                        modifier = Modifier.weight(1f)
                    )
                    ProfitKpiTile(
                        label = "Costos",
                        value = usd(summary.totalCostUsd),
                        container = MaterialTheme.colorScheme.surfaceContainerHigh,
                        content = MaterialTheme.colorScheme.onSurface,
                        shape = insetItemShape(1, 3, outerCorner = 20.dp, innerCorner = 10.dp),
                        modifier = Modifier.weight(1f)
                    )
                    ProfitKpiTile(
                        label = "Ganancia",
                        value = usd(summary.totalProfitUsd),
                        container = MaterialTheme.colorScheme.primaryContainer,
                        content = MaterialTheme.colorScheme.onPrimaryContainer,
                        shape = insetItemShape(2, 3, outerCorner = 20.dp, innerCorner = 10.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                FilledTonalButton(
                    onClick = onLinks,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Configurar vínculos de servicios")
                }
            }
        }

        // 2. Service breakdown header + filter chips
        if (allGroups.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExpressiveMorphChip(
                    selected = activeFilter == ProfitServiceFilter.ALL,
                    label = ProfitServiceFilter.ALL.label,
                    badgeCount = allGroups.size,
                    onClick = { activeFilter = ProfitServiceFilter.ALL }
                )
                ExpressiveMorphChip(
                    selected = activeFilter == ProfitServiceFilter.COMPLETE,
                    label = ProfitServiceFilter.COMPLETE.label,
                    badgeCount = completeGroupsCount,
                    onClick = { activeFilter = ProfitServiceFilter.COMPLETE }
                )
                if (issuesCount > 0) {
                    ExpressiveMorphChip(
                        selected = activeFilter == ProfitServiceFilter.ISSUES,
                        label = ProfitServiceFilter.ISSUES.label,
                        badgeCount = issuesCount,
                        onClick = { activeFilter = ProfitServiceFilter.ISSUES }
                    )
                }
            }

            if (visibleGroups.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No hay servicios en este filtro.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                InsetGroupColumn(spacing = 4.dp) {
                    visibleGroups.forEachIndexed { index, group ->
                        val isExpanded = group.key in expandedKeys
                        val badgeContainer = if (group.hasIssues) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        }
                        val badgeContent = if (group.hasIssues) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        }
                        val collapsedShape = insetItemShape(index, visibleGroups.size, outerCorner = 24.dp, innerCorner = 10.dp)

                        ExpressiveExpandableCard(
                            expanded = isExpanded,
                            onToggle = {
                                expandedKeys = if (isExpanded) expandedKeys - group.key else expandedKeys + group.key
                            },
                            collapsedShape = collapsedShape,
                            expandedCorner = 26.dp,
                            header = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    BrandIconBadge(
                                        serviceName = group.displayName,
                                        size = 42.dp,
                                        shapeIndex = index,
                                        activeRotation = if (isExpanded) 12f else 0f,
                                        fallbackContainerColor = badgeContainer,
                                        fallbackContentColor = badgeContent
                                    )

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = group.displayName,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.surfaceContainerLow
                                            ) {
                                                Text(
                                                    text = "${group.lines.size}",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = SpaceMonoFontFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        fontFeatureSettings = "tnum"
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "Ing: ${usd(group.totalRevenue)}" +
                                                if (group.hasIssues) " · Revisar costo" else " · ${group.completeCount}/${group.lines.size} ok",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (group.hasIssues) MaterialTheme.colorScheme.error
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        // Slim inline margin bar (cost vs profit share of revenue)
                                        val rev = group.totalRevenue.coerceAtLeast(0.01)
                                        val costRatio = ((group.knownCost ?: 0.0) / rev).toFloat().coerceIn(0f, 1f)
                                        val profitRatio = (((group.knownProfit ?: 0.0).coerceAtLeast(0.0)) / rev).toFloat().coerceIn(0f, 1f - costRatio)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(5.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                        ) {
                                            if (costRatio > 0.01f) {
                                                Box(
                                                    modifier = Modifier
                                                        .weight(costRatio.coerceAtLeast(0.01f))
                                                        .height(5.dp)
                                                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                                                )
                                            }
                                            if (profitRatio > 0.01f) {
                                                Box(
                                                    modifier = Modifier
                                                        .weight(profitRatio.coerceAtLeast(0.01f))
                                                        .height(5.dp)
                                                        .background(MaterialTheme.colorScheme.primary)
                                                )
                                            }
                                            val rest = (1f - costRatio - profitRatio).coerceAtLeast(0f)
                                            if (rest > 0.01f) {
                                                Spacer(modifier = Modifier.weight(rest))
                                            }
                                        }
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        val profitText = group.knownProfit?.let {
                                            val prefix = if (it > 0) "+" else ""
                                            "$prefix${String.format(Locale.US, "%.2f", it)}"
                                        } ?: "—"
                                        Text(
                                            text = profitText,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = SpaceMonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = when {
                                                group.knownProfit == null -> MaterialTheme.colorScheme.onSurfaceVariant
                                                group.knownProfit < 0 -> MaterialTheme.colorScheme.error
                                                else -> MaterialTheme.colorScheme.primary
                                            }
                                        )
                                        Text(
                                            text = "USD/mes",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            },
                            body = {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    // Service metric summary
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        ProfitKpiTile(
                                            label = "Ingreso",
                                            value = usd(group.totalRevenue),
                                            container = MaterialTheme.colorScheme.surfaceContainerLow,
                                            content = MaterialTheme.colorScheme.onSurface,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.weight(1f)
                                        )
                                        ProfitKpiTile(
                                            label = "Costo",
                                            value = usd(group.knownCost),
                                            container = MaterialTheme.colorScheme.surfaceContainerLow,
                                            content = MaterialTheme.colorScheme.onSurface,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.weight(1f)
                                        )
                                        ProfitKpiTile(
                                            label = "Ganancia",
                                            value = usd(group.knownProfit),
                                            container = if (group.knownProfit != null && group.knownProfit >= 0) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.errorContainer
                                            },
                                            content = if (group.knownProfit != null && group.knownProfit >= 0) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onErrorContainer
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    // Optional provider selector for multi-provider SINGLE_PRICE products
                                    val product = group.lines.first().product
                                    if (product != null && product.modality == CommercialModality.SINGLE_PRICE && product.providerPrices.size > 1) {
                                        var open by remember(group.key, product.id) { mutableStateOf(false) }
                                        val chosen = product.providerPrices.firstOrNull {
                                            it.providerId == selectedProvider(group.key, product.id)
                                        }
                                        Box {
                                            Surface(
                                                onClick = { open = true },
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.secondaryContainer,
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Storefront,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Text(
                                                        text = "Proveedor: ${chosen?.providerName ?: "Seleccionar"}",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                                    )
                                                }
                                            }
                                            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                                                product.providerPrices.forEach { provider ->
                                                    DropdownMenuItem(
                                                        text = { Text(provider.providerName) },
                                                        onClick = {
                                                            onSelectProvider(group.key, product.id, provider.providerId)
                                                            open = false
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Issue alert banner if any
                                    group.issues.forEach { issue ->
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.errorContainer,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.ErrorOutline,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = issue,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onErrorContainer
                                                )
                                            }
                                        }
                                    }

                                    // Clear individual client list for this service
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                            Text(
                                                text = "Clientes (${group.lines.size})",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                            group.lines.forEachIndexed { idx, line ->
                                                if (idx > 0) {
                                                    HorizontalDivider(
                                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                                        modifier = Modifier.padding(horizontal = 12.dp)
                                                    )
                                                }
                                                val clientProfit = if (line.issue == null && line.revenue != null && line.cost != null) {
                                                    line.revenue - line.cost
                                                } else null
                                                val statusColor by animateColorAsState(
                                                    targetValue = when {
                                                        line.issue != null -> MaterialTheme.colorScheme.error
                                                        clientProfit != null && clientProfit < 0 -> MaterialTheme.colorScheme.error
                                                        else -> MaterialTheme.colorScheme.primary
                                                    },
                                                    animationSpec = if (glass.reduceMotion) snap() else tween(140),
                                                    label = "client_profit_color"
                                                )
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Person,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = line.entry.clientName.ifBlank { "Sin nombre" },
                                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = "Ing: ${usd(line.revenue)} · Costo: ${usd(line.cost)}",
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontFamily = SpaceMonoFontFamily,
                                                                fontFeatureSettings = "tnum"
                                                            ),
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1
                                                        )
                                                    }
                                                    Text(
                                                        text = clientProfit?.let {
                                                            "${if (it > 0) "+" else ""}${String.format(Locale.US, "%.2f", it)}"
                                                        } ?: "Pend.",
                                                        style = MaterialTheme.typography.labelLarge.copy(
                                                            fontFamily = SpaceMonoFontFamily,
                                                            fontWeight = FontWeight.Bold,
                                                            fontFeatureSettings = "tnum"
                                                        ),
                                                        color = statusColor
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfitKpiTile(
    label: String,
    value: String,
    container: Color,
    content: Color,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = shape,
        color = container,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = content.copy(alpha = 0.78f),
                maxLines = 1
            )
            RollingCounterText(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = SpaceMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = content,
                maxLines = 1
            )
        }
    }
}
