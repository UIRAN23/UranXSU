package org.bakasu.bakasu.ui.theme.coui

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

@Immutable
data class CouiCapabilities(
    val sdkInt: Int = Build.VERSION.SDK_INT,
    val windowBackdrop: Boolean = false,
    val opaqueCanvas: Boolean = true,
    val lowRamDevice: Boolean = false,
) {
    val api31Backdrop: Boolean get() = sdkInt >= Build.VERSION_CODES.S
    val runtimeShader: Boolean get() = sdkInt >= Build.VERSION_CODES.TIRAMISU
    val floatingSurfaces: Boolean get() = sdkInt >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
    val blurSurfaces: Boolean get() = runtimeShader && opaqueCanvas
    val windowMaterial: Boolean get() = runtimeShader && windowBackdrop
    val contourGlow: Boolean get() = runtimeShader
    val conicProgress: Boolean get() = runtimeShader
    val nativeNavBar: Boolean get() = floatingSurfaces
    val fab: Boolean get() = floatingSurfaces
    val topBarButtons: Boolean get() = floatingSurfaces
    val topBarSearch: Boolean get() = floatingSurfaces
    val chipTab: Boolean get() = floatingSurfaces
    val shadows: Boolean get() = floatingSurfaces

    companion object {
        fun from(
            context: Context,
            windowBackdrop: Boolean = false,
            opaqueCanvas: Boolean = true,
        ): CouiCapabilities = CouiCapabilities(
            sdkInt = Build.VERSION.SDK_INT,
            windowBackdrop = windowBackdrop,
            opaqueCanvas = opaqueCanvas,
            lowRamDevice = context.getSystemService(ActivityManager::class.java)?.isLowRamDevice == true,
        )
    }
}

val LocalCouiCapabilities = staticCompositionLocalOf { CouiCapabilities() }
