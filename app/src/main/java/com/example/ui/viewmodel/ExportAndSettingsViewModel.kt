package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppPreferences
import com.example.data.local.PreferencesRepository
import com.example.data.security.BiometricStatus
import com.example.data.security.GeminiVault
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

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
    val maskedHint: String? = null,
    val biometricStatus: BiometricStatus = BiometricStatus.UNAVAILABLE,
    val isUnlocked: Boolean = false,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null
)

class ExportAndSettingsViewModel(
    private val preferences: PreferencesRepository,
    private val geminiVault: GeminiVault
) : ViewModel() {

    val preferencesState: StateFlow<AppPreferences> = preferences.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppPreferences())

    private val _exportState = MutableStateFlow(ExportEditorState())
    val exportState: StateFlow<ExportEditorState> = _exportState.asStateFlow()

    private val _vaultState = MutableStateFlow(
        VaultUiState(
            hasKey = geminiVault.hasSavedKey(),
            maskedHint = geminiVault.getMaskedHint(),
            biometricStatus = geminiVault.getBiometricStatus()
        )
    )
    val vaultState: StateFlow<VaultUiState> = _vaultState.asStateFlow()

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
    suspend fun setDynamicColor(enabled: Boolean) = preferences.setDynamicColor(enabled)
    suspend fun setReduceTransparency(enabled: Boolean) = preferences.setReduceTransparency(enabled)
    suspend fun setGeminiModel(model: String) = preferences.setGeminiModel(model)
    suspend fun setWorkspaceFolder(uri: String?, name: String?) = preferences.setWorkspaceFolder(uri, name)

    fun refreshVaultStatus() {
        _vaultState.update {
            it.copy(
                hasKey = geminiVault.hasSavedKey(),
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
        _vaultState.update {
            it.copy(
                hasKey = false,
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
}
