package org.bakasu.bakasu.ui.theme.coui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.theme.CouiColorScheme
import com.itos.coui.theme.CouiPresets

val CouiShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/**
 * Material 3 mirror of COUI's preset palette so icons, badges, and any Material helpers
 * share identical ColorOS surface and accent colors with zero visual mismatch.
 */
fun nativeCouiColorScheme(
    dark: Boolean,
    amoled: Boolean = false,
): ColorScheme {
    val colors = if (dark) CouiPresets.Dark else CouiPresets.Light
    val inverse = if (dark) CouiPresets.Light else CouiPresets.Dark
    val card = colors.card.compositeOver(colors.background)
    val accentContainer = colors.accent.copy(alpha = 0.12f).compositeOver(card)
    val base = if (dark) darkColorScheme() else lightColorScheme()
    val errorColor = CouiDialogDefaults.colors(dark).destructive
    val scheme = base.withCouiSurfaces(dark, amoled).copy(
        primary = colors.accentOnSurface,
        onPrimary = colors.onAccent,
        primaryContainer = accentContainer,
        onPrimaryContainer = colors.onSurface,
        inversePrimary = inverse.accentOnSurface,
        secondary = colors.onSurfaceVariant,
        onSecondary = colors.surface,
        tertiary = colors.accentOnSurface,
        onTertiary = colors.onAccent,
        tertiaryContainer = accentContainer,
        onTertiaryContainer = colors.onSurface,
        primaryFixed = accentContainer,
        primaryFixedDim = colors.accent,
        onPrimaryFixed = colors.onSurface,
        onPrimaryFixedVariant = colors.onSurfaceVariant,
        secondaryFixed = colors.container,
        secondaryFixedDim = card,
        onSecondaryFixed = colors.onSurface,
        onSecondaryFixedVariant = colors.onSurfaceVariant,
        tertiaryFixed = accentContainer,
        tertiaryFixedDim = colors.accent,
        onTertiaryFixed = colors.onSurface,
        onTertiaryFixedVariant = colors.onSurfaceVariant,
        error = errorColor,
        onError = Color.White,
        errorContainer = errorColor.copy(alpha = 0.12f).compositeOver(card),
        onErrorContainer = errorColor,
    )
    if (!dark || !amoled) return scheme
    return scheme.copy(
        background = Color.Black,
        onBackground = colors.onSurface,
        surface = colors.surface,
        surfaceDim = Color.Black,
        surfaceContainerLowest = Color.Black,
        surfaceContainerLow = card,
        surfaceContainer = card,
    )
}

fun ColorScheme.withCouiSurfaces(
    dark: Boolean,
    amoled: Boolean = false,
): ColorScheme {
    val colors = if (dark) CouiPresets.Dark else CouiPresets.Light
    val inverse = if (dark) CouiPresets.Light else CouiPresets.Dark
    val card = colors.card.compositeOver(colors.background)
    val errorColor = CouiDialogDefaults.colors(dark).destructive
    return copy(
        secondaryContainer = colors.container,
        onSecondaryContainer = colors.onSurface,
        background = if (dark && amoled) Color.Black else colors.background,
        onBackground = colors.onSurface,
        surface = colors.surface,
        onSurface = colors.onSurface,
        surfaceVariant = colors.container,
        onSurfaceVariant = colors.onSurfaceVariant,
        surfaceTint = Color.Transparent,
        inverseSurface = inverse.surface,
        inverseOnSurface = inverse.onSurface,
        error = errorColor,
        onError = Color.White,
        errorContainer = errorColor.copy(alpha = 0.12f).compositeOver(card),
        onErrorContainer = errorColor,
        outline = colors.onSurfaceVariant,
        outlineVariant = colors.outlineVariant,
        surfaceDim = if (dark && amoled) Color.Black else colors.background,
        surfaceBright = card,
        surfaceContainerLowest = if (dark && amoled) Color.Black else colors.background,
        surfaceContainerLow = card,
        surfaceContainer = card,
        surfaceContainerHigh = colors.surface,
        surfaceContainerHighest = colors.container,
    )
}

fun couiCardBaseColor(
    scheme: ColorScheme,
    dark: Boolean,
    amoled: Boolean = false,
): Color = when {
    amoled -> Color.White.copy(alpha = 0.06f).compositeOver(scheme.background)
    dark -> scheme.surfaceContainerHigh
    else -> scheme.surfaceContainer
}

fun uranCouiColorScheme(
    scheme: ColorScheme,
    accentScheme: ColorScheme = scheme,
    customBackgroundActive: Boolean,
    cardAlpha: Float,
    blurExpEnabled: Boolean,
    dark: Boolean,
    amoled: Boolean = false,
): CouiColorScheme {
    val preset = if (dark) CouiPresets.Dark else CouiPresets.Light
    val baseCard = couiCardBaseColor(scheme, dark, amoled)
    val overlaySurface = preset.surface.copy(alpha = if (customBackgroundActive) 0.95f else 1f)
    val raisedAlpha = (cardAlpha + 0.12f).coerceIn(0.18f, 1f)
    val cardFill = when {
        customBackgroundActive && blurExpEnabled -> Color.Transparent
        customBackgroundActive -> baseCard.copy(alpha = cardAlpha)
        else -> baseCard
    }
    return CouiColorScheme(
        accent = accentScheme.primary,
        onAccent = accentScheme.onPrimary,
        surface = overlaySurface,
        container = if (customBackgroundActive) {
            preset.container.copy(alpha = raisedAlpha)
        } else {
            preset.container
        },
        onSurface = scheme.onSurface,
        onSurfaceVariant = scheme.onSurfaceVariant,
        outlineVariant = preset.outlineVariant,
        accentOnSurface = accentScheme.primary,
        menuSurface = overlaySurface,
        checkboxAccent = accentScheme.primary,
        menuCheckboxAccent = accentScheme.primary,
        background = if (customBackgroundActive) Color.Transparent else scheme.background,
        card = cardFill,
        controlAccentOverride = accentScheme.primary,
    )
}

fun contrastRatio(foregroundArgb: Int, backgroundArgb: Int): Double = ColorUtils.calculateContrast(foregroundArgb, backgroundArgb)
