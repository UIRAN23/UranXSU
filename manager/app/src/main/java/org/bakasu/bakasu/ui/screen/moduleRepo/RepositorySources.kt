package org.bakasu.bakasu.ui.screen.moduleRepo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.Add
import androidx.compose.material.icons.twotone.MoreVert
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.button.CouiButtonDefaults
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.dialog.Dialog as CouiDialog
import com.itos.coui.menu.CouiMenuItem
import com.itos.coui.textfield.UnderlinedTextField
import com.itos.coui.theme.CouiTheme
import kotlinx.coroutines.launch
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.bakasu.bakasu.R
import org.bakasu.bakasu.domain.model.RepositoryApiType
import org.bakasu.bakasu.domain.model.RepositorySource
import org.bakasu.bakasu.ui.component.CatalogCard
import org.bakasu.bakasu.ui.component.CatalogCardHeading
import org.bakasu.bakasu.ui.component.ConfirmResult
import org.bakasu.bakasu.ui.component.coui.CouiSnackBarHost
import org.bakasu.bakasu.ui.component.coui.ExpressiveScaffold
import org.bakasu.bakasu.ui.component.coui.ManagerActionButton
import org.bakasu.bakasu.ui.component.coui.ManagerLargeTopAppBar
import org.bakasu.bakasu.ui.component.coui.ManagerTopBarMenu
import org.bakasu.bakasu.ui.component.coui.rememberManagerOverscrollEffect
import org.bakasu.bakasu.ui.component.coui.rememberManagerTopBarScrollBehavior
import org.bakasu.bakasu.ui.component.coui.withoutTopPadding
import org.bakasu.bakasu.ui.component.dialog.rememberCouiWindowBackdrop
import org.bakasu.bakasu.ui.component.rememberConfirmDialog
import org.bakasu.bakasu.ui.component.rememberCustomDialog
import org.bakasu.bakasu.ui.component.repositoryErrorText
import org.bakasu.bakasu.ui.component.settings.AppBackButton
import org.bakasu.bakasu.ui.component.settings.SegmentedColumn
import org.bakasu.bakasu.ui.component.settings.SettingsDropdownWidget
import org.bakasu.bakasu.ui.component.settings.SettingsTextFieldWidget
import org.bakasu.bakasu.ui.navigation.LocalNavigator
import org.bakasu.bakasu.ui.util.LocalBackgroundBlurProvided
import org.bakasu.bakasu.ui.util.LocalSnackbarHost
import org.bakasu.bakasu.ui.util.appPluralStringResource
import org.bakasu.bakasu.ui.util.appStringResource
import org.bakasu.bakasu.ui.viewmodel.RepositorySourcesViewModel
import org.koin.compose.viewmodel.koinViewModel

internal fun RepositorySource.shortUrl() = url.toHttpUrlOrNull()?.let {
    it.host + it.encodedPath.trimEnd('/')
} ?: url

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AddRepositoryScreen() {
    val viewModel = koinViewModel<RepositorySourcesViewModel>(key = "add-repository")
    val state by viewModel.state.collectAsStateWithLifecycle()
    val customScroll = rememberLazyListState()
    val scrollBehavior = rememberManagerTopBarScrollBehavior()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val apiTypes = listOf(RepositoryApiType.KERNEL_SU, RepositoryApiType.MMRL)
    val apiTypeLabels = apiTypes.map { appStringResource(it.resId) }
    val addForm = rememberCustomDialog { dismiss ->
        val urlField = rememberTextFieldState(initialText = state.url)
        LaunchedEffect(urlField) {
            snapshotFlow { urlField.text.toString() }.collect { value ->
                if (value != state.url) viewModel.setUrl(value)
            }
        }
        val dismissAddForm = {
            if (!state.busy) {
                viewModel.clearError()
                dismiss()
            }
        }
        val loading = state.addingUrl == state.url
        val backdrop = rememberCouiWindowBackdrop()
        CouiDialog(
            visible = true,
            onDismissRequest = dismissAddForm,
            title = appStringResource(R.string.repo_add_repository),
            confirmAction = CouiDialogAction(
                text = appStringResource(R.string.add),
                onClick = { viewModel.add() },
                style = CouiButtonStyle.Primary,
                enabled = state.url.isNotBlank() && !state.busy && !loading,
            ),
            dismissAction = CouiDialogAction(
                text = appStringResource(R.string.cancel),
                onClick = dismissAddForm,
                enabled = !state.busy,
            ),
            backdrop = backdrop,
            material = if (backdrop != null && CouiDialogDefaults.isMaterialSupported()) {
                CouiDialogDefaults.material(CouiTheme.isDark)
            } else {
                null
            },
        ) {
            CompositionLocalProvider(LocalBackgroundBlurProvided provides true) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(
                            start = CouiDialogDefaults.contentPadding,
                            end = CouiDialogDefaults.contentPadding,
                            top = CouiDialogDefaults.titleBottom,
                            bottom = CouiDialogDefaults.messageBottom,
                        ),
                ) {
                    SegmentedColumn(contentPadding = PaddingValues(0.dp)) {
                        item {
                            SettingsDropdownWidget(
                                title = appStringResource(R.string.repo_api_type),
                                description = apiTypeLabels[apiTypes.indexOf(state.apiType)],
                                iconPlaceholder = false,
                                enabled = !state.busy,
                                renderBackgroundBlur = false,
                                choice = apiTypes.indexOf(state.apiType),
                                data = apiTypeLabels,
                                onChoiceChange = { viewModel.setApiType(apiTypes[it]) },
                            )
                        }
                        item {
                            SettingsTextFieldWidget(
                                state = urlField,
                                title = appStringResource(R.string.repo_server_url),
                                error = state.error?.let { repositoryErrorText(it) }.orEmpty(),
                                enabled = !state.busy,
                                renderBackgroundBlur = false,
                                lineLimits = TextFieldLineLimits.SingleLine,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                                onKeyboardAction = {
                                    if (urlField.text.isNotBlank() && !state.busy) viewModel.add(url = urlField.text.toString())
                                },
                            )
                        }
                    }
                    if (loading) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            LoadingIndicator(Modifier.size(24.dp))
                        }
                    }
                }
            }
        }
    }
    LaunchedEffect(state.added?.url) {
        if (state.added != null) {
            viewModel.consumeAdded()
            if (addForm.isShown) {
                addForm.hide()
                viewModel.setUrl("")
            }
        }
    }
    val navigator = LocalNavigator.current
    val layoutDirection = LocalLayoutDirection.current
    ExpressiveScaffold(
        topBar = {
            ManagerLargeTopAppBar(
                title = appStringResource(R.string.repo_configure),
                navigationIcon = { AppBackButton(onClick = { navigator.pop() }) },
                scrollBehavior = scrollBehavior,
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        snackbarHost = { CouiSnackBarHost(hostState = LocalSnackbarHost.current) },
        topBarScrollBehavior = scrollBehavior,
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding.withoutTopPadding())
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            state = customScroll,
            overscrollEffect = rememberManagerOverscrollEffect(),
            contentPadding = PaddingValues(
                start = padding.calculateStartPadding(layoutDirection) + 16.dp,
                top = padding.calculateTopPadding(),
                end = padding.calculateEndPadding(layoutDirection) + 16.dp,
                bottom = navBarBottom + 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "add-repository") {
                if (!addForm.isShown) {
                    state.error?.let { error ->
                        Text(
                            repositoryErrorText(error),
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(bottom = 12.dp),
                        )
                    }
                }
                ManagerActionButton(
                    onClick = {
                        viewModel.clearError()
                        addForm.show()
                    },
                    enabled = !state.busy,
                    modifier = Modifier.fillMaxWidth(),
                    style = CouiButtonStyle.Secondary,
                    colors = CouiButtonDefaults.secondaryColors(),
                ) {
                    Icon(Icons.TwoTone.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                    Text(appStringResource(R.string.repo_add_repository), modifier = Modifier.padding(start = 8.dp))
                }
            }
            items(state.sources, key = { it.url }) { source ->
                RepositorySourceItem(
                    source = source,
                    busy = state.busy,
                    failed = state.failures.containsKey(source.url),
                    onRename = { name, onSaved -> viewModel.rename(source, name, onSaved) },
                    onRemove = { viewModel.remove(source) },
                )
            }
        }
    }
}

@Composable
internal fun RepositorySourceItem(
    source: RepositorySource,
    busy: Boolean,
    failed: Boolean,
    onRename: (String, () -> Unit) -> Unit,
    onRemove: () -> Unit,
) {
    CatalogCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) {
                CatalogCardHeading(source.displayName)
                Text(
                    source.shortUrl(),
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!source.isBuiltIn) {
                RepositoryActions(source, busy, onRename, onRemove)
            }
        }
        if (source.description.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                source.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (failed) {
            Spacer(Modifier.height(8.dp))
            Text(appStringResource(R.string.repo_refresh_failed), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
        if (source.moduleCount != null || source.isBuiltIn) {
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(thickness = Dp.Hairline)
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    source.moduleCount?.let { count ->
                        Text(
                            appPluralStringResource(R.plurals.repo_module_count, count, count),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (source.isBuiltIn) {
                    Text(
                        appStringResource(R.string.repo_built_in),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RepositoryActions(
    source: RepositorySource,
    busy: Boolean,
    onRename: (String, () -> Unit) -> Unit,
    onRemove: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val confirm = rememberConfirmDialog()
    val scope = rememberCoroutineScope()
    val removeTitle = appStringResource(R.string.repo_remove)
    val removeMessage = appStringResource(R.string.repo_remove_message, source.displayName) + "\n\n" + source.url
    val removeAction = appStringResource(R.string.repo_remove_action)
    val cancel = appStringResource(R.string.cancel)
    var name by rememberSaveable(source.url) { mutableStateOf(source.displayName) }
    val edit = rememberCustomDialog { dismiss ->
        val backdrop = rememberCouiWindowBackdrop()
        CouiDialog(
            visible = true,
            onDismissRequest = { if (!busy) dismiss() },
            title = appStringResource(R.string.repo_edit_name),
            confirmAction = CouiDialogAction(
                text = appStringResource(R.string.repo_save_name),
                onClick = { onRename(name, dismiss) },
                style = CouiButtonStyle.Primary,
                enabled = !busy,
            ),
            dismissAction = CouiDialogAction(
                text = cancel,
                onClick = dismiss,
                enabled = !busy,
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
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                UnderlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(100) },
                    label = { Text(appStringResource(R.string.repo_display_name)) },
                    singleLine = true,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = appStringResource(R.string.repo_display_name_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    ManagerTopBarMenu(
        expanded = expanded,
        onExpandedChange = { if (!busy) expanded = it },
        items = listOf(
            CouiMenuItem(value = "edit", text = appStringResource(R.string.repo_edit_name)),
            CouiMenuItem(value = "remove", text = removeAction),
        ),
        onItemClick = { action ->
            if (action == "edit") {
                name = source.displayName
                edit.show()
            } else {
                scope.launch {
                    if (confirm.isShown) return@launch
                    val result = confirm.awaitConfirm(removeTitle, removeMessage, confirm = removeAction, dismiss = cancel)
                    if (result == ConfirmResult.Confirmed) onRemove()
                }
            }
        },
    ) {
        Icon(Icons.TwoTone.MoreVert, contentDescription = appStringResource(R.string.repo_actions))
    }
}
