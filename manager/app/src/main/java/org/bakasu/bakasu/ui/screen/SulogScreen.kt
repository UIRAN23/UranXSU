package org.bakasu.bakasu.ui.screen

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.DeleteSweep
import androidx.compose.material.icons.twotone.FilterList
import androidx.compose.material.icons.twotone.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import com.itos.coui.button.CouiButtonDefaults
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.dialog.Dialog as CouiDialog
import com.itos.coui.menu.CouiMenuItem
import com.itos.coui.menu.rememberCouiWindowBackdrop
import com.itos.coui.theme.CouiTheme
import org.bakasu.bakasu.R
import org.bakasu.bakasu.domain.model.SulogEntry
import org.bakasu.bakasu.domain.model.SulogEventFilter
import org.bakasu.bakasu.domain.model.SulogEventType
import org.bakasu.bakasu.domain.model.SulogFile
import org.bakasu.bakasu.domain.model.toSulogDisplayName
import org.bakasu.bakasu.ui.component.WarningCard
import org.bakasu.bakasu.ui.component.coui.CouiSegmentedColumn
import org.bakasu.bakasu.ui.component.coui.CouiSegmentedDropdownItem
import org.bakasu.bakasu.ui.component.coui.ExpressiveScaffold
import org.bakasu.bakasu.ui.component.coui.ManagerActionButton
import org.bakasu.bakasu.ui.component.coui.ManagerEmptyState
import org.bakasu.bakasu.ui.component.coui.ManagerTopBarButton
import org.bakasu.bakasu.ui.component.coui.ManagerTopBarMenu
import org.bakasu.bakasu.ui.component.coui.SearchAppBar
import org.bakasu.bakasu.ui.component.coui.rememberManagerOverscrollEffect
import org.bakasu.bakasu.ui.component.coui.rememberManagerTopBarScrollBehavior
import org.bakasu.bakasu.ui.component.coui.withoutTopPadding
import org.bakasu.bakasu.ui.component.settings.AppBackButton
import org.bakasu.bakasu.ui.component.settings.SettingsBaseWidget
import org.bakasu.bakasu.ui.component.settings.lazySegmentColumn
import org.bakasu.bakasu.ui.navigation.LocalNavigator
import org.bakasu.bakasu.ui.theme.ScreenEdgePadding
import org.bakasu.bakasu.ui.util.ActivityResumeEffect
import org.bakasu.bakasu.ui.util.LocalBlurState
import org.bakasu.bakasu.ui.util.appStringResource
import org.bakasu.bakasu.ui.viewmodel.SulogActions
import org.bakasu.bakasu.ui.viewmodel.SulogFileSelector
import org.bakasu.bakasu.ui.viewmodel.SulogScreenState
import org.bakasu.bakasu.ui.viewmodel.SulogUiAction
import org.bakasu.bakasu.ui.viewmodel.SulogViewModel
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SulogScreen() {
    val navigator = LocalNavigator.current
    val viewModel = koinViewModel<SulogViewModel>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ActivityResumeEffect {
        viewModel.dispatch(SulogUiAction.RefreshLatest)
    }

    val state = SulogScreenState(
        isLoading = uiState.isLoading,
        isRefreshing = uiState.isRefreshing,
        sulogStatus = uiState.sulogStatus,
        isSulogEnabled = uiState.isSulogEnabled,
        searchText = uiState.searchText,
        selectedFilters = uiState.selectedFilters,
        files = uiState.files,
        selectedFilePath = uiState.selectedFilePath,
        entries = uiState.entries,
        visibleEntries = uiState.visibleEntries,
        errorMessage = uiState.errorMessage,
    )
    val actions = SulogActions(
        onBack = dropUnlessResumed { navigator.pop() },
        onRefresh = { viewModel.dispatch(SulogUiAction.RefreshLatest) },
        onEnableSulog = { viewModel.dispatch(SulogUiAction.Enable) },
        onCleanFile = { viewModel.dispatch(SulogUiAction.CleanFile) },
        onSearchTextChange = { viewModel.dispatch(SulogUiAction.Search(it)) },
        onToggleFilter = { viewModel.dispatch(SulogUiAction.ToggleFilter(it)) },
        onSelectFile = { viewModel.dispatch(SulogUiAction.SelectFile(it)) },
    )

    SulogScreenContent(
        state,
        actions,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SulogScreenContent(
    state: SulogScreenState,
    actions: SulogActions,
) {
    val scrollBehavior = rememberManagerTopBarScrollBehavior(sharedSearchSurface = true)
    val pullToRefreshState = rememberPullToRefreshState()
    val listState = rememberLazyListState()
    val searchListState = rememberLazyListState()
    val haptic = LocalHapticFeedback.current
    val fileSelector = buildSulogFileSelector(state.files, state.selectedFilePath)
    var selectedEntry by remember { mutableStateOf<SulogEntry?>(null) }
    var showFilterMenu by remember { mutableStateOf(false) }
    var localSearchText by remember { mutableStateOf(state.searchText) }
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LaunchedEffect(state.searchText) {
        localSearchText = state.searchText
    }

    if (selectedEntry != null) {
        SulogDetailDialog(
            entry = selectedEntry!!,
            onDismiss = { selectedEntry = null },
        )
    }

    val searchPlaceholder = appStringResource(R.string.sulog_search_placeholder)

    ExpressiveScaffold(
        topBar = {
            SearchAppBar(
                title = appStringResource(R.string.settings_sulog),
                searchText = localSearchText,
                onSearchTextChange = {
                    localSearchText = it
                    actions.onSearchTextChange(it)
                },
                onClearClick = {
                    localSearchText = ""
                    actions.onSearchTextChange("")
                },
                searchPlaceholder = searchPlaceholder,
                navigationIcon = {
                    AppBackButton(onClick = actions.onBack)
                },
                actions = {
                    ManagerTopBarButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                            actions.onCleanFile()
                        },
                    ) {
                        Icon(
                            imageVector = Icons.TwoTone.DeleteSweep,
                            contentDescription = appStringResource(R.string.sulog_clean_title),
                        )
                    }

                    val filterItems = SulogEventFilter.entries.map { filter ->
                        CouiMenuItem(
                            value = filter,
                            text = sulogFilterLabel(filter),
                            checked = filter in state.selectedFilters,
                        )
                    }
                    ManagerTopBarMenu(
                        expanded = showFilterMenu,
                        onExpandedChange = { showFilterMenu = it },
                        items = filterItems,
                        onItemClick = { filter ->
                            haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                            actions.onToggleFilter(filter)
                        },
                    ) {
                        Icon(
                            imageVector = Icons.TwoTone.FilterList,
                            contentDescription = appStringResource(R.string.sulog_filter_title),
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
                isContentScrolled = { listState.canScrollBackward },
                defaultContent = { topPadding, bottomPadding, _ ->
                    LazyColumn(
                        state = searchListState,
                        modifier = Modifier.fillMaxSize(),
                        overscrollEffect = rememberManagerOverscrollEffect(),
                        contentPadding = PaddingValues(
                            top = topPadding,
                            bottom = 16.dp + bottomPadding,
                        ),
                    ) {
                        item {
                            ManagerEmptyState(
                                icon = Icons.TwoTone.Search,
                                title = searchPlaceholder,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 48.dp),
                            )
                        }
                    }
                },
                searchContent = { topPadding, bottomPadding, closeSearch ->
                    LazyColumn(
                        state = searchListState,
                        modifier = Modifier.fillMaxSize(),
                        overscrollEffect = rememberManagerOverscrollEffect(),
                        contentPadding = PaddingValues(
                            top = topPadding,
                            bottom = 16.dp + bottomPadding,
                        ),
                    ) {
                        sulogEntriesSection(
                            entries = state.visibleEntries,
                            errorMessage = state.errorMessage,
                            onEntryClick = {
                                closeSearch()
                                selectedEntry = it
                            },
                        )
                    }
                },
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        topBarScrollBehavior = scrollBehavior,
    ) { innerPadding ->
        val listTopPadding = innerPadding.calculateTopPadding()
        PullToRefreshBox(
            state = pullToRefreshState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding.withoutTopPadding()),
            isRefreshing = state.isRefreshing,
            onRefresh = {
                haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                actions.onRefresh()
            },
            indicator = {
                PullToRefreshDefaults.LoadingIndicator(
                    modifier = Modifier
                        .padding(top = listTopPadding)
                        .align(Alignment.TopCenter),
                    state = pullToRefreshState,
                    isRefreshing = state.isRefreshing,
                )
            },
        ) {
            if (state.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = listTopPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    LoadingIndicator()
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(scrollBehavior.nestedScrollConnection),
                    overscrollEffect = rememberManagerOverscrollEffect(),
                    contentPadding = PaddingValues(
                        top = listTopPadding,
                        bottom = navBarBottom + 16.dp,
                    ),
                ) {
                    item {
                        SulogStatusSection(state, actions)
                    }

                    item {
                        Box(modifier = Modifier.padding(horizontal = ScreenEdgePadding, vertical = 4.dp)) {
                            CouiSegmentedColumn {
                                item {
                                    CouiSegmentedDropdownItem(
                                        title = appStringResource(R.string.sulog_log_files),
                                        items = fileSelector.items,
                                        enabled = fileSelector.items.isNotEmpty(),
                                        selectedIndex = fileSelector.selectedIndex,
                                        onItemSelected = { index ->
                                            state.files.getOrNull(index)?.let { file ->
                                                actions.onSelectFile(file.path)
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }

                    sulogEntriesSection(
                        entries = state.visibleEntries,
                        errorMessage = state.errorMessage,
                        onEntryClick = { selectedEntry = it },
                    )
                }
            }
        }
    }
}

@Preview(locale = "zh-rCN", name = "Sulog zh-rCN translation")
@Composable
private fun SulogScreenTranslationPreview() {
    CompositionLocalProvider(
        LocalBlurState provides null,
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            SulogScreenContent(
                state = SulogScreenState(
                    isLoading = false,
                    files = listOf(
                        SulogFile("test.log", "test.log"),
                        SulogFile("test2.log", "test2.log"),
                        SulogFile("test3.log", "test3.log"),
                    ),
                    isSulogEnabled = false,
                    visibleEntries = listOf(
                        SulogEntry(
                            key = "key",
                            eventType = SulogEventType.RootExecve,
                            rawLine = "test",
                            timestampText = "test",
                            fields = emptyMap(),
                        ),
                        SulogEntry(
                            key = "key",
                            eventType = SulogEventType.RootExecve,
                            rawLine = "test",
                            timestampText = "test",
                            fields = mapOf(
                                "comm" to "comm",
                                "pid" to "pid",
                                "uid" to "uid",
                            ),
                        ),
                        SulogEntry(
                            key = "key",
                            eventType = SulogEventType.DaemonEvent,
                            rawLine = "test",
                            timestampText = "test",
                            fields = emptyMap(),
                        ),
                        SulogEntry(
                            key = "key",
                            eventType = SulogEventType.IoctlGrantRoot,
                            rawLine = "test",
                            timestampText = "test",
                            fields = emptyMap(),
                        ),
                        SulogEntry(
                            key = "key",
                            eventType = SulogEventType.SuCompat,
                            rawLine = "test",
                            timestampText = "test",
                            fields = emptyMap(),
                        ),
                        SulogEntry(
                            key = "key",
                            eventType = SulogEventType.Dropped,
                            rawLine = "test",
                            timestampText = "test",
                            fields = mapOf(
                                "dropped" to "1",
                            ),
                        ),
                        SulogEntry(
                            key = "key",
                            eventType = SulogEventType.Unknown,
                            rawLine = "test",
                            timestampText = "test",
                            fields = emptyMap(),
                        ),
                    ),
                ),
                actions = SulogActions(
                    onBack = {},
                    onRefresh = {},
                    onEnableSulog = {},
                    onCleanFile = {},
                    onSearchTextChange = {},
                    onToggleFilter = {},
                    onSelectFile = {},
                ),
            )
        }
    }
}

@Preview(name = "Sulog Screen")
@Composable
private fun SulogScreenPreview() {
    CompositionLocalProvider(
        LocalBlurState provides null,
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            SulogScreenContent(
                state = SulogScreenState(
                    isLoading = false,
                    files = listOf(
                        SulogFile("test.log", "test.log"),
                        SulogFile("test2.log", "test2.log"),
                        SulogFile("test3.log", "test3.log"),
                    ),
                    isSulogEnabled = false,
                    visibleEntries = listOf(
                        SulogEntry(
                            key = "key",
                            eventType = SulogEventType.RootExecve,
                            rawLine = "test",
                            timestampText = "test",
                            fields = emptyMap(),
                        ),
                        SulogEntry(
                            key = "key",
                            eventType = SulogEventType.RootExecve,
                            rawLine = "test",
                            timestampText = "test",
                            fields = mapOf(
                                "comm" to "comm",
                                "pid" to "pid",
                                "uid" to "uid",
                            ),
                        ),
                        SulogEntry(
                            key = "key",
                            eventType = SulogEventType.DaemonEvent,
                            rawLine = "test",
                            timestampText = "test",
                            fields = emptyMap(),
                        ),
                        SulogEntry(
                            key = "key",
                            eventType = SulogEventType.IoctlGrantRoot,
                            rawLine = "test",
                            timestampText = "test",
                            fields = emptyMap(),
                        ),
                        SulogEntry(
                            key = "key",
                            eventType = SulogEventType.SuCompat,
                            rawLine = "test",
                            timestampText = "test",
                            fields = emptyMap(),
                        ),
                        SulogEntry(
                            key = "key",
                            eventType = SulogEventType.Dropped,
                            rawLine = "test",
                            timestampText = "test",
                            fields = mapOf(
                                "dropped" to "1",
                            ),
                        ),
                        SulogEntry(
                            key = "key",
                            eventType = SulogEventType.Unknown,
                            rawLine = "test",
                            timestampText = "test",
                            fields = emptyMap(),
                        ),
                    ),
                ),
                actions = SulogActions(
                    onBack = {},
                    onRefresh = {},
                    onEnableSulog = {},
                    onCleanFile = {},
                    onSearchTextChange = {},
                    onToggleFilter = {},
                    onSelectFile = {},
                ),
            )
        }
    }
}

@Preview(name = "Sulog Warning Cards")
@Composable
private fun SulogWarningCardPreview() {
    val actions = SulogActions(
        onBack = {},
        onRefresh = {},
        onEnableSulog = {},
        onCleanFile = {},
        onSearchTextChange = {},
        onToggleFilter = {},
        onSelectFile = {},
    )

    Column {
        SulogStatusSection(
            state = SulogScreenState(
                sulogStatus = "unsupported",
            ),
            actions = actions,
        )
        SulogStatusSection(
            state = SulogScreenState(
                sulogStatus = "managed",
            ),
            actions = actions,
        )
        SulogStatusSection(
            state = SulogScreenState(
                sulogStatus = "supported",
                isSulogEnabled = false,
            ),
            actions = actions,
        )
        SulogStatusSection(
            state = SulogScreenState(
                sulogStatus = "forced",
            ),
            actions = actions,
        )
    }
}

@Preview(name = "Sulog Warning Cards with Translations", locale = "zh-rCN")
@Composable
private fun SulogWarningCardTranslationPreview() {
    val actions = SulogActions(
        onBack = {},
        onRefresh = {},
        onEnableSulog = {},
        onCleanFile = {},
        onSearchTextChange = {},
        onToggleFilter = {},
        onSelectFile = {},
    )

    Column {
        SulogStatusSection(
            state = SulogScreenState(
                sulogStatus = "unsupported",
            ),
            actions = actions,
        )
        SulogStatusSection(
            state = SulogScreenState(
                sulogStatus = "managed",
            ),
            actions = actions,
        )
        SulogStatusSection(
            state = SulogScreenState(
                sulogStatus = "supported",
                isSulogEnabled = false,
            ),
            actions = actions,
        )
        SulogStatusSection(
            state = SulogScreenState(
                sulogStatus = "forced",
            ),
            actions = actions,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun LazyListScope.sulogEntriesSection(
    entries: List<SulogEntry>,
    errorMessage: String?,
    onEntryClick: (SulogEntry) -> Unit,
) {
    when {
        errorMessage != null -> item {
            SulogMessageCard(
                modifier = Modifier.fillParentMaxSize(),
                title = appStringResource(R.string.sulog_failed_to_load),
                summary = errorMessage,
            )
        }

        else -> {
            lazySegmentColumn(
                entries,
                key = { index, entry -> "$index-${entry.key}" },
            ) { index, entry ->
                SettingsBaseWidget(
                    onClick = { onEntryClick(entry) },
                    title = sulogEntryTitle(entry),
                    iconPlaceholder = false,
                    descriptionColumnContent = {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            sulogEntryDescription(entry)?.let {
                                Text(
                                    it,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            entry.timestampText?.let {
                                Text(
                                    it,
                                    style = MaterialTheme.typography.labelMediumEmphasized,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                val colors = listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.secondary,
                                    MaterialTheme.colorScheme.tertiary,
                                )
                                sulogEntrySummaryTags(entry).forEachIndexed { index, tag ->
                                    LabelText(
                                        label = tag,
                                        containerColor = colors.getOrElse(index) { colors.last() },
                                    )
                                }
                            }
                        }
                    },
                ) {
                    sulogEntryStatus(entry)?.let { Text(it) }
                }
            }
        }
    }
}

@Composable
private fun SulogStatusSection(
    state: SulogScreenState,
    actions: SulogActions,
) {
    Column(
        modifier = Modifier.padding(horizontal = ScreenEdgePadding),
    ) {
        when (state.sulogStatus) {
            "unsupported" -> {
                WarningCard(message = appStringResource(R.string.sulog_unsupported_title))
                Spacer(modifier = Modifier.height(16.dp))
            }

            "managed" -> {
                WarningCard(message = appStringResource(R.string.feature_status_managed_summary))
                Spacer(modifier = Modifier.height(16.dp))
            }

            "forced" -> {
                WarningCard(message = appStringResource(R.string.feature_status_forced_summary))
                Spacer(modifier = Modifier.height(16.dp))
            }

            "supported" if !state.isSulogEnabled -> {
                WarningCard(
                    message = appStringResource(R.string.sulog_disabled_title),
                    content = {
                        ManagerActionButton(
                            onClick = actions.onEnableSulog,
                            style = CouiButtonStyle.Primary,
                            colors = CouiButtonDefaults.primaryColors().copy(
                                surface = MaterialTheme.colorScheme.error,
                                content = MaterialTheme.colorScheme.onError,
                            ),
                        ) {
                            Text(appStringResource(R.string.sulog_enable_action))
                        }
                    },
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            else -> Unit
        }
    }
}

@Composable
private fun SulogMessageCard(
    modifier: Modifier = Modifier,
    title: String,
    summary: String? = null,
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, color = MaterialTheme.colorScheme.outline)
            if (summary != null) {
                Text(
                    summary,
                    color = MaterialTheme.colorScheme.outline,
                    fontSize = MaterialTheme.typography.bodySmall.fontSize,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SulogDetailDialog(
    entry: SulogEntry,
    onDismiss: () -> Unit,
) {
    val backdrop = rememberCouiWindowBackdrop()
    CouiDialog(
        visible = true,
        onDismissRequest = onDismiss,
        title = sulogEntryTitle(entry),
        confirmAction = CouiDialogAction(
            text = appStringResource(android.R.string.ok),
            onClick = onDismiss,
            style = CouiButtonStyle.Primary,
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
                .heightIn(max = 380.dp)
                .verticalScroll(rememberScrollState())
                .padding(
                    start = CouiDialogDefaults.contentPadding,
                    end = CouiDialogDefaults.contentPadding,
                    top = CouiDialogDefaults.titleBottom,
                    bottom = CouiDialogDefaults.messageBottom,
                ),
        ) {
            SelectionContainer {
                Text(
                    text = sulogEntryDetailText(entry),
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
fun sulogFilterLabel(filter: SulogEventFilter): String = appStringResource(filter.resId)

@Composable
fun sulogEntryTitle(entry: SulogEntry): String {
    val title = when (entry.eventType) {
        SulogEventType.RootExecve -> entry.fields["comm"]
        SulogEventType.Unknown -> entry.fields["type"]?.replace('_', ' ')?.replaceFirstChar(Char::uppercase)
        else -> null
    }
    return title ?: appStringResource(entry.eventType.resId)
}

@Composable
fun sulogEntryDescription(entry: SulogEntry): String? = when (entry.eventType) {
    SulogEventType.DaemonEvent -> entry.fields["boot_id"]?.let { "Boot ID: $it" }
    SulogEventType.Dropped -> entry.fields["ts_ns"]?.let { "Timestamp: $it" }
    else -> entry.fields["argv"] ?: entry.fields["file"]
}

@Composable
fun sulogEntrySummaryTags(entry: SulogEntry): List<String> {
    val comm = entry.fields["comm"]
    val pid = entry.fields["pid"]
    val uid = entry.fields["uid"]
    return when (entry.eventType) {
        SulogEventType.DaemonEvent -> listOfNotNull(
            entry.fields["restart"]?.let {
                appStringResource(
                    R.string.sulog_daemon_restart_count,
                    it,
                )
            } ?: appStringResource(R.string.sulog_filter_daemon_restart),
        )

        SulogEventType.Dropped -> listOfNotNull(
            entry.fields["dropped"]?.let {
                appStringResource(
                    R.string.sulog_drop_count,
                    it,
                )
            },
        )

        else -> listOfNotNull(
            comm?.takeIf { it.isNotBlank() },
            uid?.let { "UID $it" },
            pid?.let { "PID $it" },
        )
    }
}

fun sulogEntryDetailText(entry: SulogEntry) = buildAnnotatedString {
    entry.fields.entries.forEachIndexed { index, (key, value) ->
        if (index > 0) append('\n')
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
            append("$key: ")
        }
        append(value)
    }
}

fun sulogEntryStatus(entry: SulogEntry): String? = entry.fields["retval"]?.toIntOrNull()?.let(::formatSulogStatus)

private fun formatSulogStatus(retval: Int): String = if (retval == 0) "Success" else "Exit $retval"

fun buildSulogFileSelector(
    files: List<SulogFile>,
    selectedFilePath: String?,
): SulogFileSelector {
    if (files.isEmpty()) {
        return SulogFileSelector(
            items = emptyList(),
            selectedIndex = -1,
        )
    }

    val selectedIndex = files.indexOfFirst { it.path == selectedFilePath }
        .takeIf { it >= 0 }
        ?: 0

    return SulogFileSelector(
        items = files.map { it.name.toSulogDisplayName() },
        selectedIndex = selectedIndex,
    )
}
