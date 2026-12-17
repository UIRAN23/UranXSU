package org.bakasu.bakasu.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.Delete
import androidx.compose.material.icons.twotone.Edit
import androidx.compose.material.icons.twotone.Search
import androidx.compose.material.icons.twotone.SearchOff
import androidx.compose.material.icons.twotone.Security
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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.checkbox.Checkbox as CouiCheckbox
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.dialog.Dialog as CouiDialog
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Divider as CouiDivider
import com.itos.coui.menu.rememberCouiWindowBackdrop
import com.itos.coui.textfield.UnderlinedTextField
import com.itos.coui.theme.CouiTheme
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.bakasu.bakasu.R
import org.bakasu.bakasu.domain.model.DynamicManagerConfig
import org.bakasu.bakasu.ui.component.ConfirmResult
import org.bakasu.bakasu.ui.component.DialogHandle
import org.bakasu.bakasu.ui.component.PackageIcon
import org.bakasu.bakasu.ui.component.coui.CouiSegmentedColumn
import org.bakasu.bakasu.ui.component.coui.CouiSegmentedItem
import org.bakasu.bakasu.ui.component.coui.CouiSegmentedListItem
import org.bakasu.bakasu.ui.component.coui.CouiSnackBarHost
import org.bakasu.bakasu.ui.component.coui.ExpressiveScaffold
import org.bakasu.bakasu.ui.component.coui.ManagerEmptyState
import org.bakasu.bakasu.ui.component.coui.SearchAppBar
import org.bakasu.bakasu.ui.component.coui.rememberManagerOverscrollEffect
import org.bakasu.bakasu.ui.component.coui.rememberManagerTopBarScrollBehavior
import org.bakasu.bakasu.ui.component.coui.withoutTopPadding
import org.bakasu.bakasu.ui.component.rememberConfirmDialog
import org.bakasu.bakasu.ui.component.rememberCustomDialog
import org.bakasu.bakasu.ui.component.settings.AppBackButton
import org.bakasu.bakasu.ui.navigation.LocalNavigator
import org.bakasu.bakasu.ui.theme.ScreenEdgePadding
import org.bakasu.bakasu.ui.util.ActivityResumeEffect
import org.bakasu.bakasu.ui.util.LocalSnackbarHost
import org.bakasu.bakasu.ui.util.appStringResource
import org.bakasu.bakasu.ui.util.showReplacingSnackbar
import org.bakasu.bakasu.ui.viewmodel.DynamicManagerAppItem
import org.bakasu.bakasu.ui.viewmodel.DynamicManagerOperation
import org.bakasu.bakasu.ui.viewmodel.DynamicManagerUiAction
import org.bakasu.bakasu.ui.viewmodel.DynamicManagerUiEvent
import org.bakasu.bakasu.ui.viewmodel.DynamicManagerViewModel
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DynamicManagerScreen() {
    val navigator = LocalNavigator.current
    val haptic = LocalHapticFeedback.current
    val viewModel = koinViewModel<DynamicManagerViewModel>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scrollBehavior = rememberManagerTopBarScrollBehavior(sharedSearchSurface = true)
    val listState = rememberLazyListState()
    val searchListState = rememberLazyListState()
    val pullToRefreshState = rememberPullToRefreshState()
    val snackbarHost = LocalSnackbarHost.current
    val scope = rememberCoroutineScope()
    var isUserRefreshing by remember { mutableStateOf(false) }
    val confirmDialog = rememberConfirmDialog()

    val grantConfirmTitle = appStringResource(R.string.dynamic_manager_grant_confirm_title)
    val grantConfirmMessage = appStringResource(R.string.dynamic_manager_grant_confirm_message)
    val clearConfirmTitle = appStringResource(R.string.dynamic_manager_clear_confirm_title)
    val clearConfirmMessage = appStringResource(R.string.dynamic_manager_clear_confirm_message)
    val setSuccess = appStringResource(R.string.dynamic_manager_set_success)
    val setFailed = appStringResource(R.string.dynamic_manager_set_failed)
    val clearSuccess = appStringResource(R.string.dynamic_manager_disabled_success)
    val clearFailed = appStringResource(R.string.dynamic_manager_clear_failed)
    val confirmText = appStringResource(R.string.confirm)
    val manageManagers = appStringResource(R.string.manage_managers)
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    suspend fun confirmPrivilegeGrant(): Boolean {
        val first = confirmDialog.awaitConfirm(
            title = grantConfirmTitle,
            content = grantConfirmMessage,
            confirm = confirmText,
        )
        return first == ConfirmResult.Confirmed
    }

    fun runGrantOperation(action: DynamicManagerUiAction) {
        scope.launch {
            if (!confirmPrivilegeGrant()) return@launch
            viewModel.dispatch(action)
        }
    }

    fun runClearOperation() {
        scope.launch {
            val confirmed = confirmDialog.awaitConfirm(
                title = clearConfirmTitle,
                content = clearConfirmMessage,
                confirm = confirmText,
            )
            if (confirmed != ConfirmResult.Confirmed) return@launch
            viewModel.dispatch(DynamicManagerUiAction.Clear)
        }
    }

    val manualDialog = rememberDynamicManagerManualDialog { size, hash ->
        runGrantOperation(DynamicManagerUiAction.SetManual(size, hash))
    }

    LaunchedEffect(Unit) {
        viewModel.events.collectLatest { event ->
            when (event) {
                is DynamicManagerUiEvent.OperationCompleted -> {
                    val message = when (event.operation) {
                        DynamicManagerOperation.Set -> if (event.success) setSuccess else setFailed
                        DynamicManagerOperation.Clear -> if (event.success) clearSuccess else clearFailed
                    }
                    snackbarHost.showReplacingSnackbar(message)
                }
            }
        }
    }

    ActivityResumeEffect {
        viewModel.dispatch(DynamicManagerUiAction.Refresh)
    }

    val searchPlaceholder = appStringResource(R.string.search_apps)

    ExpressiveScaffold(
        topBar = {
            SearchAppBar(
                title = appStringResource(R.string.dynamic_manager_title),
                searchText = uiState.search,
                onSearchTextChange = { viewModel.dispatch(DynamicManagerUiAction.Search(it)) },
                onClearClick = { viewModel.dispatch(DynamicManagerUiAction.Search("")) },
                searchPlaceholder = searchPlaceholder,
                navigationIcon = {
                    AppBackButton(onClick = { navigator.pop() })
                },
                scrollBehavior = scrollBehavior,
                isContentScrolled = { listState.canScrollBackward },
                defaultContent = { topPadding, bottomPadding, _ ->
                    LazyColumn(
                        state = searchListState,
                        modifier = Modifier.fillMaxSize(),
                        overscrollEffect = rememberManagerOverscrollEffect(),
                        contentPadding = PaddingValues(
                            start = ScreenEdgePadding,
                            end = ScreenEdgePadding,
                            top = topPadding,
                            bottom = 16.dp + bottomPadding,
                        ),
                    ) {
                        item {
                            ManagerEmptyState(
                                icon = Icons.TwoTone.Search,
                                title = searchPlaceholder,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 48.dp),
                            )
                        }
                    }
                },
                searchContent = { topPadding, bottomPadding, closeSearch ->
                    LazyColumn(
                        state = searchListState,
                        modifier = Modifier.fillMaxSize(),
                        overscrollEffect = rememberManagerOverscrollEffect(),
                        contentPadding = PaddingValues(
                            start = ScreenEdgePadding,
                            end = ScreenEdgePadding,
                            top = topPadding,
                            bottom = 16.dp + bottomPadding,
                        ),
                    ) {
                        if (uiState.apps.isEmpty()) {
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
                                items = uiState.apps,
                                key = { _, app -> "search-${app.uid}-${app.packageName}" },
                            ) { index, app ->
                                CouiSegmentedItem(index = index, count = uiState.apps.size) {
                                    if (index > 0) CouiDivider(startIndent = 80.dp)
                                    DynamicManagerAppItem(
                                        app = app,
                                        onClick = {
                                            closeSearch()
                                            if (app.isSelected) {
                                                runClearOperation()
                                            } else {
                                                runGrantOperation(DynamicManagerUiAction.SelectApp(app))
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                },
            )
        },
        snackbarHost = {
            CouiSnackBarHost(
                hostState = snackbarHost,
                modifier = Modifier.padding(bottom = navBarBottom),
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        topBarScrollBehavior = scrollBehavior,
    ) { innerPadding ->
        val listTopPadding = innerPadding.calculateTopPadding()
        if (uiState.isLoading && uiState.apps.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                contentAlignment = Alignment.Center,
            ) {
                LoadingIndicator()
            }
        } else {
            PullToRefreshBox(
                state = pullToRefreshState,
                isRefreshing = isUserRefreshing,
                onRefresh = {
                    haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                    scope.launch {
                        isUserRefreshing = true
                        try {
                            viewModel.refresh()
                        } finally {
                            isUserRefreshing = false
                        }
                    }
                },
                indicator = {
                    PullToRefreshDefaults.LoadingIndicator(
                        state = pullToRefreshState,
                        isRefreshing = isUserRefreshing,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = listTopPadding),
                    )
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding.withoutTopPadding()),
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(scrollBehavior.nestedScrollConnection),
                    overscrollEffect = rememberManagerOverscrollEffect(),
                    contentPadding = PaddingValues(
                        top = listTopPadding,
                        start = ScreenEdgePadding,
                        end = ScreenEdgePadding,
                        bottom = navBarBottom + 24.dp,
                    ),
                ) {
                    item(key = "status_section") {
                        DynamicManagerStatusSection(
                            config = uiState.config,
                            enabled = !uiState.isSubmitting,
                            onManualConfig = { manualDialog.show() },
                            onClearConfig = { runClearOperation() },
                        )
                    }

                    if (uiState.apps.isEmpty()) {
                        item(key = "empty") {
                            ManagerEmptyState(
                                icon = Icons.TwoTone.SearchOff,
                                title = appStringResource(R.string.no_apps_found),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                            )
                        }
                    } else {
                        item(key = "apps_header") {
                            Text(
                                text = manageManagers,
                                style = MaterialTheme.typography.labelLarge,
                                color = CouiPageDefaults.themeColors(CouiTheme.isDark).title,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                            )
                        }
                        itemsIndexed(
                            items = uiState.apps,
                            key = { _, app -> "${app.uid}-${app.packageName}" },
                            contentType = { _, _ -> "DynamicManagerAppItem" },
                        ) { index, app ->
                            CouiSegmentedItem(index = index, count = uiState.apps.size) {
                                if (index > 0) CouiDivider(startIndent = 80.dp)
                                DynamicManagerAppItem(
                                    app = app,
                                    onClick = {
                                        if (app.isSelected) {
                                            runClearOperation()
                                        } else {
                                            runGrantOperation(DynamicManagerUiAction.SelectApp(app))
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberDynamicManagerManualDialog(
    onConfirm: (Int, String) -> Unit,
): DialogHandle = rememberCustomDialog { dismiss ->
    DynamicManagerManualDialog(
        onDismiss = dismiss,
        onConfirm = { size, hash ->
            dismiss()
            onConfirm(size, hash)
        },
    )
}

@Composable
private fun DynamicManagerStatusSection(
    config: DynamicManagerConfig?,
    enabled: Boolean,
    onManualConfig: () -> Unit,
    onClearConfig: () -> Unit,
) {
    val currentStatus = if (config?.isValid() == true) {
        appStringResource(R.string.dynamic_manager_enabled_summary, config.size.toString())
    } else {
        appStringResource(R.string.dynamic_manager_disabled)
    }

    CouiSegmentedColumn(
        title = appStringResource(R.string.dynamic_manager_title),
    ) {
        item {
            CouiSegmentedListItem(
                leadingContent = { Icon(Icons.TwoTone.Security, contentDescription = null) },
                headlineContent = { Text(appStringResource(R.string.dynamic_manager_current_status)) },
                supportingContent = { Text(currentStatus) },
            )
        }

        item(visible = config?.isValid() == true) {
            CouiSegmentedListItem(
                leadingContent = { Icon(Icons.TwoTone.Security, contentDescription = null) },
                headlineContent = { Text(appStringResource(R.string.signature_hash)) },
                supportingContent = { Text(config?.hash.orEmpty()) },
            )
        }

        item {
            CouiSegmentedListItem(
                leadingContent = { Icon(Icons.TwoTone.Edit, contentDescription = null) },
                headlineContent = { Text(appStringResource(R.string.dynamic_manager_manual_config)) },
                supportingContent = { Text(appStringResource(R.string.dynamic_manager_manual_config_summary)) },
                enabled = enabled,
                onClick = onManualConfig,
            )
        }

        item {
            CouiSegmentedListItem(
                leadingContent = { Icon(Icons.TwoTone.Delete, contentDescription = null) },
                headlineContent = { Text(appStringResource(R.string.dynamic_manager_clear_config)) },
                supportingContent = { Text(appStringResource(R.string.dynamic_manager_clear_config_summary)) },
                enabled = enabled,
                onClick = onClearConfig,
            )
        }
    }
}

@Composable
private fun DynamicManagerAppItem(
    app: DynamicManagerAppItem,
    onClick: () -> Unit,
) {
    CouiSegmentedListItem(
        enabled = app.isChangeable,
        onClick = onClick,
        headlineContent = { Text(app.label) },
        supportingContent = {
            Text(
                if (!app.isChangeable) {
                    appStringResource(
                        R.string.dynamic_manager_fixed_manager_summary,
                        app.packageName,
                        if ((app.managerSignatureIndex ?: 0) == 254) {
                            "Debug"
                        } else if ((app.managerSignatureIndex ?: 0) == 253) {
                            "KernelSU Toolkit"
                        } else {
                            "Kernel"
                        },
                    )
                } else {
                    app.packageName
                },
            )
        },
        leadingContent = {
            PackageIcon(
                packageName = app.packageName,
                contentDescription = app.label,
                modifier = Modifier
                    .padding(4.dp)
                    .size(48.dp),
            )
        },
        trailingContent = {
            CouiCheckbox(
                checked = app.isSelected || !app.isChangeable,
                enabled = app.isChangeable,
            )
        },
    )
}

@Composable
private fun DynamicManagerManualDialog(
    onDismiss: () -> Unit,
    onConfirm: (Int, String) -> Unit,
) {
    var size by remember { mutableStateOf("") }
    var hash by remember { mutableStateOf("") }
    val sizeValue = size.toIntOrNull()
    val hashValid = hash.length == 64
    val isValid = sizeValue != null && sizeValue > 0 && hashValid
    val backdrop = rememberCouiWindowBackdrop()

    CouiDialog(
        visible = true,
        onDismissRequest = onDismiss,
        title = appStringResource(R.string.dynamic_manager_manual_config),
        confirmAction = CouiDialogAction(
            text = appStringResource(android.R.string.ok),
            enabled = isValid,
            onClick = { onConfirm(sizeValue ?: return@CouiDialogAction, hash) },
            style = CouiButtonStyle.Primary,
        ),
        dismissAction = CouiDialogAction(
            text = appStringResource(android.R.string.cancel),
            onClick = onDismiss,
        ),
        backdrop = backdrop,
        material = if (backdrop != null && CouiDialogDefaults.isMaterialSupported()) {
            CouiDialogDefaults.material(CouiTheme.isDark)
        } else {
            null
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = CouiDialogDefaults.contentPadding,
                    end = CouiDialogDefaults.contentPadding,
                    top = CouiDialogDefaults.titleBottom,
                    bottom = CouiDialogDefaults.messageBottom,
                ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            UnderlinedTextField(
                value = size,
                onValueChange = { size = it.filter(Char::isDigit) },
                title = appStringResource(R.string.signature_size),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(top = 8.dp, bottom = 10.dp),
            )
            UnderlinedTextField(
                value = hash,
                onValueChange = { hash = it.trim() },
                title = appStringResource(R.string.signature_hash),
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(top = 8.dp, bottom = 10.dp),
            )
            if (hash.isNotEmpty() && !hashValid) {
                Text(
                    text = appStringResource(R.string.hash_must_be_64_chars),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}
