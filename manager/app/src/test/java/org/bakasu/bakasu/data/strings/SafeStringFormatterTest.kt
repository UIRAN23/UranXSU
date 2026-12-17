package org.bakasu.bakasu.data.strings

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SafeStringFormatterTest {

    // ---- Tier 0: Empty args returned verbatim ----

    @Test
    fun tier0_emptyArgsReturnsPlainTextVerbatim() {
        assertEquals("Working", SafeStringFormatter.format("Working", Locale.US))
    }

    @Test
    fun tier0_emptyArgsAllowsUnescapedPercentVerbatim() {
        assertEquals("100% Working", SafeStringFormatter.format("100% Working", Locale.US))
        assertEquals("50% / 100% %z %1\$d", SafeStringFormatter.format("50% / 100% %z %1\$d", Locale.US))
        assertEquals("%%", SafeStringFormatter.format("%%", Locale.US))
    }

    // ---- Tier 1: Standard String.format ----

    @Test
    fun tier1_positionalArgumentsFormatCorrectly() {
        val result = SafeStringFormatter.format(
            "SuperUser: %1\$d, Modules: %2\$d",
            Locale.US,
            12,
            5,
        )
        assertEquals("SuperUser: 12, Modules: 5", result)
    }

    @Test
    fun tier1_reorderedPositionalArgumentsFormatCorrectly() {
        val result = SafeStringFormatter.format(
            "Modules: %2\$d | SU: %1\$d",
            Locale.US,
            12,
            5,
        )
        assertEquals("Modules: 5 | SU: 12", result)
    }

    @Test
    fun tier1_sequentialArgumentsAndEscapedPercent() {
        val result = SafeStringFormatter.format(
            "%s v%d (%.1f) - %d%%",
            Locale.US,
            "UranXSU",
            3,
            2.5,
            85,
        )
        assertEquals("UranXSU v3 (2.5) - 85%", result)
    }

    // ---- Tier 2: Stray '%' auto-escape ----

    @Test
    fun tier2_strayPercentBeforeValidPlaceholderIsAutoEscaped() {
        assertEquals(
            "100% Working (7)",
            SafeStringFormatter.format("100% Working (%1\$d)", Locale.US, 7),
        )
        assertEquals(
            "50% done (ok)",
            SafeStringFormatter.format("50% done (%1\$s)", Locale.US, "ok"),
        )
        assertEquals(
            "100% active (3)",
            SafeStringFormatter.format("100% active (%1\$d)", Locale.US, 3),
        )
    }

    @Test
    fun tier2_trailingPercentAndInvalidConversionAutoEscaped() {
        assertEquals(
            "Done now 50%",
            SafeStringFormatter.format("Done %s 50%", Locale.US, "now"),
        )
        assertEquals(
            "%z value=ok",
            SafeStringFormatter.format("%z value=%1\$s", Locale.US, "ok"),
        )
        assertEquals(
            "%X",
            SafeStringFormatter.format("%%%s", Locale.US, "X"),
        )
        assertEquals(
            "%0\$s and ok",
            SafeStringFormatter.format("%0\$s and %1\$s", Locale.US, "ok"),
        )
    }

    // ---- Tier 3: Safe token replacement (type mismatch / out-of-range / missing args) ----

    @Test
    fun tier3_typeMismatchFallsBackPerTokenWithoutThrowing() {
        val result = SafeStringFormatter.format(
            "Count: %1\$d, Name: %2\$d",
            Locale.US,
            5,
            "UranXSU",
        )
        assertEquals("Count: 5, Name: UranXSU", result)
    }

    @Test
    fun tier3_outOfRangePositionalPlaceholderPreservedSafely() {
        val result = SafeStringFormatter.format(
            "First: %1\$s, Extra: %9\$s",
            Locale.US,
            "Alpha",
        )
        assertEquals("First: Alpha, Extra: %9\$s", result)
    }

    @Test
    fun tier3_tooManySequentialSpecifiersHandledSafely() {
        val result = SafeStringFormatter.format(
            "%s - %s - %s",
            Locale.US,
            "OnlyOne",
        )
        assertEquals("OnlyOne - %s - %s", result)
    }

    @Test
    fun tier3_relativeFlagWithoutPriorArgHandledSafely() {
        val result = SafeStringFormatter.format(
            "%<s %s",
            Locale.US,
            "Hello",
        )
        assertEquals("%<s Hello", result)
    }

    @Test
    fun tier3_invalidFlagsAndEscapedPercentInFallback() {
        assertEquals(
            "hi 3",
            SafeStringFormatter.format("%+s %d", Locale.US, "hi", 3),
        )
        assertEquals(
            "100% of bad and %9\$s",
            SafeStringFormatter.format("100%% of %1\$d and %9\$s", Locale.US, "bad"),
        )
        assertEquals(
            "100% of bad",
            SafeStringFormatter.format("100% of %1\$d", Locale.US, "bad"),
        )
    }

    // ---- Tier 4 / Adversarial resilience ----

    @Test
    fun tier4_adversarialTemplatesNeverThrow() {
        val hostileTemplates = listOf(
            "%",
            "%%%",
            "%999999999999\$s",
            "%1\$.999999999f",
            "%t",
            "%tz",
            "%1\$",
            "%-",
            "%0\$d",
            "%<d",
            "%1\$d %2\$f %3\$c %4\$tY",
        )
        for (template in hostileTemplates) {
            val formatted = SafeStringFormatter.format(template, Locale.US, "text", "notFloat")
            assertTrue("Expected non-null result for '$template'", formatted.isNotEmpty())
        }
    }

    // ---- Placeholder extraction & compatibility inspection ----

    @Test
    fun extractPlaceholdersSkipsEscapedPercentAndNewline() {
        val extracted = SafeStringFormatter.extractPlaceholders(
            "100%% done%nSuperUser: %1\$d, Modules: %2\$d (%s)",
        )
        assertEquals(listOf("%1\$d", "%2\$d", "%s"), extracted)
    }

    @Test
    fun inspectFormatCompatibilityDetectsCompatibleAndIncompatibleTemplates() {
        val plainReport = SafeStringFormatter.inspectFormatCompatibility(
            defaultTemplate = "Working",
            customTemplate = "100% Active",
            locale = Locale.US,
        )
        assertTrue(plainReport.isCompatible)
        assertEquals("100% Active", plainReport.previewText)

        val okReorder = SafeStringFormatter.inspectFormatCompatibility(
            defaultTemplate = "SuperUser: %1\$d, Modules: %2\$d",
            customTemplate = "Mods %2\$d · SU %1\$d",
            locale = Locale.US,
        )
        assertTrue(okReorder.isCompatible)
        assertEquals("Mods 5 · SU 12", okReorder.previewText)

        val missing = SafeStringFormatter.inspectFormatCompatibility(
            defaultTemplate = "SuperUser: %1\$d, Modules: %2\$d",
            customTemplate = "SU: %1\$d",
            locale = Locale.US,
        )
        assertFalse(missing.isCompatible)
        assertEquals(listOf("%2\$d"), missing.missingPlaceholders)

        val extra = SafeStringFormatter.inspectFormatCompatibility(
            defaultTemplate = "Version %1\$s",
            customTemplate = "Version %1\$s (%3\$s)",
            locale = Locale.US,
        )
        assertFalse(extra.isCompatible)
        assertEquals(listOf("%3\$s"), extra.extraPlaceholders)

        val strayPercent = SafeStringFormatter.inspectFormatCompatibility(
            defaultTemplate = "Progress: %1\$d%%",
            customTemplate = "Progress: %1\$d%",
            locale = Locale.US,
        )
        assertFalse(strayPercent.isCompatible)
        assertTrue(strayPercent.hasInvalidSyntax)
        assertEquals("Progress: 12%", strayPercent.previewText)

        val typeMismatch = SafeStringFormatter.inspectFormatCompatibility(
            defaultTemplate = "App: %1\$s",
            customTemplate = "App: %1\$d",
            locale = Locale.US,
        )
        assertFalse(typeMismatch.isCompatible)
        assertTrue(typeMismatch.hasTypeMismatch)
        assertEquals("App: Sample", typeMismatch.previewText)
    }
}
