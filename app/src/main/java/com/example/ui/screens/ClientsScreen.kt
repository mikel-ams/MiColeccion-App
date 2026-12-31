package com.example.ui.screens

import com.example.ui.components.SwipeActions
import com.example.ui.components.choiceWeight
import com.example.ui.components.responsiveTitle
import com.example.ui.components.VisualPrefs

import com.example.ui.components.ExpressiveTransitions
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewHeadline
import androidx.compose.material.icons.rounded.WarningAmber
import com.example.ui.components.ExpressiveAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import com.example.ui.components.optionalSharedPartBounds
import com.example.ui.components.rememberExpressiveSheetClose
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SmallExtendedFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.logic.WhatsAppMessageComposer
import com.example.domain.model.CatalogMonthlyProfit
import com.example.domain.model.CatalogGroup
import com.example.domain.model.ClientsViewMode
import com.example.domain.model.EligibleServiceProduct
import com.example.domain.model.GESTION_SUBSCRIPTORES_TAB
import com.example.domain.model.NewClientRequest
import com.example.domain.model.Product
import com.example.domain.model.ServiceCostCodec
import com.example.domain.model.ServiceCostEntry
import com.example.domain.model.ServiceProductLink
import com.example.domain.model.ServiceProductMatcher
import com.example.domain.model.ServiceProfitSummary
import com.example.domain.model.SubscriptionDateParser
import com.example.domain.model.SubscriptionEntry
import com.example.domain.model.SubscriptionKind
import com.example.domain.model.SubscriptionPricing
import com.example.domain.model.SubscriptionStatus
import com.example.domain.model.normalizeServiceKey
import com.example.ui.components.FloatingTopBlurHeader
import com.example.ui.components.GelMotion
import com.example.ui.components.ReportBottomBlurVisibility
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.rememberBottomScrollBlurFactor
import com.example.ui.theme.LocalGlassSettings
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.theme.PriceMonoMedium
import com.example.ui.theme.TechMonoStyle
import com.example.ui.theme.glassTopHighlight
import com.example.ui.theme.liquidGlass
import com.example.ui.viewmodel.ClientsUiEffect
import com.example.ui.viewmodel.ClientsViewModel
import com.example.worker.ClientAlertStage
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.flow.collectLatest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class, ExperimentalSharedTransitionApi::class)
@Composable
fun ClientsScreen(
    viewModel: ClientsViewModel,
    onOpenDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    useRail: Boolean = false,
    initialClientKey: String? = null,
    initialAlertStage: String? = null,
    onConsumeInitialClient: () -> Unit = {},
    onSearchOpenChange: (Boolean) -> Unit = {},
    catalogProducts: List<Product> = emptyList(),
    catalogGroups: List<CatalogGroup> = emptyList()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val eligibleServiceProducts = remember(catalogProducts, catalogGroups) {
        ServiceProductMatcher.eligibleProducts(catalogProducts, catalogGroups)
    }
    val context = LocalContext.current
    val profitPrefs = remember(context) { context.getSharedPreferences("monthly_profit_provider", 0) }
    var profitRevision by remember { mutableIntStateOf(0) }
    val providerSelection: (String, String) -> String? = { key, id -> profitPrefs.getString("$key:$id", null) }
    val monthlyProfit = remember(uiState.allEntries, uiState.serviceProductLinks, eligibleServiceProducts,
        uiState.serviceCosts, uiState.today, uiState.baseRateCup, uiState.clientSurchargeCup, profitRevision) {
        CatalogMonthlyProfit.calculate(uiState.allEntries, uiState.serviceProductLinks, eligibleServiceProducts,
            uiState.serviceCosts, uiState.today, uiState.baseRateCup, uiState.clientSurchargeCup, providerSelection)
    }
    val haptics = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val headerHazeState = rememberHazeState()
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    var headerHeightPx by remember { mutableIntStateOf(0) }
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val measuredHeaderPad = if (headerHeightPx > 0) with(density) { headerHeightPx.toDp() } else statusTop + 68.dp

    var showPaymentHistory by remember { mutableStateOf(false) }
    var paymentTarget by remember { mutableStateOf<SubscriptionEntry?>(null) }
    var paymentDateDraft by remember { mutableStateOf("") }
    var paymentDateError by remember { mutableStateOf<String?>(null) }

    val googleAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            viewModel.onGoogleAuthResult(context, result.data)
        } else {
            val msg = if (result.resultCode == Activity.RESULT_CANCELED) {
                "Autorización cancelada."
            } else {
                "No se recibió respuesta válida de Google (resultado ${result.resultCode})."
            }
            viewModel.onGoogleAuthCancelled(msg)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.effects.collectLatest { effect ->
            when (effect) {
                is ClientsUiEffect.ShowMessage -> snackbarHostState.showSnackbar(effect.message)
                is ClientsUiEffect.CopyText -> {
                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cb?.setPrimaryClip(ClipData.newPlainText(effect.label, effect.text))
                    snackbarHostState.showSnackbar("Mensaje copiado al portapapeles")
                }
                is ClientsUiEffect.OpenWhatsApp -> {
                    runCatching {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(effect.url)).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                    }.onFailure { err ->
                        val msg = if (err is ActivityNotFoundException) {
                            "WhatsApp no está instalado en este dispositivo."
                        } else {
                            "No se pudo abrir WhatsApp."
                        }
                        snackbarHostState.showSnackbar(msg)
                    }
                }
                is ClientsUiEffect.LaunchGoogleAuth -> {
                    googleAuthLauncher.launch(
                        IntentSenderRequest.Builder(effect.intentSender).build()
                    )
                }
            }
        }
    }

    // Attempt silent refresh once when entering Clientes with a previously connected account
    LaunchedEffect(uiState.connectedEmail) {
        if (uiState.connectedEmail.isNotBlank() && !uiState.hasLoadedOnce && !uiState.isLoading) {
            viewModel.refreshFromSheet(context, allowInteractivePrompt = false)
        }
    }

    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    val reduceMotion = LocalGlassSettings.current.reduceMotion
    var isFabExpanded by remember { mutableStateOf(true) }
    var activeModal by remember { mutableStateOf<ClientsModalState>(ClientsModalState.None) }
    var showServiceCostsDialog by remember { mutableStateOf(false) }
    var linkTarget by remember { mutableStateOf<String?>(null) }
    var showServiceLinks by remember { mutableStateOf(false) }

    var isSearchOpen by remember { mutableStateOf(false) }
    var searchOriginIsHeader by remember { mutableStateOf(false) }
    var hasObservedHeaderSwap by remember { mutableStateOf(false) }

    val hasDataOrAccountEarly = uiState.isGoogleConnected || uiState.allEntries.isNotEmpty()
    val showSearchInHeader = hasDataOrAccountEarly
    val useHeaderShared = if (isSearchOpen) searchOriginIsHeader else showSearchInHeader
    val headerSwapBlur = remember { Animatable(0f) }

    LaunchedEffect(showSearchInHeader, reduceMotion) {
        if (!hasObservedHeaderSwap) {
            hasObservedHeaderSwap = true
            return@LaunchedEffect
        }
        if (!reduceMotion && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            headerSwapBlur.snapTo(10f)
            headerSwapBlur.animateTo(0f, tween(durationMillis = VisualPrefs.ms(260)))
        } else {
            headerSwapBlur.snapTo(0f)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.hydrateServiceCostsFileIfNeeded(context)
    }

    LaunchedEffect(isSearchOpen) {
        onSearchOpenChange(isSearchOpen)
    }
    DisposableEffect(Unit) {
        onDispose { onSearchOpenChange(false) }
    }
    BackHandler(enabled = isSearchOpen) {
        isSearchOpen = false
    }

    // Contract SmallExtendedFloatingActionButton on downward scroll, expand on upward scroll or at top
    LaunchedEffect(listState) {
        var prevIndex = listState.firstVisibleItemIndex
        var prevOffset = listState.firstVisibleItemScrollOffset
        snapshotFlow {
            listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
        }.collect { (index, offset) ->
            if (index == 0 && offset <= 16) {
                isFabExpanded = true
            } else if (index > prevIndex || (index == prevIndex && offset > prevOffset + 12)) {
                isFabExpanded = false
            } else if (index < prevIndex || (index == prevIndex && offset < prevOffset - 12)) {
                isFabExpanded = true
            }
            prevIndex = index
            prevOffset = offset
        }
    }

    // Open client detail modal automatically when launched from a WorkManager alert notification
    LaunchedEffect(initialClientKey, uiState.allEntries) {
        if (!initialClientKey.isNullOrBlank() && uiState.allEntries.isNotEmpty()) {
            val match = uiState.allEntries.firstOrNull { it.stableKey == initialClientKey }
            if (match != null) {
                val stage = initialAlertStage?.let { raw ->
                    runCatching { ClientAlertStage.valueOf(raw) }.getOrNull()
                }
                activeModal = ClientsModalState.Detail(entry = match, alertStage = stage)
                onConsumeInitialClient()
            }
        }
    }

    val hasDataOrAccount = uiState.isGoogleConnected || uiState.allEntries.isNotEmpty()
    val bottomBlurVisibility = rememberBottomScrollBlurFactor(listState)
    ReportBottomBlurVisibility(
        screenKey = "CLIENTS",
        visibility = if (activeModal !is ClientsModalState.None || isSearchOpen) 0f else bottomBlurVisibility
    )

    Box(modifier = modifier.fillMaxSize()) {
        SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = activeModal,
                transitionSpec = {
                    ExpressiveTransitions.sheet(
                        reduced = reduceMotion,
                        opening = targetState !is ClientsModalState.None
                    ).using(SizeTransform(clip = false))
                },
                label = "clients_shared_modal_transition"
            ) { modalState ->
                when (modalState) {
                    ClientsModalState.None -> {
                    Box(modifier = Modifier.fillMaxSize()) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .hazeSource(headerHazeState),
                            contentPadding = PaddingValues(top = measuredHeaderPad + 8.dp, bottom = 148.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
            if (!hasDataOrAccount) {
                item(key = "clients_connect_google_card") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 24.dp)
                            .liquidGlass(shape = RoundedCornerShape(28.dp))
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.People,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        Text(
                            text = "Conecta tu hoja Gestion",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Autoriza tu cuenta de Google para leer la pestaña «$GESTION_SUBSCRIPTORES_TAB», crear nuevos clientes antes del separador y registrar pagos actualizando solo la columna D.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            enabled = !uiState.isAuthorizing,
                            onClick = { viewModel.startGoogleConnect(context) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("clients_connect_google_button")
                        ) {
                            if (uiState.isAuthorizing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Conectando…", fontWeight = FontWeight.Bold)
                            } else {
                                Icon(Icons.Rounded.AccountCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Conectar con Google", fontWeight = FontWeight.Bold)
                            }
                        }
                        OutlinedButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("clients_go_to_settings_button")
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Opciones de pago y tasa")
                        }
                    }
                }
                uiState.errorMessage?.let { err ->
                    item(key = "clients_unconnected_error") {
                        ErrorBanner(
                            message = err,
                            actionLabel = "Reintentar",
                            onAction = { viewModel.startGoogleConnect(context) }
                        )
                    }
                }
                return@LazyColumn
            }

            if (uiState.isShowingCachedData) {
                item(key = "clients_offline_banner") {
                    val semantic = LocalSemanticColors.current
                    val stamp = remember(uiState.lastSyncedAtMillis) {
                        uiState.lastSyncedAtMillis?.let {
                            SimpleDateFormat("dd/MM HH:mm", Locale.US).format(Date(it))
                        }
                    }
                    Surface(
                        color = semantic.onOrderContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("clients_offline_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Rounded.CloudOff,
                                contentDescription = null,
                                tint = semantic.onOrder,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = when {
                                    !uiState.isGoogleConnected && stamp != null ->
                                        "Desconectado · Copia local del $stamp"
                                    stamp != null ->
                                        "Mostrando copia guardada ($stamp)"
                                    else ->
                                        "Mostrando copia guardada sin conexión"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = semantic.onOrder,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = {
                                    if (uiState.isGoogleConnected) {
                                        viewModel.refreshFromSheet(context, allowInteractivePrompt = true)
                                    } else {
                                        viewModel.startGoogleConnect(context)
                                    }
                                }
                            ) {
                                Text(
                                    if (uiState.isGoogleConnected) "Actualizar" else "Conectar",
                                    color = semantic.onOrder,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Rate control & quick search block
            item(key = "clients_controls") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Executive overview card (Al día, Próximos, Vencidos, Total, Ganancias)
                    ClientsTopOverviewCard(
                        upToDateCount = uiState.upToDateCount,
                        dueSoonCount = uiState.dueSoonCount,
                        overdueCount = uiState.overdueCount,
                        totalClientsCount = uiState.activeClientsCount,
                        profitSummary = monthlyProfit.summary,
                        baseRateCup = uiState.baseRateCup,
                        clientSurchargeCup = uiState.clientSurchargeCup,
                        onOpenServiceCosts = { showServiceCostsDialog = true },
                        onOpenStatusList = { tab ->
                            if (VisualPrefs.tactile) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            activeModal = ClientsModalState.StatusList(tab)
                        },
                        pillSharedModifier = { tab ->
                            if (!reduceMotion) {
                                with(this@SharedTransitionLayout) {
                                    Modifier.sharedBounds(
                                        sharedContentState = rememberSharedContentState(key = "clients_status_modal_${tab.name}"),
                                        animatedVisibilityScope = this@AnimatedContent,
                                        resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
                                        clipInOverlayDuringTransition = OverlayClip(RoundedCornerShape(16.dp))
                                    )
                                }
                            } else {
                                Modifier
                            }
                        }
                    )

                    uiState.lastSyncedAtMillis?.let { syncMs ->
                        val stamp = remember(syncMs) {
                            SimpleDateFormat("dd/MM HH:mm", Locale.US)
                                .format(Date(syncMs))
                        }
                        Text(
                            text = "Última lectura: $stamp · Caché offline activo",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }
            }

            // Keep the inline fallback only when the header search is unavailable.
            if (!showSearchInHeader && hasDataOrAccountEarly) item(key = "clients_inline_search_bar") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(50.dp)
                ) {
                    AnimatedVisibility(
                        visible = !isSearchOpen,
                        enter = fadeIn(tween(if (reduceMotion) 0 else 160)),
                        exit = fadeOut(tween(if (reduceMotion) 0 else 120))
                    ) {
                        val hasQuery = uiState.searchQuery.isNotBlank()
                        val inlineSharedMod = if (!useHeaderShared && !reduceMotion) {
                            with(this@SharedTransitionLayout) {
                                Modifier.sharedBounds(
                                    sharedContentState = rememberSharedContentState(key = "clients_search_container"),
                                    animatedVisibilityScope = this@AnimatedVisibility,
                                    clipInOverlayDuringTransition = OverlayClip(CircleShape)
                                )
                            }
                        } else {
                            Modifier
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .then(inlineSharedMod)
                                .clip(CircleShape)
                                .glassTopHighlight(shape = CircleShape, strokeWidth = 1.dp, intensity = 0.85f)
                                .clickable {
                                    if (VisualPrefs.tactile) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    searchOriginIsHeader = false
                                    isSearchOpen = true
                                }
                                .testTag("clients_inline_search_bar")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(start = 16.dp, end = if (hasQuery) 4.dp else 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = if (hasQuery) uiState.searchQuery else "Buscar cliente, servicio o proveedor…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (hasQuery) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (hasQuery) {
                                    IconButton(
                                        onClick = { viewModel.updateSearchQuery("") },
                                        modifier = Modifier.testTag("clients_clear_search")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Limpiar búsqueda",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            uiState.errorMessage?.let { err ->
                item(key = "clients_error_banner") {
                    ErrorBanner(
                        message = err,
                        actionLabel = "Reintentar",
                        onAction = { viewModel.refreshFromSheet(context, allowInteractivePrompt = true) }
                    )
                }
            }

            if (uiState.isLoading && uiState.allEntries.isEmpty()) {
                item(key = "clients_loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
            } else {
                val clients = uiState.filteredClients
                val formerClients = uiState.filteredFormerClients
                val personal = uiState.filteredPersonalAccounts

                item(key = "clients_view_mode_selector") {
                    ClientsViewModeSelector(
                        selectedMode = uiState.viewMode,
                        onSelectMode = viewModel::setViewMode,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                if (uiState.viewMode == ClientsViewMode.SUMMARY) {
                    item(key = "payment_history") {
                        OutlinedButton(onClick = { showPaymentHistory = true }, modifier = Modifier.padding(horizontal = 16.dp)) {
                            Text("Historial de pagos")
                        }
                    }
                    item(key = "monthly_catalog_profit") {
                        MonthlyCatalogProfitCard(
                            result = monthlyProfit,
                            selectedProvider = providerSelection,
                            onSelectProvider = { key, id, provider ->
                                profitPrefs.edit().putString("$key:$id", provider).apply()
                                profitRevision++
                            },
                            onLinks = { showServiceLinks = true },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
                item(key = "clients_section_header") {
                    SectionHeaderRow(
                        title = "Clientes Activos",
                        icon = Icons.Rounded.People,
                        trailingText = if (uiState.dueAlertCount > 0) {
                            "${clients.size} · ${uiState.dueAlertCount} por atender"
                        } else {
                            "${clients.size}"
                        }
                    )
                }

                if (clients.isEmpty()) {
                    item(key = "clients_empty") {
                        Text(
                            text = if (uiState.searchQuery.isNotBlank()) {
                                "Sin clientes activos coincidentes para «${uiState.searchQuery}»."
                            } else {
                                "No se encontraron clientes activos en el primer bloque de la hoja."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                        )
                    }
                } else {
                    if (uiState.viewMode == ClientsViewMode.SUMMARY) {
                        item(key = "clients_quick_summary_card") {
                            ClientsQuickSummaryCard(
                                entries = clients,
                                baseRateCup = uiState.baseRateCup,
                                clientSurchargeCup = uiState.clientSurchargeCup,
                                today = uiState.today,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }

                    items(clients, key = { "${uiState.viewMode.name}_${it.stableKey}" }) { entry ->
                        val sharedMod = if (!reduceMotion) {
                            with(this@SharedTransitionLayout) {
                                Modifier.sharedBounds(
                                    sharedContentState = rememberSharedContentState(key = "client_card_${entry.stableKey}"),
                                    animatedVisibilityScope = this@AnimatedContent,
                                    boundsTransform = androidx.compose.animation.BoundsTransform { _, _ -> GelMotion.smooth() },
                                    resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds()
                                )
                            }
                        } else {
                            Modifier
                        }
                        val openDetail = {
                            activeModal = ClientsModalState.Detail(entry = entry, alertStage = null)
                        }
                        val openPaymentDialog = {
                            paymentTarget = entry
                            paymentDateDraft = SubscriptionDateParser.formatDdMmYyyy(uiState.today)
                            paymentDateError = null
                        }
                        SwipeActions(
                            payment = { if (!uiState.isUpdatingPayment) openPaymentDialog() },
                            contact = { viewModel.openWhatsAppFor(entry) }
                        ) {
                            when (uiState.viewMode) {
                                ClientsViewMode.CARDS -> SubscriptionEntryCard(
                                    entry = entry,
                                    baseRateCup = uiState.baseRateCup,
                                    clientSurchargeCup = uiState.clientSurchargeCup,
                                    today = uiState.today,
                                    isUpdatingPayment = uiState.isUpdatingPayment,
                                    onOpenDetail = openDetail,
                                    onWhatsApp = { viewModel.openWhatsAppFor(entry) },
                                    onCopy = { viewModel.copyMessageFor(entry) },
                                    onRegisterPayment = openPaymentDialog,
                                    partModifier = { part -> Modifier.optionalSharedPartBounds("client_${entry.stableKey}", part, this@SharedTransitionLayout, this@AnimatedContent) },
                                    modifier = Modifier
                                        .padding(horizontal = 16.dp)
                                        .then(sharedMod)
                                )
                                ClientsViewMode.COMPACT -> CompactSubscriptionRow(
                                    entry = entry,
                                    baseRateCup = uiState.baseRateCup,
                                    clientSurchargeCup = uiState.clientSurchargeCup,
                                    today = uiState.today,
                                    isUpdatingPayment = uiState.isUpdatingPayment,
                                    onOpenDetail = openDetail,
                                    onWhatsApp = { viewModel.openWhatsAppFor(entry) },
                                    onRegisterPayment = openPaymentDialog,
                                    partModifier = { part -> Modifier.optionalSharedPartBounds("client_${entry.stableKey}", part, this@SharedTransitionLayout, this@AnimatedContent) },
                                    modifier = Modifier
                                        .padding(horizontal = 16.dp)
                                        .then(sharedMod)
                                )
                                ClientsViewMode.SUMMARY -> SummarySubscriptionRow(
                                    entry = entry,
                                    baseRateCup = uiState.baseRateCup,
                                    clientSurchargeCup = uiState.clientSurchargeCup,
                                    today = uiState.today,
                                    isUpdatingPayment = uiState.isUpdatingPayment,
                                    onOpenDetail = openDetail,
                                    onWhatsApp = { viewModel.openWhatsAppFor(entry) },
                                    onRegisterPayment = openPaymentDialog,
                                    partModifier = { part -> Modifier.optionalSharedPartBounds("client_${entry.stableKey}", part, this@SharedTransitionLayout, this@AnimatedContent) },
                                    modifier = Modifier
                                        .padding(horizontal = 16.dp)
                                        .then(sharedMod)
                                )
                            }
                        }
                    }
                }

                item(key = "former_clients_section_header") {
                    Spacer(Modifier.height(4.dp))
                    SectionHeaderRow(
                        title = "Antiguos Clientes",
                        icon = Icons.Rounded.History,
                        trailingText = "${formerClients.size}"
                    )
                }

                if (formerClients.isEmpty()) {
                    item(key = "former_clients_empty") {
                        Text(
                            text = if (uiState.searchQuery.isNotBlank()) {
                                "Sin antiguos clientes coincidentes."
                            } else {
                                "Separa el segundo bloque en la hoja con una fila en blanco para tus antiguos clientes."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                        )
                    }
                } else {
                    items(formerClients, key = { "${uiState.viewMode.name}_${it.stableKey}" }) { entry ->
                        val sharedMod = if (!reduceMotion) {
                            with(this@SharedTransitionLayout) {
                                Modifier.sharedBounds(
                                    sharedContentState = rememberSharedContentState(key = "client_card_${entry.stableKey}"),
                                    animatedVisibilityScope = this@AnimatedContent,
                                    boundsTransform = androidx.compose.animation.BoundsTransform { _, _ -> GelMotion.smooth() },
                                    resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds()
                                )
                            }
                        } else {
                            Modifier
                        }
                        val openDetail = {
                            activeModal = ClientsModalState.Detail(entry = entry, alertStage = null)
                        }
                        val openPaymentDialog = {
                            paymentTarget = entry
                            paymentDateDraft = SubscriptionDateParser.formatDdMmYyyy(uiState.today)
                            paymentDateError = null
                        }
                        when (uiState.viewMode) {
                            ClientsViewMode.CARDS -> SubscriptionEntryCard(
                                entry = entry,
                                baseRateCup = uiState.baseRateCup,
                                clientSurchargeCup = uiState.clientSurchargeCup,
                                today = uiState.today,
                                isUpdatingPayment = uiState.isUpdatingPayment,
                                onOpenDetail = openDetail,
                                onWhatsApp = { viewModel.openWhatsAppFor(entry) },
                                onCopy = { viewModel.copyMessageFor(entry) },
                                onRegisterPayment = openPaymentDialog,
                                partModifier = { part -> Modifier.optionalSharedPartBounds("client_${entry.stableKey}", part, this@SharedTransitionLayout, this@AnimatedContent) },
                                modifier = Modifier
                                    .padding(horizontal = 16.dp)
                                    .then(sharedMod)
                            )
                            ClientsViewMode.COMPACT -> CompactSubscriptionRow(
                                entry = entry,
                                baseRateCup = uiState.baseRateCup,
                                clientSurchargeCup = uiState.clientSurchargeCup,
                                today = uiState.today,
                                isUpdatingPayment = uiState.isUpdatingPayment,
                                onOpenDetail = openDetail,
                                onWhatsApp = { viewModel.openWhatsAppFor(entry) },
                                onRegisterPayment = openPaymentDialog,
                                partModifier = { part -> Modifier.optionalSharedPartBounds("client_${entry.stableKey}", part, this@SharedTransitionLayout, this@AnimatedContent) },
                                modifier = Modifier
                                    .padding(horizontal = 16.dp)
                                    .then(sharedMod)
                            )
                            ClientsViewMode.SUMMARY -> SummarySubscriptionRow(
                                entry = entry,
                                baseRateCup = uiState.baseRateCup,
                                clientSurchargeCup = uiState.clientSurchargeCup,
                                today = uiState.today,
                                isUpdatingPayment = uiState.isUpdatingPayment,
                                onOpenDetail = openDetail,
                                onWhatsApp = { viewModel.openWhatsAppFor(entry) },
                                onRegisterPayment = openPaymentDialog,
                                partModifier = { part -> Modifier.optionalSharedPartBounds("client_${entry.stableKey}", part, this@SharedTransitionLayout, this@AnimatedContent) },
                                modifier = Modifier
                                    .padding(horizontal = 16.dp)
                                    .then(sharedMod)
                            )
                        }
                    }
                }

                item(key = "personal_section_header") {
                    Spacer(Modifier.height(4.dp))
                    SectionHeaderRow(
                        title = "Mis servicios",
                        icon = Icons.Rounded.AccountCircle,
                        trailingText = "${personal.size}"
                    )
                }

                if (personal.isEmpty()) {
                    item(key = "personal_empty") {
                        Text(
                            text = if (uiState.searchQuery.isNotBlank()) {
                                "Sin servicios propios coincidentes."
                            } else {
                                "Agrega una segunda fila en blanco después de Antiguos Clientes para separar tus servicios propios."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                        )
                    }
                } else {
                    items(personal, key = { "${uiState.viewMode.name}_${it.stableKey}" }) { entry ->
                        val sharedMod = if (!reduceMotion) {
                            with(this@SharedTransitionLayout) {
                                Modifier.sharedBounds(
                                    sharedContentState = rememberSharedContentState(key = "client_card_${entry.stableKey}"),
                                    animatedVisibilityScope = this@AnimatedContent,
                                    boundsTransform = androidx.compose.animation.BoundsTransform { _, _ -> GelMotion.smooth() },
                                    resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds()
                                )
                            }
                        } else {
                            Modifier
                        }
                        val openDetail = {
                            activeModal = ClientsModalState.Detail(entry = entry, alertStage = null)
                        }
                        val openPaymentDialog = {
                            paymentTarget = entry
                            paymentDateDraft = SubscriptionDateParser.formatDdMmYyyy(uiState.today)
                            paymentDateError = null
                        }
                        when (uiState.viewMode) {
                            ClientsViewMode.CARDS -> SubscriptionEntryCard(
                                entry = entry,
                                baseRateCup = uiState.baseRateCup,
                                clientSurchargeCup = uiState.clientSurchargeCup,
                                today = uiState.today,
                                isUpdatingPayment = uiState.isUpdatingPayment,
                                onOpenDetail = openDetail,
                                onWhatsApp = { viewModel.openWhatsAppFor(entry) },
                                onCopy = { viewModel.copyMessageFor(entry) },
                                onRegisterPayment = openPaymentDialog,
                                partModifier = { part -> Modifier.optionalSharedPartBounds("client_${entry.stableKey}", part, this@SharedTransitionLayout, this@AnimatedContent) },
                                modifier = Modifier
                                    .padding(horizontal = 16.dp)
                                    .then(sharedMod)
                            )
                            ClientsViewMode.COMPACT -> CompactSubscriptionRow(
                                entry = entry,
                                baseRateCup = uiState.baseRateCup,
                                clientSurchargeCup = uiState.clientSurchargeCup,
                                today = uiState.today,
                                isUpdatingPayment = uiState.isUpdatingPayment,
                                onOpenDetail = openDetail,
                                onWhatsApp = { viewModel.openWhatsAppFor(entry) },
                                onRegisterPayment = openPaymentDialog,
                                partModifier = { part -> Modifier.optionalSharedPartBounds("client_${entry.stableKey}", part, this@SharedTransitionLayout, this@AnimatedContent) },
                                modifier = Modifier
                                    .padding(horizontal = 16.dp)
                                    .then(sharedMod)
                            )
                            ClientsViewMode.SUMMARY -> SummarySubscriptionRow(
                                entry = entry,
                                baseRateCup = uiState.baseRateCup,
                                clientSurchargeCup = uiState.clientSurchargeCup,
                                today = uiState.today,
                                isUpdatingPayment = uiState.isUpdatingPayment,
                                onOpenDetail = openDetail,
                                onWhatsApp = { viewModel.openWhatsAppFor(entry) },
                                onRegisterPayment = openPaymentDialog,
                                partModifier = { part -> Modifier.optionalSharedPartBounds("client_${entry.stableKey}", part, this@SharedTransitionLayout, this@AnimatedContent) },
                                modifier = Modifier
                                    .padding(horizontal = 16.dp)
                                    .then(sharedMod)
                            )
                        }
                    }
                }
            }
        }

        if (uiState.isGoogleConnected) {
            val fabBottomPad by animateDpAsState(
                targetValue = if (!useRail && !isImeVisible) 96.dp else 20.dp,
                animationSpec = GelMotion.snappy(),
                label = "clients_fab_ime_bottom_pad"
            )
            val fabShape = FloatingActionButtonDefaults.smallExtendedFabShape
            val fabSharedMod = if (!reduceMotion) {
                with(this@SharedTransitionLayout) {
                    Modifier.sharedBounds(
                        sharedContentState = rememberSharedContentState(key = "clients_new_client_fab"),
                        animatedVisibilityScope = this@AnimatedContent,
                        resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
                        clipInOverlayDuringTransition = OverlayClip(fabShape)
                    )
                }
            } else {
                Modifier
            }
            SmallExtendedFloatingActionButton(
                text = { Text("Nuevo cliente") },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                onClick = {
                    activeModal = ClientsModalState.NewClient
                },
                expanded = isFabExpanded || isImeVisible,
                shape = fabShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(end = 16.dp, bottom = fabBottomPad)
                    .then(fabSharedMod)
                    .glassTopHighlight(
                        shape = fabShape,
                        strokeWidth = 1.2.dp,
                        intensity = 0.95f
                    )
                    .testTag("clients_new_client_fab")
            )
        }

        FloatingTopBlurHeader(
            hazeState = headerHazeState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .onSizeChanged { headerHeightPx = it.height }
        ) {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Servicios",
                            style = responsiveTitle(listState),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = when {
                                uiState.connectedEmail.isNotBlank() -> uiState.connectedEmail
                                uiState.isGoogleConnected -> "Hoja $GESTION_SUBSCRIPTORES_TAB"
                                uiState.allEntries.isNotEmpty() -> "Copia local sin conexión"
                                else -> "Conecta Google"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onOpenDrawer,
                        modifier = Modifier.testTag("clients_open_drawer_button")
                    ) {
                        Icon(
                            Icons.Rounded.Menu,
                            contentDescription = "Abrir menú",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showServiceLinks = true },
                        modifier = Modifier.testTag("clients_service_links_button")
                    ) {
                        Icon(Icons.Rounded.Link, contentDescription = "Configurar vínculos de servicios")
                    }
                    AnimatedContent(
                        targetState = showSearchInHeader,
                        transitionSpec = {
                            val dur = if (reduceMotion) 0 else 220
                            fadeIn(tween(dur)) togetherWith fadeOut(tween(dur)) using SizeTransform(clip = false)
                        },
                        modifier = Modifier.let { base ->
                            if (!reduceMotion && VisualPrefs.blur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && headerSwapBlur.value > 0.2f) {
                                base.blur(headerSwapBlur.value.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                            } else {
                                base
                            }
                        },
                        label = "clients_header_search_swap"
                    ) { showSearch ->
                        if (showSearch) {
                            AnimatedVisibility(
                                visible = !isSearchOpen,
                                enter = fadeIn(tween(if (reduceMotion) 0 else 160)),
                                exit = fadeOut(tween(if (reduceMotion) 0 else 120))
                            ) {
                                val sharedBtnMod = if (useHeaderShared && !reduceMotion) {
                                    with(this@SharedTransitionLayout) {
                                        Modifier.sharedBounds(
                                            sharedContentState = rememberSharedContentState(key = "clients_search_container"),
                                            animatedVisibilityScope = this@AnimatedVisibility,
                                            clipInOverlayDuringTransition = OverlayClip(CircleShape)
                                        )
                                    }
                                } else {
                                    Modifier
                                }
                                IconButton(
                                    onClick = {
                                        if (VisualPrefs.tactile) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        searchOriginIsHeader = true
                                        isSearchOpen = true
                                    },
                                    modifier = Modifier
                                        .then(sharedBtnMod)
                                        .testTag("clients_header_search_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = if (uiState.searchQuery.isNotBlank()) "Buscar (${uiState.searchQuery})" else "Buscar",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        } else {
                            Spacer(Modifier.size(0.dp))
                        }
                    }
                    if (hasDataOrAccount) {
                        IconButton(
                            enabled = !uiState.isLoading,
                            onClick = { viewModel.refreshFromSheet(context, allowInteractivePrompt = true) },
                            modifier = Modifier.testTag("clients_refresh_button")
                        ) {
                            if (uiState.isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                Icon(
                                    Icons.Rounded.Refresh,
                                    contentDescription = "Refrescar desde Google Sheets",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                windowInsets = WindowInsets(0, 0, 0, 0)
            )
        }

        // Solid full-screen search overlay morphed from inline pill or header icon (matching Catálogo)
        AnimatedVisibility(
            visible = isSearchOpen,
            enter = fadeIn(tween(if (reduceMotion) 0 else 180)),
            exit = fadeOut(tween(if (reduceMotion) 0 else 150)),
            modifier = Modifier.fillMaxSize()
        ) {
            val focusRequester = remember { FocusRequester() }
            val keyboardController = LocalSoftwareKeyboardController.current
            LaunchedEffect(Unit) {
                focusRequester.requestFocus()
            }
            val sharedOverlayMod = if (!reduceMotion) {
                with(this@SharedTransitionLayout) {
                    Modifier.sharedBounds(
                        sharedContentState = rememberSharedContentState(key = "clients_search_container"),
                        animatedVisibilityScope = this@AnimatedVisibility,
                        clipInOverlayDuringTransition = OverlayClip(RoundedCornerShape(0.dp))
                    )
                }
            } else {
                Modifier
            }
            val activeQuery = uiState.searchQuery.trim()
            val liveMatches = remember(activeQuery, uiState.allEntries, monthlyProfit) {
                if (activeQuery.isEmpty()) uiState.allEntries.take(15)
                else {
                    val lower = activeQuery.lowercase(Locale.ROOT)
                    val providerMatches = monthlyProfit.lines.asSequence()
                        .filter { line -> line.product?.providerPrices?.any {
                            it.providerName.contains(lower, ignoreCase = true)
                        } == true }
                        .map { it.entry.stableKey }.toSet()
                    uiState.allEntries.filter { entry ->
                        entry.clientName.lowercase(Locale.ROOT).contains(lower) ||
                            entry.service.lowercase(Locale.ROOT).contains(lower) ||
                            entry.accountEmail.lowercase(Locale.ROOT).contains(lower) ||
                            entry.phone.contains(lower) ||
                            entry.stableKey in providerMatches
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxSize()
                    .then(sharedOverlayMod)
                    .testTag("clients_fullscreen_search_overlay")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .imePadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .glassTopHighlight(shape = CircleShape, strokeWidth = 1.15.dp, intensity = 0.90f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        keyboardController?.hide()
                                        isSearchOpen = false
                                    },
                                    modifier = Modifier.testTag("clients_close_search_button")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "Cerrar búsqueda",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 4.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (uiState.searchQuery.isEmpty()) {
                                        Text(
                                            "Buscar cliente, servicio o proveedor…",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    BasicTextField(
                                        value = uiState.searchQuery,
                                        onValueChange = viewModel::updateSearchQuery,
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                        keyboardActions = KeyboardActions(
                                            onSearch = {
                                                keyboardController?.hide()
                                                isSearchOpen = false
                                            }
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .focusRequester(focusRequester)
                                            .testTag("clients_search_input")
                                    )
                                }
                                if (uiState.searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { viewModel.updateSearchQuery("") },
                                        modifier = Modifier.testTag("clients_overlay_clear_search")
                                    ) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = "Limpiar búsqueda",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (activeQuery.isNotEmpty() && liveMatches.isNotEmpty()) {
                            item(key = "clients_result_count") {
                                Text("${liveMatches.size} resultados", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        if (liveMatches.isEmpty()) {
                            item(key = "clients_search_no_results") {
                                Text(
                                    text = "Sin coincidencias para «$activeQuery».",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 24.dp, horizontal = 8.dp)
                                )
                            }
                        } else {
                            items(liveMatches, key = { "search_${it.stableKey}" }) { entry ->
                                CompactSubscriptionRow(
                                    entry = entry,
                                    baseRateCup = uiState.baseRateCup,
                                    clientSurchargeCup = uiState.clientSurchargeCup,
                                    today = uiState.today,
                                    isUpdatingPayment = uiState.isUpdatingPayment,
                                    onOpenDetail = {
                                        keyboardController?.hide()
                                        isSearchOpen = false
                                        activeModal = ClientsModalState.Detail(entry = entry, alertStage = null)
                                    },
                                    onWhatsApp = { viewModel.openWhatsAppFor(entry) },
                                    onRegisterPayment = {
                                        keyboardController?.hide()
                                        isSearchOpen = false
                                        paymentTarget = entry
                                        paymentDateDraft = SubscriptionDateParser.formatDdMmYyyy(uiState.today)
                                        paymentDateError = null
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
                    }
                }

                is ClientsModalState.Detail -> {
                    val detailTarget = modalState.entry
                    val alertStage = modalState.alertStage
                    BackHandler {
                        activeModal = ClientsModalState.None
                    }
                    val cardSharedMod = if (!reduceMotion) {
                        with(this@SharedTransitionLayout) {
                            Modifier.sharedBounds(
                                sharedContentState = rememberSharedContentState(key = "client_card_${detailTarget.stableKey}"),
                                animatedVisibilityScope = this@AnimatedContent,
                                resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds
                            )
                        }
                    } else {
                        Modifier
                    }
                    ClientDetailModalOverlay(
                        entry = detailTarget,
                        alertStage = alertStage,
                        baseRateCup = uiState.baseRateCup,
                        clientSurchargeCup = uiState.clientSurchargeCup,
                        today = uiState.today,
                        isUpdatingPayment = uiState.isUpdatingPayment,
                        onDismiss = {
                            activeModal = ClientsModalState.None
                        },
                        onCopyPhone = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cb?.setPrimaryClip(ClipData.newPlainText("Teléfono", detailTarget.phone))
                        },
                        onSendAdvanceNotice = {
                            viewModel.openWhatsAppFor(detailTarget, WhatsAppMessageComposer.ReminderKind.ADVANCE_4D)
                        },
                        onSendInvoice = {
                            viewModel.openWhatsAppFor(detailTarget, WhatsAppMessageComposer.ReminderKind.INVOICE_2D)
                        },
                        onCopyMessage = {
                            val kind = when (alertStage) {
                                ClientAlertStage.ADVANCE_4D -> WhatsAppMessageComposer.ReminderKind.ADVANCE_4D
                                ClientAlertStage.INVOICE_2D -> WhatsAppMessageComposer.ReminderKind.INVOICE_2D
                                null -> WhatsAppMessageComposer.ReminderKind.AUTO
                            }
                            viewModel.copyMessageFor(detailTarget, kind)
                        },
                        onRegisterPayment = {
                            activeModal = ClientsModalState.None
                            paymentTarget = detailTarget
                            paymentDateDraft = SubscriptionDateParser.formatDdMmYyyy(uiState.today)
                            paymentDateError = null
                        },
                        cardModifier = cardSharedMod,
                        partModifier = { part -> Modifier.optionalSharedPartBounds("client_${detailTarget.stableKey}", part, this@SharedTransitionLayout, this@AnimatedContent) }
                    )
                }

                ClientsModalState.NewClient -> {
                    BackHandler(enabled = !uiState.isAddingClient) {
                        activeModal = ClientsModalState.None
                    }
                    val fabModalSharedMod = if (!reduceMotion) {
                        with(this@SharedTransitionLayout) {
                            Modifier.sharedBounds(
                                sharedContentState = rememberSharedContentState(key = "clients_new_client_fab"),
                                animatedVisibilityScope = this@AnimatedContent,
                                resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds
                            )
                        }
                    } else {
                        Modifier
                    }
                    NewClientModalOverlay(
                        initialDate = SubscriptionDateParser.formatDdMmYyyy(uiState.today),
                        eligibleProducts = eligibleServiceProducts,
                        isAddingClient = uiState.isAddingClient,
                        onDismiss = {
                            if (!uiState.isAddingClient) {
                                activeModal = ClientsModalState.None
                            }
                        },
                        onSubmit = { req, linkedProduct, isManual ->
                            viewModel.addNewClient(context, req) {
                                if (linkedProduct != null && isManual) {
                                    viewModel.saveServiceProductLink(
                                        context = context,
                                        serviceName = req.service,
                                        productId = linkedProduct.product.id,
                                        overridePriceUsd = req.amountUsd
                                    )
                                }
                                activeModal = ClientsModalState.None
                            }
                        },
                        cardModifier = fabModalSharedMod
                    )
                }

                is ClientsModalState.StatusList -> {
                    BackHandler {
                        activeModal = ClientsModalState.None
                    }
                    val statusSharedMod = if (!reduceMotion) {
                        with(this@SharedTransitionLayout) {
                            Modifier.sharedBounds(
                                sharedContentState = rememberSharedContentState(key = "clients_status_modal_${modalState.initialTab.name}"),
                                animatedVisibilityScope = this@AnimatedContent,
                                resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds
                            )
                        }
                    } else {
                        Modifier
                    }
                    StatusClientsModalOverlay(
                        initialTab = modalState.initialTab,
                        allEntries = uiState.allEntries,
                        eligibleProducts = eligibleServiceProducts,
                        serviceLinks = uiState.serviceProductLinks,
                        baseRateCup = uiState.baseRateCup,
                        clientSurchargeCup = uiState.clientSurchargeCup,
                        today = uiState.today,
                        isUpdatingPayment = uiState.isUpdatingPayment,
                        onDismiss = { activeModal = ClientsModalState.None },
                        onOpenDetail = { entry ->
                            activeModal = ClientsModalState.Detail(entry = entry, alertStage = null)
                        },
                        onWhatsApp = { entry -> viewModel.openWhatsAppFor(entry) },
                        onRegisterPayment = { entry ->
                            activeModal = ClientsModalState.None
                            paymentTarget = entry
                            paymentDateDraft = SubscriptionDateParser.formatDdMmYyyy(uiState.today)
                            paymentDateError = null
                        },
                        cardModifier = statusSharedMod
                    )
                }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 104.dp, start = 16.dp, end = 16.dp)
        )
    }

    if (showPaymentHistory) {
        WorkspaceHistoryDialog(context, payments = true, onDismiss = { showPaymentHistory = false },
            onRestore = { viewModel.restorePayment(context, it) })
    }
    if (showServiceCostsDialog) {
        ServiceCostsDialog(
            costs = uiState.serviceCosts,
            links = uiState.serviceProductLinks,
            eligibleProducts = eligibleServiceProducts,
            missingServices = monthlyProfit.summary.missingServices,
            fileHint = remember(context) { ServiceCostCodec.filePathHint(context) },
            onSaveCost = { name, cost -> viewModel.saveServiceCost(context, name, cost) },
            onDeleteCost = { name -> viewModel.removeServiceCost(context, name) },
            onOpenLinks = { name ->
                linkTarget = name
                showServiceCostsDialog = false
                showServiceLinks = true
            },
            onDismiss = { showServiceCostsDialog = false }
        )
    }

    if (showServiceLinks) {
        ServiceLinksManager(viewModel, eligibleServiceProducts, linkTarget) {
            linkTarget = null
            showServiceLinks = false
        }
    }

    paymentTarget?.let { target ->
        ExpressiveAlertDialog(
            onDismissRequest = { if (!uiState.isUpdatingPayment) paymentTarget = null },
            title = { Text("Registrar pago") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${target.clientName} · ${target.service}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Fecha actual: ${target.startDateRaw}. Solo se actualizará la fecha de inicio en Google Sheets; se conservará la fórmula de vencimiento y los demás datos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = paymentDateDraft,
                        onValueChange = {
                            paymentDateDraft = it
                            paymentDateError = null
                        },
                        label = { Text("Nueva fecha de inicio (DD/MM/YYYY)") },
                        placeholder = { Text(SubscriptionDateParser.formatDdMmYyyy(uiState.today)) },
                        singleLine = true,
                        isError = paymentDateError != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("payment_date_input")
                    )
                    paymentDateError?.let { err ->
                        Text(
                            text = err,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !uiState.isUpdatingPayment,
                    onClick = {
                        if (!SubscriptionDateParser.isValidDdMmYyyy(paymentDateDraft)) {
                            paymentDateError = "Usa una fecha válida DD/MM/YYYY."
                        } else {
                            val clean = paymentDateDraft.trim()
                            close {
                                paymentTarget = null
                                viewModel.registerPayment(context, target, clean)
                            }
                        }
                    },
                    modifier = Modifier.testTag("confirm_register_payment_button")
                ) {
                    Text("Confirmar pago")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !uiState.isUpdatingPayment,
                    onClick = { close { paymentTarget = null } }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun ErrorBanner(
    message: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    val semantic = LocalSemanticColors.current
    Surface(
        color = semantic.outOfStockContainer,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("clients_error_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = semantic.outOfStock,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = semantic.outOfStock,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onAction) {
                Text(actionLabel, color = semantic.outOfStock)
            }
        }
    }
}

@Composable
private fun resolveStatusBadge(
    entry: SubscriptionEntry,
    today: java.time.LocalDate
): QuadStatus {
    val semantic = LocalSemanticColors.current
    val status = entry.status(today)
    val days = entry.daysUntilDue(today)

    return when (status) {
        SubscriptionStatus.OVERDUE_OR_TODAY -> {
            val txt = when {
                days != null && days < 0L -> "Venció hace ${-days} d"
                else -> "Vence hoy"
            }
            QuadStatus(semantic.outOfStock, semantic.outOfStockContainer, Icons.Rounded.ErrorOutline, txt)
        }
        SubscriptionStatus.DUE_SOON -> {
            val txt = if (days == 1L) "Vence mañana" else "En ${days ?: 2} días"
            QuadStatus(semantic.onOrder, semantic.onOrderContainer, Icons.Rounded.WarningAmber, txt)
        }
        SubscriptionStatus.ACTIVE -> {
            val txt = if (days != null) "Activo · $days d" else "Activo"
            QuadStatus(semantic.available, semantic.availableContainer, Icons.Rounded.CheckCircle, txt)
        }
        SubscriptionStatus.UNKNOWN -> {
            QuadStatus(
                MaterialTheme.colorScheme.onSurfaceVariant,
                MaterialTheme.colorScheme.surfaceContainerHigh,
                Icons.Rounded.Schedule,
                "Sin fecha"
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ClientsViewModeSelector(
    selectedMode: ClientsViewMode,
    onSelectMode: (ClientsViewMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val modes = listOf(ClientsViewMode.SUMMARY, ClientsViewMode.CARDS, ClientsViewMode.COMPACT)
        modes.forEachIndexed { index, mode ->
            val selected = selectedMode == mode
            val shapes = when (index) {
                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                modes.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
            }
            val icon = when (mode) {
                ClientsViewMode.CARDS -> Icons.Rounded.ViewAgenda
                ClientsViewMode.COMPACT -> Icons.Rounded.ViewHeadline
                ClientsViewMode.SUMMARY -> Icons.Rounded.Assessment
            }
            ToggleButton(
                checked = selected,
                onCheckedChange = { onSelectMode(mode) },
                shapes = shapes,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                colors = ToggleButtonDefaults.colors(
                    containerColor = colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                    contentColor = colorScheme.onSurfaceVariant,
                    checkedContainerColor = colorScheme.primary,
                    checkedContentColor = colorScheme.onPrimary
                ),
                modifier = Modifier
                    .weight(choiceWeight(selected))
                    .height(48.dp)
                    .semantics { role = Role.RadioButton }
                    .testTag("clients_view_${mode.name}")
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = mode.label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ClientsTopOverviewCard(
    upToDateCount: Int,
    dueSoonCount: Int,
    overdueCount: Int,
    totalClientsCount: Int,
    profitSummary: ServiceProfitSummary,
    baseRateCup: Double?,
    clientSurchargeCup: Double,
    onOpenServiceCosts: () -> Unit,
    onOpenStatusList: (ClientStatusTab) -> Unit,
    pillSharedModifier: @Composable (ClientStatusTab) -> Modifier,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSemanticColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .liquidGlass(shape = RoundedCornerShape(22.dp))
            .padding(12.dp)
            .testTag("clients_top_overview_card"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OverviewMetricPill(
                icon = Icons.Rounded.CheckCircle,
                label = "Al día",
                value = upToDateCount.toString(),
                fg = semantic.available,
                bg = semantic.availableContainer,
                onClick = { onOpenStatusList(ClientStatusTab.UP_TO_DATE) },
                modifier = Modifier
                    .weight(1f)
                    .then(pillSharedModifier(ClientStatusTab.UP_TO_DATE))
                    .testTag("clients_overview_pill_up_to_date")
            )
            OverviewMetricPill(
                icon = Icons.Rounded.Schedule,
                label = "Próximos",
                value = dueSoonCount.toString(),
                fg = semantic.onOrder,
                bg = semantic.onOrderContainer,
                onClick = { onOpenStatusList(ClientStatusTab.DUE_SOON) },
                modifier = Modifier
                    .weight(1f)
                    .then(pillSharedModifier(ClientStatusTab.DUE_SOON))
                    .testTag("clients_overview_pill_due_soon")
            )
            OverviewMetricPill(
                icon = Icons.Rounded.ErrorOutline,
                label = "Vencidos",
                value = overdueCount.toString(),
                fg = semantic.outOfStock,
                bg = semantic.outOfStockContainer,
                onClick = { onOpenStatusList(ClientStatusTab.OVERDUE) },
                modifier = Modifier
                    .weight(1f)
                    .then(pillSharedModifier(ClientStatusTab.OVERDUE))
                    .testTag("clients_overview_pill_overdue")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.People,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Total ($totalClientsCount)",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    Text(
                        text = SubscriptionPricing.formatUsd(profitSummary.totalRevenueUsd),
                        style = PriceMonoMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    if (profitSummary.totalRevenueCup != null) {
                        Text(
                            text = SubscriptionPricing.formatCupSpaceSeparated(profitSummary.totalRevenueCup),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onOpenServiceCosts)
                    .testTag("clients_profit_tile")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TrendingUp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (profitSummary.matchedCostClientsCount < profitSummary.totalClientsCount) "Ganancia parcial" else "Ganancia mensual",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Configurar costos de servicios",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    val amount = if (profitSummary.hasAnyConfiguredProfit) {
                        profitSummary.totalProfitUsd?.let { String.format(Locale.US, "%.2f USD", it) } ?: "—"
                    } else "Configurar"
                    val quiet = LocalGlassSettings.current.reduceMotion
                    AnimatedContent(amount, transitionSpec = {
                        if (quiet) androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
                        else fadeIn(tween(VisualPrefs.ms(180))) togetherWith fadeOut(tween(VisualPrefs.ms(120)))
                    }, label = "service_total") { value ->
                        Text(value, style = PriceMonoMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer, maxLines = 1)
                    }
                    val subtitle = when {
                        profitSummary.totalProfitCup != null ->
                            "${String.format(Locale.US, "%,.0f CUP", profitSummary.totalProfitCup)} · ${profitSummary.matchedCostClientsCount}/${profitSummary.totalClientsCount}"
                        profitSummary.hasAnyConfiguredProfit ->
                            "${profitSummary.matchedCostClientsCount}/${profitSummary.totalClientsCount} con costo"
                        else ->
                            "Toca para añadir costos"
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.80f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun OverviewMetricPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    fg: Color,
    bg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = bg,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = fg,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ClientsQuickSummaryCard(
    entries: List<SubscriptionEntry>,
    baseRateCup: Double?,
    clientSurchargeCup: Double,
    today: java.time.LocalDate,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSemanticColors.current
    val overdueCount = entries.count { it.status(today) == SubscriptionStatus.OVERDUE_OR_TODAY }
    val dueSoonCount = entries.count { it.status(today) == SubscriptionStatus.DUE_SOON }
    val activeCount = entries.count { it.status(today) == SubscriptionStatus.ACTIVE }
    val usdEntries = entries.mapNotNull { it.amountUsd }
    val totalUsd = if (usdEntries.isNotEmpty()) usdEntries.sum() else null
    val totalCup = if (baseRateCup != null) {
        val cupValues = entries.mapNotNull {
            SubscriptionPricing.totalCup(it.amountUsd, it.kind, baseRateCup, clientSurchargeCup)
        }
        if (cupValues.isNotEmpty()) cupValues.sum() else null
    } else {
        null
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .liquidGlass(shape = RoundedCornerShape(22.dp))
            .padding(14.dp)
            .testTag("clients_quick_summary_card"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SummaryStatPill(
                label = "Vencidos",
                value = overdueCount.toString(),
                fg = semantic.outOfStock,
                bg = semantic.outOfStockContainer,
                modifier = Modifier.weight(1f)
            )
            SummaryStatPill(
                label = "Por vencer",
                value = dueSoonCount.toString(),
                fg = semantic.onOrder,
                bg = semantic.onOrderContainer,
                modifier = Modifier.weight(1f)
            )
            SummaryStatPill(
                label = "Activos",
                value = activeCount.toString(),
                fg = semantic.available,
                bg = semantic.availableContainer,
                modifier = Modifier.weight(1f)
            )
        }
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Total filtrado",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = SubscriptionPricing.formatUsd(totalUsd),
                        style = PriceMonoMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (baseRateCup != null) {
                            "Estimado en CUP"
                        } else {
                            "Sin tasa base"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (totalCup != null) {
                            SubscriptionPricing.formatCup(totalCup)
                        } else {
                            "—"
                        },
                        style = PriceMonoMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryStatPill(
    label: String,
    value: String,
    fg: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = bg,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = fg,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CompactSubscriptionRow(
    entry: SubscriptionEntry,
    baseRateCup: Double?,
    clientSurchargeCup: Double,
    today: java.time.LocalDate,
    isUpdatingPayment: Boolean,
    onOpenDetail: () -> Unit,
    onWhatsApp: () -> Unit,
    onRegisterPayment: () -> Unit,
    modifier: Modifier = Modifier,
    partModifier: @Composable (String) -> Modifier = { Modifier }
) {
    val (badgeFg, badgeBg, badgeIcon, badgeText) = resolveStatusBadge(entry, today)
    val totalCup = SubscriptionPricing.totalCup(entry.amountUsd, entry.kind, baseRateCup, clientSurchargeCup)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .liquidGlass(shape = RoundedCornerShape(16.dp))
            .clickable(onClick = onOpenDetail)
            .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
            .testTag("client_compact_row_${entry.sheetRowNumber}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = entry.clientName.ifBlank { entry.service },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false).then(partModifier("name"))
                )
                Surface(color = badgeBg, shape = CircleShape, modifier = partModifier("status")) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = badgeIcon,
                            contentDescription = null,
                            tint = badgeFg,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = badgeFg,
                            maxLines = 1
                        )
                    }
                }
            }
            val meta = buildList {
                if (entry.service.isNotBlank()) add(entry.service)
                if (entry.dueDateRaw.isNotBlank()) add(entry.dueDateRaw)
                add(
                    if (totalCup != null) {
                        SubscriptionPricing.formatCup(totalCup)
                    } else {
                        SubscriptionPricing.formatUsd(entry.amountUsd)
                    }
                )
            }.joinToString(" · ")
            Text(
                text = meta,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (entry.kind != SubscriptionKind.PERSONAL) {
            IconButton(
                onClick = onWhatsApp,
                modifier = Modifier.testTag("client_compact_whatsapp_${entry.sheetRowNumber}")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Chat,
                    contentDescription = "Enviar recordatorio por WhatsApp",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        IconButton(
            enabled = !isUpdatingPayment,
            onClick = onRegisterPayment,
            modifier = Modifier.testTag("client_compact_payment_${entry.sheetRowNumber}")
        ) {
            Icon(
                imageVector = Icons.Rounded.Payments,
                contentDescription = "Registrar pago",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun SummarySubscriptionRow(
    entry: SubscriptionEntry,
    baseRateCup: Double?,
    clientSurchargeCup: Double,
    today: java.time.LocalDate,
    isUpdatingPayment: Boolean,
    onOpenDetail: () -> Unit,
    onWhatsApp: () -> Unit,
    onRegisterPayment: () -> Unit,
    modifier: Modifier = Modifier,
    partModifier: @Composable (String) -> Modifier = { Modifier }
) {
    val (badgeFg, badgeBg, badgeIcon, badgeText) = resolveStatusBadge(entry, today)
    val totalCup = SubscriptionPricing.totalCup(entry.amountUsd, entry.kind, baseRateCup, clientSurchargeCup)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .liquidGlass(shape = RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenDetail)
            .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp)
            .testTag("client_summary_row_${entry.sheetRowNumber}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = entry.clientName.ifBlank { entry.service },
                modifier = partModifier("name"),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Surface(color = badgeBg, shape = CircleShape, modifier = partModifier("status")) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = badgeIcon,
                        contentDescription = null,
                        tint = badgeFg,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = badgeFg,
                        maxLines = 1
                    )
                }
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = SubscriptionPricing.formatUsd(entry.amountUsd),
                modifier = partModifier("usd"),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            if (totalCup != null) {
                Text(
                    text = SubscriptionPricing.formatCup(totalCup),
                    modifier = partModifier("cup"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        if (entry.kind != SubscriptionKind.PERSONAL) {
            IconButton(
                onClick = onWhatsApp,
                modifier = Modifier.testTag("client_summary_whatsapp_${entry.sheetRowNumber}")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Chat,
                    contentDescription = "Enviar recordatorio por WhatsApp",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        } else {
            IconButton(
                enabled = !isUpdatingPayment,
                onClick = onRegisterPayment,
                modifier = Modifier.testTag("client_summary_payment_${entry.sheetRowNumber}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Payments,
                    contentDescription = "Registrar pago",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubscriptionEntryCard(
    entry: SubscriptionEntry,
    baseRateCup: Double?,
    clientSurchargeCup: Double,
    today: java.time.LocalDate,
    isUpdatingPayment: Boolean,
    onOpenDetail: () -> Unit,
    onWhatsApp: () -> Unit,
    onCopy: () -> Unit,
    onRegisterPayment: () -> Unit,
    modifier: Modifier = Modifier,
    partModifier: @Composable (String) -> Modifier = { Modifier }
) {
    val (badgeFg, badgeBg, badgeIcon, badgeText) = resolveStatusBadge(entry, today)

    val appliedRate = SubscriptionPricing.applicableRateCup(entry.kind, baseRateCup, clientSurchargeCup)
    val totalCup = SubscriptionPricing.totalCup(entry.amountUsd, entry.kind, baseRateCup, clientSurchargeCup)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .liquidGlass(shape = RoundedCornerShape(22.dp))
            .clickable(onClick = onOpenDetail)
            .padding(14.dp)
            .testTag("client_card_${entry.sheetRowNumber}"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = entry.clientName.ifBlank { entry.service },
                    modifier = partModifier("name"),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = entry.service.ifBlank { "Suscripción" },
                    modifier = partModifier("service"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                color = badgeBg,
                modifier = partModifier("status"),
                shape = CircleShape
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = badgeIcon,
                        contentDescription = null,
                        tint = badgeFg,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = badgeFg
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            if (entry.accountEmail.isNotBlank()) {
                Text(
                    text = entry.accountEmail,
                    modifier = partModifier("email"),
                    style = TechMonoStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            val datesLine = buildList {
                if (entry.startDateRaw.isNotBlank()) add("Inicio: ${entry.startDateRaw}")
                if (entry.dueDateRaw.isNotBlank()) add("Vence: ${entry.dueDateRaw}")
                if (entry.durationMonths != null) add("${entry.durationMonths} mes(es)")
            }.joinToString(" · ")
            if (datesLine.isNotEmpty()) {
                Text(
                    text = datesLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = SubscriptionPricing.formatUsd(entry.amountUsd),
                        modifier = partModifier("usd"),
                        style = PriceMonoMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (appliedRate != null) {
                            "Tasa: ${SubscriptionPricing.formatRate(appliedRate)} CUP/USD"
                        } else {
                            "Configura tasa en Ajustes"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = SubscriptionPricing.formatCup(totalCup),
                    modifier = partModifier("cup"),
                    style = PriceMonoMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (entry.kind != SubscriptionKind.PERSONAL) {
                FilledTonalButton(
                    onClick = onWhatsApp,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("client_whatsapp_${entry.sheetRowNumber}")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("WhatsApp")
                }
                OutlinedButton(
                    onClick = onCopy,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("client_copy_${entry.sheetRowNumber}")
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copiar")
                }
            }
            OutlinedButton(
                enabled = !isUpdatingPayment,
                onClick = onRegisterPayment,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("client_register_payment_${entry.sheetRowNumber}")
            ) {
                Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Registrar pago")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClientDetailModalOverlay(
    entry: SubscriptionEntry,
    alertStage: ClientAlertStage?,
    baseRateCup: Double?,
    clientSurchargeCup: Double,
    today: java.time.LocalDate,
    isUpdatingPayment: Boolean,
    onDismiss: () -> Unit,
    onCopyPhone: () -> Unit,
    onSendAdvanceNotice: () -> Unit,
    onSendInvoice: () -> Unit,
    onCopyMessage: () -> Unit,
    onRegisterPayment: () -> Unit,
    cardModifier: Modifier = Modifier,
    partModifier: @Composable (String) -> Modifier = { Modifier }
) {
    val (badgeFg, badgeBg, badgeIcon, badgeText) = resolveStatusBadge(entry, today)
    val appliedRate = SubscriptionPricing.applicableRateCup(entry.kind, baseRateCup, clientSurchargeCup)
    val totalCup = SubscriptionPricing.totalCup(entry.amountUsd, entry.kind, baseRateCup, clientSurchargeCup)
    val scrollState = rememberScrollState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.56f))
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
                .widthIn(max = 520.dp)
                .then(cardModifier)
                .clip(RoundedCornerShape(28.dp))
                .liquidGlass(shape = RoundedCornerShape(28.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .verticalScroll(scrollState)
                .padding(18.dp)
                .testTag("client_detail_modal"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = CircleShape
                        ) {
                            Text(
                                text = entry.kind.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        if (entry.isDemo) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = CircleShape
                            ) {
                                Text(
                                    text = "DEMO",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = entry.clientName.ifBlank { entry.service },
                        modifier = partModifier("name"),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = entry.service.ifBlank { "Suscripción" },
                        modifier = partModifier("service"),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("client_detail_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Cerrar detalle",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            alertStage?.let { stage ->
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Alerta programada: ${stage.label}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }

            Surface(color = badgeBg, shape = CircleShape, modifier = partModifier("status")) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(badgeIcon, contentDescription = null, tint = badgeFg, modifier = Modifier.size(16.dp))
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = badgeFg
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DetailInfoRow("Inicio", entry.startDateRaw.ifBlank { "—" })
                    DetailInfoRow("Vencimiento", entry.dueDateRaw.ifBlank { "—" })
                    DetailInfoRow("Duración", entry.durationMonths?.let { "$it mes(es)" } ?: "—")
                    DetailInfoRow("Fila en hoja", "#${entry.sheetRowNumber}")
                    if (entry.phone.isNotBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Teléfono",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = entry.phone,
                                    style = TechMonoStyle,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            IconButton(onClick = onCopyPhone) {
                                Icon(
                                    Icons.Rounded.Phone,
                                    contentDescription = "Copiar teléfono",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                    if (entry.accountEmail.isNotBlank()) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Cuenta (uso interno, no se envía por WhatsApp)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = entry.accountEmail,
                                modifier = partModifier("email"),
                                style = TechMonoStyle,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = SubscriptionPricing.formatUsd(entry.amountUsd),
                            modifier = partModifier("usd"),
                            style = PriceMonoMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (appliedRate != null) {
                                "Cambio: ${SubscriptionPricing.formatRate(appliedRate)} CUP"
                            } else {
                                "Configura la tasa en Ajustes"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = SubscriptionPricing.formatCupSpaceSeparated(totalCup),
                        modifier = partModifier("cup"),
                        style = PriceMonoMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (entry.kind != SubscriptionKind.PERSONAL) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = onSendAdvanceNotice,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("client_detail_send_notice")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Aviso 4d", maxLines = 1)
                    }
                    Button(
                        onClick = onSendInvoice,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("client_detail_send_invoice")
                    ) {
                        Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Factura 2d", maxLines = 1)
                    }
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (entry.kind != SubscriptionKind.PERSONAL) {
                    OutlinedButton(
                        onClick = onCopyMessage,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("client_detail_copy_message")
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copiar mensaje")
                    }
                }
                OutlinedButton(
                    enabled = !isUpdatingPayment,
                    onClick = onRegisterPayment,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("client_detail_register_payment")
                ) {
                    Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Registrar pago")
                }
            }
        }
    }
}

@Composable
private fun DetailInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = TechMonoStyle,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private data class QuadStatus(
    val fg: Color,
    val bg: Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val label: String
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ServiceCostsDialog(
    costs: List<ServiceCostEntry>,
    links: List<ServiceProductLink>,
    eligibleProducts: List<EligibleServiceProduct>,
    missingServices: List<String>,
    fileHint: String,
    onSaveCost: (String, Double) -> Unit,
    onDeleteCost: (String) -> Unit,
    onOpenLinks: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    var serviceNameDraft by remember { mutableStateOf("") }
    var costUsdDraft by remember { mutableStateOf("") }
    var inputError by remember { mutableStateOf<String?>(null) }

    val sortedCosts = remember(costs) {
        costs.sortedBy { it.serviceName.lowercase(Locale.ROOT) }
    }

    ExpressiveAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Costos de servicios",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Define manualmente el costo real (USD/mes) de cada servicio para calcular tus ganancias netas. Se guarda en $fileHint.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FilledTonalButton(
                    onClick = { onOpenLinks(null) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Link, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Configurar vínculos de servicios")
                }
                OutlinedTextField(
                    value = serviceNameDraft,
                    onValueChange = {
                        serviceNameDraft = it
                        inputError = null
                    },
                    label = { Text("Servicio") },
                    placeholder = { Text("Netflix, Gemini Pro, Spotify…") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("service_cost_name_input")
                )

                OutlinedTextField(
                    value = costUsdDraft,
                    onValueChange = {
                        costUsdDraft = it
                        inputError = null
                    },
                    label = { Text("Costo mensual (USD)") },
                    placeholder = { Text("Ej: 4.50") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = inputError != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("service_cost_usd_input")
                )

                inputError?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Button(
                    onClick = {
                        val trimmedName = serviceNameDraft.trim()
                        val rawCost = costUsdDraft.trim().replace(',', '.')
                        val parsedCost = if (rawCost == "0" || rawCost == "0.0" || rawCost == "0.00") {
                            0.0
                        } else {
                            SubscriptionPricing.parseFlexibleNumber(rawCost)
                        }
                        when {
                            trimmedName.isEmpty() -> {
                                inputError = "Escribe el nombre del servicio."
                            }
                            parsedCost == null || !parsedCost.isFinite() || parsedCost < 0.0 || parsedCost >= 100_000.0 -> {
                                inputError = "Introduce un costo válido en USD (0 o mayor)."
                            }
                            else -> {
                                onSaveCost(trimmedName, parsedCost)
                                serviceNameDraft = ""
                                costUsdDraft = ""
                                inputError = null
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("service_cost_save_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Guardar costo")
                }

                if (missingServices.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Servicios pendientes en tu hoja",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            missingServices.forEach { missingName ->
                                Surface(
                                    onClick = {
                                        serviceNameDraft = missingName
                                        inputError = null
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("service_cost_missing_chip_${normalizeServiceKey(missingName).replace(' ', '_')}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = missingName,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (sortedCosts.isEmpty()) {
                    Text(
                        text = "Aún no hay costos registrados. Añade los servicios que vendes para calcular la ganancia real.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Servicios configurados (${sortedCosts.size})",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        sortedCosts.forEach { entry ->
                            val resolved = remember(entry.serviceName, links, eligibleProducts) {
                                ServiceProductMatcher.resolve(entry.serviceName, links, eligibleProducts)
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = entry.serviceName,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${SubscriptionPricing.formatUsd(entry.costUsd)} / mes",
                                                style = TechMonoStyle,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            if (resolved != null) {
                                                Text(
                                                    text = "${if (resolved.isManualLink) "Manual" else "Auto"}: ${resolved.item.product.name} · ${resolved.item.groupPath}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.secondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { onOpenLinks(entry.serviceName) },
                                            modifier = Modifier.testTag("service_cost_link_${entry.normalizedKey.replace(' ', '_')}")
                                        ) {
                                            Icon(Icons.Rounded.Link, contentDescription = "Revisar vínculo de ${entry.serviceName}")
                                        }
                                        IconButton(
                                            onClick = {
                                                serviceNameDraft = entry.serviceName
                                                costUsdDraft = formatUsdInputValue(entry.costUsd)
                                                inputError = null
                                            },
                                        modifier = Modifier.testTag("service_cost_edit_${entry.normalizedKey.replace(' ', '_')}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = "Editar ${entry.serviceName}",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteCost(entry.serviceName) },
                                        modifier = Modifier.testTag("service_cost_delete_${entry.normalizedKey.replace(' ', '_')}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Delete,
                                            contentDescription = "Eliminar ${entry.serviceName}",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { close(onDismiss) },
                modifier = Modifier.testTag("service_costs_close_button")
            ) {
                Text("Cerrar")
            }
        }
    )
}


@Composable
internal fun ServiceLinksManager(
    viewModel: ClientsViewModel,
    eligibleServiceProducts: List<EligibleServiceProduct>,
    initialService: String? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        ServiceLinksSheet(
            serviceNames = uiState.allEntries.map { it.service } + uiState.serviceCosts.map { it.serviceName } +
                uiState.serviceProductLinks.map { it.serviceName },
            links = uiState.serviceProductLinks,
            eligibleProducts = eligibleServiceProducts,
            onSave = { service, productId ->
                // Reconfirming the same product must not discard an existing price override.
                val previous = uiState.serviceProductLinks.firstOrNull {
                    it.normalizedKey == normalizeServiceKey(service) && it.productId == productId
                }
                viewModel.saveServiceProductLink(context, service, productId, previous?.overridePriceUsd)
            },
            onRemove = { viewModel.removeServiceProductLink(context, it) },
            initialService = initialService,
            onDismiss = onDismiss
        )
}

/** Review explicit links independently of provider costs; suggestions are not persisted until confirmed. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ServiceLinksSheet(
    initialService: String?,
    serviceNames: List<String>,
    links: List<ServiceProductLink>,
    eligibleProducts: List<EligibleServiceProduct>,
    onSave: (String, String) -> Unit,
    onRemove: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val closeSheet = rememberExpressiveSheetClose(sheetState)
    val names = remember(serviceNames) {
        serviceNames.map { it.trim() }.filter { it.isNotBlank() }
            .distinctBy(::normalizeServiceKey).sortedBy(::normalizeServiceKey)
    }
    val byId = remember(eligibleProducts) { eligibleProducts.associateBy { it.product.id } }
    val byService = remember(links) { links.associateBy { it.normalizedKey } }
    var query by remember { mutableStateOf("") }
    var selectedService by remember { mutableStateOf(initialService) }
    var draftProduct by remember {
        mutableStateOf(initialService?.let { name ->
            val link = byService[normalizeServiceKey(name)]
            if (link == null) ServiceProductMatcher.autoMatch(name, eligibleProducts)?.product?.id
            else byId[link.productId]?.product?.id
        })
    }
    var productQuery by remember { mutableStateOf("") }
    var confirmRemoval by remember { mutableStateOf(false) }

    val service = selectedService
    val manual = service?.let { byService[normalizeServiceKey(it)] }
    val confirmed = names.count { byService[normalizeServiceKey(it)]?.productId?.let { id -> id in byId } == true }
    val visibleNames = names.filter { normalizeServiceKey(it).contains(normalizeServiceKey(query)) }
    val visibleProducts = eligibleProducts.filter {
        normalizeServiceKey(it.product.name + " " + it.groupPath).contains(normalizeServiceKey(productQuery))
    }

    BackHandler(enabled = service != null) {
        selectedService = null
        confirmRemoval = false
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        scrimColor = MaterialTheme.colorScheme.scrim.copy(alpha = .38f),
        dragHandle = { androidx.compose.material3.BottomSheetDefaults.DragHandle(
            width = 54.dp, height = 6.dp, color = MaterialTheme.colorScheme.primary) },
        shape = RoundedCornerShape(topStart = 42.dp, topEnd = 42.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.88f).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (service != null) {
                    IconButton(onClick = { selectedService = null; confirmRemoval = false }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver a servicios")
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(service ?: "Vínculos de servicios", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        if (service == null) "$confirmed de ${names.size} confirmados" else "Elige el producto del catálogo y confirma el vínculo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { closeSheet(onDismiss) }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cerrar configuración")
                }
            }

            if (service == null) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Buscar servicio") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    if (visibleNames.isEmpty()) {
                        item { Text(if (names.isEmpty()) "Aún no hay servicios registrados." else "No hay coincidencias.") }
                    }
                    items(visibleNames, key = { normalizeServiceKey(it) }) { name ->
                        val link = byService[normalizeServiceKey(name)]
                        val linkedProduct = link?.let { byId[it.productId] }
                        val suggestion = if (link == null) ServiceProductMatcher.autoMatch(name, eligibleProducts) else null
                        val status = when {
                            linkedProduct != null -> "Confirmado"
                            link != null -> "Revisar: producto no disponible"
                            suggestion != null -> "Sugerencia sin confirmar"
                            else -> "Sin vínculo"
                        }
                        Surface(
                            onClick = {
                                selectedService = name
                                draftProduct = linkedProduct?.product?.id ?: suggestion?.product?.id
                                productQuery = ""
                                confirmRemoval = false
                            },
                            color = if (linkedProduct != null) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    if (linkedProduct != null) Icons.Rounded.CheckCircle else Icons.Rounded.Link,
                                    contentDescription = null
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(name, style = MaterialTheme.typography.titleMedium)
                                    Text(status, style = MaterialTheme.typography.labelMedium,
                                        color = if (link != null && linkedProduct == null) MaterialTheme.colorScheme.error
                                        else MaterialTheme.colorScheme.onSurfaceVariant)
                                    (linkedProduct ?: suggestion)?.let { match ->
                                        Text(match.product.name + " · " + match.groupPath, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                Icon(Icons.Rounded.Edit, contentDescription = null)
                            }
                        }
                    }
                }
            } else {
                if (manual != null && byId[manual.productId] == null) {
                    Text("El producto vinculado ya no está disponible en los grupos admitidos. Selecciona otro o elimina el vínculo.",
                        color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
                OutlinedTextField(
                    value = productQuery,
                    onValueChange = { productQuery = it },
                    label = { Text("Buscar producto o grupo") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                draftProduct?.let { id ->
                    byId[id]?.let { chosen ->
                        Text("Selección: ${chosen.product.name}", style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary)
                        Text(chosen.groupPath, style = MaterialTheme.typography.bodySmall)
                    }
                }
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    if (visibleProducts.isEmpty()) {
                        item {
                            Text(if (eligibleProducts.isEmpty()) "No hay productos en Cuentas, Streaming o sus subgrupos." else "No hay coincidencias.")
                        }
                    }
                    items(visibleProducts, key = { it.product.id }) { candidate ->
                        val active = draftProduct == candidate.product.id
                        Surface(
                            onClick = { draftProduct = candidate.product.id; confirmRemoval = false },
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(if (active) 24.dp else 14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                androidx.compose.material3.RadioButton(selected = active, onClick = null)
                                Column(Modifier.weight(1f)) {
                                    Text(candidate.product.name, style = MaterialTheme.typography.titleMedium)
                                    Text(candidate.groupPath, style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        com.example.domain.logic.PriceFormatter.format(candidate.product.displayPrice, candidate.product.currency),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }
                }
                if (confirmRemoval) {
                    Text("¿Eliminar el vínculo manual de $service? Las sugerencias automáticas seguirán disponibles.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { confirmRemoval = false }, modifier = Modifier.weight(1f)) { Text("Cancelar") }
                        Button(onClick = { onRemove(service); selectedService = null; confirmRemoval = false },
                            modifier = Modifier.weight(1f)) { Text("Eliminar") }
                    }
                } else {
                    Button(
                        onClick = {
                            val id = draftProduct
                            if (id != null && id in byId) {
                                onSave(service, id)
                                selectedService = null
                            }
                        },
                        enabled = draftProduct?.let { it in byId } == true,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("service_link_confirm")
                    ) { Text("Confirmar vínculo") }
                    if (manual != null) {
                        TextButton(onClick = { confirmRemoval = true }, modifier = Modifier.fillMaxWidth()) {
                            Text("Quitar vínculo manual", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

