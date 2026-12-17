package org.bakasu.bakasu.domain.usecase

import android.content.res.Resources
import kotlinx.coroutines.flow.StateFlow
import org.bakasu.bakasu.data.strings.CustomStringsRepository
import org.bakasu.bakasu.data.strings.StringResourceCatalog
import org.bakasu.bakasu.domain.model.CustomStringPresetId
import org.bakasu.bakasu.domain.model.CustomStringsState
import org.bakasu.bakasu.domain.model.StringCatalogEntry
import org.bakasu.bakasu.domain.model.StringCategory
import org.bakasu.bakasu.domain.model.StringImportMode

class ObserveCustomStringsStateUseCase(
    private val repository: CustomStringsRepository,
) {
    operator fun invoke(): StateFlow<CustomStringsState> = repository.state
}

class LoadStringCatalogUseCase(
    private val catalog: StringResourceCatalog,
) {
    suspend operator fun invoke(resources: Resources): List<StringCatalogEntry> = catalog.loadEntries(resources)

    fun essentialOrderIndex(key: String): Int = catalog.essentialOrderIndex(key)
}

class SetCustomStringUseCase(
    private val repository: CustomStringsRepository,
) {
    suspend operator fun invoke(key: String, value: String?) = repository.setStringOverride(key, value)
}

class SetCustomPluralUseCase(
    private val repository: CustomStringsRepository,
) {
    suspend operator fun invoke(key: String, forms: Map<String, String>) = repository.setPluralOverride(key, forms)
}

class ApplyCustomStringPresetUseCase(
    private val repository: CustomStringsRepository,
) {
    suspend operator fun invoke(presetId: CustomStringPresetId) = repository.applyPreset(presetId)
}

class ResetCustomStringsCategoryUseCase(
    private val repository: CustomStringsRepository,
) {
    suspend operator fun invoke(category: StringCategory) = repository.resetCategory(category)
}

class ResetAllCustomStringsUseCase(
    private val repository: CustomStringsRepository,
) {
    suspend operator fun invoke() = repository.resetAll()
}

class ExportCustomStringsJsonUseCase(
    private val repository: CustomStringsRepository,
) {
    operator fun invoke(): String = repository.exportJson()
}

class ImportCustomStringsJsonUseCase(
    private val repository: CustomStringsRepository,
) {
    suspend operator fun invoke(rawJson: String, mode: StringImportMode): Result<Int> = repository.importJson(rawJson, mode)
}
