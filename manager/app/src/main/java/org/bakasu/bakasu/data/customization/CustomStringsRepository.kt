package org.bakasu.bakasu.data.customization

import android.app.Application
import android.content.Context
import android.content.res.Resources
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import java.lang.reflect.Modifier
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.bakasu.bakasu.R
import org.bakasu.bakasu.data.AppSettingsRepository
import org.json.JSONObject

enum class CustomStringCategory(@param:StringRes val labelRes: Int) {
    ALL(R.string.custom_strings_filter_all),
    HOME(R.string.custom_strings_cat_home),
    NAVIGATION(R.string.custom_strings_cat_navigation),
    MODULES(R.string.custom_strings_cat_modules),
    SUPERUSER(R.string.custom_strings_cat_superuser),
    INSTALL_KERNEL(R.string.custom_strings_cat_kernel),
    NOMOUNT_ZYGISK(R.string.custom_strings_cat_nomount_zygisk),
    SUSFS_UMOUNT(R.string.custom_strings_cat_susfs_umount),
    SETTINGS_THEME(R.string.custom_strings_cat_settings_theme),
    SECURITY_LOG(R.string.custom_strings_cat_sulog),
    DIALOGS_GENERAL(R.string.custom_strings_cat_dialogs),
}

@Immutable
data class CustomStringEntry(
    val key: String,
    @param:StringRes val resId: Int,
    val category: CustomStringCategory,
    val placeholders: List<String>,
)

@Immutable
data class CustomStringPreset(
    val id: String,
    @param:StringRes val titleRes: Int,
    val overrides: Map<String, String>,
)

class CustomStringsRepository(
    private val application: Application,
    private val settings: AppSettingsRepository,
) {
    private val mutableOverrides = MutableStateFlow(loadStoredOverrides())
    val overrides: StateFlow<Map<String, String>> = mutableOverrides.asStateFlow()

    val catalog: List<CustomStringEntry>
    private val keyToResId: Map<String, Int>
    private val resIdToKeyCache = ConcurrentHashMap<Int, String>()
    private val pluralsIdToKeyCache = ConcurrentHashMap<Int, String>()

    init {
        val idToKey = linkedMapOf<Int, String>()
        val keyToId = linkedMapOf<String, Int>()
        val entries = mutableListOf<CustomStringEntry>()
        val res = application.resources

        for (field in R.string::class.java.fields) {
            if (!Modifier.isStatic(field.modifiers) || field.type != Int::class.javaPrimitiveType) continue
            val name = field.name
            val resId = runCatching { field.getInt(null) }.getOrNull() ?: continue
            idToKey[resId] = name
            keyToId[name] = resId
            if (!isExcludedKey(name)) {
                val sample = runCatching { res.getString(resId) }.getOrNull().orEmpty()
                entries += CustomStringEntry(
                    key = name,
                    resId = resId,
                    category = classifyKey(name),
                    placeholders = extractPlaceholders(sample),
                )
            }
        }

        for (field in R.plurals::class.java.fields) {
            if (!Modifier.isStatic(field.modifiers) || field.type != Int::class.javaPrimitiveType) continue
            val resId = runCatching { field.getInt(null) }.getOrNull() ?: continue
            pluralsIdToKeyCache[resId] = field.name
        }

        resIdToKeyCache.putAll(idToKey)
        keyToResId = keyToId
        catalog = entries.sortedWith(compareBy({ it.category.ordinal }, { it.key }))

        currentOverrides = mutableOverrides.value
        activeRepository = this
    }

    fun getDefaultText(@StringRes resId: Int, context: Context = application): String = runCatching { context.resources.getString(resId) }.getOrNull().orEmpty()

    fun setOverride(key: String, value: String) {
        val cleaned = value
        mutableOverrides.update { prev ->
            val next = prev.toMutableMap()
            if (cleaned.isEmpty()) {
                next.remove(key)
            } else {
                next[key] = cleaned
            }
            persistOverrides(next)
            next
        }
    }

    fun setOverridesBatch(updates: Map<String, String>) {
        if (updates.isEmpty()) return
        mutableOverrides.update { prev ->
            val next = prev.toMutableMap()
            updates.forEach { (k, v) ->
                if (v.isEmpty()) next.remove(k) else next[k] = v
            }
            persistOverrides(next)
            next
        }
    }

    fun applyPreset(preset: CustomStringPreset) {
        mutableOverrides.update { prev ->
            val next = prev.toMutableMap()
            preset.overrides.forEach { (k, v) ->
                if (v.isEmpty()) next.remove(k) else next[k] = v
            }
            persistOverrides(next)
            next
        }
    }

    fun resetOverride(key: String) {
        mutableOverrides.update { prev ->
            if (key !in prev) return@update prev
            val next = prev.toMutableMap().apply { remove(key) }
            persistOverrides(next)
            next
        }
    }

    fun resetAll() {
        mutableOverrides.value = emptyMap()
        persistOverrides(emptyMap())
    }

    fun exportJson(): String {
        val json = JSONObject()
        mutableOverrides.value.toSortedMap().forEach { (k, v) ->
            json.put(k, v)
        }
        return json.toString(2)
    }

    fun importJson(rawJson: String, replaceExisting: Boolean = false): Result<Int> = runCatching {
        val json = JSONObject(rawJson.trim())
        val parsed = linkedMapOf<String, String>()
        val keys = json.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            if (!isExcludedKey(k) && k.matches(VALID_KEY_REGEX)) {
                val value = json.optString(k, "")
                if (value.isNotEmpty() && (k in keyToResId || k.startsWith("custom_strings_"))) {
                    parsed[k] = value
                }
            }
        }
        mutableOverrides.update { prev ->
            val next = if (replaceExisting) linkedMapOf() else prev.toMutableMap()
            next.putAll(parsed)
            persistOverrides(next)
            next
        }
        parsed.size
    }

    fun resolveKey(resources: Resources, @StringRes id: Int): String? {
        resIdToKeyCache[id]?.let { return it }
        return runCatching { resources.getResourceEntryName(id) }
            .getOrNull()
            ?.also { resIdToKeyCache[id] = it }
    }

    fun resolvePluralKey(resources: Resources, @PluralsRes id: Int): String? {
        pluralsIdToKeyCache[id]?.let { return it }
        return runCatching { resources.getResourceEntryName(id) }
            .getOrNull()
            ?.also { pluralsIdToKeyCache[id] = it }
    }

    private fun loadStoredOverrides(): Map<String, String> = runCatching {
        val raw = settings.getString(KEY_CUSTOM_STRINGS_JSON, null) ?: return emptyMap()
        val json = JSONObject(raw)
        val result = linkedMapOf<String, String>()
        val keys = json.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val v = json.optString(k, "")
            if (v.isNotEmpty()) {
                result[k] = v
            }
        }
        result
    }.getOrDefault(emptyMap())

    private fun persistOverrides(map: Map<String, String>) {
        currentOverrides = map
        if (map.isEmpty()) {
            settings.remove(KEY_CUSTOM_STRINGS_JSON)
        } else {
            val json = JSONObject()
            map.forEach { (k, v) -> json.put(k, v) }
            settings.putString(KEY_CUSTOM_STRINGS_JSON, json.toString())
        }
    }

    companion object {
        private const val KEY_CUSTOM_STRINGS_JSON = "custom_strings_json"
        private val VALID_KEY_REGEX = Regex("[a-zA-Z0-9_]{1,96}")
        private val PLACEHOLDER_REGEX = Regex("%(?:\\d+\\$)?[-#+ 0,(]*\\d*(?:\\.\\d+)?[sSdDxXfFcCbBoOeEgGaA]")

        @Volatile
        internal var activeRepository: CustomStringsRepository? = null
            private set

        @Volatile
        var currentOverrides: Map<String, String> = emptyMap()
            private set

        val presets: List<CustomStringPreset> = listOf(
            CustomStringPreset(
                id = "stealth",
                titleRes = R.string.custom_strings_preset_stealth,
                overrides = mapOf(
                    "app_name" to "System Monitor",
                    "home_working" to "Active",
                    "home_not_installed" to "Standby",
                    "home_unsupported" to "Unavailable",
                    "custom_strings_badge_lkm" to "Module",
                    "custom_strings_badge_builtin" to "Core",
                    "superuser" to "Access",
                    "module" to "Extensions",
                    "sulog" to "Audit Log",
                ),
            ),
            CustomStringPreset(
                id = "minimal",
                titleRes = R.string.custom_strings_preset_minimal,
                overrides = mapOf(
                    "app_name" to "Kernel",
                    "home" to "Home",
                    "home_working" to "OK",
                    "home_not_installed" to "Off",
                    "superuser" to "Root",
                    "module" to "Mods",
                    "settings" to "Prefs",
                ),
            ),
            CustomStringPreset(
                id = "kawaii",
                titleRes = R.string.custom_strings_preset_kawaii,
                overrides = mapOf(
                    "app_name" to "UranXSU ♡",
                    "home_working" to "Purrfect ~ Working",
                    "custom_strings_badge_lkm" to "Nyaa LKM",
                    "custom_strings_badge_builtin" to "Built-in ✨",
                    "superuser" to "Senpai Access",
                    "module" to "Goodies",
                ),
            ),
        )

        fun extractPlaceholders(text: String): List<String> = PLACEHOLDER_REGEX.findAll(text).map { it.value }.distinct().toList()

        fun resolveString(
            context: Context,
            @StringRes id: Int,
            overrides: Map<String, String> = currentOverrides,
            vararg formatArgs: Any,
        ): String {
            val resources = context.resources
            val key = activeRepository?.resolveKey(resources, id)
                ?: runCatching { resources.getResourceEntryName(id) }.getOrNull()
            val custom = key?.let { overrides[it] }
            if (!custom.isNullOrEmpty()) {
                return formatSafe(custom, *formatArgs)
            }
            return if (formatArgs.isEmpty()) {
                resources.getString(id)
            } else {
                try {
                    resources.getString(id, *formatArgs)
                } catch (_: Throwable) {
                    formatSafe(resources.getString(id), *formatArgs)
                }
            }
        }

        fun resolvePlural(
            context: Context,
            @PluralsRes id: Int,
            count: Int,
            overrides: Map<String, String> = currentOverrides,
            vararg formatArgs: Any,
        ): String {
            val resources = context.resources
            val key = activeRepository?.resolvePluralKey(resources, id)
                ?: runCatching { resources.getResourceEntryName(id) }.getOrNull()
            val custom = key?.let { overrides[it] }
            if (!custom.isNullOrEmpty()) {
                return if (formatArgs.isNotEmpty()) {
                    formatSafe(custom, *formatArgs)
                } else {
                    formatSafe(custom, count)
                }
            }
            return if (formatArgs.isEmpty()) {
                resources.getQuantityString(id, count)
            } else {
                try {
                    resources.getQuantityString(id, count, *formatArgs)
                } catch (_: Throwable) {
                    formatSafe(resources.getQuantityString(id, count), *formatArgs)
                }
            }
        }

        fun formatSafe(template: String, vararg args: Any): String {
            if (args.isEmpty()) return template
            return try {
                String.format(Locale.getDefault(), template, *args)
            } catch (_: Throwable) {
                template
            }
        }

        private fun isExcludedKey(key: String): Boolean = key.endsWith("_url") || key == "predictive_back_animation_miuix"

        private fun classifyKey(key: String): CustomStringCategory = when {
            key == "app_name" ||
                key == "home" ||
                key.startsWith("home_") ||
                key.startsWith("work_card_") ||
                key.startsWith("support_") ||
                key.startsWith("custom_strings_badge_") -> CustomStringCategory.HOME

            key in setOf("superuser", "module", "settings", "about", "reboot", "install", "uninstall") ||
                key.startsWith("reboot_") ||
                key.startsWith("settings_show_nav_") -> CustomStringCategory.NAVIGATION

            key.startsWith("nomount") ||
                key.startsWith("folk_zygisk") ||
                key.startsWith("zygisk") -> CustomStringCategory.NOMOUNT_ZYGISK

            key.startsWith("susfs") ||
                key.startsWith("umount") ||
                key.startsWith("dynamic_manager") -> CustomStringCategory.SUSFS_UMOUNT

            key.startsWith("module") ||
                key.startsWith("repo_") ||
                key.startsWith("metamodule") -> CustomStringCategory.MODULES

            key.startsWith("superuser") ||
                key.startsWith("app_profile") ||
                key.startsWith("profile") ||
                key.startsWith("show_system") ||
                key.startsWith("uid_") ||
                key.startsWith("su_") ||
                key.startsWith("root_") -> CustomStringCategory.SUPERUSER

            key.startsWith("install_") ||
                key.startsWith("flash_") ||
                key.startsWith("kernel_") ||
                key.startsWith("boot_") ||
                key.startsWith("patch_") ||
                key.startsWith("lkm_") ||
                key.startsWith("kmi_") ||
                key.startsWith("restore_") ||
                key.startsWith("jailbreak") ||
                key.startsWith("magica") -> CustomStringCategory.INSTALL_KERNEL

            key.startsWith("sulog") ||
                key.startsWith("send_log") ||
                key.startsWith("log_") ||
                key.startsWith("selinux") ||
                key.startsWith("seccomp") ||
                key == "safe_mode" -> CustomStringCategory.SECURITY_LOG

            key.startsWith("settings") ||
                key.startsWith("theme_") ||
                key.startsWith("custom_strings_") ||
                key.startsWith("color_") ||
                key.startsWith("background_") ||
                key.startsWith("card_") ||
                key.startsWith("language") ||
                key.startsWith("customization") -> CustomStringCategory.SETTINGS_THEME

            else -> CustomStringCategory.DIALOGS_GENERAL
        }
    }
}
