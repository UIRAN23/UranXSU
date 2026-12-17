package org.bakasu.bakasu.ui.component

import android.annotation.SuppressLint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.WideNavigationRail
import androidx.compose.material3.WideNavigationRailColors
import androidx.compose.material3.WideNavigationRailDefaults
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.backdrop.CouiBackdrop
import com.itos.coui.theme.CouiTheme
import org.bakasu.bakasu.data.customization.CustomizationRepository
import org.bakasu.bakasu.ui.component.bottombar.coui.CouiBadgeTone
import org.bakasu.bakasu.ui.component.bottombar.coui.CouiFixedBar
import org.bakasu.bakasu.ui.component.bottombar.coui.CouiFloatingBar
import org.bakasu.bakasu.ui.component.bottombar.coui.CouiNavBadgeData
import org.bakasu.bakasu.ui.screen.BottomBarDestination
import org.bakasu.bakasu.ui.theme.BottomBarStyle
import org.bakasu.bakasu.ui.theme.ThemeConfig
import org.bakasu.bakasu.ui.theme.blurEffect
import org.bakasu.bakasu.ui.theme.renderBackgroundBlur
import org.bakasu.bakasu.ui.util.LocalHandlePageChange
import org.bakasu.bakasu.ui.util.LocalNavigationRailPresentState
import org.bakasu.bakasu.ui.util.LocalSelectedPage
import org.bakasu.bakasu.ui.util.appStringResource
import org.bakasu.bakasu.ui.viewmodel.HomeViewModel
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@SuppressLint("ContextCastToActivity")
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NavigationBar(
    destinations: List<BottomBarDestination>,
    isBottomBar: Boolean,
    modifier: Modifier = Modifier,
    couiBackdrop: CouiBackdrop? = null,
) {
    val themeConfig: ThemeConfig = koinInject()
    val customizationRepository: CustomizationRepository = koinInject()
    val customization by customizationRepository.state.collectAsStateWithLifecycle()
    val homeViewModel = koinViewModel<HomeViewModel>()
    val uiState by homeViewModel.uiState.collectAsStateWithLifecycle()
    val superuserCount = uiState.systemInfo.superuserCount
    val moduleCount = uiState.systemInfo.moduleCount
    val showNavigationBarBadge = uiState.showNavigationBarBadge
    val page = LocalSelectedPage.current
    val handlePageChange = LocalHandlePageChange.current

    val badgeForDestination: (BottomBarDestination) -> CouiNavBadgeData? = { destination ->
        if (!showNavigationBarBadge) {
            null
        } else {
            when (destination) {
                BottomBarDestination.SuperUser ->
                    superuserCount.takeIf { it > 0 }?.let { CouiNavBadgeData(it, CouiBadgeTone.Accent) }

                BottomBarDestination.Module ->
                    moduleCount.takeIf { it > 0 }?.let { CouiNavBadgeData(it, CouiBadgeTone.Accent) }

                else -> null
            }
        }
    }

    if (isBottomBar && themeConfig.bottomBarStyle == BottomBarStyle.FLOATING) {
        CouiFloatingBar(
            destinations = destinations,
            selectedIndex = page,
            onSelect = handlePageChange,
            badgeFor = badgeForDestination,
            showLabels = customization.showNavBarLabels,
            backdrop = couiBackdrop,
            modifier = modifier,
        )
    } else if (isBottomBar) {
        CouiFixedBar(
            destinations = destinations,
            selectedIndex = page,
            onSelect = handlePageChange,
            badgeFor = badgeForDestination,
            showLabels = customization.showNavBarLabels,
            modifier = modifier,
        )
    } else {
        val navigationRailPresentState = LocalNavigationRailPresentState.current
        DisposableEffect(navigationRailPresentState) {
            navigationRailPresentState?.value = true
            onDispose {
                navigationRailPresentState?.value = false
            }
        }
        val railFill = CouiTheme.colorScheme.card
        Box(
            modifier = modifier
                .then(
                    when {
                        themeConfig.isEnableBlurExp -> Modifier.renderBackgroundBlur(railFill)

                        themeConfig.isEnableBlur -> Modifier.blurEffect(
                            compensateHorizontalOverscroll = false,
                            compensateVerticalOverscroll = false,
                            useFixedSurfaceBoundsForOverscroll = false,
                        )

                        else -> Modifier.background(railFill)
                    },
                )
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Start),
                ),
        ) {
            WideNavigationRail(
                colors = WideNavigationRailColors(
                    containerColor = Color.Transparent,
                    contentColor = CouiTheme.colorScheme.onSurface,
                    modalContainerColor = WideNavigationRailDefaults.colors().modalContainerColor,
                    modalScrimColor = WideNavigationRailDefaults.colors().modalScrimColor,
                    modalContentColor = WideNavigationRailDefaults.colors().modalContentColor,
                ),
            ) {
                destinations.forEachIndexed { index, destination ->
                    NavigationRailItem(
                        isSelected = index == page,
                        destination = destination,
                        onClick = { handlePageChange(index) },
                        superuserCount = superuserCount,
                        moduleCount = moduleCount,
                        showNavigationBarBadge = showNavigationBarBadge,
                    )
                }
            }
        }
    }
}

@Composable
private fun NavigationRailItem(
    isSelected: Boolean,
    destination: BottomBarDestination,
    onClick: () -> Unit,
    superuserCount: Int,
    moduleCount: Int,
    showNavigationBarBadge: Boolean,
) {
    WideNavigationRailItem(
        railExpanded = false,
        selected = isSelected,
        onClick = onClick,
        icon = {
            BadgedBox(
                badge = {
                    DestinationBadge(
                        dest = destination,
                        superUser = superuserCount,
                        module = moduleCount,
                        show = showNavigationBarBadge,
                    )
                },
            ) {
                if (isSelected) {
                    Icon(destination.iconSelected, appStringResource(destination.label))
                } else {
                    Icon(destination.iconNotSelected, appStringResource(destination.label))
                }
            }
        },
        label = {
            Text(
                appStringResource(destination.label),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Visible,
            )
        },
    )
}

@Composable
private fun DestinationBadge(
    dest: BottomBarDestination,
    superUser: Int,
    module: Int,
    show: Boolean,
) {
    val count = when (dest) {
        BottomBarDestination.SuperUser -> superUser
        BottomBarDestination.Module -> module
        else -> 0
    }

    AnimatedVisibility(
        visible = count > 0 && show,
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        Badge(
            containerColor = CouiTheme.colorScheme.accent,
            contentColor = CouiTheme.colorScheme.onAccent,
        ) {
            Text(count.toString())
        }
    }
}
