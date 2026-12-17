package org.bakasu.bakasu.ui.screen.themeSettings.home

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.Badge
import androidx.compose.material.icons.twotone.Brush
import androidx.compose.material.icons.twotone.DarkMode
import androidx.compose.material.icons.twotone.Delete
import androidx.compose.material.icons.twotone.DesignServices
import androidx.compose.material.icons.twotone.Edit
import androidx.compose.material.icons.twotone.ExpandLess
import androidx.compose.material.icons.twotone.ExpandMore
import androidx.compose.material.icons.twotone.FormatSize
import androidx.compose.material.icons.twotone.Layers
import androidx.compose.material.icons.twotone.LightMode
import androidx.compose.material.icons.twotone.Opacity
import androidx.compose.material.icons.twotone.RestartAlt
import androidx.compose.material.icons.twotone.Style
import androidx.compose.material.icons.twotone.SwapHoriz
import androidx.compose.material.icons.twotone.Tune
import androidx.compose.material.icons.twotone.ViewCarousel
import androidx.compose.material.icons.twotone.Wallpaper
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.dialog.Dialog as CouiDialog
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.menu.rememberCouiWindowBackdrop
import com.itos.coui.switch.CouiSwitchDefaults
import com.itos.coui.switch.Switch as CouiSwitch
import com.itos.coui.text.CouiTextKind
import com.itos.coui.theme.CouiTheme
import com.yalantis.ucrop.UCrop
import java.io.File
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.bakasu.bakasu.R
import org.bakasu.bakasu.domain.model.HomeBannerConfig
import org.bakasu.bakasu.domain.model.HomeCardId
import org.bakasu.bakasu.domain.model.HomeHeaderConfig
import org.bakasu.bakasu.domain.model.HomeInfoRowId
import org.bakasu.bakasu.domain.model.HomeStatusAlignment
import org.bakasu.bakasu.domain.model.HomeStatusBannerStyle
import org.bakasu.bakasu.ui.component.AppTopAppBar
import org.bakasu.bakasu.ui.component.ConfirmResult
import org.bakasu.bakasu.ui.component.HomeStatusBanner
import org.bakasu.bakasu.ui.component.HomeStatusBannerData
import org.bakasu.bakasu.ui.component.HomeTitleImageHeader
import org.bakasu.bakasu.ui.component.KeyPointSlider
import org.bakasu.bakasu.ui.component.TopBarIconPill
import org.bakasu.bakasu.ui.component.coui.CouiCard
import org.bakasu.bakasu.ui.component.coui.ManagerActionButton
import org.bakasu.bakasu.ui.component.coui.rememberCouiTextStyle
import org.bakasu.bakasu.ui.component.rememberCollapsedTopAppBarState
import org.bakasu.bakasu.ui.component.rememberConfirmDialog
import org.bakasu.bakasu.ui.component.settings.AppBackButton
import org.bakasu.bakasu.ui.component.settings.SegmentedColumn
import org.bakasu.bakasu.ui.component.settings.SettingsBaseWidget
import org.bakasu.bakasu.ui.component.settings.SettingsChooseWidget
import org.bakasu.bakasu.ui.component.settings.SettingsDropdownWidget
import org.bakasu.bakasu.ui.component.settings.SettingsSwitchWidget
import org.bakasu.bakasu.ui.component.settings.lazySegmentColumn
import org.bakasu.bakasu.ui.navigation.LocalNavigator
import org.bakasu.bakasu.ui.screen.themeSettings.crop.BackgroundCropActivity
import org.bakasu.bakasu.ui.strings.appStringResource
import org.bakasu.bakasu.ui.theme.ScreenEdgePadding
import org.bakasu.bakasu.ui.theme.blurSource
import org.bakasu.bakasu.ui.theme.coui.contrastRatio
import org.bakasu.bakasu.ui.util.LocalBackgroundBlurProvided
import org.bakasu.bakasu.ui.util.adaptiveScaffoldWindowInsets
import org.bakasu.bakasu.ui.viewmodel.HomeCustomizationEvent
import org.bakasu.bakasu.ui.viewmodel.HomeCustomizationViewModel
import org.koin.compose.viewmodel.koinViewModel

private enum class BannerTextEditTarget {
    TITLE,
    SUBTITLE,
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomeCustomizationScreen(
    viewModel: HomeCustomizationViewModel = koinViewModel(),
) {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberCollapsedTopAppBarState())
    val confirmDialog = rememberConfirmDialog()

    val bannerSavedMsg = appStringResource(R.string.home_custom_banner_saved)
    val bannerRemovedMsg = appStringResource(R.string.home_custom_banner_removed)
    val titleSavedMsg = appStringResource(R.string.home_custom_title_image_saved)
    val titleRemovedMsg = appStringResource(R.string.home_custom_title_image_removed)
    val resetDoneMsg = appStringResource(R.string.home_custom_reset_done)
    val cropFailedMsg = appStringResource(R.string.background_crop_failed)
    val mediaUnsupportedMsg = appStringResource(R.string.home_custom_media_unsupported)
    val resetConfirmTitle = appStringResource(R.string.home_custom_reset_confirm_title)
    val resetConfirmMessage = appStringResource(R.string.home_custom_reset_confirm_message)
    val confirmLabel = appStringResource(R.string.confirm)
    val cancelLabel = appStringResource(R.string.cancel)

    // Hoisted titles for non-@Composable lazySegmentColumn
    val cardOrderSectionTitle = appStringResource(R.string.home_custom_card_order_section)
    val infoRowsSectionTitle = appStringResource(R.string.home_custom_info_rows_section)

    val bannerCropLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.let { data ->
                UCrop.getOutput(data)?.let { croppedUri ->
                    viewModel.saveCroppedBannerImage(croppedUri)
                }
            }
        } else if (result.resultCode == UCrop.RESULT_ERROR) {
            Toast.makeText(context, cropFailedMsg, Toast.LENGTH_SHORT).show()
        }
    }

    val pickBannerImageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent(),
    ) { uri: Uri? ->
        uri?.let { viewModel.onBannerImagePicked(context, it) }
    }

    val pickTitleImageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent(),
    ) { uri: Uri? ->
        uri?.let { viewModel.onTitleImagePicked(it) }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collectLatest { event ->
            when (event) {
                is HomeCustomizationEvent.LaunchBannerCrop -> {
                    val outputUri = createBannerCropOutputUri(context)
                    val intent = Intent(context, BackgroundCropActivity::class.java).apply {
                        putExtra(UCrop.EXTRA_INPUT_URI, event.sourceUri)
                        putExtra(UCrop.EXTRA_OUTPUT_URI, outputUri)
                        putExtra(UCrop.EXTRA_ASPECT_RATIO_X, event.aspectRatioX)
                        putExtra(UCrop.EXTRA_ASPECT_RATIO_Y, event.aspectRatioY)
                        putExtra(UCrop.EXTRA_MAX_SIZE_X, event.maxSizeX)
                        putExtra(UCrop.EXTRA_MAX_SIZE_Y, event.maxSizeY)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                    }
                    bannerCropLauncher.launch(intent)
                }

                HomeCustomizationEvent.BannerImageSaved -> {
                    Toast.makeText(context, bannerSavedMsg, Toast.LENGTH_SHORT).show()
                }

                HomeCustomizationEvent.BannerImageRemoved -> {
                    Toast.makeText(context, bannerRemovedMsg, Toast.LENGTH_SHORT).show()
                }

                HomeCustomizationEvent.TitleImageSaved -> {
                    Toast.makeText(context, titleSavedMsg, Toast.LENGTH_SHORT).show()
                }

                HomeCustomizationEvent.TitleImageRemoved -> {
                    Toast.makeText(context, titleRemovedMsg, Toast.LENGTH_SHORT).show()
                }

                HomeCustomizationEvent.ResetCompleted -> {
                    Toast.makeText(context, resetDoneMsg, Toast.LENGTH_SHORT).show()
                }

                is HomeCustomizationEvent.Error -> {
                    Toast.makeText(
                        context,
                        event.detail?.takeIf { it.isNotBlank() } ?: mediaUnsupportedMsg,
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            }
        }
    }

    var textEditTarget by remember { mutableStateOf<BannerTextEditTarget?>(null) }

    textEditTarget?.let { target ->
        val isTitle = target == BannerTextEditTarget.TITLE
        BannerTextEditDialog(
            title = appStringResource(
                if (isTitle) R.string.home_custom_banner_custom_title else R.string.home_custom_banner_custom_subtitle,
            ),
            initialText = if (isTitle) uiState.banner.customTitle else uiState.banner.customSubtitle,
            placeholder = appStringResource(R.string.home_custom_leave_blank_default),
            onDismiss = { textEditTarget = null },
            onSave = { value ->
                if (isTitle) {
                    viewModel.setBannerCustomTitle(value)
                } else {
                    viewModel.setBannerCustomSubtitle(value)
                }
                textEditTarget = null
            },
        )
    }

    val header = uiState.header
    val banner = uiState.banner
    val layout = uiState.layout

    val previewData = remember {
        HomeStatusBannerData(
            isWorking = true,
            isSafeMode = false,
            isGkiSupported = true,
            isLkmMode = true,
            isLateLoadMode = false,
            superuserCount = 4,
            moduleCount = 8,
        )
    }

    val bannerStyleLabels = listOf(
        appStringResource(R.string.home_custom_style_classic),
        appStringResource(R.string.home_custom_style_hero),
        appStringResource(R.string.home_custom_style_grid_split),
        appStringResource(R.string.home_custom_style_immersive_pill),
    )
    val alignmentLabels = listOf(
        appStringResource(R.string.home_custom_align_start),
        appStringResource(R.string.home_custom_align_end),
    )

    Scaffold(
        contentWindowInsets = adaptiveScaffoldWindowInsets(),
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            AppTopAppBar(
                title = { Text(appStringResource(R.string.home_custom_screen_title)) },
                navigationIcon = {
                    AppBackButton(onClick = { navigator.pop() })
                },
                actions = {
                    TopBarIconPill(
                        onClick = {
                            scope.launch {
                                val result = confirmDialog.awaitConfirm(
                                    title = resetConfirmTitle,
                                    content = resetConfirmMessage,
                                    confirm = confirmLabel,
                                    dismiss = cancelLabel,
                                )
                                if (result == ConfirmResult.Confirmed) {
                                    viewModel.resetAll()
                                }
                            }
                        },
                    ) {
                        Icon(
                            imageVector = Icons.TwoTone.RestartAlt,
                            contentDescription = appStringResource(R.string.home_custom_reset_all),
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .blurSource()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding() + 6.dp,
                bottom = innerPadding.calculateBottomPadding() + 24.dp,
            ),
        ) {
            // Live Preview Section
            item(key = "live_preview") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ScreenEdgePadding, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val groupColors = CouiPageDefaults.themeColors(CouiTheme.isDark)
                    Text(
                        text = appStringResource(R.string.home_custom_live_preview),
                        style = rememberCouiTextStyle(CouiTextKind.GroupTitle),
                        color = groupColors.summary,
                        modifier = Modifier.padding(horizontal = CouiPageDefaults.rowPadding),
                    )
                    if (header.hasActiveTitleImage) {
                        CouiCard(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                            ) {
                                HomeTitleImageHeader(
                                    header = header,
                                    fallbackTitle = appStringResource(R.string.app_name),
                                )
                            }
                        }
                    }
                    HomeStatusBanner(
                        data = previewData,
                        config = banner,
                    )
                }
            }

            // Section 1: Top Bar Title Image / GIF
            item(key = "section_top_bar_title") {
                val hasTitleImage = !header.titleImageUri.isNullOrBlank()
                SegmentedColumn(title = appStringResource(R.string.home_custom_title_section)) {
                    item(key = "pick_title_image") {
                        SettingsBaseWidget(
                            icon = Icons.TwoTone.Wallpaper,
                            title = appStringResource(R.string.home_custom_pick_title_image),
                            description = appStringResource(R.string.home_custom_pick_title_image_summary),
                            onClick = { pickTitleImageLauncher.launch("image/*") },
                        )
                    }
                    item(key = "toggle_title_image", visible = hasTitleImage) {
                        SettingsSwitchWidget(
                            icon = Icons.TwoTone.FormatSize,
                            title = appStringResource(R.string.home_custom_use_title_image),
                            description = appStringResource(R.string.home_custom_use_title_image_summary),
                            checked = header.useTitleImage,
                            onCheckedChange = viewModel::setUseTitleImage,
                        )
                    }
                    item(key = "remove_title_image", visible = hasTitleImage) {
                        SettingsBaseWidget(
                            icon = Icons.TwoTone.Delete,
                            title = appStringResource(R.string.home_custom_remove_title_image),
                            isError = true,
                            onClick = { viewModel.removeTitleImage() },
                        )
                    }
                    item(key = "title_height", visible = header.hasActiveTitleImage) {
                        LabeledSliderRow(
                            icon = Icons.TwoTone.FormatSize,
                            title = appStringResource(R.string.home_custom_title_height),
                            value = header.titleHeightDp.toFloat(),
                            valueRange = HomeHeaderConfig.MIN_TITLE_HEIGHT_DP.toFloat()..HomeHeaderConfig.MAX_TITLE_HEIGHT_DP.toFloat(),
                            keyPoints = listOf(32f, 36f, 42f),
                            valueLabel = "${header.titleHeightDp} dp",
                            maxWidthSample = "48 dp",
                            onValueChange = { viewModel.setTitleHeightDp(it.roundToInt()) },
                        )
                    }
                    item(key = "title_day_opacity", visible = header.hasActiveTitleImage) {
                        LabeledSliderRow(
                            icon = Icons.TwoTone.LightMode,
                            title = appStringResource(R.string.home_custom_day_opacity),
                            value = header.titleDayOpacity,
                            valueRange = 0f..1f,
                            keyPoints = listOf(0.25f, 0.5f, 0.75f, 1f),
                            valueLabel = "${(header.titleDayOpacity * 100f).roundToInt()}%",
                            maxWidthSample = "100%",
                            onValueChange = viewModel::setTitleDayOpacity,
                        )
                    }
                    item(key = "title_night_opacity", visible = header.hasActiveTitleImage) {
                        LabeledSliderRow(
                            icon = Icons.TwoTone.DarkMode,
                            title = appStringResource(R.string.home_custom_night_opacity),
                            value = header.titleNightOpacity,
                            valueRange = 0f..1f,
                            keyPoints = listOf(0.25f, 0.5f, 0.75f, 1f),
                            valueLabel = "${(header.titleNightOpacity * 100f).roundToInt()}%",
                            maxWidthSample = "100%",
                            onValueChange = viewModel::setTitleNightOpacity,
                        )
                    }
                    item(key = "title_dim", visible = header.hasActiveTitleImage) {
                        LabeledSliderRow(
                            icon = Icons.TwoTone.Opacity,
                            title = appStringResource(R.string.home_custom_title_dim),
                            value = header.titleDim,
                            valueRange = 0f..1f,
                            keyPoints = listOf(0f, 0.25f, 0.5f, 0.75f),
                            valueLabel = "${(header.titleDim * 100f).roundToInt()}%",
                            maxWidthSample = "100%",
                            onValueChange = viewModel::setTitleDim,
                        )
                    }
                    item(key = "title_offset_x", visible = header.hasActiveTitleImage) {
                        LabeledSliderRow(
                            icon = Icons.TwoTone.SwapHoriz,
                            title = appStringResource(R.string.home_custom_title_offset_x),
                            value = header.titleOffsetX,
                            valueRange = -1f..1f,
                            keyPoints = listOf(-0.5f, 0f, 0.5f),
                            valueLabel = "${(header.titleOffsetX * 100f).roundToInt()}%",
                            maxWidthSample = "-100%",
                            onValueChange = viewModel::setTitleOffsetX,
                        )
                    }
                }
            }

            // Section 2: Status Banner Style, Media, Text & Immersive Tuning
            item(key = "section_status_banner") {
                val hasBannerImage = !banner.bannerImageUri.isNullOrBlank()
                val showHeightControl = banner.style != HomeStatusBannerStyle.CLASSIC || banner.hasActiveBannerImage
                val isImmersive = banner.style == HomeStatusBannerStyle.IMMERSIVE_PILL

                SegmentedColumn(title = appStringResource(R.string.home_custom_banner_section)) {
                    item(key = "banner_style") {
                        SettingsChooseWidget(
                            icon = Icons.TwoTone.Style,
                            title = appStringResource(R.string.home_custom_banner_style),
                            items = bannerStyleLabels,
                            selectedIndex = banner.style.ordinal,
                            onSelectedIndexChange = { index ->
                                HomeStatusBannerStyle.entries.getOrNull(index)?.let(viewModel::setBannerStyle)
                            },
                        )
                    }
                    item(key = "pick_banner_image") {
                        SettingsBaseWidget(
                            icon = Icons.TwoTone.Wallpaper,
                            title = appStringResource(R.string.home_custom_pick_banner_image),
                            description = appStringResource(R.string.home_custom_pick_banner_image_summary),
                            onClick = { pickBannerImageLauncher.launch("image/*") },
                        )
                    }
                    item(key = "toggle_banner_image", visible = hasBannerImage) {
                        SettingsSwitchWidget(
                            icon = Icons.TwoTone.Wallpaper,
                            title = appStringResource(R.string.home_custom_enable_banner_image),
                            checked = banner.bannerImageEnabled,
                            onCheckedChange = viewModel::setBannerImageEnabled,
                        )
                    }
                    item(key = "remove_banner_image", visible = hasBannerImage) {
                        SettingsBaseWidget(
                            icon = Icons.TwoTone.Delete,
                            title = appStringResource(R.string.home_custom_remove_banner_image),
                            isError = true,
                            onClick = { viewModel.removeBannerImage() },
                        )
                    }
                    item(key = "banner_height", visible = showHeightControl) {
                        LabeledSliderRow(
                            icon = Icons.TwoTone.DesignServices,
                            title = appStringResource(R.string.home_custom_banner_height),
                            value = banner.heightDp.toFloat(),
                            valueRange = HomeBannerConfig.MIN_BANNER_HEIGHT_DP.toFloat()..HomeBannerConfig.MAX_BANNER_HEIGHT_DP.toFloat(),
                            keyPoints = listOf(120f, 148f, 180f, 200f),
                            valueLabel = "${banner.heightDp} dp",
                            maxWidthSample = "220 dp",
                            onValueChange = { viewModel.setBannerHeightDp(it.roundToInt()) },
                        )
                    }
                    item(key = "banner_dual_opacity", visible = banner.hasActiveBannerImage) {
                        SettingsSwitchWidget(
                            icon = Icons.TwoTone.Opacity,
                            title = appStringResource(R.string.home_custom_banner_dual_opacity),
                            description = appStringResource(R.string.home_custom_banner_dual_opacity_summary),
                            checked = banner.dualOpacity,
                            onCheckedChange = viewModel::setBannerDualOpacity,
                        )
                    }
                    item(key = "banner_opacity_single", visible = banner.hasActiveBannerImage && !banner.dualOpacity) {
                        LabeledSliderRow(
                            icon = Icons.TwoTone.Opacity,
                            title = appStringResource(R.string.home_custom_banner_opacity),
                            value = banner.opacity,
                            valueRange = 0f..1f,
                            keyPoints = listOf(0.25f, 0.5f, 0.75f, 1f),
                            valueLabel = "${(banner.opacity * 100f).roundToInt()}%",
                            maxWidthSample = "100%",
                            onValueChange = viewModel::setBannerOpacity,
                        )
                    }
                    item(key = "banner_opacity_day", visible = banner.hasActiveBannerImage && banner.dualOpacity) {
                        LabeledSliderRow(
                            icon = Icons.TwoTone.LightMode,
                            title = appStringResource(R.string.home_custom_day_opacity),
                            value = banner.dayOpacity,
                            valueRange = 0f..1f,
                            keyPoints = listOf(0.25f, 0.5f, 0.75f, 1f),
                            valueLabel = "${(banner.dayOpacity * 100f).roundToInt()}%",
                            maxWidthSample = "100%",
                            onValueChange = viewModel::setBannerDayOpacity,
                        )
                    }
                    item(key = "banner_opacity_night", visible = banner.hasActiveBannerImage && banner.dualOpacity) {
                        LabeledSliderRow(
                            icon = Icons.TwoTone.DarkMode,
                            title = appStringResource(R.string.home_custom_night_opacity),
                            value = banner.nightOpacity,
                            valueRange = 0f..1f,
                            keyPoints = listOf(0.25f, 0.5f, 0.75f, 1f),
                            valueLabel = "${(banner.nightOpacity * 100f).roundToInt()}%",
                            maxWidthSample = "100%",
                            onValueChange = viewModel::setBannerNightOpacity,
                        )
                    }
                    item(key = "banner_dim", visible = banner.hasActiveBannerImage) {
                        LabeledSliderRow(
                            icon = Icons.TwoTone.LightMode,
                            title = appStringResource(R.string.home_custom_banner_dim),
                            value = banner.dim,
                            valueRange = 0f..1f,
                            keyPoints = listOf(0f, 0.25f, 0.5f, 0.75f),
                            valueLabel = "${(banner.dim * 100f).roundToInt()}%",
                            maxWidthSample = "100%",
                            onValueChange = viewModel::setBannerDim,
                        )
                    }
                    item(key = "banner_custom_title") {
                        SettingsBaseWidget(
                            icon = Icons.TwoTone.Edit,
                            title = appStringResource(R.string.home_custom_banner_custom_title),
                            description = banner.customTitle.ifBlank {
                                appStringResource(R.string.home_custom_using_default)
                            },
                            onClick = { textEditTarget = BannerTextEditTarget.TITLE },
                        )
                    }
                    item(key = "banner_custom_subtitle") {
                        SettingsBaseWidget(
                            icon = Icons.TwoTone.Edit,
                            title = appStringResource(R.string.home_custom_banner_custom_subtitle),
                            description = banner.customSubtitle.ifBlank {
                                appStringResource(R.string.home_custom_using_default)
                            },
                            onClick = { textEditTarget = BannerTextEditTarget.SUBTITLE },
                        )
                    }
                    item(key = "banner_hide_icon") {
                        SettingsSwitchWidget(
                            icon = Icons.TwoTone.Brush,
                            title = appStringResource(R.string.home_custom_banner_hide_icon),
                            checked = banner.hideIcon,
                            onCheckedChange = viewModel::setBannerHideIcon,
                        )
                    }
                    item(key = "banner_hide_text") {
                        SettingsSwitchWidget(
                            icon = Icons.TwoTone.FormatSize,
                            title = appStringResource(R.string.home_custom_banner_hide_text),
                            checked = banner.hideText,
                            onCheckedChange = viewModel::setBannerHideText,
                        )
                    }
                    item(key = "banner_hide_badges") {
                        SettingsSwitchWidget(
                            icon = Icons.TwoTone.Badge,
                            title = appStringResource(R.string.home_custom_banner_hide_badges),
                            checked = banner.hideModeBadges,
                            onCheckedChange = viewModel::setBannerHideModeBadges,
                        )
                    }
                    item(key = "immersive_pill_align", visible = isImmersive) {
                        SettingsDropdownWidget(
                            icon = Icons.TwoTone.SwapHoriz,
                            title = appStringResource(R.string.home_custom_pill_alignment),
                            choice = banner.pillAlignment.ordinal,
                            data = alignmentLabels,
                            onChoiceChange = { idx ->
                                HomeStatusAlignment.entries.getOrNull(idx)?.let(viewModel::setBannerPillAlignment)
                            },
                        )
                    }
                    item(key = "immersive_pill_scale", visible = isImmersive) {
                        LabeledSliderRow(
                            icon = Icons.TwoTone.Tune,
                            title = appStringResource(R.string.home_custom_pill_scale),
                            value = banner.pillScale,
                            valueRange = HomeBannerConfig.MIN_PILL_SCALE..HomeBannerConfig.MAX_PILL_SCALE,
                            keyPoints = listOf(0.85f, 1f, 1.2f),
                            valueLabel = "${(banner.pillScale * 100f).roundToInt()}%",
                            maxWidthSample = "135%",
                            onValueChange = viewModel::setBannerPillScale,
                        )
                    }
                    item(key = "immersive_width_fraction", visible = isImmersive) {
                        LabeledSliderRow(
                            icon = Icons.TwoTone.ViewCarousel,
                            title = appStringResource(R.string.home_custom_banner_width_fraction),
                            value = banner.bannerWidthFraction,
                            valueRange = HomeBannerConfig.MIN_BANNER_WIDTH_FRACTION..1f,
                            keyPoints = listOf(0.6f, 0.75f, 0.9f, 1f),
                            valueLabel = "${(banner.bannerWidthFraction * 100f).roundToInt()}%",
                            maxWidthSample = "100%",
                            onValueChange = viewModel::setBannerWidthFraction,
                        )
                    }
                }
            }

            // Section 3: Card Order & Visibility via lazySegmentColumn
            item(key = "spacer_cards") {
                Spacer(Modifier.height(6.dp))
            }
            lazySegmentColumn(
                items = layout.cardOrder,
                title = cardOrderSectionTitle,
                key = { _, cardId -> "home_card_${cardId.name}" },
            ) { index, cardId ->
                val isVisible = layout.isCardVisible(cardId)
                val isPinnedVisible = cardId == HomeCardId.STATUS_BANNER
                val canMoveUp = index > 0
                val canMoveDown = index < layout.cardOrder.lastIndex

                SettingsBaseWidget(
                    icon = Icons.TwoTone.Layers,
                    title = appStringResource(cardTitleRes(cardId)),
                    description = if (isPinnedVisible) {
                        appStringResource(R.string.home_custom_card_always_visible)
                    } else {
                        null
                    },
                    onClick = if (!isPinnedVisible) {
                        {
                            haptic.performHapticFeedback(
                                if (!isVisible) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff,
                            )
                            viewModel.setCardVisible(cardId, !isVisible)
                        }
                    } else {
                        null
                    },
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        ManagerActionButton(
                            modifier = Modifier.size(36.dp),
                            onClick = { viewModel.moveCardUp(cardId) },
                            enabled = canMoveUp,
                            style = CouiButtonStyle.Transparent,
                            contentPadding = PaddingValues(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.TwoTone.ExpandLess,
                                contentDescription = appStringResource(R.string.home_custom_move_up),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        ManagerActionButton(
                            modifier = Modifier.size(36.dp),
                            onClick = { viewModel.moveCardDown(cardId) },
                            enabled = canMoveDown,
                            style = CouiButtonStyle.Transparent,
                            contentPadding = PaddingValues(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.TwoTone.ExpandMore,
                                contentDescription = appStringResource(R.string.home_custom_move_down),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        val switchColors = rememberSafeCouiSwitchColors(checked = isVisible)
                        val onToggleVisibility: (Boolean) -> Unit = { checked ->
                            haptic.performHapticFeedback(
                                if (checked) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff,
                            )
                            viewModel.setCardVisible(cardId, checked)
                        }
                        CouiSwitch(
                            checked = isVisible,
                            enabled = !isPinnedVisible,
                            onCheckedChange = onToggleVisibility,
                            onDragCheckedChange = onToggleVisibility,
                            colors = switchColors,
                        )
                    }
                }
            }

            // Section 4: Info Rows Visibility via lazySegmentColumn
            item(key = "spacer_info_rows") {
                Spacer(Modifier.height(10.dp))
            }
            lazySegmentColumn(
                items = HomeInfoRowId.entries,
                title = infoRowsSectionTitle,
                key = { _, rowId -> "home_info_row_${rowId.name}" },
            ) { _, rowId ->
                SettingsSwitchWidget(
                    title = appStringResource(infoRowTitleRes(rowId)),
                    iconPlaceholder = false,
                    checked = layout.isInfoRowVisible(rowId),
                    onCheckedChange = { visible ->
                        viewModel.setInfoRowVisible(rowId, visible)
                    },
                )
            }
        }
    }
}

@Composable
private fun LabeledSliderRow(
    icon: ImageVector,
    title: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    keyPoints: List<Float>,
    valueLabel: String,
    maxWidthSample: String,
    onValueChange: (Float) -> Unit,
) {
    SettingsBaseWidget(
        icon = icon,
        title = title,
        descriptionColumnContent = {
            KeyPointSlider(
                value = value.coerceIn(valueRange.start, valueRange.endInclusive),
                onValueChange = onValueChange,
                valueRange = valueRange,
                keyPoints = keyPoints,
            )
        },
    ) {
        Box(contentAlignment = Alignment.CenterEnd) {
            Text(
                text = maxWidthSample,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.alpha(0f),
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

@Composable
private fun BannerTextEditDialog(
    title: String,
    initialText: String,
    placeholder: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var draft by remember(initialText) { mutableStateOf(initialText) }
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
        visible = true,
        onDismissRequest = onDismiss,
        title = title,
        confirmAction = CouiDialogAction(
            text = appStringResource(R.string.confirm),
            onClick = { onSave(draft) },
            style = CouiButtonStyle.Primary,
        ),
        dismissAction = CouiDialogAction(
            text = appStringResource(R.string.cancel),
            onClick = onDismiss,
        ),
        backdrop = backdrop,
        material = material,
    ) {
        CompositionLocalProvider(LocalBackgroundBlurProvided provides true) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    singleLine = true,
                    placeholder = { Text(placeholder) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun rememberSafeCouiSwitchColors(checked: Boolean) = CouiSwitchDefaults.colors(
    CouiTheme.colorScheme.controlAccent,
    CouiTheme.isDark,
).let { baseColors ->
    val scheme = CouiTheme.colorScheme
    if (checked && contrastRatio(baseColors.thumb.toArgb(), baseColors.checkedTrack.toArgb()) < 3.0) {
        val thumb = if (contrastRatio(scheme.onAccent.toArgb(), baseColors.checkedTrack.toArgb()) >= 3.0) {
            scheme.onAccent
        } else {
            Color.Black
        }
        baseColors.copy(thumb = thumb)
    } else {
        baseColors
    }
}

@StringRes
private fun cardTitleRes(cardId: HomeCardId): Int = when (cardId) {
    HomeCardId.STATUS_BANNER -> R.string.home_custom_card_status_banner
    HomeCardId.QUICK_STATS -> R.string.home_custom_card_quick_stats
    HomeCardId.VERSION_INFO -> R.string.home_version_info
    HomeCardId.SYSTEM_STATUS -> R.string.home_status_info
    HomeCardId.SUPPORT_DONATE -> R.string.home_support_title
    HomeCardId.LEARN_MORE -> R.string.learn_more
}

@StringRes
private fun infoRowTitleRes(rowId: HomeInfoRowId): Int = when (rowId) {
    HomeInfoRowId.DEVICE_MODEL -> R.string.home_device_model
    HomeInfoRowId.KERNEL_RELEASE -> R.string.home_kernel
    HomeInfoRowId.ANDROID_VERSION -> R.string.home_android_version
    HomeInfoRowId.KSU_VERSION -> R.string.home_kernel_version
    HomeInfoRowId.MANAGER_VERSION -> R.string.home_manager_version
    HomeInfoRowId.SUSFS_VERSION -> R.string.home_susfs_version
    HomeInfoRowId.SELINUX -> R.string.home_selinux_status
    HomeInfoRowId.SECCOMP -> R.string.home_seccomp_status
    HomeInfoRowId.MANAGERS_LIST -> R.string.multi_manager_list
    HomeInfoRowId.HOOK_TYPE -> R.string.home_hook_type
    HomeInfoRowId.ZYGISK -> R.string.home_zygisk_implement
    HomeInfoRowId.META_MODULE -> R.string.home_meta_module_implement
    HomeInfoRowId.NOMOUNT -> R.string.nomount_title
    HomeInfoRowId.FOLKZYGISK -> R.string.folkzygisk_title
}

private fun createBannerCropOutputUri(context: Context): Uri {
    val outputFile = File(context.cacheDir, "home_banner_crop_${System.currentTimeMillis()}.jpg").apply {
        parentFile?.mkdirs()
        delete()
        createNewFile()
        deleteOnExit()
    }
    return FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        outputFile,
    )
}
