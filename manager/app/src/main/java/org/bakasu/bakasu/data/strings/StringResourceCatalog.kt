package org.bakasu.bakasu.data.strings

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Resources
import android.util.SparseArray
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import java.lang.reflect.Modifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.bakasu.bakasu.R
import org.bakasu.bakasu.domain.model.StringCatalogEntry
import org.bakasu.bakasu.domain.model.StringCategory
import org.bakasu.bakasu.ui.strings.AppStringsBridge

/**
 * Reflection-backed catalog indexing 100% of [org.bakasu.bakasu.R.string] and
 * [org.bakasu.bakasu.R.plurals] resources once into lock-free [SparseArray] tables.
 */
class StringResourceCatalog(
    context: Context,
) {
    private val appContext = context.applicationContext
    private val appPackageName = appContext.packageName
    private val buildLock = Any()

    private data class RawEntry(
        val key: String,
        val resId: Int,
        val isPlural: Boolean,
        val category: StringCategory,
        val isEssential: Boolean,
    )

    private class ReflectionIndex(
        val stringIdToName: SparseArray<String>,
        val stringNameToId: Map<String, Int>,
        val pluralIdToName: SparseArray<String>,
        val pluralNameToId: Map<String, Int>,
        val rawEntries: List<RawEntry>,
    )

    private data class LocalizedEntriesCache(
        val localeTag: String,
        val entries: List<StringCatalogEntry>,
    )

    @Volatile
    private var reflectionIndex: ReflectionIndex? = null

    @Volatile
    private var entriesCache: LocalizedEntriesCache? = null

    suspend fun preload() {
        withContext(Dispatchers.IO) {
            ensureIndex()
        }
    }

    fun stringKeyForId(@StringRes id: Int, resources: Resources? = null): String? {
        if (id == 0) return null
        val idx = ensureIndex()
        idx.stringIdToName.get(id)?.let { return it }
        return fallbackEntryName(id, resources)
    }

    fun pluralKeyForId(@PluralsRes id: Int, resources: Resources? = null): String? {
        if (id == 0) return null
        val idx = ensureIndex()
        idx.pluralIdToName.get(id)?.let { return it }
        return fallbackEntryName(id, resources)
    }

    fun stringIdForKey(key: String): Int? = ensureIndex().stringNameToId[key]

    fun pluralIdForKey(key: String): Int? = ensureIndex().pluralNameToId[key]

    suspend fun loadEntries(resources: Resources = appContext.resources): List<StringCatalogEntry> = withContext(Dispatchers.IO) {
        getEntries(resources)
    }

    fun getEntries(resources: Resources = appContext.resources): List<StringCatalogEntry> {
        val localeTag = resources.configuration.locales[0]?.toLanguageTag().orEmpty()
        entriesCache?.takeIf { it.localeTag == localeTag }?.let { return it.entries }

        val idx = ensureIndex()
        val resolved = idx.rawEntries.mapNotNull { raw ->
            val previewAndSpecs = if (raw.isPlural) {
                resolvePluralMetadata(resources, raw.resId)
            } else {
                resolveStringMetadata(resources, raw.resId)
            } ?: return@mapNotNull null

            StringCatalogEntry(
                key = raw.key,
                resId = raw.resId,
                isPlural = raw.isPlural,
                category = raw.category,
                isEssential = raw.isEssential,
                formatSpecifiers = previewAndSpecs.second,
                defaultPreview = previewAndSpecs.first,
            )
        }

        entriesCache = LocalizedEntriesCache(localeTag = localeTag, entries = resolved)
        return resolved
    }

    fun getKeysForCategory(category: StringCategory): Set<String> {
        val idx = ensureIndex()
        return if (category == StringCategory.ESSENTIALS) {
            idx.rawEntries.asSequence()
                .filter { it.isEssential }
                .map { it.key }
                .toSet()
        } else {
            idx.rawEntries.asSequence()
                .filter { it.category == category }
                .map { it.key }
                .toSet()
        }
    }

    fun essentialOrderIndex(key: String): Int = ESSENTIAL_KEY_ORDER[key] ?: Int.MAX_VALUE

    private fun ensureIndex(): ReflectionIndex {
        reflectionIndex?.let { return it }
        return synchronized(buildLock) {
            reflectionIndex?.let { return@synchronized it }
            val built = buildReflectionIndex()
            reflectionIndex = built
            AppStringsBridge.registerCatalog(
                stringLookup = { id, res ->
                    built.stringIdToName.get(id) ?: fallbackEntryName(id, res)
                },
                pluralLookup = { id, res ->
                    built.pluralIdToName.get(id) ?: fallbackEntryName(id, res)
                },
            )
            built
        }
    }

    private fun buildReflectionIndex(): ReflectionIndex {
        val stringIdToName = SparseArray<String>(800)
        val stringNameToId = HashMap<String, Int>(800)
        val pluralIdToName = SparseArray<String>(16)
        val pluralNameToId = HashMap<String, Int>(16)
        val rawEntries = ArrayList<RawEntry>(820)

        for (field in R.string::class.java.declaredFields) {
            if (!Modifier.isStatic(field.modifiers) || field.type != Int::class.javaPrimitiveType) {
                continue
            }
            val name = field.name
            val resId = runCatching { field.getInt(null) }.getOrNull() ?: continue
            if (resId == 0) continue

            // Always index valid app R.string IDs for runtime lookup unless excluded from UI editor
            stringIdToName.put(resId, name)
            stringNameToId[name] = resId

            if (!isExcludedFromCatalog(name)) {
                rawEntries.add(
                    RawEntry(
                        key = name,
                        resId = resId,
                        isPlural = false,
                        category = classifyCategory(name),
                        isEssential = name in ESSENTIAL_KEY_ORDER,
                    ),
                )
            }
        }

        for (field in R.plurals::class.java.declaredFields) {
            if (!Modifier.isStatic(field.modifiers) || field.type != Int::class.javaPrimitiveType) {
                continue
            }
            val name = field.name
            val resId = runCatching { field.getInt(null) }.getOrNull() ?: continue
            if (resId == 0) continue

            pluralIdToName.put(resId, name)
            pluralNameToId[name] = resId

            if (!isExcludedFromCatalog(name)) {
                rawEntries.add(
                    RawEntry(
                        key = name,
                        resId = resId,
                        isPlural = true,
                        category = classifyCategory(name),
                        isEssential = name in ESSENTIAL_KEY_ORDER,
                    ),
                )
            }
        }

        rawEntries.sortBy { it.key }

        return ReflectionIndex(
            stringIdToName = stringIdToName,
            stringNameToId = stringNameToId,
            pluralIdToName = pluralIdToName,
            pluralNameToId = pluralNameToId,
            rawEntries = rawEntries,
        )
    }

    @SuppressLint("ResourceType")
    private fun resolveStringMetadata(resources: Resources, resId: Int): Pair<String, List<String>>? {
        val raw = runCatching { resources.getText(resId).toString() }.getOrNull() ?: return null
        val placeholders = SafeStringFormatter.extractPlaceholders(raw).distinct()
        return raw to placeholders
    }

    @SuppressLint("ResourceType")
    private fun resolvePluralMetadata(resources: Resources, resId: Int): Pair<String, List<String>>? {
        val quantities = intArrayOf(2, 5, 1, 0)
        var preview: String? = null
        var placeholders: List<String> = emptyList()
        for (q in quantities) {
            val text = runCatching { resources.getQuantityText(resId, q).toString() }.getOrNull() ?: continue
            if (preview == null) {
                preview = text
            }
            val extracted = SafeStringFormatter.extractPlaceholders(text).distinct()
            if (extracted.isNotEmpty()) {
                placeholders = extracted
                break
            }
        }
        return preview?.let { it to placeholders }
    }

    @SuppressLint("ResourceType")
    private fun fallbackEntryName(id: Int, resources: Resources?): String? {
        val res = resources ?: return null
        return runCatching {
            if (res.getResourcePackageName(id) == appPackageName) {
                res.getResourceEntryName(id)
            } else {
                null
            }
        }.getOrNull()
    }

    companion object {
        private val ESSENTIAL_KEYS = listOf(
            "app_name",
            "home",
            "superuser",
            "module",
            "settings",
            "home_working",
            "home_not_installed",
            "home_unsupported",
            "home_click_to_install",
            "safe_mode",
            "jailbreak_mode",
            "home_short_info",
            "home_version_info",
            "home_status_info",
        )

        private val ESSENTIAL_KEY_ORDER: Map<String, Int> =
            ESSENTIAL_KEYS.withIndex().associate { (index, key) -> key to index }

        private val NAVIGATION_EXACT_KEYS = setOf(
            "home",
            "superuser",
            "module",
            "settings",
            "about",
            "theme_settings",
            "tools",
            "configuration",
        )

        private val DENYLIST_PREFIXES = listOf(
            "abc_",
            "m3_",
            "m3c_",
            "androidx_",
            "ucrop_",
            "mtrl_",
            "material_",
            "coui_",
            "call_notification_",
            "v7_preference_",
            "aboutLibraries_",
            "define_",
            "library_",
            "com_google_",
            "common_google_",
        )

        private val DENYLIST_EXACT = setOf(
            "home_learn_kernelsu_url",
            "status_bar_notification_info_overflow",
            "default_web_client_id",
            "search_menu_title",
        )

        fun isExcludedFromCatalog(key: String): Boolean {
            if (key in DENYLIST_EXACT) return true
            if (key.endsWith("_url")) return true
            return DENYLIST_PREFIXES.any { prefix -> key.startsWith(prefix) }
        }

        fun classifyCategory(key: String): StringCategory = when {
            key == "app_name" -> StringCategory.ESSENTIALS

            key in NAVIGATION_EXACT_KEYS -> StringCategory.NAVIGATION

            key.startsWith("susfs_") || key.startsWith("sus_") -> StringCategory.SUSFS

            key.startsWith("nomount_") ||
                key.startsWith("folkzygisk_") ||
                key.startsWith("zygisk_") ||
                key.startsWith("umount_") ||
                key.startsWith("mount_mode_") -> StringCategory.NOMOUNT_AND_ZYGISK

            key.startsWith("home_") ||
                key.startsWith("seccomp_") ||
                key.startsWith("multi_manager_") ||
                key.startsWith("reboot") ||
                key.startsWith("signature_") ||
                key == "learn_more" ||
                key == "safe_mode" ||
                key.startsWith("jailbreak_") -> StringCategory.HOME

            key.startsWith("superuser") ||
                key.startsWith("profile") ||
                key.startsWith("app_") ||
                key.startsWith("allowlist") ||
                key.startsWith("su_") ||
                key.startsWith("sulog") ||
                key.startsWith("template") ||
                key.startsWith("root_") -> StringCategory.SUPERUSER

            key.startsWith("module") ||
                key.startsWith("metamodule") ||
                key.startsWith("repo") ||
                key.startsWith("script") ||
                key.startsWith("install") ||
                key.startsWith("flash") ||
                key.startsWith("horizon") ||
                key.startsWith("download") -> StringCategory.MODULES

            key.startsWith("settings_") ||
                key.startsWith("theme_") ||
                key.startsWith("background_") ||
                key.startsWith("dpi_") ||
                key.startsWith("predictive_") ||
                key.startsWith("dynamic_") ||
                key.startsWith("appearance_") ||
                key.startsWith("custom_") ||
                key.startsWith("language_") ||
                key.startsWith("icon_") ||
                key.startsWith("simple_mode") ||
                key.startsWith("navigation_bar_") ||
                key.startsWith("uxtheme_") -> StringCategory.SETTINGS_AND_THEME

            else -> StringCategory.OTHER
        }
    }
}
