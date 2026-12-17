package org.bakasu.bakasu.ui.screen.zygisk

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.dialog.Dialog as CouiDialog
import com.itos.coui.theme.CouiTheme
import org.bakasu.bakasu.R
import org.bakasu.bakasu.domain.model.FolkZygiskAction
import org.bakasu.bakasu.ui.component.coui.ManagerPageScaffold
import org.bakasu.bakasu.ui.component.coui.ManagerTopBarButton
import org.bakasu.bakasu.ui.component.dialog.rememberCouiWindowBackdrop
import org.bakasu.bakasu.ui.component.settings.SegmentedColumn
import org.bakasu.bakasu.ui.component.settings.SettingsBaseWidget
import org.bakasu.bakasu.ui.component.settings.SettingsSwitchWidget
import org.bakasu.bakasu.ui.navigation.LocalNavigator
import org.bakasu.bakasu.ui.util.appStringResource
import org.bakasu.bakasu.ui.viewmodel.FolkZygiskViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun FolkZygiskScreen() {
    val navigator = LocalNavigator.current
    val viewModel = koinViewModel<FolkZygiskViewModel>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val status = state.status
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var pendingAction by remember { mutableStateOf<FolkZygiskAction?>(null) }

    pendingAction?.let { action ->
        val backdrop = rememberCouiWindowBackdrop()
        CouiDialog(
            visible = true,
            onDismissRequest = { pendingAction = null },
            title = appStringResource(action.titleRes),
            message = appStringResource(action.summaryRes),
            confirmAction = CouiDialogAction(
                text = appStringResource(R.string.confirm),
                onClick = {
                    pendingAction = null
                    viewModel.apply(action)
                },
                style = CouiButtonStyle.Primary,
            ),
            dismissAction = CouiDialogAction(
                text = appStringResource(android.R.string.cancel),
                onClick = { pendingAction = null },
            ),
            dark = CouiTheme.isDark,
            backdrop = backdrop,
            material = if (backdrop != null && CouiDialogDefaults.isMaterialSupported()) {
                CouiDialogDefaults.material(CouiTheme.isDark)
            } else {
                null
            },
        ) {}
    }

    ManagerPageScaffold(
        title = appStringResource(R.string.settings_folk_zygisk),
        onBack = { navigator.pop() },
        actions = {
            ManagerTopBarButton(onClick = { viewModel.refresh() }, enabled = !state.busy) {
                Icon(Icons.Filled.Refresh, appStringResource(R.string.nomount_refresh))
            }
        },
    ) { contentModifier ->
        Column(
            modifier = contentModifier.padding(bottom = 16.dp + bottomInset),
        ) {
            SegmentedColumn(title = appStringResource(R.string.folkzygisk_status_title)) {
                item {
                    val phaseTitle = when {
                        status == null && state.readError -> appStringResource(R.string.folkzygisk_read_error)
                        status == null -> appStringResource(R.string.selinux_status_unknown)
                        status.injectionState == "injected" -> appStringResource(R.string.folkzygisk_injected)
                        status.injectionState == "partial" -> appStringResource(R.string.folkzygisk_partial)
                        status.externalProviders.isNotEmpty() -> appStringResource(R.string.folkzygisk_external)
                        status.startupBlocked -> appStringResource(R.string.folkzygisk_startup_protection)
                        !status.engineAvailable -> appStringResource(R.string.folkzygisk_engine_missing)
                        status.enabled && status.pendingRestart -> appStringResource(R.string.folkzygisk_reboot_required)
                        status.enabled -> appStringResource(R.string.folkzygisk_enabled_label)
                        else -> appStringResource(R.string.folkzygisk_disabled_label)
                    }
                    val desc = buildList {
                        status?.engineVersion?.let { add("Engine v$it") }
                        if (status != null) {
                            add("State: ${status.injectionState}")
                            if (status.startupFailures > 0L) {
                                add("Startup failures: ${status.startupFailures}")
                            }
                            status.startupFailureDetail?.let { add(it) }
                            if (status.externalProviders.isNotEmpty()) {
                                add(
                                    appStringResource(
                                        R.string.folkzygisk_external_providers_list,
                                        status.externalProviders.joinToString(", "),
                                    ),
                                )
                            }
                        }
                    }.joinToString("\n").ifBlank { null }

                    SettingsBaseWidget(
                        icon = Icons.Filled.Memory,
                        title = phaseTitle,
                        description = desc,
                        isError = state.readError || status?.startupBlocked == true,
                    )
                }

                item {
                    SettingsSwitchWidget(
                        icon = Icons.Filled.Extension,
                        title = appStringResource(R.string.settings_folk_zygisk),
                        description = appStringResource(R.string.settings_folk_zygisk_summary),
                        enabled = !state.busy && state.canToggle,
                        checked = status?.enabled == true,
                        onCheckedChange = { enable ->
                            pendingAction = if (enable) FolkZygiskAction.Enable else FolkZygiskAction.Disable
                        },
                    )
                }
            }

            if (state.messageRes != null) {
                SegmentedColumn {
                    item {
                        SettingsBaseWidget(
                            title = appStringResource(state.messageRes!!),
                            descriptionColor = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            if (status != null && status.runtimeAbis.isNotEmpty()) {
                SegmentedColumn(title = appStringResource(R.string.folkzygisk_runtime_abis)) {
                    status.runtimeAbis.forEach { (bits, abi) ->
                        item(key = "abi-$bits") {
                            val abiState = when {
                                !abi.supported -> appStringResource(R.string.home_unsupported)
                                abi.injected -> appStringResource(R.string.folkzygisk_injected)
                                else -> appStringResource(R.string.folkzygisk_unverified)
                            }
                            val extra = buildList {
                                if (abi.daemonPid > 0) add("daemon=${abi.daemonPid}")
                                if (abi.zygotePid > 0) add("zygote=${abi.zygotePid}")
                                if (abi.reason.isNotBlank() && !abi.injected) add(abi.reason)
                            }.joinToString(" • ")
                            SettingsBaseWidget(
                                icon = Icons.Filled.Code,
                                title = "$bits-bit: $abiState",
                                description = extra.ifBlank { null },
                            )
                        }
                    }
                }
            }

            if (status != null && status.modules.isNotEmpty()) {
                SegmentedColumn(title = appStringResource(R.string.folkzygisk_modules_title)) {
                    status.modules.forEach { mod ->
                        item(key = "fz-mod-${mod.id}") {
                            SettingsBaseWidget(
                                icon = Icons.Filled.Extension,
                                title = if (mod.name == mod.id) mod.id else "${mod.name} (${mod.id})",
                                description = mod.abis.joinToString(" / ").ifBlank { null },
                            )
                        }
                    }
                }
            }

            if (state.actions.isNotEmpty()) {
                SegmentedColumn(title = appStringResource(R.string.folkzygisk_maintenance_title)) {
                    state.actions.forEach { action ->
                        item(key = "fz-act-${action.name}") {
                            val icon = when (action) {
                                FolkZygiskAction.Recover -> Icons.Filled.Build
                                FolkZygiskAction.Reset -> Icons.Filled.RestartAlt
                                FolkZygiskAction.Install -> Icons.Filled.Download
                                else -> Icons.Filled.Extension
                            }
                            SettingsBaseWidget(
                                icon = icon,
                                title = appStringResource(action.titleRes),
                                description = appStringResource(action.summaryRes),
                                enabled = !state.busy,
                                onClick = { pendingAction = action },
                            )
                        }
                    }
                }
            }
        }
    }
}
