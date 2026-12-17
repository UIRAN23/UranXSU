package org.bakasu.bakasu.ui.screen.nomount

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.Build
import androidx.compose.material.icons.twotone.DeleteSweep
import androidx.compose.material.icons.twotone.Extension
import androidx.compose.material.icons.twotone.FilterAlt
import androidx.compose.material.icons.twotone.Info
import androidx.compose.material.icons.twotone.Layers
import androidx.compose.material.icons.twotone.Memory
import androidx.compose.material.icons.twotone.PlayArrow
import androidx.compose.material.icons.twotone.Refresh
import androidx.compose.material.icons.twotone.Rule
import androidx.compose.material.icons.twotone.Shield
import androidx.compose.material.icons.twotone.Storage
import androidx.compose.material.icons.twotone.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.button.CouiButtonStyle
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.bakasu.bakasu.R
import org.bakasu.bakasu.domain.model.MountBackendMode
import org.bakasu.bakasu.domain.model.NomountDriverState
import org.bakasu.bakasu.ui.component.AppTopAppBar
import org.bakasu.bakasu.ui.component.ConfirmResult
import org.bakasu.bakasu.ui.component.SwipeableSnackbarHost
import org.bakasu.bakasu.ui.component.TopBarIconPill
import org.bakasu.bakasu.ui.component.WarningCard
import org.bakasu.bakasu.ui.component.coui.ManagerActionButton
import org.bakasu.bakasu.ui.component.coui.StatusTagCoui
import org.bakasu.bakasu.ui.component.rememberConfirmDialog
import org.bakasu.bakasu.ui.component.settings.AppBackButton
import org.bakasu.bakasu.ui.component.settings.SegmentedColumn
import org.bakasu.bakasu.ui.component.settings.SettingsBaseWidget
import org.bakasu.bakasu.ui.component.settings.SettingsDropdownWidget
import org.bakasu.bakasu.ui.component.settings.SettingsJumpPageWidget
import org.bakasu.bakasu.ui.component.settings.lazySegmentColumn
import org.bakasu.bakasu.ui.navigation.LocalNavigator
import org.bakasu.bakasu.ui.navigation.Route
import org.bakasu.bakasu.ui.strings.appStringResource
import org.bakasu.bakasu.ui.theme.ScreenEdgePadding
import org.bakasu.bakasu.ui.theme.blurSource
import org.bakasu.bakasu.ui.util.ActivityResumeEffect
import org.bakasu.bakasu.ui.util.LocalSnackbarHost
import org.bakasu.bakasu.ui.util.adaptiveScaffoldWindowInsets
import org.bakasu.bakasu.ui.util.showReplacingSnackbar
import org.bakasu.bakasu.ui.viewmodel.NomountUiEvent
import org.bakasu.bakasu.ui.viewmodel.NomountViewModel
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NomountScreen(
    viewModel: NomountViewModel = koinViewModel(),
) {
    val navigator = LocalNavigator.current
    val snackBarHost = LocalSnackbarHost.current
    val scope = rememberCoroutineScope()
    val confirmDialog = rememberConfirmDialog()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val pullRefreshState = rememberPullToRefreshState()

    val modeChangedMessage = appStringResource(R.string.mount_mode_changed_reboot)
    val injectSuccessFormat = appStringResource(R.string.nomount_inject_success)
    val clearSuccessMessage = appStringResource(R.string.nomount_clear_success)
    val clearConfirmTitle = appStringResource(R.string.nomount_clear_confirm_title)
    val clearConfirmMessage = appStringResource(R.string.nomount_clear_confirm_message)
    val hotLoadFormat = appStringResource(R.string.nomount_hot_load_success)
    val hotUnloadFormat = appStringResource(R.string.nomount_hot_unload_success)
    val confirmLabel = appStringResource(android.R.string.ok)
    val cancelLabel = appStringResource(android.R.string.cancel)

    LaunchedEffect(Unit) {
        viewModel.refresh(showIndicator = false)
    }

    ActivityResumeEffect {
        viewModel.refresh(showIndicator = false)
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collectLatest { event ->
            when (event) {
                is NomountUiEvent.Info -> snackBarHost.showReplacingSnackbar(event.message)
                is NomountUiEvent.Error -> snackBarHost.showReplacingSnackbar(event.message)
            }
        }
    }

    Scaffold(
        topBar = {
            AppTopAppBar(
                title = { Text(appStringResource(R.string.nomount_title)) },
                navigationIcon = {
                    AppBackButton(onClick = { navigator.pop() })
                },
                actions = {
                    TopBarIconPill(onClick = { viewModel.refresh(showIndicator = true) }) {
                        Icon(
                            imageVector = Icons.TwoTone.Refresh,
                            contentDescription = appStringResource(R.string.nomount_refresh),
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { SwipeableSnackbarHost(hostState = snackBarHost) },
        contentWindowInsets = adaptiveScaffoldWindowInsets(),
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) { innerPadding ->
        if (uiState.isLoading) {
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
            val mount = uiState.mountStatus
            val nomount = uiState.nomountStatus
            val driverStateLabel = when (nomount.driverState) {
                NomountDriverState.READY -> appStringResource(R.string.nomount_driver_ready)
                NomountDriverState.OUTDATED -> appStringResource(R.string.nomount_driver_outdated)
                NomountDriverState.ABSENT -> appStringResource(R.string.nomount_driver_absent)
                NomountDriverState.UNKNOWN -> appStringResource(R.string.nomount_driver_unknown)
            }
            val modeOptions = listOf(
                appStringResource(R.string.mount_mode_builtin_nomount),
                appStringResource(R.string.mount_mode_metamodule),
            )
            val selectedModeIndex = if (mount.configuredMode == MountBackendMode.NOMOUNT) 0 else 1
            val nomountModulesTitle = appStringResource(R.string.nomount_modules_section)

            PullToRefreshBox(
                state = pullRefreshState,
                isRefreshing = uiState.isRefreshing,
                onRefresh = { viewModel.refresh(showIndicator = true) },
                indicator = {
                    PullToRefreshDefaults.LoadingIndicator(
                        state = pullRefreshState,
                        isRefreshing = uiState.isRefreshing,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = innerPadding.calculateTopPadding()),
                    )
                },
                modifier = Modifier
                    .fillMaxSize()
                    .blurSource(),
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(scrollBehavior.nestedScrollConnection),
                    contentPadding = PaddingValues(
                        top = innerPadding.calculateTopPadding() + 6.dp,
                        bottom = innerPadding.calculateBottomPadding() + 20.dp,
                    ),
                ) {
                    val warningText = uiState.loadError
                        ?: mount.error
                        ?: mount.bootWarning
                        ?: nomount.error
                        ?: nomount.dataError
                        ?: nomount.unavailableDetail
                    if (!warningText.isNullOrBlank()) {
                        item {
                            WarningCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = ScreenEdgePadding)
                                    .padding(bottom = 12.dp),
                                message = warningText,
                                icon = {
                                    Icon(
                                        imageVector = Icons.TwoTone.Warning,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                            )
                        }
                    }

                    if (!nomount.deferredTo.isNullOrBlank()) {
                        item {
                            WarningCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = ScreenEdgePadding)
                                    .padding(bottom = 12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                message = appStringResource(R.string.nomount_deferred_notice, nomount.deferredTo),
                                icon = {
                                    Icon(
                                        imageVector = Icons.TwoTone.Info,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                            )
                        }
                    }

                    item {
                        SegmentedColumn(
                            title = appStringResource(R.string.mount_mode_section_title),
                            content = {
                                item {
                                    SettingsDropdownWidget(
                                        icon = Icons.TwoTone.Layers,
                                        title = appStringResource(R.string.mount_mode_title),
                                        description = appStringResource(R.string.mount_mode_summary),
                                        choice = selectedModeIndex,
                                        data = modeOptions,
                                        enabled = !uiState.isOperating,
                                        onChoiceChange = { idx ->
                                            val newMode = if (idx == 0) {
                                                MountBackendMode.NOMOUNT
                                            } else {
                                                MountBackendMode.METAMODULE
                                            }
                                            if (newMode != mount.configuredMode) {
                                                viewModel.setMountMode(newMode, modeChangedMessage)
                                            }
                                        },
                                    )
                                }

                                item {
                                    val metaSummary = when {
                                        mount.nomountMetaEmulated -> appStringResource(R.string.nomount_virtual_meta_active)

                                        !mount.metamoduleId.isNullOrBlank() -> appStringResource(
                                            R.string.nomount_external_meta_active,
                                            mount.metamoduleId,
                                        )

                                        else -> appStringResource(R.string.nomount_no_meta_active)
                                    }
                                    SettingsBaseWidget(
                                        icon = Icons.TwoTone.Extension,
                                        title = appStringResource(R.string.nomount_meta_emulation_title),
                                        description = metaSummary,
                                        onClick = {},
                                    )
                                }

                                item {
                                    val bootProviderText = mount.bootProvider ?: appStringResource(R.string.nomount_none)
                                    val bootSummary = if (mount.targetCount != null) {
                                        "$bootProviderText · ${mount.bootResult} (${mount.targetCount})"
                                    } else {
                                        "$bootProviderText · ${mount.bootResult}"
                                    }
                                    SettingsBaseWidget(
                                        icon = Icons.TwoTone.Storage,
                                        title = appStringResource(R.string.nomount_boot_status_title),
                                        description = bootSummary,
                                        onClick = {},
                                    )
                                }
                            },
                        )
                    }

                    item {
                        Spacer(Modifier.height(12.dp))
                        SegmentedColumn(
                            title = appStringResource(R.string.nomount_driver_section),
                            content = {
                                item {
                                    val versionPart = nomount.driverVersion?.let { " ($it)" }.orEmpty()
                                    val kindPart = nomount.driverKind?.let { " · $it" }.orEmpty()
                                    SettingsBaseWidget(
                                        icon = Icons.TwoTone.Memory,
                                        title = appStringResource(R.string.nomount_driver_state_title),
                                        description = "$driverStateLabel$versionPart$kindPart",
                                        onClick = {},
                                    ) {
                                        StatusTagCoui(
                                            label = if (nomount.apiOk) {
                                                appStringResource(R.string.nomount_api_ok)
                                            } else {
                                                driverStateLabel
                                            },
                                            backgroundColor = if (nomount.apiOk) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.errorContainer
                                            },
                                            contentColor = if (nomount.apiOk) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onErrorContainer
                                            },
                                        )
                                    }
                                }

                                item {
                                    val kernelText = nomount.kernelRules?.let { " · kernel: $it" }.orEmpty()
                                    SettingsBaseWidget(
                                        icon = Icons.TwoTone.Rule,
                                        title = appStringResource(R.string.nomount_rules_title),
                                        description = appStringResource(
                                            R.string.nomount_rules_summary,
                                            nomount.rulesApplied,
                                            nomount.rulesExpected,
                                        ) + kernelText,
                                        onClick = {},
                                    )
                                }

                                item {
                                    val excludedCount = nomount.uids.size
                                    val isolatedText = if (nomount.isolatedBlocked) {
                                        appStringResource(R.string.nomount_isolated_blocked_tag)
                                    } else {
                                        appStringResource(R.string.nomount_isolated_allowed_tag)
                                    }
                                    SettingsJumpPageWidget(
                                        icon = Icons.TwoTone.FilterAlt,
                                        title = appStringResource(R.string.nomount_exclusions_title),
                                        description = appStringResource(
                                            R.string.nomount_exclusions_summary,
                                            excludedCount,
                                            isolatedText,
                                        ),
                                        onClick = { navigator.push(Route.NomountExclusions) },
                                    )
                                }
                            },
                        )
                    }

                    item {
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = ScreenEdgePadding),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ManagerActionButton(
                                modifier = Modifier.weight(1f),
                                style = CouiButtonStyle.Primary,
                                enabled = !uiState.isOperating && nomount.ownsInjection,
                                onClick = {
                                    viewModel.inject { applied, skipped ->
                                        injectSuccessFormat.format(applied, skipped)
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.TwoTone.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(appStringResource(R.string.nomount_inject_action))
                            }

                            ManagerActionButton(
                                modifier = Modifier.weight(1f),
                                style = CouiButtonStyle.Secondary,
                                enabled = !uiState.isOperating && nomount.apiOk,
                                onClick = {
                                    scope.launch {
                                        val result = confirmDialog.awaitConfirm(
                                            title = clearConfirmTitle,
                                            content = clearConfirmMessage,
                                            confirm = confirmLabel,
                                            dismiss = cancelLabel,
                                        )
                                        if (result == ConfirmResult.Confirmed) {
                                            viewModel.clear(clearSuccessMessage)
                                        }
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.TwoTone.DeleteSweep,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(appStringResource(R.string.nomount_clear_action))
                            }
                        }
                    }

                    if (nomount.modules.isNotEmpty()) {
                        item {
                            Spacer(Modifier.height(12.dp))
                        }
                        lazySegmentColumn(
                            items = nomount.modules,
                            title = nomountModulesTitle,
                            key = { _, entry -> entry.id },
                        ) { _, entry ->
                            SettingsBaseWidget(
                                icon = Icons.TwoTone.Build,
                                title = entry.id,
                                description = appStringResource(R.string.nomount_module_rules_count, entry.rules),
                                onClick = {},
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ManagerActionButton(
                                        style = CouiButtonStyle.Secondary,
                                        enabled = !uiState.isOperating && nomount.apiOk,
                                        onClick = {
                                            viewModel.hotLoad(entry.id) { applied ->
                                                hotLoadFormat.format(entry.id, applied)
                                            }
                                        },
                                    ) {
                                        Text(appStringResource(R.string.nomount_hot_load))
                                    }
                                    ManagerActionButton(
                                        style = CouiButtonStyle.Transparent,
                                        enabled = !uiState.isOperating && nomount.apiOk,
                                        onClick = {
                                            viewModel.hotUnload(entry.id) { removed ->
                                                hotUnloadFormat.format(entry.id, removed)
                                            }
                                        },
                                    ) {
                                        Text(appStringResource(R.string.nomount_hot_unload))
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Spacer(Modifier.height(12.dp))
                        SegmentedColumn(
                            content = {
                                item {
                                    SettingsBaseWidget(
                                        icon = Icons.TwoTone.Shield,
                                        title = appStringResource(R.string.nomount_assets_title),
                                        description = if (mount.nomountAssetsAvailable) {
                                            appStringResource(R.string.nomount_assets_available)
                                        } else {
                                            appStringResource(R.string.nomount_assets_missing)
                                        },
                                        onClick = {},
                                    )
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}
