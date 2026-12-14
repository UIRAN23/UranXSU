package org.bakasu.bakasu.ui.component.card

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.itos.coui.button.CouiButtonDefaults
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.shape.CouiShape
import com.itos.coui.theme.CouiTheme
import org.bakasu.bakasu.R
import org.bakasu.bakasu.data.customization.CustomModuleInfo
import org.bakasu.bakasu.domain.model.InstalledModule
import org.bakasu.bakasu.ui.component.coui.ManagerActionButton
import org.bakasu.bakasu.ui.component.coui.ManagerTextButtonMinWidth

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

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .sizeIn(minWidth = 290.dp, maxWidth = 520.dp)
                .padding(horizontal = 24.dp),
            shape = CouiShape(24.dp),
            color = CouiTheme.colorScheme.card,
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.module_customize_title),
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = module.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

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
                        Text(stringResource(R.string.module_banner_pick))
                    }
                    if (hasBanner) {
                        ManagerActionButton(
                            onClick = onClearBanner,
                            style = CouiButtonStyle.Secondary,
                            colors = CouiButtonDefaults.secondaryColors(),
                        ) {
                            Text(stringResource(R.string.module_banner_clear))
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.module_custom_name)) },
                    placeholder = { Text(module.name) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = version,
                    onValueChange = { version = it },
                    label = { Text(stringResource(R.string.module_custom_version)) },
                    placeholder = { Text(module.version) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = author,
                    onValueChange = { author = it },
                    label = { Text(stringResource(R.string.module_custom_author)) },
                    placeholder = { Text(module.author) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(stringResource(R.string.module_custom_description)) },
                    placeholder = { Text(module.description) },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ManagerActionButton(
                        onClick = {
                            onSaveInfo(CustomModuleInfo.Empty)
                            onDismiss()
                        },
                        style = CouiButtonStyle.Transparent,
                        colors = CouiButtonDefaults.transparentColors(),
                    ) {
                        Text(stringResource(R.string.restore))
                    }
                    ManagerActionButton(
                        onClick = onDismiss,
                        modifier = Modifier.sizeIn(minWidth = ManagerTextButtonMinWidth),
                        style = CouiButtonStyle.Secondary,
                        colors = CouiButtonDefaults.secondaryColors(),
                    ) {
                        Text(stringResource(android.R.string.cancel))
                    }
                    ManagerActionButton(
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
                        modifier = Modifier.sizeIn(minWidth = ManagerTextButtonMinWidth),
                        style = CouiButtonStyle.Primary,
                        colors = CouiButtonDefaults.primaryColors(),
                    ) {
                        Text(stringResource(android.R.string.ok))
                    }
                }
            }
        }
    }
}
