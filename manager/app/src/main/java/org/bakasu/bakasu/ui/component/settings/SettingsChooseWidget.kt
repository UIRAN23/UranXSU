package org.bakasu.bakasu.ui.component.settings

import android.R
import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.checkbox.Checkbox as CouiCheckbox
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.dialog.Dialog as CouiDialog
import com.itos.coui.menu.rememberCouiWindowBackdrop
import com.itos.coui.radiobutton.RadioButton as CouiRadioButton
import com.itos.coui.theme.CouiTheme
import org.bakasu.bakasu.ui.component.coui.CouiPopupIcon
import org.bakasu.bakasu.ui.util.LocalBackgroundBlurProvided

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsChooseWidget(
    icon: ImageVector? = null,
    iconPlaceholder: Boolean = true,
    title: String,
    description: String? = null,
    descriptionColor: Color? = null,
    enabled: Boolean = true,
    isError: Boolean = false,
    hapticFeedbackType: HapticFeedbackType = HapticFeedbackType.ContextClick,
    leadingContent: (@Composable () -> Unit)? = null,
    foreContent: (@Composable RowScope.() -> Unit)? = null,
    descriptionColumnContent: (@Composable ColumnScope.() -> Unit)? = null,
    afterContent: @Composable (Int) -> Unit = {},
    emptyDialogContent: (@Composable () -> Unit)? = null,
    items: List<String> = emptyList(),
    itemDescriptions: List<String?> = emptyList(),
    range: IntRange? = null,
    selectedIndex: Int,
    maxHeight: Dp? = 400.dp,
    onSelectedIndexChange: (Int) -> Unit,
) {
    val alpha = if (enabled) 1f else 0.38f
    val displayItems = remember(items, range) {
        range?.map { value -> "$value/${range.last}" } ?: items
    }
    var currentIndex by remember { mutableIntStateOf(selectedIndex) }
    var showDialog by remember { mutableStateOf(false) }

    fun dismiss(resetSelection: Boolean = true) {
        if (resetSelection) {
            currentIndex = selectedIndex
        }
        showDialog = false
    }

    val itemsNotEmpty = displayItems.isNotEmpty()

    SettingsBaseWidget(
        icon = icon,
        iconPlaceholder = iconPlaceholder,
        title = title,
        description = description,
        descriptionColor = descriptionColor,
        enabled = enabled,
        isError = isError,
        onClick = {
            currentIndex = selectedIndex
            showDialog = true
        },
        clickHaptic = hapticFeedbackType,
        leadingContent = leadingContent,
        foreContent = foreContent,
        descriptionColumnContent = {
            if (itemsNotEmpty && selectedIndex in displayItems.indices) {
                val color = if (isError) {
                    MaterialTheme.colorScheme.error
                } else {
                    descriptionColor ?: CouiTheme.colorScheme.onSurfaceVariant
                }
                Text(
                    text = displayItems[selectedIndex],
                    color = color.copy(alpha = alpha),
                    style = MaterialTheme.typography.bodyMediumEmphasized,
                )
            }
            descriptionColumnContent?.invoke(this)
        },
    ) {
        CouiPopupIcon()
    }

    if (showDialog && (itemsNotEmpty || emptyDialogContent != null)) {
        SettingsChooseDialogFrame(
            visible = true,
            title = title,
            maxHeight = maxHeight,
            showConfirmButton = emptyDialogContent == null,
            onDismiss = { dismiss() },
            onConfirm = {
                onSelectedIndexChange(currentIndex)
                dismiss(resetSelection = false)
            },
        ) {
            if (emptyDialogContent != null) {
                item {
                    emptyDialogContent()
                }
            } else {
                lazySegmentColumn(displayItems, noHorizontalPadding = true) { index, item ->
                    SettingsBaseWidget(
                        title = item,
                        fillMaxWidth = true,
                        isOnBackground = false,
                        description = itemDescriptions.getOrNull(index),
                        selected = currentIndex == index,
                        onClick = { currentIndex = index },
                        leadingContent = {
                            CouiRadioButton(
                                selected = currentIndex == index,
                            )
                        },
                    ) {
                        afterContent(index)
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsChooseDialog(
    show: Boolean,
    title: String,
    items: List<String>,
    itemDescriptions: List<String?> = emptyList(),
    afterContent: @Composable (Int) -> Unit = {},
    selectedIndex: Int,
    maxHeight: Dp? = 400.dp,
    onDismiss: () -> Unit,
    onSelectedIndexChange: (Int) -> Unit,
) {
    if (!show || items.isEmpty()) return

    var currentIndex by remember(show, selectedIndex) { mutableIntStateOf(selectedIndex) }

    SettingsChooseDialogFrame(
        visible = true,
        title = title,
        maxHeight = maxHeight,
        onDismiss = onDismiss,
        onConfirm = {
            onSelectedIndexChange(currentIndex)
            onDismiss()
        },
    ) {
        lazySegmentColumn(items, noHorizontalPadding = true) { index, item ->
            SettingsBaseWidget(
                title = item,
                fillMaxWidth = true,
                isOnBackground = false,
                description = itemDescriptions.getOrNull(index),
                selected = currentIndex == index,
                onClick = { currentIndex = index },
                leadingContent = {
                    CouiRadioButton(
                        selected = currentIndex == index,
                    )
                },
            ) {
                afterContent(index)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsChooseWidget(
    icon: ImageVector? = null,
    iconPlaceholder: Boolean = true,
    title: String,
    description: String? = null,
    descriptionColor: Color = CouiTheme.colorScheme.onSurfaceVariant,
    enabled: Boolean = true,
    isError: Boolean = false,
    hapticFeedbackType: HapticFeedbackType = HapticFeedbackType.ContextClick,
    leadingContent: (@Composable () -> Unit)? = null,
    foreContent: (@Composable RowScope.() -> Unit)? = null,
    descriptionColumnContent: (@Composable ColumnScope.() -> Unit)? = null,
    afterContent: @Composable (Int) -> Unit = {},
    items: List<String> = emptyList(),
    itemDescriptions: List<String?> = emptyList(),
    selectedIndices: Set<Int>,
    maxSelected: Int = items.size,
    maxHeight: Dp? = 400.dp,
    onSelectedIndicesChange: (Set<Int>) -> Unit,
) {
    var showDialog by remember { mutableStateOf(false) }
    val currentSelection = remember(selectedIndices, showDialog) {
        selectedIndices.sorted().toMutableStateList()
    }
    val itemsNotEmpty = items.isNotEmpty()

    fun dismiss(resetSelection: Boolean = true) {
        if (resetSelection) {
            currentSelection.clear()
            currentSelection.addAll(selectedIndices.sorted())
        }
        showDialog = false
    }

    SettingsBaseWidget(
        icon = icon,
        iconPlaceholder = iconPlaceholder,
        title = title,
        description = description,
        descriptionColor = descriptionColor,
        enabled = enabled,
        isError = isError,
        onClick = {
            currentSelection.clear()
            currentSelection.addAll(selectedIndices.sorted())
            showDialog = true
        },
        clickHaptic = hapticFeedbackType,
        leadingContent = leadingContent,
        foreContent = foreContent,
        descriptionColumnContent = descriptionColumnContent,
    ) {
        CouiPopupIcon()
    }

    if (showDialog && itemsNotEmpty) {
        SettingsChooseDialogFrame(
            visible = true,
            title = title,
            maxHeight = maxHeight,
            headerContent = {
                Text(
                    text = buildAnnotatedString {
                        withStyle(
                            MaterialTheme.typography.titleMedium.copy(
                                letterSpacing = 0.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = CouiTheme.colorScheme.accentOnSurface,
                            ).toSpanStyle(),
                        ) {
                            append(currentSelection.size.toString())
                        }
                        append("/")
                        append(maxSelected.coerceAtLeast(0).toString())
                    },
                    style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 0.5.sp),
                )
            },
            onDismiss = { dismiss() },
            onConfirm = {
                onSelectedIndicesChange(currentSelection.toSet())
                dismiss(resetSelection = false)
            },
        ) {
            lazySegmentColumn(items, noHorizontalPadding = true) { index, item ->
                val isSelected = index in currentSelection

                SettingsBaseWidget(
                    title = item,
                    selected = isSelected,
                    fillMaxWidth = true,
                    isOnBackground = false,
                    description = itemDescriptions.getOrNull(index),
                    onClick = {
                        if (isSelected) {
                            currentSelection.remove(index)
                        } else if (currentSelection.size < maxSelected) {
                            currentSelection.add(index)
                            currentSelection.sort()
                        }
                    },
                    leadingContent = {
                        CouiCheckbox(
                            checked = isSelected,
                        )
                    },
                ) {
                    afterContent(index)
                }
            }
        }
    }
}

@Composable
private fun SettingsChooseDialogFrame(
    visible: Boolean,
    title: String,
    maxHeight: Dp?,
    showConfirmButton: Boolean = true,
    headerContent: (@Composable () -> Unit)? = null,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    content: LazyListScope.() -> Unit,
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
    CouiDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = title,
        confirmAction = if (showConfirmButton) {
            CouiDialogAction(
                text = stringResource(id = R.string.ok),
                onClick = onConfirm,
                style = CouiButtonStyle.Primary,
            )
        } else {
            CouiDialogAction(
                text = stringResource(id = R.string.ok),
                onClick = onDismiss,
                style = CouiButtonStyle.Primary,
            )
        },
        dismissAction = if (showConfirmButton) {
            CouiDialogAction(
                text = stringResource(id = R.string.cancel),
                onClick = onDismiss,
            )
        } else {
            null
        },
        backdrop = backdrop,
        material = material,
    ) {
        CompositionLocalProvider(LocalBackgroundBlurProvided provides true) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                if (headerContent != null) {
                    Box(modifier = Modifier.padding(bottom = 8.dp)) {
                        headerContent()
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxHeight ?: 360.dp),
                    content = content,
                )
            }
        }
    }
}
