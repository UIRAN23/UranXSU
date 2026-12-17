package org.bakasu.bakasu.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.twotone.Delete
import androidx.compose.material.icons.twotone.Folder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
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
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.dialog.Dialog as CouiDialog
import com.itos.coui.layout.Divider as CouiDivider
import com.itos.coui.menu.rememberCouiWindowBackdrop
import com.itos.coui.textfield.UnderlinedTextField
import com.itos.coui.theme.CouiTheme
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.bakasu.bakasu.R
import org.bakasu.bakasu.ui.component.ConfirmResult
import org.bakasu.bakasu.ui.component.WarningCard
import org.bakasu.bakasu.ui.component.coui.CouiSegmentedItem
import org.bakasu.bakasu.ui.component.coui.CouiSegmentedListItem
import org.bakasu.bakasu.ui.component.coui.CouiSnackBarHost
import org.bakasu.bakasu.ui.component.coui.ExpressiveScaffold
import org.bakasu.bakasu.ui.component.coui.ManagerFloatingActionButton
import org.bakasu.bakasu.ui.component.coui.ManagerLargeTopAppBar
import org.bakasu.bakasu.ui.component.coui.rememberManagerOverscrollEffect
import org.bakasu.bakasu.ui.component.coui.rememberManagerTopBarScrollBehavior
import org.bakasu.bakasu.ui.component.coui.withoutTopPadding
import org.bakasu.bakasu.ui.component.rememberConfirmDialog
import org.bakasu.bakasu.ui.component.settings.AppBackButton
import org.bakasu.bakasu.ui.navigation.LocalNavigator
import org.bakasu.bakasu.ui.theme.ScreenEdgePadding
import org.bakasu.bakasu.ui.util.ActivityResumeEffect
import org.bakasu.bakasu.ui.util.LocalSnackbarHost
import org.bakasu.bakasu.ui.util.appStringResource
import org.bakasu.bakasu.ui.util.showReplacingSnackbar
import org.bakasu.bakasu.ui.viewmodel.UmountManagerScreenViewModel
import org.bakasu.bakasu.ui.viewmodel.UmountManagerUiAction
import org.bakasu.bakasu.ui.viewmodel.UmountManagerUiEvent
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun UmountManagerScreen() {
    val viewModel = koinViewModel<UmountManagerScreenViewModel>()
    val uiState by viewModel.state.collectAsStateWithLifecycle()
    val scrollBehavior = rememberManagerTopBarScrollBehavior()
    val listState = rememberLazyListState()
    val snackBarHost = LocalSnackbarHost.current
    val scope = rememberCoroutineScope()
    val confirmDialog = rememberConfirmDialog()
    val haptic = LocalHapticFeedback.current
    val navigator = LocalNavigator.current

    val pullToRefreshState = rememberPullToRefreshState()
    var showAddDialog by remember { mutableStateOf(false) }

    val confirmDelete = appStringResource(R.string.confirm_delete)
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val fabExpanded by remember { derivedStateOf { !listState.canScrollBackward } }
    val addPathLabel = appStringResource(R.string.add_umount_path)

    LaunchedEffect(viewModel) {
        viewModel.events.collectLatest { event ->
            when (event) {
                is UmountManagerUiEvent.Message ->
                    snackBarHost.showReplacingSnackbar(event.message)
            }
        }
    }

    ActivityResumeEffect {
        viewModel.dispatch(UmountManagerUiAction.Refresh(force = true))
    }

    ExpressiveScaffold(
        topBar = {
            ManagerLargeTopAppBar(
                title = appStringResource(R.string.umount_path_manager),
                navigationIcon = {
                    AppBackButton(onClick = { navigator.pop() })
                },
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            ManagerFloatingActionButton(
                modifier = Modifier.padding(bottom = navBarBottom),
                onClick = { showAddDialog = true },
                expanded = fabExpanded,
                icon = { Icon(Icons.Filled.Add, contentDescription = addPathLabel) },
                label = addPathLabel,
            )
        },
        snackbarHost = {
            CouiSnackBarHost(
                hostState = snackBarHost,
                modifier = Modifier.padding(bottom = navBarBottom),
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        topBarScrollBehavior = scrollBehavior,
    ) { innerPadding ->
        val listTopPadding = innerPadding.calculateTopPadding()
        if (uiState.isLoading) {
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
                isRefreshing = uiState.isRefreshing,
                onRefresh = {
                    haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                    viewModel.dispatch(UmountManagerUiAction.Refresh())
                },
                indicator = {
                    PullToRefreshDefaults.LoadingIndicator(
                        state = pullToRefreshState,
                        isRefreshing = uiState.isRefreshing,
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
                        bottom = navBarBottom + 88.dp,
                    ),
                ) {
                    item(key = "info") {
                        WarningCard(
                            message = appStringResource(R.string.changes_take_effect_immediately),
                            color = MaterialTheme.colorScheme.primaryContainer,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    if (uiState.umountPaths.isEmpty()) {
                        item(key = "empty") {
                            WarningCard(
                                message = appStringResource(R.string.no_any_umount_path),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }

                    itemsIndexed(
                        items = uiState.umountPaths,
                        key = { _, it -> it.path },
                    ) { index, entry ->
                        CouiSegmentedItem(index = index, count = uiState.umountPaths.size) {
                            if (index > 0) CouiDivider(startIndent = 56.dp)
                            val confirmDeleteSummary = appStringResource(
                                R.string.confirm_delete_umount_path,
                                entry.path,
                            )
                            CouiSegmentedListItem(
                                leadingContent = { Icon(Icons.TwoTone.Folder, contentDescription = null) },
                                headlineContent = { Text(entry.path) },
                                supportingContent = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 5.dp),
                                    ) {
                                        LabelText(
                                            label = if (entry.persistent) {
                                                appStringResource(R.string.persistent)
                                            } else {
                                                appStringResource(R.string.temporary)
                                            },
                                        )
                                        LabelText(
                                            label = entry.flags.toUmountFlagName(),
                                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        )
                                    }
                                },
                                trailingContent = {
                                    IconButton(
                                        onClick = {
                                            scope.launch {
                                                val confirmResult = confirmDialog.awaitConfirm(
                                                    title = confirmDelete,
                                                    content = confirmDeleteSummary,
                                                )
                                                if (confirmResult != ConfirmResult.Confirmed) {
                                                    return@launch
                                                }
                                                viewModel.dispatch(UmountManagerUiAction.Remove(entry))
                                            }
                                        },
                                    ) {
                                        Icon(
                                            imageVector = Icons.TwoTone.Delete,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }

        if (showAddDialog) {
            AddUmountPathDialog(
                onDismiss = { showAddDialog = false },
                onConfirm = { path, flags ->
                    showAddDialog = false

                    uiState.umountPaths.filter { it.path == path }.forEach {
                        viewModel.dispatch(UmountManagerUiAction.Remove(it))
                    }

                    viewModel.dispatch(UmountManagerUiAction.Add(path, flags))
                },
            )
        }
    }
}

@Composable
private fun Int.toUmountFlagName(): String = when (this) {
    -1 -> appStringResource(R.string.unknown)
    0 -> "UMOUNT_UNUSED"
    1 -> "MNT_FORCE"
    2 -> "MNT_DETACH"
    4 -> "MNT_EXPIRE"
    8 -> "UMOUNT_NOFOLLOW"
    else -> toString()
}

@Composable
fun AddUmountPathDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, Int) -> Unit,
) {
    var path by remember { mutableStateOf("") }
    var flags by remember { mutableStateOf("0") }
    val backdrop = rememberCouiWindowBackdrop()

    CouiDialog(
        visible = true,
        onDismissRequest = onDismiss,
        title = appStringResource(R.string.add_umount_path),
        confirmAction = CouiDialogAction(
            text = appStringResource(android.R.string.ok),
            enabled = path.isNotBlank(),
            onClick = {
                val flagsInt = flags.toIntOrNull() ?: 0
                onConfirm(path, flagsInt)
            },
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
                value = path,
                onValueChange = { path = it },
                title = appStringResource(R.string.mount_path),
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(top = 8.dp, bottom = 10.dp),
            )
            UnderlinedTextField(
                value = flags,
                onValueChange = { flags = it },
                title = appStringResource(R.string.umount_flags),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(top = 8.dp, bottom = 10.dp),
            )
            Text(
                text = appStringResource(R.string.umount_flags_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
