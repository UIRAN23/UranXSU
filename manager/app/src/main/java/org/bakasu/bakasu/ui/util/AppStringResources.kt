package org.bakasu.bakasu.ui.util

import android.content.Context
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalContext
import org.bakasu.bakasu.data.customization.CustomStringsRepository

@Composable
@ReadOnlyComposable
fun appStringResource(@StringRes id: Int): String {
    val overrides = LocalCustomStrings.current
    val context = LocalContext.current
    return CustomStringsRepository.resolveString(context, id, overrides)
}

@Composable
@ReadOnlyComposable
fun appStringResource(@StringRes id: Int, vararg formatArgs: Any): String {
    val overrides = LocalCustomStrings.current
    val context = LocalContext.current
    return CustomStringsRepository.resolveString(context, id, overrides, *formatArgs)
}

@Composable
@ReadOnlyComposable
fun appPluralStringResource(@PluralsRes id: Int, count: Int, vararg formatArgs: Any): String {
    val overrides = LocalCustomStrings.current
    val context = LocalContext.current
    return CustomStringsRepository.resolvePlural(context, id, count, overrides, *formatArgs)
}

fun Context.appString(@StringRes id: Int): String = CustomStringsRepository.resolveString(this, id)

fun Context.appString(@StringRes id: Int, vararg formatArgs: Any): String = CustomStringsRepository.resolveString(this, id, CustomStringsRepository.currentOverrides, *formatArgs)
