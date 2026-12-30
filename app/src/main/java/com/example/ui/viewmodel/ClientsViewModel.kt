package com.example.ui.viewmodel

import android.content.Context
import android.content.Intent
import android.content.IntentSender
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.PreferencesRepository
import com.example.data.remote.GestionSheetsClient
import com.example.data.remote.GoogleAuthOutcome
import com.example.data.remote.GoogleSheetsAuthManager
import com.example.data.remote.Http3RateClient
import com.example.data.remote.SheetsApiException
import com.example.domain.logic.WhatsAppMessageComposer
import com.example.domain.model.ClientsViewMode
import com.example.domain.model.DEFAULT_TASAS_API_URL
import com.example.domain.model.NewClientRequest
import com.example.domain.model.ServiceCostCodec
import com.example.domain.model.ServiceCostDefaults
import com.example.domain.model.ServiceCostEntry
import com.example.domain.model.ServiceProductLink
import com.example.domain.model.SubscriptionCacheCodec
import com.example.domain.model.SubscriptionDateParser
import com.example.domain.model.SubscriptionEntry
import com.example.domain.model.SubscriptionKind
import com.example.domain.model.SubscriptionPricing
import com.example.domain.model.SubscriptionStatus
import com.example.domain.model.normalizeServiceKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.Locale

sealed interface ClientsUiEffect {
    data class ShowMessage(val message: String) : ClientsUiEffect
    data class CopyText(val label: String, val text: String) : ClientsUiEffect
    data class OpenWhatsApp(val url: String) : ClientsUiEffect
    data class LaunchGoogleAuth(val intentSender: IntentSender) : ClientsUiEffect
}

data class ClientsUiState(
    val connectedEmail: String = "",
    val hasSessionToken: Boolean = false,
    val rateUrl: String = DEFAULT_TASAS_API_URL,
    val paymentCardNumber: String = "",
    val paymentPhoneNumber: String = "",
    val baseRateInput: String = "",
    val baseRateCup: Double? = null,
    val clientSurchargeCup: Double = SubscriptionPricing.DEFAULT_CLIENT_SURCHARGE_CUP,
    val rateLastProtocol: String = "",
    val rateLastUpdatedMillis: Long? = null,
    val notificationsEnabled: Boolean = true,
    val searchQuery: String = "",
    val allEntries: List<SubscriptionEntry> = emptyList(),
    val isAuthorizing: Boolean = false,
    val isLoading: Boolean = false,
    val isRefreshingRate: Boolean = false,
    val isUpdatingPayment: Boolean = false,
    val isAddingClient: Boolean = false,
    val isShowingCachedData: Boolean = false,
    val hasLoadedOnce: Boolean = false,
    val errorMessage: String? = null,
    val lastSyncedAtMillis: Long? = null,
    val today: LocalDate = SubscriptionDateParser.todayInHavana(),
    val viewMode: ClientsViewMode = ClientsViewMode.SUMMARY,
    val serviceCosts: List<ServiceCostEntry> = ServiceCostDefaults.initialCosts,
    val serviceProductLinks: List<ServiceProductLink> = emptyList()
) {
    val isGoogleConnected: Boolean
        get() = connectedEmail.isNotBlank() || hasSessionToken

    val filteredClients: List<SubscriptionEntry>
        get() = filterEntries(SubscriptionKind.CLIENT)
            .sortedWith(
                compareBy<SubscriptionEntry> { statusPriority(it.status(today)) }
                    .thenBy { it.daysUntilDue(today) ?: Long.MAX_VALUE }
                    .thenBy { it.clientName.lowercase(Locale.ROOT) }
            )

    val filteredFormerClients: List<SubscriptionEntry>
        get() = filterEntries(SubscriptionKind.FORMER_CLIENT)
            .sortedBy { it.clientName.lowercase(Locale.ROOT) }

    val filteredPersonalAccounts: List<SubscriptionEntry>
        get() = filterEntries(SubscriptionKind.PERSONAL)

    val upToDateCount: Int
        get() = allEntries.count {
            it.kind == SubscriptionKind.CLIENT && it.status(today) == SubscriptionStatus.ACTIVE
        }

    val activeClientsCount: Int
        get() = allEntries.count { it.kind == SubscriptionKind.CLIENT }

    val overdueCount: Int
        get() = allEntries.count {
            it.kind == SubscriptionKind.CLIENT && it.status(today) == SubscriptionStatus.OVERDUE_OR_TODAY
        }

    val dueSoonCount: Int
        get() = allEntries.count {
            it.kind == SubscriptionKind.CLIENT && it.status(today) == SubscriptionStatus.DUE_SOON
        }

    val dueAlertCount: Int
        get() = overdueCount + dueSoonCount

    private fun filterEntries(kind: SubscriptionKind): List<SubscriptionEntry> {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        return allEntries.filter { entry ->
            if (entry.kind != kind) return@filter false
            if (q.isEmpty()) return@filter true
            entry.clientName.lowercase(Locale.ROOT).contains(q) ||
                entry.service.lowercase(Locale.ROOT).contains(q) ||
                entry.accountEmail.lowercase(Locale.ROOT).contains(q) ||
                entry.phone.contains(q)
        }
    }

    private fun statusPriority(status: SubscriptionStatus): Int = when (status) {
        SubscriptionStatus.OVERDUE_OR_TODAY -> 0
        SubscriptionStatus.DUE_SOON -> 1
        SubscriptionStatus.ACTIVE -> 2
        SubscriptionStatus.UNKNOWN -> 3
    }
}

private enum class PendingAuthAction {
    NONE,
    CONNECT_AND_REFRESH,
    REFRESH_ONLY
}

class ClientsViewModel(
    private val sheetsClient: GestionSheetsClient,
    private val authManager: GoogleSheetsAuthManager,
    private val preferences: PreferencesRepository,
    private val http3RateClient: Http3RateClient = Http3RateClient()
) : ViewModel() {

    private val _uiState = MutableStateFlow(ClientsUiState())
    val uiState: StateFlow<ClientsUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<ClientsUiEffect>(extraBufferCapacity = 8)
    val effects: SharedFlow<ClientsUiEffect> = _effects.asSharedFlow()

    private var refreshJob: Job? = null
    private var rateJob: Job? = null
    private var pendingAuthAction: PendingAuthAction = PendingAuthAction.NONE
    private val lastGreetingByClient = mutableMapOf<String, Int>()
    private var hydratedCache = false

    init {
        viewModelScope.launch {
            preferences.preferencesFlow.collect { prefs ->
                val savedRate = prefs.gestionBaseRateCup
                val decodedCache = if (!hydratedCache && prefs.gestionCachedEntriesJson.isNotBlank()) {
                    hydratedCache = true
                    SubscriptionCacheCodec.decode(prefs.gestionCachedEntriesJson)
                } else {
                    null
                }
                _uiState.update { current ->
                    val shouldUpdateInput = current.baseRateCup == null && savedRate != null && current.baseRateInput.isBlank()
                    val useCache = decodedCache != null && current.allEntries.isEmpty()
                    current.copy(
                        connectedEmail = prefs.gestionGoogleEmail,
                        hasSessionToken = authManager.currentAccessTokenOrNull() != null,
                        rateUrl = prefs.gestionRateUrl,
                        paymentCardNumber = prefs.paymentCardNumber,
                        paymentPhoneNumber = prefs.paymentPhoneNumber,
                        baseRateCup = savedRate ?: current.baseRateCup,
                        baseRateInput = if (shouldUpdateInput) {
                            SubscriptionPricing.formatRate(savedRate)
                        } else {
                            current.baseRateInput
                        },
                        clientSurchargeCup = prefs.clientTransferSurchargeCup,
                        rateLastProtocol = prefs.gestionRateLastProtocol,
                        rateLastUpdatedMillis = prefs.gestionRateLastUpdatedMillis,
                        notificationsEnabled = prefs.clientsNotificationsEnabled,
                        allEntries = if (useCache) decodedCache.first else current.allEntries,
                        lastSyncedAtMillis = if (useCache) {
                            decodedCache.second.takeIf { it > 0L } ?: prefs.gestionLastSyncedAtMillis
                        } else {
                            current.lastSyncedAtMillis ?: prefs.gestionLastSyncedAtMillis
                        },
                        isShowingCachedData = if (useCache && decodedCache.first.isNotEmpty()) true else current.isShowingCachedData,
                        viewMode = prefs.clientsViewMode,
                        serviceCosts = if (prefs.serviceCostsJson.isNotBlank()) {
                            ServiceCostCodec.decodeSnapshot(prefs.serviceCostsJson).costs
                        } else {
                            current.serviceCosts
                        },
                        serviceProductLinks = if (prefs.serviceCostsJson.isNotBlank()) {
                            ServiceCostCodec.decodeSnapshot(prefs.serviceCostsJson).links
                        } else {
                            current.serviceProductLinks
                        }
                    )
                }
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun updateBaseRateInput(raw: String) {
        _uiState.update { it.copy(baseRateInput = raw) }
        val parsed = SubscriptionPricing.parseFlexibleNumber(raw)
        if (parsed != null && parsed in 1.0..100_000.0) {
            _uiState.update { it.copy(baseRateCup = parsed) }
            viewModelScope.launch {
                preferences.setGestionBaseRateCup(parsed)
            }
        }
    }

    fun startGoogleConnect(context: Context) {
        if (_uiState.value.isAuthorizing) return
        pendingAuthAction = PendingAuthAction.CONNECT_AND_REFRESH
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthorizing = true, errorMessage = null) }
            try {
                when (val outcome = authManager.authorize(context)) {
                    is GoogleAuthOutcome.Granted -> {
                        _uiState.update { it.copy(isAuthorizing = false, hasSessionToken = true) }
                        fetchAccountEmailAndRefresh(context.applicationContext, outcome.accessToken)
                    }
                    is GoogleAuthOutcome.NeedsResolution -> {
                        _uiState.update { it.copy(isAuthorizing = false) }
                        _effects.tryEmit(ClientsUiEffect.LaunchGoogleAuth(outcome.intentSender))
                    }
                    is GoogleAuthOutcome.Failed -> {
                        pendingAuthAction = PendingAuthAction.NONE
                        _uiState.update { it.copy(isAuthorizing = false, errorMessage = outcome.message) }
                        _effects.tryEmit(ClientsUiEffect.ShowMessage(outcome.message))
                    }
                }
            } catch (e: CancellationException) {
                _uiState.update { it.copy(isAuthorizing = false) }
                throw e
            }
        }
    }

    fun onGoogleAuthResult(context: Context, data: Intent?) {
        when (val outcome = authManager.handleResolutionResult(context, data)) {
            is GoogleAuthOutcome.Granted -> {
                val action = pendingAuthAction
                pendingAuthAction = PendingAuthAction.NONE
                _uiState.update { it.copy(hasSessionToken = true, isAuthorizing = false, errorMessage = null) }
                if (action == PendingAuthAction.CONNECT_AND_REFRESH || _uiState.value.connectedEmail.isBlank()) {
                    fetchAccountEmailAndRefresh(context.applicationContext, outcome.accessToken)
                } else {
                    refreshFromSheet(context, allowInteractivePrompt = false)
                }
            }
            is GoogleAuthOutcome.Failed -> {
                pendingAuthAction = PendingAuthAction.NONE
                _uiState.update { it.copy(isAuthorizing = false, errorMessage = outcome.message) }
                _effects.tryEmit(ClientsUiEffect.ShowMessage(outcome.message))
            }
            is GoogleAuthOutcome.NeedsResolution -> Unit
        }
    }

    fun onGoogleAuthCancelled(message: String = "Autorización cancelada.") {
        pendingAuthAction = PendingAuthAction.NONE
        _uiState.update { it.copy(isAuthorizing = false) }
        _effects.tryEmit(ClientsUiEffect.ShowMessage(message))
    }

    fun disconnectGoogle(context: Context) {
        val appCtx = context.applicationContext
        val email = _uiState.value.connectedEmail
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthorizing = true) }
            try {
                authManager.revokeAndClear(appCtx, email)
                preferences.setGestionGoogleEmail("")
                _uiState.update {
                    it.copy(
                        isAuthorizing = false,
                        connectedEmail = "",
                        hasSessionToken = false,
                        isShowingCachedData = it.allEntries.isNotEmpty(),
                        errorMessage = null
                    )
                }
                _effects.tryEmit(ClientsUiEffect.ShowMessage("Cuenta de Google desconectada."))
            } catch (e: CancellationException) {
                _uiState.update { it.copy(isAuthorizing = false) }
                throw e
            }
        }
    }

    fun clearOfflineCache() {
        viewModelScope.launch {
            preferences.clearGestionCache()
            _uiState.update {
                it.copy(
                    allEntries = emptyList(),
                    lastSyncedAtMillis = null,
                    isShowingCachedData = false,
                    hasLoadedOnce = false
                )
            }
            _effects.tryEmit(ClientsUiEffect.ShowMessage("Copia local de suscriptores eliminada."))
        }
    }

    private fun fetchAccountEmailAndRefresh(appCtx: Context, accessToken: String) {
        viewModelScope.launch {
            try {
                sheetsClient.fetchUserEmail(accessToken)
                    .onSuccess { email ->
                        if (!email.isNullOrBlank()) {
                            preferences.setGestionGoogleEmail(email)
                            _uiState.update { it.copy(connectedEmail = email) }
                        }
                    }
            } catch (e: CancellationException) {
                throw e
            }
            refreshFromSheet(appCtx, allowInteractivePrompt = false)
        }
    }

    fun refreshFromSheet(context: Context, allowInteractivePrompt: Boolean = true) {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null,
                    today = SubscriptionDateParser.todayInHavana()
                )
            }
            try {
                val token = obtainAccessToken(context, allowInteractivePrompt, PendingAuthAction.REFRESH_ONLY)
                if (token == null) {
                    _uiState.update { it.copy(isLoading = false) }
                    return@launch
                }

                var result = sheetsClient.fetchSubscriptions(token)
                val firstError = result.exceptionOrNull()
                if (firstError is SheetsApiException && firstError.httpCode == 401) {
                    authManager.clearToken(context, token)
                    val refreshedToken = obtainAccessToken(context, allowInteractivePrompt, PendingAuthAction.REFRESH_ONLY)
                    if (refreshedToken == null) {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                isShowingCachedData = it.allEntries.isNotEmpty()
                            )
                        }
                        return@launch
                    }
                    result = sheetsClient.fetchSubscriptions(refreshedToken)
                }

                result
                    .onSuccess { snapshot ->
                        val now = System.currentTimeMillis()
                        val encoded = SubscriptionCacheCodec.encode(snapshot.entries, now)
                        preferences.saveGestionCache(encoded, now)
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                allEntries = snapshot.entries,
                                hasLoadedOnce = true,
                                isShowingCachedData = false,
                                errorMessage = null,
                                lastSyncedAtMillis = now
                            )
                        }
                    }
                    .onFailure { err ->
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                hasLoadedOnce = true,
                                isShowingCachedData = it.allEntries.isNotEmpty(),
                                errorMessage = err.message ?: "No se pudieron cargar los suscriptores."
                            )
                        }
                    }
            } catch (e: CancellationException) {
                _uiState.update { it.copy(isLoading = false) }
                throw e
            }
        }
    }

    fun registerPayment(context: Context, entry: SubscriptionEntry, newStartDateDdMmYyyy: String) {
        if (_uiState.value.isUpdatingPayment) return
        val cleanDate = newStartDateDdMmYyyy.trim()
        if (!SubscriptionDateParser.isValidDdMmYyyy(cleanDate)) {
            _effects.tryEmit(ClientsUiEffect.ShowMessage("Fecha inválida. Usa el formato DD/MM/YYYY."))
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingPayment = true) }
            try {
                val token = obtainAccessToken(context, allowInteractivePrompt = true, PendingAuthAction.NONE)
                if (token == null) {
                    _uiState.update { it.copy(isUpdatingPayment = false) }
                    return@launch
                }
                val history = com.example.data.local.WorkspaceHistory(context.applicationContext, preferences)
                val paymentId = java.util.UUID.randomUUID().toString()
                val before = SubscriptionCacheCodec.encode(listOf(entry), System.currentTimeMillis())
                val payload = org.json.JSONObject().put("paymentId", paymentId).put("before", before).put("after", cleanDate)
                val logged = history.append("pago-pendiente", org.json.JSONObject(payload.toString()))
                var result = sheetsClient.registerPayment(token, entry, cleanDate)
                val firstError = result.exceptionOrNull()
                if (firstError is SheetsApiException && firstError.httpCode == 401) {
                    authManager.clearToken(context, token)
                    val refreshed = obtainAccessToken(context, allowInteractivePrompt = true, PendingAuthAction.NONE)
                    if (refreshed != null) {
                        result = sheetsClient.registerPayment(refreshed, entry, cleanDate)
                    }
                }
                if (result.isSuccess && logged) {
                    history.append("pago-confirmado", org.json.JSONObject(payload.toString()))
                } else if (logged) {
                    history.append("pago-no-confirmado", org.json.JSONObject(payload.toString()))
                }
                result
                    .onSuccess {
                        _uiState.update { it.copy(isUpdatingPayment = false) }
                        _effects.tryEmit(
                            ClientsUiEffect.ShowMessage("Pago registrado para ${entry.clientName} (solo columna D)." + if (logged) "" else " Sin historial físico: vincula una carpeta.")
                        )
                        refreshFromSheet(context, allowInteractivePrompt = false)
                    }
                    .onFailure { err ->
                        _uiState.update { it.copy(isUpdatingPayment = false) }
                        _effects.tryEmit(
                            ClientsUiEffect.ShowMessage(err.message ?: "No se pudo actualizar la hoja.")
                        )
                    }
            } catch (e: CancellationException) {
                _uiState.update { it.copy(isUpdatingPayment = false) }
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isUpdatingPayment = false) }
                _effects.tryEmit(ClientsUiEffect.ShowMessage("Revisa la hoja antes de reintentar: ${e.message ?: "Error de historial"}"))
                refreshFromSheet(context, allowInteractivePrompt = false)
            }
        }
    }

    fun restorePayment(context: Context, record: org.json.JSONObject) {
        if (record.optString("type") != "pago-confirmado") return
        val old = SubscriptionCacheCodec.decode(record.optString("before"))?.first?.singleOrNull() ?: return
        val current = _uiState.value.allEntries.singleOrNull {
            it.sheetRowNumber == old.sheetRowNumber && it.clientName == old.clientName &&
                it.service == old.service && it.phone == old.phone && it.accountEmail == old.accountEmail &&
                SubscriptionDateParser.parseFlexibleDate(it.startDateRaw) ==
                SubscriptionDateParser.parseFlexibleDate(record.optString("after"))
        }
        if (current == null) {
            _effects.tryEmit(ClientsUiEffect.ShowMessage("El pago ya cambió. Actualiza la hoja y revisa el historial."))
            return
        }
        registerPayment(context, current, old.startDateRaw)
    }

    fun addNewClient(context: Context, request: NewClientRequest, onSuccess: () -> Unit) {
        if (_uiState.value.isAddingClient) return
        viewModelScope.launch {
            _uiState.update { it.copy(isAddingClient = true) }
            try {
                val token = obtainAccessToken(context, allowInteractivePrompt = true, PendingAuthAction.NONE)
                if (token == null) {
                    _uiState.update { it.copy(isAddingClient = false) }
                    return@launch
                }
                val journal = com.example.data.local.WorkspaceHistory(context.applicationContext, preferences)
                val payload = org.json.JSONObject().put("client", request.clientName).put("service", request.service)
                    .put("after", request.startDateDdMmYyyy).put("amountUsd", request.amountUsd)
                    .put("durationMonths", request.durationMonths)
                val logged = journal.append("alta-pendiente", org.json.JSONObject(payload.toString()))
                var result = sheetsClient.addNewClient(token, request)
                val firstError = result.exceptionOrNull()
                if (firstError is SheetsApiException && firstError.httpCode == 401) {
                    authManager.clearToken(context, token)
                    val refreshed = obtainAccessToken(context, allowInteractivePrompt = true, PendingAuthAction.NONE)
                    if (refreshed != null) {
                        result = sheetsClient.addNewClient(refreshed, request)
                    }
                }
                if (logged) {
                    val row = result.getOrNull()
                    if (row != null) payload.put("row", row)
                    journal.append(if (row != null) "alta-confirmada" else "alta-no-confirmada", payload)
                }
                result
                    .onSuccess { insertedRow ->
                        _uiState.update { it.copy(isAddingClient = false) }
                        _effects.tryEmit(
                            ClientsUiEffect.ShowMessage("${request.clientName.trim()} añadido en la fila $insertedRow.")
                        )
                        onSuccess()
                        refreshFromSheet(context, allowInteractivePrompt = false)
                    }
                    .onFailure { err ->
                        _uiState.update { it.copy(isAddingClient = false) }
                        _effects.tryEmit(
                            ClientsUiEffect.ShowMessage(err.message ?: "No se pudo crear el cliente.")
                        )
                    }
            } catch (e: CancellationException) {
                _uiState.update { it.copy(isAddingClient = false) }
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isAddingClient = false) }
                _effects.tryEmit(ClientsUiEffect.ShowMessage("Revisa la hoja antes de reintentar: ${e.message ?: "Error de historial"}"))
                refreshFromSheet(context, allowInteractivePrompt = false)
            }
        }
    }

    fun refreshBaseRateAutomatically() {
        val rateUrl = _uiState.value.rateUrl.trim().ifBlank { DEFAULT_TASAS_API_URL }
        if (!http3RateClient.isValidHttpsUrl(rateUrl)) {
            _effects.tryEmit(ClientsUiEffect.ShowMessage("Configura una URL válida de tasas (https://) en Ajustes."))
            return
        }
        rateJob?.cancel()
        rateJob = viewModelScope.launch {
            _uiState.update { it.copy(isRefreshingRate = true) }
            try {
                http3RateClient.fetchBaseRate(rateUrl)
                    .onSuccess { fetched ->
                        val now = System.currentTimeMillis()
                        preferences.setGestionRateMeta(
                            rateCup = fetched.rateCup,
                            protocol = fetched.protocol,
                            updatedAtMillis = now
                        )
                        _uiState.update {
                            it.copy(
                                isRefreshingRate = false,
                                baseRateCup = fetched.rateCup,
                                baseRateInput = SubscriptionPricing.formatRate(fetched.rateCup),
                                rateLastProtocol = fetched.protocol,
                                rateLastUpdatedMillis = now
                            )
                        }
                        _effects.tryEmit(
                            ClientsUiEffect.ShowMessage(
                                "Tasa actualizada (${fetched.protocol}): ${SubscriptionPricing.formatRate(fetched.rateCup)} CUP/USD"
                            )
                        )
                    }
                    .onFailure { err ->
                        _uiState.update { it.copy(isRefreshingRate = false) }
                        _effects.tryEmit(
                            ClientsUiEffect.ShowMessage(err.message ?: "No se pudo obtener la tasa.")
                        )
                    }
            } catch (e: CancellationException) {
                _uiState.update { it.copy(isRefreshingRate = false) }
                throw e
            }
        }
    }

    private suspend fun obtainAccessToken(
        appCtx: Context,
        allowInteractivePrompt: Boolean,
        actionIfPromptNeeded: PendingAuthAction
    ): String? {
        authManager.currentAccessTokenOrNull()?.let { return it }
        return when (val outcome = authManager.authorize(appCtx)) {
            is GoogleAuthOutcome.Granted -> {
                _uiState.update { it.copy(hasSessionToken = true) }
                outcome.accessToken
            }
            is GoogleAuthOutcome.NeedsResolution -> {
                if (allowInteractivePrompt) {
                    pendingAuthAction = actionIfPromptNeeded
                    _effects.tryEmit(ClientsUiEffect.LaunchGoogleAuth(outcome.intentSender))
                } else {
                    _uiState.update {
                        it.copy(
                            isShowingCachedData = it.allEntries.isNotEmpty(),
                            errorMessage = "Autoriza tu cuenta de Google para actualizar los datos en vivo."
                        )
                    }
                }
                null
            }
            is GoogleAuthOutcome.Failed -> {
                _uiState.update {
                    it.copy(
                        isShowingCachedData = it.allEntries.isNotEmpty(),
                        errorMessage = outcome.message
                    )
                }
                null
            }
        }
    }

    fun copyMessageFor(
        entry: SubscriptionEntry,
        reminderKind: WhatsAppMessageComposer.ReminderKind = WhatsAppMessageComposer.ReminderKind.AUTO
    ) {
        val message = buildNextMessage(entry, reminderKind)
        _effects.tryEmit(ClientsUiEffect.CopyText("Mensaje WhatsApp", message))
    }

    fun openWhatsAppFor(
        entry: SubscriptionEntry,
        reminderKind: WhatsAppMessageComposer.ReminderKind = WhatsAppMessageComposer.ReminderKind.AUTO
    ) {
        val message = buildNextMessage(entry, reminderKind)
        val url = WhatsAppMessageComposer.buildWhatsAppUriString(entry.phone, message)
        if (url == null) {
            _effects.tryEmit(
                ClientsUiEffect.ShowMessage("Este cliente no tiene un número de teléfono válido.")
            )
            return
        }
        _effects.tryEmit(ClientsUiEffect.OpenWhatsApp(url))
    }

    fun setViewMode(mode: ClientsViewMode) {
        _uiState.update { it.copy(viewMode = mode) }
        viewModelScope.launch {
            preferences.setClientsViewMode(mode)
        }
    }

    fun hydrateServiceCostsFileIfNeeded(context: Context) {
        val currentCosts = _uiState.value.serviceCosts
        val currentLinks = _uiState.value.serviceProductLinks
        if (currentCosts.isNotEmpty() || currentLinks.isNotEmpty()) return
        val fromFile = ServiceCostCodec.readSnapshotFromAppFolder(context)
        if (fromFile.costs.isNotEmpty() || fromFile.links.isNotEmpty()) {
            _uiState.update {
                it.copy(
                    serviceCosts = fromFile.costs,
                    serviceProductLinks = fromFile.links
                )
            }
            viewModelScope.launch {
                preferences.saveServiceCostsJson(ServiceCostCodec.encode(fromFile.costs, fromFile.links))
            }
        }
    }

    fun saveServiceCost(context: Context, serviceName: String, costUsd: Double) {
        val cleanName = serviceName.trim()
        if (cleanName.isEmpty() || !costUsd.isFinite() || costUsd < 0.0 || costUsd >= 100_000.0) {
            _effects.tryEmit(ClientsUiEffect.ShowMessage("Ingresa un servicio y un costo USD válido."))
            return
        }
        val key = normalizeServiceKey(cleanName)
        val updated = (_uiState.value.serviceCosts.filterNot { it.normalizedKey == key } +
            ServiceCostEntry(serviceName = cleanName, costUsd = costUsd))
            .sortedBy { it.normalizedKey }
        val links = _uiState.value.serviceProductLinks
        _uiState.update { it.copy(serviceCosts = updated) }
        viewModelScope.launch {
            val encoded = ServiceCostCodec.encode(updated, links)
            preferences.saveServiceCostsJson(encoded)
            ServiceCostCodec.writeToAppFolder(context, updated, links)
        }
        _effects.tryEmit(ClientsUiEffect.ShowMessage("Costo guardado para $cleanName"))
    }

    fun removeServiceCost(context: Context, serviceName: String) {
        val key = normalizeServiceKey(serviceName)
        val updated = _uiState.value.serviceCosts.filterNot { it.normalizedKey == key }
        val links = _uiState.value.serviceProductLinks
        _uiState.update { it.copy(serviceCosts = updated) }
        viewModelScope.launch {
            val encoded = ServiceCostCodec.encode(updated, links)
            preferences.saveServiceCostsJson(encoded)
            ServiceCostCodec.writeToAppFolder(context, updated, links)
        }
    }

    fun saveServiceProductLink(
        context: Context,
        serviceName: String,
        productId: String,
        overridePriceUsd: Double? = null
    ) {
        val cleanName = serviceName.trim()
        val cleanProductId = productId.trim()
        if (cleanName.isEmpty() || cleanProductId.isEmpty()) return
        val key = normalizeServiceKey(cleanName)
        val validOverride = overridePriceUsd?.takeIf { it.isFinite() && it > 0.0 && it < 1_000_000.0 }
        val updatedLinks = (_uiState.value.serviceProductLinks.filterNot { it.normalizedKey == key } +
            ServiceProductLink(
                serviceName = cleanName,
                productId = cleanProductId,
                overridePriceUsd = validOverride
            )).sortedBy { it.normalizedKey }
        val costs = _uiState.value.serviceCosts
        _uiState.update { it.copy(serviceProductLinks = updatedLinks) }
        viewModelScope.launch {
            val encoded = ServiceCostCodec.encode(costs, updatedLinks)
            preferences.saveServiceCostsJson(encoded)
            ServiceCostCodec.writeToAppFolder(context, costs, updatedLinks)
        }
    }

    fun removeServiceProductLink(context: Context, serviceName: String) {
        val key = normalizeServiceKey(serviceName)
        val updatedLinks = _uiState.value.serviceProductLinks.filterNot { it.normalizedKey == key }
        val costs = _uiState.value.serviceCosts
        _uiState.update { it.copy(serviceProductLinks = updatedLinks) }
        viewModelScope.launch {
            val encoded = ServiceCostCodec.encode(costs, updatedLinks)
            preferences.saveServiceCostsJson(encoded)
            ServiceCostCodec.writeToAppFolder(context, costs, updatedLinks)
        }
    }

    private fun buildNextMessage(
        entry: SubscriptionEntry,
        reminderKind: WhatsAppMessageComposer.ReminderKind
    ): String {
        val state = _uiState.value
        val isPavel = entry.clientName.contains("pavel", ignoreCase = true)
        val nowTime = LocalTime.now(ZoneId.of("America/Havana"))
        val pool = WhatsAppMessageComposer.greetingsPoolFor(isPavel = isPavel, time = nowTime)
        val key = entry.clientName.lowercase(Locale.ROOT)
        val prev = lastGreetingByClient[key]
        val nextIdx = WhatsAppMessageComposer.pickNextGreetingIndex(
            poolSize = pool.size,
            previousIndex = prev
        )
        lastGreetingByClient[key] = nextIdx
        return WhatsAppMessageComposer.composeReminder(
            entry = entry,
            baseRateCup = state.baseRateCup,
            paymentCardNumber = state.paymentCardNumber,
            paymentPhoneNumber = state.paymentPhoneNumber,
            greetingVariantIndex = nextIdx,
            today = state.today,
            nowTime = nowTime,
            clientSurchargeCup = state.clientSurchargeCup,
            reminderKind = reminderKind
        )
    }
}
