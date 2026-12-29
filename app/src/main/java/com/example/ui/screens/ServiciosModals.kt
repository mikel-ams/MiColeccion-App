package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.EligibleServiceProduct
import com.example.domain.model.NewClientRequest
import com.example.domain.model.ServiceProductLink
import com.example.domain.model.ServiceProductMatcher
import com.example.domain.model.SubscriptionDateParser
import com.example.domain.model.SubscriptionEntry
import com.example.domain.model.SubscriptionKind
import com.example.domain.model.SubscriptionPricing
import com.example.domain.model.SubscriptionStatus
import com.example.ui.theme.LocalGlassSettings
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.theme.PriceMonoMedium
import com.example.ui.theme.TechMonoStyle
import com.example.ui.theme.liquidGlass
import com.example.worker.ClientAlertStage
import java.time.LocalDate
import java.util.Locale

internal enum class ClientStatusTab(val label: String) {
    UP_TO_DATE("Al día"),
    DUE_SOON("Próximos"),
    OVERDUE("Vencidos")
}

internal sealed interface ClientsModalState {
    data object None : ClientsModalState
    data class Detail(val entry: SubscriptionEntry, val alertStage: ClientAlertStage?) : ClientsModalState
    data object NewClient : ClientsModalState
    data class StatusList(val initialTab: ClientStatusTab) : ClientsModalState
}

internal fun formatUsdInputValue(amount: Double?): String {
    val valid = amount?.takeIf { it.isFinite() && it > 0.0 } ?: return ""
    return if (valid % 1.0 == 0.0) {
        valid.toInt().toString()
    } else {
        String.format(Locale.US, "%.2f", valid).trimEnd('0').trimEnd('.')
    }
}

@Composable
internal fun StatusClientsModalOverlay(
    initialTab: ClientStatusTab,
    allEntries: List<SubscriptionEntry>,
    eligibleProducts: List<EligibleServiceProduct>,
    serviceLinks: List<ServiceProductLink>,
    baseRateCup: Double?,
    clientSurchargeCup: Double,
    today: LocalDate,
    isUpdatingPayment: Boolean,
    onDismiss: () -> Unit,
    onOpenDetail: (SubscriptionEntry) -> Unit,
    onWhatsApp: (SubscriptionEntry) -> Unit,
    onRegisterPayment: (SubscriptionEntry) -> Unit,
    cardModifier: Modifier = Modifier
) {
    val reduceMotion = LocalGlassSettings.current.reduceMotion
    val semantic = LocalSemanticColors.current
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }

    var scrimVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { scrimVisible = true }
    val scrimAlpha by animateFloatAsState(
        targetValue = if (scrimVisible) 0.56f else 0f,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 220),
        label = "status_modal_scrim"
    )

    val activeClients = remember(allEntries) {
        allEntries.filter { it.kind == SubscriptionKind.CLIENT }
    }
    val upToDateList = remember(activeClients, today) {
        activeClients
            .filter { it.status(today) == SubscriptionStatus.ACTIVE }
            .sortedWith(compareBy<SubscriptionEntry> { it.daysUntilDue(today) ?: Long.MAX_VALUE }
                .thenBy { it.clientName.lowercase(Locale.ROOT) })
    }
    val dueSoonList = remember(activeClients, today) {
        activeClients
            .filter { it.status(today) == SubscriptionStatus.DUE_SOON }
            .sortedWith(compareBy<SubscriptionEntry> { it.daysUntilDue(today) ?: Long.MAX_VALUE }
                .thenBy { it.clientName.lowercase(Locale.ROOT) })
    }
    val overdueList = remember(activeClients, today) {
        activeClients
            .filter { it.status(today) == SubscriptionStatus.OVERDUE_OR_TODAY }
            .sortedWith(compareBy<SubscriptionEntry> { it.daysUntilDue(today) ?: Long.MIN_VALUE }
                .thenBy { it.clientName.lowercase(Locale.ROOT) })
    }

    val currentList = when (activeTab) {
        ClientStatusTab.UP_TO_DATE -> upToDateList
        ClientStatusTab.DUE_SOON -> dueSoonList
        ClientStatusTab.OVERDUE -> overdueList
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = scrimAlpha))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .heightIn(min = 280.dp, max = 640.dp)
                .then(cardModifier)
                .clip(RoundedCornerShape(32.dp))
                .liquidGlass(shape = RoundedCornerShape(32.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(top = 16.dp, start = 16.dp, end = 16.dp, bottom = 14.dp)
                .testTag("status_clients_modal"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Estado de servicios",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${activeClients.size} cliente(s) activo(s)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("status_clients_modal_close")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Cerrar lista",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Three interactive status tabs (Al día / Próximos / Vencidos)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusModalTabChip(
                    tab = ClientStatusTab.UP_TO_DATE,
                    count = upToDateList.size,
                    icon = Icons.Rounded.CheckCircle,
                    selected = activeTab == ClientStatusTab.UP_TO_DATE,
                    fg = semantic.available,
                    bg = semantic.availableContainer,
                    onClick = { activeTab = ClientStatusTab.UP_TO_DATE },
                    modifier = Modifier.weight(1f)
                )
                StatusModalTabChip(
                    tab = ClientStatusTab.DUE_SOON,
                    count = dueSoonList.size,
                    icon = Icons.Rounded.Schedule,
                    selected = activeTab == ClientStatusTab.DUE_SOON,
                    fg = semantic.onOrder,
                    bg = semantic.onOrderContainer,
                    onClick = { activeTab = ClientStatusTab.DUE_SOON },
                    modifier = Modifier.weight(1f)
                )
                StatusModalTabChip(
                    tab = ClientStatusTab.OVERDUE,
                    count = overdueList.size,
                    icon = Icons.Rounded.ErrorOutline,
                    selected = activeTab == ClientStatusTab.OVERDUE,
                    fg = semantic.outOfStock,
                    bg = semantic.outOfStockContainer,
                    onClick = { activeTab = ClientStatusTab.OVERDUE },
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            if (currentList.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val (emptyIcon, emptyTint) = when (activeTab) {
                            ClientStatusTab.UP_TO_DATE -> Icons.Rounded.CheckCircle to semantic.available
                            ClientStatusTab.DUE_SOON -> Icons.Rounded.Schedule to semantic.onOrder
                            ClientStatusTab.OVERDUE -> Icons.Rounded.ErrorOutline to semantic.outOfStock
                        }
                        Icon(
                            imageVector = emptyIcon,
                            contentDescription = null,
                            tint = emptyTint.copy(alpha = 0.72f),
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = "No hay clientes en «${activeTab.label}».",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    contentPadding = PaddingValues(bottom = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(currentList, key = { "status_${activeTab.name}_${it.stableKey}" }) { entry ->
                        val resolvedMatch = remember(entry.service, serviceLinks, eligibleProducts) {
                            ServiceProductMatcher.resolve(entry.service, serviceLinks, eligibleProducts)
                        }
                        val totalCup = SubscriptionPricing.totalCup(
                            amountUsd = entry.amountUsd,
                            kind = entry.kind,
                            baseRateCup = baseRateCup,
                            clientSurchargeCup = clientSurchargeCup
                        )
                        val days = entry.daysUntilDue(today)
                        val daysText = when {
                            days == null -> "Sin fecha"
                            days < 0L -> "Hace ${-days} d"
                            days == 0L -> "Vence hoy"
                            days == 1L -> "Mañana"
                            else -> "En $days d"
                        }
                        val (badgeFg, badgeBg) = when (activeTab) {
                            ClientStatusTab.UP_TO_DATE -> semantic.available to semantic.availableContainer
                            ClientStatusTab.DUE_SOON -> semantic.onOrder to semantic.onOrderContainer
                            ClientStatusTab.OVERDUE -> semantic.outOfStock to semantic.outOfStockContainer
                        }

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onOpenDetail(entry) }
                                .testTag("status_modal_row_${entry.sheetRowNumber}")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = entry.clientName.ifBlank { entry.service },
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = entry.service.ifBlank { "Servicio" },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Surface(color = badgeBg, shape = CircleShape) {
                                        Text(
                                            text = daysText,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = badgeFg,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                if (resolvedMatch != null) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (resolvedMatch.isManualLink) Icons.Rounded.Link else Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "${resolvedMatch.item.product.name} · ${resolvedMatch.item.groupPath}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(
                                            text = SubscriptionPricing.formatUsd(entry.amountUsd),
                                            style = PriceMonoMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (totalCup != null) {
                                            Text(
                                                text = SubscriptionPricing.formatCupSpaceSeparated(totalCup),
                                                style = TechMonoStyle,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        IconButton(
                                            onClick = { onWhatsApp(entry) },
                                            modifier = Modifier.testTag("status_modal_wa_${entry.sheetRowNumber}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.Chat,
                                                contentDescription = "Enviar WhatsApp",
                                                tint = semantic.available
                                            )
                                        }
                                        IconButton(
                                            enabled = !isUpdatingPayment,
                                            onClick = { onRegisterPayment(entry) },
                                            modifier = Modifier.testTag("status_modal_pay_${entry.sheetRowNumber}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Payments,
                                                contentDescription = "Registrar pago",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusModalTabChip(
    tab: ClientStatusTab,
    count: Int,
    icon: ImageVector,
    selected: Boolean,
    fg: Color,
    bg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = if (selected) fg else bg
    val contentColor = if (selected) {
        if (fg.luminance() > 0.45f) Color(0xFF141210) else Color.White
    } else {
        fg
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag("status_modal_tab_${tab.name.lowercase(Locale.ROOT)}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = contentColor,
                    maxLines = 1
                )
            }
            Text(
                text = tab.label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                ),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun NewClientModalOverlay(
    initialDate: String,
    eligibleProducts: List<EligibleServiceProduct>,
    isAddingClient: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (request: NewClientRequest, linkedProduct: EligibleServiceProduct?, isManualSelection: Boolean) -> Unit,
    cardModifier: Modifier = Modifier
) {
    val reduceMotion = LocalGlassSettings.current.reduceMotion
    var scrimVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { scrimVisible = true }
    val scrimAlpha by animateFloatAsState(
        targetValue = if (scrimVisible) 0.56f else 0f,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 220),
        label = "new_client_modal_scrim"
    )

    var clientName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var service by remember { mutableStateOf("") }
    var startDate by remember(initialDate) { mutableStateOf(initialDate) }
    var usdInput by remember { mutableStateOf("") }
    var monthsInput by remember { mutableStateOf("1") }
    var email by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var manualLinkedProduct by remember { mutableStateOf<EligibleServiceProduct?>(null) }
    var dismissedAutoProductId by remember { mutableStateOf<String?>(null) }
    var isPickerExpanded by remember { mutableStateOf(false) }

    val autoSuggestion = remember(service, eligibleProducts, manualLinkedProduct, dismissedAutoProductId) {
        if (manualLinkedProduct != null) null
        else ServiceProductMatcher.autoMatch(service, eligibleProducts)
            ?.takeIf { it.product.id != dismissedAutoProductId }
    }

    val effectiveLinkedProduct = manualLinkedProduct ?: autoSuggestion

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = scrimAlpha))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { if (!isAddingClient) onDismiss() }
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .imePadding()
            .padding(horizontal = 16.dp, vertical = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .heightIn(max = 720.dp)
                .then(cardModifier)
                .clip(RoundedCornerShape(32.dp))
                .liquidGlass(shape = RoundedCornerShape(32.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(18.dp)
                .testTag("new_client_modal"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Nuevo cliente",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Vincula un producto de Cuentas o Streaming y ajusta el precio.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    enabled = !isAddingClient,
                    onClick = onDismiss,
                    modifier = Modifier.testTag("new_client_modal_close")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Cerrar formulario",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = clientName,
                    onValueChange = {
                        clientName = it
                        errorMessage = null
                    },
                    label = { Text("Cliente *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_client_name_input")
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = {
                        phone = it
                        errorMessage = null
                    },
                    label = { Text("Teléfono (Cuba)") },
                    placeholder = { Text("55551234") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_client_phone_input")
                )

                OutlinedTextField(
                    value = service,
                    onValueChange = {
                        service = it
                        errorMessage = null
                        if (manualLinkedProduct != null &&
                            it.trim().lowercase(Locale.ROOT) != manualLinkedProduct!!.product.name.lowercase(Locale.ROOT)
                        ) {
                            // Keep manual association available unless user explicitly clears it
                        }
                    },
                    label = { Text("Servicio *") },
                    placeholder = { Text("Netflix, Spotify, Max…") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_client_service_input")
                )

                // Product picker restricted strictly to Cuentas & Streaming and their subgroups
                Box(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        onClick = { if (eligibleProducts.isNotEmpty()) isPickerExpanded = true },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("new_client_product_picker")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Link,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when {
                                        manualLinkedProduct != null -> manualLinkedProduct!!.product.name
                                        eligibleProducts.isEmpty() -> "Sin productos en Cuentas / Streaming"
                                        else -> "Vincular producto (Cuentas / Streaming)"
                                    },
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = when {
                                        manualLinkedProduct != null -> manualLinkedProduct!!.groupPath
                                        eligibleProducts.isEmpty() -> "Crea productos en esos grupos para asociarlos"
                                        else -> "${eligibleProducts.size} producto(s) disponible(s)"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (manualLinkedProduct != null) {
                                IconButton(
                                    onClick = {
                                        dismissedAutoProductId = manualLinkedProduct?.product?.id
                                        manualLinkedProduct = null
                                    },
                                    modifier = Modifier.testTag("new_client_unlink_product")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LinkOff,
                                        contentDescription = "Quitar vínculo",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Desplegar productos",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    DropdownMenu(
                        expanded = isPickerExpanded,
                        onDismissRequest = { isPickerExpanded = false },
                        modifier = Modifier
                            .widthIn(max = 360.dp)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    ) {
                        eligibleProducts.forEach { item ->
                            val priceLabel = item.product.displayPrice?.let { SubscriptionPricing.formatUsd(it) } ?: "Sin precio"
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(
                                            text = item.product.name,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${item.groupPath} · $priceLabel",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                },
                                onClick = {
                                    isPickerExpanded = false
                                    manualLinkedProduct = item
                                    dismissedAutoProductId = null
                                    service = item.product.name
                                    val prefill = formatUsdInputValue(item.product.displayPrice)
                                    if (prefill.isNotEmpty()) {
                                        usdInput = prefill
                                    }
                                    errorMessage = null
                                }
                            )
                        }
                    }
                }

                // Auto-match suggestion banner when typing matches a Cuentas/Streaming product
                autoSuggestion?.let { suggested ->
                    val suggestedPrice = suggested.product.displayPrice
                    Surface(
                        onClick = {
                            manualLinkedProduct = suggested
                            dismissedAutoProductId = null
                            service = suggested.product.name
                            val prefill = formatUsdInputValue(suggestedPrice)
                            if (prefill.isNotEmpty()) {
                                usdInput = prefill
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("new_client_auto_match_chip")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Coincidencia: ${suggested.product.name}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        append(suggested.groupPath)
                                        if (suggestedPrice != null && suggestedPrice > 0.0) {
                                            append(" · ${SubscriptionPricing.formatUsd(suggestedPrice)} (toca para aplicar)")
                                        } else {
                                            append(" · Toca para vincular")
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = startDate,
                    onValueChange = {
                        startDate = it
                        errorMessage = null
                    },
                    label = { Text("Fecha inicio (DD/MM/YYYY) *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_client_date_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = usdInput,
                        onValueChange = {
                            usdInput = it
                            errorMessage = null
                        },
                        label = { Text("USD *") },
                        supportingText = if (effectiveLinkedProduct?.product?.displayPrice != null) {
                            { Text("Editable") }
                        } else null,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("new_client_usd_input")
                    )
                    OutlinedTextField(
                        value = monthsInput,
                        onValueChange = {
                            monthsInput = it
                            errorMessage = null
                        },
                        label = { Text("Meses *") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("new_client_months_input")
                    )
                }

                OutlinedTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        errorMessage = null
                    },
                    label = { Text("Usuario / Correo (opcional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_client_email_input")
                )

                Text(
                    text = "Se insertará justo antes de la fila en blanco separadora, conservando tus cuentas personales abajo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                errorMessage?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    enabled = !isAddingClient,
                    onClick = onDismiss,
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Cancelar")
                }
                Button(
                    enabled = !isAddingClient,
                    onClick = {
                        val name = clientName.trim()
                        val cleanService = service.trim()
                        val cleanDate = startDate.trim()
                        val usd = SubscriptionPricing.parseFlexibleNumber(usdInput)
                        val months = monthsInput.trim().toIntOrNull()
                        when {
                            name.isBlank() -> errorMessage = "Ingresa el nombre del cliente."
                            cleanService.isBlank() -> errorMessage = "Ingresa el servicio."
                            !SubscriptionDateParser.isValidDdMmYyyy(cleanDate) ->
                                errorMessage = "Fecha inválida. Usa DD/MM/YYYY."
                            usd == null || usd <= 0.0 ->
                                errorMessage = "Ingresa un monto en USD válido."
                            months == null || months !in 1..120 ->
                                errorMessage = "Duración válida: 1 a 120 meses."
                            else -> {
                                val req = NewClientRequest(
                                    clientName = name,
                                    phone = phone.trim(),
                                    service = cleanService,
                                    startDateDdMmYyyy = cleanDate,
                                    amountUsd = usd,
                                    durationMonths = months,
                                    accountEmail = email.trim()
                                )
                                onSubmit(
                                    req,
                                    effectiveLinkedProduct,
                                    manualLinkedProduct != null
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("confirm_new_client_button")
                ) {
                    if (isAddingClient) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text("Guardar en Sheets")
                    }
                }
            }
        }
    }
}
