package org.bakasu.bakasu.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.bakasu.bakasu.ui.component.coui.CouiFloatingBar
import org.bakasu.bakasu.ui.component.coui.CouiNavigationRail
import org.bakasu.bakasu.ui.screen.BottomBarDestination
import org.bakasu.bakasu.ui.theme.coui.LocalCouiBodyBackdrop
import org.bakasu.bakasu.ui.theme.coui.LocalCouiWallpaperBackdrop
import org.bakasu.bakasu.ui.util.LocalHandlePageChange
import org.bakasu.bakasu.ui.util.LocalNavigationRailPresentState
import org.bakasu.bakasu.ui.util.LocalSelectedPage
import org.bakasu.bakasu.ui.viewmodel.HomeViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun NavigationBar(
    modifier: Modifier = Modifier,
    destinations: List<BottomBarDestination>,
    isBottomBar: Boolean,
) {
    val homeViewModel = koinViewModel<HomeViewModel>()
    val uiState by homeViewModel.uiState.collectAsStateWithLifecycle()
    val superuserCount = uiState.systemInfo.superuserCount
    val moduleCount = uiState.systemInfo.moduleCount
    val showNavigationBarBadge = uiState.showNavigationBarBadge
    val page = LocalSelectedPage.current
    val handlePageChange = LocalHandlePageChange.current

    if (isBottomBar) {
        CouiFloatingBar(
            destinations = destinations,
            selectedIndex = page,
            superuserCount = superuserCount,
            moduleCount = moduleCount,
            showBadge = showNavigationBarBadge,
            onSelect = handlePageChange,
            backdrop = LocalCouiBodyBackdrop.current ?: LocalCouiWallpaperBackdrop.current,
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
        CouiNavigationRail(
            destinations = destinations,
            selectedIndex = page,
            superuserCount = superuserCount,
            moduleCount = moduleCount,
            showBadge = showNavigationBarBadge,
            onSelect = handlePageChange,
            modifier = modifier,
        )
    }
}
