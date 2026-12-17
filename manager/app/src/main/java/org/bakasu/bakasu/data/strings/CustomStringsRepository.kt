package org.bakasu.bakasu.data.strings

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import org.bakasu.bakasu.data.AppSettingsRepository
import org.bakasu.bakasu.domain.model.CustomStringPreset
import org.bakasu.bakasu.domain.model.CustomStringPresetId
import org.bakasu.bakasu.domain.model.CustomStringsPayload
import org.bakasu.bakasu.domain.model.CustomStringsState
import org.bakasu.bakasu.domain.model.StringCategory
import org.bakasu.bakasu.domain.model.StringImportMode
import org.bakasu.bakasu.ui.strings.AppStringsBridge

object CustomStringPresets {
    val stealthSystem = CustomStringPreset(
        id = CustomStringPresetId.STEALTH_SYSTEM,
        strings = linkedMapOf(
            "app_name" to "System Service",
            "home" to "Overview",
            "superuser" to "Permissions",
            "module" to "Extensions",
            "settings" to "Preferences",
            "home_working" to "Active",
            "home_not_installed" to "Inactive",
            "home_unsupported" to "Unavailable",
            "home_click_to_install" to "Tap to configure",
            "home_short_info" to "Permissions: %1\$d, Extensions: %2\$d",
            "home_kernel_version" to "System Driver",
            "home_manager_version" to "Service Version",
            "safe_mode" to "Recovery Mode",
            "jailbreak_mode" to "Compatibility Mode",
            "home_learn_kernelsu" to "System Documentation",
            "home_support_title" to "Project Info",
        ),
    )

    val minimalCompact = CustomStringPreset(
        id = CustomStringPresetId.MINIMAL_COMPACT,
        strings = linkedMapOf(
            "app_name" to "UXSU",
            "home" to "Home",
            "superuser" to "SU",
            "module" to "Mods",
            "settings" to "Prefs",
            "home_working" to "OK",
            "home_not_installed" to "Off",
            "home_unsupported" to "N/A",
            "home_short_info" to "SU %1\$d · Mods %2\$d",
            "home_version_info" to "Versions",
            "home_status_info" to "Status",
            "home_device_model" to "Device",
            "home_android_version" to "Android",
            "home_manager_version" to "Manager",
            "home_kernel_version" to "Kernel",
            "home_selinux_status" to "SELinux",
            "home_seccomp_status" to "Seccomp",
        ),
    )

    val resetDefault = CustomStringPreset(
        id = CustomStringPresetId.RESET_DEFAULT,
        isReset = true,
    )

    val all: List<CustomStringPreset> = listOf(
        stealthSystem,
        minimalCompact,
        resetDefault,
    )

    fun byId(id: CustomStringPresetId): CustomStringPreset = when (id) {
        CustomStringPresetId.STEALTH_SYSTEM -> stealthSystem
        CustomStringPresetId.MINIMAL_COMPACT -> minimalCompact
        CustomStringPresetId.RESET_DEFAULT -> resetDefault
    }
}

class CustomStringsRepository(
    private val settings: AppSettingsRepository,
    private val catalog: StringResourceCatalog,
) {
    private val storageJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
    }

    private val exportJsonCodec = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    private val stringMapSerializer = MapSerializer(String.serializer(), String.serializer())
    private val pluralMapSerializer = MapSerializer(
        String.serializer(),
        MapSerializer(String.serializer(), String.serializer()),
    )

    private val mutex = Mutex()
    private val mutableState = MutableStateFlow(CustomStringsState())
    val state: StateFlow<CustomStringsState> = mutableState.asStateFlow()

    @Volatile
    var currentState: CustomStringsState = CustomStringsState()
        private set

    init {
        loadFromCachedPreferences()
    }

    suspend fun preload() {
        catalog.preload()
        mutex.withLock {
            val loaded = withContext(Dispatchers.IO) {
                readPersistedState()
            }
            commitInMemory(loaded)
        }
    }

    fun loadFromCachedPreferences() {
        val loaded = readPersistedState()
        commitInMemory(loaded)
    }

    suspend fun setStringOverride(key: String, value: String?) {
        val cleanKey = key.trim()
        if (cleanKey.isEmpty()) return
        mutex.withLock {
            val updatedStrings = currentState.strings.toMutableMap()
            if (value.isNullOrEmpty()) {
                updatedStrings.remove(cleanKey)
            } else {
                updatedStrings[cleanKey] = value
            }
            persistAndCommit(currentState.copy(strings = updatedStrings.toMap()))
        }
    }

    suspend fun clearStringOverride(key: String) {
        setStringOverride(key, null)
    }

    suspend fun setPluralOverride(key: String, forms: Map<String, String>) {
        val cleanKey = key.trim()
        if (cleanKey.isEmpty()) return
        val sanitizedForms = forms
            .mapKeys { (formKey, _) -> formKey.trim() }
            .filter { (formKey, value) -> formKey.isNotEmpty() && value.isNotEmpty() }

        mutex.withLock {
            val updatedPlurals = currentState.plurals.toMutableMap()
            if (sanitizedForms.isEmpty()) {
                updatedPlurals.remove(cleanKey)
            } else {
                updatedPlurals[cleanKey] = sanitizedForms
            }
            persistAndCommit(currentState.copy(plurals = updatedPlurals.toMap()))
        }
    }

    suspend fun clearPluralOverride(key: String) {
        setPluralOverride(key, emptyMap())
    }

    suspend fun applyPreset(presetId: CustomStringPresetId) {
        val preset = CustomStringPresets.byId(presetId)
        mutex.withLock {
            val newState = if (preset.isReset) {
                CustomStringsState()
            } else {
                CustomStringsState(
                    strings = preset.strings.toMap(),
                    plurals = preset.plurals.mapValues { (_, forms) -> forms.toMap() },
                )
            }
            persistAndCommit(newState)
        }
    }

    suspend fun resetCategory(category: StringCategory) {
        val keys = withContext(Dispatchers.IO) {
            catalog.getKeysForCategory(category)
        }
        if (keys.isEmpty()) return
        mutex.withLock {
            val updatedStrings = currentState.strings.filterKeys { it !in keys }
            val updatedPlurals = currentState.plurals.filterKeys { it !in keys }
            persistAndCommit(
                CustomStringsState(
                    strings = updatedStrings,
                    plurals = updatedPlurals,
                ),
            )
        }
    }

    suspend fun resetAll() {
        mutex.withLock {
            persistAndCommit(CustomStringsState())
        }
    }

    fun exportPayload(): CustomStringsPayload = currentState.toPayload()

    fun exportJson(): String = exportJsonCodec.encodeToString(CustomStringsPayload.serializer(), exportPayload())

    fun exportSnapshotJson(): String = exportJson()

    suspend fun importJson(
        rawJson: String,
        mode: StringImportMode,
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            require(rawJson.length <= MAX_IMPORT_JSON_CHARS) {
                "Custom strings JSON exceeds maximum allowed size"
            }
            val payload = exportJsonCodec.decodeFromString(CustomStringsPayload.serializer(), rawJson)
            importPayload(payload, mode).getOrThrow()
        }
    }

    suspend fun importSnapshotJson(rawJson: String): Result<Int> = importJson(rawJson, StringImportMode.REPLACE)

    suspend fun importPayload(
        payload: CustomStringsPayload,
        mode: StringImportMode = StringImportMode.REPLACE,
    ): Result<Int> = runCatching {
        require(payload.schemaVersion in 1..CustomStringsPayload.CURRENT_SCHEMA_VERSION) {
            "Unsupported custom strings schemaVersion: ${payload.schemaVersion}"
        }
        val incomingStrings = payload.strings.entries
            .asSequence()
            .map { (k, v) -> k.trim() to v }
            .filter { (k, v) -> k.isNotEmpty() && v.isNotEmpty() && !StringResourceCatalog.isExcludedFromCatalog(k) }
            .take(MAX_IMPORT_ENTRIES)
            .associate { it }

        val incomingPlurals = payload.plurals.entries
            .asSequence()
            .mapNotNull { (key, forms) ->
                val cleanKey = key.trim()
                if (cleanKey.isEmpty() || StringResourceCatalog.isExcludedFromCatalog(cleanKey)) {
                    return@mapNotNull null
                }
                val cleanForms = forms.entries
                    .map { (fk, fv) -> fk.trim() to fv }
                    .filter { (fk, fv) -> fk.isNotEmpty() && fv.isNotEmpty() }
                    .associate { it }
                if (cleanForms.isEmpty()) null else cleanKey to cleanForms
            }
            .take(MAX_IMPORT_ENTRIES)
            .associate { it }

        mutex.withLock {
            val nextState = when (mode) {
                StringImportMode.REPLACE -> CustomStringsState(
                    strings = incomingStrings,
                    plurals = incomingPlurals,
                )

                StringImportMode.MERGE -> {
                    val mergedStrings = currentState.strings.toMutableMap().apply {
                        putAll(incomingStrings)
                    }
                    val mergedPlurals = currentState.plurals.toMutableMap()
                    for ((key, forms) in incomingPlurals) {
                        val existing = mergedPlurals[key].orEmpty().toMutableMap()
                        existing.putAll(forms)
                        mergedPlurals[key] = existing.toMap()
                    }
                    CustomStringsState(
                        strings = mergedStrings.toMap(),
                        plurals = mergedPlurals.toMap(),
                    )
                }
            }
            persistAndCommit(nextState)
        }

        incomingStrings.size + incomingPlurals.size
    }

    private fun readPersistedState(): CustomStringsState {
        val rawStrings = settings.getString(KEY_CUSTOM_STRINGS)
        val rawPlurals = settings.getString(KEY_CUSTOM_PLURALS)

        val strings = rawStrings?.takeIf { it.isNotBlank() }?.let { raw ->
            runCatching { storageJson.decodeFromString(stringMapSerializer, raw) }.getOrNull()
        }.orEmpty()
            .filter { (k, v) -> k.isNotBlank() && v.isNotEmpty() }

        val plurals = rawPlurals?.takeIf { it.isNotBlank() }?.let { raw ->
            runCatching { storageJson.decodeFromString(pluralMapSerializer, raw) }.getOrNull()
        }.orEmpty()
            .mapValues { (_, forms) -> forms.filter { (fk, fv) -> fk.isNotBlank() && fv.isNotEmpty() } }
            .filter { (k, forms) -> k.isNotBlank() && forms.isNotEmpty() }

        return CustomStringsState(
            strings = strings,
            plurals = plurals,
        )
    }

    private fun persistAndCommit(newState: CustomStringsState) {
        if (newState.strings.isEmpty()) {
            settings.putString(KEY_CUSTOM_STRINGS, null)
        } else {
            settings.putString(
                KEY_CUSTOM_STRINGS,
                storageJson.encodeToString(stringMapSerializer, newState.strings),
            )
        }

        if (newState.plurals.isEmpty()) {
            settings.putString(KEY_CUSTOM_PLURALS, null)
        } else {
            settings.putString(
                KEY_CUSTOM_PLURALS,
                storageJson.encodeToString(pluralMapSerializer, newState.plurals),
            )
        }

        commitInMemory(newState)
    }

    private fun commitInMemory(newState: CustomStringsState) {
        currentState = newState
        mutableState.value = newState
        AppStringsBridge.updateState(newState)
    }

    companion object {
        const val KEY_CUSTOM_STRINGS = "custom_strings_v1"
        const val KEY_CUSTOM_PLURALS = "custom_plurals_v1"
        private const val MAX_IMPORT_JSON_CHARS = 512 * 1024
        private const val MAX_IMPORT_ENTRIES = 5_000
    }
}
