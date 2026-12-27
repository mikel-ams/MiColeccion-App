package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.MediaStorageManager
import com.example.data.local.PreferencesRepository
import com.example.data.remote.GeminiApiClient
import com.example.data.repository.CatalogRepository
import com.example.data.security.GeminiVault
import com.example.domain.logic.CommercialRules
import com.example.domain.logic.MarkdownManifestParser
import com.example.domain.logic.PriceFormatter
import com.example.domain.model.AvailabilityStatus
import com.example.domain.model.CatalogProvider
import com.example.domain.model.CommercialModality
import com.example.domain.model.EditorDraft
import com.example.domain.model.Product
import com.example.domain.model.ProductCondition
import com.example.domain.model.ProductImage
import com.example.domain.model.ProductOption
import com.example.domain.model.ProviderPrice
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class EditorUiState(
    val isEditingExisting: Boolean = false,
    val productId: String = UUID.randomUUID().toString().take(12),
    val name: String = "",
    val description: String = "",
    val condition: ProductCondition = ProductCondition.NEW,
    val modality: CommercialModality = CommercialModality.SINGLE_PRICE,
    val primaryPriceText: String = "",
    val currency: String = "USD",
    val availability: AvailabilityStatus = AvailabilityStatus.AVAILABLE,
    val groupId: String? = null,
    val selectedProviderIds: List<String> = emptyList(),
    // Preserved even when switching to VARIANTS or PLANS
    val providerPriceTexts: Map<String, String> = emptyMap(),
    val options: List<ProductOption> = emptyList(),
    val tags: List<String> = emptyList(),
    val imagePaths: List<String> = emptyList(),
    val detectedColorHex: String? = null,
    val detectedColorName: String? = null,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val isAiBusy: Boolean = false,
    val isSaving: Boolean = false,
    val recoveredDraftAvailable: Boolean = false,
    val savedProductId: String? = null
) {
    val showProviderPrices: Boolean
        get() = CommercialRules.shouldShowProviderPrices(modality)
}

class EditorViewModel(
    private val repository: CatalogRepository,
    private val preferences: PreferencesRepository,
    private val mediaStorage: MediaStorageManager,
    private val geminiVault: GeminiVault,
    private val geminiClient: GeminiApiClient
) : ViewModel() {

    private val _state = MutableStateFlow(EditorUiState())
    val state: StateFlow<EditorUiState> = _state.asStateFlow()

    private var draftSaveJob: Job? = null
    private var pendingDraft: EditorDraft? = null

    fun prepareNewProduct() {
        viewModelScope.launch {
            val savedDraft = preferences.editorDraftFlow.first()
            if (savedDraft != null && savedDraft.productId == null && savedDraft.name.isNotBlank()) {
                pendingDraft = savedDraft
                _state.value = EditorUiState(recoveredDraftAvailable = true)
            } else {
                pendingDraft = null
                _state.value = EditorUiState(productId = UUID.randomUUID().toString().take(12))
            }
        }
    }

    fun loadProduct(product: Product) {
        viewModelScope.launch {
            val savedDraft = preferences.editorDraftFlow.first()
            pendingDraft = if (savedDraft != null && savedDraft.productId == product.id) savedDraft else null
            _state.value = EditorUiState(
                isEditingExisting = true,
                productId = product.id,
                name = product.name,
                description = product.description,
                condition = product.condition,
                modality = product.modality,
                primaryPriceText = product.primaryPrice?.let {
                    if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
                }.orEmpty(),
                currency = product.currency,
                availability = product.availability,
                groupId = product.groupId,
                selectedProviderIds = product.providerIds,
                providerPriceTexts = product.providerPrices.associate {
                    it.providerId to (if (it.price % 1.0 == 0.0) it.price.toLong().toString() else it.price.toString())
                },
                options = product.options,
                tags = product.tags,
                imagePaths = product.images.map { it.relativePath },
                detectedColorHex = product.detectedColorHex,
                detectedColorName = product.detectedColorName,
                recoveredDraftAvailable = pendingDraft != null
            )
        }
    }

    fun applyRecoveredDraft() {
        val draft = pendingDraft ?: return
        _state.update {
            it.copy(
                productId = draft.productId ?: it.productId,
                name = draft.name,
                description = draft.description,
                condition = draft.condition,
                modality = draft.modality,
                primaryPriceText = draft.primaryPriceText,
                currency = draft.currency,
                availability = draft.availability,
                groupId = draft.groupId,
                selectedProviderIds = draft.selectedProviderIds,
                providerPriceTexts = draft.providerPriceTexts,
                options = draft.options,
                tags = draft.tags,
                imagePaths = draft.imagePaths,
                detectedColorHex = draft.detectedColorHex,
                detectedColorName = draft.detectedColorName,
                recoveredDraftAvailable = false,
                infoMessage = "Borrador restaurado."
            )
        }
        pendingDraft = null
    }

    fun discardRecoveredDraft() {
        pendingDraft = null
        _state.update { it.copy(recoveredDraftAvailable = false) }
        viewModelScope.launch { preferences.clearEditorDraft() }
    }

    fun updateName(value: String) = mutateAndScheduleDraft { copy(name = value, errorMessage = null) }
    fun updateDescription(value: String) = mutateAndScheduleDraft { copy(description = value) }
    fun updateCondition(value: ProductCondition) = mutateAndScheduleDraft { copy(condition = value) }
    fun updateModality(value: CommercialModality) = mutateAndScheduleDraft { copy(modality = value, errorMessage = null) }
    fun updatePrimaryPrice(value: String) = mutateAndScheduleDraft { copy(primaryPriceText = value, errorMessage = null) }
    fun updateCurrency(value: String) = mutateAndScheduleDraft { copy(currency = value.uppercase().take(5)) }
    fun updateAvailability(value: AvailabilityStatus) = mutateAndScheduleDraft { copy(availability = value) }
    fun updateGroup(groupId: String?) = mutateAndScheduleDraft { copy(groupId = groupId) }

    fun toggleProvider(providerId: String) = mutateAndScheduleDraft {
        val current = selectedProviderIds.toMutableList()
        if (providerId in current) current.remove(providerId) else current.add(providerId)
        copy(selectedProviderIds = current)
    }

    fun updateProviderPrice(providerId: String, value: String) = mutateAndScheduleDraft {
        copy(providerPriceTexts = providerPriceTexts + (providerId to value))
    }

    fun addTag(tag: String) = mutateAndScheduleDraft {
        val clean = tag.trim()
        if (clean.isBlank() || tags.any { it.equals(clean, ignoreCase = true) }) this
        else copy(tags = tags + clean)
    }

    fun updateTag(index: Int, newText: String) = mutateAndScheduleDraft {
        val clean = newText.trim()
        if (index !in tags.indices || clean.isBlank()) this
        else copy(tags = tags.toMutableList().apply { set(index, clean) })
    }

    fun removeTag(index: Int) = mutateAndScheduleDraft {
        if (index !in tags.indices) this
        else copy(tags = tags.toMutableList().apply { removeAt(index) })
    }

    fun addOption(name: String, priceText: String, stockText: String, featuresText: String) {
        val cleanName = name.trim()
        val parsedPrice = PriceFormatter.parsePositiveDouble(priceText)
        if (cleanName.isBlank() || parsedPrice == null) {
            _state.update { it.copy(errorMessage = "La opción requiere nombre y un precio válido > 0.") }
            return
        }
        val stock = stockText.trim().toIntOrNull()?.coerceAtLeast(0)
        val features = featuresText.split(",", "\n").map { it.trim() }.filter { it.isNotBlank() }
        mutateAndScheduleDraft {
            val newOpt = ProductOption(
                id = "${productId}_opt_${UUID.randomUUID().toString().take(6)}",
                productId = productId,
                name = cleanName,
                price = parsedPrice,
                stock = stock,
                features = features,
                sortOrder = options.size,
                isPlan = modality == CommercialModality.PLANS
            )
            copy(options = options + newOpt, errorMessage = null)
        }
    }

    fun updateOption(option: ProductOption) = mutateAndScheduleDraft {
        copy(options = options.map { if (it.id == option.id) option else it })
    }

    fun removeOption(optionId: String) = mutateAndScheduleDraft {
        copy(options = options.filterNot { it.id == optionId })
    }

    fun addImageFromUri(uri: Uri) {
        viewModelScope.launch {
            val savedPath = mediaStorage.importImageFromUri(uri)
            if (savedPath != null) {
                val color = if (_state.value.detectedColorName == null) {
                    mediaStorage.detectDominantColorOffline(savedPath)
                } else null
                mutateAndScheduleDraft {
                    copy(
                        imagePaths = imagePaths + savedPath,
                        detectedColorHex = color?.hex ?: detectedColorHex,
                        detectedColorName = color?.name ?: detectedColorName,
                        infoMessage = if (color != null) "Color local detectado: ${color.name}" else "Imagen optimizada en WebP."
                    )
                }
            } else {
                _state.update { it.copy(errorMessage = "No se pudo importar la imagen seleccionada.") }
            }
        }
    }

    fun removeImage(path: String) = mutateAndScheduleDraft {
        copy(imagePaths = imagePaths.filterNot { it == path })
    }

    fun detectColorNow() {
        val cover = _state.value.imagePaths.firstOrNull() ?: run {
            _state.update { it.copy(errorMessage = "Agrega primero una imagen para detectar su color.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isAiBusy = true, errorMessage = null) }
            try {
                val offlineColor = mediaStorage.detectDominantColorOffline(cover)
                val key = geminiVault.decryptKey()
                val file = mediaStorage.resolveSafeMediaFile(cover)
                if (!key.isNullOrBlank() && file != null && file.exists()) {
                    val model = preferences.preferencesFlow.first().geminiModel
                    val res = geminiClient.detectColorNameFromImage(key, model, file)
                    res.onSuccess { colorName ->
                        mutateAndScheduleDraft {
                            copy(
                                detectedColorName = colorName.trim(),
                                detectedColorHex = offlineColor?.hex ?: detectedColorHex,
                                isAiBusy = false,
                                infoMessage = "Color detectado con Gemini: ${colorName.trim()}"
                            )
                        }
                    }.onFailure {
                        mutateAndScheduleDraft {
                            copy(
                                detectedColorName = offlineColor?.name ?: detectedColorName,
                                detectedColorHex = offlineColor?.hex ?: detectedColorHex,
                                isAiBusy = false,
                                infoMessage = "Color detectado offline (Palette): ${offlineColor?.name ?: "Desconocido"}"
                            )
                        }
                    }
                } else {
                    mutateAndScheduleDraft {
                        copy(
                            detectedColorName = offlineColor?.name ?: detectedColorName,
                            detectedColorHex = offlineColor?.hex ?: detectedColorHex,
                            isAiBusy = false,
                            infoMessage = "Color detectado localmente (Palette): ${offlineColor?.name ?: "Desconocido"}"
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    fun generateDescriptionWithAi() {
        val current = _state.value
        if (current.name.isBlank()) {
            _state.update { it.copy(errorMessage = "Escribe el nombre del producto antes de generar la descripción.") }
            return
        }
        val key = geminiVault.decryptKey()
        if (key.isNullOrBlank()) {
            _state.update { it.copy(errorMessage = "Configura tu API key en Ajustes → Gemini IA y bóveda.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isAiBusy = true, errorMessage = null) }
            try {
                val model = preferences.preferencesFlow.first().geminiModel
                val res = geminiClient.generateDescription(
                    apiKey = key,
                    model = model,
                    productName = current.name,
                    tags = current.tags,
                    conditionLabel = current.condition.label
                )
                res.onSuccess { generated ->
                    mutateAndScheduleDraft {
                        copy(
                            description = generated,
                            isAiBusy = false,
                            infoMessage = "Descripción generada con Gemini."
                        )
                    }
                }.onFailure { err ->
                    _state.update { it.copy(isAiBusy = false, errorMessage = err.message ?: "Error al consultar Gemini.") }
                }
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    fun suggestGroupWithAi() {
        val current = _state.value
        if (current.name.isBlank()) {
            _state.update { it.copy(errorMessage = "Escribe el nombre del producto para sugerir un grupo.") }
            return
        }
        val key = geminiVault.decryptKey()
        if (key.isNullOrBlank()) {
            _state.update { it.copy(errorMessage = "Configura tu API key en Ajustes → Gemini IA y bóveda.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isAiBusy = true, errorMessage = null) }
            try {
                val existingGroups = repository.getAllGroupsSnapshot()
                val model = preferences.preferencesFlow.first().geminiModel
                val res = geminiClient.suggestGroup(
                    apiKey = key,
                    model = model,
                    productName = current.name,
                    description = current.description,
                    existingGroups = existingGroups.map { it.name }
                )
                res.onSuccess { suggestion ->
                    val clean = suggestion.trim().removeSuffix(".")
                    val matched = existingGroups.firstOrNull { it.name.equals(clean, ignoreCase = true) }
                        ?: repository.addOrUpdateGroup(clean)
                    mutateAndScheduleDraft {
                        copy(
                            groupId = matched.id,
                            isAiBusy = false,
                            infoMessage = "Grupo sugerido: ${matched.name}"
                        )
                    }
                }.onFailure { err ->
                    _state.update { it.copy(isAiBusy = false, errorMessage = err.message ?: "Error al sugerir grupo.") }
                }
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    fun clearFeedback() {
        _state.update { it.copy(errorMessage = null, infoMessage = null) }
    }

    fun saveProduct(allProviders: List<CatalogProvider>) {
        val s = _state.value
        val validationError = CommercialRules.validateProductForSave(
            name = s.name,
            modality = s.modality,
            primaryPriceText = s.primaryPriceText,
            options = s.options
        )
        if (validationError != null) {
            _state.update { it.copy(errorMessage = validationError) }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, errorMessage = null) }
            try {
                val providerMap = allProviders.associateBy { it.id }
                // Preserve provider prices in DB even if modality is VARIANTS/PLANS
                val preservedPrices = s.providerPriceTexts.mapNotNull { (pId, raw) ->
                    val price = PriceFormatter.parsePositiveDouble(raw) ?: return@mapNotNull null
                    ProviderPrice(pId, providerMap[pId]?.name ?: pId, price)
                }

                val id = if (s.isEditingExisting) s.productId else {
                    MarkdownManifestParser.slugify(s.name) + "-" + s.productId.take(6)
                }

                val product = Product(
                    id = id,
                    name = s.name.trim(),
                    description = s.description.trim(),
                    condition = s.condition,
                    modality = s.modality,
                    primaryPrice = PriceFormatter.parsePositiveDouble(s.primaryPriceText),
                    currency = s.currency.ifBlank { "USD" },
                    availability = s.availability,
                    groupId = s.groupId,
                    providerIds = s.selectedProviderIds,
                    providerPrices = preservedPrices,
                    options = s.options.mapIndexed { i, opt ->
                        opt.copy(productId = id, sortOrder = i, isPlan = s.modality == CommercialModality.PLANS)
                    },
                    tags = s.tags,
                    images = s.imagePaths.mapIndexed { i, path ->
                        ProductImage("${id}_img_$i", id, path, sortOrder = i)
                    },
                    detectedColorHex = s.detectedColorHex,
                    detectedColorName = s.detectedColorName,
                    updatedAt = System.currentTimeMillis()
                )
                repository.saveProduct(product)
                draftSaveJob?.cancel()
                preferences.clearEditorDraft()
                _state.update { it.copy(isSaving = false, savedProductId = id) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(isSaving = false, errorMessage = e.message ?: "Error al guardar el producto.") }
            }
        }
    }

    fun consumeSavedSignal() {
        _state.update { it.copy(savedProductId = null) }
    }

    private fun mutateAndScheduleDraft(transform: EditorUiState.() -> EditorUiState) {
        _state.update(transform)
        draftSaveJob?.cancel()
        draftSaveJob = viewModelScope.launch {
            delay(450)
            val s = _state.value
            if (s.name.isNotBlank() || s.description.isNotBlank() || s.tags.isNotEmpty() || s.options.isNotEmpty()) {
                preferences.saveEditorDraft(
                    EditorDraft(
                        productId = if (s.isEditingExisting) s.productId else null,
                        name = s.name,
                        description = s.description,
                        condition = s.condition,
                        modality = s.modality,
                        primaryPriceText = s.primaryPriceText,
                        currency = s.currency,
                        availability = s.availability,
                        groupId = s.groupId,
                        selectedProviderIds = s.selectedProviderIds,
                        providerPriceTexts = s.providerPriceTexts,
                        options = s.options,
                        tags = s.tags,
                        imagePaths = s.imagePaths,
                        detectedColorHex = s.detectedColorHex,
                        detectedColorName = s.detectedColorName
                    )
                )
            }
        }
    }
}
