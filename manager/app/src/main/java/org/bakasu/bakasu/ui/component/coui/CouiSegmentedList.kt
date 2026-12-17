package org.bakasu.bakasu.ui.component.coui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.itos.coui.checkbox.Checkbox as CouiCheckbox
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Divider as CouiDivider
import com.itos.coui.menu.CouiMenuItem
import com.itos.coui.menu.Menu as CouiMenu
import com.itos.coui.menu.couiMenuAnchor
import com.itos.coui.menu.rememberCouiMenuAnchor
import com.itos.coui.radiobutton.RadioButton as CouiRadioButton
import com.itos.coui.switch.CouiSwitchDefaults
import com.itos.coui.switch.Switch as CouiSwitch
import com.itos.coui.theme.CouiTheme
import kotlinx.coroutines.launch
import org.bakasu.bakasu.ui.util.contrastRatio

@DslMarker
annotation class CouiSegmentedColumnDsl

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun defaultCouiSegmentedColors(): ListItemColors = ListItemDefaults.segmentedColors(
    containerColor = MaterialTheme.colorScheme.surfaceBright,
    disabledContainerColor = MaterialTheme.colorScheme.surfaceBright,
    supportingContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
)

@Composable
fun CouiSegmentedColumn(
    content: List<@Composable () -> Unit>,
    modifier: Modifier = Modifier,
    title: String = "",
    footer: String = "",
    couiDividerStartIndent: Dp = CouiPageDefaults.rowPadding,
) {
    if (content.isEmpty()) return

    CouiListGroup(modifier, title, footer) {
        content.forEachIndexed { index, itemContent ->
            if (index > 0) CouiDivider(startIndent = couiDividerStartIndent)
            CompositionLocalProvider(
                LocalCouiItemEdges provides couiGroupItemEdges(index == 0, index == content.lastIndex),
                content = itemContent,
            )
        }
    }
}

@CouiSegmentedColumnDsl
class CouiSegmentedColumnScope {
    internal data class Entry(
        val key: Any?,
        val visible: Boolean,
        val content: @Composable () -> Unit,
    )

    internal val entries = mutableListOf<Entry>()

    fun item(
        key: Any? = null,
        visible: Boolean = true,
        content: @Composable () -> Unit,
    ) {
        entries.add(Entry(key ?: entries.size, visible, content))
    }
}

@Composable
fun CouiSegmentedColumn(
    modifier: Modifier = Modifier,
    title: String = "",
    footer: String = "",
    content: CouiSegmentedColumnScope.() -> Unit,
) {
    val entries = CouiSegmentedColumnScope().apply(content).entries
    if (entries.isEmpty()) return

    val firstVisible = entries.indexOfFirst { it.visible }
    val lastVisible = entries.indexOfLast { it.visible }
    CouiListGroup(modifier, title, footer) {
        entries.forEachIndexed { index, entry ->
            key(entry.key) {
                AnimatedVisibility(
                    visible = entry.visible,
                    enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
                    exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut(),
                ) {
                    Column {
                        if (firstVisible >= 0 && index > firstVisible) CouiDivider()
                        CompositionLocalProvider(
                            LocalCouiItemEdges provides couiGroupItemEdges(index == firstVisible, index == lastVisible),
                            content = entry.content,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CouiSegmentedItem(
    index: Int,
    count: Int,
    content: @Composable () -> Unit,
) {
    val radius = CouiPageDefaults.shape.radius
    val shape = if (count == 1) {
        CouiPageDefaults.shape
    } else {
        RoundedCornerShape(
            topStart = if (index == 0) radius else 0.dp,
            topEnd = if (index == 0) radius else 0.dp,
            bottomStart = if (index == count - 1) radius else 0.dp,
            bottomEnd = if (index == count - 1) radius else 0.dp,
        )
    }
    CouiListSurface(shape = shape) {
        CompositionLocalProvider(
            LocalCouiItemEdges provides couiGroupItemEdges(index == 0, index == count - 1),
            content = content,
        )
    }
}

@Composable
fun CouiSegmentedItemContainer(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    if (LocalCouiListSurface.current) {
        val edges = LocalCouiItemEdges.current
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(top = edges.top, bottom = edges.bottom),
        ) {
            content()
        }
    } else {
        CouiListSurface(modifier, content = content)
    }
}

@Composable
fun CouiSegmentedListItem(
    headlineContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    overlineContent: @Composable (() -> Unit)? = null,
    supportingContent: @Composable (() -> Unit)? = null,
    leadingContent: @Composable (() -> Unit)? = null,
    trailingContent: @Composable (() -> Unit)? = null,
) {
    CouiListItem(
        modifier = modifier,
        onClick = onClick,
        onLongClick = onLongClick,
        enabled = enabled,
        interactionSource = interactionSource,
        headlineContent = headlineContent,
        overlineContent = overlineContent,
        supportingContent = supportingContent,
        leadingContent = leadingContent,
        trailingContent = trailingContent,
    )
}

@Composable
fun CouiSegmentedListItem(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    headlineContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    overlineContent: @Composable (() -> Unit)? = null,
    supportingContent: @Composable (() -> Unit)? = null,
    leadingContent: @Composable (() -> Unit)? = null,
    trailingContent: @Composable (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
) {
    CouiListItem(
        modifier = modifier,
        onClick = { onCheckedChange(!checked) },
        onLongClick = onLongClick,
        enabled = enabled,
        interactionSource = interactionSource,
        checked = checked,
        role = Role.Checkbox,
        headlineContent = headlineContent,
        overlineContent = overlineContent,
        supportingContent = supportingContent,
        leadingContent = leadingContent,
        trailingContent = trailingContent,
    )
}

@Composable
fun CouiSegmentedListItem(
    selected: Boolean,
    onClick: () -> Unit,
    headlineContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    overlineContent: @Composable (() -> Unit)? = null,
    supportingContent: @Composable (() -> Unit)? = null,
    leadingContent: @Composable (() -> Unit)? = null,
    trailingContent: @Composable (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    highlightSelected: Boolean = true,
) {
    CouiListItem(
        modifier = modifier,
        onClick = onClick,
        onLongClick = onLongClick,
        enabled = enabled,
        interactionSource = interactionSource,
        selected = selected,
        role = Role.RadioButton,
        highlightSelected = highlightSelected,
        headlineContent = headlineContent,
        overlineContent = overlineContent,
        supportingContent = supportingContent,
        leadingContent = leadingContent,
        trailingContent = trailingContent,
    )
}

@Composable
fun CouiSegmentedSwitchItem(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    summary: String? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    loadingDescription: String? = null,
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val onToggle = {
        haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
        onCheckedChange(!checked)
    }
    val leading: (@Composable () -> Unit)? = icon?.let { { Icon(it, title) } }
    val supporting: (@Composable () -> Unit)? = summary?.let { { Text(it) } }
    val trailing: @Composable () -> Unit = {
        val scheme = CouiTheme.colorScheme
        val switchColors = CouiSwitchDefaults.colors(scheme.controlAccent, CouiTheme.isDark)
        CouiSwitch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = null,
            interactionSource = interactionSource,
            onDragCheckedChange = onCheckedChange,
            loading = loading,
            loadingDescription = loadingDescription,
            colors = if (checked && contrastRatio(switchColors.thumb.toArgb(), switchColors.checkedTrack.toArgb()) < 3.0) {
                val thumb = if (contrastRatio(scheme.onAccent.toArgb(), switchColors.checkedTrack.toArgb()) >= 3.0) {
                    scheme.onAccent
                } else {
                    Color.Black
                }
                switchColors.copy(thumb = thumb)
            } else {
                switchColors
            },
        )
    }
    CouiListItem(
        modifier = modifier,
        onClick = onToggle,
        enabled = enabled && !loading,
        interactionSource = interactionSource,
        checked = checked,
        role = Role.Switch,
        headlineContent = { Text(title) },
        leadingContent = leading,
        trailingContent = trailing,
        supportingContent = supporting,
    )
}

@Composable
fun CouiSegmentedDropdownItem(
    title: String,
    items: List<String>,
    selectedIndex: Int,
    onItemSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    summary: String? = null,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val haptic = LocalHapticFeedback.current
    var expanded by remember { mutableStateOf(false) }

    val hasItems = items.isNotEmpty()
    val safeIndex = if (hasItems) selectedIndex.coerceIn(0, items.lastIndex) else -1

    val anchor = rememberCouiMenuAnchor()
    Box(modifier = modifier) {
        CouiListItem(
            modifier = Modifier.couiMenuAnchor(anchor),
            enabled = enabled,
            onClick = {
                onClick?.invoke()
                haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                if (hasItems) anchor.open { expanded = true }
            },
            hoverLocked = expanded,
            leadingContent = icon?.let { { Icon(it, title) } },
            headlineContent = { Text(title) },
            supportingContent = summary?.let { { Text(it) } },
            trailingContent = {
                Row(
                    modifier = Modifier.fillMaxWidth(0.42f),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = items.getOrNull(safeIndex).orEmpty(),
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    CouiPopupIcon(modifier = Modifier.padding(start = 4.dp))
                }
            },
        )
        CouiMenu(
            anchor = anchor,
            modifier = Modifier
                .widthIn(min = 192.dp)
                .then(rememberCouiMenuHeightModifier()),
            expanded = expanded,
            onDismissRequest = { expanded = false },
            items = items.mapIndexed { index, text ->
                CouiMenuItem(
                    value = index,
                    text = text,
                    selected = index == safeIndex,
                    icon = if (index == safeIndex) Icons.Filled.Check else null,
                )
            },
            onItemClick = { item ->
                if (item.value in items.indices) {
                    haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                    onItemSelected(item.value)
                }
                expanded = false
            },
        )
    }
}

@Composable
fun CouiSegmentedRadioItem(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
    highlightSelected: Boolean = true,
) {
    val haptic = LocalHapticFeedback.current
    CouiSegmentedListItem(
        selected = selected,
        highlightSelected = highlightSelected,
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
            onClick()
        },
        modifier = modifier,
        enabled = enabled,
        headlineContent = { Text(title) },
        leadingContent = { CouiRadioButton(selected = selected, enabled = enabled) },
        supportingContent = summary?.let { { Text(it) } },
    )
}

@Composable
fun CouiSegmentedCheckboxItem(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    CouiSegmentedListItem(
        checked = checked,
        onCheckedChange = {
            haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
            onCheckedChange(it)
        },
        modifier = modifier,
        enabled = enabled,
        interactionSource = interactionSource,
        headlineContent = { Text(title) },
        leadingContent = { CouiCheckbox(checked = checked, enabled = enabled) },
        supportingContent = summary?.let { { Text(it) } },
    )
}

@Composable
fun CouiSegmentedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "",
    enabled: Boolean = true,
    readOnly: Boolean = false,
    colors: ListItemColors = defaultCouiSegmentedColors(),
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    onTextLayout: (TextLayoutResult) -> Unit = {},
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    cursorBrush: Brush = SolidColor(MaterialTheme.colorScheme.primary),
    placeholder: @Composable (() -> Unit)? = { Text("-") },
    leadingContent: @Composable (() -> Unit)? = null,
    trailingContent: @Composable (() -> Unit)? = null,
    supportingContent: @Composable (() -> Unit)? = null,
    isError: Boolean = false,
) {
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val coroutineScope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }

    CouiSegmentedListItem(
        modifier = modifier
            .bringIntoViewRequester(bringIntoViewRequester)
            .focusRequester(focusRequester),
        onClick = { focusRequester.requestFocus() },
        leadingContent = leadingContent,
        supportingContent = supportingContent,
        trailingContent = trailingContent,
        headlineContent = {
            Column {
                if (label.isNotEmpty()) {
                    Text(
                        text = label,
                        color = if (isError) MaterialTheme.colorScheme.error else colors.contentColor,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .onFocusChanged {
                            if (it.isFocused) {
                                coroutineScope.launch {
                                    bringIntoViewRequester.bringIntoView()
                                }
                            }
                        },
                    enabled = enabled,
                    readOnly = readOnly,
                    textStyle = textStyle.copy(
                        color = colors.supportingContentColor,
                        fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                        lineHeight = MaterialTheme.typography.bodyMedium.lineHeight,
                    ),
                    keyboardOptions = keyboardOptions,
                    keyboardActions = keyboardActions,
                    singleLine = singleLine,
                    maxLines = maxLines,
                    minLines = minLines,
                    visualTransformation = visualTransformation,
                    onTextLayout = onTextLayout,
                    interactionSource = interactionSource,
                    cursorBrush = cursorBrush,
                    decorationBox = { innerTextField ->
                        if (value.isEmpty() && placeholder != null) {
                            Box(contentAlignment = Alignment.CenterStart) {
                                CompositionLocalProvider(
                                    LocalContentColor provides colors.supportingContentColor,
                                ) {
                                    ProvideTextStyle(value = MaterialTheme.typography.bodyMedium) {
                                        placeholder()
                                    }
                                }
                            }
                        }
                        innerTextField()
                    },
                )
            }
        },
    )
}
