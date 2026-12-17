package org.bakasu.bakasu.ui.screen.customization

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.button.CouiButtonDefaults
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.dialog.Dialog as CouiDialog
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Divider as CouiDivider
import com.itos.coui.menu.CouiMenuItem
import com.itos.coui.menu.rememberCouiWindowBackdrop
import com.itos.coui.theme.CouiTheme
import org.bakasu.bakasu.R
import org.bakasu.bakasu.data.customization.CustomStringCategory
import org.bakasu.bakasu.data.customization.CustomStringsRepository
import org.bakasu.bakasu.ui.component.coui.CouiSegmentedItem
import org.bakasu.bakasu.ui.component.coui.CouiSegmentedListItem
import org.bakasu.bakasu.ui.component.coui.ExpressiveScaffold
import org.bakasu.bakasu.ui.component.coui.ManagerActionButton
import org.bakasu.bakasu.ui.component.coui.ManagerEmptyState
import org.bakasu.bakasu.ui.component.coui.ManagerTopBarMenu
import org.bakasu.bakasu.ui.component.coui.SearchAppBar
import org.bakasu.bakasu.ui.component.coui.rememberManagerOverscrollEffect
import org.bakasu.bakasu.ui.component.coui.rememberManagerTopBarScrollBehavior
import org.bakasu.bakasu.ui.component.settings.AppBackButton
import org.bakasu.bakasu.ui.navigation.LocalNavigator
import org.bakasu.bakasu.ui.util.appString
import org.bakasu.bakasu.ui.util.appStringResource
import org.bakasu.bakasu.ui.viewmodel.CustomStringItemUi
import org.bakasu.bakasu.ui.viewmodel.CustomStringsEvent
import org.bakasu.bakasu.ui.viewmodel.CustomStringsViewModel
import org.koin.androidx.compose.koinViewModel

@Composable
fun CustomStringsScreen(viewModel: CustomStringsViewModel = koinViewModel()) {
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val scrollBehavior = rememberManagerTopBarScrollBehavior(sharedSearchSurface = true)
    val listState = rememberLazyListState()
    val searchListState = rememberLazyListState()
    val presetItems = CustomStringsRepository.presets
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var showPresetMenu by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<CustomStringItemUi?>(null) }

    val exportFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri: Uri? ->
        uri?.let(viewModel::exportToUri)
    }
    val importFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        uri?.let(viewModel::importFromUri)
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is CustomStringsEvent.ToastMessage -> {
                    val msg = event.arg?.let { context.appString(event.resId, it) }
                        ?: context.appString(event.resId)
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val titleText = appStringResource(R.string.custom_strings_title)
    val searchHint = appStringResource(R.string.custom_strings_search)

    ExpressiveScaffold(
        topBar = {
            SearchAppBar(
                title = titleText,
                searchText = uiState.query,
                onSearchTextChange = viewModel::setQuery,
                onClearClick = { viewModel.setQuery("") },
                searchPlaceholder = searchHint,
                navigationIcon = {
                    AppBackButton(onClick = { navigator.pop() })
                },
                actions = {
                    ManagerTopBarMenu(
                        expanded = showPresetMenu,
                        onExpandedChange = { showPresetMenu = it },
                        items = presetItems.map { preset ->
                            CouiMenuItem(
                                value = preset,
                                text = appStringResource(preset.titleRes),
                            )
                        },
                        onItemClick = { preset ->
                            haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                            viewModel.applyPreset(preset)
                            showPresetMenu = false
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoFixHigh,
                            contentDescription = appStringResource(R.string.custom_strings_presets),
                        )
                    }

                    val exportClipLabel = appStringResource(R.string.custom_strings_export_json)
                    val exportFileLabel = appStringResource(R.string.custom_strings_export_file)
                    val importClipLabel = appStringResource(R.string.custom_strings_import_clipboard)
                    val importFileLabel = appStringResource(R.string.custom_strings_import_file)
                    val resetAllLabel = appStringResource(R.string.custom_strings_reset_all)

                    val moreItems = buildList {
                        add(
                            CouiMenuItem(
                                value = "export_clip",
                                text = exportClipLabel,
                            ),
                        )
                        add(
                            CouiMenuItem(
                                value = "export_file",
                                text = exportFileLabel,
                            ),
                        )
                        add(
                            CouiMenuItem(
                                value = "import_clip",
                                text = importClipLabel,
                                dividerBefore = true,
                            ),
                        )
                        add(
                            CouiMenuItem(
                                value = "import_file",
                                text = importFileLabel,
                            ),
                        )
                    }
                    val trailing = if (uiState.modifiedCount > 0) {
                        listOf(
                            CouiMenuItem(
                                value = "reset_all",
                                text = resetAllLabel,
                            ),
                        )
                    } else {
                        emptyList()
                    }
                    ManagerTopBarMenu(
                        expanded = showMoreMenu,
                        onExpandedChange = { showMoreMenu = it },
                        items = moreItems,
                        trailingGroup = trailing,
                        onItemClick = { actionId ->
                            haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                            showMoreMenu = false
                            when (actionId) {
                                "export_clip" -> {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(
                                        ClipData.newPlainText("UranXSU Strings", viewModel.exportJsonText()),
                                    )
                                    Toast.makeText(
                                        context,
                                        context.appString(R.string.custom_strings_export_copied),
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }

                                "export_file" -> {
                                    exportFileLauncher.launch("uranxsu_strings.json")
                                }

                                "import_clip" -> {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val clipText = clipboard.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
                                    if (clipText.isNullOrBlank()) {
                                        Toast.makeText(
                                            context,
                                            context.appString(R.string.custom_strings_import_failed),
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    } else {
                                        viewModel.importFromText(clipText)
                                    }
                                }

                                "import_file" -> {
                                    importFileLauncher.launch(arrayOf("application/json", "text/*"))
                                }

                                "reset_all" -> showResetConfirm = true
                            }
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = appStringResource(R.string.settings),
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
                            start = 16.dp,
                            end = 16.dp,
                            top = topPadding,
                            bottom = 16.dp + bottomPadding,
                        ),
                    ) {
                        val modifiedItems = uiState.items.filter { it.isModified }
                        if (modifiedItems.isEmpty()) {
                            item {
                                ManagerEmptyState(
                                    icon = Icons.Filled.TextFields,
                                    title = appStringResource(R.string.custom_strings_summary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 48.dp, bottom = 24.dp),
                                )
                            }
                        } else {
                            itemsIndexed(modifiedItems, key = { _, item -> item.key }) { index, item ->
                                CouiSegmentedItem(index = index, count = modifiedItems.size) {
                                    if (index > 0) CouiDivider()
                                    CustomStringRow(
                                        item = item,
                                        onClick = { editingItem = item },
                                        onReset = { viewModel.resetString(item.key) },
                                    )
                                }
                            }
                        }
                    }
                },
                searchContent = { topPadding, bottomPadding, _ ->
                    LazyColumn(
                        state = searchListState,
                        modifier = Modifier.fillMaxSize(),
                        overscrollEffect = rememberManagerOverscrollEffect(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = topPadding,
                            bottom = 16.dp + bottomPadding,
                        ),
                    ) {
                        if (uiState.items.isEmpty()) {
                            item {
                                ManagerEmptyState(
                                    icon = Icons.Filled.TextFields,
                                    title = appStringResource(R.string.custom_strings_empty),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 48.dp),
                                )
                            }
                        } else {
                            itemsIndexed(uiState.items, key = { _, item -> item.key }) { index, item ->
                                CouiSegmentedItem(index = index, count = uiState.items.size) {
                                    if (index > 0) CouiDivider()
                                    CustomStringRow(
                                        item = item,
                                        onClick = { editingItem = item },
                                        onReset = { viewModel.resetString(item.key) },
                                    )
                                }
                            }
                        }
                    }
                },
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        topBarScrollBehavior = scrollBehavior,
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            overscrollEffect = rememberManagerOverscrollEffect(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = innerPadding.calculateTopPadding(),
                bottom = 24.dp + navBarBottom,
            ),
        ) {
            item(key = "filter_bar") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = appStringResource(
                            R.string.custom_strings_total_count,
                            uiState.totalCount,
                            uiState.modifiedCount,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = CouiPageDefaults.themeColors(CouiTheme.isDark).summary,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CategoryFilterPill(
                            label = appStringResource(
                                R.string.custom_strings_filter_modified,
                                uiState.modifiedCount,
                            ),
                            selected = uiState.modifiedOnly,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                                viewModel.setModifiedOnly(!uiState.modifiedOnly)
                            },
                            leadingCheck = uiState.modifiedOnly,
                        )

                        CustomStringCategory.entries.forEach { category ->
                            val count = uiState.categoryCounts[category] ?: 0
                            if (category == CustomStringCategory.ALL || count > 0) {
                                val selected = uiState.selectedCategory == category
                                val label = "${appStringResource(category.labelRes)} ($count)"
                                CategoryFilterPill(
                                    label = label,
                                    selected = selected,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                                        viewModel.setCategory(category)
                                    },
                                )
                            }
                        }
                    }
                }
            }

            if (uiState.items.isEmpty()) {
                item(key = "empty") {
                    ManagerEmptyState(
                        icon = Icons.Filled.TextFields,
                        title = appStringResource(R.string.custom_strings_empty),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                    )
                }
            } else {
                itemsIndexed(uiState.items, key = { _, item -> item.key }) { index, item ->
                    CouiSegmentedItem(index = index, count = uiState.items.size) {
                        if (index > 0) CouiDivider()
                        CustomStringRow(
                            item = item,
                            onClick = { editingItem = item },
                            onReset = { viewModel.resetString(item.key) },
                        )
                    }
                }
            }
        }
    }

    editingItem?.let { item ->
        CustomStringEditorDialog(
            item = item,
            onDismiss = { editingItem = null },
            onSave = { newValue ->
                viewModel.saveString(item.key, newValue)
                editingItem = null
            },
            onReset = {
                viewModel.resetString(item.key)
                editingItem = null
            },
        )
    }

    if (showResetConfirm) {
        val backdrop = rememberCouiWindowBackdrop()
        CouiDialog(
            visible = true,
            onDismissRequest = { showResetConfirm = false },
            title = appStringResource(R.string.custom_strings_reset_all),
            message = appStringResource(R.string.custom_strings_reset_all_confirm),
            confirmAction = CouiDialogAction(
                text = appStringResource(R.string.custom_strings_reset_all),
                onClick = {
                    viewModel.resetAll()
                    showResetConfirm = false
                },
                style = CouiButtonStyle.Primary,
            ),
            dismissAction = CouiDialogAction(
                text = appStringResource(android.R.string.cancel),
                onClick = { showResetConfirm = false },
            ),
            backdrop = backdrop,
            material = if (backdrop != null && CouiDialogDefaults.isMaterialSupported()) {
                CouiDialogDefaults.material(CouiTheme.isDark)
            } else {
                null
            },
        )
    }
}

@Composable
private fun CategoryFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    leadingCheck: Boolean = false,
) {
    val scheme = CouiTheme.colorScheme
    val colors = if (selected) {
        CouiButtonDefaults.primaryColors(
            surface = scheme.controlAccent,
            content = scheme.onAccent,
        )
    } else {
        CouiButtonDefaults.secondaryColors(
            surface = scheme.fillSecondary,
            content = scheme.onSurface,
        )
    }
    ManagerActionButton(
        onClick = onClick,
        style = if (selected) CouiButtonStyle.Primary else CouiButtonStyle.Secondary,
        colors = colors,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (leadingCheck) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun CustomStringRow(
    item: CustomStringItemUi,
    onClick: () -> Unit,
    onReset: () -> Unit,
) {
    val scheme = CouiTheme.colorScheme
    CouiSegmentedListItem(
        onClick = onClick,
        headlineContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (item.isModified) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(scheme.controlAccent),
                    )
                }
                Text(
                    text = item.displayText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = if (item.isModified) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier.weight(1f, fill = false),
                )
            }
        },
        supportingContent = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (item.isModified) {
                    Text(
                        text = "${appStringResource(R.string.custom_strings_original)}: ${item.originalText}",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Text(
                    text = item.key,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = scheme.controlAccent.copy(alpha = 0.85f),
                )
            }
        },
        trailingContent = {
            if (item.isModified) {
                IconButton(onClick = onReset) {
                    Icon(
                        imageVector = Icons.Filled.RestartAlt,
                        contentDescription = appStringResource(R.string.custom_strings_reset_one),
                        tint = scheme.controlAccent,
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomStringEditorDialog(
    item: CustomStringItemUi,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    onReset: () -> Unit,
) {
    var draft by remember(item.key) { mutableStateOf(item.customText.ifEmpty { item.originalText }) }
    val backdrop = rememberCouiWindowBackdrop()
    val scheme = CouiTheme.colorScheme

    CouiDialog(
        visible = true,
        onDismissRequest = onDismiss,
        title = item.key,
        confirmAction = CouiDialogAction(
            text = appStringResource(android.R.string.ok),
            onClick = {
                val trimmed = draft
                if (trimmed == item.originalText || trimmed.isEmpty()) {
                    onReset()
                } else {
                    onSave(trimmed)
                }
            },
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
                .heightIn(max = 380.dp)
                .verticalScroll(rememberScrollState())
                .padding(
                    start = CouiDialogDefaults.contentPadding,
                    end = CouiDialogDefaults.contentPadding,
                    top = CouiDialogDefaults.titleBottom,
                    bottom = CouiDialogDefaults.messageBottom,
                ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = appStringResource(R.string.custom_strings_original),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = scheme.fillSecondary,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = item.originalText,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(12.dp),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = appStringResource(R.string.custom_strings_custom_value),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (item.isModified || draft != item.originalText) {
                    ManagerActionButton(
                        onClick = { draft = item.originalText },
                        style = CouiButtonStyle.Transparent,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = appStringResource(R.string.custom_strings_reset_one),
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.controlAccent,
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = scheme.fill,
                border = BorderStroke(1.dp, scheme.controlAccent.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                BasicTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(scheme.controlAccent),
                    minLines = 3,
                    maxLines = 8,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                )
            }

            if (item.placeholders.isNotEmpty()) {
                Text(
                    text = appStringResource(R.string.custom_strings_placeholders),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item.placeholders.forEach { token ->
                        ManagerActionButton(
                            onClick = { draft += token },
                            style = CouiButtonStyle.Secondary,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = token,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                ),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}
