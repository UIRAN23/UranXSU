package org.bakasu.bakasu.ui.strings

import android.content.Context
import android.content.res.Resources
import android.icu.text.PluralRules
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import java.util.Locale
import org.bakasu.bakasu.data.strings.SafeStringFormatter
import org.bakasu.bakasu.domain.model.CustomStringsState

val LocalCustomStrings = compositionLocalOf { CustomStringsState() }

/**
 * Lock-free bridge connecting [org.bakasu.bakasu.data.strings.CustomStringsRepository] and
 * [org.bakasu.bakasu.data.strings.StringResourceCatalog] to Compose helpers and [Context]
 * extensions without Koin service-locator overhead in hot string lookup paths.
 */
object AppStringsBridge {
    private val CLDR_KEYWORD_ORDER = listOf(
        PluralRules.KEYWORD_ZERO,
        PluralRules.KEYWORD_ONE,
        PluralRules.KEYWORD_TWO,
        PluralRules.KEYWORD_FEW,
        PluralRules.KEYWORD_MANY,
        PluralRules.KEYWORD_OTHER,
    )

    private val SAMPLE_COUNTS = intArrayOf(0, 1, 2, 3, 4, 5, 11, 21, 22, 25, 100)

    @Volatile
    var currentState: CustomStringsState = CustomStringsState()
        private set

    @Volatile
    private var stringKeyLookup: ((Int, Resources?) -> String?)? = null

    @Volatile
    private var pluralKeyLookup: ((Int, Resources?) -> String?)? = null

    fun updateState(state: CustomStringsState) {
        currentState = state
    }

    fun registerCatalog(
        stringLookup: (Int, Resources?) -> String?,
        pluralLookup: (Int, Resources?) -> String?,
    ) {
        stringKeyLookup = stringLookup
        pluralKeyLookup = pluralLookup
    }

    internal fun resolveStringKey(@StringRes id: Int, resources: Resources?): String? {
        if (id == 0) return null
        stringKeyLookup?.invoke(id, resources)?.let { return it }
        return resources?.let { res ->
            runCatching {
                if (res.getResourcePackageName(id) == "android") null else res.getResourceEntryName(id)
            }.getOrNull()
        }
    }

    internal fun resolvePluralKey(@PluralsRes id: Int, resources: Resources?): String? {
        if (id == 0) return null
        pluralKeyLookup?.invoke(id, resources)?.let { return it }
        return resources?.let { res ->
            runCatching {
                if (res.getResourcePackageName(id) == "android") null else res.getResourceEntryName(id)
            }.getOrNull()
        }
    }

    /**
     * Selects the CLDR plural category (`zero`/`one`/`two`/`few`/`many`/`other`) using
     * Android ICU [PluralRules] (available since API 24, full Russian 4-form CLDR support).
     */
    fun selectPluralCategory(locale: Locale, count: Int): String = runCatching {
        PluralRules.forLocale(locale).select(count.toDouble())
    }.getOrElse {
        if (count == 1) PluralRules.KEYWORD_ONE else PluralRules.KEYWORD_OTHER
    }

    /**
     * Returns the ordered CLDR plural keywords required for [locale].
     */
    fun pluralKeywordsForLocale(locale: Locale): List<String> = runCatching {
        val supported = PluralRules.forLocale(locale).keywords
        val ordered = CLDR_KEYWORD_ORDER.filter { it in supported }
        ordered.ifEmpty { listOf(PluralRules.KEYWORD_ONE, PluralRules.KEYWORD_OTHER) }
    }.getOrElse {
        listOf(PluralRules.KEYWORD_ONE, PluralRules.KEYWORD_OTHER)
    }

    /**
     * Finds a representative integer count whose CLDR category matches [keyword] in [locale].
     */
    fun sampleCountForPluralKeyword(locale: Locale, keyword: String): Int = runCatching {
        val rules = PluralRules.forLocale(locale)
        SAMPLE_COUNTS.firstOrNull { sample -> rules.select(sample.toDouble()) == keyword }
    }.getOrNull() ?: when (keyword) {
        PluralRules.KEYWORD_ZERO -> 0
        PluralRules.KEYWORD_ONE -> 1
        PluralRules.KEYWORD_TWO -> 2
        PluralRules.KEYWORD_FEW -> 3
        PluralRules.KEYWORD_MANY -> 5
        else -> 2
    }

    internal fun resolvePluralTemplate(
        pluralForms: Map<String, String>,
        locale: Locale,
        count: Int,
    ): String? {
        val category = selectPluralCategory(locale, count)
        return pluralForms[category]
            ?: pluralForms[PluralRules.KEYWORD_OTHER]
            ?: pluralForms["*"]
    }
}

@Composable
@ReadOnlyComposable
fun appStringResource(@StringRes id: Int): String {
    val overrides = LocalCustomStrings.current
    if (overrides.strings.isEmpty()) {
        return stringResource(id)
    }
    val key = AppStringsBridge.resolveStringKey(id, LocalResources.current)
    val custom = if (key != null) overrides.strings[key] else null
    return custom ?: stringResource(id)
}

@Composable
@ReadOnlyComposable
fun appStringResource(@StringRes id: Int, vararg formatArgs: Any): String {
    val overrides = LocalCustomStrings.current
    if (overrides.strings.isEmpty()) {
        return stringResource(id, *formatArgs)
    }
    val key = AppStringsBridge.resolveStringKey(id, LocalResources.current)
    val custom = if (key != null) overrides.strings[key] else null
    if (custom == null) {
        return stringResource(id, *formatArgs)
    }
    val locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    return SafeStringFormatter.format(custom, locale, *formatArgs)
}

@Composable
@ReadOnlyComposable
fun appPluralStringResource(@PluralsRes id: Int, count: Int): String {
    val overrides = LocalCustomStrings.current
    if (overrides.plurals.isEmpty()) {
        return pluralStringResource(id, count)
    }
    val key = AppStringsBridge.resolvePluralKey(id, LocalResources.current)
    val pluralForms = if (key != null) overrides.plurals[key] else null
    if (pluralForms.isNullOrEmpty()) {
        return pluralStringResource(id, count)
    }
    val locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    val template = AppStringsBridge.resolvePluralTemplate(pluralForms, locale, count)
    return template ?: pluralStringResource(id, count)
}

@Composable
@ReadOnlyComposable
fun appPluralStringResource(@PluralsRes id: Int, count: Int, vararg formatArgs: Any): String {
    val overrides = LocalCustomStrings.current
    if (overrides.plurals.isEmpty()) {
        return pluralStringResource(id, count, *formatArgs)
    }
    val key = AppStringsBridge.resolvePluralKey(id, LocalResources.current)
    val pluralForms = if (key != null) overrides.plurals[key] else null
    if (pluralForms.isNullOrEmpty()) {
        return pluralStringResource(id, count, *formatArgs)
    }
    val locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    val template = AppStringsBridge.resolvePluralTemplate(pluralForms, locale, count)
        ?: return pluralStringResource(id, count, *formatArgs)
    return SafeStringFormatter.format(template, locale, *formatArgs)
}

fun Context.appString(@StringRes id: Int): String {
    val overrides = AppStringsBridge.currentState
    if (overrides.strings.isEmpty()) {
        return getString(id)
    }
    val key = AppStringsBridge.resolveStringKey(id, resources)
    val custom = if (key != null) overrides.strings[key] else null
    return custom ?: getString(id)
}

fun Context.appString(@StringRes id: Int, vararg formatArgs: Any): String {
    val overrides = AppStringsBridge.currentState
    if (overrides.strings.isEmpty()) {
        return getString(id, *formatArgs)
    }
    val key = AppStringsBridge.resolveStringKey(id, resources)
    val custom = if (key != null) overrides.strings[key] else null
    if (custom == null) {
        return getString(id, *formatArgs)
    }
    val locale = resources.configuration.locales[0] ?: Locale.getDefault()
    return SafeStringFormatter.format(custom, locale, *formatArgs)
}

fun Context.appPluralString(@PluralsRes id: Int, count: Int): String {
    val overrides = AppStringsBridge.currentState
    if (overrides.plurals.isEmpty()) {
        return resources.getQuantityString(id, count)
    }
    val key = AppStringsBridge.resolvePluralKey(id, resources)
    val pluralForms = if (key != null) overrides.plurals[key] else null
    if (pluralForms.isNullOrEmpty()) {
        return resources.getQuantityString(id, count)
    }
    val locale = resources.configuration.locales[0] ?: Locale.getDefault()
    val template = AppStringsBridge.resolvePluralTemplate(pluralForms, locale, count)
    return template ?: resources.getQuantityString(id, count)
}

fun Context.appPluralString(@PluralsRes id: Int, count: Int, vararg formatArgs: Any): String {
    val overrides = AppStringsBridge.currentState
    if (overrides.plurals.isEmpty()) {
        return resources.getQuantityString(id, count, *formatArgs)
    }
    val key = AppStringsBridge.resolvePluralKey(id, resources)
    val pluralForms = if (key != null) overrides.plurals[key] else null
    if (pluralForms.isNullOrEmpty()) {
        return resources.getQuantityString(id, count, *formatArgs)
    }
    val locale = resources.configuration.locales[0] ?: Locale.getDefault()
    val template = AppStringsBridge.resolvePluralTemplate(pluralForms, locale, count)
        ?: return resources.getQuantityString(id, count, *formatArgs)
    return SafeStringFormatter.format(template, locale, *formatArgs)
}
