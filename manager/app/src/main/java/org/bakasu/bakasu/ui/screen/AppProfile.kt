package org.bakasu.bakasu.ui.screen

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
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
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.AccountCircle
import androidx.compose.material.icons.twotone.Android
import androidx.compose.material.icons.twotone.Edit
import androidx.compose.material.icons.twotone.Security
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import com.itos.coui.button.CouiButtonDefaults
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.theme.CouiTheme
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.bakasu.bakasu.R
import org.bakasu.bakasu.domain.model.AppControlAction
import org.bakasu.bakasu.domain.model.AppProfile
import org.bakasu.bakasu.domain.model.InstalledApp
import org.bakasu.bakasu.domain.model.InstalledAppGroup
import org.bakasu.bakasu.ui.component.PackageIcon
import org.bakasu.bakasu.ui.component.coui.CouiCardFrame
import org.bakasu.bakasu.ui.component.coui.CouiSegmentedColumn
import org.bakasu.bakasu.ui.component.coui.CouiSegmentedListItem
import org.bakasu.bakasu.ui.component.coui.CouiSnackBarHost
import org.bakasu.bakasu.ui.component.coui.ExpressiveScaffold
import org.bakasu.bakasu.ui.component.coui.ManagerActionButton
import org.bakasu.bakasu.ui.component.coui.ManagerLargeTopAppBar
import org.bakasu.bakasu.ui.component.coui.rememberManagerOverscrollEffect
import org.bakasu.bakasu.ui.component.coui.rememberManagerTopBarScrollBehavior
import org.bakasu.bakasu.ui.component.profile.AppProfileConfig
import org.bakasu.bakasu.ui.component.profile.RootProfileConfig
import org.bakasu.bakasu.ui.component.profile.TemplateConfig
import org.bakasu.bakasu.ui.component.settings.AppBackButton
import org.bakasu.bakasu.ui.component.settings.SegmentedColumn
import org.bakasu.bakasu.ui.component.settings.SettingsBaseWidget
import org.bakasu.bakasu.ui.component.settings.SettingsDropdownWidget
import org.bakasu.bakasu.ui.component.settings.SettingsJumpPageWidget
import org.bakasu.bakasu.ui.component.settings.SettingsSwitchWidget
import org.bakasu.bakasu.ui.component.settings.lazySegmentColumn
import org.bakasu.bakasu.ui.navigation.LocalNavigator
import org.bakasu.bakasu.ui.navigation.Route
import org.bakasu.bakasu.ui.theme.CardConfig
import org.bakasu.bakasu.ui.theme.ScreenEdgePadding
import org.bakasu.bakasu.ui.util.ActivityResumeEffect
import org.bakasu.bakasu.ui.util.LocalSnackbarHost
import org.bakasu.bakasu.ui.util.appStringResource
import org.bakasu.bakasu.ui.util.showReplacingSnackbar
import org.bakasu.bakasu.ui.viewmodel.AppProfileUiAction
import org.bakasu.bakasu.ui.viewmodel.AppProfileUiEvent
import org.bakasu.bakasu.ui.viewmodel.AppProfileViewModel
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * @author weishu
 * @date 2023/5/16.
 */

@Composable
fun AppProfileScreen(
    uid: Int,
    packageName: String,
) {
    val navigator = LocalNavigator.current
    val snackBarHost = LocalSnackbarHost.current
    val scrollBehavior = rememberManagerTopBarScrollBehavior()
    val scope = rememberCoroutineScope()
    val viewModel =
        koinViewModel<AppProfileViewModel>(parameters = { parametersOf(uid, packageName) })
    val uiState by viewModel.state.collectAsStateWithLifecycle()
    val appGroup = uiState.appGroup
    val appLabel = appGroup?.mainApp?.label ?: packageName
    val isSpecial = appGroup?.isWebViewZygote == true
    val failToUpdateAppProfile = appStringResource(R.string.failed_to_update_app_profile).format(
        appLabel,
    )
    val failToUpdateSepolicy =
        appStringResource(R.string.failed_to_update_sepolicy).format(appLabel)
    val suNotAllowed = appStringResource(R.string.su_not_allowed).format(appLabel)

    LaunchedEffect(viewModel) {
        viewModel.events.collectLatest { event ->
            when (event) {
                is AppProfileUiEvent.Error -> snackBarHost.showReplacingSnackbar(
                    failToUpdateAppProfile,
                )

                AppProfileUiEvent.SepolicyUpdateFailed ->
                    snackBarHost.showReplacingSnackbar(failToUpdateSepolicy)

                AppProfileUiEvent.Saved -> Unit
            }
        }
    }

    ActivityResumeEffect(packageName, uid) {
        viewModel.dispatch(AppProfileUiAction.Load)
    }

    val profile = uiState.profile
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    if (appGroup == null || profile == null) {
        ExpressiveScaffold(
            topBar = {
                ManagerLargeTopAppBar(
                    title = appStringResource(R.string.profile),
                    navigationIcon = {
                        AppBackButton(onClick = dropUnlessResumed { navigator.pop() })
                    },
                )
            },
            contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                if (uiState.isLoading) {
                    CircularProgressIndicator()
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = packageName,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        ManagerActionButton(
                            onClick = { viewModel.dispatch(AppProfileUiAction.Load) },
                            style = CouiButtonStyle.Primary,
                            colors = CouiButtonDefaults.primaryColors(
                                surface = CouiTheme.colorScheme.controlAccent,
                                content = CouiTheme.colorScheme.onAccent,
                            ),
                        ) {
                            Text(text = appStringResource(R.string.network_retry))
                        }
                    }
                }
            }
        }
        return
    }

    ExpressiveScaffold(
        topBar = {
            ManagerLargeTopAppBar(
                title = {
                    Column {
                        Text(text = appGroup.mainApp.label)
                        Text(
                            text = appGroup.mainApp.displayIdentifier,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    AppBackButton(
                        onClick = dropUnlessResumed { navigator.pop() },
                    )
                },
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = {
            CouiSnackBarHost(
                hostState = snackBarHost,
                modifier = Modifier.padding(bottom = navBarBottom),
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        topBarScrollBehavior = scrollBehavior,
    ) { paddingValues ->
        AppProfileInner(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            topPadding = paddingValues.calculateTopPadding(),
            bottomPadding = paddingValues.calculateBottomPadding() + navBarBottom,
            appGroup = appGroup,
            isSpecial = isSpecial,
            appIcon = {
                PackageIcon(
                    packageName = if (isSpecial) "android" else appGroup.mainApp.packageName,
                    contentDescription = appGroup.mainApp.label,
                    modifier = Modifier
                        .padding(4.dp)
                        .width(48.dp)
                        .height(48.dp),
                )
            },
            profile = profile,
            defaultUmountModules = uiState.defaultUmountModules,
            sepolicyValid = uiState.sepolicyValid,
            onValidateSepolicy = {
                viewModel.dispatch(AppProfileUiAction.ValidateSepolicy(it))
            },
            onViewTemplate = {
                navigator.push(Route.TemplateEditor(it, true))
            },
            onManageTemplate = {
                navigator.push(Route.AppProfileTemplate)
            },
            onProfileChange = {
                scope.launch {
                    if (it.allowSu) {
                        // sync with allowlist.c - forbid_system_uid
                        if (uid < 2000 && uid != 1000) {
                            snackBarHost.showReplacingSnackbar(suNotAllowed)
                            return@launch
                        }
                    }
                    viewModel.dispatch(AppProfileUiAction.Save(it))
                }
            },
            onControlApp = { viewModel.dispatch(AppProfileUiAction.ControlApp(it)) },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AppProfileInner(
    modifier: Modifier = Modifier,
    topPadding: Dp,
    bottomPadding: Dp = 0.dp,
    appGroup: InstalledAppGroup,
    isSpecial: Boolean = false,
    appIcon: @Composable () -> Unit,
    profile: AppProfile,
    defaultUmountModules: Boolean = profile.umountModules,
    sepolicyValid: Boolean = true,
    onValidateSepolicy: (String) -> Unit = {},
    onViewTemplate: (id: String) -> Unit = {},
    onManageTemplate: () -> Unit = {},
    onControlApp: (AppControlAction) -> Unit,
    onProfileChange: (AppProfile) -> Unit,
) {
    val isRootGranted = !isSpecial && profile.allowSu
    val affectedApplicationsTitle = appStringResource(R.string.affected_applications)
    val currentAppIcon by rememberUpdatedState(appIcon)
    val iconContent = remember { movableContentOf { currentAppIcon() } }

    LazyColumn(
        modifier = modifier,
        overscrollEffect = rememberManagerOverscrollEffect(),
    ) {
        item {
            Spacer(modifier = Modifier.height(topPadding))
        }

        item {
            if (isSpecial) {
                SettingsBaseWidget(
                    modifier = Modifier.padding(horizontal = ScreenEdgePadding, vertical = 8.dp),
                    title = appGroup.mainApp.label,
                    description = appGroup.mainApp.displayIdentifier,
                    iconPlaceholder = false,
                    leadingContent = {
                        iconContent()
                    },
                )
            } else {
                SettingsDropdownWidget(
                    modifier = Modifier.padding(horizontal = ScreenEdgePadding, vertical = 8.dp),
                    title = appGroup.mainApp.label,
                    description = appGroup.mainApp.displayIdentifier,
                    iconPlaceholder = false,
                    leadingContent = {
                        iconContent()
                    },
                    choice = -1,
                    data = listOf(
                        appStringResource(R.string.launch_app),
                        appStringResource(R.string.force_stop_app),
                        appStringResource(R.string.restart_app),
                    ),
                ) { choice ->
                    when (choice) {
                        0 -> onControlApp(AppControlAction.LAUNCH)
                        1 -> onControlApp(AppControlAction.FORCE_STOP)
                        2 -> onControlApp(AppControlAction.RESTART)
                        else -> throw IllegalStateException("Illegal choice: $choice")
                    }
                }
            }
        }

        if (!isSpecial) {
            item {
                CouiCardFrame(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ScreenEdgePadding, vertical = 8.dp),
                ) {
                    SettingsSwitchWidget(
                        icon = Icons.TwoTone.Security,
                        title = appStringResource(R.string.superuser),
                        isOnBackground = false,
                        checked = isRootGranted,
                        onCheckedChange = { onProfileChange(profile.copy(allowSu = it)) },
                    )
                }
            }
        }

        item {
            Crossfade(
                targetState = isRootGranted,
                label = "RootAccess",
            ) { current ->
                Column {
                    if (current) {
                        val initialMode = if (profile.rootUseDefault) {
                            Mode.Default
                        } else if (profile.rootTemplate != null) {
                            Mode.Template
                        } else {
                            Mode.Custom
                        }
                        var mode by rememberSaveable {
                            mutableStateOf(initialMode)
                        }

                        CouiCardFrame(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = ScreenEdgePadding)
                                .padding(top = 8.dp),
                        ) {
                            ProfileBox(mode, true) {
                                // template mode shouldn't change profile here!
                                if (it == Mode.Default || it == Mode.Custom) {
                                    onProfileChange(
                                        profile.copy(
                                            rootUseDefault = it == Mode.Default,
                                            rootTemplate = null,
                                        ),
                                    )
                                }
                                mode = it
                            }
                        }

                        AnimatedVisibility(
                            visible = mode != Mode.Default,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically(),
                        ) {
                            Crossfade(
                                targetState = mode,
                                label = "ProfileMode",
                            ) { currentMode ->
                                when (currentMode) {
                                    Mode.Template -> {
                                        SegmentedColumn {
                                            item {
                                                TemplateConfig(
                                                    profile = profile,
                                                    onViewTemplate = onViewTemplate,
                                                    onProfileChange = onProfileChange,
                                                )
                                            }

                                            item {
                                                SettingsJumpPageWidget(
                                                    icon = Icons.TwoTone.Edit,
                                                    title = appStringResource(R.string.manage_app_profile),
                                                    description = appStringResource(R.string.settings_profile_template_summary),
                                                    onClick = {
                                                        onManageTemplate()
                                                    },
                                                )
                                            }
                                        }
                                    }

                                    Mode.Custom -> {
                                        RootProfileConfig(
                                            profile = profile,
                                            sepolicyValid = sepolicyValid,
                                            onValidateSepolicy = onValidateSepolicy,
                                            onProfileChange = onProfileChange,
                                        )
                                    }

                                    else -> {}
                                }
                            }
                        }
                    } else {
                        val mode = if (profile.nonRootUseDefault) Mode.Default else Mode.Custom

                        CouiCardFrame(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = ScreenEdgePadding)
                                .padding(top = 8.dp),
                        ) {
                            ProfileBox(mode, false) {
                                onProfileChange(profile.copy(nonRootUseDefault = (it == Mode.Default)))
                            }
                        }

                        AnimatedVisibility(
                            visible = mode == Mode.Custom,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically(),
                        ) {
                            CouiCardFrame(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = ScreenEdgePadding)
                                    .padding(top = 8.dp),
                            ) {
                                AppProfileConfig(
                                    enabled = mode == Mode.Custom,
                                    profile = profile,
                                    defaultUmountModules = defaultUmountModules,
                                    onProfileChange = onProfileChange,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (appGroup.apps.size > 1) {
            lazySegmentColumn(
                items = appGroup.apps,
                title = affectedApplicationsTitle,
                key = { _, app -> app.packageName },
            ) { _, app ->
                SettingsBaseWidget(
                    title = app.label,
                    description = app.packageName,
                    enabled = false,
                    iconPlaceholder = false,
                    leadingContent = {
                        PackageIcon(
                            packageName = app.packageName,
                            contentDescription = app.label,
                            modifier = Modifier
                                .padding(4.dp)
                                .width(48.dp)
                                .height(48.dp),
                        )
                    },
                ) {}
            }
        }

        item {
            Spacer(
                modifier = Modifier.height(
                    bottomPadding + 6.dp + 48.dp + 6.dp, /* SnackBar height */
                ),
            )
        }
    }
}

private enum class Mode(@param:StringRes private val res: Int) {
    Default(R.string.profile_default),
    Template(R.string.profile_template),
    Custom(R.string.profile_custom),
    ;

    val text: String
        @Composable get() = appStringResource(res)
}

@Composable
private fun ProfileBox(
    mode: Mode,
    hasTemplate: Boolean,
    onModeChange: (Mode) -> Unit,
) {
    Column(modifier = Modifier.padding(bottom = 12.dp)) {
        SettingsBaseWidget(
            icon = Icons.TwoTone.AccountCircle,
            iconColor = MaterialTheme.colorScheme.onSurface,
            title = appStringResource(R.string.profile),
            description = mode.text,
            isOnBackground = false,
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onSurface,
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
            val scheme = CouiTheme.colorScheme
            ProfileModeButton(
                label = appStringResource(R.string.profile_default),
                selected = mode == Mode.Default,
                schemeAccent = scheme.controlAccent,
                schemeOnAccent = scheme.onAccent,
                onClick = { onModeChange(Mode.Default) },
                modifier = Modifier.weight(1f),
            )

            if (hasTemplate) {
                ProfileModeButton(
                    label = appStringResource(R.string.profile_template),
                    selected = mode == Mode.Template,
                    schemeAccent = scheme.controlAccent,
                    schemeOnAccent = scheme.onAccent,
                    onClick = { onModeChange(Mode.Template) },
                    modifier = Modifier.weight(1f),
                )
            }

            ProfileModeButton(
                label = appStringResource(R.string.profile_custom),
                selected = mode == Mode.Custom,
                schemeAccent = scheme.controlAccent,
                schemeOnAccent = scheme.onAccent,
                onClick = { onModeChange(Mode.Custom) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ProfileModeButton(
    label: String,
    selected: Boolean,
    schemeAccent: Color,
    schemeOnAccent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ManagerActionButton(
        onClick = onClick,
        modifier = modifier,
        style = if (selected) CouiButtonStyle.Primary else CouiButtonStyle.Secondary,
        colors = if (selected) {
            CouiButtonDefaults.primaryColors(surface = schemeAccent, content = schemeOnAccent)
        } else {
            CouiButtonDefaults.secondaryColors()
        },
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Preview
@Composable
private fun AppProfilePreview() {
    val cardConfig: CardConfig = koinInject()
    var profile by remember { mutableStateOf(AppProfile("")) }

    Surface(
        color = if (cardConfig.isCustomBackgroundEnabled) Color.Transparent else MaterialTheme.colorScheme.surfaceBright,
    ) {
        AppProfileInner(
            appGroup = InstalledAppGroup(
                uid = 0,
                primaryPackageName = "preview",
                apps = listOf(InstalledApp("preview", "Preview", 0)),
            ),
            appIcon = {
                Icon(
                    imageVector = Icons.TwoTone.Android,
                    contentDescription = null,
                )
            },
            profile = profile,
            topPadding = 0.dp,
            onControlApp = {},
            onProfileChange = {
                profile = it
            },
        )
    }
}
