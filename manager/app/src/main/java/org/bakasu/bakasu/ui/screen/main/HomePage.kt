package org.bakasu.bakasu.ui.screen.main

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import android.widget.Toast
import androidx.activity.compose.ReportDrawnWhen
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.twotone.MenuBook
import androidx.compose.material.icons.twotone.Android
import androidx.compose.material.icons.twotone.Block
import androidx.compose.material.icons.twotone.DeveloperBoard
import androidx.compose.material.icons.twotone.Error
import androidx.compose.material.icons.twotone.Extension
import androidx.compose.material.icons.twotone.FilterList
import androidx.compose.material.icons.twotone.Folder
import androidx.compose.material.icons.twotone.Group
import androidx.compose.material.icons.twotone.Info
import androidx.compose.material.icons.twotone.Memory
import androidx.compose.material.icons.twotone.Palette
import androidx.compose.material.icons.twotone.PowerSettingsNew
import androidx.compose.material.icons.twotone.Security
import androidx.compose.material.icons.twotone.Settings
import androidx.compose.material.icons.twotone.Smartphone
import androidx.compose.material.icons.twotone.Tag
import androidx.compose.material.icons.twotone.Tune
import androidx.compose.material.icons.twotone.VolunteerActivism
import androidx.compose.material.icons.twotone.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.button.CouiButtonDefaults
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.menu.CouiMenuItem
import com.itos.coui.theme.CouiTheme
import java.io.File
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.bakasu.bakasu.BuildConfig
import org.bakasu.bakasu.Natives.KernelPatchImplementation
import org.bakasu.bakasu.R
import org.bakasu.bakasu.data.customization.CustomizationRepository
import org.bakasu.bakasu.data.customization.CustomizationState
import org.bakasu.bakasu.data.customization.HomeLayoutStyle
import org.bakasu.bakasu.data.customization.SupportLinksStyle
import org.bakasu.bakasu.domain.model.HomeSystemInfo
import org.bakasu.bakasu.domain.model.KernelStatus
import org.bakasu.bakasu.domain.model.ManagerUpdateChannel
import org.bakasu.bakasu.domain.model.ManagerUpdateInfo
import org.bakasu.bakasu.domain.usecase.EnqueueManagerUpdateUseCase
import org.bakasu.bakasu.magica.MagicaService
import org.bakasu.bakasu.ui.component.KsuIsValid
import org.bakasu.bakasu.ui.component.WarningCard
import org.bakasu.bakasu.ui.component.coui.CouiCardFrame
import org.bakasu.bakasu.ui.component.coui.CouiSegmentedColumn
import org.bakasu.bakasu.ui.component.coui.CouiSegmentedListItem
import org.bakasu.bakasu.ui.component.coui.CouiSnackBarHost
import org.bakasu.bakasu.ui.component.coui.ExpressiveScaffold
import org.bakasu.bakasu.ui.component.coui.ManagerActionButton
import org.bakasu.bakasu.ui.component.coui.ManagerLargeTopAppBar
import org.bakasu.bakasu.ui.component.coui.ManagerTopBarButton
import org.bakasu.bakasu.ui.component.coui.ManagerTopBarMenu
import org.bakasu.bakasu.ui.component.coui.ManagerTopBarScrollBehavior
import org.bakasu.bakasu.ui.component.coui.managerVerticalScroll
import org.bakasu.bakasu.ui.component.coui.rememberManagerTopBarScrollBehavior
import org.bakasu.bakasu.ui.component.media.LocalFileMediaImage
import org.bakasu.bakasu.ui.component.rememberConfirmDialog
import org.bakasu.bakasu.ui.component.rememberLoadingDialog
import org.bakasu.bakasu.ui.navigation.LocalNavigator
import org.bakasu.bakasu.ui.navigation.Navigator
import org.bakasu.bakasu.ui.navigation.Route
import org.bakasu.bakasu.ui.theme.ScreenEdgePadding
import org.bakasu.bakasu.ui.util.LocalPermissionRequestInterface
import org.bakasu.bakasu.ui.util.LocalSnackbarHost
import org.bakasu.bakasu.ui.util.appString
import org.bakasu.bakasu.ui.util.appStringResource
import org.bakasu.bakasu.ui.util.downloader.downloadManagerUpdate
import org.bakasu.bakasu.ui.viewmodel.HomeUiAction
import org.bakasu.bakasu.ui.viewmodel.HomeUiEvent
import org.bakasu.bakasu.ui.viewmodel.HomeUiState
import org.bakasu.bakasu.ui.viewmodel.HomeViewModel
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/**
 * @author ShirkNeko
 * @date 2025/9/29.
 */

@Composable
fun HomePage(
    bottomPadding: Dp,
) {
    val context = LocalContext.current
    val viewModel = koinViewModel<HomeViewModel>()
    val customizationRepo = koinInject<CustomizationRepository>()
    val customization by customizationRepo.state.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.dispatch(HomeUiAction.Refresh(showIndicator = false))
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is HomeUiEvent.Error -> if (event.message.isNotBlank()) {
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    ReportDrawnWhen { uiState.isInitialDataLoaded }

    val scrollBehavior = rememberManagerTopBarScrollBehavior()
    val scrollState = rememberScrollState()
    val navigator = LocalNavigator.current
    val loadingDialog = rememberLoadingDialog()
    val scope = rememberCoroutineScope()

    ExpressiveScaffold(
        topBar = {
            HomeTopBar(
                uiState = uiState,
                customization = customization,
                onReboot = { viewModel.dispatch(HomeUiAction.Reboot(it)) },
                scrollBehavior = scrollBehavior,
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        snackbarHost = {
            CouiSnackBarHost(
                modifier = Modifier.padding(bottom = bottomPadding),
                hostState = LocalSnackbarHost.current,
            )
        },
        topBarScrollBehavior = scrollBehavior,
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .managerVerticalScroll(scrollState)
                    .nestedScroll(scrollBehavior.nestedScrollConnection)
                    .padding(innerPadding)
                    .padding(horizontal = ScreenEdgePadding),
            ) {
                if (uiState.isCoreDataLoaded) {
                    if (uiState.systemStatus.isManager && !uiState.systemStatus.isFullFeatured) {
                        if (uiState.systemStatus.kernelUAPIVersion > uiState.systemStatus.managerUAPIVersion) {
                            WarningCard(
                                message = appStringResource(R.string.require_manager_version),
                                icon = {
                                    Icon(
                                        imageVector = Icons.TwoTone.Error,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                onClick = {
                                    if (uiState.systemStatus.isLateLoadMode) return@WarningCard
                                    navigator.push(Route.Install(preselectedKernelUri = null))
                                },
                            )
                        } else {
                            WarningCard(
                                message = if (uiState.systemStatus.lkmMode == true) {
                                    appStringResource(R.string.require_kernel_version)
                                } else {
                                    appStringResource(R.string.require_kernel_version_gki)
                                },
                                icon = {
                                    Icon(
                                        imageVector = Icons.TwoTone.Error,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                onClick = {
                                    if (uiState.systemStatus.isLateLoadMode) return@WarningCard
                                    navigator.push(Route.Install(preselectedKernelUri = null))
                                },
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    if (BuildConfig.DEBUG) {
                        WarningCard(
                            message = appStringResource(R.string.debug_version_notice),
                            icon = {
                                Icon(
                                    imageVector = Icons.TwoTone.Error,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    if (!uiState.systemStatus.isOfficialSignature) {
                        WarningCard(
                            message = appStringResource(
                                R.string.unofficial_version_notice,
                                appStringResource(R.string.app_name),
                            ),
                            icon = {
                                Icon(
                                    imageVector = Icons.TwoTone.Error,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    if (BuildConfig.IS_PR_BUILD || uiState.systemStatus.isPrBuild) {
                        WarningCard(
                            message = appStringResource(R.string.home_pr_build_warning),
                            icon = {
                                Icon(
                                    imageVector = Icons.TwoTone.Error,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    if (uiState.systemStatus.kernelPatchImplementation == KernelPatchImplementation.OFFICIAL) {
                        WarningCard(
                            message = appStringResource(R.string.conflict_with_apatch),
                            icon = {
                                Icon(
                                    imageVector = Icons.TwoTone.Error,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    if (uiState.systemStatus.ksuVersion != null && !uiState.systemStatus.isRootAvailable) {
                        WarningCard(
                            message = appStringResource(R.string.grant_root_failed),
                            icon = {
                                Icon(
                                    imageVector = Icons.TwoTone.Error,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    StatusCard(
                        uiState = uiState,
                        customization = customization,
                        onClickInstall = {
                            if (uiState.systemStatus.isLateLoadMode) return@StatusCard
                            navigator.push(Route.Install(preselectedKernelUri = null))
                        },
                        onClickJailbreak = {
                            loadingDialog.showLoading()
                            context.startService(Intent(context, MagicaService::class.java))
                            scope.launch(Dispatchers.IO) {
                                delay(30_000.milliseconds)
                                withContext(Dispatchers.Main) {
                                    loadingDialog.hide()
                                    Toast.makeText(
                                        context,
                                        context.appString(R.string.jailbreak_timeout),
                                        Toast.LENGTH_LONG,
                                    ).show()
                                }
                            }
                        },
                    )
                    if (uiState.systemStatus.ksuVersion != null) {
                        when (customization.homeLayoutStyle) {
                            HomeLayoutStyle.DASHBOARD -> {
                                Spacer(modifier = Modifier.height(10.dp))
                                HomeDashboardSection(
                                    systemStatus = uiState.systemStatus,
                                    systemInfo = uiState.systemInfo,
                                    navigator = navigator,
                                )
                            }

                            HomeLayoutStyle.GRID, HomeLayoutStyle.STATS -> {
                                Spacer(modifier = Modifier.height(10.dp))
                                HomeQuickStatsRow(
                                    systemInfo = uiState.systemInfo,
                                    navigator = navigator,
                                )
                            }

                            else -> Unit
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                if (customization.showHomeUpdateBanner) {
                    ManagerUpdateCard(uiState.stableManagerUpdate)
                    ManagerUpdateCard(uiState.betaManagerUpdate)
                    if (uiState.isBetaManagerUpdateCheckFailed) {
                        WarningCard(
                            message = appStringResource(R.string.beta_update_check_failed),
                            icon = {
                                Icon(
                                    imageVector = Icons.TwoTone.Error,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }

                if (uiState.isExtendedDataLoaded) {
                    InfoCard(
                        systemStatus = uiState.systemStatus,
                        systemInfo = uiState.systemInfo,
                        isSimpleMode = uiState.isSimpleMode &&
                            customization.homeLayoutStyle != HomeLayoutStyle.STATS,
                        showHomeCardIcons = uiState.showHomeCardIcons,
                        customization = customization,
                        navigator = navigator,
                    )
                }

                if (!uiState.isSimpleMode && customization.homeLayoutStyle != HomeLayoutStyle.FOCUS) {
                    when (customization.supportLinksStyle) {
                        SupportLinksStyle.HIDDEN -> Unit

                        SupportLinksStyle.CUSTOM -> {
                            CustomSupportCard(customization, uiState.showHomeCardIcons)
                            LearnMoreCard(uiState.showHomeCardIcons)
                        }

                        else -> {
                            DonateCard(uiState.showHomeCardIcons)
                            LearnMoreCard(uiState.showHomeCardIcons)
                        }
                    }
                }

                Spacer(Modifier.height(bottomPadding + 16.dp))
            }
            HomeStickerOverlay(customization = customization)
        }
    }
}

@Composable
private fun ManagerUpdateCard(update: ManagerUpdateInfo?) {
    val visibilityState = remember { MutableTransitionState(false) }
    var displayedUpdate by remember { mutableStateOf<ManagerUpdateInfo?>(null) }

    LaunchedEffect(update) {
        if (update != null) displayedUpdate = update
        visibilityState.targetState = update != null
    }

    AnimatedVisibility(
        visibleState = visibilityState,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
    ) {
        displayedUpdate?.let { updateInfo ->
            ManagerUpdateCardContent(updateInfo)
        }
    }
}

@Composable
private fun ManagerUpdateCardContent(updateInfo: ManagerUpdateInfo) {
    val context = LocalContext.current
    val permissionRequestInterface = LocalPermissionRequestInterface.current
    val enqueueManagerUpdate = koinInject<EnqueueManagerUpdateUseCase>()
    val channelTitle = appStringResource(
        if (updateInfo.channel == ManagerUpdateChannel.STABLE) {
            R.string.manager_update_stable
        } else {
            R.string.manager_update_beta
        },
    )
    val message = if (updateInfo.channel == ManagerUpdateChannel.STABLE) {
        appStringResource(R.string.new_version_available, updateInfo.versionCode)
    } else {
        appStringResource(R.string.beta_version_available, updateInfo.versionCode)
    }
    val updateText = appStringResource(R.string.module_update)
    val details = appStringResource(
        R.string.manager_update_details,
        updateInfo.versionName,
        updateInfo.versionCode,
        updateInfo.abi,
    )
    val dialogContent = if (updateInfo.changelog.isBlank()) {
        details
    } else {
        "$details\n\n${updateInfo.changelog}"
    }
    val updateDialog = rememberConfirmDialog(
        onConfirm = {
            downloadManagerUpdate(
                context,
                permissionRequestInterface,
                updateInfo,
                enqueueManagerUpdate,
            )
        },
    )

    WarningCard(
        message = message,
        color = MaterialTheme.colorScheme.inverseSurface,
        icon = {
            Icon(
                imageVector = Icons.TwoTone.Info,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
        },
        onClick = {
            updateDialog.showConfirm(
                title = channelTitle,
                content = dialogContent,
                markdown = updateInfo.changelog.isNotBlank(),
                confirm = updateText,
            )
        },
    )

    Spacer(modifier = Modifier.height(10.dp))
}

@Composable
private fun HomeTopBar(
    uiState: HomeUiState,
    customization: CustomizationState,
    onReboot: (String) -> Unit,
    scrollBehavior: ManagerTopBarScrollBehavior? = null,
) {
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val titleImageFile = customization.homeTitleImagePath?.let(::File)?.takeIf { it.isFile }
    val resolvedTitle = customization.homeTitleText.ifBlank { appStringResource(R.string.app_name) }
    var showRebootDropdown by remember { mutableStateOf(false) }

    val actions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
        ManagerTopBarButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                navigator.push(Route.HomeCustomization)
            },
        ) {
            Icon(
                imageVector = Icons.TwoTone.Palette,
                contentDescription = appStringResource(R.string.home_customization_title),
            )
        }

        if (uiState.systemInfo.susfsVersionSupported) {
            ManagerTopBarButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                    navigator.push(Route.SuSFSConfig)
                },
            ) {
                Icon(
                    imageVector = Icons.TwoTone.Tune,
                    contentDescription = appStringResource(R.string.susfs_config_setting_title),
                )
            }
        }

        KsuIsValid {
            val baseMethods = mapOf(
                R.string.reboot to "",
                R.string.reboot_soft to "soft_reboot",
                R.string.reboot_recovery to "recovery",
                R.string.reboot_bootloader to "bootloader",
                R.string.reboot_download to "download",
                R.string.reboot_edl to "edl",
            )
            val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager?

            @Suppress("DEPRECATION")
            val methods = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && pm?.isRebootingUserspaceSupported == true) {
                baseMethods + (R.string.reboot_userspace to "userspace")
            } else {
                baseMethods
            }
            val menuItems = methods.map { (resId, reason) ->
                CouiMenuItem(
                    value = reason,
                    text = appStringResource(resId),
                )
            }
            ManagerTopBarMenu(
                expanded = showRebootDropdown,
                onExpandedChange = { showRebootDropdown = it },
                items = menuItems,
                onItemClick = { reason ->
                    haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                    showRebootDropdown = false
                    onReboot(reason)
                },
            ) {
                Icon(
                    imageVector = Icons.TwoTone.PowerSettingsNew,
                    contentDescription = appStringResource(R.string.reboot),
                )
            }
        }
    }

    if (titleImageFile != null) {
        ManagerLargeTopAppBar(
            title = {
                LocalFileMediaImage(
                    file = titleImageFile,
                    modifier = Modifier.height(34.dp),
                    contentScale = ContentScale.Fit,
                    revision = customization.mediaRevision,
                )
            },
            actions = actions,
            scrollBehavior = scrollBehavior,
        )
    } else {
        ManagerLargeTopAppBar(
            title = resolvedTitle,
            actions = actions,
            scrollBehavior = scrollBehavior,
        )
    }
}

@Composable
private fun StatusCard(
    uiState: HomeUiState,
    customization: CustomizationState,
    onClickInstall: () -> Unit = {},
    onClickJailbreak: () -> Unit = {},
) {
    val systemStatus = uiState.systemStatus
    when {
        systemStatus.ksuVersion != null -> {
            WorkingStatusHeroCard(
                systemStatus = systemStatus,
                customization = customization,
                onClick = if (systemStatus.isRootAvailable || systemStatus.kernelVersion.isGKI()) {
                    onClickInstall
                } else {
                    null
                },
            )
        }

        systemStatus.kernelVersion.isGKI() -> {
            val containerColor = MaterialTheme.colorScheme.secondaryContainer
            CouiCardFrame(
                modifier = Modifier.fillMaxWidth(),
                containerColor = containerColor,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                onClick = if (systemStatus.isRootAvailable || systemStatus.kernelVersion.isGKI()) {
                    onClickInstall
                } else {
                    null
                },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.TwoTone.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = appStringResource(R.string.home_not_installed),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        )
                        Text(
                            text = appStringResource(R.string.home_click_to_install),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (systemStatus.isSELinuxPermissive) {
                        Spacer(Modifier.width(10.dp))
                        val accent = CouiTheme.colorScheme.controlAccent
                        ManagerActionButton(
                            onClick = onClickJailbreak,
                            style = CouiButtonStyle.Primary,
                            colors = CouiButtonDefaults.primaryColors(
                                surface = accent,
                                content = CouiTheme.colorScheme.onAccent,
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        ) {
                            Text(appStringResource(R.string.home_jailbreak))
                        }
                    }
                }
            }
        }

        else -> {
            CouiCardFrame(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.TwoTone.Block,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = appStringResource(R.string.home_unsupported),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        )
                        Text(
                            text = appStringResource(R.string.home_unsupported_reason),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LearnMoreCard(showIcon: Boolean = true) {
    val uriHandler = LocalUriHandler.current
    val url = stringResource(R.string.home_learn_kernelsu_url)

    CouiSegmentedColumn(
        modifier = Modifier.fillMaxWidth(),
        title = appStringResource(R.string.learn_more),
    ) {
        item {
            CouiSegmentedListItem(
                leadingContent = if (showIcon) {
                    { Icon(Icons.AutoMirrored.TwoTone.MenuBook, contentDescription = null) }
                } else {
                    null
                },
                headlineContent = { Text(appStringResource(R.string.home_learn_kernelsu)) },
                supportingContent = { Text(appStringResource(R.string.home_click_to_learn_kernelsu)) },
                onClick = { uriHandler.openUri(url) },
            )
        }
    }
}

@Composable
fun DonateCard(showIcon: Boolean = true) {
    val uriHandler = LocalUriHandler.current

    CouiSegmentedColumn(
        modifier = Modifier.fillMaxWidth(),
        title = appStringResource(R.string.home_support_title),
    ) {
        item {
            CouiSegmentedListItem(
                leadingContent = if (showIcon) {
                    { Icon(Icons.TwoTone.VolunteerActivism, contentDescription = null) }
                } else {
                    null
                },
                headlineContent = { Text(appStringResource(R.string.home_support_title)) },
                supportingContent = { Text(appStringResource(R.string.home_support_content)) },
                onClick = { uriHandler.openUri("https://patreon.com/weishu") },
            )
        }
    }
}

@Composable
private fun InfoCard(
    systemStatus: KernelStatus,
    systemInfo: HomeSystemInfo,
    isSimpleMode: Boolean,
    showHomeCardIcons: Boolean,
    customization: CustomizationState,
    navigator: Navigator,
) {
    val managersList = systemInfo.managersList
    val appName = appStringResource(R.string.app_name)
    val dynamicMgrLabel = appStringResource(R.string.dynamic_managerature)
    val unknownSigLabel = appStringResource(R.string.unknown_signature)
    val noActiveMgrLabel = appStringResource(R.string.no_active_manager)

    CouiSegmentedColumn(
        modifier = Modifier.fillMaxWidth(),
        title = appStringResource(R.string.home_version_info),
    ) {
        item(visible = !isSimpleMode) {
            CouiSegmentedListItem(
                leadingContent = if (showHomeCardIcons) {
                    { Icon(Icons.TwoTone.Smartphone, contentDescription = null) }
                } else {
                    null
                },
                headlineContent = { Text(appStringResource(R.string.home_device_model)) },
                supportingContent = { Text(systemInfo.deviceModel) },
            )
        }

        item {
            CouiSegmentedListItem(
                leadingContent = if (showHomeCardIcons) {
                    { Icon(Icons.TwoTone.DeveloperBoard, contentDescription = null) }
                } else {
                    null
                },
                headlineContent = { Text(appStringResource(R.string.home_kernel)) },
                supportingContent = { Text(systemInfo.kernelRelease) },
            )
        }

        item {
            CouiSegmentedListItem(
                leadingContent = if (showHomeCardIcons) {
                    { Icon(Icons.TwoTone.Android, contentDescription = null) }
                } else {
                    null
                },
                headlineContent = { Text(appStringResource(R.string.home_android_version)) },
                supportingContent = { Text(systemInfo.androidVersion) },
            )
        }

        item(visible = systemStatus.isManager && customization.showHomeKernelInfo) {
            CouiSegmentedListItem(
                leadingContent = if (showHomeCardIcons) {
                    { Icon(Icons.TwoTone.Memory, contentDescription = null) }
                } else {
                    null
                },
                headlineContent = { Text(appStringResource(R.string.home_kernel_version)) },
                supportingContent = { Text(systemStatus.ksuFullVersion.orEmpty()) },
            )
        }

        item {
            CouiSegmentedListItem(
                leadingContent = if (showHomeCardIcons) {
                    { Icon(Icons.TwoTone.Tag, contentDescription = null) }
                } else {
                    null
                },
                headlineContent = { Text(appStringResource(R.string.home_manager_version)) },
                supportingContent = {
                    Text(
                        "${systemInfo.managerVersion.first} (${systemInfo.managerVersion.second}/${systemInfo.managerVersion.third})",
                    )
                },
            )
        }

        item(
            visible = !isSimpleMode &&
                customization.showHomeSusfsInfo &&
                systemInfo.susfsVersionSupported &&
                systemInfo.susfsEnabled &&
                systemInfo.susfsVersion.isNotEmpty(),
        ) {
            CouiSegmentedListItem(
                leadingContent = if (showHomeCardIcons) {
                    { Icon(Icons.TwoTone.Settings, contentDescription = null) }
                } else {
                    null
                },
                headlineContent = { Text(appStringResource(R.string.home_susfs_version)) },
                supportingContent = { Text(systemInfo.susfsVersion) },
                onClick = { navigator.push(Route.SuSFSConfig) },
            )
        }
    }

    CouiSegmentedColumn(
        modifier = Modifier.fillMaxWidth(),
        title = appStringResource(R.string.home_status_info),
    ) {
        item(visible = customization.showHomeSelinuxInfo) {
            CouiSegmentedListItem(
                leadingContent = if (showHomeCardIcons) {
                    { Icon(Icons.TwoTone.Security, contentDescription = null) }
                } else {
                    null
                },
                headlineContent = { Text(appStringResource(R.string.home_selinux_status)) },
                supportingContent = { Text(systemInfo.selinuxStatus) },
            )
        }

        item(visible = customization.showHomeSeccompInfo) {
            val seccompDisplay = when (systemInfo.seccompStatus) {
                -1 -> appStringResource(R.string.seccomp_status_not_supported)
                0 -> appStringResource(R.string.seccomp_status_disabled)
                1 -> appStringResource(R.string.seccomp_status_strict)
                2 -> appStringResource(R.string.seccomp_status_filter)
                else -> appStringResource(R.string.seccomp_status_unknown)
            }

            CouiSegmentedListItem(
                leadingContent = if (showHomeCardIcons) {
                    { Icon(Icons.TwoTone.FilterList, contentDescription = null) }
                } else {
                    null
                },
                headlineContent = { Text(appStringResource(R.string.home_seccomp_status)) },
                supportingContent = { Text(seccompDisplay) },
            )
        }

        item(
            visible = !isSimpleMode &&
                customization.showHomeManagersInfo &&
                managersList != null,
        ) {
            val signatureMap = managersList?.managers.orEmpty().groupBy { it.signatureIndex }
            val managersText = buildString {
                signatureMap.toSortedMap().forEach { (signatureIndex, managers) ->
                    append(managers.joinToString(", ") { "UID: ${it.uid}" })
                    append(" ")
                    append(
                        when (signatureIndex) {
                            0 -> "($appName)"

                            255 -> "($dynamicMgrLabel)"

                            else -> if (signatureIndex >= 1) {
                                "(${appStringResource(R.string.signature_index, signatureIndex)})"
                            } else {
                                "($unknownSigLabel)"
                            }
                        },
                    )
                    append(" | ")
                }
            }.trimEnd(' ', '|')

            CouiSegmentedListItem(
                leadingContent = if (showHomeCardIcons) {
                    { Icon(Icons.TwoTone.Group, contentDescription = null) }
                } else {
                    null
                },
                headlineContent = { Text(appStringResource(R.string.multi_manager_list)) },
                supportingContent = { Text(managersText.ifEmpty { noActiveMgrLabel }) },
            )
        }

        item(visible = !isSimpleMode && systemStatus.isFullFeatured) {
            CouiSegmentedListItem(
                leadingContent = if (showHomeCardIcons) {
                    { Icon(Icons.TwoTone.Tune, contentDescription = null) }
                } else {
                    null
                },
                headlineContent = { Text(appStringResource(R.string.home_hook_type)) },
                supportingContent = { Text(systemStatus.hookType) },
            )
        }

        item(
            visible = !isSimpleMode &&
                customization.showHomeMountInfo &&
                systemStatus.isRootAvailable,
        ) {
            val mountDesc = buildString {
                append(systemInfo.mountModeText.ifBlank { appStringResource(R.string.mount_mode_nomount_title) })
                if (systemInfo.nomountStatusText.isNotBlank()) {
                    append(" • ")
                    append(systemInfo.nomountStatusText)
                }
            }
            CouiSegmentedListItem(
                leadingContent = if (showHomeCardIcons) {
                    { Icon(Icons.TwoTone.Folder, contentDescription = null) }
                } else {
                    null
                },
                headlineContent = { Text(appStringResource(R.string.home_mount_backend)) },
                supportingContent = { Text(mountDesc) },
                onClick = { navigator.push(Route.Nomount) },
            )
        }

        item(
            visible = !isSimpleMode &&
                customization.showHomeZygiskInfo &&
                systemStatus.isRootAvailable,
        ) {
            CouiSegmentedListItem(
                leadingContent = if (showHomeCardIcons) {
                    { Icon(Icons.TwoTone.Extension, contentDescription = null) }
                } else {
                    null
                },
                headlineContent = { Text(appStringResource(R.string.home_zygisk_implement)) },
                supportingContent = {
                    Text(
                        systemInfo.zygiskImplement.takeIf {
                            it.isNotEmpty() && it != "None"
                        } ?: appStringResource(R.string.folk_zygisk_disabled),
                    )
                },
                onClick = { navigator.push(Route.FolkZygisk) },
            )
        }

        item(
            visible = !isSimpleMode &&
                customization.showHomeMountInfo &&
                systemInfo.metaModuleImplement.isNotEmpty() &&
                systemInfo.metaModuleImplement != "None",
        ) {
            CouiSegmentedListItem(
                leadingContent = if (showHomeCardIcons) {
                    { Icon(Icons.TwoTone.Extension, contentDescription = null) }
                } else {
                    null
                },
                headlineContent = { Text(appStringResource(R.string.home_meta_module_implement)) },
                supportingContent = { Text(systemInfo.metaModuleImplement) },
            )
        }
    }
}
