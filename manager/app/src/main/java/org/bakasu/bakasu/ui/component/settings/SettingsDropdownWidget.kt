package org.bakasu.bakasu.ui.component.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.itos.coui.menu.CouiMenuItem
import com.itos.coui.menu.Menu as CouiMenu
import com.itos.coui.menu.couiMenuAnchor
import com.itos.coui.menu.rememberCouiMenuAnchor
import org.bakasu.bakasu.ui.component.coui.CouiPopupIcon
import org.bakasu.bakasu.ui.component.coui.rememberCouiMenuHeightModifier

@Composable
fun SettingsDropdownWidget(
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    title: String,
    description: String? = null,
    iconPlaceholder: Boolean = true,
    enabled: Boolean = true,
    renderBackgroundBlur: Boolean = true,
    isError: Boolean = false,
    choice: Int,
    data: List<String>,
    leadingContent: (@Composable () -> Unit)? = null,
    onChoiceChange: (Int) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val anchor = rememberCouiMenuAnchor()
    val selectedLabel = data.getOrNull(choice)
    val menuItems = remember(data, choice) {
        data.mapIndexed { index, item ->
            CouiMenuItem(
                value = index,
                text = item,
                selected = index == choice,
                icon = if (index == choice) Icons.Filled.Check else null,
            )
        }
    }

    Box(modifier = modifier.couiMenuAnchor(anchor)) {
        SettingsBaseWidget(
            icon = icon,
            title = title,
            description = description,
            enabled = enabled,
            isOnBackground = renderBackgroundBlur,
            isError = isError,
            onClick = {
                if (data.isNotEmpty()) {
                    expanded = true
                }
            },
            leadingContent = leadingContent,
            iconPlaceholder = iconPlaceholder,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (!selectedLabel.isNullOrBlank()) {
                    Text(
                        text = selectedLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 128.dp),
                    )
                }
                CouiPopupIcon()
            }
        }

        CouiMenu(
            anchor = anchor,
            modifier = Modifier
                .widthIn(min = 192.dp)
                .then(rememberCouiMenuHeightModifier()),
            expanded = expanded,
            onDismissRequest = { expanded = false },
            items = menuItems,
            onItemClick = { item ->
                expanded = false
                onChoiceChange(item.value)
            },
        )
    }
}
