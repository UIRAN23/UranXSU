package org.bakasu.bakasu.ui.screen.main

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.twotone.Article
import androidx.compose.material.icons.automirrored.twotone.Undo
import androidx.compose.material.icons.twotone.Adb
import androidx.compose.material.icons.twotone.BugReport
import androidx.compose.material.icons.twotone.ChevronRight
import androidx.compose.material.icons.twotone.Computer
import androidx.compose.material.icons.twotone.DashboardCustomize
import androidx.compose.material.icons.twotone.Delete
import androidx.compose.material.icons.twotone.DeleteForever
import androidx.compose.material.icons.twotone.ElectricalServices
import androidx.compose.material.icons.twotone.Extension
import androidx.compose.material.icons.twotone.Fence
import androidx.compose.material.icons.twotone.Folder
import androidx.compose.material.icons.twotone.FolderDelete
import androidx.compose.material.icons.twotone.FolderOff
import androidx.compose.material.icons.twotone.Info
import androidx.compose.material.icons.twotone.Palette
import androidx.compose.material.icons.twotone.Policy
import androidx.compose.material.icons.twotone.RemoveCircle
import androidx.compose.material.icons.twotone.RemoveModerator
import androidx.compose.material.icons.twotone.RestartAlt
import androidx.compose.material.icons.twotone.Save
import androidx.compose.material.icons.twotone.Science
import androidx.compose.material.icons.twotone.Security
import androidx.compose.material.icons.twotone.Share
import androidx.compose.material.icons.twotone.TextFields
import androidx.compose.material.icons.twotone.Update
import androidx.compose.material.icons.twotone.VerifiedUser
import androidx.compose.material.icons.twotone.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.button.CouiButtonDefaults
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.dialog.Dialog as CouiDialog
import com.itos.coui.menu.rememberCouiWindowBackdrop
import com.itos.coui.sheet.BottomSheet
import com.itos.coui.text.CouiTextKind
import com.itos.coui.textfield.UnderlinedTextField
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
import org.bakasu.bakasu.ui.component.ConfirmResult
import org.bakasu.bakasu.ui.component.coui.CouiSegmentedColumn
import org.bakasu.bakasu.ui.component.coui.CouiSegmentedDropdownItem
import org.bakasu.bakasu.ui.component.coui.CouiSegmentedListItem
import org.bakasu.bakasu.ui.component.coui.CouiSegmentedSwitchItem
import org.bakasu.bakasu.ui.component.coui.CouiSnackBarHost
import org.bakasu.bakasu.ui.component.coui.ExpressiveScaffold
import org.bakasu.bakasu.ui.component.coui.ManagerActionButton
import org.bakasu.bakasu.ui.component.coui.ManagerLargeTopAppBar
import org.bakasu.bakasu.ui.component.coui.rememberCouiTextStyle
import org.bakasu.bakasu.ui.component.coui.rememberManagerOverscrollEffect
import org.bakasu.bakasu.ui.component.coui.rememberManagerTopBarScrollBehavior
import org.bakasu.bakasu.ui.component.rememberConfirmDialog
import org.bakasu.bakasu.ui.component.rememberLoadingDialog
import org.bakasu.bakasu.ui.navigation.LocalNavigator
import org.bakasu.bakasu.ui.navigation.Route
import org.bakasu.bakasu.ui.theme.ScreenEdgePadding
import org.bakasu.bakasu.ui.util.LocalSnackbarHost
import org.bakasu.bakasu.ui.util.appString
import org.bakasu.bakasu.ui.util.appStringResource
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
@Composable
fun SettingsPage(bottomPadding: Dp) {
    val navigator = LocalNavigator.current
    val scrollBehavior = rememberManagerTopBarScrollBehavior()
    val snackBarHost = LocalSnackbarHost.current
    val settingsViewModel = koinViewModel<SettingsViewModel>()
    val homeViewModel = koinViewModel<HomeViewModel>()
    val generateBugreport = koinInject<GenerateBugreportUseCase>()
    val uiState by settingsViewModel.uiState.collectAsStateWithLifecycle()
    val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        settingsViewModel.dispatch(SettingsUiAction.LoadFeatureSettings)
    }

    ExpressiveScaffold(
        topBar = {
            ManagerLargeTopAppBar(
                title = appStringResource(R.string.settings),
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = {
            CouiSnackBarHost(
                modifier = Modifier.padding(bottom = bottomPadding),
                hostState = snackBarHost,
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        topBarScrollBehavior = scrollBehavior,
    ) { innerPadding ->
        val loadingDialog = rememberLoadingDialog()
        val showLogSheet = remember { mutableStateOf(false) }
        var showUnameSpoofDialog by remember { mutableStateOf(false) }
        val logSaved = appStringResource(R.string.log_saved)
        val operationFailed = appStringResource(R.string.operation_failed)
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
                            context.appString(event.stringResource, event.formatArg)
                        } else {
                            context.appString(event.stringResource)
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
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            overscrollEffect = rememberManagerOverscrollEffect(),
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding(),
                start = ScreenEdgePadding,
                end = ScreenEdgePadding,
                bottom = innerPadding.calculateBottomPadding() + bottomPadding + 16.dp,
            ),
        ) {
            if (homeState.systemStatus.isRootAvailable) {
                item(key = "mount_and_zygisk") {
                    val mountModeOptions = listOf(
                        appStringResource(R.string.mount_mode_nomount_title),
                        appStringResource(R.string.mount_mode_metamodule_title),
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
                            append(appStringResource(R.string.settings_mount_mode_reboot_hint))
                        } else if (uiState.mountStatus?.metamoduleId != null && uiState.mountMode == MountMode.METAMODULE) {
                            append(" (${uiState.mountStatus?.metamoduleId})")
                        }
                    }
                    val nomountSummary = when (val nomount = uiState.nomountStatus) {
                        null -> appStringResource(R.string.nomount_summary_default)

                        else -> when {
                            nomount.injected -> appStringResource(
                                R.string.nomount_summary_active,
                                nomount.rulesApplied,
                                nomount.rulesExpected,
                            )

                            nomount.driverState == NomountDriverState.READY -> appStringResource(
                                R.string.nomount_summary_ready,
                                nomount.rulesApplied,
                            )

                            else -> appStringResource(R.string.nomount_summary_inactive)
                        }
                    }
                    val zygiskSummary = when (val zygisk = uiState.folkZygiskStatus) {
                        null -> appStringResource(R.string.folk_zygisk_summary_default)

                        else -> when {
                            zygisk.externalProviders.isNotEmpty() -> appStringResource(
                                R.string.folk_zygisk_summary_external,
                                zygisk.externalProviders.joinToString(),
                            )

                            zygisk.enabled -> appStringResource(R.string.folk_zygisk_enabled)

                            else -> appStringResource(R.string.folk_zygisk_disabled)
                        }
                    }
                    CouiSegmentedColumn(
                        title = appStringResource(R.string.settings_mount_and_zygisk),
                    ) {
                        item {
                            CouiSegmentedDropdownItem(
                                icon = Icons.TwoTone.Folder,
                                title = appStringResource(R.string.settings_mount_mode_title),
                                summary = mountSummary,
                                items = mountModeOptions,
                                selectedIndex = if (uiState.mountMode == MountMode.NOMOUNT) 0 else 1,
                                enabled = !uiState.mountModeBusy,
                                onItemSelected = { index ->
                                    val selected = if (index == 0) MountMode.NOMOUNT else MountMode.METAMODULE
                                    settingsViewModel.dispatch(SettingsUiAction.SetMountMode(selected))
                                },
                            )
                        }

                        item {
                            CouiSegmentedListItem(
                                leadingContent = { Icon(Icons.TwoTone.Folder, contentDescription = null) },
                                headlineContent = { Text(appStringResource(R.string.nomount_title)) },
                                supportingContent = { Text(nomountSummary) },
                                trailingContent = { NavChevronIcon() },
                                onClick = { navigator.push(Route.Nomount) },
                            )
                        }

                        item {
                            CouiSegmentedListItem(
                                leadingContent = { Icon(Icons.TwoTone.Extension, contentDescription = null) },
                                headlineContent = { Text(appStringResource(R.string.folk_zygisk_title)) },
                                supportingContent = { Text(zygiskSummary) },
                                trailingContent = { NavChevronIcon() },
                                onClick = { navigator.push(Route.FolkZygisk) },
                            )
                        }
                    }
                }
            }

            if (homeState.systemStatus.isFullFeatured) {
                item(key = "configuration") {
                    val modeItems = listOf(
                        appStringResource(R.string.settings_mode_default),
                        appStringResource(R.string.settings_mode_disable_until_reboot),
                        appStringResource(R.string.settings_mode_disable_always),
                    )

                    CouiSegmentedColumn(
                        title = appStringResource(R.string.configuration),
                    ) {
                        item {
                            CouiSegmentedListItem(
                                leadingContent = { Icon(Icons.TwoTone.Fence, contentDescription = null) },
                                headlineContent = { Text(appStringResource(R.string.settings_profile_template)) },
                                supportingContent = { Text(appStringResource(R.string.settings_profile_template_summary)) },
                                trailingContent = { NavChevronIcon() },
                                onClick = { navigator.push(Route.AppProfileTemplate) },
                            )
                        }

                        item {
                            val suSummary = when (uiState.suStatus) {
                                "unsupported" -> appStringResource(R.string.feature_status_unsupported_summary)
                                "managed" -> appStringResource(R.string.feature_status_managed_summary)
                                "forced" -> appStringResource(R.string.feature_status_forced_summary)
                                else -> appStringResource(R.string.settings_sucompat_summary)
                            }
                            CouiSegmentedDropdownItem(
                                icon = Icons.TwoTone.RemoveModerator,
                                title = appStringResource(R.string.settings_sucompat),
                                summary = suSummary,
                                items = modeItems,
                                enabled = uiState.suStatus == "supported",
                                selectedIndex = uiState.suCompatMode,
                                onItemSelected = { index ->
                                    settingsViewModel.dispatch(SettingsUiAction.SetSuCompatMode(index))
                                },
                            )
                        }

                        item {
                            val umountSummary = when (uiState.kernelUmountStatus) {
                                "unsupported" -> appStringResource(R.string.feature_status_unsupported_summary)
                                "managed" -> appStringResource(R.string.feature_status_managed_summary)
                                "forced" -> appStringResource(R.string.feature_status_forced_summary)
                                else -> appStringResource(R.string.settings_kernel_umount_summary)
                            }
                            CouiSegmentedSwitchItem(
                                icon = Icons.TwoTone.RemoveCircle,
                                title = appStringResource(R.string.settings_kernel_umount),
                                summary = umountSummary,
                                enabled = uiState.kernelUmountStatus == "supported",
                                checked = uiState.isKernelUmountEnabled,
                                onCheckedChange = { enabled ->
                                    settingsViewModel.dispatch(SettingsUiAction.SetKernelUmount(enabled))
                                },
                            )
                        }

                        item(visible = homeState.systemStatus.isLateLoadMode) {
                            CouiSegmentedSwitchItem(
                                icon = Icons.TwoTone.ElectricalServices,
                                title = appStringResource(R.string.settings_auto_jailbreak),
                                summary = appStringResource(R.string.settings_auto_jailbreak_summary),
                                checked = uiState.autoJailbreakEnabled,
                                onCheckedChange = { value ->
                                    settingsViewModel.dispatch(SettingsUiAction.SetAutoJailbreak(value))
                                },
                            )
                        }

                        item {
                            val adbRootSummary = when (uiState.adbRootStatus) {
                                "unsupported" -> appStringResource(R.string.feature_status_unsupported_summary)
                                "managed" -> appStringResource(R.string.feature_status_managed_summary)
                                "forced" -> appStringResource(R.string.feature_status_forced_summary)
                                else -> appStringResource(R.string.settings_adb_root_summary)
                            }
                            CouiSegmentedSwitchItem(
                                icon = Icons.TwoTone.Adb,
                                title = appStringResource(R.string.settings_adb_root),
                                summary = adbRootSummary,
                                checked = uiState.isAdbRootEnabled,
                                enabled = uiState.adbRootStatus == "supported",
                                onCheckedChange = { enabled ->
                                    settingsViewModel.dispatch(SettingsUiAction.SetAdbRoot(enabled))
                                },
                            )
                        }

                        item {
                            val shellSuAdbOnlySummary = when (uiState.shellSuAdbOnlyStatus) {
                                "unsupported" -> appStringResource(R.string.feature_status_unsupported_summary)
                                "managed" -> appStringResource(R.string.feature_status_managed_summary)
                                "forced" -> appStringResource(R.string.feature_status_forced_summary)
                                else -> appStringResource(R.string.settings_shell_su_adb_only_summary)
                            }
                            CouiSegmentedSwitchItem(
                                icon = Icons.TwoTone.VerifiedUser,
                                title = appStringResource(R.string.settings_shell_su_adb_only),
                                summary = shellSuAdbOnlySummary,
                                enabled = uiState.shellSuAdbOnlyStatus == "supported",
                                checked = uiState.isShellSuAdbOnlyEnabled,
                                onCheckedChange = { enabled ->
                                    settingsViewModel.dispatch(SettingsUiAction.SetShellSuAdbOnly(enabled))
                                },
                            )
                        }

                        item {
                            CouiSegmentedSwitchItem(
                                icon = Icons.TwoTone.RestartAlt,
                                title = appStringResource(R.string.settings_soft_reboot),
                                summary = appStringResource(R.string.settings_soft_reboot_summary),
                                enabled = homeState.systemStatus.isFullFeatured &&
                                    !homeState.systemStatus.isLateLoadMode,
                                checked = homeState.systemStatus.isLateLoadMode || uiState.useSoftReboot,
                                onCheckedChange = { enabled ->
                                    settingsViewModel.dispatch(SettingsUiAction.SetUseSoftReboot(enabled))
                                },
                            )
                        }

                        item {
                            val sulogSummary = when (uiState.sulogStatus) {
                                "unsupported" -> appStringResource(R.string.feature_status_unsupported_summary)
                                "managed" -> appStringResource(R.string.feature_status_managed_summary)
                                "forced" -> appStringResource(R.string.feature_status_forced_summary)
                                else -> appStringResource(R.string.settings_sulog_summary)
                            }
                            CouiSegmentedSwitchItem(
                                icon = Icons.AutoMirrored.TwoTone.Article,
                                title = appStringResource(R.string.settings_sulog),
                                summary = sulogSummary,
                                enabled = uiState.sulogStatus == "supported",
                                checked = uiState.isSuLogEnabled,
                                onCheckedChange = { enabled ->
                                    settingsViewModel.dispatch(SettingsUiAction.SetSuLog(enabled))
                                },
                            )
                        }

                        item {
                            val selinuxHideSummary = when (uiState.selinuxHideStatus) {
                                "unsupported" -> appStringResource(R.string.feature_status_unsupported_summary)
                                "managed" -> appStringResource(R.string.feature_status_managed_summary)
                                "forced" -> appStringResource(R.string.feature_status_forced_summary)
                                else -> appStringResource(R.string.settings_selinux_hide_summary)
                            }
                            CouiSegmentedSwitchItem(
                                icon = Icons.TwoTone.Policy,
                                title = appStringResource(R.string.settings_selinux_hide),
                                summary = selinuxHideSummary,
                                enabled = uiState.selinuxHideStatus == "supported",
                                checked = uiState.isSelinuxHideEnabled,
                                onCheckedChange = { checked ->
                                    settingsViewModel.dispatch(SettingsUiAction.SetSelinuxHide(checked))
                                },
                            )
                        }

                        item {
                            val mountHideSummary = when (uiState.mountHideStatus) {
                                "unsupported" -> appStringResource(R.string.feature_status_unsupported_summary)
                                "managed" -> appStringResource(R.string.feature_status_managed_summary)
                                "forced" -> appStringResource(R.string.feature_status_forced_summary)
                                else -> appStringResource(R.string.settings_mount_hide_summary)
                            }
                            CouiSegmentedSwitchItem(
                                icon = Icons.TwoTone.VisibilityOff,
                                title = appStringResource(R.string.settings_mount_hide),
                                summary = mountHideSummary,
                                enabled = uiState.mountHideStatus == "supported",
                                checked = uiState.isMountHideEnabled,
                                onCheckedChange = { checked ->
                                    settingsViewModel.dispatch(SettingsUiAction.SetMountHide(checked))
                                },
                            )
                        }

                        item {
                            val avcSpoofSummary = when (uiState.avcSpoofStatus) {
                                "unsupported" -> appStringResource(R.string.feature_status_unsupported_summary)
                                "managed" -> appStringResource(R.string.feature_status_managed_summary)
                                "forced" -> appStringResource(R.string.feature_status_forced_summary)
                                else -> appStringResource(R.string.settings_avc_spoof_summary)
                            }
                            CouiSegmentedSwitchItem(
                                icon = Icons.TwoTone.Security,
                                title = appStringResource(R.string.settings_avc_spoof),
                                summary = avcSpoofSummary,
                                enabled = uiState.avcSpoofStatus == "supported",
                                checked = uiState.isAvcSpoofEnabled,
                                onCheckedChange = { checked ->
                                    settingsViewModel.dispatch(SettingsUiAction.SetAvcSpoof(checked))
                                },
                            )
                        }

                        item {
                            CouiSegmentedListItem(
                                leadingContent = { Icon(Icons.TwoTone.Computer, contentDescription = null) },
                                headlineContent = { Text(appStringResource(R.string.settings_kernel_uname_spoof)) },
                                supportingContent = { Text(appStringResource(R.string.settings_kernel_uname_spoof_summary)) },
                                onClick = { showUnameSpoofDialog = true },
                            )
                        }

                        item {
                            CouiSegmentedSwitchItem(
                                icon = Icons.TwoTone.FolderDelete,
                                title = appStringResource(R.string.settings_umount_modules_default),
                                summary = appStringResource(R.string.settings_umount_modules_default_summary),
                                checked = uiState.defaultUmountModules,
                                onCheckedChange = { enabled ->
                                    settingsViewModel.dispatch(SettingsUiAction.SetDefaultUmountModules(enabled))
                                },
                            )
                        }
                    }
                }
            }

            item(key = "app_settings") {
                CouiSegmentedColumn(
                    title = appStringResource(R.string.app_settings),
                ) {
                    item {
                        CouiSegmentedSwitchItem(
                            icon = Icons.TwoTone.Update,
                            title = appStringResource(R.string.settings_check_manager_update),
                            summary = appStringResource(R.string.settings_check_manager_update_summary),
                            checked = uiState.checkManagerUpdate,
                            onCheckedChange = { enabled ->
                                settingsViewModel.dispatch(SettingsUiAction.SetManagerUpdateCheck(enabled))
                            },
                        )
                    }

                    item(visible = uiState.checkManagerUpdate) {
                        CouiSegmentedSwitchItem(
                            icon = Icons.TwoTone.Science,
                            title = appStringResource(R.string.settings_check_beta_update),
                            summary = appStringResource(R.string.settings_check_beta_update_summary),
                            checked = uiState.checkBetaUpdate,
                            onCheckedChange = { enabled ->
                                settingsViewModel.dispatch(SettingsUiAction.SetBetaUpdateCheck(enabled))
                            },
                        )
                    }

                    item {
                        CouiSegmentedSwitchItem(
                            icon = Icons.TwoTone.Extension,
                            title = appStringResource(R.string.settings_check_module_update),
                            summary = appStringResource(R.string.settings_check_module_update_summary),
                            checked = uiState.checkModuleUpdate,
                            onCheckedChange = { enabled ->
                                settingsViewModel.dispatch(SettingsUiAction.SetModuleUpdateCheck(enabled))
                            },
                        )
                    }

                    item {
                        CouiSegmentedListItem(
                            leadingContent = { Icon(Icons.TwoTone.Palette, contentDescription = null) },
                            headlineContent = { Text(appStringResource(R.string.theme_settings)) },
                            supportingContent = { Text(appStringResource(R.string.theme_settings)) },
                            trailingContent = { NavChevronIcon() },
                            onClick = { navigator.push(Route.ThemeSettings) },
                        )
                    }

                    item {
                        CouiSegmentedListItem(
                            leadingContent = { Icon(Icons.TwoTone.DashboardCustomize, contentDescription = null) },
                            headlineContent = { Text(appStringResource(R.string.home_customization_title)) },
                            supportingContent = { Text(appStringResource(R.string.home_customization_summary)) },
                            trailingContent = { NavChevronIcon() },
                            onClick = { navigator.push(Route.HomeCustomization) },
                        )
                    }

                    item {
                        CouiSegmentedListItem(
                            leadingContent = { Icon(Icons.TwoTone.TextFields, contentDescription = null) },
                            headlineContent = { Text(appStringResource(R.string.custom_strings_title)) },
                            supportingContent = { Text(appStringResource(R.string.custom_strings_summary)) },
                            trailingContent = { NavChevronIcon() },
                            onClick = { navigator.push(Route.CustomStrings) },
                        )
                    }
                }
            }

            item(key = "tools") {
                CouiSegmentedColumn(
                    title = appStringResource(R.string.tools),
                ) {
                    item {
                        CouiSegmentedListItem(
                            leadingContent = { Icon(Icons.TwoTone.BugReport, contentDescription = null) },
                            headlineContent = { Text(appStringResource(R.string.send_log)) },
                            onClick = { showLogSheet.value = true },
                        )
                    }

                    item(visible = homeState.systemStatus.isFullFeatured) {
                        CouiSegmentedListItem(
                            leadingContent = { Icon(Icons.TwoTone.Security, contentDescription = null) },
                            headlineContent = { Text(appStringResource(R.string.dynamic_manager_title)) },
                            supportingContent = { Text(appStringResource(R.string.dynamic_manager_settings_summary)) },
                            trailingContent = { NavChevronIcon() },
                            onClick = { navigator.push(Route.DynamicManager) },
                        )
                    }

                    item(visible = homeState.systemStatus.isFullFeatured && uiState.isKernelUmountEnabled) {
                        CouiSegmentedListItem(
                            leadingContent = { Icon(Icons.TwoTone.FolderOff, contentDescription = null) },
                            headlineContent = { Text(appStringResource(R.string.umount_path_manager)) },
                            supportingContent = { Text(appStringResource(R.string.umount_path_manager_summary)) },
                            trailingContent = { NavChevronIcon() },
                            onClick = { navigator.push(Route.UmountManager) },
                        )
                    }

                    item(visible = homeState.systemStatus.lkmMode == true && !homeState.systemStatus.isLateLoadMode) {
                        UninstallItem {
                            loadingDialog.withLoading(it)
                        }
                    }
                }
            }

            item(key = "about") {
                CouiSegmentedColumn(
                    title = appStringResource(R.string.about),
                ) {
                    item {
                        CouiSegmentedListItem(
                            leadingContent = { Icon(Icons.TwoTone.Info, contentDescription = null) },
                            headlineContent = { Text(appStringResource(R.string.about)) },
                            trailingContent = { NavChevronIcon() },
                            onClick = { navigator.push(Route.About) },
                        )
                    }
                }
            }
        }

        if (showLogSheet.value) {
            val sendLog = appStringResource(R.string.send_log)
            LogBottomSheet(
                visible = showLogSheet,
                onDismiss = { showLogSheet.value = false },
                onSaveLog = {
                    val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH_mm")
                    val current = LocalDateTime.now().format(formatter)
                    exportBugreportLauncher.launch("UranXSU_bugreport_$current.tar.gz")
                    showLogSheet.value = false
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
                            Intent.createChooser(shareIntent, sendLog),
                        )
                        showLogSheet.value = false
                    }
                },
            )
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
private fun NavChevronIcon() {
    Icon(
        imageVector = Icons.TwoTone.ChevronRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(20.dp),
    )
}

@Composable
private fun KernelUnameSpoofDialog(
    onDismiss: () -> Unit,
    onApply: (String, String) -> Unit,
) {
    var release by remember { mutableStateOf(Build.VERSION.RELEASE ?: "") }
    var version by remember { mutableStateOf("") }
    val backdrop = rememberCouiWindowBackdrop()

    CouiDialog(
        visible = true,
        onDismissRequest = onDismiss,
        title = appStringResource(R.string.settings_kernel_uname_spoof),
        message = appStringResource(R.string.settings_kernel_uname_spoof_summary),
        confirmAction = CouiDialogAction(
            text = appStringResource(android.R.string.ok),
            onClick = { onApply(release.trim(), version.trim()) },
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
                value = release,
                onValueChange = { release = it },
                title = appStringResource(R.string.susfs_standard_uname_release),
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(top = 8.dp, bottom = 10.dp),
            )
            UnderlinedTextField(
                value = version,
                onValueChange = { version = it },
                title = appStringResource(R.string.susfs_standard_uname_version),
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(top = 8.dp, bottom = 10.dp),
            )
        }
    }
}

@Composable
private fun LogBottomSheet(
    visible: MutableState<Boolean>,
    onDismiss: () -> Unit,
    onSaveLog: () -> Unit,
    onShareLog: () -> Unit,
) {
    BottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        scrollableContent = false,
        titleContent = {
            Text(
                text = appStringResource(R.string.send_log),
                style = rememberCouiTextStyle(CouiTextKind.SheetTitle),
            )
        },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(SPACING_LARGE),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            LogActionButton(
                icon = Icons.TwoTone.Save,
                text = appStringResource(R.string.save_log),
                onClick = onSaveLog,
            )

            LogActionButton(
                icon = Icons.TwoTone.Share,
                text = appStringResource(R.string.send_log),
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
    ManagerActionButton(
        onClick = onClick,
        style = CouiButtonStyle.Transparent,
        colors = CouiButtonDefaults.transparentColors(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(CouiTheme.colorScheme.controlAccent.copy(alpha = 0.16f)),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = text,
                    tint = CouiTheme.colorScheme.controlAccent,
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
    val options = remember {
        listOf(
            UninstallType.PERMANENT,
            UninstallType.RESTORE_STOCK_IMAGE,
        )
    }

    CouiSegmentedDropdownItem(
        icon = Icons.TwoTone.Delete,
        title = appStringResource(R.string.settings_uninstall),
        items = options.map { appStringResource(it.title) },
        selectedIndex = -1,
        onItemSelected = { index ->
            options.getOrNull(index)?.let { uninstallType ->
                scope.launch {
                    val result = uninstallConfirmDialog.awaitConfirm(
                        title = context.appString(uninstallType.title),
                        content = context.appString(uninstallType.message),
                    )
                    if (result == ConfirmResult.Confirmed) {
                        withLoading {
                            when (uninstallType) {
                                UninstallType.TEMPORARY -> Unit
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
