package org.bakasu.bakasu.ui.screen.customization

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Title
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.button.CouiButtonDefaults
import com.itos.coui.button.CouiButtonStyle
import kotlinx.coroutines.launch
import org.bakasu.bakasu.R
import org.bakasu.bakasu.data.customization.CustomizationRepository
import org.bakasu.bakasu.data.customization.HomeLayoutStyle
import org.bakasu.bakasu.data.customization.ModuleButtonStyle
import org.bakasu.bakasu.data.customization.SupportLinksStyle
import org.bakasu.bakasu.ui.component.coui.ManagerActionButton
import org.bakasu.bakasu.ui.component.coui.ManagerPageScaffold
import org.bakasu.bakasu.ui.component.settings.SegmentedColumn
import org.bakasu.bakasu.ui.component.settings.SettingsBaseWidget
import org.bakasu.bakasu.ui.component.settings.SettingsChooseWidget
import org.bakasu.bakasu.ui.component.settings.SettingsSwitchWidget
import org.bakasu.bakasu.ui.navigation.LocalNavigator
import org.koin.compose.koinInject
import kotlin.math.roundToInt

@Composable
fun HomeCustomizationScreen() {
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val repo = koinInject<CustomizationRepository>()
    val state by repo.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var workTitleDraft by remember(state.workCardTitle) { mutableStateOf(state.workCardTitle) }
    var workBadgeDraft by remember(state.workCardBadge) { mutableStateOf(state.workCardBadge) }
    var homeTitleDraft by remember(state.homeTitleText) { mutableStateOf(state.homeTitleText) }
    var supportTitleDraft by remember(state.supportCustomTitle) { mutableStateOf(state.supportCustomTitle) }
    var supportSubDraft by remember(state.supportCustomSubtitle) { mutableStateOf(state.supportCustomSubtitle) }
    var supportUrlDraft by remember(state.supportCustomUrl) { mutableStateOf(state.supportCustomUrl) }

    val workBannerPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            val ok = repo.saveWorkCardBanner(uri)
            if (!ok) Toast.makeText(context, R.string.customization_media_failed, Toast.LENGTH_SHORT).show()
        }
    }
    val headerImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            val ok = repo.saveHomeTitleImage(uri)
            if (!ok) Toast.makeText(context, R.string.customization_media_failed, Toast.LENGTH_SHORT).show()
        }
    }
    val stickerPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            val ok = repo.saveHomeSticker(uri)
            if (!ok) Toast.makeText(context, R.string.customization_media_failed, Toast.LENGTH_SHORT).show()
        }
    }

    val layoutOptions = HomeLayoutStyle.supported
    val layoutLabels = listOf(
        stringResource(R.string.home_layout_circle),
        stringResource(R.string.home_layout_grid),
        stringResource(R.string.home_layout_focus),
        stringResource(R.string.home_layout_stats),
    )

    val buttonStyles = listOf(ModuleButtonStyle.FULL, ModuleButtonStyle.ICON_ONLY)
    val buttonStyleLabels = listOf(
        stringResource(R.string.module_button_style_full),
        stringResource(R.string.module_button_style_icon_only),
    )

    val supportModes = listOf(SupportLinksStyle.DEFAULT, SupportLinksStyle.CUSTOM, SupportLinksStyle.HIDDEN)
    val supportLabels = listOf(
        stringResource(R.string.support_style_default),
        stringResource(R.string.support_style_custom),
        stringResource(R.string.support_style_hidden),
    )

    ManagerPageScaffold(
        title = stringResource(R.string.home_customization_title),
        onBack = { navigator.pop() },
    ) { contentModifier ->
        Column(modifier = contentModifier.padding(bottom = 16.dp + bottomInset)) {
            SegmentedColumn(title = stringResource(R.string.home_layout_section)) {
                item {
                    SettingsChooseWidget(
                        icon = Icons.Filled.DashboardCustomize,
                        title = stringResource(R.string.home_layout_style),
                        items = layoutLabels,
                        selectedIndex = layoutOptions.indexOf(state.homeLayoutStyle).coerceAtLeast(0),
                        onSelectedIndexChange = { idx ->
                            layoutOptions.getOrNull(idx)?.let(repo::setHomeLayoutStyle)
                        },
                    )
                }
            }

            SegmentedColumn(title = stringResource(R.string.work_card_customization)) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = workTitleDraft,
                            onValueChange = { workTitleDraft = it },
                            label = { Text(stringResource(R.string.work_card_custom_title)) },
                            placeholder = { Text(stringResource(R.string.home_working)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = workBadgeDraft,
                            onValueChange = { workBadgeDraft = it },
                            label = { Text(stringResource(R.string.work_card_custom_badge)) },
                            placeholder = { Text(stringResource(R.string.work_card_custom_badge_hint)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        ManagerActionButton(
                            onClick = { repo.setWorkCardText(workTitleDraft.trim(), workBadgeDraft.trim()) },
                            style = CouiButtonStyle.Primary,
                            colors = CouiButtonDefaults.primaryColors(),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(R.string.save))
                        }
                    }
                }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ManagerActionButton(
                            onClick = { workBannerPicker.launch("image/*") },
                            modifier = Modifier.weight(1f),
                            style = CouiButtonStyle.Secondary,
                            colors = CouiButtonDefaults.secondaryColors(),
                        ) {
                            Text(stringResource(R.string.work_card_banner_pick))
                        }
                        if (state.workCardBannerPath != null) {
                            ManagerActionButton(
                                onClick = { repo.clearWorkCardBanner() },
                                style = CouiButtonStyle.Secondary,
                                colors = CouiButtonDefaults.secondaryColors(),
                            ) {
                                Text(stringResource(R.string.clear))
                            }
                        }
                    }
                }
                item(visible = state.workCardBannerPath != null) {
                    SettingsBaseWidget(
                        icon = Icons.Filled.Image,
                        title = stringResource(R.string.work_card_banner_opacity),
                        description = "${(state.workCardBannerOpacity * 100).roundToInt()}%",
                        descriptionColumnContent = {
                            Slider(
                                value = state.workCardBannerOpacity,
                                onValueChange = { repo.setWorkCardBannerOpacity(it) },
                                valueRange = 0f..1f,
                            )
                        },
                    )
                }
                item {
                    SettingsSwitchWidget(
                        icon = Icons.Filled.Badge,
                        title = stringResource(R.string.work_card_gradient),
                        checked = state.workCardGradientEnabled,
                        onCheckedChange = repo::setWorkCardGradientEnabled,
                    )
                }
            }

            SegmentedColumn(title = stringResource(R.string.home_header_and_sticker)) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = homeTitleDraft,
                            onValueChange = { homeTitleDraft = it },
                            label = { Text(stringResource(R.string.home_custom_header_title)) },
                            placeholder = { Text(stringResource(R.string.app_name)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        ManagerActionButton(
                            onClick = { repo.setHomeTitleText(homeTitleDraft.trim()) },
                            style = CouiButtonStyle.Secondary,
                            colors = CouiButtonDefaults.secondaryColors(),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(R.string.save))
                        }
                    }
                }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ManagerActionButton(
                            onClick = { headerImagePicker.launch("image/*") },
                            modifier = Modifier.weight(1f),
                            style = CouiButtonStyle.Secondary,
                            colors = CouiButtonDefaults.secondaryColors(),
                        ) {
                            Text(stringResource(R.string.home_header_image_pick))
                        }
                        if (state.homeTitleImagePath != null) {
                            ManagerActionButton(
                                onClick = { repo.clearHomeTitleImage() },
                                style = CouiButtonStyle.Secondary,
                                colors = CouiButtonDefaults.secondaryColors(),
                            ) {
                                Text(stringResource(R.string.clear))
                            }
                        }
                    }
                }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ManagerActionButton(
                            onClick = { stickerPicker.launch("image/*") },
                            modifier = Modifier.weight(1f),
                            style = CouiButtonStyle.Secondary,
                            colors = CouiButtonDefaults.secondaryColors(),
                        ) {
                            Text(stringResource(R.string.home_sticker_pick))
                        }
                        if (state.homeStickerPath != null) {
                            ManagerActionButton(
                                onClick = { repo.clearHomeSticker() },
                                style = CouiButtonStyle.Secondary,
                                colors = CouiButtonDefaults.secondaryColors(),
                            ) {
                                Text(stringResource(R.string.clear))
                            }
                        }
                    }
                }
                item(visible = state.homeStickerPath != null) {
                    SettingsBaseWidget(
                        icon = Icons.Filled.Image,
                        title = stringResource(R.string.home_sticker_transform),
                        description = "${state.homeStickerSizeDp.roundToInt()}dp • α ${(state.homeStickerAlpha * 100).roundToInt()}%",
                        descriptionColumnContent = {
                            Text(stringResource(R.string.home_sticker_size))
                            Slider(
                                value = state.homeStickerSizeDp,
                                onValueChange = {
                                    repo.setHomeStickerTransform(it, state.homeStickerOffsetX, state.homeStickerOffsetY, state.homeStickerAlpha)
                                },
                                valueRange = 40f..180f,
                            )
                            Text(stringResource(R.string.home_sticker_opacity))
                            Slider(
                                value = state.homeStickerAlpha,
                                onValueChange = {
                                    repo.setHomeStickerTransform(state.homeStickerSizeDp, state.homeStickerOffsetX, state.homeStickerOffsetY, it)
                                },
                                valueRange = 0.2f..1f,
                            )
                        },
                    )
                }
            }

            SegmentedColumn(title = stringResource(R.string.home_info_visibility)) {
                item {
                    SettingsSwitchWidget(
                        icon = Icons.Filled.Info,
                        title = stringResource(R.string.home_version_info),
                        checked = state.showHomeKernelInfo,
                        onCheckedChange = { repo.setHomeInfoVisibility(kernel = it) },
                    )
                }
                item {
                    SettingsSwitchWidget(
                        icon = Icons.Filled.Info,
                        title = stringResource(R.string.settings_mount_mode),
                        checked = state.showHomeMountInfo,
                        onCheckedChange = { repo.setHomeInfoVisibility(mount = it) },
                    )
                }
                item {
                    SettingsSwitchWidget(
                        icon = Icons.Filled.Extension,
                        title = stringResource(R.string.home_zygisk_implement),
                        checked = state.showHomeZygiskInfo,
                        onCheckedChange = { repo.setHomeInfoVisibility(zygisk = it) },
                    )
                }
                item {
                    SettingsSwitchWidget(
                        icon = Icons.Filled.Info,
                        title = stringResource(R.string.home_susfs_version),
                        checked = state.showHomeSusfsInfo,
                        onCheckedChange = { repo.setHomeInfoVisibility(susfs = it) },
                    )
                }
                item {
                    SettingsSwitchWidget(
                        icon = Icons.Filled.Info,
                        title = stringResource(R.string.multi_manager_list),
                        checked = state.showHomeManagersInfo,
                        onCheckedChange = { repo.setHomeInfoVisibility(managers = it) },
                    )
                }
                item {
                    SettingsSwitchWidget(
                        icon = Icons.Filled.Info,
                        title = stringResource(R.string.home_seccomp_status),
                        checked = state.showHomeSeccompInfo,
                        onCheckedChange = { repo.setHomeInfoVisibility(seccomp = it) },
                    )
                }
                item {
                    SettingsSwitchWidget(
                        icon = Icons.Filled.Info,
                        title = stringResource(R.string.home_selinux_status),
                        checked = state.showHomeSelinuxInfo,
                        onCheckedChange = { repo.setHomeInfoVisibility(selinux = it) },
                    )
                }
            }

            SegmentedColumn(title = stringResource(R.string.module_customization_section)) {
                item {
                    SettingsSwitchWidget(
                        icon = Icons.Filled.Image,
                        title = stringResource(R.string.module_banners_enabled),
                        description = stringResource(R.string.module_banners_enabled_summary),
                        checked = state.moduleBannersEnabled,
                        onCheckedChange = repo::setModuleBannersEnabled,
                    )
                }
                item(visible = state.moduleBannersEnabled) {
                    SettingsBaseWidget(
                        icon = Icons.Filled.Image,
                        title = stringResource(R.string.module_banner_opacity),
                        description = "${(state.moduleBannerOpacity * 100).roundToInt()}%",
                        descriptionColumnContent = {
                            Slider(
                                value = state.moduleBannerOpacity,
                                onValueChange = { repo.setModuleBannerOpacity(it) },
                                valueRange = 0f..1f,
                            )
                        },
                    )
                }
                item {
                    SettingsChooseWidget(
                        icon = Icons.Filled.Extension,
                        title = stringResource(R.string.module_button_style),
                        items = buttonStyleLabels,
                        selectedIndex = buttonStyles.indexOf(state.moduleButtonStyle).coerceAtLeast(0),
                        onSelectedIndexChange = { idx ->
                            buttonStyles.getOrNull(idx)?.let(repo::setModuleButtonStyle)
                        },
                    )
                }
                item {
                    SettingsBaseWidget(
                        icon = Icons.Filled.Title,
                        title = stringResource(R.string.module_desc_max_lines),
                        description = "${state.moduleDescriptionMaxLines}",
                        descriptionColumnContent = {
                            Slider(
                                value = state.moduleDescriptionMaxLines.toFloat(),
                                onValueChange = { repo.setModuleDescriptionMaxLines(it.roundToInt()) },
                                valueRange = 1f..10f,
                                steps = 8,
                            )
                        },
                    )
                }
                item(visible = state.moduleCustomOrder.isNotEmpty()) {
                    SettingsBaseWidget(
                        title = stringResource(R.string.module_reset_order),
                        onClick = { repo.setModuleCustomOrder(emptyList()) },
                    )
                }
            }

            SegmentedColumn(title = stringResource(R.string.support_card_section)) {
                item {
                    SettingsChooseWidget(
                        icon = Icons.Filled.Link,
                        title = stringResource(R.string.support_card_style),
                        items = supportLabels,
                        selectedIndex = supportModes.indexOf(state.supportLinksStyle).coerceAtLeast(0),
                        onSelectedIndexChange = { idx ->
                            supportModes.getOrNull(idx)?.let { mode ->
                                repo.setSupportLinks(mode, supportTitleDraft.trim(), supportSubDraft.trim(), supportUrlDraft.trim())
                            }
                        },
                    )
                }
                item(visible = state.supportLinksStyle == SupportLinksStyle.CUSTOM) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = supportTitleDraft,
                            onValueChange = { supportTitleDraft = it },
                            label = { Text(stringResource(R.string.support_custom_title)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = supportSubDraft,
                            onValueChange = { supportSubDraft = it },
                            label = { Text(stringResource(R.string.support_custom_subtitle)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = supportUrlDraft,
                            onValueChange = { supportUrlDraft = it },
                            label = { Text(stringResource(R.string.support_custom_url)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        ManagerActionButton(
                            onClick = {
                                repo.setSupportLinks(
                                    state.supportLinksStyle,
                                    supportTitleDraft.trim(),
                                    supportSubDraft.trim(),
                                    supportUrlDraft.trim(),
                                )
                            },
                            style = CouiButtonStyle.Primary,
                            colors = CouiButtonDefaults.primaryColors(),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(R.string.save))
                        }
                    }
                }
            }
        }
    }
}
