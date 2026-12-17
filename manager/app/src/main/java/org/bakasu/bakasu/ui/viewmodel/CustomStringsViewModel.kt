package org.bakasu.bakasu.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.bakasu.bakasu.R
import org.bakasu.bakasu.data.customization.CustomStringCategory
import org.bakasu.bakasu.data.customization.CustomStringPreset
import org.bakasu.bakasu.data.customization.CustomStringsRepository
import org.bakasu.bakasu.data.customization.CustomizationRepository

@Immutable
data class CustomStringItemUi(
    val key: String,
    @param:StringRes val resId: Int,
    val category: CustomStringCategory,
    val originalText: String,
    val customText: String,
    val placeholders: List<String>,
) {
    val isModified: Boolean get() = customText.isNotEmpty()
    val displayText: String get() = customText.ifEmpty { originalText }
}

@Immutable
data class CustomStringsUiState(
    val query: String = "",
    val selectedCategory: CustomStringCategory = CustomStringCategory.ALL,
    val modifiedOnly: Boolean = false,
    val items: List<CustomStringItemUi> = emptyList(),
    val categoryCounts: Map<CustomStringCategory, Int> = emptyMap(),
    val modifiedCount: Int = 0,
    val totalCount: Int = 0,
)

sealed interface CustomStringsEvent {
    data class ToastMessage(@param:StringRes val resId: Int, val arg: Any? = null) : CustomStringsEvent
}

class CustomStringsViewModel(
    private val application: Application,
    private val customStringsRepository: CustomStringsRepository,
    private val customizationRepository: CustomizationRepository,
) : ViewModel() {
    private val queryFlow = MutableStateFlow("")
    private val categoryFlow = MutableStateFlow(CustomStringCategory.ALL)
    private val modifiedOnlyFlow = MutableStateFlow(false)

    private val eventChannel = Channel<CustomStringsEvent>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()

    val uiState: StateFlow<CustomStringsUiState> = combine(
        customStringsRepository.overrides,
        queryFlow,
        categoryFlow,
        modifiedOnlyFlow,
    ) { overrides, query, category, modifiedOnly ->
        val normalizedQuery = query.trim().lowercase()
        val counts = mutableMapOf<CustomStringCategory, Int>()
        val catalog = customStringsRepository.catalog

        val mapped = catalog.mapNotNull { entry ->
            val original = customStringsRepository.getDefaultText(entry.resId, application)
            val custom = overrides[entry.key].orEmpty()
            counts[entry.category] = (counts[entry.category] ?: 0) + 1

            if (modifiedOnly && custom.isEmpty()) return@mapNotNull null
            if (category != CustomStringCategory.ALL && entry.category != category) return@mapNotNull null

            if (normalizedQuery.isNotEmpty()) {
                val matchesKey = entry.key.lowercase().contains(normalizedQuery)
                val matchesOriginal = original.lowercase().contains(normalizedQuery)
                val matchesCustom = custom.lowercase().contains(normalizedQuery)
                if (!matchesKey && !matchesOriginal && !matchesCustom) {
                    return@mapNotNull null
                }
            }

            CustomStringItemUi(
                key = entry.key,
                resId = entry.resId,
                category = entry.category,
                originalText = original,
                customText = custom,
                placeholders = entry.placeholders,
            )
        }

        counts[CustomStringCategory.ALL] = catalog.size

        CustomStringsUiState(
            query = query,
            selectedCategory = category,
            modifiedOnly = modifiedOnly,
            items = mapped,
            categoryCounts = counts,
            modifiedCount = overrides.size,
            totalCount = catalog.size,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CustomStringsUiState(),
    )

    fun setQuery(query: String) {
        queryFlow.value = query
    }

    fun setCategory(category: CustomStringCategory) {
        categoryFlow.value = category
    }

    fun setModifiedOnly(modifiedOnly: Boolean) {
        modifiedOnlyFlow.value = modifiedOnly
    }

    fun saveString(key: String, newValue: String) {
        customStringsRepository.setOverride(key, newValue)
        syncCustomizationConflict(setOf(key))
    }

    fun resetString(key: String) {
        customStringsRepository.resetOverride(key)
    }

    fun resetAll() {
        customStringsRepository.resetAll()
    }

    fun applyPreset(preset: CustomStringPreset) {
        customStringsRepository.applyPreset(preset)
        syncCustomizationConflict(preset.overrides.keys)
    }

    fun exportJsonText(): String = customStringsRepository.exportJson()

    fun exportToUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = runCatching {
                val json = customStringsRepository.exportJson()
                application.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                } ?: error("Cannot open output stream")
            }
            if (result.isSuccess) {
                eventChannel.trySend(CustomStringsEvent.ToastMessage(R.string.custom_strings_export_copied))
            } else {
                eventChannel.trySend(CustomStringsEvent.ToastMessage(R.string.custom_strings_import_failed))
            }
        }
    }

    fun importFromUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = runCatching {
                val text = application.contentResolver.openInputStream(uri)?.use { input ->
                    input.readBytes().toString(Charsets.UTF_8)
                } ?: error("Cannot read file")
                customStringsRepository.importJson(text).getOrThrow()
            }
            result.onSuccess { count ->
                syncCustomizationConflict(customStringsRepository.overrides.value.keys)
                eventChannel.trySend(CustomStringsEvent.ToastMessage(R.string.custom_strings_import_success, count))
            }.onFailure {
                eventChannel.trySend(CustomStringsEvent.ToastMessage(R.string.custom_strings_import_failed))
            }
        }
    }

    fun importFromText(rawJson: String) {
        customStringsRepository.importJson(rawJson)
            .onSuccess { count ->
                syncCustomizationConflict(customStringsRepository.overrides.value.keys)
                eventChannel.trySend(CustomStringsEvent.ToastMessage(R.string.custom_strings_import_success, count))
            }
            .onFailure {
                eventChannel.trySend(CustomStringsEvent.ToastMessage(R.string.custom_strings_import_failed))
            }
    }

    private fun syncCustomizationConflict(changedKeys: Set<String>) {
        val cust = customizationRepository.state.value
        if ("home_working" in changedKeys && cust.workCardTitle.isNotBlank()) {
            customizationRepository.setWorkCardText(title = "", badge = cust.workCardBadge)
        }
        if (("custom_strings_badge_lkm" in changedKeys || "custom_strings_badge_builtin" in changedKeys) &&
            cust.workCardBadge.isNotBlank()
        ) {
            customizationRepository.setWorkCardText(
                title = customizationRepository.state.value.workCardTitle,
                badge = "",
            )
        }
        if ("app_name" in changedKeys && cust.homeTitleText.isNotBlank()) {
            customizationRepository.setHomeTitleText("")
        }
    }
}
