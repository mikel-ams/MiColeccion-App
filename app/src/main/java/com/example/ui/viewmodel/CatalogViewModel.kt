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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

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
    private val _recentlySuggestedIds = MutableStateFlow<Set<String>>(emptySet())
    private var ftsJob: Job? = null
    private var hasUserChangedSort = false
    private var hasUserChangedViewMode = false
    private var lastRecordedSuggestionKey: Pair<String, List<String>>? = null

    init {
        viewModelScope.launch {
            val initialPrefs = preferences.preferencesFlow.first()
            if (!hasUserChangedSort) {
                _filter.update { it.copy(sortOption = initialPrefs.defaultSortOption) }
            }
            if (!hasUserChangedViewMode) {
                _viewMode.value = initialPrefs.viewMode
            }
        }
        viewModelScope.launch {
            val today = LocalDate.now(DailySuggestionsEngine.HAVANA_ZONE)
            val recentIds = runCatching {
                repository.getRecentSuggestedProductIds(
                    sinceDateKey = today.minusDays(3).toString(),
                    beforeDateKey = today.toString()
                )
            }.onFailure { e ->
                if (e is CancellationException) throw e
            }.getOrDefault(emptySet())
            _recentlySuggestedIds.value = recentIds

            repository.productsFlow.collect { products ->
                if (products.isEmpty()) return@collect
                val currentToday = LocalDate.now(DailySuggestionsEngine.HAVANA_ZONE)
                val todayKey = currentToday.toString()
                val suggestions = DailySuggestionsEngine.suggestForDate(
                    products = products,
                    date = currentToday,
                    recentlyShownIds = _recentlySuggestedIds.value
                )
                val suggestedIds = suggestions.map { it.product.id }
                val signature = todayKey to suggestedIds
                if (suggestedIds.isNotEmpty() && lastRecordedSuggestionKey != signature) {
                    lastRecordedSuggestionKey = signature
                    runCatching {
                        repository.recordDailySuggestions(
                            dateKey = todayKey,
                            productIds = suggestedIds,
                            pruneBeforeDateKey = currentToday.minusDays(30).toString()
                        )
                    }.onFailure { e ->
                        if (e is CancellationException) throw e
                    }
                }
            }
        }
    }

    val uiState: StateFlow<CatalogUiState> = combine(
        repository.productsFlow,
        repository.groupsFlow,
        repository.providersFlow,
        preferences.preferencesFlow,
        combine(_filter, _ftsMatchedIds, _viewMode, _recentlySuggestedIds) { f, ids, mode, recent ->
            QueryUiMeta(f, ids, mode, recent)
        }
    ) { products, groups, providers, prefs, meta ->
        val (filter, ftsIds, viewMode, recentSuggestedIds) = meta
        val groupIds = filter.groupId?.let { root ->
            val ids = mutableSetOf(root)
            while (groups.filter { it.parentId?.let(ids::contains) == true }.any { it.id !in ids }) {
                ids.addAll(groups.filter { it.parentId?.let(ids::contains) == true }.map { it.id })
            }
            ids
        }
        val groupProducts = if (groupIds == null) products else products.filter { it.groupId?.let(groupIds::contains) == true }
        val effectiveFilter = filter.copy(groupId = null)
        val baseFiltered = CatalogSorter.filterAndSort(groupProducts, effectiveFilter)
        val finalFiltered = if (filter.query.isNotBlank() && !ftsIds.isNullOrEmpty()) {
            val existingIds = baseFiltered.mapTo(mutableSetOf()) { it.id }
            val extraCandidates = groupProducts.filter { it.id in ftsIds && it.id !in existingIds }
            val extraMatchingActiveFilters = CatalogSorter.filterAndSort(
                extraCandidates,
                effectiveFilter.copy(query = "")
            )
            CatalogSorter.sortProducts(baseFiltered + extraMatchingActiveFilters, filter.sortOption)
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
            dailySuggestions = DailySuggestionsEngine.suggestForDate(
                products = products,
                date = LocalDate.now(DailySuggestionsEngine.HAVANA_ZONE),
                recentlyShownIds = recentSuggestedIds
            ),
            groups = CatalogSorter.sortGroups(groups),
            providers = providers.sortedWith(compareBy({ it.sortOrder }, { it.name.lowercase() })),
            availableColors = products.flatMap { it.catalogColorNames }.distinct().sorted(),
            filter = filter,
            searchHistory = prefs.searchHistory,
            viewMode = viewMode
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = CatalogUiState(isLoading = true)
        )

    private data class QueryUiMeta(
        val filter: CatalogFilter,
        val ftsIds: Set<String>?,
        val viewMode: CatalogViewMode,
        val recentSuggestedIds: Set<String>
    )

    fun updateQuery(query: String) {
        _filter.update { it.copy(query = query) }
        ftsJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.length >= 2) {
            ftsJob = viewModelScope.launch {
                delay(150)
                val ids = repository.searchIdsFts(trimmed)
                _ftsMatchedIds.value = ids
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
        hasUserChangedSort = true
        _filter.update { it.copy(sortOption = sortOption) }
        viewModelScope.launch { preferences.setDefaultSort(sortOption) }
    }

    fun clearFilters() {
        _filter.update { CatalogFilter(query = it.query, sortOption = it.sortOption) }
    }

    fun toggleGridLayout() {
        hasUserChangedViewMode = true
        val nextMode = _viewMode.value.next()
        _viewMode.value = nextMode
        viewModelScope.launch { preferences.setViewMode(nextMode) }
    }

    fun setViewMode(mode: CatalogViewMode) {
        hasUserChangedViewMode = true
        _viewMode.value = mode
        viewModelScope.launch { preferences.setViewMode(mode) }
    }

    fun moveProductUp(productId: String) {
        moveProduct(productId, moveUp = true)
    }

    fun moveProductDown(productId: String) {
        moveProduct(productId, moveUp = false)
    }

    private fun moveProduct(productId: String, moveUp: Boolean) {
        val ordered = CatalogSorter.sortProducts(uiState.value.allProducts, SortOption.MANUAL).toMutableList()
        val idx = ordered.indexOfFirst { it.id == productId }
        val newIdx = if (moveUp) idx - 1 else idx + 1
        if (idx < 0 || newIdx !in ordered.indices) return
        val item = ordered.removeAt(idx)
        ordered.add(newIdx, item)
        viewModelScope.launch { repository.reorderProducts(ordered.map { it.id }) }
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
