package org.bakasu.bakasu.ui.component.settings

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import com.itos.coui.switch.CouiSwitchDefaults
import com.itos.coui.switch.Switch as CouiSwitch
import com.itos.coui.theme.CouiTheme
import org.bakasu.bakasu.ui.util.contrastRatio

/**
 * A setting widget with a COUI [CouiSwitch] trailing control.
 */
@Composable
fun SettingsSwitchWidget(
    icon: ImageVector? = null,
    iconPlaceholder: Boolean = true,
    title: String,
    description: String? = null,
    enabled: Boolean = true,
    isError: Boolean = false,
    checked: Boolean,
    descriptionColumnContent: (@Composable ColumnScope.() -> Unit)? = null,
    containerColor: Color? = null,
    onCheckedChange: (Boolean) -> Unit,
) {
    val haptic = LocalHapticFeedback.current

    val handleCheckedChange: (Boolean) -> Unit = { newValue ->
        if (newValue) {
            haptic.performHapticFeedback(HapticFeedbackType.ToggleOn)
        } else {
            haptic.performHapticFeedback(HapticFeedbackType.ToggleOff)
        }
        onCheckedChange(newValue)
    }

    val rowClickAction = {
        if (enabled) {
            handleCheckedChange(!checked)
        }
    }

    SettingsBaseWidget(
        modifier = Modifier.semantics(mergeDescendants = true) {
            role = Role.Switch
            toggleableState = if (checked) ToggleableState.On else ToggleableState.Off
        },
        icon = icon,
        iconPlaceholder = iconPlaceholder,
        title = title,
        enabled = enabled,
        isError = isError,
        onClick = {
            rowClickAction()
        },
        clickHaptic = null,
        description = description,
        descriptionColumnContent = descriptionColumnContent,
        containerColor = containerColor,
    ) { interactionSource ->
        val scheme = CouiTheme.colorScheme
        val baseColors = CouiSwitchDefaults.colors(scheme.controlAccent, CouiTheme.isDark)
        val switchColors = if (checked && contrastRatio(baseColors.thumb.toArgb(), baseColors.checkedTrack.toArgb()) < 3.0) {
            val thumb = if (contrastRatio(scheme.onAccent.toArgb(), baseColors.checkedTrack.toArgb()) >= 3.0) {
                scheme.onAccent
            } else {
                Color.Black
            }
            baseColors.copy(thumb = thumb)
        } else {
            baseColors
        }

        CouiSwitch(
            modifier = Modifier.clearAndSetSemantics {},
            checked = checked,
            enabled = enabled,
            // Pass null to disable internal tap handling so SettingsBaseWidget owns row clicks/ripples.
            onCheckedChange = null,
            interactionSource = interactionSource,
            onDragCheckedChange = handleCheckedChange,
            colors = switchColors,
        )
    }
}
