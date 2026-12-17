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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.twotone.MenuBook
import androidx.compose.material.icons.twotone.Android
import androidx.compose.material.icons.twotone.DeveloperBoard
import androidx.compose.material.icons.twotone.Error
import androidx.compose.material.icons.twotone.Extension
import androidx.compose.material.icons.twotone.FilterList
import androidx.compose.material.icons.twotone.Group
import androidx.compose.material.icons.twotone.Info
import androidx.compose.material.icons.twotone.Memory
import androidx.compose.material.icons.twotone.PowerSettingsNew
import androidx.compose.material.icons.twotone.Security
import androidx.compose.material.icons.twotone.Settings
import androidx.compose.material.icons.twotone.Smartphone
import androidx.compose.material.icons.twotone.Tag
import androidx.compose.material.icons.twotone.Tune
import androidx.compose.material.icons.twotone.VolunteerActivism
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.menu.CouiMenuItem
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.bakasu.bakasu.BuildConfig
import org.bakasu.bakasu.Natives.KernelPatchImplementation
import org.bakasu.bakasu.R
import org.bakasu.bakasu.domain.model.HomeCardId
import org.bakasu.bakasu.domain.model.HomeHeaderConfig
import org.bakasu.bakasu.domain.model.HomeInfoRowId
import org.bakasu.bakasu.domain.model.HomeLayoutConfig
import org.bakasu.bakasu.domain.model.HomeSystemInfo
import org.bakasu.bakasu.domain.model.KernelStatus
import org.bakasu.bakasu.domain.model.ManagerUpdateChannel
import org.bakasu.bakasu.domain.model.ManagerUpdateInfo
import org.bakasu.bakasu.domain.usecase.EnqueueManagerUpdateUseCase
import org.bakasu.bakasu.magica.MagicaService
import org.bakasu.bakasu.ui.component.AppTopAppBar
import org.bakasu.bakasu.ui.component.HomeQuickStatsRow
import org.bakasu.bakasu.ui.component.HomeStatusBanner
import org.bakasu.bakasu.ui.component.HomeTitleImageHeader
import org.bakasu.bakasu.ui.component.KsuIsValid
import org.bakasu.bakasu.ui.component.SwipeableSnackbarHost
import org.bakasu.bakasu.ui.component.TopBarIconPill
import org.bakasu.bakasu.ui.component.WarningCard
import org.bakasu.bakasu.ui.component.coui.ManagerTopBarMenu
import org.bakasu.bakasu.ui.component.rememberConfirmDialog
import org.bakasu.bakasu.ui.component.rememberLoadingDialog
import org.bakasu.bakasu.ui.component.settings.SegmentedColumn
import org.bakasu.bakasu.ui.component.settings.SettingsBaseWidget
import org.bakasu.bakasu.ui.component.toStatusBannerData
import org.bakasu.bakasu.ui.navigation.LocalNavigator
import org.bakasu.bakasu.ui.navigation.Route
import org.bakasu.bakasu.ui.screen.BottomBarDestination
import org.bakasu.bakasu.ui.strings.appString
import org.bakasu.bakasu.ui.strings.appStringResource
import org.bakasu.bakasu.ui.theme.ScreenEdgePadding
import org.bakasu.bakasu.ui.theme.blurSource
import org.bakasu.bakasu.ui.util.LocalHandlePageChange
import org.bakasu.bakasu.ui.util.LocalPermissionRequestInterface
import org.bakasu.bakasu.ui.util.LocalSnackbarHost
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomePage(
    bottomPadding: Dp,
) {
    val context = LocalContext.current
    val viewModel = koinViewModel<HomeViewModel>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val customizationState by viewModel.customizationState.collectAsStateWithLifecycle()
    val handlePageChange = LocalHandlePageChange.current
    val pages = remember(uiState.systemStatus.isFullFeatured) {
        BottomBarDestination.getPages(uiState.systemStatus.isFullFeatured)
    }
    val superuserPageIndex = remember(pages) { pages.indexOf(BottomBarDestination.SuperUser) }
    val modulePageIndex = remember(pages) { pages.indexOf(BottomBarDestination.Module) }
    val onOpenSuperuser: (() -> Unit)? = if (superuserPageIndex >= 0) {
        { handlePageChange(superuserPageIndex) }
    } else {
        null
    }
    val onOpenModules: (() -> Unit)? = if (modulePageIndex >= 0) {
        { handlePageChange(modulePageIndex) }
    } else {
        null
    }

    LaunchedEffect(Unit) {
        viewModel.dispatch(HomeUiAction.AwaitInitialData)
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

    val topAppBarState = rememberTopAppBarState()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(topAppBarState)
    val scrollState = rememberScrollState()
    val navigator = LocalNavigator.current
    val loadingDialog = rememberLoadingDialog()
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopBar(
                uiState = uiState,
                headerConfig = customizationState.header,
                onReboot = { viewModel.dispatch(HomeUiAction.Reboot(it)) },
                scrollBehavior = scrollBehavior,
            )
        },
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
        snackbarHost = {
            SwipeableSnackbarHost(
                modifier = Modifier.padding(bottom = bottomPadding),
                hostState = LocalSnackbarHost.current,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .blurSource()
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .verticalScroll(scrollState)
                // the scaffold's own padding carries the horizontal safe-drawing insets, so the
                // gutter is measured from the display's safe area rather than its edge
                .padding(innerPadding)
                .padding(
                    top = 2.dp,
                    start = ScreenEdgePadding,
                    end = ScreenEdgePadding,
                ),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            // 状态卡片
            if (uiState.isCoreDataLoaded) {
                if (uiState.systemStatus.isManager && !uiState.systemStatus.isFullFeatured) {
                    if ((
                            uiState.systemStatus.kernelUAPIVersion
                                ?: 1
                            ) > uiState.systemStatus.managerUAPIVersion
                    ) {
                        WarningCard(
                            message = appStringResource(R.string.require_manager_version),
                            icon = {
                                Icon(
                                    imageVector = Icons.TwoTone.Error,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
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
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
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

                // 警告信息
                if (BuildConfig.DEBUG) {
                    WarningCard(
                        message = appStringResource(R.string.debug_version_notice),
                        icon = {
                            Icon(
                                imageVector = Icons.TwoTone.Error,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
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
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                if (BuildConfig.IS_PR_BUILD || uiState.systemStatus.isPrBuild) {
                    WarningCard(
                        message = appStringResource(
                            id = R.string.home_pr_build_warning,
                        ),
                        icon = {
                            Icon(
                                imageVector = Icons.TwoTone.Error,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                if (uiState.systemStatus.kernelPatchImplementation == KernelPatchImplementation.OFFICIAL) {
                    WarningCard(
                        message = appStringResource(
                            R.string.conflict_with_apatch,
                        ),
                        icon = {
                            Icon(
                                imageVector = Icons.TwoTone.Error,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                if (uiState.systemStatus.ksuVersion != null && !uiState.systemStatus.isRootAvailable) {
                    WarningCard(
                        message = appStringResource(id = R.string.grant_root_failed),
                        icon = {
                            Icon(
                                imageVector = Icons.TwoTone.Error,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }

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

            val layout = remember(customizationState.layout) {
                customizationState.layout.normalized()
            }
            layout.cardOrder.forEach { cardId ->
                when (cardId) {
                    HomeCardId.STATUS_BANNER -> {
                        if (uiState.isCoreDataLoaded) {
                            val status = uiState.systemStatus
                            HomeStatusBanner(
                                data = uiState.toStatusBannerData(),
                                config = customizationState.banner,
                                onClick = {
                                    if (
                                        (status.isRootAvailable || status.kernelVersion.isGKI()) &&
                                        !status.isLateLoadMode
                                    ) {
                                        navigator.push(Route.Install(preselectedKernelUri = null))
                                    }
                                },
                                onLongClick = {
                                    navigator.push(Route.HomeCustomization)
                                },
                                onClickJailbreak = {
                                    loadingDialog.showLoading()
                                    context.startService(Intent(context, MagicaService::class.java))
                                    // Manager will be force-stopped and restarted by late-load on success.
                                    // If that doesn't happen within timeout, jailbreak likely failed.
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
                                onClickSuperuser = onOpenSuperuser,
                                onClickModules = onOpenModules,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                    }

                    HomeCardId.QUICK_STATS -> {
                        if (
                            layout.isCardVisible(HomeCardId.QUICK_STATS) &&
                            uiState.isCoreDataLoaded &&
                            uiState.systemStatus.ksuVersion != null
                        ) {
                            HomeQuickStatsRow(
                                superuserCount = uiState.systemInfo.superuserCount,
                                moduleCount = uiState.systemInfo.moduleCount,
                                onClickSuperuser = onOpenSuperuser,
                                onClickModules = onOpenModules,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                    }

                    HomeCardId.VERSION_INFO -> {
                        if (
                            layout.isCardVisible(HomeCardId.VERSION_INFO) &&
                            uiState.isExtendedDataLoaded
                        ) {
                            VersionInfoCard(
                                systemStatus = uiState.systemStatus,
                                systemInfo = uiState.systemInfo,
                                isSimpleMode = uiState.isSimpleMode,
                                showHomeCardIcons = uiState.showHomeCardIcons,
                                layout = layout,
                            )
                        }
                    }

                    HomeCardId.SYSTEM_STATUS -> {
                        if (
                            layout.isCardVisible(HomeCardId.SYSTEM_STATUS) &&
                            uiState.isExtendedDataLoaded
                        ) {
                            SystemStatusCard(
                                systemStatus = uiState.systemStatus,
                                systemInfo = uiState.systemInfo,
                                isSimpleMode = uiState.isSimpleMode,
                                showHomeCardIcons = uiState.showHomeCardIcons,
                                layout = layout,
                            )
                        }
                    }

                    HomeCardId.SUPPORT_DONATE -> {
                        if (!uiState.isSimpleMode && layout.isCardVisible(HomeCardId.SUPPORT_DONATE)) {
                            DonateCard(uiState.showHomeCardIcons)
                        }
                    }

                    HomeCardId.LEARN_MORE -> {
                        if (!uiState.isSimpleMode && layout.isCardVisible(HomeCardId.LEARN_MORE)) {
                            LearnMoreCard(uiState.showHomeCardIcons)
                        }
                    }
                }
            }

            Spacer(Modifier.height(bottomPadding))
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TopBar(
    uiState: HomeUiState,
    headerConfig: HomeHeaderConfig,
    onReboot: (String) -> Unit,
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    val navigator = LocalNavigator.current

    AppTopAppBar(
        title = {
            HomeTitleImageHeader(
                header = headerConfig,
                fallbackTitle = appStringResource(R.string.app_name),
            )
        },
        actions = {
            if (uiState.isCoreDataLoaded) {
                // SuSFS 配置按钮
                if (uiState.systemInfo.susfsVersionSupported) {
                    TopBarIconPill(onClick = {
                        navigator.push(Route.SuSFSConfig)
                    }) {
                        Icon(
                            imageVector = Icons.TwoTone.Tune,
                            contentDescription = appStringResource(R.string.susfs_config_setting_title),
                        )
                    }
                }

                // 重启按钮
                var showDropdown by remember { mutableStateOf(false) }
                KsuIsValid(uiState.systemStatus) {
                    if (uiState.systemStatus.isRootAvailable) {
                        val pm = LocalContext.current.getSystemService(Context.POWER_SERVICE) as PowerManager?
                        val rebootItems = buildList {
                            add(CouiMenuItem(value = "", text = appStringResource(R.string.reboot)))
                            add(CouiMenuItem(value = "soft_reboot", text = appStringResource(R.string.reboot_soft)))
                            add(CouiMenuItem(value = "recovery", text = appStringResource(R.string.reboot_recovery)))
                            add(CouiMenuItem(value = "bootloader", text = appStringResource(R.string.reboot_bootloader)))
                            add(CouiMenuItem(value = "download", text = appStringResource(R.string.reboot_download)))
                            add(CouiMenuItem(value = "edl", text = appStringResource(R.string.reboot_edl)))
                            @Suppress("DEPRECATION")
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && pm?.isRebootingUserspaceSupported == true) {
                                add(CouiMenuItem(value = "userspace", text = appStringResource(R.string.reboot_userspace)))
                            }
                        }

                        ManagerTopBarMenu(
                            expanded = showDropdown,
                            onExpandedChange = { showDropdown = it },
                            items = rebootItems,
                            showSelectionCheckmark = false,
                            onItemClick = { reason ->
                                showDropdown = false
                                onReboot(reason)
                            },
                        ) {
                            Icon(
                                imageVector = Icons.TwoTone.PowerSettingsNew,
                                contentDescription = appStringResource(id = R.string.reboot),
                            )
                        }
                    }
                }
            }
        },
        scrollBehavior = scrollBehavior,
    )
}

@Composable
fun LearnMoreCard(
    showIcon: Boolean,
) {
    val uriHandler = LocalUriHandler.current
    val url = appStringResource(R.string.home_learn_kernelsu_url)

    SegmentedColumn(
        modifier = Modifier.fillMaxWidth(),
        title = appStringResource(R.string.learn_more),
        contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp),
    ) {
        item {
            SettingsBaseWidget(
                icon = Icons.AutoMirrored.TwoTone.MenuBook.takeIf { showIcon },
                iconPlaceholder = false,
                title = appStringResource(R.string.home_learn_kernelsu),
                description = appStringResource(R.string.home_click_to_learn_kernelsu),
                onClick = {
                    uriHandler.openUri(url)
                },
            )
        }
    }
}

@Composable
fun DonateCard(
    showIcon: Boolean,
) {
    val uriHandler = LocalUriHandler.current
    SegmentedColumn(
        modifier = Modifier.fillMaxWidth(),
        title = appStringResource(R.string.home_support_title),
        contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp),
    ) {
        item {
            SettingsBaseWidget(
                icon = Icons.TwoTone.VolunteerActivism.takeIf { showIcon },
                iconPlaceholder = false,
                title = appStringResource(R.string.home_support_title),
                description = appStringResource(R.string.home_support_content),
                onClick = {
                    uriHandler.openUri("https://patreon.com/weishu")
                },
            )
        }
    }
}

@Composable
private fun VersionInfoCard(
    systemStatus: KernelStatus,
    systemInfo: HomeSystemInfo,
    isSimpleMode: Boolean,
    showHomeCardIcons: Boolean,
    layout: HomeLayoutConfig,
) {
    SegmentedColumn(
        title = appStringResource(R.string.home_version_info),
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp),
    ) {
        item(
            visible = layout.isInfoRowVisible(HomeInfoRowId.DEVICE_MODEL),
        ) {
            SettingsBaseWidget(
                icon = Icons.TwoTone.Smartphone.takeIf { showHomeCardIcons },
                iconPlaceholder = false,
                title = appStringResource(R.string.home_device_model),
                description = systemInfo.deviceModel,
            )
        }

        item(
            visible = layout.isInfoRowVisible(HomeInfoRowId.KERNEL_RELEASE),
        ) {
            SettingsBaseWidget(
                icon = Icons.TwoTone.DeveloperBoard.takeIf { showHomeCardIcons },
                iconPlaceholder = false,
                title = appStringResource(R.string.home_kernel),
                description = systemInfo.kernelRelease,
            )
        }

        item(
            visible = !isSimpleMode && layout.isInfoRowVisible(HomeInfoRowId.ANDROID_VERSION),
        ) {
            SettingsBaseWidget(
                icon = Icons.TwoTone.Android.takeIf { showHomeCardIcons },
                iconPlaceholder = false,
                title = appStringResource(R.string.home_android_version),
                description = systemInfo.androidVersion,
            )
        }

        item(
            visible = systemStatus.isManager && layout.isInfoRowVisible(HomeInfoRowId.KSU_VERSION),
        ) {
            SettingsBaseWidget(
                icon = Icons.TwoTone.Memory.takeIf { showHomeCardIcons },
                iconPlaceholder = false,
                title = appStringResource(R.string.home_kernel_version),
                description = systemStatus.ksuFullVersion.orEmpty(),
            )
        }

        item(
            visible = layout.isInfoRowVisible(HomeInfoRowId.MANAGER_VERSION),
        ) {
            SettingsBaseWidget(
                icon = Icons.TwoTone.Tag.takeIf { showHomeCardIcons },
                iconPlaceholder = false,
                title = appStringResource(R.string.home_manager_version),
                description = "${systemInfo.managerVersion.first} (${systemInfo.managerVersion.second}/${systemInfo.managerVersion.third})",
            )
        }

        item(
            visible = !isSimpleMode &&
                systemInfo.susfsEnabled &&
                systemInfo.susfsVersion.isNotEmpty() &&
                layout.isInfoRowVisible(HomeInfoRowId.SUSFS_VERSION),
        ) {
            SettingsBaseWidget(
                icon = Icons.TwoTone.Settings.takeIf { showHomeCardIcons },
                iconPlaceholder = false,
                title = appStringResource(R.string.home_susfs_version),
                description = systemInfo.susfsVersion,
            )
        }
    }
}

@Composable
private fun SystemStatusCard(
    systemStatus: KernelStatus,
    systemInfo: HomeSystemInfo,
    isSimpleMode: Boolean,
    showHomeCardIcons: Boolean,
    layout: HomeLayoutConfig,
) {
    val managersList = systemInfo.managersList

    SegmentedColumn(
        title = appStringResource(R.string.home_status_info),
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp),
    ) {
        item(
            visible = layout.isInfoRowVisible(HomeInfoRowId.SELINUX),
        ) {
            SettingsBaseWidget(
                icon = Icons.TwoTone.Security.takeIf { showHomeCardIcons },
                iconPlaceholder = false,
                title = appStringResource(R.string.home_selinux_status),
                description = systemInfo.selinuxStatus,
            )
        }

        item(
            visible = layout.isInfoRowVisible(HomeInfoRowId.SECCOMP),
        ) {
            val seccompDisplay = when (systemInfo.seccompStatus) {
                -1 -> appStringResource(R.string.seccomp_status_not_supported)
                0 -> appStringResource(R.string.seccomp_status_disabled)
                1 -> appStringResource(R.string.seccomp_status_strict)
                2 -> appStringResource(R.string.seccomp_status_filter)
                else -> appStringResource(R.string.seccomp_status_unknown)
            }

            SettingsBaseWidget(
                icon = Icons.TwoTone.FilterList.takeIf { showHomeCardIcons },
                iconPlaceholder = false,
                title = appStringResource(R.string.home_seccomp_status),
                description = seccompDisplay,
            )
        }

        item(
            visible = !isSimpleMode &&
                managersList != null &&
                layout.isInfoRowVisible(HomeInfoRowId.MANAGERS_LIST),
        ) {
            val signatureMap =
                managersList?.managers.orEmpty().groupBy { it.signatureIndex }
            val managersText = buildString {
                signatureMap.toSortedMap().forEach { (signatureIndex, managers) ->
                    append(managers.joinToString(", ") { "UID: ${it.uid}" })
                    append(" ")
                    append(
                        when (signatureIndex) {
                            0 -> "(${appStringResource(R.string.app_name)})"

                            255 -> "(${appStringResource(R.string.dynamic_managerature)})"

                            else -> if (signatureIndex >= 1) {
                                "(${
                                    appStringResource(
                                        R.string.signature_index,
                                        signatureIndex,
                                    )
                                })"
                            } else {
                                "(${appStringResource(R.string.unknown_signature)})"
                            }
                        },
                    )
                    append(" | ")
                }
            }.trimEnd(' ', '|')

            SettingsBaseWidget(
                icon = Icons.TwoTone.Group.takeIf { showHomeCardIcons },
                iconPlaceholder = false,
                title = appStringResource(R.string.multi_manager_list),
                description = managersText.ifEmpty { appStringResource(R.string.no_active_manager) },
            )
        }

        item(
            visible = !isSimpleMode &&
                systemStatus.isFullFeatured &&
                layout.isInfoRowVisible(HomeInfoRowId.HOOK_TYPE),
        ) {
            SettingsBaseWidget(
                icon = Icons.TwoTone.Tune.takeIf { showHomeCardIcons },
                iconPlaceholder = false,
                title = appStringResource(R.string.home_hook_type),
                description = systemStatus.hookType,
            )
        }

        item(
            visible = !isSimpleMode &&
                systemInfo.zygiskImplement.isNotEmpty() &&
                systemInfo.zygiskImplement != "None" &&
                layout.isInfoRowVisible(HomeInfoRowId.ZYGISK),
        ) {
            SettingsBaseWidget(
                icon = Icons.TwoTone.Extension.takeIf { showHomeCardIcons },
                iconPlaceholder = false,
                title = appStringResource(R.string.home_zygisk_implement),
                description = systemInfo.zygiskImplement,
            )
        }

        item(
            visible = !isSimpleMode &&
                systemInfo.metaModuleImplement.isNotEmpty() &&
                systemInfo.metaModuleImplement != "None" &&
                layout.isInfoRowVisible(HomeInfoRowId.META_MODULE),
        ) {
            SettingsBaseWidget(
                icon = Icons.TwoTone.Extension.takeIf { showHomeCardIcons },
                iconPlaceholder = false,
                title = appStringResource(R.string.home_meta_module_implement),
                description = systemInfo.metaModuleImplement,
            )
        }
    }
}
