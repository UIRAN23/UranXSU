package org.bakasu.bakasu.ui.screen.main

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.twotone.Article
import androidx.compose.material.icons.twotone.ChevronRight
import androidx.compose.material.icons.twotone.MoreVert
import androidx.compose.material.icons.twotone.Search
import androidx.compose.material.icons.twotone.SearchOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.button.CouiButtonDefaults
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.layout.Divider as CouiDivider
import com.itos.coui.menu.CouiMenuItem
import com.itos.coui.theme.CouiTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.bakasu.bakasu.R
import org.bakasu.bakasu.domain.model.AllowlistOperationResult
import org.bakasu.bakasu.domain.model.InstalledAppGroup
import org.bakasu.bakasu.domain.model.SuperUserLoadFailure
import org.bakasu.bakasu.ui.component.ConfirmResult
import org.bakasu.bakasu.ui.component.PackageIcon
import org.bakasu.bakasu.ui.component.WarningCard
import org.bakasu.bakasu.ui.component.coui.CouiSegmentedItem
import org.bakasu.bakasu.ui.component.coui.CouiSegmentedListItem
import org.bakasu.bakasu.ui.component.coui.CouiSnackBarHost
import org.bakasu.bakasu.ui.component.coui.ExpressiveScaffold
import org.bakasu.bakasu.ui.component.coui.ManagerActionButton
import org.bakasu.bakasu.ui.component.coui.ManagerEmptyState
import org.bakasu.bakasu.ui.component.coui.ManagerTopBarButton
import org.bakasu.bakasu.ui.component.coui.ManagerTopBarMenu
import org.bakasu.bakasu.ui.component.coui.ManagerTopBarScrollBehavior
import org.bakasu.bakasu.ui.component.coui.SearchAppBar
import org.bakasu.bakasu.ui.component.coui.rememberManagerOverscrollEffect
import org.bakasu.bakasu.ui.component.coui.rememberManagerTopBarScrollBehavior
import org.bakasu.bakasu.ui.component.coui.withoutTopPadding
import org.bakasu.bakasu.ui.component.rememberConfirmDialog
import org.bakasu.bakasu.ui.navigation.LocalNavigator
import org.bakasu.bakasu.ui.navigation.Route
import org.bakasu.bakasu.ui.screen.LabelText
import org.bakasu.bakasu.ui.theme.ScreenEdgePadding
import org.bakasu.bakasu.ui.util.LocalPagerPage
import org.bakasu.bakasu.ui.util.LocalPagerState
import org.bakasu.bakasu.ui.util.LocalSnackbarHost
import org.bakasu.bakasu.ui.util.appString
import org.bakasu.bakasu.ui.util.appStringResource
import org.bakasu.bakasu.ui.util.showReplacingSnackbar
import org.bakasu.bakasu.ui.viewmodel.SortType
import org.bakasu.bakasu.ui.viewmodel.SuperUserUiAction
import org.bakasu.bakasu.ui.viewmodel.SuperUserUiEvent
import org.bakasu.bakasu.ui.viewmodel.SuperUserUiState
import org.bakasu.bakasu.ui.viewmodel.SuperUserViewModel
import org.koin.compose.viewmodel.koinViewModel

private val SuperUserDividerStartIndent = 80.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuperUserPage(bottomPadding: Dp) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val viewModel = koinViewModel<SuperUserViewModel>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val pagerPage = LocalPagerPage.current
    val isPageVisible = pagerPage == null || LocalPagerState.current.currentPage == pagerPage
    val scope = rememberCoroutineScope()
    val scrollBehavior = rememberManagerTopBarScrollBehavior(sharedSearchSurface = true)
    val listState = rememberLazyListState()
    val searchListState = rememberLazyListState()
    val navigator = LocalNavigator.current
    val snackBarHostState = LocalSnackbarHost.current
    var showDropdown by remember { mutableStateOf(false) }

    val restoreConfirmDialog = rememberConfirmDialog()
    val restoreConfirmTitle = appStringResource(R.string.allowlist_restore_confirm_title)
    val restoreConfirmMessage = appStringResource(R.string.allowlist_restore_confirm_message)
    val confirmText = appStringResource(android.R.string.ok)
    val cancelText = appStringResource(android.R.string.cancel)

    LaunchedEffect(viewModel, snackBarHostState, context) {
        viewModel.events.collectLatest { event ->
            when (event) {
                is SuperUserUiEvent.AllowlistOperationFinished -> {
                    val successMessage = if (event.restore) {
                        R.string.allowlist_restore_success
                    } else {
                        R.string.allowlist_backup_success
                    }
                    val failureMessage = if (event.restore) {
                        R.string.allowlist_restore_failed
                    } else {
                        R.string.allowlist_backup_failed
                    }
                    snackBarHostState.showReplacingSnackbar(
                        message = context.allowlistOperationMessage(
                            result = event.result,
                            successMessage = successMessage,
                            failureMessage = failureMessage,
                        ),
                    )
                }
            }
        }
    }

    val backupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri ->
        if (uri != null) {
            viewModel.dispatch(SuperUserUiAction.BackupAllowlist(uri.toString()))
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val confirmed = restoreConfirmDialog.awaitConfirm(
                    title = restoreConfirmTitle,
                    content = restoreConfirmMessage,
                    confirm = confirmText,
                    dismiss = cancelText,
                )
                if (confirmed != ConfirmResult.Confirmed) return@launch

                viewModel.dispatch(SuperUserUiAction.RestoreAllowlist(uri.toString()))
            }
        }
    }

    LaunchedEffect(navigator) {
        if (uiState.search.isNotEmpty()) {
            viewModel.dispatch(SuperUserUiAction.Search(""))
        }
    }

    LaunchedEffect(isPageVisible) {
        if (isPageVisible) viewModel.dispatch(SuperUserUiAction.LoadInitialData)
    }

    val searchPlaceholder = appStringResource(R.string.search_apps)
    val superuserTitle = appStringResource(R.string.superuser)
    val recentlyInstalledApps = remember(uiState.appGroupList) {
        uiState.appGroupList.filter { it.isRecentlyInstalled }
    }

    ExpressiveScaffold(
        topBar = {
            SearchAppBar(
                title = superuserTitle,
                searchText = uiState.search,
                onSearchTextChange = { viewModel.dispatch(SuperUserUiAction.Search(it)) },
                onClearClick = { viewModel.dispatch(SuperUserUiAction.Search("")) },
                searchPlaceholder = searchPlaceholder,
                actions = {
                    ManagerTopBarButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                            navigator.push(Route.Sulog)
                        },
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.TwoTone.Article,
                            contentDescription = appStringResource(R.string.sulog),
                        )
                    }

                    val sortItems = SortType.entries.map { sortType ->
                        CouiMenuItem(
                            value = {
                                viewModel.dispatch(SuperUserUiAction.SetSort(sortType))
                            },
                            text = appStringResource(sortType.displayNameRes),
                            checked = uiState.currentSortType == sortType,
                        )
                    }
                    val trailingItems = listOf(
                        CouiMenuItem(
                            value = {
                                viewModel.dispatch(SuperUserUiAction.SetReverseOrder(!uiState.reverseOrder))
                            },
                            text = appStringResource(R.string.reverse_order),
                            checked = uiState.reverseOrder,
                        ),
                        CouiMenuItem(
                            value = {
                                viewModel.dispatch(SuperUserUiAction.SetShowSystemApps(!uiState.showSystemApps))
                            },
                            text = appStringResource(R.string.show_system_apps),
                            checked = uiState.showSystemApps,
                        ),
                        CouiMenuItem(
                            value = {
                                backupLauncher.launch(createAllowlistBackupFileName())
                            },
                            text = appStringResource(R.string.backup_allowlist),
                        ),
                        CouiMenuItem(
                            value = {
                                restoreLauncher.launch(arrayOf("application/octet-stream"))
                            },
                            text = appStringResource(R.string.restore_allowlist),
                        ),
                    )
                    ManagerTopBarMenu(
                        expanded = showDropdown,
                        onExpandedChange = { showDropdown = it },
                        items = sortItems,
                        trailingGroup = trailingItems,
                        onItemClick = { action ->
                            haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                            action()
                            showDropdown = false
                        },
                    ) {
                        Icon(
                            imageVector = Icons.TwoTone.MoreVert,
                            contentDescription = appStringResource(R.string.settings),
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
                isContentScrolled = { listState.canScrollBackward },
                defaultContent = { topPadding, overlayBottomPadding, closeSearch ->
                    LazyColumn(
                        state = searchListState,
                        modifier = Modifier.fillMaxSize(),
                        overscrollEffect = rememberManagerOverscrollEffect(),
                        contentPadding = PaddingValues(
                            start = ScreenEdgePadding,
                            end = ScreenEdgePadding,
                            top = topPadding,
                            bottom = 16.dp + overlayBottomPadding,
                        ),
                    ) {
                        if (recentlyInstalledApps.isEmpty()) {
                            item {
                                ManagerEmptyState(
                                    icon = Icons.TwoTone.Search,
                                    title = searchPlaceholder,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 48.dp),
                                )
                            }
                        } else {
                            itemsIndexed(
                                items = recentlyInstalledApps,
                                key = { _, appGroup -> "${appGroup.uid}-${appGroup.profileKey}" },
                            ) { index, appGroup ->
                                CouiSegmentedItem(index = index, count = recentlyInstalledApps.size) {
                                    if (index > 0) CouiDivider(startIndent = SuperUserDividerStartIndent)
                                    AppGroupItem(
                                        appGroup = appGroup,
                                        isManager = appGroup.uid in uiState.managerUids,
                                    ) {
                                        closeSearch()
                                        navigator.push(Route.AppProfile(appGroup.uid, appGroup.profileKey))
                                    }
                                }
                            }
                        }
                    }
                },
                searchContent = { topPadding, overlayBottomPadding, closeSearch ->
                    LazyColumn(
                        state = searchListState,
                        modifier = Modifier.fillMaxSize(),
                        overscrollEffect = rememberManagerOverscrollEffect(),
                        contentPadding = PaddingValues(
                            start = ScreenEdgePadding,
                            end = ScreenEdgePadding,
                            top = topPadding,
                            bottom = 16.dp + overlayBottomPadding,
                        ),
                    ) {
                        if (uiState.appGroupList.isEmpty()) {
                            item {
                                ManagerEmptyState(
                                    icon = Icons.TwoTone.SearchOff,
                                    title = appStringResource(R.string.no_apps_found),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 48.dp),
                                )
                            }
                        } else {
                            itemsIndexed(
                                items = uiState.appGroupList,
                                key = { _, appGroup -> "${appGroup.uid}-${appGroup.profileKey}" },
                            ) { index, appGroup ->
                                CouiSegmentedItem(index = index, count = uiState.appGroupList.size) {
                                    if (index > 0) CouiDivider(startIndent = SuperUserDividerStartIndent)
                                    AppGroupItem(
                                        appGroup = appGroup,
                                        isManager = appGroup.uid in uiState.managerUids,
                                    ) {
                                        closeSearch()
                                        navigator.push(Route.AppProfile(appGroup.uid, appGroup.profileKey))
                                    }
                                }
                            }
                        }
                    }
                },
            )
        },
        snackbarHost = {
            CouiSnackBarHost(
                modifier = Modifier.padding(bottom = bottomPadding),
                hostState = snackBarHostState,
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        topBarScrollBehavior = scrollBehavior,
    ) { innerPadding ->
        val layoutDirection = LocalLayoutDirection.current
        val horizontalModifier = Modifier.padding(
            start = innerPadding.calculateStartPadding(layoutDirection),
            end = innerPadding.calculateEndPadding(layoutDirection),
        )
        SuperUserContent(
            modifier = horizontalModifier,
            topBarHeight = innerPadding.calculateTopPadding(),
            viewModel = viewModel,
            uiState = uiState,
            listState = listState,
            scrollBehavior = scrollBehavior,
            bottomPadding = bottomPadding + innerPadding.calculateBottomPadding(),
            withoutTopModifier = Modifier.padding(innerPadding.withoutTopPadding()),
        )
    }
}

private fun Context.allowlistOperationMessage(
    result: AllowlistOperationResult,
    successMessage: Int,
    failureMessage: Int,
): String = when (result) {
    AllowlistOperationResult.Success ->
        appString(successMessage)

    AllowlistOperationResult.InvalidFile ->
        appString(failureMessage, appString(R.string.unknown_file))

    AllowlistOperationResult.UnsupportedVersion ->
        appString(failureMessage, appString(R.string.home_unsupported))

    is AllowlistOperationResult.ProfileUpdateFailed ->
        appString(
            failureMessage,
            appString(R.string.failed_to_update_app_profile, result.uid.toString()),
        )

    is AllowlistOperationResult.Failed ->
        appString(
            failureMessage,
            result.cause?.localizedMessage ?: appString(R.string.unknown),
        )
}

@Composable
private fun SuperUserLoadError(
    failure: SuperUserLoadFailure,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val message = appStringResource(failure.resId)
    val accent = CouiTheme.colorScheme.controlAccent
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        WarningCard(message = message)
        ManagerActionButton(
            onClick = onRetry,
            style = CouiButtonStyle.Primary,
            colors = CouiButtonDefaults.primaryColors().copy(
                surface = accent,
                content = CouiTheme.colorScheme.onAccent,
            ),
        ) {
            Text(appStringResource(R.string.network_retry))
        }
    }
}

private fun createAllowlistBackupFileName(): String {
    val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
    return "ksu_allowlist_backup_$timestamp.dat"
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SuperUserContent(
    modifier: Modifier = Modifier,
    withoutTopModifier: Modifier = Modifier,
    topBarHeight: Dp,
    viewModel: SuperUserViewModel,
    uiState: SuperUserUiState,
    listState: androidx.compose.foundation.lazy.LazyListState,
    scrollBehavior: ManagerTopBarScrollBehavior,
    bottomPadding: Dp,
) {
    val navigator = LocalNavigator.current
    val haptic = LocalHapticFeedback.current
    val pullRefreshState = rememberPullToRefreshState()

    if (uiState.appGroupList.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(top = topBarHeight, bottom = bottomPadding),
            contentAlignment = Alignment.Center,
        ) {
            if (uiState.isRefreshing) {
                LoadingIndicator()
            } else if (uiState.loadFailure != null || uiState.search.isEmpty()) {
                SuperUserLoadError(
                    failure = uiState.loadFailure ?: SuperUserLoadFailure.PACKAGE_LOAD_FAILED,
                    onRetry = { viewModel.dispatch(SuperUserUiAction.Refresh) },
                    modifier = Modifier.padding(16.dp),
                )
            } else {
                ManagerEmptyState(
                    icon = Icons.TwoTone.SearchOff,
                    title = appStringResource(R.string.no_apps_found),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                )
            }
        }
        return
    }

    PullToRefreshBox(
        state = pullRefreshState,
        onRefresh = {
            haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
            viewModel.dispatch(SuperUserUiAction.Refresh)
        },
        isRefreshing = uiState.isRefreshing,
        modifier = withoutTopModifier.fillMaxSize(),
        indicator = {
            PullToRefreshDefaults.LoadingIndicator(
                modifier = Modifier
                    .padding(top = topBarHeight)
                    .align(Alignment.TopCenter),
                state = pullRefreshState,
                isRefreshing = uiState.isRefreshing,
            )
        },
    ) {
        LazyColumn(
            state = listState,
            overscrollEffect = rememberManagerOverscrollEffect(),
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(
                start = ScreenEdgePadding,
                end = ScreenEdgePadding,
                top = topBarHeight,
                bottom = bottomPadding + 16.dp,
            ),
        ) {
            uiState.loadFailure?.let { failure ->
                item(key = "load-error") {
                    SuperUserLoadError(
                        failure = failure,
                        onRetry = { viewModel.dispatch(SuperUserUiAction.Refresh) },
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                }
            }
            itemsIndexed(
                items = uiState.appGroupList,
                key = { _, appGroup -> "${appGroup.uid}-${appGroup.profileKey}" },
                contentType = { _, appGroup -> "${appGroup.uid}-${appGroup.profileKey}" },
            ) { index, appGroup ->
                CouiSegmentedItem(index = index, count = uiState.appGroupList.size) {
                    if (index > 0) CouiDivider(startIndent = SuperUserDividerStartIndent)
                    AppGroupItem(
                        appGroup = appGroup,
                        isManager = appGroup.uid in uiState.managerUids,
                    ) {
                        navigator.push(Route.AppProfile(appGroup.uid, appGroup.profileKey))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppGroupItem(
    appGroup: InstalledAppGroup,
    isManager: Boolean,
    onClick: () -> Unit,
) {
    val mainApp = appGroup.mainApp
    CouiSegmentedListItem(
        onClick = onClick,
        headlineContent = { Text(mainApp.label) },
        supportingContent = {
            Column {
                Text(
                    if (appGroup.apps.size > 1) {
                        appStringResource(R.string.group_contains_apps, appGroup.apps.size)
                    } else {
                        mainApp.displayIdentifier
                    },
                )
                Spacer(modifier = Modifier.height(5.dp))
                FlowRow(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (appGroup.allowSu) {
                        LabelText(label = "ROOT")
                    } else if (appGroup.shouldUmount) {
                        LabelText(
                            label = "UMOUNT",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        )
                    }
                    if (appGroup.hasCustomProfile) {
                        LabelText(
                            label = "CUSTOM",
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        )
                    } else if (!appGroup.allowSu) {
                        LabelText(
                            label = "DEFAULT",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                        )
                    }
                    if (isManager) {
                        LabelText(
                            label = "MANAGER",
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                        )
                    }
                    if (appGroup.apps.size > 1) {
                        appGroup.userName?.let {
                            LabelText(
                                label = it,
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            )
                        }
                    }
                    if (appGroup.isRecentlyInstalled) {
                        LabelText(
                            label = appStringResource(R.string.recently_installed),
                            containerColor = MaterialTheme.colorScheme.surfaceBright,
                        )
                    }
                }
            }
        },
        leadingContent = {
            PackageIcon(
                packageName = if (appGroup.isWebViewZygote) "android" else mainApp.packageName,
                contentDescription = mainApp.label,
                modifier = Modifier
                    .padding(4.dp)
                    .size(48.dp),
            )
        },
        trailingContent = {
            Icon(
                imageVector = Icons.TwoTone.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp),
            )
        },
    )
}
