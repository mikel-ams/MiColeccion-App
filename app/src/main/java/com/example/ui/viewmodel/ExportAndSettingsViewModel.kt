package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppPreferences
import com.example.data.local.MediaStorageManager
import com.example.data.local.PreferencesRepository
import com.example.data.remote.GeminiApiClient
import com.example.data.remote.GeminiModelOption
import com.example.data.repository.CatalogRepository
import com.example.data.security.BiometricStatus
import com.example.data.security.GeminiVault
import com.example.domain.model.CatalogDiagnostics
import com.example.ui.theme.AccentColorVariant
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AdCardFormat(val label: String, val aspectRatio: Float) {
    SQUARE("Cuadrado 1:1", 1f),
    STORY("Historia 9:16", 9f / 16f),
    CATALOG("Ficha 4:5", 4f / 5f)
}

enum class AdCardTheme(val label: String) {
    GRAPHITE_AMBER("Grafito & Ámbar"),
    TERRACOTTA_WARM("Terracota editorial"),
    CREAM_MINIMAL("Crema minimalista"),
    WHITE_PURE("Blanco puro")
}

data class ExportEditorState(
    val selectedProductId: String? = null,
    val selectedOptionId: String? = null,
    val format: AdCardFormat = AdCardFormat.STORY,
    val cardTheme: AdCardTheme = AdCardTheme.GRAPHITE_AMBER,
    val showPrice: Boolean = true,
    val showTags: Boolean = true,
    val showDescription: Boolean = true,
    val showAvailabilityBadge: Boolean = true,
    val cropCenterFill: Boolean = true,
    val customFooter: String = "App Móvil Shop",
    val phoneNumber: String = "+535 322 6526"
)

data class VaultUiState(
    val hasKey: Boolean = false,
    val keyInvalidated: Boolean = false,
    val maskedHint: String? = null,
    val biometricStatus: BiometricStatus = BiometricStatus.UNAVAILABLE,
    val isUnlocked: Boolean = false,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null
)

class ExportAndSettingsViewModel(
    private val preferences: PreferencesRepository,
    private val geminiVault: GeminiVault,
    private val repository: CatalogRepository,
    private val mediaStorage: MediaStorageManager,
    private val geminiClient: GeminiApiClient
) : ViewModel() {

    val preferencesState: StateFlow<AppPreferences> = preferences.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppPreferences())

    private val _exportState = MutableStateFlow(ExportEditorState())
    val exportState: StateFlow<ExportEditorState> = _exportState.asStateFlow()

    private val _vaultState = MutableStateFlow(
        VaultUiState(
            hasKey = geminiVault.hasSavedKey(),
            keyInvalidated = geminiVault.isKeyInvalidated(),
            maskedHint = geminiVault.getMaskedHint(),
            biometricStatus = geminiVault.getBiometricStatus()
        )
    )
    val vaultState: StateFlow<VaultUiState> = _vaultState.asStateFlow()

    private val _discoveredModels = MutableStateFlow<List<GeminiModelOption>>(emptyList())
    val discoveredModels: StateFlow<List<GeminiModelOption>> = _discoveredModels.asStateFlow()

    private val _isLoadingModels = MutableStateFlow(false)
    val isLoadingModels: StateFlow<Boolean> = _isLoadingModels.asStateFlow()

    private val _modelsStatusMessage = MutableStateFlow<String?>(null)
    val modelsStatusMessage: StateFlow<String?> = _modelsStatusMessage.asStateFlow()

    private val _diagnostics = MutableStateFlow(CatalogDiagnostics())
    val diagnostics: StateFlow<CatalogDiagnostics> = _diagnostics.asStateFlow()

    private val _diagnosticsMessage = MutableStateFlow<String?>(null)
    val diagnosticsMessage: StateFlow<String?> = _diagnosticsMessage.asStateFlow()

    private val _isDiagnosticsBusy = MutableStateFlow(false)
    val isDiagnosticsBusy: StateFlow<Boolean> = _isDiagnosticsBusy.asStateFlow()

    fun selectExportProduct(productId: String, firstOptionId: String? = null) {
        _exportState.update { it.copy(selectedProductId = productId, selectedOptionId = firstOptionId) }
    }

    fun selectExportOption(optionId: String?) {
        _exportState.update { it.copy(selectedOptionId = optionId) }
    }

    fun setAdFormat(format: AdCardFormat) = _exportState.update { it.copy(format = format) }
    fun setAdTheme(theme: AdCardTheme) = _exportState.update { it.copy(cardTheme = theme) }
    fun setShowPrice(show: Boolean) = _exportState.update { it.copy(showPrice = show) }
    fun setShowTags(show: Boolean) = _exportState.update { it.copy(showTags = show) }
    fun setShowDescription(show: Boolean) = _exportState.update { it.copy(showDescription = show) }
    fun setShowAvailability(show: Boolean) = _exportState.update { it.copy(showAvailabilityBadge = show) }
    fun setCropCenterFill(crop: Boolean) = _exportState.update { it.copy(cropCenterFill = crop) }
    fun setCustomFooter(text: String) = _exportState.update { it.copy(customFooter = text.take(40)) }
    fun setPhoneNumber(text: String) = _exportState.update { it.copy(phoneNumber = text.take(24)) }

    suspend fun setThemeMode(mode: ThemeMode) = preferences.setThemeMode(mode)
    suspend fun setAccentVariant(variant: AccentColorVariant) = preferences.setAccentVariant(variant)
    suspend fun setDynamicColor(enabled: Boolean) = preferences.setDynamicColor(enabled)
    suspend fun setReduceTransparency(enabled: Boolean) = preferences.setReduceTransparency(enabled)
    suspend fun setGlassProfile(profile: com.example.ui.theme.GlassProfile) = preferences.setGlassProfile(profile)
    suspend fun setAnimationSpeed(speed: Float) = preferences.setAnimationSpeed(speed)
    suspend fun setReduceMotion(enabled: Boolean) = preferences.setReduceMotion(enabled)
    suspend fun setHapticsEnabled(enabled: Boolean) = preferences.setHapticsEnabled(enabled)
    suspend fun setHiddenHomeSections(hidden: Set<String>) = preferences.setHiddenHomeSections(hidden)
    suspend fun setGeminiModel(model: String) = preferences.setGeminiModel(model)
    suspend fun restoreCatalogSnapshot(record: org.json.JSONObject) = repository.restoreCatalogSnapshot(record)
    suspend fun setWorkspaceFolder(uri: String?, name: String?) = preferences.setWorkspaceFolder(uri, name)
    suspend fun setGestionConfig(
        rateUrl: String,
        paymentCard: String,
        paymentPhone: String,
        clientSurchargeCup: Double = com.example.domain.model.SubscriptionPricing.DEFAULT_CLIENT_SURCHARGE_CUP
    ) = preferences.setGestionConfig(rateUrl, paymentCard, paymentPhone, clientSurchargeCup)

    suspend fun setClientsNotificationsEnabled(enabled: Boolean) =
        preferences.setClientsNotificationsEnabled(enabled)

    fun refreshVaultStatus() {
        _vaultState.update {
            it.copy(
                hasKey = geminiVault.hasSavedKey(),
                keyInvalidated = geminiVault.isKeyInvalidated(),
                maskedHint = geminiVault.getMaskedHint(),
                biometricStatus = geminiVault.getBiometricStatus()
            )
        }
    }

    fun markVaultUnlocked(unlocked: Boolean) {
        _vaultState.update { it.copy(isUnlocked = unlocked, errorMessage = null) }
    }

    fun saveApiKey(rawKey: String) {
        runCatching { geminiVault.saveKey(rawKey) }
            .onSuccess {
                _vaultState.update {
                    it.copy(
                        hasKey = true,
                        keyInvalidated = false,
                        maskedHint = geminiVault.getMaskedHint(),
                        isUnlocked = false,
                        feedbackMessage = "API key cifrada en Android Keystore.",
                        errorMessage = null
                    )
                }
            }
            .onFailure { err ->
                _vaultState.update { it.copy(errorMessage = err.message ?: "No se pudo guardar la clave.") }
            }
    }

    fun clearApiKey() {
        geminiVault.clearKey()
        _discoveredModels.value = emptyList()
        _modelsStatusMessage.value = null
        _vaultState.update {
            it.copy(
                hasKey = false,
                keyInvalidated = false,
                maskedHint = null,
                isUnlocked = false,
                feedbackMessage = "API key eliminada de la bóveda.",
                errorMessage = null
            )
        }
    }

    fun setVaultFeedback(message: String?, error: String? = null) {
        _vaultState.update { it.copy(feedbackMessage = message, errorMessage = error) }
    }

    /**
     * Fetches live Gemini models supporting `generateContent`. Never auto-selects a model.
     */
    fun refreshGeminiModels() {
        val key = geminiVault.decryptKey()
        if (geminiVault.isKeyInvalidated()) {
            refreshVaultStatus()
            _modelsStatusMessage.value = "La clave del sistema se invalidó. Vuelve a guardar tu API key."
            return
        }
        if (key.isNullOrBlank()) {
            _modelsStatusMessage.value = "Guarda primero tu API key para consultar modelos."
            return
        }
        viewModelScope.launch {
            _isLoadingModels.value = true
            _modelsStatusMessage.value = null
            try {
                val res = geminiClient.listAvailableModels(key)
                res.onSuccess { models ->
                    _discoveredModels.value = models
                    _modelsStatusMessage.value = "${models.size} modelos disponibles cargados. Elige el que prefieras."
                }.onFailure { err ->
                    _modelsStatusMessage.value = err.message ?: "No se pudieron actualizar los modelos."
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _isLoadingModels.value = false
            }
        }
    }

    fun refreshDiagnostics() {
        viewModelScope.launch {
            _isDiagnosticsBusy.value = true
            try {
                val products = repository.getAllProductsSnapshot()
                val groups = repository.getAllGroupsSnapshot()
                val providers = repository.getAllProvidersSnapshot()
                val referencedPaths = products.flatMap { p -> p.images.map { it.relativePath } }.toSet()
                val ftsCount = repository.getFtsRowCount()
                val mediaCount = mediaStorage.countMediaFiles()
                val mediaBytes = mediaStorage.calculateMediaUsageBytes()
                val cacheBytes = mediaStorage.calculateCacheUsageBytes()
                val orphans = mediaStorage.countOrphanMedia(referencedPaths)
                _diagnostics.value = CatalogDiagnostics(
                    productCount = products.size,
                    imageRefCount = referencedPaths.size,
                    groupCount = groups.size,
                    providerCount = providers.size,
                    ftsRowCount = ftsCount,
                    mediaFileCount = mediaCount,
                    mediaDiskBytes = mediaBytes,
                    cacheDiskBytes = cacheBytes,
                    orphanMediaCount = orphans
                )
            } catch (e: CancellationException) {
                throw e
            } finally {
                _isDiagnosticsBusy.value = false
            }
        }
    }

    fun cleanupOrphans() {
        viewModelScope.launch {
            _isDiagnosticsBusy.value = true
            try {
                val products = repository.getAllProductsSnapshot()
                val referenced = products.flatMap { p -> p.images.map { it.relativePath } }.toSet()
                val removed = mediaStorage.cleanupOrphanMedia(referenced)
                _diagnosticsMessage.value = if (removed > 0) {
                    "Se eliminaron $removed imágenes huérfanas."
                } else {
                    "No hay imágenes huérfanas para limpiar."
                }
                refreshDiagnostics()
            } catch (e: CancellationException) {
                throw e
            } finally {
                _isDiagnosticsBusy.value = false
            }
        }
    }

    fun rebuildFts() {
        viewModelScope.launch {
            _isDiagnosticsBusy.value = true
            try {
                val indexed = repository.rebuildFtsIndex()
                _diagnosticsMessage.value = "Índice de búsqueda reconstruido ($indexed productos)."
                refreshDiagnostics()
            } catch (e: CancellationException) {
                throw e
            } finally {
                _isDiagnosticsBusy.value = false
            }
        }
    }

    fun clearTempCaches() {
        viewModelScope.launch {
            _isDiagnosticsBusy.value = true
            try {
                val freed = mediaStorage.clearTempCaches()
                val kb = (freed / 1024L).coerceAtLeast(0L)
                _diagnosticsMessage.value = "Cachés temporales liberadas ($kb KB)."
                refreshDiagnostics()
            } catch (e: CancellationException) {
                throw e
            } finally {
                _isDiagnosticsBusy.value = false
            }
        }
    }
}
