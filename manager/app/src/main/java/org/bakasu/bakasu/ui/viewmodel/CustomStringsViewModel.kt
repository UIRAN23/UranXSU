package org.bakasu.bakasu.ui.viewmodel

import android.content.res.Resources
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.bakasu.bakasu.domain.model.CustomStringPresetId
import org.bakasu.bakasu.domain.model.CustomStringsState
import org.bakasu.bakasu.domain.model.StringCatalogEntry
import org.bakasu.bakasu.domain.model.StringCategory
import org.bakasu.bakasu.domain.model.StringImportMode
import org.bakasu.bakasu.domain.usecase.ApplyCustomStringPresetUseCase
import org.bakasu.bakasu.domain.usecase.ExportCustomStringsJsonUseCase
import org.bakasu.bakasu.domain.usecase.ImportCustomStringsJsonUseCase
import org.bakasu.bakasu.domain.usecase.LoadStringCatalogUseCase
import org.bakasu.bakasu.domain.usecase.ObserveCustomStringsStateUseCase
import org.bakasu.bakasu.domain.usecase.ResetAllCustomStringsUseCase
import org.bakasu.bakasu.domain.usecase.ResetCustomStringsCategoryUseCase
import org.bakasu.bakasu.domain.usecase.SetCustomPluralUseCase
import org.bakasu.bakasu.domain.usecase.SetCustomStringUseCase

@Immutable
data class CustomStringsUiState(
    val isLoading: Boolean = true,
    val entries: List<StringCatalogEntry> = emptyList(),
    val filteredEntries: List<StringCatalogEntry> = emptyList(),
    val overrides: CustomStringsState = CustomStringsState(),
    val searchQuery: String = "",
    val selectedCategory: StringCategory? = StringCategory.ESSENTIALS,
    val modifiedOnly: Boolean = false,
    val categoryModifiedCounts: Map<StringCategory, Int> = emptyMap(),
    val totalModifiedCount: Int = 0,
)

sealed interface CustomStringsUiAction {
    data class LoadCatalog(val resources: Resources) : CustomStringsUiAction
    data class Search(val query: String) : CustomStringsUiAction
    data class SelectCategory(val category: StringCategory?) : CustomStringsUiAction
    data class SetModifiedOnly(val enabled: Boolean) : CustomStringsUiAction
    data class SaveString(val key: String, val value: String?) : CustomStringsUiAction
    data class SavePlural(val key: String, val forms: Map<String, String>) : CustomStringsUiAction
    data class ApplyPreset(val presetId: CustomStringPresetId) : CustomStringsUiAction
    data class ResetCategory(val category: StringCategory) : CustomStringsUiAction
    data object ResetAll : CustomStringsUiAction
    data class ImportJson(val rawJson: String, val mode: StringImportMode) : CustomStringsUiAction
}

sealed interface CustomStringsUiEvent {
    data class PresetApplied(val presetId: CustomStringPresetId) : CustomStringsUiEvent
    data class ImportCompleted(val success: Boolean, val importedCount: Int = 0) : CustomStringsUiEvent
    data class ResetCompleted(val category: StringCategory?) : CustomStringsUiEvent
}

class CustomStringsViewModel(
    observeCustomStringsState: ObserveCustomStringsStateUseCase,
    private val loadStringCatalog: LoadStringCatalogUseCase,
    private val setCustomString: SetCustomStringUseCase,
    private val setCustomPlural: SetCustomPluralUseCase,
    private val applyCustomStringPreset: ApplyCustomStringPresetUseCase,
    private val resetCustomStringsCategory: ResetCustomStringsCategoryUseCase,
    private val resetAllCustomStrings: ResetAllCustomStringsUseCase,
    private val exportCustomStringsJson: ExportCustomStringsJsonUseCase,
    private val importCustomStringsJson: ImportCustomStringsJsonUseCase,
) : ViewModel() {
    private data class FilterState(
        val searchQuery: String = "",
        val selectedCategory: StringCategory? = StringCategory.ESSENTIALS,
        val modifiedOnly: Boolean = false,
        val autoExpandedForSearch: Boolean = false,
    )

    private val catalogEntries = MutableStateFlow<List<StringCatalogEntry>>(emptyList())
    private val isLoading = MutableStateFlow(true)
    private val filterState = MutableStateFlow(FilterState())
    private val mutableEvents = MutableSharedFlow<CustomStringsUiEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<CustomStringsUiEvent> = mutableEvents.asSharedFlow()

    val uiState: StateFlow<CustomStringsUiState> = combine(
        observeCustomStringsState(),
        catalogEntries,
        isLoading,
        filterState,
    ) { overrides, entries, loading, filter ->
        val categoryCounts = computeCategoryModifiedCounts(entries, overrides)
        val filtered = filterEntries(entries, overrides, filter)
        CustomStringsUiState(
            isLoading = loading,
            entries = entries,
            filteredEntries = filtered,
            overrides = overrides,
            searchQuery = filter.searchQuery,
            selectedCategory = filter.selectedCategory,
            modifiedOnly = filter.modifiedOnly,
            categoryModifiedCounts = categoryCounts,
            totalModifiedCount = overrides.totalOverrideCount,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = CustomStringsUiState(),
    )

    fun exportJson(): String = exportCustomStringsJson()

    fun dispatch(action: CustomStringsUiAction) {
        when (action) {
            is CustomStringsUiAction.LoadCatalog -> {
                viewModelScope.launch {
                    val loaded = loadStringCatalog(action.resources)
                    catalogEntries.value = loaded
                    isLoading.value = false
                }
            }

            is CustomStringsUiAction.Search -> {
                filterState.update { prev ->
                    val nextQuery = action.query
                    when {
                        prev.searchQuery.isBlank() &&
                            nextQuery.isNotBlank() &&
                            prev.selectedCategory == StringCategory.ESSENTIALS -> {
                            prev.copy(
                                searchQuery = nextQuery,
                                selectedCategory = null,
                                autoExpandedForSearch = true,
                            )
                        }

                        nextQuery.isBlank() &&
                            prev.autoExpandedForSearch &&
                            prev.selectedCategory == null -> {
                            prev.copy(
                                searchQuery = "",
                                selectedCategory = StringCategory.ESSENTIALS,
                                autoExpandedForSearch = false,
                            )
                        }

                        else -> prev.copy(searchQuery = nextQuery)
                    }
                }
            }

            is CustomStringsUiAction.SelectCategory -> {
                filterState.update { prev ->
                    prev.copy(
                        selectedCategory = action.category,
                        autoExpandedForSearch = false,
                    )
                }
            }

            is CustomStringsUiAction.SetModifiedOnly -> {
                filterState.update { prev ->
                    prev.copy(modifiedOnly = action.enabled)
                }
            }

            is CustomStringsUiAction.SaveString -> {
                viewModelScope.launch {
                    setCustomString(action.key, action.value)
                }
            }

            is CustomStringsUiAction.SavePlural -> {
                viewModelScope.launch {
                    setCustomPlural(action.key, action.forms)
                }
            }

            is CustomStringsUiAction.ApplyPreset -> {
                viewModelScope.launch {
                    applyCustomStringPreset(action.presetId)
                    mutableEvents.emit(CustomStringsUiEvent.PresetApplied(action.presetId))
                }
            }

            is CustomStringsUiAction.ResetCategory -> {
                viewModelScope.launch {
                    resetCustomStringsCategory(action.category)
                    mutableEvents.emit(CustomStringsUiEvent.ResetCompleted(action.category))
                }
            }

            CustomStringsUiAction.ResetAll -> {
                viewModelScope.launch {
                    resetAllCustomStrings()
                    mutableEvents.emit(CustomStringsUiEvent.ResetCompleted(null))
                }
            }

            is CustomStringsUiAction.ImportJson -> {
                viewModelScope.launch {
                    val result = importCustomStringsJson(action.rawJson, action.mode)
                    mutableEvents.emit(
                        CustomStringsUiEvent.ImportCompleted(
                            success = result.isSuccess,
                            importedCount = result.getOrDefault(0),
                        ),
                    )
                }
            }
        }
    }

    private fun computeCategoryModifiedCounts(
        entries: List<StringCatalogEntry>,
        overrides: CustomStringsState,
    ): Map<StringCategory, Int> {
        if (overrides.isEmpty || entries.isEmpty()) return emptyMap()
        val counts = HashMap<StringCategory, Int>(StringCategory.entries.size)
        for (entry in entries) {
            if (!overrides.hasOverride(entry.key, entry.isPlural)) continue
            if (entry.isEssential) {
                counts[StringCategory.ESSENTIALS] = (counts[StringCategory.ESSENTIALS] ?: 0) + 1
            }
            if (entry.category != StringCategory.ESSENTIALS) {
                counts[entry.category] = (counts[entry.category] ?: 0) + 1
            }
        }
        return counts
    }

    private fun filterEntries(
        entries: List<StringCatalogEntry>,
        overrides: CustomStringsState,
        filter: FilterState,
    ): List<StringCatalogEntry> {
        if (entries.isEmpty()) return emptyList()
        val query = filter.searchQuery.trim()
        val category = filter.selectedCategory

        val filtered = entries.filter { entry ->
            val matchesCategory = when (category) {
                null -> true
                StringCategory.ESSENTIALS -> entry.isEssential
                else -> entry.category == category
            }
            if (!matchesCategory) return@filter false

            if (filter.modifiedOnly && !overrides.hasOverride(entry.key, entry.isPlural)) {
                return@filter false
            }

            if (query.isEmpty()) return@filter true

            entry.key.contains(query, ignoreCase = true) ||
                entry.defaultPreview.contains(query, ignoreCase = true) ||
                matchesOverrideValue(entry, overrides, query)
        }

        return if (category == StringCategory.ESSENTIALS) {
            filtered.sortedBy { loadStringCatalog.essentialOrderIndex(it.key) }
        } else {
            filtered
        }
    }

    private fun matchesOverrideValue(
        entry: StringCatalogEntry,
        overrides: CustomStringsState,
        query: String,
    ): Boolean = if (entry.isPlural) {
        overrides.plurals[entry.key]?.values?.any { it.contains(query, ignoreCase = true) } == true
    } else {
        overrides.strings[entry.key]?.contains(query, ignoreCase = true) == true
    }
}
