package org.bakasu.bakasu.domain.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

@Serializable
data class CustomStringsPayload(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val strings: Map<String, String> = emptyMap(),
    val plurals: Map<String, Map<String, String>> = emptyMap(),
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

@Immutable
data class CustomStringsState(
    val strings: Map<String, String> = emptyMap(),
    val plurals: Map<String, Map<String, String>> = emptyMap(),
) {
    val isEmpty: Boolean
        get() = strings.isEmpty() && plurals.isEmpty()

    val totalOverrideCount: Int
        get() = strings.size + plurals.size

    fun hasOverride(key: String, isPlural: Boolean): Boolean = if (isPlural) {
        plurals.containsKey(key)
    } else {
        strings.containsKey(key)
    }

    fun toPayload(): CustomStringsPayload = CustomStringsPayload(
        schemaVersion = CustomStringsPayload.CURRENT_SCHEMA_VERSION,
        strings = strings.toSortedMap(),
        plurals = plurals.toSortedMap().mapValues { (_, forms) -> forms.toSortedMap() },
    )
}

enum class StringCategory {
    ESSENTIALS,
    HOME,
    NAVIGATION,
    SUPERUSER,
    MODULES,
    SUSFS,
    NOMOUNT_AND_ZYGISK,
    SETTINGS_AND_THEME,
    OTHER,
}

@Immutable
data class StringCatalogEntry(
    val key: String,
    val resId: Int,
    val isPlural: Boolean = false,
    val category: StringCategory,
    val isEssential: Boolean = false,
    val formatSpecifiers: List<String> = emptyList(),
    val defaultPreview: String = "",
)

enum class StringImportMode {
    MERGE,
    REPLACE,
}

enum class CustomStringPresetId {
    STEALTH_SYSTEM,
    MINIMAL_COMPACT,
    RESET_DEFAULT,
}

@Immutable
data class CustomStringPreset(
    val id: CustomStringPresetId,
    val strings: Map<String, String> = emptyMap(),
    val plurals: Map<String, Map<String, String>> = emptyMap(),
    val isReset: Boolean = false,
)

@Immutable
data class FormatCompatibilityReport(
    val isCompatible: Boolean,
    val missingPlaceholders: List<String> = emptyList(),
    val extraPlaceholders: List<String> = emptyList(),
    val hasInvalidSyntax: Boolean = false,
    val hasTypeMismatch: Boolean = false,
    val previewText: String = "",
)
