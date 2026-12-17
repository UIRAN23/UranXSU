package org.bakasu.bakasu.ui.screen.themeSettings.strings

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.Check
import androidx.compose.material.icons.twotone.Restore
import androidx.compose.material.icons.twotone.TextFields
import androidx.compose.material.icons.twotone.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.dialog.Dialog as CouiDialog
import com.itos.coui.menu.CouiMenuItem
import com.itos.coui.menu.rememberCouiWindowBackdrop
import com.itos.coui.radiobutton.RadioButton as CouiRadioButton
import com.itos.coui.text.CouiTextKind
import com.itos.coui.theme.CouiTheme
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.bakasu.bakasu.R
import org.bakasu.bakasu.data.strings.CustomStringPresets
import org.bakasu.bakasu.data.strings.SafeStringFormatter
import org.bakasu.bakasu.domain.model.CustomStringPresetId
import org.bakasu.bakasu.domain.model.CustomStringsState
import org.bakasu.bakasu.domain.model.FormatCompatibilityReport
import org.bakasu.bakasu.domain.model.StringCatalogEntry
import org.bakasu.bakasu.domain.model.StringCategory
import org.bakasu.bakasu.domain.model.StringImportMode
import org.bakasu.bakasu.ui.component.ConfirmResult
import org.bakasu.bakasu.ui.component.SearchAppBar
import org.bakasu.bakasu.ui.component.SearchBar
import org.bakasu.bakasu.ui.component.SwipeableSnackbarHost
import org.bakasu.bakasu.ui.component.coui.ManagerActionButton
import org.bakasu.bakasu.ui.component.coui.ManagerEmptyState
import org.bakasu.bakasu.ui.component.coui.ManagerMoreIcon
import org.bakasu.bakasu.ui.component.coui.ManagerNextIcon
import org.bakasu.bakasu.ui.component.coui.ManagerTopBarMenu
import org.bakasu.bakasu.ui.component.coui.StatusTagCoui
import org.bakasu.bakasu.ui.component.coui.rememberCouiTextStyle
import org.bakasu.bakasu.ui.component.rememberCollapsedTopAppBarState
import org.bakasu.bakasu.ui.component.rememberConfirmDialog
import org.bakasu.bakasu.ui.component.rememberSearchAppBarScrollBehavior
import org.bakasu.bakasu.ui.component.rememberSearchBarState
import org.bakasu.bakasu.ui.component.settings.SettingsBaseWidget
import org.bakasu.bakasu.ui.component.settings.lazySegmentColumn
import org.bakasu.bakasu.ui.navigation.LocalNavigator
import org.bakasu.bakasu.ui.strings.AppStringsBridge
import org.bakasu.bakasu.ui.strings.appString
import org.bakasu.bakasu.ui.strings.appStringResource
import org.bakasu.bakasu.ui.theme.ScreenEdgePadding
import org.bakasu.bakasu.ui.theme.blurSource
import org.bakasu.bakasu.ui.theme.monospaceFontFamily
import org.bakasu.bakasu.ui.util.LocalBackgroundBlurProvided
import org.bakasu.bakasu.ui.util.LocalSnackbarHost
import org.bakasu.bakasu.ui.util.adaptiveScaffoldWindowInsets
import org.bakasu.bakasu.ui.util.showReplacingSnackbar
import org.bakasu.bakasu.ui.viewmodel.CustomStringsUiAction
import org.bakasu.bakasu.ui.viewmodel.CustomStringsUiEvent
import org.bakasu.bakasu.ui.viewmodel.CustomStringsViewModel
import org.koin.compose.viewmodel.koinViewModel

private const val MAX_IMPORT_READ_BYTES = 512 * 1024

private enum class CustomStringsMenuAction {
    PRESETS,
    EXPORT_JSON,
    IMPORT_JSON,
    RESET_CATEGORY,
    RESET_ALL,
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CustomStringsScreen(
    viewModel: CustomStringsViewModel = koinViewModel(),
) {
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val resources = LocalResources.current
    val configuration = LocalConfiguration.current
    val snackbarHost = LocalSnackbarHost.current
    val scope = rememberCoroutineScope()
    val confirmDialog = rememberConfirmDialog()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val localeTag = configuration.locales[0]?.toLanguageTag().orEmpty()
    LaunchedEffect(localeTag) {
        viewModel.dispatch(CustomStringsUiAction.LoadCatalog(resources))
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collectLatest { event ->
            when (event) {
                is CustomStringsUiEvent.PresetApplied -> {
                    val message = if (event.presetId == CustomStringPresetId.RESET_DEFAULT) {
                        context.appString(R.string.custom_strings_reset_done)
                    } else {
                        context.appString(R.string.custom_strings_preset_applied)
                    }
                    snackbarHost.showReplacingSnackbar(message)
                }

                is CustomStringsUiEvent.ImportCompleted -> {
                    val message = if (event.success) {
                        context.appString(R.string.custom_strings_import_success, event.importedCount)
                    } else {
                        context.appString(R.string.custom_strings_import_failed)
                    }
                    snackbarHost.showReplacingSnackbar(message)
                }

                is CustomStringsUiEvent.ResetCompleted -> {
                    snackbarHost.showReplacingSnackbar(
                        context.appString(R.string.custom_strings_reset_done),
                    )
                }
            }
        }
    }

    var menuExpanded by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<StringCatalogEntry?>(null) }
    var showPresetsDialog by remember { mutableStateOf(false) }
    var pendingImportJson by remember { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val payload = viewModel.exportJson()
            val saved = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(payload.toByteArray(Charsets.UTF_8))
                        stream.flush()
                    } ?: error("Unable to open output stream")
                }.isSuccess
            }
            val msg = context.appString(
                if (saved) R.string.custom_strings_export_success else R.string.custom_strings_export_failed,
            )
            snackbarHost.showReplacingSnackbar(msg)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val content = withContext(Dispatchers.IO) {
                readBoundedUtf8Text(context, uri, MAX_IMPORT_READ_BYTES)
            }
            if (content == null) {
                snackbarHost.showReplacingSnackbar(
                    context.appString(R.string.custom_strings_import_failed),
                )
            } else {
                pendingImportJson = content
            }
        }
    }

    val listState = rememberLazyListState()
    val scrollBehavior = rememberSearchAppBarScrollBehavior(
        TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberCollapsedTopAppBarState()),
    )
    val searchPlaceholder = appStringResource(R.string.custom_strings_search_placeholder)
    val searchBarState = rememberSearchBarState(
        searchText = uiState.searchQuery,
        onSearchTextChange = { query ->
            viewModel.dispatch(CustomStringsUiAction.Search(query))
        },
        scrollBehavior = scrollBehavior,
        contentScrolled = {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0
        },
    )

    val primaryMenuItems = listOf(
        CouiMenuItem(
            value = CustomStringsMenuAction.PRESETS,
            text = appStringResource(R.string.custom_strings_menu_presets),
        ),
        CouiMenuItem(
            value = CustomStringsMenuAction.EXPORT_JSON,
            text = appStringResource(R.string.custom_strings_menu_export),
        ),
        CouiMenuItem(
            value = CustomStringsMenuAction.IMPORT_JSON,
            text = appStringResource(R.string.custom_strings_menu_import),
        ),
    )

    val selectedCategory = uiState.selectedCategory
    val trailingMenuItems = buildList {
        if (selectedCategory != null) {
            add(
                CouiMenuItem(
                    value = CustomStringsMenuAction.RESET_CATEGORY,
                    text = appStringResource(R.string.custom_strings_menu_reset_category),
                ),
            )
        }
        add(
            CouiMenuItem(
                value = CustomStringsMenuAction.RESET_ALL,
                text = appStringResource(R.string.custom_strings_menu_reset_all),
            ),
        )
    }

    val activeCategoryLabel = if (selectedCategory == null) {
        appStringResource(R.string.custom_strings_filter_all)
    } else {
        categoryLabel(selectedCategory)
    }
    val listSectionTitle = appStringResource(
        R.string.custom_strings_section_count,
        activeCategoryLabel,
        uiState.filteredEntries.size,
    )
    val modifiedBadgeLabel = appStringResource(R.string.custom_strings_badge_modified)
    val pluralBadgeLabel = appStringResource(R.string.custom_strings_badge_plural)

    Scaffold(
        contentWindowInsets = adaptiveScaffoldWindowInsets(),
        topBar = {
            Column {
                SearchAppBar(
                    title = appStringResource(R.string.custom_strings_title),
                    onBackClick = { navigator.pop() },
                    state = searchBarState,
                    searchBarPlaceholder = searchPlaceholder,
                    dropdownContent = {
                        ManagerTopBarMenu(
                            expanded = menuExpanded,
                            onExpandedChange = { menuExpanded = it },
                            items = primaryMenuItems,
                            trailingGroup = trailingMenuItems,
                            showSelectionCheckmark = false,
                            onItemClick = { action ->
                                menuExpanded = false
                                when (action) {
                                    CustomStringsMenuAction.PRESETS -> {
                                        showPresetsDialog = true
                                    }

                                    CustomStringsMenuAction.EXPORT_JSON -> {
                                        val stamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                                        exportLauncher.launch("UranXSU_strings_$stamp.json")
                                    }

                                    CustomStringsMenuAction.IMPORT_JSON -> {
                                        importLauncher.launch(
                                            arrayOf("application/json", "text/plain", "*/*"),
                                        )
                                    }

                                    CustomStringsMenuAction.RESET_CATEGORY -> {
                                        val categoryToReset = uiState.selectedCategory ?: return@ManagerTopBarMenu
                                        scope.launch {
                                            val result = confirmDialog.awaitConfirm(
                                                title = context.appString(R.string.custom_strings_reset_category_confirm_title),
                                                content = context.appString(
                                                    R.string.custom_strings_reset_category_confirm_message,
                                                    context.appString(categoryLabelRes(categoryToReset)),
                                                ),
                                                confirm = context.appString(R.string.confirm),
                                                dismiss = context.appString(R.string.cancel),
                                            )
                                            if (result == ConfirmResult.Confirmed) {
                                                viewModel.dispatch(CustomStringsUiAction.ResetCategory(categoryToReset))
                                            }
                                        }
                                    }

                                    CustomStringsMenuAction.RESET_ALL -> {
                                        scope.launch {
                                            val result = confirmDialog.awaitConfirm(
                                                title = context.appString(R.string.custom_strings_reset_all_confirm_title),
                                                content = context.appString(
                                                    R.string.custom_strings_reset_all_confirm_message,
                                                    uiState.totalModifiedCount,
                                                ),
                                                confirm = context.appString(R.string.confirm),
                                                dismiss = context.appString(R.string.cancel),
                                            )
                                            if (result == ConfirmResult.Confirmed) {
                                                viewModel.dispatch(CustomStringsUiAction.ResetAll)
                                            }
                                        }
                                    }
                                }
                            },
                        ) {
                            ManagerMoreIcon()
                        }
                    },
                )
                SearchBar(state = searchBarState, placeholder = searchPlaceholder)
            }
        },
        snackbarHost = { SwipeableSnackbarHost(hostState = snackbarHost) },
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .blurSource(),
        ) {
            if (uiState.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(scrollBehavior.nestedScrollConnection),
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
                    contentPadding = PaddingValues(
                        top = paddingValues.calculateTopPadding() + 4.dp,
                        bottom = paddingValues.calculateBottomPadding() + 20.dp,
                    ),
                ) {
                    item(key = "filter_chips", contentType = "filter_chips") {
                        CategoryFilterChipsRow(
                            selectedCategory = uiState.selectedCategory,
                            modifiedOnly = uiState.modifiedOnly,
                            totalModifiedCount = uiState.totalModifiedCount,
                            categoryModifiedCounts = uiState.categoryModifiedCounts,
                            onToggleModifiedOnly = {
                                viewModel.dispatch(CustomStringsUiAction.SetModifiedOnly(!uiState.modifiedOnly))
                            },
                            onSelectCategory = { cat ->
                                viewModel.dispatch(CustomStringsUiAction.SelectCategory(cat))
                            },
                        )
                    }

                    if (uiState.filteredEntries.isEmpty()) {
                        item(key = "empty_state", contentType = "empty_state") {
                            ManagerEmptyState(
                                icon = Icons.TwoTone.TextFields,
                                title = appStringResource(R.string.custom_strings_empty_title),
                                subtitle = appStringResource(R.string.custom_strings_empty_subtitle),
                            )
                        }
                    } else {
                        lazySegmentColumn(
                            items = uiState.filteredEntries,
                            title = listSectionTitle,
                            key = { _, entry -> "${if (entry.isPlural) "p" else "s"}:${entry.key}" },
                            contentType = { _, entry -> if (entry.isPlural) "plural_row" else "string_row" },
                        ) { _, entry ->
                            StringCatalogEntryRow(
                                entry = entry,
                                overrides = uiState.overrides,
                                modifiedBadge = modifiedBadgeLabel,
                                pluralBadge = pluralBadgeLabel,
                                onClick = { editingEntry = entry },
                            )
                        }
                    }
                }
            }
        }
    }

    editingEntry?.let { entry ->
        EditStringCouiDialog(
            entry = entry,
            overrides = uiState.overrides,
            onDismiss = { editingEntry = null },
            onSaveString = { value ->
                viewModel.dispatch(CustomStringsUiAction.SaveString(entry.key, value))
                editingEntry = null
            },
            onSavePlural = { forms ->
                viewModel.dispatch(CustomStringsUiAction.SavePlural(entry.key, forms))
                editingEntry = null
            },
        )
    }

    if (showPresetsDialog) {
        PresetsCouiDialog(
            onDismiss = { showPresetsDialog = false },
            onApplyPreset = { presetId ->
                showPresetsDialog = false
                viewModel.dispatch(CustomStringsUiAction.ApplyPreset(presetId))
            },
        )
    }

    pendingImportJson?.let { rawJson ->
        ImportModeCouiDialog(
            onDismiss = { pendingImportJson = null },
            onConfirmMode = { mode ->
                pendingImportJson = null
                viewModel.dispatch(CustomStringsUiAction.ImportJson(rawJson, mode))
            },
        )
    }
}

@Composable
private fun CategoryFilterChipsRow(
    selectedCategory: StringCategory?,
    modifiedOnly: Boolean,
    totalModifiedCount: Int,
    categoryModifiedCounts: Map<StringCategory, Int>,
    onToggleModifiedOnly: () -> Unit,
    onSelectCategory: (StringCategory?) -> Unit,
) {
    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = CouiTheme.colorScheme.accent.copy(alpha = 0.18f),
        selectedLabelColor = CouiTheme.colorScheme.accentOnSurface,
        selectedLeadingIconColor = CouiTheme.colorScheme.accentOnSurface,
    )

    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        contentPadding = PaddingValues(horizontal = ScreenEdgePadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "modified_only") {
            val label = if (totalModifiedCount > 0) {
                appStringResource(R.string.custom_strings_filter_modified_count, totalModifiedCount)
            } else {
                appStringResource(R.string.custom_strings_filter_modified)
            }
            FilterChip(
                selected = modifiedOnly,
                onClick = onToggleModifiedOnly,
                colors = chipColors,
                leadingIcon = if (modifiedOnly) {
                    {
                        Icon(
                            imageVector = Icons.TwoTone.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                } else {
                    null
                },
                label = { Text(text = label, maxLines = 1) },
            )
        }

        item(key = "all_categories") {
            FilterChip(
                selected = selectedCategory == null,
                onClick = { onSelectCategory(null) },
                colors = chipColors,
                label = {
                    Text(
                        text = appStringResource(R.string.custom_strings_filter_all),
                        maxLines = 1,
                    )
                },
            )
        }

        items(
            items = StringCategory.entries,
            key = { it.name },
        ) { category ->
            val baseLabel = categoryLabel(category)
            val modCount = categoryModifiedCounts[category] ?: 0
            val label = if (modCount > 0) "$baseLabel ($modCount)" else baseLabel
            FilterChip(
                selected = selectedCategory == category,
                onClick = { onSelectCategory(category) },
                colors = chipColors,
                label = { Text(text = label, maxLines = 1) },
            )
        }
    }
}

@Composable
private fun StringCatalogEntryRow(
    entry: StringCatalogEntry,
    overrides: CustomStringsState,
    modifiedBadge: String,
    pluralBadge: String,
    onClick: () -> Unit,
) {
    val isModified = overrides.hasOverride(entry.key, entry.isPlural)
    val effectiveValue = if (entry.isPlural) {
        val pluralOverrides = overrides.plurals[entry.key]
        if (!pluralOverrides.isNullOrEmpty()) {
            pluralOverrides.entries.joinToString(" · ") { (k, v) -> "$k: $v" }
        } else {
            entry.defaultPreview
        }
    } else {
        overrides.strings[entry.key] ?: entry.defaultPreview
    }

    SettingsBaseWidget(
        title = null,
        iconPlaceholder = false,
        onClick = { onClick() },
        foreContent = {
            Text(
                text = effectiveValue.ifBlank { entry.key },
                style = rememberCouiTextStyle(CouiTextKind.ItemTitle),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (isModified) {
                Spacer(modifier = Modifier.width(6.dp))
                StatusTagCoui(
                    label = modifiedBadge,
                    backgroundColor = CouiTheme.colorScheme.accent.copy(alpha = 0.16f),
                    contentColor = CouiTheme.colorScheme.accentOnSurface,
                )
            }
            if (entry.isPlural) {
                Spacer(modifier = Modifier.width(4.dp))
                StatusTagCoui(
                    label = pluralBadge,
                    backgroundColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        },
        descriptionColumnContent = {
            Text(
                text = entry.key,
                style = rememberCouiTextStyle(CouiTextKind.ItemSummary).copy(
                    fontFamily = monospaceFontFamily(),
                ),
                color = CouiTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (isModified && entry.defaultPreview.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = appStringResource(R.string.custom_strings_default_prefix, entry.defaultPreview),
                    style = rememberCouiTextStyle(CouiTextKind.ItemSummary),
                    color = CouiTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        trailingContent = {
            ManagerNextIcon()
        },
    )
}

@SuppressLint("ResourceType")
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditStringCouiDialog(
    entry: StringCatalogEntry,
    overrides: CustomStringsState,
    onDismiss: () -> Unit,
    onSaveString: (String?) -> Unit,
    onSavePlural: (Map<String, String>) -> Unit,
) {
    val configuration = LocalConfiguration.current
    val resources = LocalResources.current
    val locale = configuration.locales[0] ?: Locale.getDefault()
    val monoFont = monospaceFontFamily()

    // Raw original default string via androidx.compose.ui.res.stringResource (never overridden!)
    val rawDefaultString = if (!entry.isPlural) {
        stringResource(entry.resId)
    } else {
        entry.defaultPreview
    }

    val pluralKeywords = remember(entry.key, entry.isPlural, locale) {
        if (entry.isPlural) AppStringsBridge.pluralKeywordsForLocale(locale) else emptyList()
    }

    val defaultPluralTemplates = remember(entry.key, entry.isPlural, pluralKeywords, resources) {
        if (!entry.isPlural) {
            emptyMap()
        } else {
            pluralKeywords.associateWith { keyword ->
                val sampleCount = AppStringsBridge.sampleCountForPluralKeyword(locale, keyword)
                runCatching { resources.getQuantityText(entry.resId, sampleCount).toString() }
                    .getOrDefault(entry.defaultPreview)
            }
        }
    }

    var singleField by remember(entry.key, overrides.strings[entry.key]) {
        val initial = overrides.strings[entry.key].orEmpty()
        mutableStateOf(TextFieldValue(text = initial, selection = TextRange(initial.length)))
    }

    val pluralFields = remember(entry.key, pluralKeywords, overrides.plurals[entry.key]) {
        val existing = overrides.plurals[entry.key].orEmpty()
        mutableStateMapOf<String, TextFieldValue>().apply {
            for (keyword in pluralKeywords) {
                val initial = existing[keyword].orEmpty()
                put(keyword, TextFieldValue(text = initial, selection = TextRange(initial.length)))
            }
        }
    }

    var activePluralKeyword by remember(entry.key, pluralKeywords) {
        mutableStateOf(pluralKeywords.firstOrNull() ?: "other")
    }

    val hasAnyOverride = overrides.hasOverride(entry.key, entry.isPlural)
    val hasDraftContent = if (entry.isPlural) {
        pluralFields.values.any { it.text.isNotEmpty() }
    } else {
        singleField.text.isNotEmpty()
    }

    val compatibilityReport: FormatCompatibilityReport? = if (!entry.isPlural) {
        val draft = singleField.text
        if (draft.isNotEmpty()) {
            SafeStringFormatter.inspectFormatCompatibility(
                defaultTemplate = rawDefaultString,
                customTemplate = draft,
                locale = locale,
            )
        } else {
            null
        }
    } else {
        val activeDraft = pluralFields[activePluralKeyword]?.text.orEmpty()
        val activeDefault = defaultPluralTemplates[activePluralKeyword].orEmpty()
        if (activeDraft.isNotEmpty()) {
            SafeStringFormatter.inspectFormatCompatibility(
                defaultTemplate = activeDefault,
                customTemplate = activeDraft,
                locale = locale,
            )
        } else {
            null
        }
    }

    val dialogTitle = appStringResource(
        if (entry.isPlural) R.string.custom_strings_edit_plural_title else R.string.custom_strings_edit_title,
    )

    CustomStringsCouiDialog(
        title = dialogTitle,
        confirmText = appStringResource(R.string.custom_strings_save),
        dismissText = appStringResource(R.string.cancel),
        onDismiss = onDismiss,
        onConfirm = {
            if (entry.isPlural) {
                val map = pluralKeywords.associateWith { kw -> pluralFields[kw]?.text.orEmpty() }
                onSavePlural(map)
            } else {
                onSaveString(singleField.text.takeIf { it.isNotEmpty() })
            }
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Resource key & category badge
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CouiTheme.colorScheme.container)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = appStringResource(R.string.custom_strings_resource_key_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = CouiTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = if (entry.isPlural) "R.plurals.${entry.key}" else "R.string.${entry.key}",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = monoFont,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = CouiTheme.colorScheme.accentOnSurface,
                )
            }

            // Original immutable default text
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CouiTheme.colorScheme.container)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = appStringResource(R.string.custom_strings_original_default_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = CouiTheme.colorScheme.onSurfaceVariant,
                )
                if (!entry.isPlural) {
                    Text(
                        text = rawDefaultString,
                        style = MaterialTheme.typography.bodyMedium,
                        color = CouiTheme.colorScheme.onSurface,
                    )
                } else {
                    pluralKeywords.forEach { keyword ->
                        val sample = AppStringsBridge.sampleCountForPluralKeyword(locale, keyword)
                        val formDefault = defaultPluralTemplates[keyword].orEmpty()
                        Text(
                            text = "$keyword ($sample): $formDefault",
                            style = MaterialTheme.typography.bodySmall,
                            color = CouiTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            // Text input(s)
            if (!entry.isPlural) {
                OutlinedTextField(
                    value = singleField,
                    onValueChange = { singleField = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(appStringResource(R.string.custom_strings_custom_value_label)) },
                    placeholder = { Text(appStringResource(R.string.custom_strings_custom_value_placeholder)) },
                    minLines = 1,
                    maxLines = 5,
                )
            } else {
                pluralKeywords.forEach { keyword ->
                    val sample = AppStringsBridge.sampleCountForPluralKeyword(locale, keyword)
                    val fieldValue = pluralFields[keyword] ?: TextFieldValue()
                    OutlinedTextField(
                        value = fieldValue,
                        onValueChange = { updated -> pluralFields[keyword] = updated },
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { focusState ->
                                if (focusState.isFocused) {
                                    activePluralKeyword = keyword
                                }
                            },
                        label = {
                            Text(
                                appStringResource(
                                    R.string.custom_strings_plural_form_label,
                                    keyword,
                                    sample,
                                ),
                            )
                        },
                        placeholder = {
                            Text(defaultPluralTemplates[keyword].orEmpty())
                        },
                        minLines = 1,
                        maxLines = 3,
                    )
                }
            }

            // Clickable placeholder insert chips
            if (entry.formatSpecifiers.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = appStringResource(R.string.custom_strings_placeholders_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = CouiTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        entry.formatSpecifiers.forEach { placeholder ->
                            AssistChip(
                                onClick = {
                                    if (!entry.isPlural) {
                                        singleField = singleField.insertAtSelection(placeholder)
                                    } else {
                                        val current = pluralFields[activePluralKeyword] ?: TextFieldValue()
                                        pluralFields[activePluralKeyword] = current.insertAtSelection(placeholder)
                                    }
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = CouiTheme.colorScheme.accent.copy(alpha = 0.14f),
                                    labelColor = CouiTheme.colorScheme.accentOnSurface,
                                ),
                                label = {
                                    Text(
                                        text = placeholder,
                                        fontFamily = monoFont,
                                    )
                                },
                            )
                        }
                    }
                }
            }

            // Live formatted preview
            if (hasDraftContent) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(CouiTheme.colorScheme.accent.copy(alpha = 0.10f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = appStringResource(R.string.custom_strings_live_preview_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = CouiTheme.colorScheme.accentOnSurface,
                    )
                    if (!entry.isPlural) {
                        Text(
                            text = compatibilityReport?.previewText ?: singleField.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = CouiTheme.colorScheme.onSurface,
                        )
                    } else {
                        pluralKeywords.forEach { keyword ->
                            val sample = AppStringsBridge.sampleCountForPluralKeyword(locale, keyword)
                            val template = pluralFields[keyword]?.text?.takeIf { it.isNotEmpty() }
                                ?: pluralFields["other"]?.text?.takeIf { it.isNotEmpty() }
                                ?: defaultPluralTemplates[keyword].orEmpty()
                            val formatted = SafeStringFormatter.format(template, locale, sample)
                            Text(
                                text = "$keyword ($sample): $formatted",
                                style = MaterialTheme.typography.bodySmall,
                                color = CouiTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            // Non-blocking format compatibility warning banner
            if (compatibilityReport != null && !compatibilityReport.isCompatible) {
                FormatCompatibilityWarningBanner(report = compatibilityReport)
            }

            // Restore Default button
            if (hasAnyOverride || hasDraftContent) {
                ManagerActionButton(
                    onClick = {
                        if (entry.isPlural) {
                            onSavePlural(emptyMap())
                        } else {
                            onSaveString(null)
                        }
                    },
                    style = CouiButtonStyle.Secondary,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.TwoTone.Restore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = appStringResource(R.string.custom_strings_restore_default),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun FormatCompatibilityWarningBanner(
    report: FormatCompatibilityReport,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.errorContainer)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.TwoTone.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = appStringResource(R.string.custom_strings_format_warning_title),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
        if (report.missingPlaceholders.isNotEmpty()) {
            Text(
                text = appStringResource(
                    R.string.custom_strings_format_warning_missing,
                    report.missingPlaceholders.joinToString(", "),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
        if (report.extraPlaceholders.isNotEmpty()) {
            Text(
                text = appStringResource(
                    R.string.custom_strings_format_warning_extra,
                    report.extraPlaceholders.joinToString(", "),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
        if (report.hasInvalidSyntax) {
            Text(
                text = appStringResource(R.string.custom_strings_format_warning_syntax),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
        if (report.hasTypeMismatch) {
            Text(
                text = appStringResource(R.string.custom_strings_format_warning_type),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
    }
}

@Composable
private fun PresetsCouiDialog(
    onDismiss: () -> Unit,
    onApplyPreset: (CustomStringPresetId) -> Unit,
) {
    var selectedPreset by remember { mutableStateOf(CustomStringPresetId.STEALTH_SYSTEM) }
    val presets = CustomStringPresets.all

    val presetTitles = mapOf(
        CustomStringPresetId.STEALTH_SYSTEM to appStringResource(R.string.custom_strings_preset_stealth_title),
        CustomStringPresetId.MINIMAL_COMPACT to appStringResource(R.string.custom_strings_preset_minimal_title),
        CustomStringPresetId.RESET_DEFAULT to appStringResource(R.string.custom_strings_preset_reset_title),
    )
    val presetDescriptions = mapOf(
        CustomStringPresetId.STEALTH_SYSTEM to appStringResource(
            R.string.custom_strings_preset_stealth_desc,
            CustomStringPresets.stealthSystem.strings.size,
        ),
        CustomStringPresetId.MINIMAL_COMPACT to appStringResource(
            R.string.custom_strings_preset_minimal_desc,
            CustomStringPresets.minimalCompact.strings.size,
        ),
        CustomStringPresetId.RESET_DEFAULT to appStringResource(R.string.custom_strings_preset_reset_desc),
    )

    CustomStringsCouiDialog(
        title = appStringResource(R.string.custom_strings_presets_title),
        confirmText = appStringResource(R.string.custom_strings_apply),
        dismissText = appStringResource(R.string.cancel),
        onDismiss = onDismiss,
        onConfirm = { onApplyPreset(selectedPreset) },
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 320.dp),
        ) {
            lazySegmentColumn(
                items = presets,
                noHorizontalPadding = true,
                key = { _, preset -> preset.id.name },
            ) { _, preset ->
                val isSelected = selectedPreset == preset.id
                SettingsBaseWidget(
                    title = presetTitles[preset.id].orEmpty(),
                    description = presetDescriptions[preset.id],
                    selected = isSelected,
                    fillMaxWidth = true,
                    isOnBackground = false,
                    onClick = { selectedPreset = preset.id },
                    leadingContent = {
                        CouiRadioButton(selected = isSelected)
                    },
                )
            }
        }
    }
}

@Composable
private fun ImportModeCouiDialog(
    onDismiss: () -> Unit,
    onConfirmMode: (StringImportMode) -> Unit,
) {
    var selectedMode by remember { mutableStateOf(StringImportMode.MERGE) }
    val modes = listOf(StringImportMode.MERGE, StringImportMode.REPLACE)
    val modeTitles = mapOf(
        StringImportMode.MERGE to appStringResource(R.string.custom_strings_import_merge_title),
        StringImportMode.REPLACE to appStringResource(R.string.custom_strings_import_replace_title),
    )
    val modeDescriptions = mapOf(
        StringImportMode.MERGE to appStringResource(R.string.custom_strings_import_merge_desc),
        StringImportMode.REPLACE to appStringResource(R.string.custom_strings_import_replace_desc),
    )

    CustomStringsCouiDialog(
        title = appStringResource(R.string.custom_strings_import_mode_title),
        confirmText = appStringResource(R.string.confirm),
        dismissText = appStringResource(R.string.cancel),
        onDismiss = onDismiss,
        onConfirm = { onConfirmMode(selectedMode) },
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 260.dp),
        ) {
            lazySegmentColumn(
                items = modes,
                noHorizontalPadding = true,
                key = { _, mode -> mode.name },
            ) { _, mode ->
                val isSelected = selectedMode == mode
                SettingsBaseWidget(
                    title = modeTitles[mode].orEmpty(),
                    description = modeDescriptions[mode],
                    selected = isSelected,
                    fillMaxWidth = true,
                    isOnBackground = false,
                    onClick = { selectedMode = mode },
                    leadingContent = {
                        CouiRadioButton(selected = isSelected)
                    },
                )
            }
        }
    }
}

@Composable
private fun CustomStringsCouiDialog(
    title: String,
    confirmText: String,
    dismissText: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    content: @Composable () -> Unit,
) {
    val backdrop = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        rememberCouiWindowBackdrop()
    } else {
        null
    }
    val material = if (
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        backdrop != null &&
        CouiDialogDefaults.isMaterialSupported()
    ) {
        CouiDialogDefaults.material(CouiTheme.isDark)
    } else {
        null
    }
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val viewport = (
        if (landscape) {
            CouiDialogDefaults.landscapeMaxHeight
        } else {
            CouiDialogDefaults.maxHeight
        }
        ) - 160.dp

    CouiDialog(
        visible = true,
        onDismissRequest = onDismiss,
        title = title,
        confirmAction = CouiDialogAction(
            text = confirmText,
            onClick = onConfirm,
            style = CouiButtonStyle.Primary,
        ),
        dismissAction = CouiDialogAction(
            text = dismissText,
            onClick = onDismiss,
        ),
        backdrop = backdrop,
        material = material,
    ) {
        CompositionLocalProvider(LocalBackgroundBlurProvided provides true) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = viewport)
                    .padding(
                        start = CouiDialogDefaults.contentPadding,
                        end = CouiDialogDefaults.contentPadding,
                        top = CouiDialogDefaults.titleBottom,
                        bottom = CouiDialogDefaults.messageBottom,
                    ),
            ) {
                content()
            }
        }
    }
}

@Composable
private fun categoryLabel(category: StringCategory): String = appStringResource(categoryLabelRes(category))

@StringRes
private fun categoryLabelRes(category: StringCategory): Int = when (category) {
    StringCategory.ESSENTIALS -> R.string.custom_strings_category_essentials
    StringCategory.HOME -> R.string.custom_strings_category_home
    StringCategory.NAVIGATION -> R.string.custom_strings_category_navigation
    StringCategory.SUPERUSER -> R.string.custom_strings_category_superuser
    StringCategory.MODULES -> R.string.custom_strings_category_modules
    StringCategory.SUSFS -> R.string.custom_strings_category_susfs
    StringCategory.NOMOUNT_AND_ZYGISK -> R.string.custom_strings_category_nomount_zygisk
    StringCategory.SETTINGS_AND_THEME -> R.string.custom_strings_category_settings_theme
    StringCategory.OTHER -> R.string.custom_strings_category_other
}

private fun TextFieldValue.insertAtSelection(token: String): TextFieldValue {
    val start = selection.min.coerceIn(0, text.length)
    val end = selection.max.coerceIn(0, text.length)
    val updated = buildString(text.length + token.length) {
        append(text, 0, start)
        append(token)
        append(text, end, text.length)
    }
    val cursor = start + token.length
    return TextFieldValue(text = updated, selection = TextRange(cursor))
}

private fun readBoundedUtf8Text(
    context: Context,
    uri: Uri,
    maxBytes: Int,
): String? = runCatching {
    context.contentResolver.openInputStream(uri)?.use { input ->
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            total += read
            if (total > maxBytes) {
                return@runCatching null
            }
            output.write(buffer, 0, read)
        }
        output.toByteArray().decodeToString(throwOnInvalidSequence = true)
    }
}.getOrNull()
