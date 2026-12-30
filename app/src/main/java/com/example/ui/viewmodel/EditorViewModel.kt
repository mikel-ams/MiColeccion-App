package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ColorCacheEntity
import com.example.data.local.MediaStorageManager
import com.example.data.local.PreferencesRepository
import com.example.data.remote.GeminiApiClient
import com.example.data.repository.CatalogRepository
import com.example.data.security.GeminiVault
import com.example.domain.logic.CommercialRules
import com.example.domain.logic.MarkdownManifestParser
import com.example.domain.logic.ParsedAdProduct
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
import java.io.File
import java.util.Locale
import java.util.UUID

data class EditorUiState(
    val isEditingExisting: Boolean = false,
    val productId: String = UUID.randomUUID().toString().replace("-", ""),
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
    val providerCostTexts: Map<String, String> = emptyMap(),
    val providerCommissionTexts: Map<String, String> = emptyMap(),
    val options: List<ProductOption> = emptyList(),
    val tags: List<String> = emptyList(),
    val suggestedTags: List<String> = emptyList(),
    val imagePaths: List<String> = emptyList(),
    val originalImages: List<ProductImage> = emptyList(),
    val detectedColorHex: String? = null,
    val detectedColorName: String? = null,
    val revision: Int = 0,
    val colorIds: List<String> = emptyList(),
    val legacyMetaJson: String = "",
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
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
    private var activeAiJob: Job? = null
    private var pendingDraft: EditorDraft? = null
    private val newlyAddedImagePaths = mutableSetOf<String>()

    fun prepareNewProduct() {
        cancelAiRequest(silent = true)
        newlyAddedImagePaths.clear()
        viewModelScope.launch {
            val savedDraft = preferences.editorDraftFlow.first()
            if (savedDraft != null && savedDraft.productId == null && savedDraft.name.isNotBlank()) {
                pendingDraft = savedDraft
                _state.value = EditorUiState(recoveredDraftAvailable = true)
            } else {
                pendingDraft = null
                _state.value = EditorUiState(productId = UUID.randomUUID().toString().replace("-", ""))
            }
        }
    }

    fun prepareFromParsedAd(ad: ParsedAdProduct) {
        cancelAiRequest(silent = true)
        newlyAddedImagePaths.clear()
        pendingDraft = null
        val newId = UUID.randomUUID().toString().replace("-", "")
        val hasVariants = ad.variants.isNotEmpty()
        val options = if (hasVariants) {
            ad.variants.mapIndexed { idx, v ->
                ProductOption(
                    id = "${newId}_opt_$idx",
                    productId = newId,
                    name = v.label,
                    price = v.price,
                    features = v.features,
                    sortOrder = idx,
                    isPlan = false
                )
            }
        } else emptyList()
        _state.value = EditorUiState(
            productId = newId,
            name = ad.name,
            description = ad.description,
            modality = if (hasVariants) CommercialModality.VARIANTS else CommercialModality.SINGLE_PRICE,
            primaryPriceText = if (!hasVariants && ad.primaryPrice != null) {
                if (ad.primaryPrice % 1.0 == 0.0) ad.primaryPrice.toLong().toString() else ad.primaryPrice.toString()
            } else "",
            currency = "USD",
            options = options,
            infoMessage = "Datos cargados desde anuncio."
        )
    }

    fun loadProduct(product: Product) {
        cancelAiRequest(silent = true)
        newlyAddedImagePaths.clear()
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
                providerPriceTexts = product.providerPrices
                    .filter { it.price > 0.0 }
                    .associate { it.providerId to PriceFormatter.formatInput(it.price) },
                providerCostTexts = product.providerPrices
                    .filter { it.costText.isNotBlank() }
                    .associate { it.providerId to it.costText },
                providerCommissionTexts = product.providerPrices
                    .filter { it.commissionText.isNotBlank() }
                    .associate { it.providerId to it.commissionText },
                options = product.options,
                tags = product.tags,
                imagePaths = product.images.map { it.relativePath },
                originalImages = product.images,
                detectedColorHex = product.detectedColorHex,
                detectedColorName = product.detectedColorName,
                revision = product.revision,
                colorIds = product.colorIds,
                legacyMetaJson = product.legacyMetaJson,
                sortOrder = product.sortOrder,
                createdAt = product.createdAt,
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
                providerCostTexts = draft.providerCostTexts ?: it.providerCostTexts,
                providerCommissionTexts = draft.providerCommissionTexts ?: it.providerCommissionTexts,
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

    fun cleanupUnsavedImagesOnDiscard() {
        cancelAiRequest(silent = true)
        val toDelete = newlyAddedImagePaths.toList()
        newlyAddedImagePaths.clear()
        if (toDelete.isNotEmpty()) {
            viewModelScope.launch {
                toDelete.forEach { mediaStorage.deleteSafeMediaFile(it) }
            }
        }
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

    fun updateProviderCost(providerId: String, value: String) = mutateAndScheduleDraft {
        copy(providerCostTexts = providerCostTexts + (providerId to value))
    }

    fun updateProviderCommission(providerId: String, value: String) = mutateAndScheduleDraft {
        copy(providerCommissionTexts = providerCommissionTexts + (providerId to value))
    }

    fun addTag(tag: String) = mutateAndScheduleDraft {
        val clean = tag.trim()
        if (clean.isBlank() || tags.any { it.equals(clean, ignoreCase = true) }) this
        else copy(
            tags = tags + clean,
            suggestedTags = suggestedTags.filterNot { it.equals(clean, ignoreCase = true) }
        )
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

    fun moveTagUp(index: Int) = mutateAndScheduleDraft {
        if (index <= 0 || index !in tags.indices) this
        else copy(tags = tags.toMutableList().apply {
            val item = removeAt(index)
            add(index - 1, item)
        })
    }

    fun moveTagDown(index: Int) = mutateAndScheduleDraft {
        if (index < 0 || index >= tags.lastIndex) this
        else copy(tags = tags.toMutableList().apply {
            val item = removeAt(index)
            add(index + 1, item)
        })
    }

    fun addOption(name: String, priceText: String, stockText: String, featuresText: String,
                  costText: String = "", commissionText: String = "", editingId: String? = null): Boolean {
        val cleanName = name.trim()
        val parsedPrice = PriceFormatter.parsePositiveDouble(priceText)
        if (cleanName.isBlank() || parsedPrice == null) {
            _state.update { it.copy(errorMessage = "La opción requiere nombre y un precio válido > 0.") }
            return false
        }
        if (listOf(costText, commissionText).any { it.isNotBlank() && PriceFormatter.parseNonNegativeAmount(it) == null }) {
            _state.update { it.copy(errorMessage = "Costo o comisión inválidos.") }
            return false
        }
        val stock = stockText.trim().toIntOrNull()?.coerceAtLeast(0)
        val features = featuresText.split(",", "\n").map { it.trim() }.filter { it.isNotBlank() }
        mutateAndScheduleDraft {
            val previous = options.firstOrNull { it.id == editingId }
            val newOpt = ProductOption(
                id = previous?.id ?: UUID.randomUUID().toString().replace("-", ""),
                productId = productId,
                name = cleanName,
                price = parsedPrice,
                stock = stock,
                features = features,
                sortOrder = previous?.sortOrder ?: options.size,
                isPlan = modality == CommercialModality.PLANS,
                costText = costText.trim(),
                commissionText = commissionText.trim(),
                legacyProviderId = previous?.legacyProviderId
            )
            copy(options = if (previous != null) options.map { if (it.id == previous.id) newOpt else it } else options + newOpt, errorMessage = null)
        }
        return true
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
                newlyAddedImagePaths.add(savedPath)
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

    fun removeImage(path: String) {
        mutateAndScheduleDraft {
            copy(imagePaths = imagePaths.filterNot { it == path })
        }
        if (newlyAddedImagePaths.remove(path)) {
            viewModelScope.launch { mediaStorage.deleteSafeMediaFile(path) }
        }
    }

    fun moveImageUp(index: Int) = mutateAndScheduleDraft {
        if (index <= 0 || index !in imagePaths.indices) this
        else copy(imagePaths = imagePaths.toMutableList().apply {
            val item = removeAt(index)
            add(index - 1, item)
        })
    }

    fun moveImageDown(index: Int) = mutateAndScheduleDraft {
        if (index < 0 || index >= imagePaths.lastIndex) this
        else copy(imagePaths = imagePaths.toMutableList().apply {
            val item = removeAt(index)
            add(index + 1, item)
        })
    }

    fun setCoverImage(index: Int) = mutateAndScheduleDraft {
        if (index <= 0 || index !in imagePaths.indices) this
        else copy(imagePaths = imagePaths.toMutableList().apply {
            val item = removeAt(index)
            add(0, item)
        }, infoMessage = "Portada actualizada.")
    }

    fun applyEditedImage(originalPath: String, tempFile: File) {
        viewModelScope.launch {
            val newPath = mediaStorage.commitEditedTempImage(tempFile)
            if (newPath == null) {
                _state.update { it.copy(errorMessage = "No se pudo guardar la imagen editada.") }
                return@launch
            }
            newlyAddedImagePaths.add(newPath)
            val replacedTemp = newlyAddedImagePaths.remove(originalPath)
            mutateAndScheduleDraft {
                copy(
                    imagePaths = imagePaths.map { if (it == originalPath) newPath else it },
                    infoMessage = "Imagen WebP optimizada y aplicada."
                )
            }
            if (replacedTemp) {
                mediaStorage.deleteSafeMediaFile(originalPath)
            }
        }
    }

    fun cancelAiRequest(silent: Boolean = false) {
        val hadJob = activeAiJob?.isActive == true
        activeAiJob?.cancel()
        activeAiJob = null
        if (!silent && hadJob) {
            _state.update { it.copy(isAiBusy = false, infoMessage = "Operación cancelada.") }
        } else {
            _state.update { it.copy(isAiBusy = false) }
        }
    }

    fun detectColorNow() {
        val cover = _state.value.imagePaths.firstOrNull() ?: run {
            _state.update { it.copy(errorMessage = "Agrega primero una imagen para detectar su color.") }
            return
        }
        activeAiJob?.cancel()
        activeAiJob = viewModelScope.launch {
            _state.update { it.copy(isAiBusy = true, errorMessage = null) }
            try {
                val offlineColor = mediaStorage.detectDominantColorOffline(cover)
                val clusters = mediaStorage.extractColorClusters(cover)
                val key = geminiVault.decryptKey()
                val file = mediaStorage.resolveSafeMediaFile(cover)
                val finalColorName = if (!key.isNullOrBlank() && file != null && file.exists()) {
                    val model = preferences.preferencesFlow.first().geminiModel
                    val res = geminiClient.detectColorNameFromImage(key, model, file)
                    res.getOrNull()?.trim()?.takeIf { it.isNotBlank() }
                } else null

                val resolvedName = finalColorName ?: offlineColor?.name
                // Update incremental RGB color_cache locally (no bitmaps stored)
                val topCluster = clusters.firstOrNull()
                if (resolvedName != null && topCluster != null) {
                    val sig = resolvedName.lowercase(Locale.ROOT).trim()
                    val existing = repository.getColorCache(sig)
                    val prevObj = existing?.clustersJson
                        ?.takeIf { it.isNotBlank() }
                        ?.let { runCatching { org.json.JSONObject(it) }.getOrNull() }
                    val prevCount = prevObj?.optInt("n", 0)?.coerceAtLeast(0) ?: 0
                    val prevR = prevObj?.optInt("r", topCluster.avgR) ?: topCluster.avgR
                    val prevG = prevObj?.optInt("g", topCluster.avgG) ?: topCluster.avgG
                    val prevB = prevObj?.optInt("b", topCluster.avgB) ?: topCluster.avgB
                    val nextCount = (prevCount + 1).coerceAtLeast(1)
                    val avgR = ((prevR * prevCount) + topCluster.avgR) / nextCount
                    val avgG = ((prevG * prevCount) + topCluster.avgG) / nextCount
                    val avgB = ((prevB * prevCount) + topCluster.avgB) / nextCount
                    val mergedHex = String.format(Locale.US, "#%02X%02X%02X", avgR.coerceIn(0, 255), avgG.coerceIn(0, 255), avgB.coerceIn(0, 255))
                    val clusterPayload = org.json.JSONObject().apply {
                        put("r", avgR)
                        put("g", avgG)
                        put("b", avgB)
                        put("n", nextCount)
                    }.toString()
                    repository.saveColorCache(
                        ColorCacheEntity(
                            signature = sig,
                            rgbHex = offlineColor?.hex ?: mergedHex,
                            colorName = resolvedName,
                            clustersJson = clusterPayload,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                }

                mutateAndScheduleDraft {
                    copy(
                        detectedColorName = resolvedName ?: detectedColorName,
                        detectedColorHex = offlineColor?.hex ?: detectedColorHex,
                        isAiBusy = false,
                        infoMessage = when {
                            finalColorName != null -> "Color detectado con Gemini: $finalColorName"
                            offlineColor != null -> "Color detectado offline (Palette): ${offlineColor.name}"
                            else -> "No se pudo detectar el color."
                        }
                    )
                }
            } catch (e: CancellationException) {
                _state.update { it.copy(isAiBusy = false) }
                throw e
            } finally {
                activeAiJob = null
            }
        }
    }

    fun suggestTagsWithAi(allCatalogTags: List<String>) {
        val current = _state.value
        if (current.name.isBlank() && current.description.isBlank()) {
            _state.update { it.copy(errorMessage = "Escribe un nombre o descripción para sugerir etiquetas.") }
            return
        }
        val haystack = "${current.name} ${current.description}".lowercase(Locale.ROOT)
        val localMatches = allCatalogTags
            .filter { tag ->
                val clean = tag.trim()
                clean.isNotBlank() &&
                    current.tags.none { it.equals(clean, ignoreCase = true) } &&
                    haystack.contains(clean.lowercase(Locale.ROOT))
            }
            .distinctBy { it.lowercase(Locale.ROOT) }
            .take(6)

        val key = geminiVault.decryptKey()
        if (key.isNullOrBlank()) {
            _state.update {
                it.copy(
                    suggestedTags = localMatches,
                    infoMessage = if (localMatches.isNotEmpty()) {
                        "Etiquetas sugeridas localmente (${localMatches.size})."
                    } else {
                        "Sin coincidencias locales. Configura Gemini para sugerencias avanzadas."
                    }
                )
            }
            return
        }

        activeAiJob?.cancel()
        activeAiJob = viewModelScope.launch {
            _state.update { it.copy(isAiBusy = true, errorMessage = null, suggestedTags = localMatches) }
            try {
                val model = preferences.preferencesFlow.first().geminiModel
                val res = geminiClient.suggestTags(
                    apiKey = key,
                    model = model,
                    productName = current.name,
                    description = current.description,
                    existingCatalogTags = allCatalogTags
                )
                res.onSuccess { remote ->
                    val merged = (localMatches + remote)
                        .filter { cand -> current.tags.none { it.equals(cand, ignoreCase = true) } }
                        .distinctBy { it.lowercase(Locale.ROOT) }
                        .take(8)
                    _state.update {
                        it.copy(
                            isAiBusy = false,
                            suggestedTags = merged,
                            infoMessage = if (merged.isNotEmpty()) "Sugerencias listas: ${merged.size} etiquetas." else "No se encontraron nuevas etiquetas."
                        )
                    }
                }.onFailure { err ->
                    _state.update {
                        it.copy(
                            isAiBusy = false,
                            suggestedTags = localMatches,
                            errorMessage = err.message ?: "Error al sugerir etiquetas."
                        )
                    }
                }
            } catch (e: CancellationException) {
                _state.update { it.copy(isAiBusy = false) }
                throw e
            } finally {
                activeAiJob = null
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
        activeAiJob?.cancel()
        activeAiJob = viewModelScope.launch {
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
                _state.update { it.copy(isAiBusy = false) }
                throw e
            } finally {
                activeAiJob = null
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
        activeAiJob?.cancel()
        activeAiJob = viewModelScope.launch {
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
                _state.update { it.copy(isAiBusy = false) }
                throw e
            } finally {
                activeAiJob = null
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
                // Preserve provider sale price, cost, and commission even if modality is VARIANTS/PLANS
                val allOfferProviderIds = (
                    s.providerPriceTexts.keys +
                        s.providerCostTexts.keys +
                        s.providerCommissionTexts.keys
                    ).distinct().filter { it in s.selectedProviderIds }
                val preservedPrices = allOfferProviderIds.mapNotNull { pId ->
                    val salePrice = PriceFormatter.parsePositiveDouble(s.providerPriceTexts[pId].orEmpty()) ?: 0.0
                    val costText = s.providerCostTexts[pId].orEmpty().trim()
                    val commissionText = s.providerCommissionTexts[pId].orEmpty().trim()
                    if (salePrice <= 0.0 && costText.isBlank() && commissionText.isBlank()) {
                        return@mapNotNull null
                    }
                    ProviderPrice(
                        providerId = pId,
                        providerName = providerMap[pId]?.name ?: pId,
                        price = salePrice,
                        costText = costText,
                        commissionText = commissionText
                    )
                }

                val id = if (s.isEditingExisting) s.productId else {
                    s.productId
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
                        s.originalImages.firstOrNull { it.relativePath == path }?.copy(productId = id, sortOrder = i)
                            ?: ProductImage(UUID.randomUUID().toString(), id, path, sortOrder = i)
                    },
                    detectedColorHex = s.detectedColorHex,
                    detectedColorName = s.detectedColorName,
                    sortOrder = s.sortOrder,
                    createdAt = s.createdAt,
                    updatedAt = System.currentTimeMillis(),
                    revision = s.revision,
                    colorIds = s.colorIds,
                    legacyMetaJson = s.legacyMetaJson
                )
                repository.saveProduct(product)
                newlyAddedImagePaths.clear()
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
                        providerCostTexts = s.providerCostTexts,
                        providerCommissionTexts = s.providerCommissionTexts,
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
