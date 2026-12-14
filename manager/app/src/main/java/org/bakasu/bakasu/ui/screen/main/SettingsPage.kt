package org.bakasu.bakasu.ui.screen.main

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.twotone.Article
import androidx.compose.material.icons.automirrored.twotone.Undo
import androidx.compose.material.icons.twotone.Adb
import androidx.compose.material.icons.twotone.BugReport
import androidx.compose.material.icons.twotone.Computer
import androidx.compose.material.icons.twotone.Delete
import androidx.compose.material.icons.twotone.DeleteForever
import androidx.compose.material.icons.twotone.ElectricalServices
import androidx.compose.material.icons.twotone.Extension
import androidx.compose.material.icons.twotone.Fence
import androidx.compose.material.icons.twotone.Folder
import androidx.compose.material.icons.twotone.FolderDelete
import androidx.compose.material.icons.twotone.FolderOff
import androidx.compose.material.icons.twotone.Info
import androidx.compose.material.icons.twotone.Policy
import androidx.compose.material.icons.twotone.RemoveCircle
import androidx.compose.material.icons.twotone.RemoveModerator
import androidx.compose.material.icons.twotone.RestartAlt
import androidx.compose.material.icons.twotone.Save
import androidx.compose.material.icons.twotone.Science
import androidx.compose.material.icons.twotone.Security
import androidx.compose.material.icons.twotone.Settings
import androidx.compose.material.icons.twotone.Share
import androidx.compose.material.icons.twotone.Update
import androidx.compose.material.icons.twotone.VerifiedUser
import androidx.compose.material.icons.twotone.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.button.CouiButtonDefaults
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.shape.CouiShape
import com.itos.coui.theme.CouiTheme
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.bakasu.bakasu.BuildConfig
import org.bakasu.bakasu.R
import org.bakasu.bakasu.domain.model.MountMode
import org.bakasu.bakasu.domain.model.NomountDriverState
import org.bakasu.bakasu.domain.usecase.GenerateBugreportUseCase
import org.bakasu.bakasu.ui.component.AppTopAppBar
import org.bakasu.bakasu.ui.component.ConfirmResult
import org.bakasu.bakasu.ui.component.SwipeableSnackbarHost
import org.bakasu.bakasu.ui.component.coui.ManagerActionButton
import org.bakasu.bakasu.ui.component.coui.ManagerTextButtonMinWidth
import org.bakasu.bakasu.ui.component.rememberConfirmDialog
import org.bakasu.bakasu.ui.component.rememberLoadingDialog
import org.bakasu.bakasu.ui.component.settings.SegmentedColumn
import org.bakasu.bakasu.ui.component.settings.SettingsBaseWidget
import org.bakasu.bakasu.ui.component.settings.SettingsChooseWidget
import org.bakasu.bakasu.ui.component.settings.SettingsJumpPageWidget
import org.bakasu.bakasu.ui.component.settings.SettingsSwitchWidget
import org.bakasu.bakasu.ui.navigation.LocalNavigator
import org.bakasu.bakasu.ui.navigation.Route
import org.bakasu.bakasu.ui.theme.blurSource
import org.bakasu.bakasu.ui.util.LocalSnackbarHost
import org.bakasu.bakasu.ui.util.showReplacingSnackbar
import org.bakasu.bakasu.ui.viewmodel.HomeViewModel
import org.bakasu.bakasu.ui.viewmodel.SettingsUiAction
import org.bakasu.bakasu.ui.viewmodel.SettingsUiEvent
import org.bakasu.bakasu.ui.viewmodel.SettingsViewModel
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/**
 * @author ShirkNeko
 * @date 2025/9/29.
 */

private val SPACING_MEDIUM = 8.dp
private val SPACING_LARGE = 16.dp

@SuppressLint("LocalContextGetResourceValueCall")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsPage(bottomPadding: Dp) {
    val navigator = LocalNavigator.current
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val snackBarHost = LocalSnackbarHost.current
    val settingsViewModel = koinViewModel<SettingsViewModel>()
    val homeViewModel = koinViewModel<HomeViewModel>()
    val generateBugreport = koinInject<GenerateBugreportUseCase>()
    val uiState by settingsViewModel.uiState.collectAsStateWithLifecycle()
    val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        settingsViewModel.dispatch(SettingsUiAction.LoadFeatureSettings)
    }

    Scaffold(
        topBar = {
            TopBar(scrollBehavior = scrollBehavior)
        },
        snackbarHost = {
            SwipeableSnackbarHost(
                modifier = Modifier.padding(bottom = bottomPadding),
                hostState = snackBarHost,
            )
        },
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
    ) { innerPadding ->
        val loadingDialog = rememberLoadingDialog()
        var showBottomsheet by remember { mutableStateOf(false) }
        var showUnameSpoofDialog by remember { mutableStateOf(false) }
        val logSaved = stringResource(R.string.log_saved)
        val operationFailed = stringResource(R.string.operation_failed)
        val context = LocalContext.current
        val scope = rememberCoroutineScope()

        LaunchedEffect(settingsViewModel) {
            settingsViewModel.events.collect { event ->
                when (event) {
                    is SettingsUiEvent.Error -> if (event.message.isNotBlank()) {
                        snackBarHost.showReplacingSnackbar(event.message)
                    }

                    is SettingsUiEvent.Message -> {
                        val msg = if (event.formatArg != null) {
                            context.getString(event.stringResource, event.formatArg)
                        } else {
                            context.getString(event.stringResource)
                        }
                        snackBarHost.showReplacingSnackbar(msg)
                    }

                    SettingsUiEvent.RestartActivity -> Unit
                }
            }
        }
        val exportBugreportLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument("application/gzip"),
        ) { uri: Uri? ->
            if (uri == null) return@rememberLauncherForActivityResult
            scope.launch(Dispatchers.IO) {
                loadingDialog.show()
                val message = try {
                    val output = context.contentResolver.openOutputStream(uri)
                        ?: error("Failed to open output stream for $uri")
                    output.use { out ->
                        generateBugreport().inputStream().use { input ->
                            input.copyTo(out)
                        }
                    }
                    logSaved
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    e.message?.let { "$operationFailed: $it" } ?: operationFailed
                } finally {
                    loadingDialog.hide()
                }
                snackBarHost.showReplacingSnackbar(message)
            }
        }

        LazyColumn(
            modifier =
                Modifier
                    .nestedScroll(scrollBehavior.nestedScrollConnection)
                    .blurSource(),
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding() + 5.dp,
                start = 0.dp,
                end = 0.dp,
                bottom = innerPadding.calculateBottomPadding() + bottomPadding + 15.dp,
            ),
        ) {
            if (homeState.systemStatus.isRootAvailable) {
                item {
                    val mountModeOptions = listOf(
                        stringResource(R.string.mount_mode_nomount_title),
                        stringResource(R.string.mount_mode_metamodule_title),
                    )
                    val mountModeDescs = listOf(
                        stringResource(R.string.mount_mode_nomount_desc),
                        stringResource(R.string.mount_mode_metamodule_desc),
                    )
                    val mountSummary = buildString {
                        append(
                            if (uiState.mountMode == MountMode.NOMOUNT) {
                                mountModeOptions[0]
                            } else {
                                mountModeOptions[1]
                            },
                        )
                        val bootProvider = uiState.mountStatus?.bootProvider
                        val nextProvider = uiState.mountStatus?.nextProvider
                        if (bootProvider != null && nextProvider != null && bootProvider != nextProvider) {
                            append(" • ")
                            append(stringResource(R.string.settings_mount_mode_reboot_hint))
                        } else if (uiState.mountStatus?.metamoduleId != null && uiState.mountMode == MountMode.METAMODULE) {
                            append(" (${uiState.mountStatus?.metamoduleId})")
                        }
                    }
                    val nomountSummary = when (val nomount = uiState.nomountStatus) {
                        null -> stringResource(R.string.nomount_summary_default)

                        else -> when {
                            nomount.injected -> stringResource(
                                R.string.nomount_summary_active,
                                nomount.rulesApplied,
                                nomount.rulesExpected,
                            )

                            nomount.driverState == NomountDriverState.READY -> stringResource(
                                R.string.nomount_summary_ready,
                                nomount.rulesApplied,
                            )

                            else -> stringResource(R.string.nomount_summary_inactive)
                        }
                    }
                    val zygiskSummary = when (val zygisk = uiState.folkZygiskStatus) {
                        null -> stringResource(R.string.folk_zygisk_summary_default)

                        else -> when {
                            zygisk.externalProviders.isNotEmpty() -> stringResource(
                                R.string.folk_zygisk_summary_external,
                                zygisk.externalProviders.joinToString(),
                            )

                            zygisk.enabled -> stringResource(R.string.folk_zygisk_enabled)

                            else -> stringResource(R.string.folk_zygisk_disabled)
                        }
                    }
                    SegmentedColumn(
                        title = stringResource(R.string.settings_mount_and_zygisk),
                    ) {
                        item {
                            SettingsChooseWidget(
                                icon = Icons.TwoTone.Folder,
                                title = stringResource(R.string.settings_mount_mode_title),
                                description = mountSummary,
                                items = mountModeOptions,
                                itemDescriptions = mountModeDescs,
                                selectedIndex = if (uiState.mountMode == MountMode.NOMOUNT) 0 else 1,
                                enabled = !uiState.mountModeBusy,
                                onSelectedIndexChange = { index ->
                                    val selected = if (index == 0) MountMode.NOMOUNT else MountMode.METAMODULE
                                    settingsViewModel.dispatch(SettingsUiAction.SetMountMode(selected))
                                },
                            )
                        }

                        item {
                            SettingsJumpPageWidget(
                                icon = Icons.TwoTone.Folder,
                                title = stringResource(R.string.nomount_title),
                                description = nomountSummary,
                                onClick = { navigator.push(Route.Nomount) },
                            )
                        }

                        item {
                            SettingsJumpPageWidget(
                                icon = Icons.TwoTone.Extension,
                                title = stringResource(R.string.folk_zygisk_title),
                                description = zygiskSummary,
                                onClick = { navigator.push(Route.FolkZygisk) },
                            )
                        }
                    }
                }
            }

            // 配置卡片
            if (homeState.systemStatus.isFullFeatured) {
                item {
                    val modeItems = listOf(
                        stringResource(id = R.string.settings_mode_default),
                        stringResource(id = R.string.settings_mode_disable_until_reboot),
                        stringResource(id = R.string.settings_mode_disable_always),
                    )

                    SegmentedColumn(
                        title = stringResource(R.string.configuration),
                        content = {
                            item {
                                // 配置文件模板入口
                                SettingsJumpPageWidget(
                                    icon = Icons.TwoTone.Fence,
                                    title = stringResource(R.string.settings_profile_template),
                                    description = stringResource(R.string.settings_profile_template_summary),
                                    onClick = {
                                        navigator.push(Route.AppProfileTemplate)
                                    },
                                )
                            }

                            item {
                                val suSummary = when (uiState.suStatus) {
                                    "unsupported" -> stringResource(id = R.string.feature_status_unsupported_summary)
                                    "managed" -> stringResource(id = R.string.feature_status_managed_summary)
                                    "forced" -> stringResource(id = R.string.feature_status_forced_summary)
                                    else -> stringResource(id = R.string.settings_sucompat_summary)
                                }
                                SettingsChooseWidget(
                                    icon = Icons.TwoTone.RemoveModerator,
                                    title = stringResource(id = R.string.settings_sucompat),
                                    description = suSummary,
                                    items = modeItems,
                                    enabled = uiState.suStatus == "supported",
                                    selectedIndex = uiState.suCompatMode,
                                    onSelectedIndexChange = { index ->
                                        settingsViewModel.dispatch(
                                            SettingsUiAction.SetSuCompatMode(
                                                index,
                                            ),
                                        )
                                    },
                                )
                            }

                            item {
                                val umountSummary = when (uiState.kernelUmountStatus) {
                                    "unsupported" -> stringResource(id = R.string.feature_status_unsupported_summary)
                                    "managed" -> stringResource(id = R.string.feature_status_managed_summary)
                                    "forced" -> stringResource(id = R.string.feature_status_forced_summary)
                                    else -> stringResource(id = R.string.settings_kernel_umount_summary)
                                }
                                SettingsSwitchWidget(
                                    icon = Icons.TwoTone.RemoveCircle,
                                    title = stringResource(id = R.string.settings_kernel_umount),
                                    description = umountSummary,
                                    enabled = uiState.kernelUmountStatus == "supported",
                                    checked = uiState.isKernelUmountEnabled,
                                    onCheckedChange = { enabled ->
                                        settingsViewModel.dispatch(
                                            SettingsUiAction.SetKernelUmount(
                                                enabled,
                                            ),
                                        )
                                    },
                                )
                            }

                            item(
                                visible = homeState.systemStatus.isLateLoadMode,
                            ) {
                                SettingsSwitchWidget(
                                    icon = Icons.TwoTone.ElectricalServices,
                                    title = stringResource(id = R.string.settings_auto_jailbreak),
                                    description = stringResource(id = R.string.settings_auto_jailbreak_summary),
                                    checked = uiState.autoJailbreakEnabled,
                                    onCheckedChange = { value ->
                                        settingsViewModel.dispatch(
                                            SettingsUiAction.SetAutoJailbreak(
                                                value,
                                            ),
                                        )
                                    },
                                )
                            }

                            item {
                                val adbRootSummary = when (uiState.adbRootStatus) {
                                    "unsupported" -> stringResource(id = R.string.feature_status_unsupported_summary)
                                    "managed" -> stringResource(id = R.string.feature_status_managed_summary)
                                    "forced" -> stringResource(id = R.string.feature_status_forced_summary)
                                    else -> stringResource(id = R.string.settings_adb_root_summary)
                                }

                                SettingsSwitchWidget(
                                    icon = Icons.TwoTone.Adb,
                                    title = stringResource(id = R.string.settings_adb_root),
                                    description = adbRootSummary,
                                    checked = uiState.isAdbRootEnabled,
                                    enabled = uiState.adbRootStatus == "supported",
                                    onCheckedChange = { enabled ->
                                        settingsViewModel.dispatch(
                                            SettingsUiAction.SetAdbRoot(
                                                enabled,
                                            ),
                                        )
                                    },
                                )
                            }

                            item {
                                val shellSuAdbOnlySummary = when (uiState.shellSuAdbOnlyStatus) {
                                    "unsupported" -> stringResource(id = R.string.feature_status_unsupported_summary)
                                    "managed" -> stringResource(id = R.string.feature_status_managed_summary)
                                    "forced" -> stringResource(id = R.string.feature_status_forced_summary)
                                    else -> stringResource(id = R.string.settings_shell_su_adb_only_summary)
                                }
                                SettingsSwitchWidget(
                                    icon = Icons.TwoTone.VerifiedUser,
                                    title = stringResource(id = R.string.settings_shell_su_adb_only),
                                    description = shellSuAdbOnlySummary,
                                    enabled = uiState.shellSuAdbOnlyStatus == "supported",
                                    checked = uiState.isShellSuAdbOnlyEnabled,
                                    onCheckedChange = { enabled ->
                                        settingsViewModel.dispatch(SettingsUiAction.SetShellSuAdbOnly(enabled))
                                    },
                                )
                            }

                            item {
                                SettingsSwitchWidget(
                                    icon = Icons.TwoTone.RestartAlt,
                                    title = stringResource(id = R.string.settings_soft_reboot),
                                    description = stringResource(id = R.string.settings_soft_reboot_summary),
                                    enabled = homeState.systemStatus.isFullFeatured &&
                                        !homeState.systemStatus.isLateLoadMode,
                                    checked = homeState.systemStatus.isLateLoadMode || uiState.useSoftReboot,
                                    onCheckedChange = { enabled ->
                                        settingsViewModel.dispatch(
                                            SettingsUiAction.SetUseSoftReboot(
                                                enabled,
                                            ),
                                        )
                                    },
                                )
                            }

                            item {
                                val sulogSummary = when (uiState.sulogStatus) {
                                    "unsupported" -> stringResource(id = R.string.feature_status_unsupported_summary)
                                    "managed" -> stringResource(id = R.string.feature_status_managed_summary)
                                    "forced" -> stringResource(id = R.string.feature_status_forced_summary)
                                    else -> stringResource(id = R.string.settings_sulog_summary)
                                }
                                SettingsSwitchWidget(
                                    icon = Icons.AutoMirrored.TwoTone.Article,
                                    title = stringResource(id = R.string.settings_sulog),
                                    description = sulogSummary,
                                    enabled = uiState.sulogStatus == "supported",
                                    checked = uiState.isSuLogEnabled,
                                    onCheckedChange = { enabled ->
                                        settingsViewModel.dispatch(SettingsUiAction.SetSuLog(enabled))
                                    },
                                )
                            }

                            item {
                                val selinuxHideSummary = when (uiState.selinuxHideStatus) {
                                    "unsupported" -> stringResource(id = R.string.feature_status_unsupported_summary)
                                    "managed" -> stringResource(id = R.string.feature_status_managed_summary)
                                    "forced" -> stringResource(id = R.string.feature_status_forced_summary)
                                    else -> stringResource(id = R.string.settings_selinux_hide_summary)
                                }
                                SettingsSwitchWidget(
                                    icon = Icons.TwoTone.Policy,
                                    title = stringResource(id = R.string.settings_selinux_hide),
                                    description = selinuxHideSummary,
                                    enabled = uiState.selinuxHideStatus == "supported",
                                    checked = uiState.isSelinuxHideEnabled,
                                    onCheckedChange = { checked ->
                                        settingsViewModel.dispatch(
                                            SettingsUiAction.SetSelinuxHide(
                                                checked,
                                            ),
                                        )
                                    },
                                )
                            }

                            item {
                                val mountHideSummary = when (uiState.mountHideStatus) {
                                    "unsupported" -> stringResource(id = R.string.feature_status_unsupported_summary)
                                    "managed" -> stringResource(id = R.string.feature_status_managed_summary)
                                    "forced" -> stringResource(id = R.string.feature_status_forced_summary)
                                    else -> stringResource(id = R.string.settings_mount_hide_summary)
                                }
                                SettingsSwitchWidget(
                                    icon = Icons.TwoTone.VisibilityOff,
                                    title = stringResource(id = R.string.settings_mount_hide),
                                    description = mountHideSummary,
                                    enabled = uiState.mountHideStatus == "supported",
                                    checked = uiState.isMountHideEnabled,
                                    onCheckedChange = { checked ->
                                        settingsViewModel.dispatch(SettingsUiAction.SetMountHide(checked))
                                    },
                                )
                            }

                            item {
                                val avcSpoofSummary = when (uiState.avcSpoofStatus) {
                                    "unsupported" -> stringResource(id = R.string.feature_status_unsupported_summary)
                                    "managed" -> stringResource(id = R.string.feature_status_managed_summary)
                                    "forced" -> stringResource(id = R.string.feature_status_forced_summary)
                                    else -> stringResource(id = R.string.settings_avc_spoof_summary)
                                }
                                SettingsSwitchWidget(
                                    icon = Icons.TwoTone.Security,
                                    title = stringResource(id = R.string.settings_avc_spoof),
                                    description = avcSpoofSummary,
                                    enabled = uiState.avcSpoofStatus == "supported",
                                    checked = uiState.isAvcSpoofEnabled,
                                    onCheckedChange = { checked ->
                                        settingsViewModel.dispatch(SettingsUiAction.SetAvcSpoof(checked))
                                    },
                                )
                            }

                            item {
                                SettingsBaseWidget(
                                    icon = Icons.TwoTone.Computer,
                                    title = stringResource(id = R.string.settings_kernel_uname_spoof),
                                    description = stringResource(id = R.string.settings_kernel_uname_spoof_summary),
                                    onClick = { showUnameSpoofDialog = true },
                                )
                            }

                            item {
                                // 卸载模块开关
                                SettingsSwitchWidget(
                                    icon = Icons.TwoTone.FolderDelete,
                                    title = stringResource(id = R.string.settings_umount_modules_default),
                                    description = stringResource(id = R.string.settings_umount_modules_default_summary),
                                    checked = uiState.defaultUmountModules,
                                    onCheckedChange = { enabled ->
                                        settingsViewModel.dispatch(
                                            SettingsUiAction.SetDefaultUmountModules(
                                                enabled,
                                            ),
                                        )
                                    },
                                )
                            }
                        },
                    )
                }
            }

            item {
                // 应用设置卡片
                SegmentedColumn(
                    title = stringResource(R.string.app_settings),
                    content = {
                        expandableItem(
                            expanded = uiState.checkManagerUpdate,
                            topContent = {
                                SettingsSwitchWidget(
                                    icon = Icons.TwoTone.Update,
                                    title = stringResource(R.string.settings_check_manager_update),
                                    description = stringResource(R.string.settings_check_manager_update_summary),
                                    checked = uiState.checkManagerUpdate,
                                    onCheckedChange = { enabled ->
                                        settingsViewModel.dispatch(
                                            SettingsUiAction.SetManagerUpdateCheck(
                                                enabled,
                                            ),
                                        )
                                    },
                                )
                            },
                        ) {
                            item(
                                topPadding = 1.dp,
                            ) {
                                SettingsSwitchWidget(
                                    icon = Icons.TwoTone.Science,
                                    title = stringResource(R.string.settings_check_beta_update),
                                    description = stringResource(R.string.settings_check_beta_update_summary),
                                    checked = uiState.checkBetaUpdate,
                                    onCheckedChange = { enabled ->
                                        settingsViewModel.dispatch(
                                            SettingsUiAction.SetBetaUpdateCheck(
                                                enabled,
                                            ),
                                        )
                                    },
                                )
                            }
                        }

                        item {
                            SettingsSwitchWidget(
                                icon = Icons.TwoTone.Extension,
                                title = stringResource(R.string.settings_check_module_update),
                                description = stringResource(R.string.settings_check_module_update_summary),
                                checked = uiState.checkModuleUpdate,
                                onCheckedChange = { enabled ->
                                    settingsViewModel.dispatch(
                                        SettingsUiAction.SetModuleUpdateCheck(
                                            enabled,
                                        ),
                                    )
                                },
                            )
                        }

                        item {
                            // 更多设置
                            SettingsJumpPageWidget(
                                icon = Icons.TwoTone.Settings,
                                title = stringResource(R.string.theme_settings),
                                description = stringResource(R.string.theme_settings),
                                onClick = {
                                    navigator.push(Route.ThemeSettings)
                                },
                            )
                        }
                    },
                )
            }

            item {
                // 工具卡片
                SegmentedColumn(
                    title = stringResource(R.string.tools),
                    content = {
                        item {
                            SettingsBaseWidget(
                                icon = Icons.TwoTone.BugReport,
                                title = stringResource(R.string.send_log),
                                onClick = {
                                    showBottomsheet = true
                                },
                            )
                        }

                        if (homeState.systemStatus.isFullFeatured) {
                            item {
                                SettingsJumpPageWidget(
                                    icon = Icons.TwoTone.Security,
                                    title = stringResource(R.string.dynamic_manager_title),
                                    description = stringResource(R.string.dynamic_manager_settings_summary),
                                    onClick = {
                                        navigator.push(Route.DynamicManager)
                                    },
                                )
                            }

                            item(visible = uiState.isKernelUmountEnabled) {
                                SettingsJumpPageWidget(
                                    icon = Icons.TwoTone.FolderOff,
                                    title = stringResource(R.string.umount_path_manager),
                                    description = stringResource(R.string.umount_path_manager_summary),
                                    onClick = {
                                        navigator.push(Route.UmountManager)
                                    },
                                )
                            }
                        }
                        item(visible = homeState.systemStatus.lkmMode == true && !homeState.systemStatus.isLateLoadMode) {
                            UninstallItem {
                                loadingDialog.withLoading(it)
                            }
                        }
                    },
                )
            }

            if (showBottomsheet) {
                item {
                    val sendLog = stringResource(R.string.send_log)
                    LogBottomSheet(
                        onDismiss = { showBottomsheet = false },
                        onSaveLog = {
                            val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH_mm")
                            val current = LocalDateTime.now().format(formatter)
                            exportBugreportLauncher.launch("UranXSU_bugreport_$current.tar.gz")
                            showBottomsheet = false
                        },
                        onShareLog = {
                            scope.launch {
                                val bugreport = loadingDialog.withLoading {
                                    withContext(Dispatchers.IO) {
                                        generateBugreport()
                                    }
                                }

                                val uri = FileProvider.getUriForFile(
                                    context,
                                    "${BuildConfig.APPLICATION_ID}.fileprovider",
                                    bugreport,
                                )

                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    setDataAndType(uri, "application/gzip")
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }

                                context.startActivity(
                                    Intent.createChooser(
                                        shareIntent,
                                        sendLog,
                                    ),
                                )

                                showBottomsheet = false
                            }
                        },
                    )
                }
            }

            // 关于卡片
            item {
                SegmentedColumn(
                    title = stringResource(R.string.about),
                    content = {
                        item {
                            SettingsJumpPageWidget(
                                icon = Icons.TwoTone.Info,
                                title = stringResource(R.string.about),
                                onClick = {
                                    navigator.push(Route.About)
                                },
                            )
                        }
                    },
                )
            }
        }

        if (showUnameSpoofDialog) {
            KernelUnameSpoofDialog(
                onDismiss = { showUnameSpoofDialog = false },
                onApply = { release, version ->
                    settingsViewModel.dispatch(SettingsUiAction.SetKernelUnameSpoof(release, version))
                    showUnameSpoofDialog = false
                },
            )
        }
    }
}

@Composable
private fun KernelUnameSpoofDialog(
    onDismiss: () -> Unit,
    onApply: (String, String) -> Unit,
) {
    var release by remember { mutableStateOf(Build.VERSION.RELEASE ?: "") }
    var version by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .sizeIn(minWidth = 290.dp, maxWidth = 520.dp)
                .padding(horizontal = 24.dp),
            shape = CouiShape(24.dp),
            color = CouiTheme.colorScheme.card,
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.settings_kernel_uname_spoof),
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = stringResource(R.string.settings_kernel_uname_spoof_summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = release,
                    onValueChange = { release = it },
                    label = { Text(stringResource(R.string.susfs_standard_uname_release)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = version,
                    onValueChange = { version = it },
                    label = { Text(stringResource(R.string.susfs_standard_uname_version)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                ) {
                    ManagerActionButton(
                        onClick = onDismiss,
                        modifier = Modifier.sizeIn(minWidth = ManagerTextButtonMinWidth),
                        style = CouiButtonStyle.Secondary,
                        colors = CouiButtonDefaults.secondaryColors(),
                    ) {
                        Text(stringResource(android.R.string.cancel))
                    }
                    ManagerActionButton(
                        onClick = { onApply(release.trim(), version.trim()) },
                        modifier = Modifier.sizeIn(minWidth = ManagerTextButtonMinWidth),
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LogBottomSheet(
    onDismiss: () -> Unit,
    onSaveLog: () -> Unit,
    onShareLog: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(SPACING_LARGE),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            LogActionButton(
                icon = Icons.TwoTone.Save,
                text = stringResource(R.string.save_log),
                onClick = onSaveLog,
            )

            LogActionButton(
                icon = Icons.TwoTone.Share,
                text = stringResource(R.string.send_log),
                onClick = onShareLog,
            )
        }
        Spacer(modifier = Modifier.height(SPACING_LARGE))
    }
}

@Composable
fun LogActionButton(
    icon: ImageVector,
    text: String,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(SPACING_MEDIUM),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = text,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(modifier = Modifier.height(SPACING_MEDIUM))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@SuppressLint("LocalContextGetResourceValueCall")
@Composable
fun UninstallItem(
    withLoading: suspend (suspend () -> Unit) -> Unit,
) {
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uninstallConfirmDialog = rememberConfirmDialog()
    val showTodo = {
        Toast.makeText(context, "TODO", Toast.LENGTH_SHORT).show()
    }
    val options = remember {
        listOf(
            UninstallType.PERMANENT,
            UninstallType.RESTORE_STOCK_IMAGE,
        )
    }

    SettingsChooseWidget(
        icon = Icons.TwoTone.Delete,
        title = stringResource(id = R.string.settings_uninstall),
        items = options.map { stringResource(it.title) },
        itemDescriptions = options.map {
            if (it.message != 0) stringResource(it.message) else null
        },
        selectedIndex = -1,
        onSelectedIndexChange = { index ->
            options.getOrNull(index)?.let { uninstallType ->
                scope.launch {
                    val result = uninstallConfirmDialog.awaitConfirm(
                        title = context.getString(uninstallType.title),
                        content = context.getString(uninstallType.message),
                    )
                    if (result == ConfirmResult.Confirmed) {
                        withLoading {
                            when (uninstallType) {
                                UninstallType.TEMPORARY -> showTodo()
                                UninstallType.PERMANENT -> navigator.push(Route.Flash.uninstall())
                                UninstallType.RESTORE_STOCK_IMAGE -> navigator.push(Route.Flash.restore())
                                UninstallType.NONE -> Unit
                            }
                        }
                    }
                }
            }
        },
    )
}

enum class UninstallType(@param:StringRes val title: Int, @param:StringRes val message: Int, val icon: ImageVector) {
    TEMPORARY(
        R.string.settings_uninstall_temporary,
        R.string.settings_uninstall_temporary_message,
        Icons.TwoTone.Delete,
    ),
    PERMANENT(
        R.string.settings_uninstall_permanent,
        R.string.settings_uninstall_permanent_message,
        Icons.TwoTone.DeleteForever,
    ),
    RESTORE_STOCK_IMAGE(
        R.string.settings_restore_stock_image,
        R.string.settings_restore_stock_image_message,
        Icons.AutoMirrored.TwoTone.Undo,
    ),
    NONE(0, 0, Icons.TwoTone.Delete),
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TopBar(
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    AppTopAppBar(
        title = {
            Text(text = stringResource(R.string.settings))
        },
        scrollBehavior = scrollBehavior,
    )
}
