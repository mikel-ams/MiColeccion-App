package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.PreferencesRepository
import com.example.data.repository.CatalogRepository
import com.example.domain.logic.CatalogSorter
import com.example.domain.logic.DailySuggestionsEngine
import com.example.domain.model.AvailabilityStatus
import com.example.domain.model.CatalogFilter
import com.example.domain.model.CatalogGroup
import com.example.domain.model.CatalogProvider
import com.example.domain.model.CatalogViewMode
import com.example.domain.model.CommercialModality
import com.example.domain.model.DailySuggestion
import com.example.domain.model.Product
import com.example.domain.model.ProductCondition
import com.example.domain.model.SortOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CatalogUiState(
    val isLoading: Boolean = true,
    val allProducts: List<Product> = emptyList(),
    val filteredProducts: List<Product> = emptyList(),
    val newProducts: List<Product> = emptyList(),
    val usedProducts: List<Product> = emptyList(),
    val dailySuggestions: List<DailySuggestion> = emptyList(),
    val groups: List<CatalogGroup> = emptyList(),
    val providers: List<CatalogProvider> = emptyList(),
    val availableColors: List<String> = emptyList(),
    val filter: CatalogFilter = CatalogFilter(),
    val searchHistory: List<String> = emptyList(),
    val viewMode: CatalogViewMode = CatalogViewMode.GRID
) {
    val isGridLayout: Boolean get() = viewMode == CatalogViewMode.GRID
    val isEmptyCatalog: Boolean get() = !isLoading && allProducts.isEmpty()
    val activeFilterCount: Int
        get() = listOfNotNull(
            filter.groupId,
            filter.providerId,
            filter.availability,
            filter.modality,
            filter.colorName
        ).size
}

class CatalogViewModel(
    private val repository: CatalogRepository,
    private val preferences: PreferencesRepository
) : ViewModel() {

    private val _filter = MutableStateFlow(CatalogFilter())
    private val _ftsMatchedIds = MutableStateFlow<Set<String>?>(null)
    private val _viewMode = MutableStateFlow(CatalogViewMode.GRID)

    val uiState: StateFlow<CatalogUiState> = combine(
        repository.productsFlow,
        repository.groupsFlow,
        repository.providersFlow,
        preferences.preferencesFlow,
        combine(_filter, _ftsMatchedIds, _viewMode) { f, ids, mode -> Triple(f, ids, mode) }
    ) { products, groups, providers, prefs, triple ->
        val (filter, ftsIds, viewMode) = triple
        val effectiveFilter = filter.copy(sortOption = filter.sortOption)
        val baseFiltered = CatalogSorter.filterAndSort(products, effectiveFilter)
        val finalFiltered = if (filter.query.isNotBlank() && ftsIds != null && ftsIds.isNotEmpty()) {
            val existingIds = baseFiltered.mapTo(mutableSetOf()) { it.id }
            val extra = products.filter { it.id in ftsIds && it.id !in existingIds }
            CatalogSorter.sortProducts(baseFiltered + extra, filter.sortOption)
        } else {
            baseFiltered
        }

        CatalogUiState(
            isLoading = false,
            allProducts = products,
            filteredProducts = finalFiltered,
            newProducts = products.filter { it.condition == ProductCondition.NEW }
                .sortedByDescending { it.updatedAt },
            usedProducts = products.filter { it.condition == ProductCondition.USED }
                .sortedByDescending { it.updatedAt },
            dailySuggestions = DailySuggestionsEngine.suggestForDate(products),
            groups = CatalogSorter.sortGroups(groups),
            providers = providers.sortedWith(compareBy({ it.sortOrder }, { it.name.lowercase() })),
            availableColors = products.mapNotNull { it.detectedColorName }.distinct().sorted(),
            filter = filter,
            searchHistory = prefs.searchHistory,
            viewMode = viewMode
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CatalogUiState(isLoading = true)
    )

    fun updateQuery(query: String) {
        _filter.update { it.copy(query = query) }
        if (query.trim().length >= 2) {
            viewModelScope.launch {
                _ftsMatchedIds.value = repository.searchIdsFts(query)
            }
        } else {
            _ftsMatchedIds.value = null
        }
    }

    fun commitSearchToHistory(query: String) {
        viewModelScope.launch { preferences.addSearchQuery(query) }
    }

    fun clearSearchHistory() {
        viewModelScope.launch { preferences.clearSearchHistory() }
    }

    fun selectGroup(groupId: String?) {
        _filter.update { it.copy(groupId = if (it.groupId == groupId) null else groupId) }
    }

    fun selectProvider(providerId: String?) {
        _filter.update { it.copy(providerId = if (it.providerId == providerId) null else providerId) }
    }

    fun selectAvailability(status: AvailabilityStatus?) {
        _filter.update { it.copy(availability = if (it.availability == status) null else status) }
    }

    fun selectModality(modality: CommercialModality?) {
        _filter.update { it.copy(modality = if (it.modality == modality) null else modality) }
    }

    fun selectColor(colorName: String?) {
        _filter.update { it.copy(colorName = if (it.colorName == colorName) null else colorName) }
    }

    fun selectSort(sortOption: SortOption) {
        _filter.update { it.copy(sortOption = sortOption) }
        viewModelScope.launch { preferences.setDefaultSort(sortOption) }
    }

    fun clearFilters() {
        _filter.update { CatalogFilter(query = it.query, sortOption = it.sortOption) }
    }

    fun toggleGridLayout() {
        _viewMode.update { it.next() }
    }

    fun setViewMode(mode: CatalogViewMode) {
        _viewMode.value = mode
    }

    fun deleteProduct(productId: String) {
        viewModelScope.launch { repository.deleteProduct(productId) }
    }

    fun saveGroup(name: String, existingId: String? = null, parentId: String? = null) {
        if (name.isBlank()) return
        viewModelScope.launch { repository.addOrUpdateGroup(name, existingId, parentId) }
    }

    fun moveGroupUp(groupId: String) {
        moveGroupWithinLevel(groupId, moveUp = true)
    }

    fun moveGroupDown(groupId: String) {
        moveGroupWithinLevel(groupId, moveUp = false)
    }

    private fun moveGroupWithinLevel(groupId: String, moveUp: Boolean) {
        val all = uiState.value.groups
        val target = all.firstOrNull { it.id == groupId } ?: return
        val siblings = all.filter { it.parentId == target.parentId }
            .sortedWith(compareBy<CatalogGroup> { it.sortOrder }.thenBy { it.name.lowercase() })
            .toMutableList()
        val idx = siblings.indexOfFirst { it.id == groupId }
        val newIdx = if (moveUp) idx - 1 else idx + 1
        if (idx < 0 || newIdx !in siblings.indices) return
        val item = siblings.removeAt(idx)
        siblings.add(newIdx, item)
        val reindexedSiblings = siblings.mapIndexed { i, g -> g.copy(sortOrder = i) }
        viewModelScope.launch { repository.reorderGroups(reindexedSiblings) }
    }

    fun deleteGroup(id: String) {
        viewModelScope.launch {
            repository.deleteGroup(id)
            if (_filter.value.groupId == id) _filter.update { it.copy(groupId = null) }
        }
    }

    fun saveProvider(name: String, note: String = "", existingId: String? = null) {
        if (name.isBlank()) return
        viewModelScope.launch { repository.addOrUpdateProvider(name, note, existingId) }
    }

    fun deleteProvider(id: String) {
        viewModelScope.launch {
            repository.deleteProvider(id)
            if (_filter.value.providerId == id) _filter.update { it.copy(providerId = null) }
        }
    }
}
