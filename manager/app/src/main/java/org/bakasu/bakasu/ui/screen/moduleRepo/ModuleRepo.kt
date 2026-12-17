package org.bakasu.bakasu.ui.screen.moduleRepo

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.twotone.Sort
import androidx.compose.material.icons.twotone.Add
import androidx.compose.material.icons.twotone.Check
import androidx.compose.material.icons.twotone.Download
import androidx.compose.material.icons.twotone.PlayArrow
import androidx.compose.material.icons.twotone.Search
import androidx.compose.material.icons.twotone.Settings
import androidx.compose.material.icons.twotone.Star
import androidx.compose.material.icons.twotone.Warning
import androidx.compose.material.icons.twotone.WebAsset
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.button.CouiButtonDefaults
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.dialog.Dialog as CouiDialog
import com.itos.coui.menu.CouiMenuItem
import com.itos.coui.menu.rememberCouiWindowBackdrop
import com.itos.coui.sheet.BottomSheet
import com.itos.coui.text.CouiTextKind
import com.itos.coui.theme.CouiTheme
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import org.bakasu.bakasu.R
import org.bakasu.bakasu.domain.model.CatalogAuthor
import org.bakasu.bakasu.domain.model.CatalogModule
import org.bakasu.bakasu.domain.model.DownloadStatus
import org.bakasu.bakasu.domain.model.ModuleRelease
import org.bakasu.bakasu.domain.model.ModuleReleaseAsset
import org.bakasu.bakasu.domain.model.RepositoryError
import org.bakasu.bakasu.domain.model.RepositorySource
import org.bakasu.bakasu.domain.usecase.ObserveAssetDownloadUseCase
import org.bakasu.bakasu.ui.activity.PermissionRequestInterface
import org.bakasu.bakasu.ui.component.CatalogCard
import org.bakasu.bakasu.ui.component.NetworkRefreshContent
import org.bakasu.bakasu.ui.component.RepositoryEmptyContent
import org.bakasu.bakasu.ui.component.coui.CouiCardFrame
import org.bakasu.bakasu.ui.component.coui.CouiSnackBarHost
import org.bakasu.bakasu.ui.component.coui.ExpressiveScaffold
import org.bakasu.bakasu.ui.component.coui.ManagerActionButton
import org.bakasu.bakasu.ui.component.coui.ManagerEmptyState
import org.bakasu.bakasu.ui.component.coui.ManagerTopBarButton
import org.bakasu.bakasu.ui.component.coui.ManagerTopBarMenu
import org.bakasu.bakasu.ui.component.coui.SearchAppBar
import org.bakasu.bakasu.ui.component.coui.rememberCouiTextStyle
import org.bakasu.bakasu.ui.component.coui.rememberManagerOverscrollEffect
import org.bakasu.bakasu.ui.component.coui.rememberManagerTopBarScrollBehavior
import org.bakasu.bakasu.ui.component.coui.withoutTopPadding
import org.bakasu.bakasu.ui.component.moduleAssetDetails
import org.bakasu.bakasu.ui.component.rememberCustomDialog
import org.bakasu.bakasu.ui.component.rememberRepositoryInstallDialog
import org.bakasu.bakasu.ui.component.repositoryErrorText
import org.bakasu.bakasu.ui.component.settings.AppBackButton
import org.bakasu.bakasu.ui.component.settings.SegmentedColumn
import org.bakasu.bakasu.ui.component.settings.SettingsBaseWidget
import org.bakasu.bakasu.ui.component.settings.SettingsJumpPageWidget
import org.bakasu.bakasu.ui.component.settings.lazySegmentColumn
import org.bakasu.bakasu.ui.navigation.LocalNavigator
import org.bakasu.bakasu.ui.navigation.Navigator
import org.bakasu.bakasu.ui.navigation.Route
import org.bakasu.bakasu.ui.screen.LabelText
import org.bakasu.bakasu.ui.theme.ScreenEdgePadding
import org.bakasu.bakasu.ui.util.LocalPermissionRequestInterface
import org.bakasu.bakasu.ui.util.LocalSnackbarHost
import org.bakasu.bakasu.ui.util.appPluralStringResource
import org.bakasu.bakasu.ui.util.appString
import org.bakasu.bakasu.ui.util.appStringResource
import org.bakasu.bakasu.ui.viewmodel.CatalogContent
import org.bakasu.bakasu.ui.viewmodel.ModuleRepoUiAction
import org.bakasu.bakasu.ui.viewmodel.ModuleRepoUiState
import org.bakasu.bakasu.ui.viewmodel.ModuleRepoViewModel
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * @author AlexLiuDev233
 * @date 2025/12/6
 */

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ModuleRepoScreen(repositoryUrl: String? = null) {
    val navigator = LocalNavigator.current
    val viewModel = koinViewModel<ModuleRepoViewModel>(
        key = repositoryUrl ?: "repository-home",
        parameters = { parametersOf(repositoryUrl) },
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val layoutDirection = LocalLayoutDirection.current
    val snackBarHost = LocalSnackbarHost.current
    val scrollBehavior = rememberManagerTopBarScrollBehavior(sharedSearchSurface = true)
    val moduleListState = key(uiState.repositoryUrl, uiState.sortStargazerCountFirst, uiState.search) {
        rememberLazyListState()
    }
    val searchListState = rememberLazyListState()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var showSortDropdown by remember { mutableStateOf(false) }
    val pullRefreshState = rememberPullToRefreshState()
    val refreshModules = { viewModel.dispatch(ModuleRepoUiAction.Refresh) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val confirmInstall = rememberRepositoryInstallDialog()
    var resolvingModule by remember { mutableStateOf<String?>(null) }
    var assetSelection by remember { mutableStateOf<CatalogModule?>(null) }
    val selectAsset = rememberCustomDialog { dismiss ->
        val module = assetSelection
        if (module != null) {
            val backdrop = rememberCouiWindowBackdrop()
            CouiDialog(
                visible = true,
                onDismissRequest = dismiss,
                title = appStringResource(R.string.repo_select_install_asset),
                confirmAction = CouiDialogAction(
                    text = appStringResource(R.string.cancel),
                    onClick = dismiss,
                ),
                backdrop = backdrop,
                material = if (backdrop != null && CouiDialogDefaults.isMaterialSupported()) {
                    CouiDialogDefaults.material(CouiTheme.isDark)
                } else {
                    null
                },
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .padding(
                            start = CouiDialogDefaults.contentPadding,
                            end = CouiDialogDefaults.contentPadding,
                            top = CouiDialogDefaults.titleBottom,
                            bottom = CouiDialogDefaults.messageBottom,
                        ),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(module.latestAsset?.assets.orEmpty()) { asset ->
                        CouiCardFrame(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                dismiss()
                                confirmInstall(module, asset) { viewModel.resolveAsset(module.catalogId, asset) != null }
                            },
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                            ) {
                                Text(asset.name, style = MaterialTheme.typography.titleSmall)
                                moduleAssetDetails(asset)?.let {
                                    Text(
                                        it,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    val quickInstall: (CatalogModule) -> Unit = { module ->
        if (resolvingModule == null) {
            resolvingModule = module.catalogId
            scope.launch {
                try {
                    val current = viewModel.resolveModuleForInstall(module.catalogId)
                    val assets = current?.latestAsset?.assets.orEmpty()
                    when {
                        current == null -> Toast.makeText(
                            context,
                            context.appString(R.string.repo_detail_error),
                            Toast.LENGTH_LONG,
                        ).show()

                        assets.isEmpty() -> Toast.makeText(
                            context,
                            context.appString(R.string.repo_no_releases),
                            Toast.LENGTH_LONG,
                        ).show()

                        assets.size == 1 -> confirmInstall(current, assets.single()) {
                            viewModel.resolveAsset(current.catalogId, assets.single()) != null
                        }

                        else -> {
                            assetSelection = current
                            selectAsset.show()
                        }
                    }
                } finally {
                    resolvingModule = null
                }
            }
        }
    }

    LaunchedEffect(viewModel, uiState.repositoryUrl) {
        viewModel.refresh(force = false)
    }

    val searchPlaceholder = appStringResource(R.string.search_modules)
    var localSearchText by remember { mutableStateOf(uiState.search) }
    LaunchedEffect(uiState.search) {
        localSearchText = uiState.search
    }

    ExpressiveScaffold(
        topBar = {
            SearchAppBar(
                title = appStringResource(R.string.module_repo),
                searchText = localSearchText,
                onSearchTextChange = { query ->
                    localSearchText = query
                    viewModel.dispatch(ModuleRepoUiAction.Search(query))
                },
                onClearClick = {
                    localSearchText = ""
                    viewModel.dispatch(ModuleRepoUiAction.Search(""))
                },
                searchPlaceholder = searchPlaceholder,
                navigationIcon = {
                    AppBackButton(onClick = { navigator.pop() })
                },
                actions = {
                    ModuleRepositorySelector(
                        sources = uiState.sources,
                        selectedRepository = uiState.repositoryUrl,
                        onSelect = viewModel::selectRepository,
                        onManage = { navigator.push(Route.AddRepository) },
                    )
                    ManagerTopBarMenu(
                        expanded = showSortDropdown,
                        onExpandedChange = { showSortDropdown = it },
                        items = listOf(
                            CouiMenuItem(
                                value = "stars",
                                text = appStringResource(R.string.module_sort_star_first),
                                checked = uiState.sortStargazerCountFirst,
                            ),
                        ),
                        onItemClick = {
                            viewModel.dispatch(ModuleRepoUiAction.SetStarsFirst(!uiState.sortStargazerCountFirst))
                        },
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.TwoTone.Sort,
                            contentDescription = appStringResource(R.string.repo_sort),
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
                isContentScrolled = { moduleListState.canScrollBackward },
                defaultContent = { topPadding, bottomPadding, _ ->
                    LazyColumn(
                        state = searchListState,
                        modifier = Modifier.fillMaxSize(),
                        overscrollEffect = rememberManagerOverscrollEffect(),
                        contentPadding = PaddingValues(top = topPadding, bottom = 16.dp + bottomPadding),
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
                searchContent = { topPadding, bottomPadding, _ ->
                    LazyColumn(
                        state = searchListState,
                        modifier = Modifier.fillMaxSize(),
                        overscrollEffect = rememberManagerOverscrollEffect(),
                        contentPadding = PaddingValues(
                            start = ScreenEdgePadding,
                            top = topPadding,
                            end = ScreenEdgePadding,
                            bottom = 16.dp + bottomPadding,
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (uiState.modules.isEmpty()) {
                            item {
                                ManagerEmptyState(
                                    icon = Icons.TwoTone.Search,
                                    title = uiState.content.resId?.let { appStringResource(it) } ?: searchPlaceholder,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 48.dp),
                                )
                            }
                        } else {
                            items(uiState.modules, key = { it.catalogId }) { module ->
                                OnlineModuleItem(
                                    module = module,
                                    onQuickInstall = { quickInstall(module) },
                                    quickInstallLoading = resolvingModule == module.catalogId,
                                    quickInstallEnabled = resolvingModule == null,
                                    onOpen = {
                                        viewModel.resolveModule(module.catalogId)?.let {
                                            navigator.push(Route.ModuleRepoDetail(it.moduleId, it.repositoryUrl))
                                        }
                                    },
                                )
                            }
                        }
                    }
                },
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        snackbarHost = { CouiSnackBarHost(hostState = snackBarHost) },
        topBarScrollBehavior = scrollBehavior,
    ) { innerPadding ->
        val listTopPadding = innerPadding.calculateTopPadding()
        PullToRefreshBox(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding.withoutTopPadding()),
            state = pullRefreshState,
            isRefreshing = uiState.isPullRefreshing,
            onRefresh = {
                viewModel.dispatch(ModuleRepoUiAction.PullRefresh)
            },
            indicator = {
                PullToRefreshDefaults.LoadingIndicator(
                    state = pullRefreshState,
                    isRefreshing = uiState.isPullRefreshing,
                    modifier = Modifier
                        .padding(top = listTopPadding)
                        .align(Alignment.TopCenter),
                )
            },
        ) {
            when (uiState.content) {
                CatalogContent.MODULES -> LazyColumn(
                    state = moduleListState,
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(scrollBehavior.nestedScrollConnection),
                    overscrollEffect = rememberManagerOverscrollEffect(),
                    contentPadding = PaddingValues(
                        start = innerPadding.calculateStartPadding(layoutDirection) + ScreenEdgePadding,
                        top = listTopPadding,
                        end = innerPadding.calculateEndPadding(layoutDirection) + ScreenEdgePadding,
                        bottom = navBarBottom + 16.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val failures = uiState.sources.filter { it.url == uiState.repositoryUrl }
                        .mapNotNull { uiState.failures[it.url] }.distinct()
                    if (failures.isNotEmpty() && !uiState.isRefreshing) {
                        item {
                            ManagerActionButton(
                                onClick = refreshModules,
                                style = CouiButtonStyle.Secondary,
                                colors = CouiButtonDefaults.secondaryColors(),
                            ) {
                                Text(failures.map { repositoryErrorText(it) }.joinToString("\n"))
                            }
                        }
                    }
                    items(uiState.modules, key = { it.catalogId }) { module ->
                        OnlineModuleItem(
                            module = module,
                            onQuickInstall = { quickInstall(module) },
                            quickInstallLoading = resolvingModule == module.catalogId,
                            quickInstallEnabled = resolvingModule == null,
                            onOpen = {
                                viewModel.resolveModule(module.catalogId)?.let {
                                    navigator.push(Route.ModuleRepoDetail(it.moduleId, it.repositoryUrl))
                                }
                            },
                        )
                    }
                }

                CatalogContent.FAILED -> Box(
                    Modifier
                        .fillMaxSize()
                        .padding(top = listTopPadding, bottom = navBarBottom + 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val failures = uiState.sources.filter { it.url == uiState.repositoryUrl }
                        .mapNotNull { uiState.failures[it.url] }.distinct()
                    if (failures.all { it.reason == RepositoryError.OFFLINE }) {
                        NetworkRefreshContent(offline = true, onRetry = refreshModules, modifier = Modifier.fillMaxSize())
                    } else {
                        CouiCardFrame(
                            modifier = Modifier.padding(horizontal = ScreenEdgePadding),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.TwoTone.Warning,
                                        contentDescription = null,
                                        modifier = Modifier.size(32.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Spacer(Modifier.height(12.dp))

                                Text(
                                    text = appStringResource(R.string.internal_server_error),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.titleMediumEmphasized,
                                )
                                Spacer(modifier = Modifier.height(1.dp))

                                Text(
                                    text = failures.map { repositoryErrorText(it) }.joinToString("\n"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodyMediumEmphasized,
                                )
                                Spacer(modifier = Modifier.height(10.dp))

                                ManagerActionButton(
                                    contentPadding = PaddingValues(horizontal = 50.dp, vertical = 10.dp),
                                    onClick = refreshModules,
                                    style = CouiButtonStyle.Primary,
                                    colors = CouiButtonDefaults.primaryColors(),
                                ) {
                                    Text(text = appStringResource(R.string.network_retry))
                                }
                            }
                        }
                    }
                }

                else -> Box(
                    Modifier
                        .fillMaxSize()
                        .padding(top = listTopPadding, bottom = navBarBottom + 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (uiState.content == CatalogContent.LOADING && !uiState.isPullRefreshing) {
                        NetworkRefreshContent(offline = false, onRetry = refreshModules, modifier = Modifier.fillMaxSize())
                    } else if (uiState.content != CatalogContent.LOADING) {
                        val content = uiState.content
                        val title = requireNotNull(content.resId)
                        RepositoryEmptyContent(
                            title = appStringResource(title),
                            description = "",
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModuleRepositorySelector(
    sources: List<RepositorySource>,
    selectedRepository: String?,
    onSelect: (String) -> Unit,
    onManage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val showSheet = rememberSaveable { mutableStateOf(false) }
    ManagerTopBarButton(onClick = { showSheet.value = true }, modifier = modifier) {
        Icon(Icons.TwoTone.Settings, contentDescription = appStringResource(R.string.repo_manage))
    }
    BottomSheet(
        visible = showSheet,
        onDismissRequest = { showSheet.value = false },
        scrollableContent = false,
        titleContent = {
            Text(
                text = appStringResource(R.string.repo_select_repository),
                style = rememberCouiTextStyle(CouiTextKind.SheetTitle),
            )
        },
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 360.dp)
                .selectableGroup(),
            contentPadding = PaddingValues(vertical = 8.dp),
        ) {
            lazySegmentColumn(items = sources, key = { _, source -> source.url }) { _, source ->
                val selected = source.url == selectedRepository
                val countDescription = source.moduleCount?.let { appPluralStringResource(R.plurals.repo_module_count, it, it) }
                SettingsBaseWidget(
                    modifier = Modifier.semantics {
                        role = Role.RadioButton
                        this.selected = selected
                    },
                    title = source.displayName,
                    description = countDescription ?: source.shortUrl(),
                    selected = selected,
                    iconPlaceholder = false,
                    isOnBackground = false,
                    onClick = {
                        onSelect(source.url)
                        showSheet.value = false
                    },
                    trailingContent = {
                        if (selected) Icon(Icons.TwoTone.Check, contentDescription = null)
                    },
                )
            }
        }
        SegmentedColumn(modifier = Modifier.padding(bottom = 16.dp)) {
            item {
                SettingsJumpPageWidget(
                    icon = Icons.TwoTone.Add,
                    title = appStringResource(R.string.repo_add_repository),
                    description = appStringResource(R.string.repo_manage),
                    renderBackgroundBlur = false,
                    onClick = {
                        showSheet.value = false
                        onManage()
                    },
                )
            }
        }
    }
}

@Composable
fun OnlineModuleItem(
    module: CatalogModule,
    onOpen: () -> Unit,
    onQuickInstall: (() -> Unit)? = null,
    quickInstallLoading: Boolean = false,
    quickInstallEnabled: Boolean = true,
) {
    val metadataColor = MaterialTheme.colorScheme.onSurfaceVariant
    CatalogCard(onClick = onOpen, contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = module.moduleName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                maxLines = 1,
            )
            if (module.stargazerCount > 0) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(
                        imageVector = Icons.TwoTone.Star,
                        contentDescription = appStringResource(R.string.repo_stars),
                        tint = metadataColor,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(module.stargazerCount.toString(), style = MaterialTheme.typography.bodySmall, color = metadataColor)
                }
            }
        }
        Text(
            text = appStringResource(R.string.repo_module_version_value, module.latestRelease, module.latestVersionCode),
            style = MaterialTheme.typography.bodySmall,
        )
        Text(
            text = appStringResource(R.string.repo_module_author_value, module.authors),
            style = MaterialTheme.typography.bodySmall,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = module.summary,
            style = MaterialTheme.typography.bodySmall,
            overflow = TextOverflow.Ellipsis,
            maxLines = 4,
        )
        Spacer(Modifier.height(12.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            LabelText(label = module.moduleId, containerColor = MaterialTheme.colorScheme.primary)
            if (module.metamodule) {
                LabelText(label = appStringResource(R.string.module_meta_label), containerColor = MaterialTheme.colorScheme.tertiary)
            }
            if (module.isScript) {
                LabelText(label = appStringResource(R.string.module_repo_script_badge), containerColor = MaterialTheme.colorScheme.tertiary)
            }
        }
        Spacer(Modifier.height(16.dp))
        HorizontalDivider(thickness = Dp.Hairline)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ManagerActionButton(
                onClick = onOpen,
                modifier = Modifier.defaultMinSize(minWidth = 52.dp, minHeight = 32.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                style = CouiButtonStyle.Secondary,
                colors = CouiButtonDefaults.secondaryColors(),
            ) {
                Icon(Icons.TwoTone.WebAsset, contentDescription = appStringResource(R.string.learn_more), modifier = Modifier.size(20.dp))
            }
            if (onQuickInstall != null && (!module.detailLoaded || module.latestAsset?.assets?.isNotEmpty() == true)) {
                key(module.latestAsset?.assets) {
                    QuickInstallButton(module, quickInstallLoading, quickInstallEnabled, onQuickInstall)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun QuickInstallButton(module: CatalogModule, loading: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val observeDownload = koinInject<ObserveAssetDownloadUseCase>()
    val assets = module.latestAsset?.assets.orEmpty()
    val activeDownload = remember(assets) {
        if (assets.isEmpty()) {
            flowOf(null)
        } else {
            combine(assets.map { observeDownload(it) }) { downloads ->
                downloads.firstOrNull { it?.status == DownloadStatus.PENDING || it?.status == DownloadStatus.DOWNLOADING }
            }
        }
    }
    val download by activeDownload.collectAsStateWithLifecycle(
        initialValue = assets.mapNotNull { observeDownload.current(it) }
            .firstOrNull { it.status == DownloadStatus.PENDING || it.status == DownloadStatus.DOWNLOADING },
    )
    val downloading = download != null
    val progress = (download?.progress ?: 0).coerceIn(0, 100)
    val description = if (downloading) {
        appStringResource(R.string.repo_download_progress, download?.fileName.orEmpty(), progress)
    } else {
        appStringResource(if (module.isScript) R.string.script_run else R.string.repo_install_latest)
    }
    ManagerActionButton(
        onClick = onClick,
        enabled = enabled && !loading && !downloading,
        modifier = Modifier.defaultMinSize(minWidth = 52.dp, minHeight = 32.dp).semantics { contentDescription = description },
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
        style = CouiButtonStyle.Secondary,
        colors = CouiButtonDefaults.secondaryColors(),
    ) {
        when {
            loading -> LoadingIndicator(modifier = Modifier.size(24.dp))
            downloading -> CircularProgressIndicator(progress = { progress / 100f }, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            else -> Icon(if (module.isScript) Icons.TwoTone.PlayArrow else Icons.TwoTone.Download, contentDescription = null, modifier = Modifier.size(24.dp))
        }
    }
}

// 下面全是预览相关了

fun initFakeRepoModuleForPreview(): CatalogModule = CatalogModule(
    moduleId = "id",
    moduleName = "name",
    authors = "author",
    authorList = ArrayList<CatalogAuthor>().apply {
        add(
            CatalogAuthor(
                name = "name",
                link = "link",
            ),
        )
    },
    summary = "I am a test module and i do nothing but show a very long description",
    metamodule = true,
    stargazerCount = 1,
    updatedAt = "updateAt",
    createdAt = "createAt",
    latestRelease = "latestRelease",
    latestReleaseTime = "latestReleaseTime",
    latestVersionCode = 1,
    latestAsset = ModuleRelease(
        name = "name",
        tagName = "tagName",
        publishedAt = "publishedAt",
        assets = ArrayList<ModuleReleaseAsset>().apply {
            add(
                ModuleReleaseAsset(
                    name = "name",
                    downloadUrl = "downloadUrl",
                    size = 0,
                    downloadCount = 0,
                ),
            )
            add(
                ModuleReleaseAsset(
                    name = "name2",
                    downloadUrl = "downloadUrl2",
                    size = 0,
                    downloadCount = 0,
                ),
            )
        },
    ),
    sourceUrl = "Source URL",
    releases = emptyList(),
    repositoryUrl = "https://example.com/",
)

@Preview(locale = "en")
@Composable
private fun OnlineModuleItemPreview() {
    CompositionLocalProvider(
        LocalNavigator provides Navigator(Route.ModuleRepo),
        LocalPermissionRequestInterface provides object : PermissionRequestInterface {
            override fun requestPermission(
                permission: String,
                callback: (Boolean) -> Unit,
                requestDescription: String,
            ) {
            }

            override fun requestPermissions(
                permissions: Array<String>,
                callback: (Map<String, @JvmSuppressWildcards Boolean>) -> Unit,
                requestDescription: Map<String, String>,
            ) {
            }
        },
    ) {
        OnlineModuleItem(
            initFakeRepoModuleForPreview(),
            onOpen = {},
        )
    }
}
