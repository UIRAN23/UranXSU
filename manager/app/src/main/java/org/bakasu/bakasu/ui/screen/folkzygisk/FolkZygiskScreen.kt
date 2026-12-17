package org.bakasu.bakasu.ui.screen.folkzygisk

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
import androidx.compose.material.icons.twotone.Download
import androidx.compose.material.icons.twotone.Extension
import androidx.compose.material.icons.twotone.Healing
import androidx.compose.material.icons.twotone.Info
import androidx.compose.material.icons.twotone.Memory
import androidx.compose.material.icons.twotone.Refresh
import androidx.compose.material.icons.twotone.RestartAlt
import androidx.compose.material.icons.twotone.Security
import androidx.compose.material.icons.twotone.VerifiedUser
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
import org.bakasu.bakasu.ui.component.settings.SettingsSwitchWidget
import org.bakasu.bakasu.ui.component.settings.lazySegmentColumn
import org.bakasu.bakasu.ui.navigation.LocalNavigator
import org.bakasu.bakasu.ui.strings.appStringResource
import org.bakasu.bakasu.ui.theme.ScreenEdgePadding
import org.bakasu.bakasu.ui.theme.blurSource
import org.bakasu.bakasu.ui.util.ActivityResumeEffect
import org.bakasu.bakasu.ui.util.LocalSnackbarHost
import org.bakasu.bakasu.ui.util.adaptiveScaffoldWindowInsets
import org.bakasu.bakasu.ui.util.showReplacingSnackbar
import org.bakasu.bakasu.ui.viewmodel.FolkZygiskUiEvent
import org.bakasu.bakasu.ui.viewmodel.FolkZygiskViewModel
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FolkZygiskScreen(
    viewModel: FolkZygiskViewModel = koinViewModel(),
) {
    val navigator = LocalNavigator.current
    val snackBarHost = LocalSnackbarHost.current
    val scope = rememberCoroutineScope()
    val confirmDialog = rememberConfirmDialog()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val pullRefreshState = rememberPullToRefreshState()

    val enabledMsg = appStringResource(R.string.folkzygisk_enabled_next_boot)
    val disabledMsg = appStringResource(R.string.folkzygisk_disabled_next_boot)
    val installedMsg = appStringResource(R.string.folkzygisk_engine_installed)
    val recoveredMsg = appStringResource(R.string.folkzygisk_recovered)
    val resetMsg = appStringResource(R.string.folkzygisk_failures_reset)
    val recoverConfirmTitle = appStringResource(R.string.folkzygisk_recover_title)
    val recoverConfirmMessage = appStringResource(R.string.folkzygisk_recover_message)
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
                is FolkZygiskUiEvent.Info -> snackBarHost.showReplacingSnackbar(event.message)
                is FolkZygiskUiEvent.Error -> snackBarHost.showReplacingSnackbar(event.message)
            }
        }
    }

    Scaffold(
        topBar = {
            AppTopAppBar(
                title = { Text(appStringResource(R.string.folkzygisk_title)) },
                navigationIcon = {
                    AppBackButton(onClick = { navigator.pop() })
                },
                actions = {
                    TopBarIconPill(onClick = { viewModel.refresh(showIndicator = true) }) {
                        Icon(
                            imageVector = Icons.TwoTone.Refresh,
                            contentDescription = appStringResource(R.string.folkzygisk_refresh),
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
            val status = uiState.status
            val abiSectionTitle = appStringResource(R.string.folkzygisk_abi_section)
            val modulesSectionTitle = appStringResource(R.string.folkzygisk_modules_section, status.modules.size)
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
                    if (!uiState.loadError.isNullOrBlank()) {
                        item {
                            WarningCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = ScreenEdgePadding)
                                    .padding(bottom = 12.dp),
                                message = uiState.loadError.orEmpty(),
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

                    if (status.externalProviders.isNotEmpty()) {
                        item {
                            WarningCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = ScreenEdgePadding)
                                    .padding(bottom = 12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                message = appStringResource(
                                    R.string.folkzygisk_external_provider_warning,
                                    status.externalProviders.joinToString(", "),
                                ),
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

                    if (status.startupBlocked) {
                        item {
                            val detail = status.startupFailureDetail ?: status.startupFailureCode ?: ""
                            WarningCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = ScreenEdgePadding)
                                    .padding(bottom = 12.dp),
                                message = appStringResource(
                                    R.string.folkzygisk_startup_blocked_warning,
                                    status.startupFailures,
                                    detail,
                                ),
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

                    if (status.rebootRequired == true) {
                        item {
                            WarningCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = ScreenEdgePadding)
                                    .padding(bottom = 12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                message = appStringResource(R.string.folkzygisk_reboot_required),
                                icon = {
                                    Icon(
                                        imageVector = Icons.TwoTone.RestartAlt,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                            )
                        }
                    }

                    item {
                        SegmentedColumn(
                            title = appStringResource(R.string.folkzygisk_config_section),
                            content = {
                                item {
                                    val toggleSummary = if (!status.canEnable && !status.enabled) {
                                        appStringResource(
                                            R.string.folkzygisk_blocked_summary,
                                            status.enableBlockers.joinToString(", "),
                                        )
                                    } else {
                                        appStringResource(R.string.folkzygisk_enable_summary)
                                    }
                                    SettingsSwitchWidget(
                                        icon = Icons.TwoTone.Security,
                                        title = appStringResource(R.string.folkzygisk_enable_title),
                                        description = toggleSummary,
                                        checked = status.enabled,
                                        enabled = !uiState.isOperating && (status.enabled || status.canEnable),
                                        onCheckedChange = { enable ->
                                            viewModel.toggleEnabled(
                                                enabled = enable,
                                                successMessage = if (enable) enabledMsg else disabledMsg,
                                            )
                                        },
                                    )
                                }

                                item {
                                    val injectionLabel = when (status.injectionState.lowercase()) {
                                        "active" -> appStringResource(R.string.folkzygisk_state_active)
                                        "partial" -> appStringResource(R.string.folkzygisk_state_partial)
                                        "starting" -> appStringResource(R.string.folkzygisk_state_starting)
                                        "external" -> appStringResource(R.string.folkzygisk_state_external)
                                        else -> appStringResource(R.string.folkzygisk_state_inactive)
                                    }
                                    val runtimePid = status.runtime?.monitorPid?.takeIf { it > 0 }?.let { " · PID $it" }.orEmpty()
                                    SettingsBaseWidget(
                                        icon = Icons.TwoTone.VerifiedUser,
                                        title = appStringResource(R.string.folkzygisk_runtime_state_title),
                                        description = "$injectionLabel$runtimePid",
                                        onClick = {},
                                    ) {
                                        StatusTagCoui(
                                            label = injectionLabel,
                                            backgroundColor = if (status.isActive) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.secondaryContainer
                                            },
                                            contentColor = if (status.isActive) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSecondaryContainer
                                            },
                                        )
                                    }
                                }

                                item {
                                    val versionText = status.engine.installedVersion
                                        ?: appStringResource(R.string.folkzygisk_engine_not_installed)
                                    val matchText = when (status.engine.matchesEmbeddedAssets) {
                                        true -> " · ${appStringResource(R.string.folkzygisk_engine_up_to_date)}"
                                        false -> " · ${appStringResource(R.string.folkzygisk_engine_update_available)}"
                                        null -> ""
                                    }
                                    SettingsBaseWidget(
                                        icon = Icons.TwoTone.Memory,
                                        title = appStringResource(R.string.folkzygisk_engine_title),
                                        description = "$versionText$matchText",
                                        onClick = {},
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
                            if (status.engine.canInstall && status.engine.matchesEmbeddedAssets != true) {
                                ManagerActionButton(
                                    modifier = Modifier.weight(1f),
                                    style = CouiButtonStyle.Primary,
                                    enabled = !uiState.isOperating,
                                    onClick = { viewModel.installEngine(installedMsg) },
                                ) {
                                    Icon(
                                        imageVector = Icons.TwoTone.Download,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(appStringResource(R.string.folkzygisk_install_engine))
                                }
                            }

                            if (status.startupBlocked || status.startupFailures > 0) {
                                ManagerActionButton(
                                    modifier = Modifier.weight(1f),
                                    style = CouiButtonStyle.Secondary,
                                    enabled = !uiState.isOperating,
                                    onClick = {
                                        scope.launch {
                                            val result = confirmDialog.awaitConfirm(
                                                title = recoverConfirmTitle,
                                                content = recoverConfirmMessage,
                                                confirm = confirmLabel,
                                                dismiss = cancelLabel,
                                            )
                                            if (result == ConfirmResult.Confirmed) {
                                                viewModel.recover(recoveredMsg)
                                            }
                                        }
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.TwoTone.Healing,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(appStringResource(R.string.folkzygisk_recover_action))
                                }

                                ManagerActionButton(
                                    modifier = Modifier.weight(1f),
                                    style = CouiButtonStyle.Transparent,
                                    enabled = !uiState.isOperating,
                                    onClick = { viewModel.resetFailures(resetMsg) },
                                ) {
                                    Text(appStringResource(R.string.folkzygisk_reset_failures))
                                }
                            }
                        }
                    }

                    val abis = status.runtime?.abis.orEmpty()
                    if (abis.isNotEmpty()) {
                        item { Spacer(Modifier.height(12.dp)) }
                        lazySegmentColumn(
                            items = abis,
                            title = abiSectionTitle,
                            key = { _, abi -> abi.abi },
                        ) { _, abi ->
                            val summary = buildString {
                                append(
                                    if (abi.injected) {
                                        appStringResource(R.string.folkzygisk_abi_injected)
                                    } else {
                                        appStringResource(R.string.folkzygisk_abi_waiting)
                                    },
                                )
                                if (abi.zygotePid > 0) append(" · zygote ${abi.zygotePid}")
                                if (abi.daemonPid > 0) append(" · daemon ${abi.daemonPid}")
                                if (abi.reason.isNotBlank()) append(" (${abi.reason})")
                            }
                            SettingsBaseWidget(
                                icon = Icons.TwoTone.Build,
                                title = abi.abi,
                                description = summary,
                                onClick = {},
                            )
                        }
                    }

                    if (status.modules.isNotEmpty()) {
                        item { Spacer(Modifier.height(12.dp)) }
                        lazySegmentColumn(
                            items = status.modules,
                            title = modulesSectionTitle,
                            key = { _, mod -> mod.id },
                        ) { _, mod ->
                            SettingsBaseWidget(
                                icon = Icons.TwoTone.Extension,
                                title = mod.name,
                                description = "${mod.id} · ${mod.abis.joinToString(", ")}",
                                onClick = {},
                            )
                        }
                    }
                }
            }
        }
    }
}
