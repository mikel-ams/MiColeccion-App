package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.FolderWorkspaceService
import com.example.data.local.MediaStorageManager
import com.example.data.repository.CatalogRepository
import com.example.data.zip.MuseZipGenerator
import com.example.data.zip.ZipCatalogService
import com.example.domain.model.CatalogLimits
import com.example.domain.model.MuseExportRecord
import com.example.domain.model.Product
import com.example.domain.model.ZipImportMode
import com.example.domain.model.ZipImportReport
import com.example.domain.model.ZipInspectionSummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

sealed interface ZipModalState {
    data object Hidden : ZipModalState
    data object Inspecting : ZipModalState
    data class Ready(val uri: Uri, val summary: ZipInspectionSummary) : ZipModalState
    data class Working(
        val progress: Float,
        val statusMessage: String,
        val isExport: Boolean = false,
        val isFolder: Boolean = false
    ) : ZipModalState
    data class Completed(val report: ZipImportReport, val isFolder: Boolean = false) : ZipModalState
    data class ExportCompleted(val count: Int, val isFolder: Boolean = false) : ZipModalState
    data class Error(val message: String) : ZipModalState
}

enum class MuseHistoryFilter(val label: String) {
    ALL("Todos"),
    PENDING("Pendientes"),
    DELIVERED("Entregados"),
    ARCHIVED("Archivados")
}

data class MuseUiState(
    val selectedProductIds: Set<String> = emptySet(),
    val selectedOptionIds: Set<String> = emptySet(),
    val searchQuery: String = "",
    val historyFilter: MuseHistoryFilter = MuseHistoryFilter.ALL,
    val packageLabel: String = "muse_coleccion",
    val previewMarkdown: String = "",
    val isPreviewVisible: Boolean = false,
    val isGenerating: Boolean = false,
    val lastGeneratedFile: File? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

sealed interface ShareUiEffect {
    data class ShareZipFile(val file: File, val fileName: String) : ShareUiEffect
    data class ShowToast(val message: String) : ShareUiEffect
}

class ZipAndMuseViewModel(
    private val repository: CatalogRepository,
    private val zipService: ZipCatalogService,
    private val folderService: FolderWorkspaceService,
    private val museGenerator: MuseZipGenerator,
    private val mediaStorage: MediaStorageManager
) : ViewModel() {

    private val _zipState = MutableStateFlow<ZipModalState>(ZipModalState.Hidden)
    val zipState: StateFlow<ZipModalState> = _zipState.asStateFlow()

    private val _museState = MutableStateFlow(MuseUiState())
    val museState: StateFlow<MuseUiState> = _museState.asStateFlow()

    private val _effects = MutableSharedFlow<ShareUiEffect>()
    val effects: SharedFlow<ShareUiEffect> = _effects.asSharedFlow()

    val museHistory: StateFlow<List<MuseExportRecord>> = repository.museHistoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun inspectZipUri(uri: Uri, sourceName: String) {
        viewModelScope.launch {
            _zipState.value = ZipModalState.Inspecting
            try {
                val summary = zipService.inspectZip(uri, sourceName)
                _zipState.value = ZipModalState.Ready(uri, summary)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _zipState.value = ZipModalState.Error(e.message ?: "No se pudo inspeccionar el archivo ZIP.")
            }
        }
    }

    fun confirmImport(uri: Uri, mode: ZipImportMode) {
        viewModelScope.launch {
            _zipState.value = ZipModalState.Working(0.05f, "Iniciando importación…")
            try {
                val report = zipService.importZip(uri, mode) { progress, msg ->
                    _zipState.value = ZipModalState.Working(progress, msg)
                }
                _zipState.value = ZipModalState.Completed(report)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _zipState.value = ZipModalState.Error(e.message ?: "Error al importar el archivo ZIP.")
            }
        }
    }

    fun exportBackupZip(outputUri: Uri) {
        viewModelScope.launch {
            _zipState.value = ZipModalState.Working(0.1f, "Preparando respaldo…", isExport = true)
            try {
                val count = zipService.exportBackupZip(outputUri) { progress, msg ->
                    _zipState.value = ZipModalState.Working(progress, msg, isExport = true)
                }
                _zipState.value = ZipModalState.ExportCompleted(count)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _zipState.value = ZipModalState.Error(e.message ?: "Error al exportar el respaldo.")
            }
        }
    }

    fun syncFromWorkspaceFolder(treeUri: Uri, mode: ZipImportMode) {
        viewModelScope.launch {
            _zipState.value = ZipModalState.Working(0.05f, "Conectando con la carpeta…", isFolder = true)
            try {
                val report = folderService.syncFromFolder(treeUri, mode) { progress, msg ->
                    _zipState.value = ZipModalState.Working(progress, msg, isFolder = true)
                }
                _zipState.value = ZipModalState.Completed(report, isFolder = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _zipState.value = ZipModalState.Error(e.message ?: "Error al sincronizar la carpeta del teléfono.")
            }
        }
    }

    fun exportToWorkspaceFolder(treeUri: Uri) {
        viewModelScope.launch {
            _zipState.value = ZipModalState.Working(0.08f, "Guardando en carpeta…", isExport = true, isFolder = true)
            try {
                val count = folderService.exportToFolder(treeUri) { progress, msg ->
                    _zipState.value = ZipModalState.Working(progress, msg, isExport = true, isFolder = true)
                }
                _zipState.value = ZipModalState.ExportCompleted(count, isFolder = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _zipState.value = ZipModalState.Error(e.message ?: "Error al guardar en la carpeta del teléfono.")
            }
        }
    }

    fun dismissZipModal() {
        _zipState.value = ZipModalState.Hidden
    }

    fun updateMuseSearchQuery(query: String) {
        _museState.update { it.copy(searchQuery = query) }
    }

    fun updateMuseHistoryFilter(filter: MuseHistoryFilter) {
        _museState.update { it.copy(historyFilter = filter) }
    }

    fun toggleMuseProduct(product: Product, allProducts: List<Product>) {
        _museState.update { state ->
            val pIds = state.selectedProductIds.toMutableSet()
            val oIds = state.selectedOptionIds.toMutableSet()
            if (product.id in pIds) {
                pIds.remove(product.id)
                product.options.forEach { oIds.remove(it.id) }
            } else {
                if (pIds.size >= CatalogLimits.MAX_MUSE_PRODUCTS) {
                    return@update state.copy(
                        errorMessage = "Límite máximo de Zips: ${CatalogLimits.MAX_MUSE_PRODUCTS} productos por paquete."
                    )
                }
                pIds.add(product.id)
                product.options.forEach { oIds.add(it.id) }
            }
            val selected = allProducts.filter { it.id in pIds }
            state.copy(
                selectedProductIds = pIds,
                selectedOptionIds = oIds,
                previewMarkdown = museGenerator.buildUnifiedPreview(selected, oIds),
                errorMessage = null
            )
        }
    }

    fun toggleMuseOption(product: Product, optionId: String, allProducts: List<Product>) {
        _museState.update { state ->
            val pIds = state.selectedProductIds.toMutableSet()
            val oIds = state.selectedOptionIds.toMutableSet()
            if (optionId in oIds) {
                oIds.remove(optionId)
                if (product.options.none { it.id in oIds }) pIds.remove(product.id)
            } else {
                if (product.id !in pIds && pIds.size >= CatalogLimits.MAX_MUSE_PRODUCTS) {
                    return@update state.copy(
                        errorMessage = "Límite máximo de Zips: ${CatalogLimits.MAX_MUSE_PRODUCTS} productos por paquete."
                    )
                }
                oIds.add(optionId)
                pIds.add(product.id)
            }
            val selected = allProducts.filter { it.id in pIds }
            state.copy(
                selectedProductIds = pIds,
                selectedOptionIds = oIds,
                previewMarkdown = museGenerator.buildUnifiedPreview(selected, oIds),
                errorMessage = null
            )
        }
    }

    fun selectAllForMuse(allProducts: List<Product>) {
        val capped = allProducts.take(CatalogLimits.MAX_MUSE_PRODUCTS)
        val pIds = capped.map { it.id }.toSet()
        val oIds = capped.flatMap { it.options }.map { it.id }.toSet()
        val wasCapped = allProducts.size > CatalogLimits.MAX_MUSE_PRODUCTS
        _museState.update {
            it.copy(
                selectedProductIds = pIds,
                selectedOptionIds = oIds,
                previewMarkdown = museGenerator.buildUnifiedPreview(capped, oIds),
                statusMessage = if (wasCapped) {
                    "Seleccionados los primeros ${CatalogLimits.MAX_MUSE_PRODUCTS} productos (límite de Zips)."
                } else null,
                errorMessage = null
            )
        }
    }

    fun clearMuseSelection() {
        _museState.update {
            it.copy(selectedProductIds = emptySet(), selectedOptionIds = emptySet(), previewMarkdown = "", errorMessage = null)
        }
    }

    fun updateMuseLabel(label: String) {
        _museState.update { it.copy(packageLabel = label) }
    }

    fun setMusePreviewVisible(visible: Boolean, allProducts: List<Product>) {
        _museState.update { state ->
            val selected = allProducts.filter { it.id in state.selectedProductIds }
            state.copy(
                isPreviewVisible = visible,
                previewMarkdown = museGenerator.buildUnifiedPreview(selected, state.selectedOptionIds)
            )
        }
    }

    fun generateMuseZip(allProducts: List<Product>, shareImmediately: Boolean, saveToDownloads: Boolean) {
        val state = _museState.value
        val selected = allProducts.filter { it.id in state.selectedProductIds }
            .take(CatalogLimits.MAX_MUSE_PRODUCTS)
        if (selected.isEmpty()) {
            _museState.update { it.copy(errorMessage = "Selecciona al menos un producto para empaquetar.") }
            return
        }
        viewModelScope.launch {
            _museState.update { it.copy(isGenerating = true, errorMessage = null, statusMessage = null) }
            try {
                val pkg = museGenerator.generateZip(selected, state.selectedOptionIds, state.packageLabel)
                // Generating a ZIP never marks it as delivered — user confirms delivery manually.
                repository.recordMuseExport(
                    MuseExportRecord(
                        id = UUID.randomUUID().toString(),
                        fileName = pkg.fileName,
                        createdAt = System.currentTimeMillis(),
                        itemCount = pkg.itemCount,
                        selectedProductIds = selected.map { it.id },
                        selectedOptionIds = state.selectedOptionIds.toList(),
                        summaryText = selected.take(4).joinToString(", ") { it.name },
                        deliveredAt = null,
                        isArchived = false
                    )
                )
                if (saveToDownloads) {
                    val saved = mediaStorage.saveZipToDownloads(pkg.zipFile, pkg.fileName)
                    _effects.emit(
                        ShareUiEffect.ShowToast(
                            if (saved) "Guardado en Descargas/MiColeccion/${pkg.fileName}"
                            else "No se pudo guardar en Descargas."
                        )
                    )
                }
                _museState.update {
                    it.copy(
                        isGenerating = false,
                        lastGeneratedFile = pkg.zipFile,
                        statusMessage = "ZIP creado (pendiente de entrega): ${pkg.fileName} (${pkg.itemCount} ítems, ${pkg.imageCount} fotos)."
                    )
                }
                if (shareImmediately) {
                    _effects.emit(ShareUiEffect.ShareZipFile(pkg.zipFile, pkg.fileName))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _museState.update { it.copy(isGenerating = false, errorMessage = e.message ?: "Error al generar el paquete en Zips.") }
            }
        }
    }

    fun markMuseDelivered(id: String, delivered: Boolean) {
        viewModelScope.launch {
            repository.markMuseDelivered(id, delivered)
        }
    }

    fun setMuseArchived(id: String, archived: Boolean) {
        viewModelScope.launch {
            repository.setMuseArchived(id, archived)
        }
    }

    fun duplicateFromHistory(record: MuseExportRecord, allProducts: List<Product>) {
        val validPIds = record.selectedProductIds
            .filter { id -> allProducts.any { it.id == id } }
            .take(CatalogLimits.MAX_MUSE_PRODUCTS)
            .toSet()
        val validOIds = record.selectedOptionIds.toSet()
        val selected = allProducts.filter { it.id in validPIds }
        _museState.update {
            it.copy(
                selectedProductIds = validPIds,
                selectedOptionIds = validOIds,
                previewMarkdown = museGenerator.buildUnifiedPreview(selected, validOIds),
                statusMessage = "Selección restaurada desde historial (${selected.size} productos)."
            )
        }
    }

    fun reshareFromHistory(record: MuseExportRecord, allProducts: List<Product>) {
        val cached = File(mediaStorage.museCacheDir, record.fileName)
        if (cached.exists()) {
            viewModelScope.launch { _effects.emit(ShareUiEffect.ShareZipFile(cached, record.fileName)) }
        } else {
            duplicateFromHistory(record, allProducts)
            generateMuseZip(allProducts, shareImmediately = true, saveToDownloads = false)
        }
    }

    fun deleteMuseHistory(id: String) {
        viewModelScope.launch { repository.deleteMuseHistory(id) }
    }
}
