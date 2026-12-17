package org.bakasu.bakasu.data.strings

import java.util.IllegalFormatConversionException
import java.util.IllegalFormatException
import java.util.Locale
import java.util.MissingFormatArgumentException
import org.bakasu.bakasu.domain.model.FormatCompatibilityReport

/**
 * 4-tier crash-proof string formatter guaranteeing zero [IllegalFormatException] /
 * [IllegalArgumentException] crashes on arbitrary user-edited templates:
 * 0. Empty args -> return [template] verbatim without invoking [String.format].
 * 1. Direct `String.format(locale, template, *formatArgs)`.
 * 2. Auto-escape stray `%` sequences -> retry `String.format`.
 * 3. Safe single-pass token replacement (handles type mismatches & out-of-range indices).
 * 4. Verbatim fallback on any unexpected failure.
 */
object SafeStringFormatter {
    // Intentionally excludes space from flags so prose like "100% of %1$d" or "50% done %1$s"
    // treats "% " as a stray literal percent rather than an accidental "% o" / "% d" specifier.
    // Valid space-padded specifiers still work directly via Tier 1 (String.format).
    private val ARG_SPECIFIER_REGEX = Regex(
        """%([1-9]\d*\$)?([-#+0,(<]*)(\d+)?(\.\d+)?([tT][HIklMSLNpzZsQBbhAaCYyjmdeRTrDFc]|[bBhHsScCdoxXeEfgGaA])""",
    )

    private const val FIXED_SAMPLE_EPOCH_MS = 1_700_000_000_000L

    private data class ParsedSpecifier(
        val token: String,
        val slot: Int,
        val flags: String,
        val width: String,
        val precision: String,
        val conversion: String,
    )

    fun format(
        template: String,
        locale: Locale = Locale.getDefault(),
        vararg formatArgs: Any?,
    ): String {
        // Tier 0: zero arguments -> return verbatim (allows "100% Working", etc.)
        if (formatArgs.isEmpty()) {
            return template
        }

        // Tier 1: standard String.format
        try {
            return String.format(locale, template, *formatArgs)
        } catch (_: IllegalFormatException) {
            // Fall through to Tier 2
        } catch (_: IllegalArgumentException) {
            // Fall through to Tier 2
        }

        // Tier 2: escape stray '%' characters and retry String.format
        val sanitized = escapeStrayPercents(template)
        if (sanitized != template) {
            try {
                return String.format(locale, sanitized, *formatArgs)
            } catch (_: IllegalFormatException) {
                // Fall through to Tier 3
            } catch (_: IllegalArgumentException) {
                // Fall through to Tier 3
            }
        }

        // Tier 3 & Tier 4: safe token-by-token replacement with verbatim ultimate fallback
        return try {
            safeTokenReplace(template, locale, formatArgs)
        } catch (_: Throwable) {
            template
        }
    }

    /**
     * Extracts all argument-consuming format placeholders (excluding `%%` and `%n`) in order of appearance.
     */
    fun extractPlaceholders(template: String): List<String> = parseSpecifiers(template).map { it.token }

    /**
     * Escapes any lone `%` not starting `%%`, `%n`, or a syntactically valid Java format specifier.
     */
    fun escapeStrayPercents(template: String): String {
        if (!template.contains('%')) return template
        val out = StringBuilder(template.length + 4)
        var i = 0
        val len = template.length
        while (i < len) {
            val ch = template[i]
            if (ch != '%') {
                out.append(ch)
                i++
                continue
            }
            if (i + 1 < len && template[i + 1] == '%') {
                out.append("%%")
                i += 2
                continue
            }
            if (i + 1 < len && template[i + 1] == 'n') {
                out.append("%n")
                i += 2
                continue
            }
            val match = ARG_SPECIFIER_REGEX.matchAt(template, i)
            if (match != null) {
                out.append(match.value)
                i += match.value.length
            } else {
                out.append("%%")
                i++
            }
        }
        return out.toString()
    }

    /**
     * Generates deterministic sample arguments matching the placeholders of a default template.
     */
    fun generateSampleArgs(defaultTemplate: String): Array<Any> {
        val specs = parseSpecifiers(defaultTemplate)
        return generateSampleArgsFromParsed(specs)
    }

    /**
     * Inspects compatibility between a resource's original [defaultTemplate] and a user's [customTemplate],
     * producing non-blocking warnings and a safe live preview.
     */
    fun inspectFormatCompatibility(
        defaultTemplate: String,
        customTemplate: String,
        locale: Locale = Locale.getDefault(),
    ): FormatCompatibilityReport {
        val expectedSpecs = parseSpecifiers(defaultTemplate)
        if (expectedSpecs.isEmpty()) {
            return FormatCompatibilityReport(
                isCompatible = true,
                previewText = customTemplate,
            )
        }

        val sampleArgs = generateSampleArgsFromParsed(expectedSpecs)
        val previewText = format(customTemplate, locale, *sampleArgs)
        val customSpecs = parseSpecifiers(customTemplate)

        val coveredSlots = customSpecs.mapNotNull { it.slot.takeIf { slot -> slot > 0 } }.toSet()
        val missingPlaceholders = buildList {
            val seenSlots = mutableSetOf<Int>()
            for (spec in expectedSpecs) {
                if (spec.slot > 0 && seenSlots.add(spec.slot) && spec.slot !in coveredSlots) {
                    add(spec.token)
                }
            }
        }

        val extraPlaceholders = buildList {
            for (spec in customSpecs) {
                if (spec.slot <= 0 || spec.slot > sampleArgs.size) {
                    add(spec.token)
                }
            }
        }

        var hasInvalidSyntax = containsStrayPercent(customTemplate)
        var hasTypeMismatch = false

        try {
            String.format(locale, customTemplate, *sampleArgs)
        } catch (firstError: IllegalFormatException) {
            val sanitized = escapeStrayPercents(customTemplate)
            try {
                String.format(locale, sanitized, *sampleArgs)
                // Escaping fixed it -> stray percent syntax issue
                hasInvalidSyntax = true
            } catch (secondError: IllegalFormatConversionException) {
                hasTypeMismatch = true
            } catch (_: MissingFormatArgumentException) {
                if (extraPlaceholders.isEmpty()) {
                    hasInvalidSyntax = true
                }
            } catch (_: IllegalFormatException) {
                hasInvalidSyntax = true
            } catch (_: IllegalArgumentException) {
                hasInvalidSyntax = true
            }
            if (firstError is IllegalFormatConversionException) {
                hasTypeMismatch = true
            }
        } catch (_: IllegalArgumentException) {
            hasInvalidSyntax = true
        }

        val isCompatible = !hasInvalidSyntax &&
            !hasTypeMismatch &&
            missingPlaceholders.isEmpty() &&
            extraPlaceholders.isEmpty()

        return FormatCompatibilityReport(
            isCompatible = isCompatible,
            missingPlaceholders = missingPlaceholders,
            extraPlaceholders = extraPlaceholders,
            hasInvalidSyntax = hasInvalidSyntax,
            hasTypeMismatch = hasTypeMismatch,
            previewText = previewText,
        )
    }

    private fun safeTokenReplace(
        template: String,
        locale: Locale,
        formatArgs: Array<out Any?>,
    ): String {
        val out = StringBuilder(template.length + 16)
        var i = 0
        val len = template.length
        var sequentialIndex = 0
        var lastArgIndex = -1

        while (i < len) {
            val ch = template[i]
            if (ch != '%') {
                out.append(ch)
                i++
                continue
            }
            if (i + 1 < len && template[i + 1] == '%') {
                out.append('%')
                i += 2
                continue
            }
            if (i + 1 < len && template[i + 1] == 'n') {
                out.append('\n')
                i += 2
                continue
            }
            val match = ARG_SPECIFIER_REGEX.matchAt(template, i)
            if (match == null) {
                out.append('%')
                i++
                continue
            }

            val indexGroup = match.groupValues[1]
            val flags = match.groupValues[2]
            val width = match.groupValues[3]
            val precision = match.groupValues[4]
            val conversion = match.groupValues[5]

            val argIndex = when {
                indexGroup.isNotEmpty() -> {
                    val pos = indexGroup.dropLast(1).toIntOrNull()
                    if (pos != null && pos > 0) pos - 1 else -1
                }

                '<' in flags -> lastArgIndex

                else -> sequentialIndex++
            }

            if (argIndex in formatArgs.indices) {
                lastArgIndex = argIndex
                val arg = formatArgs[argIndex]
                val cleanFlags = flags.replace("<", "")
                val singleToken = "%$cleanFlags$width$precision$conversion"
                val formatted = try {
                    String.format(locale, singleToken, arg)
                } catch (_: Throwable) {
                    arg?.toString().orEmpty()
                }
                out.append(formatted)
            } else {
                out.append(match.value)
            }
            i += match.value.length
        }

        return out.toString()
    }

    private fun containsStrayPercent(template: String): Boolean {
        if (!template.contains('%')) return false
        var i = 0
        val len = template.length
        while (i < len) {
            if (template[i] != '%') {
                i++
                continue
            }
            if (i + 1 < len && (template[i + 1] == '%' || template[i + 1] == 'n')) {
                i += 2
                continue
            }
            val match = ARG_SPECIFIER_REGEX.matchAt(template, i)
            if (match != null) {
                i += match.value.length
            } else {
                return true
            }
        }
        return false
    }

    private fun parseSpecifiers(template: String): List<ParsedSpecifier> {
        if (!template.contains('%')) return emptyList()
        val result = mutableListOf<ParsedSpecifier>()
        var i = 0
        val len = template.length
        var sequentialSlot = 0
        var lastSlot = 0

        while (i < len) {
            if (template[i] != '%') {
                i++
                continue
            }
            if (i + 1 < len && (template[i + 1] == '%' || template[i + 1] == 'n')) {
                i += 2
                continue
            }
            val match = ARG_SPECIFIER_REGEX.matchAt(template, i)
            if (match == null) {
                i++
                continue
            }
            val indexGroup = match.groupValues[1]
            val flags = match.groupValues[2]
            val width = match.groupValues[3]
            val precision = match.groupValues[4]
            val conversion = match.groupValues[5]

            val slot = when {
                indexGroup.isNotEmpty() -> indexGroup.dropLast(1).toIntOrNull() ?: -1
                '<' in flags -> lastSlot
                else -> ++sequentialSlot
            }
            if (slot > 0) {
                lastSlot = slot
            }
            result.add(
                ParsedSpecifier(
                    token = match.value,
                    slot = slot,
                    flags = flags,
                    width = width,
                    precision = precision,
                    conversion = conversion,
                ),
            )
            i += match.value.length
        }
        return result
    }

    private fun generateSampleArgsFromParsed(specs: List<ParsedSpecifier>): Array<Any> {
        val validSpecs = specs.filter { it.slot > 0 }
        if (validSpecs.isEmpty()) return emptyArray()
        val maxSlot = validSpecs.maxOf { it.slot }.coerceAtMost(32)
        val slotToConversion = mutableMapOf<Int, String>()
        for (spec in validSpecs) {
            if (spec.slot <= maxSlot && spec.slot !in slotToConversion) {
                slotToConversion[spec.slot] = spec.conversion
            }
        }
        val intSamples = intArrayOf(12, 5, 3, 24, 7)
        val stringSamples = arrayOf("Sample", "UranXSU", "Item", "Value")
        var intIdx = 0
        var strIdx = 0
        return Array(maxSlot) { zeroBased ->
            val slot = zeroBased + 1
            val conv = slotToConversion[slot].orEmpty()
            val lead = conv.firstOrNull()
            when (lead) {
                'd', 'o', 'x', 'X' -> intSamples[intIdx++ % intSamples.size]
                'f', 'e', 'E', 'g', 'G', 'a', 'A' -> 3.14
                'b', 'B' -> true
                'c', 'C' -> 'A'
                't', 'T' -> FIXED_SAMPLE_EPOCH_MS
                else -> stringSamples[strIdx++ % stringSamples.size]
            }
        }
    }
}
