package org.bakasu.bakasu.ui.screen.susfs.subpages

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.Info
import androidx.compose.material.icons.twotone.RestartAlt
import androidx.compose.material.icons.twotone.Restore
import androidx.compose.material.icons.twotone.Save
import androidx.compose.material.icons.twotone.Settings
import androidx.compose.material.icons.twotone.TaskAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.dialog.Dialog as CouiDialog
import com.itos.coui.theme.CouiTheme
import kotlinx.coroutines.launch
import org.bakasu.bakasu.R
import org.bakasu.bakasu.domain.model.SuSFSStatusInfo
import org.bakasu.bakasu.ui.component.WarningCard
import org.bakasu.bakasu.ui.component.dialog.rememberCouiWindowBackdrop
import org.bakasu.bakasu.ui.component.settings.SegmentedColumn
import org.bakasu.bakasu.ui.component.settings.SettingsBaseWidget
import org.bakasu.bakasu.ui.component.settings.SettingsJumpPageWidget
import org.bakasu.bakasu.ui.component.settings.SettingsSwitchWidget
import org.bakasu.bakasu.ui.screen.susfs.RegisterSuSFSRefresh
import org.bakasu.bakasu.ui.screen.susfs.SuSFSRefreshRegistrar
import org.bakasu.bakasu.ui.theme.ScreenEdgePadding
import org.bakasu.bakasu.ui.util.LocalSnackbarHost
import org.bakasu.bakasu.ui.util.appStringResource
import org.bakasu.bakasu.ui.util.showReplacingSnackbar
import org.bakasu.bakasu.ui.viewmodel.SuSFSUiAction
import org.bakasu.bakasu.ui.viewmodel.SuSFSViewModel
import org.bakasu.bakasu.ui.viewmodel.awaitSuSFSBoolean
import org.bakasu.bakasu.ui.viewmodel.awaitSuSFSStatusInfo
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun StatusTab(
    nestedScrollConnection: NestedScrollConnection,
    innerPadding: PaddingValues,
    onRegisterRefresh: SuSFSRefreshRegistrar,
    configEnabled: Boolean,
    configEnabledLoaded: Boolean,
    onConfigEnabledChange: (Boolean) -> Unit,
    onConfigRestored: () -> Unit,
) {
    val configHelper = koinViewModel<SuSFSViewModel>()
    var statusInfo by remember { mutableStateOf(SuSFSStatusInfo("", "", "")) }

    RegisterSuSFSRefresh(onRegisterRefresh) { _, forceRefresh ->
        statusInfo = awaitSuSFSStatusInfo(configHelper, forceRefresh)
            ?: SuSFSStatusInfo("", "", "")
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(nestedScrollConnection),
    ) {
        item {
            Spacer(Modifier.height(innerPadding.calculateTopPadding()))
        }

        item {
            AnimatedVisibility(
                visible = configEnabledLoaded && !configEnabled,
            ) {
                WarningCard(
                    modifier = Modifier.padding(horizontal = ScreenEdgePadding, vertical = 8.dp),
                    message = appStringResource(R.string.susfs_config_disable_warning),
                )
            }
        }

        item {
            SegmentedColumn {
                item {
                    SettingsSwitchWidget(
                        icon = Icons.TwoTone.Save,
                        title = appStringResource(R.string.susfs_enable_config),
                        description = appStringResource(R.string.susfs_enable_config_summary),
                        checked = configEnabled,
                        enabled = configEnabledLoaded,
                        onCheckedChange = onConfigEnabledChange,
                    )
                }
                item {
                    SettingsBaseWidget(
                        icon = Icons.TwoTone.Info,
                        title = appStringResource(R.string.susfs_status_version),
                        description = statusInfo.version.ifBlank {
                            appStringResource(R.string.susfs_status_no_data)
                        },
                    )
                }
                item {
                    SettingsBaseWidget(
                        icon = Icons.TwoTone.Settings,
                        title = appStringResource(R.string.susfs_status_variant),
                        description = statusInfo.variant.ifBlank {
                            appStringResource(R.string.susfs_status_no_data)
                        },
                    )
                }
                item {
                    SettingsBaseWidget(
                        icon = Icons.TwoTone.TaskAlt,
                        title = appStringResource(R.string.susfs_status_enabled_features),
                        description = statusInfo.enabledFeatures.ifBlank {
                            appStringResource(R.string.susfs_status_no_data)
                        },
                    )
                }
            }
        }

        item {
            BackupRestoreSection(onConfigRestored = onConfigRestored)
        }

        item {
            Spacer(Modifier.height(innerPadding.calculateBottomPadding()))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupRestoreSection(
    onConfigRestored: () -> Unit,
) {
    val configHelper = koinViewModel<SuSFSViewModel>()
    val snackbarHost = LocalSnackbarHost.current
    val scope = rememberCoroutineScope()

    var showImportConfirm by remember { mutableStateOf(false) }
    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }

    val exportTitle = appStringResource(R.string.susfs_backup_export)
    val exportDesc = appStringResource(R.string.susfs_backup_description)
    val importTitle = appStringResource(R.string.susfs_backup_import)
    val importDesc = appStringResource(R.string.susfs_restore_description)
    val exportSuccessMsg = appStringResource(R.string.susfs_backup_export_success)
    val exportFailedMsg = appStringResource(R.string.susfs_backup_export_failed)
    val importSuccessMsg = appStringResource(R.string.susfs_backup_import_success)
    val importFailedMsg = appStringResource(R.string.susfs_backup_import_failed)
    val restoreDefaultTitle = appStringResource(R.string.susfs_backup_restore_default)
    val restoreDefaultDesc = appStringResource(R.string.susfs_backup_restore_default_desc)
    val confirmTitle = appStringResource(R.string.susfs_backup_import_confirm_title)
    val confirmMsg = appStringResource(R.string.susfs_backup_import_confirm_message)
    val importLabel = appStringResource(R.string.susfs_backup_import_label)
    val cancelLabel = appStringResource(R.string.susfs_entry_cancel)
    val operationSuccessMsg = appStringResource(R.string.susfs_operation_success)
    val operationFailedMsg = appStringResource(R.string.susfs_operation_failed)

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = awaitSuSFSBoolean(configHelper) { reply ->
                SuSFSUiAction.ExportConfig(uri.toString(), reply)
            }
            scope.launch {
                snackbarHost.showReplacingSnackbar(if (ok) exportSuccessMsg else exportFailedMsg)
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        pendingImportUri = uri
        showImportConfirm = true
    }

    SegmentedColumn {
        item {
            SettingsJumpPageWidget(
                icon = Icons.TwoTone.Save,
                title = exportTitle,
                description = exportDesc,
                onClick = {
                    exportLauncher.launch("susfs_backup.json")
                },
            )
        }
        item {
            SettingsJumpPageWidget(
                icon = Icons.TwoTone.Restore,
                title = importTitle,
                description = importDesc,
                onClick = {
                    importLauncher.launch(arrayOf("application/json"))
                },
            )
        }
        item {
            RestoreDefaultRow(
                title = restoreDefaultTitle,
                description = restoreDefaultDesc,
                snackbarHost = snackbarHost,
                operationSuccessMsg = operationSuccessMsg,
                operationFailedMsg = operationFailedMsg,
                onConfigRestored = onConfigRestored,
            )
        }
    }

    if (showImportConfirm) {
        val backdrop = rememberCouiWindowBackdrop()
        CouiDialog(
            visible = true,
            onDismissRequest = {
                showImportConfirm = false
                pendingImportUri = null
            },
            title = confirmTitle,
            message = confirmMsg,
            confirmAction = CouiDialogAction(
                text = importLabel,
                onClick = {
                    val uri = pendingImportUri
                    showImportConfirm = false
                    pendingImportUri = null
                    if (uri != null) {
                        scope.launch {
                            val ok = awaitSuSFSBoolean(configHelper) { reply ->
                                SuSFSUiAction.ImportConfig(uri.toString(), reply)
                            }
                            if (ok) {
                                onConfigRestored()
                            }
                            scope.launch {
                                snackbarHost.showReplacingSnackbar(if (ok) importSuccessMsg else importFailedMsg)
                            }
                        }
                    }
                },
                style = CouiButtonStyle.Primary,
            ),
            dismissAction = CouiDialogAction(
                text = cancelLabel,
                onClick = {
                    showImportConfirm = false
                    pendingImportUri = null
                },
            ),
            backdrop = backdrop,
            material = if (backdrop != null && CouiDialogDefaults.isMaterialSupported()) {
                CouiDialogDefaults.material(CouiTheme.isDark)
            } else {
                null
            },
        )
    }
}

@Composable
private fun RestoreDefaultRow(
    title: String,
    description: String,
    snackbarHost: SnackbarHostState,
    operationSuccessMsg: String,
    operationFailedMsg: String,
    onConfigRestored: () -> Unit,
) {
    val configHelper = koinViewModel<SuSFSViewModel>()
    val scope = rememberCoroutineScope()
    SettingsJumpPageWidget(
        icon = Icons.TwoTone.RestartAlt,
        title = title,
        description = description,
        onClick = {
            scope.launch {
                val ok = awaitSuSFSBoolean(configHelper) { reply ->
                    SuSFSUiAction.RestoreDefault(reply)
                }
                if (ok) {
                    onConfigRestored()
                }
                snackbarHost.showReplacingSnackbar(if (ok) operationSuccessMsg else operationFailedMsg)
            }
        },
    )
}
