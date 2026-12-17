package org.bakasu.bakasu.ui.component.card

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.itos.coui.button.CouiButtonDefaults
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.dialog.Dialog as CouiDialog
import com.itos.coui.menu.rememberCouiWindowBackdrop
import com.itos.coui.textfield.UnderlinedTextField
import com.itos.coui.theme.CouiTheme
import org.bakasu.bakasu.R
import org.bakasu.bakasu.data.customization.CustomModuleInfo
import org.bakasu.bakasu.domain.model.InstalledModule
import org.bakasu.bakasu.ui.component.coui.ManagerActionButton
import org.bakasu.bakasu.ui.util.appStringResource

/**
 * COUI dialog to customize a module's banner photo and override its display metadata.
 */
@Composable
fun ModuleCustomizationDialog(
    module: InstalledModule,
    initialInfo: CustomModuleInfo?,
    hasBanner: Boolean,
    onDismiss: () -> Unit,
    onPickBanner: () -> Unit,
    onClearBanner: () -> Unit,
    onSaveInfo: (CustomModuleInfo) -> Unit,
) {
    var name by remember(module.id, initialInfo) { mutableStateOf(initialInfo?.name.orEmpty()) }
    var version by remember(module.id, initialInfo) { mutableStateOf(initialInfo?.version.orEmpty()) }
    var author by remember(module.id, initialInfo) { mutableStateOf(initialInfo?.author.orEmpty()) }
    var description by remember(module.id, initialInfo) { mutableStateOf(initialInfo?.description.orEmpty()) }

    val backdrop = rememberCouiWindowBackdrop()
    CouiDialog(
        visible = true,
        onDismissRequest = onDismiss,
        title = appStringResource(R.string.module_customize_title),
        message = module.name,
        confirmAction = CouiDialogAction(
            text = appStringResource(android.R.string.ok),
            onClick = {
                onSaveInfo(
                    CustomModuleInfo(
                        name = name.trim(),
                        version = version.trim(),
                        author = author.trim(),
                        description = description.trim(),
                    ),
                )
                onDismiss()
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
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ManagerActionButton(
                    onClick = onPickBanner,
                    modifier = Modifier.weight(1f),
                    style = CouiButtonStyle.Secondary,
                    colors = CouiButtonDefaults.secondaryColors(),
                ) {
                    Text(appStringResource(R.string.module_banner_pick))
                }
                if (hasBanner) {
                    ManagerActionButton(
                        onClick = onClearBanner,
                        style = CouiButtonStyle.Secondary,
                        colors = CouiButtonDefaults.secondaryColors(),
                    ) {
                        Text(appStringResource(R.string.module_banner_clear))
                    }
                }
            }

            UnderlinedTextField(
                value = name,
                onValueChange = { name = it },
                modifier = Modifier.fillMaxWidth(),
                title = appStringResource(R.string.module_custom_name),
                placeholder = module.name,
                contentPadding = PaddingValues(top = 8.dp, bottom = 10.dp),
            )
            UnderlinedTextField(
                value = version,
                onValueChange = { version = it },
                modifier = Modifier.fillMaxWidth(),
                title = appStringResource(R.string.module_custom_version),
                placeholder = module.version,
                contentPadding = PaddingValues(top = 8.dp, bottom = 10.dp),
            )
            UnderlinedTextField(
                value = author,
                onValueChange = { author = it },
                modifier = Modifier.fillMaxWidth(),
                title = appStringResource(R.string.module_custom_author),
                placeholder = module.author,
                contentPadding = PaddingValues(top = 8.dp, bottom = 10.dp),
            )
            UnderlinedTextField(
                value = description,
                onValueChange = { description = it },
                modifier = Modifier.fillMaxWidth(),
                title = appStringResource(R.string.module_custom_description),
                placeholder = module.description,
                contentPadding = PaddingValues(top = 8.dp, bottom = 10.dp),
            )

            ManagerActionButton(
                onClick = {
                    onSaveInfo(CustomModuleInfo.Empty)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
                style = CouiButtonStyle.Secondary,
                colors = CouiButtonDefaults.secondaryColors(),
            ) {
                Text(appStringResource(R.string.restore))
            }
        }
    }
}
