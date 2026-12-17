package org.bakasu.bakasu.ui.screen.susfs.subpages

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.BugReport
import androidx.compose.material.icons.twotone.Code
import androidx.compose.material.icons.twotone.Computer
import androidx.compose.material.icons.twotone.Security
import androidx.compose.material.icons.twotone.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.dialog.Dialog as CouiDialog
import com.itos.coui.radiobutton.RadioButton as CouiRadioButton
import com.itos.coui.theme.CouiTheme
import kotlinx.coroutines.launch
import org.bakasu.bakasu.R
import org.bakasu.bakasu.domain.model.SuSFSSlotInfo
import org.bakasu.bakasu.ui.component.coui.ManagerActionButton
import org.bakasu.bakasu.ui.component.dialog.rememberCouiWindowBackdrop
import org.bakasu.bakasu.ui.component.settings.SegmentedColumn
import org.bakasu.bakasu.ui.component.settings.SettingsBaseWidget
import org.bakasu.bakasu.ui.component.settings.SettingsJumpPageWidget
import org.bakasu.bakasu.ui.component.settings.SettingsSwitchWidget
import org.bakasu.bakasu.ui.component.settings.SettingsTextFieldWidget
import org.bakasu.bakasu.ui.component.settings.lazySegmentColumn
import org.bakasu.bakasu.ui.screen.susfs.RegisterSuSFSRefresh
import org.bakasu.bakasu.ui.screen.susfs.SuSFSRefreshRegistrar
import org.bakasu.bakasu.ui.util.LocalSnackbarHost
import org.bakasu.bakasu.ui.util.appStringResource
import org.bakasu.bakasu.ui.util.showReplacingSnackbar
import org.bakasu.bakasu.ui.viewmodel.SuSFSUiAction
import org.bakasu.bakasu.ui.viewmodel.SuSFSViewModel
import org.bakasu.bakasu.ui.viewmodel.awaitSuSFSBoolean
import org.bakasu.bakasu.ui.viewmodel.awaitSuSFSSlotInfo
import org.koin.compose.viewmodel.koinViewModel

private enum class UnameDialogTab {
    Manual,
    SlotInfo,
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun StandardFeaturesTab(
    nestedScrollConnection: NestedScrollConnection,
    innerPadding: PaddingValues,
    onRegisterRefresh: SuSFSRefreshRegistrar,
) {
    val configHelper = koinViewModel<SuSFSViewModel>()
    val snackbarHost = LocalSnackbarHost.current
    val scope = rememberCoroutineScope()

    var hasLoadedConfig by remember { mutableStateOf(false) }
    var loggingEnabled by remember { mutableStateOf(false) }
    var avcLogSpoofingEnabled by remember { mutableStateOf(false) }
    var hideSusMntsEnabled by remember { mutableStateOf(false) }
    var unameVersion by remember { mutableStateOf("") }
    var unameRelease by remember { mutableStateOf("") }
    var cmdlineOrBootconfig by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }

    var showUnameDialog by remember { mutableStateOf(false) }
    var showCmdlineDialog by remember { mutableStateOf(false) }
    var unameDialogTab by remember { mutableStateOf(UnameDialogTab.Manual) }
    var slotInfos by remember { mutableStateOf<List<SuSFSSlotInfo>?>(null) }
    var selectedSlotName by remember { mutableStateOf<String?>(null) }
    var isSlotInfoLoading by remember { mutableStateOf(false) }
    var slotInfoLoadFailed by remember { mutableStateOf(false) }
    var slotInfoReloadKey by remember { mutableIntStateOf(0) }
    val unameVersionInput = remember { TextFieldState() }
    val unameReleaseInput = remember { TextFieldState() }
    val cmdlineInput = remember { TextFieldState() }

    val operationFailedMsg = appStringResource(R.string.susfs_operation_failed)

    LaunchedEffect(showUnameDialog, unameDialogTab, slotInfoReloadKey) {
        if (!showUnameDialog ||
            unameDialogTab != UnameDialogTab.SlotInfo ||
            slotInfos != null
        ) {
            return@LaunchedEffect
        }

        isSlotInfoLoading = true
        slotInfoLoadFailed = false
        try {
            val loadedSlotInfos = awaitSuSFSSlotInfo(configHelper)
                ?.sortedBy { it.slotName }
            if (loadedSlotInfos == null) {
                slotInfoLoadFailed = true
            } else {
                slotInfos = loadedSlotInfos
                selectedSlotName = loadedSlotInfos.firstOrNull {
                    it.uname == unameRelease && it.buildTime == unameVersion
                }?.slotName
            }
        } finally {
            isSlotInfoLoading = false
        }
    }

    RegisterSuSFSRefresh(onRegisterRefresh) { config, _ ->
        isLoading = true
        try {
            loggingEnabled = config.logging
            avcLogSpoofingEnabled = config.avc_log_spoofing
            hideSusMntsEnabled = config.hide_sus_mnts_for_non_su_procs
            unameVersion = config.uname.version
            unameRelease = config.uname.release
            cmdlineOrBootconfig = config.cmdline_or_bootconfig
            hasLoadedConfig = true
        } finally {
            isLoading = false
        }
    }

    val handleLoggingChange: (Boolean) -> Unit = remember(scope, snackbarHost, operationFailedMsg) {
        { newValue: Boolean ->
            scope.launch {
                val ok = awaitSuSFSBoolean(configHelper) { reply ->
                    SuSFSUiAction.EnableLog(newValue, reply)
                }
                if (ok) {
                    loggingEnabled = newValue
                } else {
                    snackbarHost.showReplacingSnackbar(operationFailedMsg)
                }
            }
        }
    }

    val handleAvcLogSpoofingChange: (Boolean) -> Unit =
        remember(scope, snackbarHost, operationFailedMsg) {
            { newValue: Boolean ->
                scope.launch {
                    val ok = awaitSuSFSBoolean(configHelper) { reply ->
                        SuSFSUiAction.EnableAvcLogSpoofing(newValue, reply)
                    }
                    if (ok) {
                        avcLogSpoofingEnabled = newValue
                    } else {
                        snackbarHost.showReplacingSnackbar(operationFailedMsg)
                    }
                }
            }
        }

    val handleHideSusMntsChange: (Boolean) -> Unit =
        remember(scope, snackbarHost, operationFailedMsg) {
            { newValue: Boolean ->
                scope.launch {
                    val ok = awaitSuSFSBoolean(configHelper) { reply ->
                        SuSFSUiAction.HideSusMnts(newValue, reply)
                    }
                    if (ok) {
                        hideSusMntsEnabled = newValue
                    } else {
                        snackbarHost.showReplacingSnackbar(operationFailedMsg)
                    }
                }
            }
        }

    val handleUnameSave: () -> Unit = remember(scope, snackbarHost, operationFailedMsg) {
        {
            val unameValues = when (unameDialogTab) {
                UnameDialogTab.Manual -> {
                    unameReleaseInput.text.toString().trim() to
                        unameVersionInput.text.toString().trim()
                }

                UnameDialogTab.SlotInfo -> {
                    slotInfos
                        ?.firstOrNull { it.slotName == selectedSlotName }
                        ?.let { it.uname.trim() to it.buildTime.trim() }
                }
            }

            if (unameValues != null) {
                val (r, v) = unameValues
                scope.launch {
                    isLoading = true
                    try {
                        val ok = awaitSuSFSBoolean(configHelper) { reply ->
                            SuSFSUiAction.SetUname(r, v, reply)
                        }
                        if (ok) {
                            unameVersion = v
                            unameRelease = r
                            showUnameDialog = false
                        } else {
                            snackbarHost.showReplacingSnackbar(operationFailedMsg)
                        }
                    } finally {
                        isLoading = false
                    }
                }
            }
        }
    }

    val handleCmdlineSave: () -> Unit = remember(scope, snackbarHost, operationFailedMsg) {
        {
            val p = cmdlineInput.text.toString().trim()
            scope.launch {
                isLoading = true
                val ok = awaitSuSFSBoolean(configHelper) { reply ->
                    SuSFSUiAction.SetCmdlineOrBootconfig(p, reply)
                }
                if (ok) {
                    cmdlineOrBootconfig = p
                    showCmdlineDialog = false
                } else {
                    isLoading = false
                    scope.launch {
                        snackbarHost.showReplacingSnackbar(operationFailedMsg)
                    }
                }
                isLoading = false
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(nestedScrollConnection),
        ) {
            item {
                Spacer(Modifier.height(innerPadding.calculateTopPadding()))
            }

            if (hasLoadedConfig) {
                item {
                    SegmentedColumn {
                        item {
                            SettingsSwitchWidget(
                                icon = Icons.TwoTone.BugReport,
                                title = appStringResource(R.string.susfs_standard_logging),
                                description = appStringResource(R.string.susfs_standard_logging_desc),
                                checked = loggingEnabled,
                                onCheckedChange = handleLoggingChange,
                            )
                        }

                        item {
                            SettingsSwitchWidget(
                                icon = Icons.TwoTone.Security,
                                title = appStringResource(R.string.susfs_standard_avc_log_spoofing),
                                description = appStringResource(R.string.susfs_standard_avc_log_spoofing_desc),
                                checked = avcLogSpoofingEnabled,
                                onCheckedChange = handleAvcLogSpoofingChange,
                            )
                        }

                        item {
                            SettingsSwitchWidget(
                                icon = Icons.TwoTone.VisibilityOff,
                                title = appStringResource(R.string.susfs_standard_hide_sus_mnts),
                                description = appStringResource(R.string.susfs_standard_hide_sus_mnts_desc),
                                checked = hideSusMntsEnabled,
                                onCheckedChange = handleHideSusMntsChange,
                            )
                        }

                        item {
                            SettingsJumpPageWidget(
                                icon = Icons.TwoTone.Computer,
                                title = appStringResource(R.string.susfs_standard_uname),
                                description = appStringResource(
                                    R.string.susfs_standard_current_value,
                                    "$unameRelease / $unameVersion",
                                ),
                                onClick = {
                                    unameReleaseInput.setTextAndPlaceCursorAtEnd(unameRelease)
                                    unameVersionInput.setTextAndPlaceCursorAtEnd(unameVersion)
                                    unameDialogTab = UnameDialogTab.Manual
                                    slotInfos = null
                                    selectedSlotName = null
                                    isSlotInfoLoading = false
                                    slotInfoLoadFailed = false
                                    showUnameDialog = true
                                },
                            )
                        }

                        item {
                            SettingsJumpPageWidget(
                                icon = Icons.TwoTone.Code,
                                title = appStringResource(R.string.susfs_standard_cmdline_or_bootconfig),
                                description = appStringResource(
                                    R.string.susfs_standard_current_value,
                                    cmdlineOrBootconfig.ifBlank { appStringResource(R.string.susfs_standard_not_set) },
                                ),
                                onClick = {
                                    cmdlineInput.setTextAndPlaceCursorAtEnd(cmdlineOrBootconfig)
                                    showCmdlineDialog = true
                                },
                            )
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(innerPadding.calculateBottomPadding()))
            }
        }

        if (isLoading && !hasLoadedConfig) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                LoadingIndicator()
            }
        }

        if (showUnameDialog) {
            val backdrop = rememberCouiWindowBackdrop()
            CouiDialog(
                visible = true,
                onDismissRequest = { showUnameDialog = false },
                title = appStringResource(R.string.susfs_standard_uname),
                confirmAction = CouiDialogAction(
                    text = appStringResource(R.string.susfs_save),
                    onClick = handleUnameSave,
                    style = CouiButtonStyle.Primary,
                ),
                dismissAction = CouiDialogAction(
                    text = appStringResource(R.string.susfs_entry_cancel),
                    onClick = { showUnameDialog = false },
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
                ) {
                    PrimaryTabRow(
                        selectedTabIndex = unameDialogTab.ordinal,
                        containerColor = Color.Transparent,
                        divider = {},
                    ) {
                        Tab(
                            selected = unameDialogTab == UnameDialogTab.Manual,
                            unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = { unameDialogTab = UnameDialogTab.Manual },
                            text = {
                                Text(appStringResource(R.string.susfs_standard_uname_tab_manual))
                            },
                        )
                        Tab(
                            selected = unameDialogTab == UnameDialogTab.SlotInfo,
                            unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = { unameDialogTab = UnameDialogTab.SlotInfo },
                            text = {
                                Text(appStringResource(R.string.susfs_standard_uname_tab_slot_info))
                            },
                        )
                    }

                    AnimatedContent(
                        targetState = unameDialogTab,
                        transitionSpec = {
                            val direction =
                                if (targetState.ordinal > initialState.ordinal) 1 else -1
                            val enter = slideInHorizontally { width ->
                                direction * width / 3
                            } + fadeIn()
                            val exit = slideOutHorizontally { width ->
                                -direction * width / 3
                            } + fadeOut()
                            enter togetherWith exit
                        },
                        label = "UnameDialogTabContent",
                    ) { currentTab ->
                        when (currentTab) {
                            UnameDialogTab.Manual -> {
                                SegmentedColumn(contentPadding = PaddingValues(top = 8.dp)) {
                                    item {
                                        SettingsTextFieldWidget(
                                            state = unameReleaseInput,
                                            title = appStringResource(R.string.susfs_standard_uname_release),
                                            useLabelAsPlaceholder = true,
                                            lineLimits = TextFieldLineLimits.SingleLine,
                                            renderBackgroundBlur = false,
                                        )
                                    }
                                    item {
                                        SettingsTextFieldWidget(
                                            state = unameVersionInput,
                                            title = appStringResource(R.string.susfs_standard_uname_version),
                                            useLabelAsPlaceholder = true,
                                            lineLimits = TextFieldLineLimits.SingleLine,
                                            renderBackgroundBlur = false,
                                        )
                                    }
                                }
                            }

                            UnameDialogTab.SlotInfo -> {
                                when {
                                    isSlotInfoLoading ||
                                        (slotInfos == null && !slotInfoLoadFailed) -> {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 160.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            LoadingIndicator()
                                        }
                                    }

                                    slotInfoLoadFailed || slotInfos.isNullOrEmpty() -> {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 160.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(
                                                12.dp,
                                                Alignment.CenterVertically,
                                            ),
                                        ) {
                                            Text(
                                                text = appStringResource(
                                                    if (slotInfoLoadFailed) {
                                                        R.string.susfs_standard_uname_slot_info_load_failed
                                                    } else {
                                                        R.string.susfs_standard_uname_slot_info_empty
                                                    },
                                                ),
                                            )
                                            ManagerActionButton(
                                                onClick = {
                                                    slotInfos = null
                                                    slotInfoLoadFailed = false
                                                    slotInfoReloadKey++
                                                },
                                                style = CouiButtonStyle.Secondary,
                                            ) {
                                                Text(appStringResource(R.string.network_retry))
                                            }
                                        }
                                    }

                                    else -> {
                                        LazyColumn(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(max = 320.dp),
                                            contentPadding = PaddingValues(vertical = 8.dp),
                                        ) {
                                            lazySegmentColumn(
                                                items = checkNotNull(slotInfos),
                                                noHorizontalPadding = true,
                                                key = { index, slot ->
                                                    "$index:${slot.slotName}"
                                                },
                                            ) { _, slot ->
                                                val selected =
                                                    selectedSlotName == slot.slotName
                                                SettingsBaseWidget(
                                                    iconPlaceholder = false,
                                                    title = slot.slotName,
                                                    description = "${slot.uname}\n${slot.buildTime}",
                                                    selected = selected,
                                                    isOnBackground = false,
                                                    onClick = {
                                                        selectedSlotName = slot.slotName
                                                    },
                                                    leadingContent = {
                                                        CouiRadioButton(
                                                            selected = selected,
                                                            enabled = true,
                                                        )
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showCmdlineDialog) {
            val backdrop = rememberCouiWindowBackdrop()
            CouiDialog(
                visible = true,
                onDismissRequest = { showCmdlineDialog = false },
                title = appStringResource(R.string.susfs_standard_cmdline_or_bootconfig),
                confirmAction = CouiDialogAction(
                    text = appStringResource(R.string.susfs_save),
                    onClick = handleCmdlineSave,
                    style = CouiButtonStyle.Primary,
                ),
                dismissAction = CouiDialogAction(
                    text = appStringResource(R.string.susfs_entry_cancel),
                    onClick = { showCmdlineDialog = false },
                ),
                backdrop = backdrop,
                material = if (backdrop != null && CouiDialogDefaults.isMaterialSupported()) {
                    CouiDialogDefaults.material(CouiTheme.isDark)
                } else {
                    null
                },
            ) {
                SegmentedColumn(
                    contentPadding = PaddingValues(
                        start = CouiDialogDefaults.contentPadding,
                        end = CouiDialogDefaults.contentPadding,
                        top = CouiDialogDefaults.titleBottom,
                        bottom = CouiDialogDefaults.messageBottom,
                    ),
                ) {
                    item {
                        SettingsTextFieldWidget(
                            state = cmdlineInput,
                            title = appStringResource(R.string.susfs_standard_cmdline_path),
                            useLabelAsPlaceholder = true,
                            lineLimits = TextFieldLineLimits.SingleLine,
                            renderBackgroundBlur = false,
                        )
                    }
                }
            }
        }
    }
}
