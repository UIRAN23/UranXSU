package org.bakasu.bakasu.ui.screen.nomount

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.Check
import androidx.compose.material.icons.twotone.ClearAll
import androidx.compose.material.icons.twotone.Download
import androidx.compose.material.icons.twotone.Security
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.checkbox.Checkbox as CouiCheckbox
import kotlinx.coroutines.flow.collectLatest
import org.bakasu.bakasu.R
import org.bakasu.bakasu.ui.component.PackageIcon
import org.bakasu.bakasu.ui.component.SearchAppBar
import org.bakasu.bakasu.ui.component.SearchBar
import org.bakasu.bakasu.ui.component.SwipeableSnackbarHost
import org.bakasu.bakasu.ui.component.coui.ManagerActionButton
import org.bakasu.bakasu.ui.component.coui.ManagerFloatingActionButton
import org.bakasu.bakasu.ui.component.rememberSearchAppBarScrollBehavior
import org.bakasu.bakasu.ui.component.rememberSearchBarState
import org.bakasu.bakasu.ui.component.settings.SegmentedColumn
import org.bakasu.bakasu.ui.component.settings.SettingsBaseWidget
import org.bakasu.bakasu.ui.component.settings.SettingsSwitchWidget
import org.bakasu.bakasu.ui.component.settings.lazySegmentColumn
import org.bakasu.bakasu.ui.navigation.LocalNavigator
import org.bakasu.bakasu.ui.strings.appStringResource
import org.bakasu.bakasu.ui.theme.ScreenEdgePadding
import org.bakasu.bakasu.ui.theme.blurSource
import org.bakasu.bakasu.ui.util.LocalSnackbarHost
import org.bakasu.bakasu.ui.util.adaptiveScaffoldWindowInsets
import org.bakasu.bakasu.ui.util.showReplacingSnackbar
import org.bakasu.bakasu.ui.viewmodel.NomountUiEvent
import org.bakasu.bakasu.ui.viewmodel.NomountViewModel
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NomountExclusionsScreen(
    viewModel: NomountViewModel = koinViewModel(),
) {
    val navigator = LocalNavigator.current
    val snackBarHost = LocalSnackbarHost.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val superUserState by viewModel.superUserState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val topBarScrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val scrollBehavior = rememberSearchAppBarScrollBehavior(topBarScrollBehavior)

    var searchQuery by remember { mutableStateOf("") }
    var showSystemApps by remember { mutableStateOf(false) }
    var selectedUids by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var initializedFromStatus by remember { mutableStateOf(false) }

    val savedMessage = appStringResource(R.string.nomount_exclusions_saved)
    val searchPlaceholder = appStringResource(R.string.search_apps)

    LaunchedEffect(Unit) {
        viewModel.refresh(showIndicator = false)
        viewModel.ensureAppsLoaded()
    }

    LaunchedEffect(uiState.nomountStatus.uids, uiState.isLoading) {
        if (!uiState.isLoading && !initializedFromStatus) {
            selectedUids = uiState.nomountStatus.uids.toSet()
            initializedFromStatus = true
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collectLatest { event ->
            when (event) {
                is NomountUiEvent.Info -> snackBarHost.showReplacingSnackbar(event.message)
                is NomountUiEvent.Error -> snackBarHost.showReplacingSnackbar(event.message)
            }
        }
    }

    val savedSet = remember(uiState.nomountStatus.uids) { uiState.nomountStatus.uids.toSet() }
    val isDirty = initializedFromStatus && selectedUids != savedSet

    val searchBarState = rememberSearchBarState(
        searchText = searchQuery,
        onSearchTextChange = { searchQuery = it },
        scrollBehavior = scrollBehavior,
        contentScrolled = {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0
        },
    )

    val filteredGroups = remember(superUserState.groups, searchQuery, showSystemApps, selectedUids) {
        val q = searchQuery.trim().lowercase()
        superUserState.groups
            .filter { group ->
                val isSelected = group.uid in selectedUids
                (showSystemApps || !group.mainApp.isSystem || isSelected) &&
                    (
                        q.isEmpty() ||
                            group.mainApp.label.lowercase().contains(q) ||
                            group.mainApp.packageName.lowercase().contains(q) ||
                            group.uid.toString().contains(q)
                        )
            }
            .sortedWith(
                compareByDescending<org.bakasu.bakasu.domain.model.InstalledAppGroup> { it.uid in selectedUids }
                    .thenBy { it.mainApp.label.lowercase() },
            )
    }

    Scaffold(
        topBar = {
            Column {
                SearchAppBar(
                    title = appStringResource(R.string.nomount_exclusions_title),
                    onBackClick = { navigator.pop() },
                    state = searchBarState,
                    searchBarPlaceholder = searchPlaceholder,
                )
                SearchBar(state = searchBarState, placeholder = searchPlaceholder)
            }
        },
        floatingActionButton = {
            if (isDirty && !uiState.isOperating) {
                ManagerFloatingActionButton(
                    expanded = true,
                    size = 52.dp,
                    label = appStringResource(R.string.nomount_exclusions_save),
                    onClick = {
                        viewModel.saveExcludedUids(selectedUids, savedMessage)
                    },
                    icon = {
                        Icon(
                            imageVector = Icons.TwoTone.Check,
                            contentDescription = null,
                        )
                    },
                )
            }
        },
        snackbarHost = { SwipeableSnackbarHost(hostState = snackBarHost) },
        contentWindowInsets = adaptiveScaffoldWindowInsets(),
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) { innerPadding ->
        if (uiState.isLoading || (superUserState.refreshing && superUserState.groups.isEmpty())) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .blurSource()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                LoadingIndicator()
            }
        } else {
            val appsSectionTitle = appStringResource(R.string.nomount_exclusions_apps_header, selectedUids.size)
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(scrollBehavior.nestedScrollConnection)
                    .blurSource(),
                contentPadding = PaddingValues(
                    top = innerPadding.calculateTopPadding() + 6.dp,
                    bottom = innerPadding.calculateBottomPadding() + 88.dp,
                ),
            ) {
                item {
                    SegmentedColumn(
                        content = {
                            item {
                                SettingsSwitchWidget(
                                    icon = Icons.TwoTone.Security,
                                    title = appStringResource(R.string.nomount_block_isolated_title),
                                    description = appStringResource(R.string.nomount_block_isolated_summary),
                                    checked = uiState.nomountStatus.isolatedBlocked,
                                    enabled = !uiState.isOperating,
                                    onCheckedChange = { checked ->
                                        viewModel.setIsolatedBlocked(checked)
                                    },
                                )
                            }
                            item {
                                SettingsSwitchWidget(
                                    iconPlaceholder = true,
                                    title = appStringResource(R.string.show_system_apps),
                                    checked = showSystemApps,
                                    onCheckedChange = { showSystemApps = it },
                                )
                            }
                        },
                    )
                }

                item {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = ScreenEdgePadding),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ManagerActionButton(
                            modifier = Modifier.weight(1f),
                            style = CouiButtonStyle.Secondary,
                            enabled = !uiState.isOperating,
                            onClick = {
                                val umountUids = superUserState.groups
                                    .filter { it.shouldUmount }
                                    .map { it.uid }
                                selectedUids = selectedUids + umountUids
                                initializedFromStatus = true
                            },
                        ) {
                            Icon(
                                imageVector = Icons.TwoTone.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(appStringResource(R.string.nomount_import_umount))
                        }

                        ManagerActionButton(
                            modifier = Modifier.weight(1f),
                            style = CouiButtonStyle.Secondary,
                            enabled = !uiState.isOperating && selectedUids.isNotEmpty(),
                            onClick = {
                                selectedUids = emptySet()
                                initializedFromStatus = true
                            },
                        ) {
                            Icon(
                                imageVector = Icons.TwoTone.ClearAll,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(appStringResource(R.string.nomount_clear_exclusions))
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }

                lazySegmentColumn(
                    items = filteredGroups,
                    title = appsSectionTitle,
                    key = { _, group -> "${group.uid}_${group.mainApp.packageName}" },
                ) { _, group ->
                    val checked = group.uid in selectedUids
                    SettingsBaseWidget(
                        title = group.mainApp.label,
                        description = "${group.mainApp.packageName} · UID ${group.uid}",
                        leadingContent = {
                            PackageIcon(
                                packageName = group.mainApp.packageName,
                                contentDescription = group.mainApp.label,
                                modifier = Modifier.size(40.dp),
                            )
                        },
                        onClick = {
                            selectedUids = if (checked) {
                                selectedUids - group.uid
                            } else {
                                selectedUids + group.uid
                            }
                            initializedFromStatus = true
                        },
                    ) {
                        CouiCheckbox(
                            checked = checked,
                        )
                    }
                }
            }
        }
    }
}
