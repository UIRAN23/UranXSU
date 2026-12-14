package org.bakasu.bakasu.ui.screen.nomount

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.button.CouiButtonDefaults
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.Dialog as CouiDialog
import com.itos.coui.shape.CouiShape
import com.itos.coui.theme.CouiTheme
import org.bakasu.bakasu.R
import org.bakasu.bakasu.domain.model.MountMode
import org.bakasu.bakasu.domain.model.NomountDriverState
import org.bakasu.bakasu.ui.component.coui.ManagerActionButton
import org.bakasu.bakasu.ui.component.coui.ManagerPageScaffold
import org.bakasu.bakasu.ui.component.coui.ManagerTopBarButton
import org.bakasu.bakasu.ui.component.settings.SegmentedColumn
import org.bakasu.bakasu.ui.component.settings.SettingsBaseWidget
import org.bakasu.bakasu.ui.component.settings.SettingsJumpPageWidget
import org.bakasu.bakasu.ui.component.settings.SettingsSwitchWidget
import org.bakasu.bakasu.ui.navigation.LocalNavigator
import org.bakasu.bakasu.ui.navigation.Route
import org.bakasu.bakasu.ui.viewmodel.NomountViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun NomountScreen() {
    val navigator = LocalNavigator.current
    val viewModel = koinViewModel<NomountViewModel>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var confirmClearAll by remember { mutableStateOf(false) }
    var confirmEnableNomount by remember { mutableStateOf(false) }
    var showRulesDialog by remember { mutableStateOf(false) }

    if (confirmEnableNomount) {
        CouiDialog(
            visible = true,
            onDismissRequest = { confirmEnableNomount = false },
            title = stringResource(R.string.settings_mount_mode_nomount),
            message = stringResource(R.string.settings_mount_nomount_confirm),
            confirmAction = CouiDialogAction(
                text = stringResource(R.string.confirm),
                onClick = {
                    confirmEnableNomount = false
                    viewModel.enableNomount()
                },
            ),
            dismissAction = CouiDialogAction(
                text = stringResource(android.R.string.cancel),
                onClick = { confirmEnableNomount = false },
            ),
            dark = CouiTheme.isDark,
        ) {}
    }

    if (confirmClearAll) {
        CouiDialog(
            visible = true,
            onDismissRequest = { confirmClearAll = false },
            title = stringResource(R.string.nomount_clear_all),
            message = stringResource(R.string.nomount_clear_all_confirm),
            confirmAction = CouiDialogAction(
                text = stringResource(R.string.confirm),
                onClick = {
                    confirmClearAll = false
                    viewModel.clearEverything()
                },
            ),
            dismissAction = CouiDialogAction(
                text = stringResource(android.R.string.cancel),
                onClick = { confirmClearAll = false },
            ),
            dark = CouiTheme.isDark,
        ) {}
    }

    if (showRulesDialog) {
        Dialog(
            onDismissRequest = { showRulesDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                shape = CouiShape(24.dp),
                color = CouiTheme.colorScheme.card,
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = stringResource(R.string.nomount_active_rules),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = state.rulesJsonPreview.ifBlank { "[]" },
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp)
                            .verticalScroll(rememberScrollState())
                            .horizontalScroll(rememberScrollState()),
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        ManagerActionButton(
                            onClick = { showRulesDialog = false },
                            style = CouiButtonStyle.Primary,
                            colors = CouiButtonDefaults.primaryColors(),
                        ) {
                            Text(stringResource(android.R.string.ok))
                        }
                    }
                }
            }
        }
    }

    ManagerPageScaffold(
        title = stringResource(R.string.settings_nomount),
        onBack = { navigator.pop() },
        actions = {
            ManagerTopBarButton(onClick = { viewModel.refresh() }, enabled = !state.isWriting) {
                Icon(Icons.Filled.Refresh, stringResource(R.string.nomount_refresh))
            }
        },
    ) { contentModifier ->
        Column(
            modifier = contentModifier.padding(bottom = 16.dp + bottomInset),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (viewModel.shouldShowSetup()) {
                SegmentedColumn(title = stringResource(R.string.nomount_setup_title)) {
                    item {
                        SettingsBaseWidget(
                            icon = Icons.Filled.Build,
                            title = stringResource(R.string.settings_mount_mode_nomount),
                            description = state.mountStatus?.bootWarning
                                ?: stringResource(R.string.settings_mount_mode_nomount_summary),
                            enabled = !state.isWriting,
                            onClick = { confirmEnableNomount = true },
                        ) {
                            ManagerActionButton(
                                onClick = { confirmEnableNomount = true },
                                enabled = !state.isWriting,
                                style = CouiButtonStyle.Primary,
                                colors = CouiButtonDefaults.primaryColors(),
                            ) {
                                Text(stringResource(R.string.enable))
                            }
                        }
                    }
                }
            }

            val status = state.status
            SegmentedColumn(title = stringResource(R.string.nomount_driver_status)) {
                item {
                    val driverLabel = when (status?.driverState) {
                        NomountDriverState.READY -> stringResource(R.string.nomount_state_ready)

                        NomountDriverState.OUTDATED -> stringResource(R.string.nomount_state_outdated)

                        NomountDriverState.ABSENT -> stringResource(R.string.nomount_state_absent)

                        null -> if (state.readError) {
                            stringResource(R.string.nomount_read_error)
                        } else {
                            stringResource(R.string.selinux_status_unknown)
                        }
                    }
                    val detailParts = buildList {
                        status?.driverKind?.let { add("Backend: $it") }
                        status?.driverVersion?.let { add("v$it") }
                        state.mountStatus?.let { mount ->
                            add(
                                if (mount.configuredMode == MountMode.NOMOUNT) {
                                    "Mode: Built-in NoMount (Virtual Metamodule=${mount.nomountMetaEmulated})"
                                } else {
                                    "Mode: ${mount.configuredMode.token}"
                                },
                            )
                        }
                        status?.unavailableCode?.let { code ->
                            val extra = status.unavailableDetail?.let { " ($it)" }.orEmpty()
                            add("Reason: $code$extra")
                        }
                    }
                    SettingsBaseWidget(
                        icon = Icons.Filled.Layers,
                        title = driverLabel,
                        description = detailParts.joinToString("\n").ifBlank { null },
                        isError = state.readError || status?.driverState == NomountDriverState.ABSENT,
                    )
                }

                if (status != null) {
                    item {
                        SettingsBaseWidget(
                            icon = Icons.Filled.Code,
                            title = stringResource(R.string.nomount_rules_summary),
                            description = stringResource(
                                R.string.nomount_rules_summary_desc,
                                status.rulesApplied,
                                status.rulesExpected,
                                status.kernelRules,
                            ),
                            onClick = {
                                viewModel.loadRulesPreview()
                                showRulesDialog = true
                            },
                        )
                    }
                }
            }

            SegmentedColumn(title = stringResource(R.string.nomount_actions_title)) {
                item {
                    SettingsBaseWidget(
                        icon = Icons.Filled.PlayArrow,
                        title = stringResource(R.string.nomount_inject_rules),
                        description = stringResource(R.string.nomount_inject_rules_summary),
                        enabled = !state.isWriting && status?.apiOk == true,
                        onClick = { viewModel.injectRules() },
                    )
                }
                item {
                    SettingsBaseWidget(
                        icon = Icons.Filled.CleaningServices,
                        title = stringResource(R.string.nomount_clear_rules),
                        description = stringResource(R.string.nomount_clear_rules_summary),
                        enabled = !state.isWriting && status?.apiOk == true,
                        onClick = { viewModel.clearRules() },
                    )
                }
                item {
                    SettingsBaseWidget(
                        icon = Icons.Filled.DeleteSweep,
                        title = stringResource(R.string.nomount_clear_all),
                        description = stringResource(R.string.nomount_clear_all_summary),
                        enabled = !state.isWriting && status?.apiOk == true,
                        isError = true,
                        onClick = { confirmClearAll = true },
                    )
                }
            }

            if (status != null && status.modules.isNotEmpty()) {
                SegmentedColumn(title = stringResource(R.string.nomount_modules_title)) {
                    status.modules.forEach { mod ->
                        item(key = "nm-${mod.id}") {
                            SettingsBaseWidget(
                                title = mod.id,
                                description = stringResource(R.string.nomount_module_rules_count, mod.rules),
                                enabled = !state.isWriting,
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    ManagerActionButton(
                                        onClick = { viewModel.hotLoad(mod.id) },
                                        enabled = !state.isWriting,
                                        style = CouiButtonStyle.Secondary,
                                        colors = CouiButtonDefaults.secondaryColors(),
                                    ) {
                                        Text(stringResource(R.string.nomount_hot_load))
                                    }
                                    ManagerActionButton(
                                        onClick = { viewModel.hotUnload(mod.id) },
                                        enabled = !state.isWriting,
                                        style = CouiButtonStyle.Secondary,
                                        colors = CouiButtonDefaults.secondaryColors(),
                                    ) {
                                        Text(stringResource(R.string.nomount_hot_unload))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            SegmentedColumn(title = stringResource(R.string.nomount_visibility_title)) {
                item {
                    SettingsSwitchWidget(
                        icon = Icons.Filled.VisibilityOff,
                        title = stringResource(R.string.nomount_isolated_uids),
                        description = stringResource(R.string.nomount_isolated_uids_summary),
                        enabled = !state.isWriting && status?.apiOk == true,
                        checked = status?.isolatedBlocked == true,
                        onCheckedChange = { viewModel.setIsolated(it) },
                    )
                }
                item {
                    SettingsJumpPageWidget(
                        icon = Icons.Filled.VisibilityOff,
                        title = stringResource(R.string.nomount_exclusions_title),
                        description = stringResource(
                            R.string.nomount_exclusions_summary,
                            status?.uids?.size ?: 0,
                        ),
                        onClick = {
                            viewModel.loadApps()
                            navigator.push(Route.NomountExclusions)
                        },
                    )
                }
            }
        }
    }
}
