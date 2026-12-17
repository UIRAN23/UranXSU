package org.bakasu.bakasu.ui.theme.coui

import androidx.compose.runtime.staticCompositionLocalOf
import com.itos.coui.backdrop.CouiBackdrop

val LocalCouiWallpaperBackdrop = staticCompositionLocalOf<CouiBackdrop?> { null }

val LocalCouiBodyBackdrop = staticCompositionLocalOf<CouiBackdrop?> { null }

val LocalManagerCouiToolbar = staticCompositionLocalOf { false }
