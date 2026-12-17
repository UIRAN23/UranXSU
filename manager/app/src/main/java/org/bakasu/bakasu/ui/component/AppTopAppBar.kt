package org.bakasu.bakasu.ui.component

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.TopAppBarState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.itos.coui.text.CouiTextKind
import com.itos.coui.theme.CouiPresets
import com.itos.coui.theme.CouiTheme
import com.itos.coui.topappbar.TopAppBarSurface
import org.bakasu.bakasu.ui.component.coui.ManagerTopBarButton
import org.bakasu.bakasu.ui.component.coui.managerTopAppBarChromeColor
import org.bakasu.bakasu.ui.component.coui.rememberCouiTextStyle
import org.bakasu.bakasu.ui.theme.CardConfig
import org.bakasu.bakasu.ui.theme.ThemeConfig
import org.bakasu.bakasu.ui.theme.coui.LocalCouiBodyBackdrop
import org.bakasu.bakasu.ui.theme.coui.LocalManagerCouiToolbar
import org.bakasu.bakasu.ui.theme.renderBackgroundBlur
import org.bakasu.bakasu.ui.util.LocalTopBarHeightState
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun rememberCollapsedTopAppBarState(hasSubtitle: Boolean = false): TopAppBarState {
    val expandedHeight = if (hasSubtitle) {
        TopAppBarDefaults.LargeFlexibleAppBarWithSubtitleExpandedHeight
    } else {
        TopAppBarDefaults.LargeFlexibleAppBarWithoutSubtitleExpandedHeight
    }
    val collapsedOffset = with(LocalDensity.current) {
        (TopAppBarDefaults.LargeAppBarCollapsedHeight - expandedHeight).roundToPx().toFloat()
    }
    return rememberTopAppBarState(
        initialHeightOffsetLimit = collapsedOffset,
        initialHeightOffset = collapsedOffset,
    )
}

@Composable
fun TopBarIconPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    ManagerTopBarButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        onLongClick = onLongClick,
        content = content,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun AppTopAppBar(
    title: @Composable () -> Unit,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    scrollBehavior: TopAppBarScrollBehavior? = null,
    subtitle: (@Composable () -> Unit)? = null,
    containerColor: Color = appTopAppBarContainerColor(),
    belowBar: (@Composable () -> Unit)? = null,
) {
    val windowInsets = TopAppBarDefaults.windowInsets
        .union(WindowInsets.displayCutout.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
        .add(WindowInsets(left = 8.dp, right = 8.dp))
    val topBarHeightState = LocalTopBarHeightState.current
    val backdrop = LocalCouiBodyBackdrop.current
    val themeConfig: ThemeConfig = koinInject()
    val chromeColor = managerTopAppBarChromeColor()
    val titleStyle = rememberCouiTextStyle(CouiTextKind.HomeTitle)
    val collapsedTitleStyle = rememberCouiTextStyle(CouiTextKind.ItemTitle)
    val collapsedFraction = scrollBehavior?.state?.collapsedFraction ?: 0f

    val barContent: @Composable () -> Unit = {
        CompositionLocalProvider(
            LocalManagerCouiToolbar provides true,
            LocalContentColor provides CouiTheme.colorScheme.onSurface,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                LargeFlexibleTopAppBar(
                    title = {
                        ProvideTextStyle(
                            if (collapsedFraction > 0.5f) collapsedTitleStyle else titleStyle,
                            title,
                        )
                    },
                    subtitle = subtitle,
                    navigationIcon = navigationIcon,
                    actions = actions,
                    windowInsets = windowInsets,
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        scrolledContainerColor = Color.Transparent,
                        navigationIconContentColor = CouiTheme.colorScheme.onSurface,
                        titleContentColor = CouiTheme.colorScheme.onSurface,
                        actionIconContentColor = CouiTheme.colorScheme.onSurface,
                    ),
                    scrollBehavior = scrollBehavior,
                )
                belowBar?.invoke()
            }
        }
    }

    val reportHeightModifier = Modifier
        .fillMaxWidth()
        .onSizeChanged { size ->
            if (size.height > 0) {
                topBarHeightState?.intValue = size.height
            }
        }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && backdrop != null) {
        val density = LocalDensity.current
        TopAppBarSurface(
            modifier = reportHeightModifier,
            backdrop = backdrop,
            referenceBlurRadius = with(density) { themeConfig.topBarBlurRadius.coerceAtLeast(16).toFloat().toDp() },
            bottomExtension = if (belowBar != null) 8.dp else 4.dp,
            gradientSpeed = 3f,
            gradientColor = chromeColor,
        ) {
            barContent()
        }
    } else {
        val presetBg = if (CouiTheme.isDark) CouiPresets.Dark.background else CouiPresets.Light.background
        val fallbackSurface = if (themeConfig.isEnableBlurExp) {
            reportHeightModifier.renderBackgroundBlur(presetBg)
        } else {
            val resolvedBg = when {
                chromeColor != Color.Unspecified -> chromeColor
                containerColor != Color.Transparent -> containerColor
                else -> presetBg
            }
            reportHeightModifier.background(resolvedBg)
        }
        Box(fallbackSurface.padding(bottom = if (belowBar != null) 4.dp else 0.dp)) {
            barContent()
        }
    }
}

@Composable
internal fun appTopAppBarContainerColor(): Color {
    val cardConfig: CardConfig = koinInject()
    val themeConfig: ThemeConfig = koinInject()
    return if (themeConfig.isEnableBlur || themeConfig.isEnableBlurExp) {
        Color.Transparent
    } else if (cardConfig.isCustomBackgroundEnabled) {
        CouiTheme.colorScheme.background.copy(alpha = cardConfig.cardAlpha)
    } else {
        CouiTheme.colorScheme.background
    }
}
