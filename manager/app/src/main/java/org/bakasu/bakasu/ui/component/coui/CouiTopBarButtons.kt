package org.bakasu.bakasu.ui.component.coui

import android.os.Build
import android.util.Log
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.itos.coui.backdrop.CouiBackdrop
import com.itos.coui.backdrop.couiBackdrop
import com.itos.coui.backdrop.rememberCouiBackdrop
import com.itos.coui.effect.CouiFloatingRenderer
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.theme.CouiPresets
import com.itos.coui.theme.CouiTheme
import com.itos.coui.topappbar.CouiTopAppBarButtonDefaults
import com.itos.coui.topappbar.TopAppBarButton
import kotlinx.coroutines.withTimeoutOrNull
import org.bakasu.bakasu.R
import org.bakasu.bakasu.ui.theme.CardConfig
import org.bakasu.bakasu.ui.theme.ThemeConfig
import org.bakasu.bakasu.ui.theme.coui.LocalCouiWallpaperBackdrop
import org.bakasu.bakasu.ui.theme.coui.LocalManagerCouiToolbar
import org.bakasu.bakasu.ui.theme.renderBackgroundBlur
import org.koin.compose.koinInject

internal val ManagerTopBarIconSize = 22.dp

@Composable
fun ManagerTopBarButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    ManagerOpticalCircleButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        onLongClick = onLongClick,
        backdrop = null,
        content = content,
    )
}

@Composable
fun ManagerDownloadButton(
    onClick: () -> Unit,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        ManagerCircleButton(onClick = onClick, enabled = enabled, content = content)
        return
    }
    val wallpaper = LocalCouiWallpaperBackdrop.current
    val colors = CouiTheme.colorScheme
    val backdrop = rememberCouiBackdrop(parent = wallpaper)
    Box(contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .couiBackdrop(backdrop)
                .background(colors.card),
        )
        ManagerOpticalCircleButton(
            onClick = onClick,
            modifier = Modifier,
            enabled = enabled,
            onLongClick = null,
            backdrop = backdrop,
            content = content,
        )
    }
}

@Composable
private fun ManagerOpticalCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean,
    onLongClick: (() -> Unit)?,
    backdrop: CouiBackdrop?,
    content: @Composable () -> Unit,
) {
    val cardConfig: CardConfig = koinInject()
    val themeConfig: ThemeConfig = koinInject()
    val customBgActive = cardConfig.isCustomBackgroundEnabled && themeConfig.customBackgroundUri != null

    if (
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
        (backdrop != null || LocalManagerCouiToolbar.current)
    ) {
        val renderer = remember {
            runCatching { CouiFloatingRenderer.standalone() }.getOrElse { error ->
                Log.w("ManagerTopBarButton", "Unable to initialize the COUI toolbar renderer", error)
                null
            }
        }
        if (renderer != null) {
            val style = CouiTopAppBarButtonDefaults.style(CouiTheme.isDark)
            val raisedOpacity = if (customBgActive) {
                (cardConfig.cardAlpha + 0.12f).coerceIn(0.25f, 1f)
            } else {
                null
            }
            val opticalStyle = if (raisedOpacity == null) {
                style
            } else {
                style.copy(
                    material = { capsule ->
                        val material = style.material(capsule)
                        material.copy(
                            firstColor = material.firstColor.copy(alpha = material.firstColor.alpha * raisedOpacity),
                            secondColor = material.secondColor.copy(alpha = material.secondColor.alpha * raisedOpacity),
                        )
                    },
                )
            }
            val opticalModifier = modifier.then(
                if (onLongClick == null) Modifier else Modifier.longPressObserver(enabled, onLongClick),
            )
            val icon: @Composable () -> Unit = {
                Box(Modifier.size(ManagerTopBarIconSize), contentAlignment = Alignment.Center) {
                    content()
                }
            }
            if (backdrop == null) {
                TopAppBarButton(
                    modifier = opticalModifier,
                    onClick = onClick,
                    enabled = enabled,
                    renderer = renderer,
                    style = opticalStyle,
                ) {
                    icon()
                }
            } else {
                TopAppBarButton(
                    modifier = opticalModifier,
                    onClick = onClick,
                    enabled = enabled,
                    backdrop = backdrop,
                    renderer = renderer,
                    style = opticalStyle,
                ) {
                    icon()
                }
            }
            return
        }
    }

    ManagerCircleButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        onLongClick = onLongClick,
        content = content,
    )
}

private fun Modifier.longPressObserver(
    enabled: Boolean,
    onLongClick: () -> Unit,
): Modifier = if (!enabled) {
    this
} else {
    pointerInput(enabled, onLongClick) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val released = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull true
                    if (!change.pressed) return@withTimeoutOrNull true
                    if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                        return@withTimeoutOrNull true
                    }
                }
                @Suppress("UNREACHABLE_CODE")
                true
            }
            if (released == null) onLongClick()
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ManagerCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val theme = CouiTheme.colorScheme
    val themeConfig: ThemeConfig = koinInject()
    val defaultPreset = if (CouiTheme.isDark) CouiPresets.Dark else CouiPresets.Light
    val clickModifier = if (onLongClick == null) {
        Modifier.clickable(source, null, enabled, role = Role.Button, onClick = onClick)
    } else {
        Modifier.combinedClickable(
            interactionSource = source,
            indication = null,
            enabled = enabled,
            role = Role.Button,
            onClick = onClick,
            onLongClick = onLongClick,
        )
    }
    val circleSurface = if (themeConfig.isEnableBlurExp) {
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .renderBackgroundBlur(defaultPreset.container)
    } else {
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(theme.container)
    }
    Box(
        modifier = modifier
            .size(48.dp)
            .then(clickModifier),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = circleSurface.couiButtonFeedback(interactionSource = source, enabled = enabled),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(
                LocalContentColor provides if (enabled) theme.onSurface else theme.onSurface.copy(alpha = 0.38f),
            ) {
                Box(
                    Modifier.size(ManagerTopBarIconSize),
                    contentAlignment = Alignment.Center,
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
fun TopBarBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    ManagerTopBarButton(onClick = onClick, modifier = modifier) {
        Icon(painterResource(R.drawable.manager_coui_back), contentDescription)
    }
}
