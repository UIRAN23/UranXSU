package org.bakasu.bakasu.ui.screen.themeSettings

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.Android
import androidx.compose.material.icons.twotone.Animation
import androidx.compose.material.icons.twotone.Archive
import androidx.compose.material.icons.twotone.Badge
import androidx.compose.material.icons.twotone.BlurOn
import androidx.compose.material.icons.twotone.Brush
import androidx.compose.material.icons.twotone.Check
import androidx.compose.material.icons.twotone.ColorLens
import androidx.compose.material.icons.twotone.Contrast
import androidx.compose.material.icons.twotone.DarkMode
import androidx.compose.material.icons.twotone.DashboardCustomize
import androidx.compose.material.icons.twotone.DesignServices
import androidx.compose.material.icons.twotone.Download
import androidx.compose.material.icons.twotone.Draw
import androidx.compose.material.icons.twotone.FormatColorFill
import androidx.compose.material.icons.twotone.FormatSize
import androidx.compose.material.icons.twotone.Info
import androidx.compose.material.icons.twotone.Layers
import androidx.compose.material.icons.twotone.LightMode
import androidx.compose.material.icons.twotone.Opacity
import androidx.compose.material.icons.twotone.Palette
import androidx.compose.material.icons.twotone.Pin
import androidx.compose.material.icons.twotone.RestartAlt
import androidx.compose.material.icons.twotone.Style
import androidx.compose.material.icons.twotone.SwapHoriz
import androidx.compose.material.icons.twotone.Swipe
import androidx.compose.material.icons.twotone.TextFields
import androidx.compose.material.icons.twotone.Translate
import androidx.compose.material.icons.twotone.Upload
import androidx.compose.material.icons.twotone.ViewCarousel
import androidx.compose.material.icons.twotone.Wallpaper
import androidx.compose.material.icons.twotone.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.checkbox.Checkbox as CouiCheckbox
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.dialog.Dialog as CouiDialog
import com.itos.coui.menu.rememberCouiWindowBackdrop
import com.itos.coui.theme.CouiTheme
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamiccolor.ColorSpec
import com.yalantis.ucrop.UCrop
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.bakasu.bakasu.R
import org.bakasu.bakasu.data.theme.MediaAssetSniffer
import org.bakasu.bakasu.data.theme.ThemeBundleExportMetadata
import org.bakasu.bakasu.data.theme.ThemeBundleRepository
import org.bakasu.bakasu.domain.model.BackgroundMediaType
import org.bakasu.bakasu.domain.model.BackgroundScrimMode
import org.bakasu.bakasu.domain.model.PreparedThemeBundle
import org.bakasu.bakasu.domain.model.ThemeBundlePart
import org.bakasu.bakasu.domain.model.availablePaletteStyles
import org.bakasu.bakasu.domain.usecase.ApplyThemeBundleImportUseCase
import org.bakasu.bakasu.domain.usecase.DiscardPreparedThemeBundleUseCase
import org.bakasu.bakasu.domain.usecase.ExportThemeBundleToDownloadsUseCase
import org.bakasu.bakasu.domain.usecase.ExportThemeBundleToUriUseCase
import org.bakasu.bakasu.domain.usecase.ObserveCustomStringsStateUseCase
import org.bakasu.bakasu.domain.usecase.PrepareThemeBundleImportUseCase
import org.bakasu.bakasu.domain.usecase.ResetAllCustomStringsUseCase
import org.bakasu.bakasu.domain.usecase.ResetHomeCustomizationUseCase
import org.bakasu.bakasu.domain.usecase.SuggestThemeBundleFileNameUseCase
import org.bakasu.bakasu.ui.component.AppTopAppBar
import org.bakasu.bakasu.ui.component.ConfirmResult
import org.bakasu.bakasu.ui.component.KeyPointSlider
import org.bakasu.bakasu.ui.component.coui.ManagerActionButton
import org.bakasu.bakasu.ui.component.rememberCollapsedTopAppBarState
import org.bakasu.bakasu.ui.component.rememberConfirmDialog
import org.bakasu.bakasu.ui.component.rememberLoadingDialog
import org.bakasu.bakasu.ui.component.settings.AppBackButton
import org.bakasu.bakasu.ui.component.settings.SegmentedColumn
import org.bakasu.bakasu.ui.component.settings.SegmentedColumnScope
import org.bakasu.bakasu.ui.component.settings.SettingsBaseWidget
import org.bakasu.bakasu.ui.component.settings.SettingsChooseDialog
import org.bakasu.bakasu.ui.component.settings.SettingsChooseWidget
import org.bakasu.bakasu.ui.component.settings.SettingsJumpPageWidget
import org.bakasu.bakasu.ui.component.settings.SettingsSwitchWidget
import org.bakasu.bakasu.ui.navigation.LocalNavigator
import org.bakasu.bakasu.ui.navigation.Route
import org.bakasu.bakasu.ui.screen.themeSettings.component.LanguageSelectionDialog
import org.bakasu.bakasu.ui.screen.themeSettings.component.ThemeSettingsDialogs
import org.bakasu.bakasu.ui.screen.themeSettings.crop.BackgroundCropActivity
import org.bakasu.bakasu.ui.strings.appString
import org.bakasu.bakasu.ui.strings.appStringResource
import org.bakasu.bakasu.ui.theme.BackgroundBlurDpRange
import org.bakasu.bakasu.ui.theme.BackgroundManager
import org.bakasu.bakasu.ui.theme.BlurExpRadiusRange
import org.bakasu.bakasu.ui.theme.CardConfig
import org.bakasu.bakasu.ui.theme.ThemeConfig
import org.bakasu.bakasu.ui.theme.TopBarBlurRadiusRange
import org.bakasu.bakasu.ui.theme.blurSource
import org.bakasu.bakasu.ui.util.LocalBackgroundBlurProvided
import org.bakasu.bakasu.ui.util.adaptiveScaffoldWindowInsets
import org.bakasu.bakasu.ui.viewmodel.HomeUiAction
import org.bakasu.bakasu.ui.viewmodel.HomeUiState
import org.bakasu.bakasu.ui.viewmodel.HomeViewModel
import org.bakasu.bakasu.ui.viewmodel.ModuleUiAction
import org.bakasu.bakasu.ui.viewmodel.ModuleUiState
import org.bakasu.bakasu.ui.viewmodel.ModuleViewModel
import org.bakasu.bakasu.ui.viewmodel.PredictiveBackAnimation
import org.bakasu.bakasu.ui.viewmodel.PredictiveBackExitDirection
import org.bakasu.bakasu.ui.viewmodel.SettingsUiAction
import org.bakasu.bakasu.ui.viewmodel.SettingsUiState
import org.bakasu.bakasu.ui.viewmodel.SettingsViewModel
import org.bakasu.bakasu.ui.viewmodel.dpiFriendlyNameRes
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@SuppressLint(
    "LocalContextConfigurationRead",
    "LocalContextResourcesRead",
    "ObsoleteSdkInt",
)
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ThemeSettingsScreen(
    settingsViewModel: SettingsViewModel,
) {
    // 顶部滚动行为
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberCollapsedTopAppBarState())
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    // 创建设置状态管理器
    val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()

    val homeViewModel = koinViewModel<HomeViewModel>()
    val homeUiState by homeViewModel.uiState.collectAsStateWithLifecycle()

    val moduleViewModel = koinViewModel<ModuleViewModel>()
    val moduleUiState by moduleViewModel.uiState.collectAsStateWithLifecycle()

    val mediaAssetSniffer = koinInject<MediaAssetSniffer>()
    val observeCustomStrings = koinInject<ObserveCustomStringsStateUseCase>()
    val customStringsState by observeCustomStrings().collectAsStateWithLifecycle()
    val exportThemeBundleToUri = koinInject<ExportThemeBundleToUriUseCase>()
    val exportThemeBundleToDownloads = koinInject<ExportThemeBundleToDownloadsUseCase>()
    val prepareThemeBundleImport = koinInject<PrepareThemeBundleImportUseCase>()
    val applyThemeBundleImport = koinInject<ApplyThemeBundleImportUseCase>()
    val discardPreparedThemeBundle = koinInject<DiscardPreparedThemeBundleUseCase>()
    val suggestThemeBundleFileName = koinInject<SuggestThemeBundleFileNameUseCase>()
    val resetHomeCustomization = koinInject<ResetHomeCustomizationUseCase>()
    val resetAllCustomStrings = koinInject<ResetAllCustomStringsUseCase>()
    val loadingDialog = rememberLoadingDialog()
    val confirmDialog = rememberConfirmDialog()

    // Image / animated GIF / video wallpaper selection and cropping
    var pendingBackgroundImageUri by remember { mutableStateOf<Uri?>(null) }
    var pendingExternalCropOutputUri by remember { mutableStateOf<Uri?>(null) }
    var showCropMethodDialog by remember { mutableStateOf(false) }

    // Local .uxtheme bundle dialogs
    var showExportBundleDialog by remember { mutableStateOf(false) }
    var pendingExportMetadata by remember { mutableStateOf<ThemeBundleExportMetadata?>(null) }
    var preparedImportBundle by remember { mutableStateOf<PreparedThemeBundle?>(null) }

    val externalCropUnavailable = appStringResource(R.string.background_external_crop_unavailable)
    val backgroundCropFailed = appStringResource(R.string.background_crop_failed)

    val uCropLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.let { data ->
                UCrop.getOutput(data)?.let {
                    settingsViewModel.dispatch(
                        SettingsUiAction.SetCustomBackground(it.toString()),
                    )
                }
            }
        } else if (result.resultCode == UCrop.RESULT_ERROR) {
            Toast.makeText(
                context,
                backgroundCropFailed,
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    val externalCropLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val outputUri = pendingExternalCropOutputUri ?: result.data?.data
            outputUri?.let {
                settingsViewModel.dispatch(
                    SettingsUiAction.SetCustomBackground(it.toString()),
                )
            }
        }
        pendingExternalCropOutputUri = null
    }

    val launchInAppCrop = { sourceUri: Uri ->
        val outputUri = createBackgroundCropOutputUri(context, "background_crop_ucrop")
        val (screenWidth, screenHeight) = context.backgroundCropSize()
        val intent = Intent(context, BackgroundCropActivity::class.java).apply {
            putExtra(UCrop.EXTRA_INPUT_URI, sourceUri)
            putExtra(UCrop.EXTRA_OUTPUT_URI, outputUri)
            putExtra(UCrop.EXTRA_ASPECT_RATIO_X, screenWidth.toFloat())
            putExtra(UCrop.EXTRA_ASPECT_RATIO_Y, screenHeight.toFloat())
            putExtra(UCrop.EXTRA_MAX_SIZE_X, screenWidth)
            putExtra(UCrop.EXTRA_MAX_SIZE_Y, screenHeight)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        }

        uCropLauncher.launch(intent)
    }

    val launchExternalCrop = { sourceUri: Uri ->
        val uri = createBackgroundCropOutputUri(context, "background_crop_external")
        context.contentResolver.openInputStream(sourceUri)?.use { inputStream ->
            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                inputStream.copyTo(outputStream)
            }
        }

        val (screenWidth, screenHeight) = context.backgroundCropSize()
        val intent = Intent("com.android.camera.action.CROP").apply {
            setDataAndType(uri, "image/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            putExtra("crop", "true")
            putExtra("aspectX", screenWidth)
            putExtra("aspectY", screenHeight)
            putExtra("outputX", screenWidth)
            putExtra("outputY", screenHeight)
            putExtra("return-data", false)
            putExtra(MediaStore.EXTRA_OUTPUT, uri)
        }

        try {
            pendingExternalCropOutputUri = uri
            externalCropLauncher.launch(intent)
        } catch (t: Throwable) {
            Log.e("ThemeSettings", "External Crop failed, fallback to in-app crop", t)
            pendingExternalCropOutputUri = null
            Toast.makeText(
                context,
                externalCropUnavailable,
                Toast.LENGTH_SHORT,
            ).show()
            launchInAppCrop(sourceUri)
        }
    }

    val pickMediaLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        coroutineScope.launch {
            val sniffed = withContext(Dispatchers.IO) {
                mediaAssetSniffer.sniffUri(context, uri)
            }
            when (sniffed?.mediaType) {
                BackgroundMediaType.STATIC_IMAGE -> {
                    pendingBackgroundImageUri = uri
                    showCropMethodDialog = true
                }

                BackgroundMediaType.ANIMATED_IMAGE,
                BackgroundMediaType.VIDEO,
                -> {
                    settingsViewModel.dispatch(SettingsUiAction.SetCustomBackground(uri.toString()))
                }

                else -> {
                    Toast.makeText(
                        context,
                        context.appString(R.string.background_media_unsupported),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            }
        }
    }

    val exportBundleDocumentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(ThemeBundleRepository.BUNDLE_MIME_TYPE),
    ) { destinationUri: Uri? ->
        val metadata = pendingExportMetadata
        pendingExportMetadata = null
        if (destinationUri == null || metadata == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            val result = loadingDialog.withLoading {
                exportThemeBundleToUri(destinationUri, metadata)
            }
            val msgRes = if (result.isSuccess) {
                R.string.theme_bundle_export_success
            } else {
                R.string.theme_bundle_export_failed
            }
            Toast.makeText(context, context.appString(msgRes), Toast.LENGTH_SHORT).show()
        }
    }

    val importBundleDocumentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { sourceUri: Uri? ->
        sourceUri ?: return@rememberLauncherForActivityResult
        coroutineScope.launch {
            val result = loadingDialog.withLoading {
                prepareThemeBundleImport(sourceUri)
            }
            result.onSuccess { prepared ->
                preparedImportBundle?.let { previous -> discardPreparedThemeBundle(previous) }
                preparedImportBundle = prepared
            }.onFailure {
                Toast.makeText(
                    context,
                    context.appString(R.string.theme_bundle_import_prepare_failed),
                    Toast.LENGTH_LONG,
                ).show()
            }
        }
    }

    SettingsChooseDialog(
        show = showCropMethodDialog,
        title = appStringResource(R.string.background_crop_method_title),
        items = listOf(
            appStringResource(R.string.background_crop_method_in_app),
            appStringResource(R.string.background_crop_method_external),
            appStringResource(R.string.background_crop_method_original),
        ),
        selectedIndex = 0,
        onDismiss = {
            showCropMethodDialog = false
            pendingBackgroundImageUri = null
        },
        onSelectedIndexChange = { index ->
            pendingBackgroundImageUri?.let { sourceUri ->
                when (index) {
                    0 -> launchInAppCrop(sourceUri)
                    1 -> launchExternalCrop(sourceUri)
                    2 -> settingsViewModel.dispatch(SettingsUiAction.SetCustomBackground(sourceUri.toString()))
                }
            }
        },
    )

    if (showExportBundleDialog) {
        ThemeBundleExportDialog(
            onDismiss = { showExportBundleDialog = false },
            onExportViaFilePicker = { metadata ->
                showExportBundleDialog = false
                pendingExportMetadata = metadata
                exportBundleDocumentLauncher.launch(suggestThemeBundleFileName(metadata.name))
            },
            onExportToDownloads = { metadata ->
                showExportBundleDialog = false
                coroutineScope.launch {
                    val result = loadingDialog.withLoading {
                        exportThemeBundleToDownloads(metadata)
                    }
                    val msgRes = if (result.isSuccess) {
                        R.string.theme_bundle_export_downloads_success
                    } else {
                        R.string.theme_bundle_export_failed
                    }
                    Toast.makeText(context, context.appString(msgRes), Toast.LENGTH_LONG).show()
                }
            },
        )
    }

    preparedImportBundle?.let { bundle ->
        ThemeBundleImportDialog(
            prepared = bundle,
            onDismiss = {
                discardPreparedThemeBundle(bundle)
                preparedImportBundle = null
            },
            onApply = { selectedParts ->
                preparedImportBundle = null
                coroutineScope.launch {
                    val result = loadingDialog.withLoading {
                        applyThemeBundleImport(bundle, selectedParts)
                    }
                    if (result.isSuccess) {
                        settingsViewModel.dispatch(SettingsUiAction.Initialize)
                        Toast.makeText(
                            context,
                            context.appString(R.string.theme_bundle_import_success),
                            Toast.LENGTH_SHORT,
                        ).show()
                    } else {
                        Toast.makeText(
                            context,
                            context.appString(R.string.theme_bundle_import_failed),
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                }
            },
        )
    }

    // 各种设置对话框
    ThemeSettingsDialogs(
        state = settingsState,
        viewModel = settingsViewModel,
    )

    val navigator = LocalNavigator.current

    Scaffold(
        contentWindowInsets = adaptiveScaffoldWindowInsets(),
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            AppTopAppBar(
                title = {
                    Text(
                        text = appStringResource(R.string.theme_settings),
                    )
                },
                navigationIcon = {
                    AppBackButton(
                        onClick = {
                            navigator.pop()
                        },
                    )
                },
                scrollBehavior = scrollBehavior,
            )
        },
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .blurSource(),
        ) {
            item {
                Spacer(modifier = Modifier.height(paddingValues.calculateTopPadding()))
            }

            item {
                // 外观设置
                AppearanceSettings(
                    state = settingsState,
                    viewModel = settingsViewModel,
                    coroutineScope = coroutineScope,
                )
            }

            item {
                CustomBackgroundSection(
                    state = settingsState,
                    viewModel = settingsViewModel,
                    pickMediaLauncher = pickMediaLauncher,
                    coroutineScope = coroutineScope,
                )
            }

            item {
                // Predictive Back Settings
                SegmentedColumn(
                    title = appStringResource(R.string.predictive_back_settings),
                ) {
                    item {
                        PredictiveBackAnimationWidget(settingsState) { animation ->
                            settingsViewModel.dispatch(
                                SettingsUiAction.SetPredictiveBackAnimation(animation),
                            )
                        }
                    }
                    item(
                        visible = settingsState.predictiveBackAnimation == PredictiveBackAnimation.Scale,
                    ) {
                        PredictiveBackAnimationDirectionWidget(settingsState) { direction ->
                            settingsViewModel.dispatch(
                                SettingsUiAction.SetPredictiveBackExitDirection(direction),
                            )
                        }
                    }
                }
            }

            item {
                SegmentedColumn(
                    title = appStringResource(R.string.settings_pager_gesture_mode),
                ) {
                    item {
                        SettingsSwitchWidget(
                            icon = Icons.TwoTone.Swipe,
                            title = appStringResource(R.string.settings_enable_swipe_dismiss),
                            description = appStringResource(R.string.settings_enable_swipe_dismiss_summary),
                            checked = settingsState.enableSwipeDismiss,
                            onCheckedChange = { enabled ->
                                settingsViewModel.dispatch(
                                    SettingsUiAction.SetSwipeDismiss(enabled),
                                )
                            },
                        )
                    }
                    item {
                        SettingsChooseWidget(
                            icon = Icons.TwoTone.ViewCarousel,
                            title = appStringResource(R.string.settings_pager_gesture_mode),
                            items = listOf(
                                appStringResource(R.string.settings_pager_gesture_native),
                                appStringResource(R.string.settings_pager_gesture_cross_axis),
                                appStringResource(R.string.settings_pager_gesture_ios_like),
                            ),
                            selectedIndex = settingsState.pagerInterceptionMode.coerceIn(0, 2),
                            onSelectedIndexChange = { index ->
                                settingsViewModel.dispatch(
                                    SettingsUiAction.SetPagerInterceptionMode(index),
                                )
                            },
                        )
                    }
                }
            }

            item {
                // 自定义设置
                CustomizationSettings(
                    homeUiState = homeUiState,
                    homeViewModel = homeViewModel,
                    moduleUiState = moduleUiState,
                    moduleViewModel = moduleViewModel,
                    settingsUiState = settingsState,
                    settingsViewModel = settingsViewModel,
                    customStringsModifiedCount = customStringsState.totalOverrideCount,
                    onOpenHomeCustomization = { navigator.push(Route.HomeCustomization) },
                    onOpenCustomStrings = { navigator.push(Route.CustomStrings) },
                )
            }

            item {
                LocalThemeBundleSection(
                    onExportClick = { showExportBundleDialog = true },
                    onImportClick = {
                        importBundleDocumentLauncher.launch(
                            arrayOf(ThemeBundleRepository.BUNDLE_MIME_TYPE, "application/zip", "*/*"),
                        )
                    },
                    onResetAllClick = {
                        coroutineScope.launch {
                            val result = confirmDialog.awaitConfirm(
                                title = context.appString(R.string.theme_bundle_reset_confirm_title),
                                content = context.appString(R.string.theme_bundle_reset_confirm_message),
                                confirm = context.appString(R.string.confirm),
                                dismiss = context.appString(R.string.cancel),
                            )
                            if (result != ConfirmResult.Confirmed) return@launch
                            loadingDialog.withLoading {
                                settingsViewModel.dispatch(SettingsUiAction.ResetAllTheme)
                                resetHomeCustomization()
                                resetAllCustomStrings()
                            }
                            Toast.makeText(
                                context,
                                context.appString(R.string.theme_bundle_reset_done),
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    },
                )
            }

            item {
                // 系统导航栏padding计算
                Spacer(modifier = Modifier.height(paddingValues.calculateBottomPadding()))
            }
        }
    }
}

private fun PaletteStyle.displayName(): String = when (this) {
    PaletteStyle.TonalSpot -> "Tonal Spot"
    PaletteStyle.Neutral -> "Neutral"
    PaletteStyle.Vibrant -> "Vibrant"
    PaletteStyle.Expressive -> "Expressive"
    PaletteStyle.Rainbow -> "Rainbow"
    PaletteStyle.FruitSalad -> "Fruit Salad"
    PaletteStyle.Monochrome -> "Monochrome"
    PaletteStyle.Fidelity -> "Fidelity"
    PaletteStyle.Content -> "Content"
}

private fun ColorSpec.SpecVersion.displayName(): String = when (this) {
    ColorSpec.SpecVersion.SPEC_2021 -> "Spec 2021"
    ColorSpec.SpecVersion.SPEC_2025 -> "Spec 2025"
}

private fun Context.backgroundCropSize(): Pair<Int, Int> {
    val displayMetrics = resources.displayMetrics
    return displayMetrics.widthPixels to displayMetrics.heightPixels
}

private fun createBackgroundCropOutputUri(context: Context, prefix: String): Uri {
    val outputFile = File(context.cacheDir, "${prefix}_${System.currentTimeMillis()}.jpg").apply {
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

@Composable
fun PredictiveBackAnimationWidget(
    uiState: SettingsUiState,
    onSelect: (PredictiveBackAnimation) -> Unit,
) {
    SettingsChooseWidget(
        icon = Icons.TwoTone.Animation,
        title = appStringResource(R.string.predictive_back_animation),
        items = PredictiveBackAnimation.entries.map { appStringResource(it.resId) },
        selectedIndex = uiState.predictiveBackAnimation.ordinal,
        onSelectedIndexChange = { index ->
            PredictiveBackAnimation.entries.getOrNull(index)?.let(onSelect)
        },
    )
}

@Composable
fun PredictiveBackAnimationDirectionWidget(
    uiState: SettingsUiState,
    onSelect: (PredictiveBackExitDirection) -> Unit,
) {
    SettingsChooseWidget(
        icon = Icons.TwoTone.SwapHoriz,
        title = appStringResource(R.string.predictive_back_exit_direction),
        items = PredictiveBackExitDirection.entries.map { appStringResource(it.resId) },
        selectedIndex = uiState.predictiveBackExitDirection.ordinal,
        onSelectedIndexChange = { index ->
            PredictiveBackExitDirection.entries.getOrNull(index)?.let(onSelect)
        },
    )
}

@Composable
private fun AppearanceSettings(
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    coroutineScope: CoroutineScope,
) {
    val themeConfig: ThemeConfig = koinInject()
    val cardConfig: CardConfig = koinInject()
    val backgroundManager: BackgroundManager = koinInject()
    val paletteStyles = state.dynamicColorSpec.availablePaletteStyles()
    SegmentedColumn(title = appStringResource(R.string.appearance_settings)) {
        item {
            // 语言设置
            LanguageSetting(state = state, viewModel = viewModel)
        }

        item {
            // 主题模式
            SettingsChooseWidget(
                icon = Icons.TwoTone.DarkMode,
                title = appStringResource(R.string.theme_mode),
                items = state.themeOptions.map { appStringResource(it) },
                selectedIndex = state.themeMode,
                onSelectedIndexChange = { index ->
                    viewModel.dispatch(SettingsUiAction.SetThemeMode(index))
                },
            )
        }

        expandableItem(
            expanded = !state.useDynamicColor,
            topContent = {
                SettingsSwitchWidget(
                    icon = Icons.TwoTone.ColorLens,
                    title = appStringResource(R.string.dynamic_color_title),
                    description = appStringResource(R.string.dynamic_color_summary),
                    checked = state.useDynamicColor,
                    onCheckedChange = { enabled ->
                        viewModel.dispatch(SettingsUiAction.SetDynamicColor(enabled))
                    },
                )
            },
        ) {
            item(
                visible = !state.useDynamicColor,
                topPadding = 1.dp,
            ) {
                // 主题色选择
                ThemeColorSelection(viewModel = viewModel)
            }
        }

        item {
            SettingsChooseWidget(
                icon = Icons.TwoTone.Style,
                title = appStringResource(R.string.dynamic_palette_style),
                items = paletteStyles.map { it.displayName() },
                selectedIndex = paletteStyles.indexOf(state.dynamicPaletteStyle).coerceAtLeast(0),
                onSelectedIndexChange = { index ->
                    viewModel.dispatch(
                        SettingsUiAction.SetDynamicPaletteStyle(
                            paletteStyles.getOrElse(index) { PaletteStyle.TonalSpot },
                        ),
                    )
                },
            )
        }

        item {
            SettingsChooseWidget(
                icon = Icons.TwoTone.DesignServices,
                title = appStringResource(R.string.dynamic_color_spec),
                items = ColorSpec.SpecVersion.entries.map { it.displayName() },
                selectedIndex = ColorSpec.SpecVersion.entries.indexOf(state.dynamicColorSpec),
                onSelectedIndexChange = { index ->
                    viewModel.dispatch(
                        SettingsUiAction.SetDynamicColorSpec(
                            ColorSpec.SpecVersion.entries.getOrElse(index) {
                                ColorSpec.SpecVersion.SPEC_2021
                            },
                        ),
                    )
                },
            )
        }

        item(
            forceFlatBottom = true,
        ) {
            SettingsBaseWidget(
                icon = Icons.TwoTone.FormatSize,
                title = appStringResource(R.string.app_dpi_title),
                description = appStringResource(R.string.app_dpi_summary),
                onClick = {},
            ) {
                Text(
                    text = appStringResource(dpiFriendlyNameRes(state.tempDpi)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        item(
            topPadding = 1.dp,
            forceFlatTop = true,
        ) { shape ->
            Surface(
                modifier = Modifier
                    .clip(shape),
                color = if (themeConfig.isEnableBlurExp) {
                    Color.Transparent
                } else {
                    MaterialTheme.colorScheme.surfaceBright.copy(
                        alpha = cardConfig.cardAlpha,
                    )
                },
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    DpiSliderControls(
                        state = state,
                        viewModel = viewModel,
                        coroutineScope = coroutineScope,
                    )
                }
            }
        }

        item(visible = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            SettingsSwitchWidget(
                icon = Icons.TwoTone.BlurOn,
                title = appStringResource(id = R.string.settings_config_enable_blur),
                description = appStringResource(id = R.string.settings_config_enable_blur_summary),
                checked = themeConfig.isEnableBlur,
                onCheckedChange = { isChecked ->
                    backgroundManager.saveEnableBlur(isChecked)
                },
            )
        }

        item {
            // 刷写/输出界面卡片背景。启用自定义背景后强制开启，避免日志文字压在背景图上。
            SettingsSwitchWidget(
                icon = Icons.TwoTone.Wallpaper,
                title = appStringResource(id = R.string.settings_flash_card_background),
                description = appStringResource(id = R.string.settings_flash_card_background_summary),
                enabled = !state.isCustomBackgroundEnabled,
                checked = state.isCustomBackgroundEnabled || state.isFlashCardBackgroundEnabled,
                onCheckedChange = { isChecked ->
                    viewModel.dispatch(SettingsUiAction.SetFlashCardBackground(isChecked))
                },
            )
        }
    }
}

@Composable
private fun CustomBackgroundSection(
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    pickMediaLauncher: ManagedActivityResultLauncher<Array<String>, Uri?>,
    coroutineScope: CoroutineScope,
) {
    val context = LocalContext.current
    val themeConfig: ThemeConfig = koinInject()
    val backgroundManager: BackgroundManager = koinInject()
    SegmentedColumn(title = appStringResource(R.string.settings_custom_background)) {
        expandableItem(
            expanded = state.isCustomBackgroundEnabled,
            topContent = {
                CustomBackgroundSettings(
                    state = state,
                    themeConfig = themeConfig,
                    viewModel = viewModel,
                    pickMediaLauncher = pickMediaLauncher,
                )
            },
            bottomContent = {
                backgroundAdjustmentControls(
                    context = context,
                    state = state,
                    viewModel = viewModel,
                    coroutineScope = coroutineScope,
                    themeConfig = themeConfig,
                    backgroundManager = backgroundManager,
                    pickMediaLauncher = pickMediaLauncher,
                )
            },
        )

        item(visible = state.isCustomBackgroundEnabled) {
            SettingsSwitchWidget(
                icon = Icons.TwoTone.BlurOn,
                title = appStringResource(R.string.settings_enable_glass_top_app_bar),
                description = appStringResource(R.string.settings_enable_glass_top_app_bar_summary),
                descriptionColumnContent = {
                    Text(
                        text = appStringResource(R.string.settings_enable_glass_top_app_bar_warning),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.alpha(if (themeConfig.canEnableGlassTopAppBar) 1f else 0.38f),
                    )
                },
                enabled = themeConfig.canEnableGlassTopAppBar,
                checked = themeConfig.isGlassTopAppBarEnabled,
                onCheckedChange = backgroundManager::saveGlassTopAppBarEnabled,
            )
        }

        item(visible = themeConfig.isGlassTopAppBarEnabled) {
            val radius = themeConfig.topBarBlurRadius
            val radiusSliderValue by animateFloatAsState(
                targetValue = radius.toFloat(),
                label = "Progressive Blur Radius Slider Animation",
            )
            SettingsBaseWidget(
                icon = Icons.TwoTone.BlurOn,
                title = appStringResource(R.string.settings_top_bar_blur_radius),
                descriptionColumnContent = {
                    KeyPointSlider(
                        value = radiusSliderValue,
                        onValueChange = { backgroundManager.updateTopBarBlurRadius(it.roundToInt()) },
                        onValueChangeFinished = backgroundManager::saveTopBarBlurRadius,
                        valueRange = TopBarBlurRadiusRange.first.toFloat()..TopBarBlurRadiusRange.last.toFloat(),
                        keyPoints = listOf(15f, 30f, 45f),
                    )
                },
            ) {
                Box(contentAlignment = Alignment.CenterEnd) {
                    Text( // Reserve max label width so the slider does not jump as digits change
                        text = appStringResource(
                            R.string.settings_top_bar_blur_radius_value,
                            TopBarBlurRadiusRange.last,
                        ),
                        style = MaterialTheme.typography.labelMediumEmphasized,
                        modifier = Modifier.alpha(0f),
                    )
                    Text(
                        text = appStringResource(R.string.settings_top_bar_blur_radius_value, radius),
                        style = MaterialTheme.typography.labelMediumEmphasized,
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomizationSettings(
    homeUiState: HomeUiState,
    moduleUiState: ModuleUiState,
    settingsUiState: SettingsUiState,
    settingsViewModel: SettingsViewModel,
    homeViewModel: HomeViewModel,
    moduleViewModel: ModuleViewModel,
    customStringsModifiedCount: Int,
    onOpenHomeCustomization: () -> Unit,
    onOpenCustomStrings: () -> Unit,
) {
    SegmentedColumn(title = appStringResource(R.string.custom_settings)) {
        item {
            SettingsJumpPageWidget(
                icon = Icons.TwoTone.DashboardCustomize,
                title = appStringResource(R.string.theme_home_customization_title),
                description = appStringResource(R.string.theme_home_customization_summary),
                onClick = { onOpenHomeCustomization() },
            )
        }

        item {
            val stringsDescription = if (customStringsModifiedCount > 0) {
                appStringResource(R.string.custom_strings_modified_summary, customStringsModifiedCount)
            } else {
                appStringResource(R.string.custom_strings_summary)
            }
            SettingsJumpPageWidget(
                icon = Icons.TwoTone.TextFields,
                title = appStringResource(R.string.custom_strings_title),
                description = stringsDescription,
                onClick = { onOpenCustomStrings() },
            )
        }

        item {
            // 图标切换
            SettingsSwitchWidget(
                icon = Icons.TwoTone.Android,
                title = appStringResource(R.string.icon_switch_title),
                description = appStringResource(R.string.icon_switch_summary),
                checked = settingsUiState.useAltIcon,
                onCheckedChange = { enabled ->
                    settingsViewModel.dispatch(SettingsUiAction.SetAlternateIcon(enabled))
                },
            )
        }

        item {
            // 显示更多模块信息
            SettingsSwitchWidget(
                icon = Icons.TwoTone.Info,
                title = appStringResource(R.string.show_more_module_info),
                description = appStringResource(R.string.show_more_module_info_summary),
                checked = moduleUiState.showMoreModuleInfo,
                onCheckedChange = { enabled ->
                    moduleViewModel.dispatch(ModuleUiAction.SetShowMoreInfo(enabled))
                },
            )
        }

        item {
            // 使用内置Mono字体开关
            SettingsSwitchWidget(
                icon = Icons.TwoTone.FormatSize,
                title = appStringResource(R.string.settings_custom_monospace_font),
                description = appStringResource(R.string.settings_custom_monospace_font_summary),
                checked = settingsUiState.useBuiltinMonoFont,
                onCheckedChange = { settingsViewModel.handleBuiltinMonospaceFontChange(it) },
            )
        }

        item {
            // 简洁模式开关
            SettingsSwitchWidget(
                icon = Icons.TwoTone.Brush,
                title = appStringResource(R.string.simple_mode),
                description = appStringResource(R.string.simple_mode_summary),
                checked = homeUiState.isSimpleMode,
                onCheckedChange = { enabled ->
                    homeViewModel.dispatch(HomeUiAction.SetSimpleMode(enabled))
                },
            )
        }

        item {
            SettingsSwitchWidget(
                icon = Icons.TwoTone.Pin,
                title = appStringResource(R.string.navigation_bar_badge),
                description = appStringResource(R.string.navigation_bar_badge_summary),
                checked = homeUiState.showNavigationBarBadge,
                onCheckedChange = { enabled ->
                    homeViewModel.dispatch(HomeUiAction.SetNavigationBarBadge(enabled))
                },
            )
        }

        item {
            SettingsSwitchWidget(
                icon = Icons.TwoTone.Badge,
                title = appStringResource(R.string.home_card_icons),
                description = appStringResource(R.string.home_card_icons_summary),
                checked = homeUiState.showHomeCardIcons,
                onCheckedChange = { enabled ->
                    homeViewModel.dispatch(HomeUiAction.SetHomeCardIcons(enabled))
                },
            )
        }
    }
}

@Composable
private fun ThemeColorSelection(viewModel: SettingsViewModel) {
    val themeConfig: ThemeConfig = koinInject()
    SettingsBaseWidget(
        icon = Icons.TwoTone.Palette,
        title = appStringResource(R.string.theme_color),
        description = themeConfig.seedColor.toSeedColorHex(),
        onClick = {
            viewModel.dispatch(SettingsUiAction.SetThemeColorDialogVisible(true))
        },
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(Color(themeConfig.seedColor)),
        )
    }
}

private fun Int.toSeedColorHex(): String = "#%06X".format(Locale.US, this and 0x00FFFFFF)

@Composable
private fun DpiSliderControls(
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    coroutineScope: CoroutineScope,
) {
    val confirmDialog = rememberConfirmDialog()
    val dpiConfirmTitle = appStringResource(R.string.dpi_confirm_title)
    val dpiConfirmMessage =
        appStringResource(R.string.dpi_confirm_message, state.currentDpi, state.tempDpi)
    val confirmText = appStringResource(R.string.confirm)
    val cancelText = appStringResource(R.string.cancel)

    val sliderValue by animateFloatAsState(
        targetValue = state.tempDpi.toFloat(),
        label = "DPI Slider Animation",
    )

    KeyPointSlider(
        value = sliderValue,
        onValueChange = { newValue ->
            viewModel.dispatch(SettingsUiAction.SetTempDpi(newValue.toInt()))
        },
        modifier = Modifier.fillMaxWidth(),
        valueRange = 160f..600f,
        keyPoints = state.dpiPresets.map { (_, dpi) -> dpi.toFloat() },
    )

    // DPI 预设按钮行
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
    ) {
        state.dpiPresets.forEach { (nameResource, dpi) ->
            val isSelected = state.tempDpi == dpi
            val buttonColor = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceBright
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 2.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(buttonColor)
                    .clickable {
                        viewModel.dispatch(SettingsUiAction.SetTempDpi(dpi))
                    }
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = appStringResource(nameResource),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }

    Text(
        text = if (state.isDpiCustom) {
            "${appStringResource(R.string.dpi_size_custom)}: ${state.tempDpi}"
        } else {
            "${appStringResource(dpiFriendlyNameRes(state.tempDpi))}: ${state.tempDpi}"
        },
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.padding(top = 8.dp),
    )

    Button(
        onClick = {
            coroutineScope.launch {
                val confirmResult = confirmDialog.awaitConfirm(
                    title = dpiConfirmTitle,
                    content = dpiConfirmMessage,
                    confirm = confirmText,
                    dismiss = cancelText,
                )

                if (confirmResult != ConfirmResult.Confirmed) return@launch

                viewModel.dispatch(SettingsUiAction.ApplyDpi)
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        enabled = state.tempDpi != state.currentDpi,
    ) {
        Icon(
            Icons.TwoTone.Check,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(appStringResource(R.string.dpi_apply_settings))
    }
}

private val WALLPAPER_MIME_TYPES = arrayOf("image/*", "video/mp4", "video/webm")

@StringRes
private fun backgroundMediaTypeLabelRes(type: BackgroundMediaType): Int = when (type) {
    BackgroundMediaType.ANIMATED_IMAGE -> R.string.background_media_type_animated

    BackgroundMediaType.VIDEO -> R.string.background_media_type_video

    BackgroundMediaType.STATIC_IMAGE,
    BackgroundMediaType.NONE,
    -> R.string.background_media_type_static
}

@Composable
private fun CustomBackgroundSettings(
    state: SettingsUiState,
    themeConfig: ThemeConfig,
    viewModel: SettingsViewModel,
    pickMediaLauncher: ManagedActivityResultLauncher<Array<String>, Uri?>,
) {
    val descriptionText = if (state.isCustomBackgroundEnabled) {
        appStringResource(backgroundMediaTypeLabelRes(themeConfig.backgroundMediaType))
    } else {
        appStringResource(R.string.background_media_picker_summary)
    }

    SettingsSwitchWidget(
        icon = Icons.TwoTone.Wallpaper,
        title = appStringResource(id = R.string.settings_custom_background),
        description = descriptionText,
        checked = state.isCustomBackgroundEnabled,
        onCheckedChange = { isChecked ->
            if (isChecked) {
                pickMediaLauncher.launch(WALLPAPER_MIME_TYPES)
            } else {
                viewModel.dispatch(SettingsUiAction.RemoveCustomBackground)
            }
        },
    )
}

private fun SegmentedColumnScope.backgroundAdjustmentControls(
    context: Context,
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    coroutineScope: CoroutineScope,
    themeConfig: ThemeConfig,
    backgroundManager: BackgroundManager,
    pickMediaLauncher: ManagedActivityResultLauncher<Array<String>, Uri?>,
) {
    item(
        topPadding = 1.dp,
    ) {
        SettingsJumpPageWidget(
            icon = Icons.TwoTone.Wallpaper,
            title = appStringResource(R.string.background_change_media),
            description = appStringResource(R.string.background_media_picker_summary),
            onClick = { pickMediaLauncher.launch(WALLPAPER_MIME_TYPES) },
        )
    }

    item(
        topPadding = 1.dp,
    ) {
        AlphaSlider(
            state = state,
            viewModel = viewModel,
            coroutineScope = coroutineScope,
        )
    }

    item(
        visible = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
        topPadding = 1.dp,
    ) {
        WallpaperBlurSlider(
            themeConfig = themeConfig,
            backgroundManager = backgroundManager,
        )
    }

    item(
        topPadding = 1.dp,
    ) {
        SettingsChooseWidget(
            icon = Icons.TwoTone.Layers,
            title = appStringResource(R.string.settings_background_scrim_mode),
            items = listOf(
                appStringResource(R.string.settings_background_scrim_surface_tint),
                appStringResource(R.string.settings_background_scrim_black),
            ),
            selectedIndex = themeConfig.backgroundScrimMode.ordinal,
            onSelectedIndexChange = { index ->
                val mode = BackgroundScrimMode.entries.getOrElse(index) {
                    BackgroundScrimMode.SURFACE_TINT
                }
                backgroundManager.saveBackgroundScrimMode(mode)
            },
        )
    }

    item(
        topPadding = 1.dp,
    ) {
        SettingsSwitchWidget(
            icon = Icons.TwoTone.DarkMode,
            title = appStringResource(R.string.settings_background_dual_dim),
            description = appStringResource(R.string.settings_background_dual_dim_summary),
            checked = themeConfig.backgroundDualDimEnabled,
            onCheckedChange = backgroundManager::saveBackgroundDualDimEnabled,
        )
    }

    item(
        visible = !themeConfig.backgroundDualDimEnabled,
        topPadding = 1.dp,
    ) {
        DimSlider(
            state = state,
            viewModel = viewModel,
            coroutineScope = coroutineScope,
        )
    }

    item(
        visible = themeConfig.backgroundDualDimEnabled,
        topPadding = 1.dp,
    ) {
        DualDimSlider(
            icon = Icons.TwoTone.LightMode,
            title = appStringResource(R.string.settings_background_day_dim),
            value = themeConfig.backgroundDayDim,
            onValueChange = backgroundManager::saveBackgroundDayDim,
        )
    }

    item(
        visible = themeConfig.backgroundDualDimEnabled,
        topPadding = 1.dp,
    ) {
        DualDimSlider(
            icon = Icons.TwoTone.DarkMode,
            title = appStringResource(R.string.settings_background_night_dim),
            value = themeConfig.backgroundNightDim,
            onValueChange = backgroundManager::saveBackgroundNightDim,
        )
    }

    item(topPadding = 1.dp) {
        SettingsSwitchWidget(
            icon = Icons.TwoTone.Draw,
            title = appStringResource(id = R.string.settings_exp_draw_background_to_blur),
            description = appStringResource(id = R.string.settings_exp_draw_background_to_blur_description),
            isError = true,
            checked = themeConfig.isEnableBlurExp,
            onCheckedChange = { isChecked ->
                backgroundManager.saveEnableBlurExp(isChecked)
            },
        )
    }

    item(
        visible = themeConfig.isEnableBlurExp,
        topPadding = 1.dp,
    ) {
        BlurExpRadiusSlider(
            context = context,
            themeConfig = themeConfig,
            backgroundManager = backgroundManager,
        )
    }

    item(
        visible = state.useDynamicColor,
        topPadding = 1.dp,
    ) {
        SettingsSwitchWidget(
            icon = Icons.TwoTone.FormatColorFill,
            title = appStringResource(id = R.string.settings_config_use_custom_background_seed_color),
            description = appStringResource(id = R.string.settings_config_use_custom_background_seed_color_summary),
            checked = themeConfig.isUseBackgroundSeedColor,
            onCheckedChange = { isChecked ->
                backgroundManager.saveUseBackgroundSeedColor(isChecked)
            },
        )
    }

    item(
        visible = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
        topPadding = 1.dp,
    ) {
        SettingsSwitchWidget(
            icon = Icons.TwoTone.Contrast,
            title = appStringResource(id = R.string.settings_custom_enable_high_contrast),
            description = appStringResource(id = R.string.settings_custom_enable_high_contrast_summary),
            checked = themeConfig.isHighContrastMode,
            onCheckedChange = { isChecked ->
                backgroundManager.saveEnableHighContrastMode(isChecked)
            },
        )
    }
}

@Composable
private fun WallpaperBlurSlider(
    themeConfig: ThemeConfig,
    backgroundManager: BackgroundManager,
) {
    val blurDp = themeConfig.backgroundBlurDp
    val sliderValue by animateFloatAsState(
        targetValue = blurDp,
        label = "Wallpaper Blur Slider Animation",
    )
    SettingsBaseWidget(
        icon = Icons.TwoTone.BlurOn,
        title = appStringResource(R.string.settings_background_blur),
        descriptionColumnContent = {
            KeyPointSlider(
                value = sliderValue,
                onValueChange = { backgroundManager.saveBackgroundBlurDp(it) },
                valueRange = BackgroundBlurDpRange,
                keyPoints = listOf(0f, 8f, 16f, 25f),
            )
        },
    ) {
        Box(contentAlignment = Alignment.CenterEnd) {
            Text(
                text = appStringResource(R.string.settings_background_blur_value, 25),
                style = MaterialTheme.typography.labelMediumEmphasized,
                modifier = Modifier.alpha(0f),
            )
            Text(
                text = appStringResource(R.string.settings_background_blur_value, blurDp.roundToInt()),
                style = MaterialTheme.typography.labelMediumEmphasized,
            )
        }
    }
}

@Composable
private fun DualDimSlider(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    value: Float,
    onValueChange: (Float) -> Unit,
) {
    val sliderValue by animateFloatAsState(
        targetValue = value,
        label = "Dual Dim Slider Animation",
    )
    SettingsBaseWidget(
        icon = icon,
        title = title,
        descriptionColumnContent = {
            KeyPointSlider(
                value = sliderValue,
                onValueChange = onValueChange,
                valueRange = 0f..1f,
                keyPoints = listOf(0.25f, 0.5f, 0.75f),
            )
        },
    ) {
        Box(contentAlignment = Alignment.CenterEnd) {
            Text(
                text = "100%",
                style = MaterialTheme.typography.labelMediumEmphasized,
                modifier = Modifier.alpha(0f),
            )
            Text(
                text = "${(value * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelMediumEmphasized,
            )
        }
    }
}

@Composable
private fun BlurExpRadiusSlider(
    context: Context,
    themeConfig: ThemeConfig,
    backgroundManager: BackgroundManager,
) {
    val radius = themeConfig.blurExpRadius
    val sliderValue by animateFloatAsState(
        targetValue = radius,
        label = "Blur Exp Radius Slider Animation",
    )
    SettingsBaseWidget(
        icon = Icons.TwoTone.BlurOn,
        title = appStringResource(R.string.settings_blur_exp_radius),
        descriptionColumnContent = {
            KeyPointSlider(
                value = sliderValue,
                onValueChange = { backgroundManager.updateBlurExpRadius(it) },
                onValueChangeFinished = { backgroundManager.saveBlurExpRadius(context) },
                valueRange = BlurExpRadiusRange,
                keyPoints = listOf(25f, 45f),
            )
        },
    ) {
        Box(contentAlignment = Alignment.CenterEnd) {
            Text(
                text = appStringResource(R.string.settings_top_bar_blur_radius_value, 60),
                style = MaterialTheme.typography.labelMediumEmphasized,
                modifier = Modifier.alpha(0f),
            )
            Text(
                text = appStringResource(R.string.settings_top_bar_blur_radius_value, radius.roundToInt()),
                style = MaterialTheme.typography.labelMediumEmphasized,
            )
        }
    }
}

@Composable
private fun LocalThemeBundleSection(
    onExportClick: () -> Unit,
    onImportClick: () -> Unit,
    onResetAllClick: () -> Unit,
) {
    SegmentedColumn(title = appStringResource(R.string.theme_bundle_section_title)) {
        item {
            SettingsJumpPageWidget(
                icon = Icons.TwoTone.Upload,
                title = appStringResource(R.string.theme_bundle_export_title),
                description = appStringResource(R.string.theme_bundle_export_summary),
                onClick = { onExportClick() },
            )
        }

        item {
            SettingsJumpPageWidget(
                icon = Icons.TwoTone.Download,
                title = appStringResource(R.string.theme_bundle_import_title),
                description = appStringResource(R.string.theme_bundle_import_summary),
                onClick = { onImportClick() },
            )
        }

        item {
            SettingsBaseWidget(
                icon = Icons.TwoTone.RestartAlt,
                iconColor = MaterialTheme.colorScheme.error,
                title = appStringResource(R.string.theme_bundle_reset_all_title),
                description = appStringResource(R.string.theme_bundle_reset_all_summary),
                isError = true,
                onClick = { onResetAllClick() },
            )
        }
    }
}

@StringRes
private fun themeBundlePartLabelRes(part: ThemeBundlePart): Int = when (part) {
    ThemeBundlePart.COLORS_AND_STYLE -> R.string.theme_bundle_part_colors
    ThemeBundlePart.WALLPAPER -> R.string.theme_bundle_part_wallpaper
    ThemeBundlePart.HOME_BANNER_AND_LAYOUT -> R.string.theme_bundle_part_home
    ThemeBundlePart.CUSTOM_STRINGS -> R.string.theme_bundle_part_strings
}

@Composable
private fun ThemeBundleExportDialog(
    onDismiss: () -> Unit,
    onExportViaFilePicker: (ThemeBundleExportMetadata) -> Unit,
    onExportToDownloads: (ThemeBundleExportMetadata) -> Unit,
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf("UranXSU Theme") }
    var author by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedParts by remember { mutableStateOf(ThemeBundlePart.entries.toSet()) }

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

    fun buildMetadataOrWarn(): ThemeBundleExportMetadata? {
        if (selectedParts.isEmpty()) {
            Toast.makeText(
                context,
                context.appString(R.string.theme_bundle_select_at_least_one),
                Toast.LENGTH_SHORT,
            ).show()
            return null
        }
        return ThemeBundleExportMetadata(
            name = name.trim().ifEmpty { "UranXSU Theme" },
            author = author.trim(),
            description = description.trim(),
            includedParts = selectedParts,
        )
    }

    CouiDialog(
        visible = true,
        onDismissRequest = onDismiss,
        title = appStringResource(R.string.theme_bundle_export_dialog_title),
        confirmAction = CouiDialogAction(
            text = appStringResource(R.string.theme_bundle_export_choose_file),
            onClick = { buildMetadataOrWarn()?.let(onExportViaFilePicker) },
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
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(appStringResource(R.string.theme_bundle_name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = author,
                    onValueChange = { author = it },
                    label = { Text(appStringResource(R.string.theme_bundle_author_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(appStringResource(R.string.theme_bundle_description_label)) },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = appStringResource(R.string.theme_bundle_parts_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = CouiTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
                ThemeBundlePart.entries.forEach { part ->
                    val checked = part in selectedParts
                    SettingsBaseWidget(
                        title = appStringResource(themeBundlePartLabelRes(part)),
                        isOnBackground = false,
                        selected = checked,
                        leadingContent = { CouiCheckbox(checked = checked) },
                        onClick = {
                            selectedParts = if (checked) selectedParts - part else selectedParts + part
                        },
                    )
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ManagerActionButton(
                        onClick = { buildMetadataOrWarn()?.let(onExportToDownloads) },
                        style = CouiButtonStyle.Secondary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.TwoTone.Archive,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(appStringResource(R.string.theme_bundle_export_to_downloads))
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeBundleImportDialog(
    prepared: PreparedThemeBundle,
    onDismiss: () -> Unit,
    onApply: (Set<ThemeBundlePart>) -> Unit,
) {
    val context = LocalContext.current
    var selectedParts by remember(prepared) { mutableStateOf(prepared.availableParts) }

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
        title = appStringResource(R.string.theme_bundle_import_dialog_title),
        confirmAction = CouiDialogAction(
            text = appStringResource(R.string.theme_bundle_import_apply),
            onClick = {
                if (selectedParts.isEmpty()) {
                    Toast.makeText(
                        context,
                        context.appString(R.string.theme_bundle_select_at_least_one),
                        Toast.LENGTH_SHORT,
                    ).show()
                } else {
                    onApply(selectedParts)
                }
            },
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
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                prepared.previewImagePath?.let { path ->
                    val previewFile = remember(path) { File(path).takeIf { it.isFile } }
                    if (previewFile != null) {
                        AsyncImage(
                            model = previewFile,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(128.dp)
                                .clip(RoundedCornerShape(14.dp)),
                        )
                    }
                }
                Text(
                    text = prepared.manifest.name.ifBlank { "UranXSU Theme" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = CouiTheme.colorScheme.onSurface,
                )
                if (prepared.manifest.author.isNotBlank()) {
                    Text(
                        text = appStringResource(
                            R.string.theme_bundle_import_author_prefix,
                            prepared.manifest.author,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = CouiTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (prepared.manifest.description.isNotBlank()) {
                    Text(
                        text = prepared.manifest.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = CouiTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (prepared.warnings.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f))
                            .padding(10.dp),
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
                                text = appStringResource(R.string.theme_bundle_import_warnings_title),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                        prepared.warnings.forEach { warning ->
                            Text(
                                text = "• $warning",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                }
                Text(
                    text = appStringResource(R.string.theme_bundle_parts_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = CouiTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
                ThemeBundlePart.entries
                    .filter { it in prepared.availableParts }
                    .forEach { part ->
                        val checked = part in selectedParts
                        SettingsBaseWidget(
                            title = appStringResource(themeBundlePartLabelRes(part)),
                            isOnBackground = false,
                            selected = checked,
                            leadingContent = { CouiCheckbox(checked = checked) },
                            onClick = {
                                selectedParts = if (checked) selectedParts - part else selectedParts + part
                            },
                        )
                    }
            }
        }
    }
}

@Composable
private fun AlphaSlider(
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    coroutineScope: CoroutineScope,
) {
    SettingsBaseWidget(
        icon = Icons.TwoTone.Opacity,
        title = appStringResource(R.string.settings_card_alpha),
        descriptionColumnContent = {
            val alphaSliderValue by animateFloatAsState(
                targetValue = state.cardAlpha,
                label = "Alpha Slider Animation",
            )

            KeyPointSlider(
                value = alphaSliderValue,
                onValueChange = { newValue ->
                    viewModel.dispatch(SettingsUiAction.SetCardAlpha(newValue))
                },
                onValueChangeFinished = {
                    coroutineScope.launch(Dispatchers.IO) {
                        viewModel.dispatch(SettingsUiAction.SaveCardConfig)
                    }
                },
                valueRange = 0f..1f,
                keyPoints = listOf(0.25f, 0.5f, 0.75f),
            )
        },
    ) {
        Box(contentAlignment = Alignment.CenterEnd) {
            Text( // Some stupid way to solve measure problem
                text = "100%",
                style = MaterialTheme.typography.labelMediumEmphasized,
                modifier = Modifier.alpha(0f),
            )
            Text(
                text = "${(state.cardAlpha * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelMediumEmphasized,
            )
        }
    }
}

@Composable
private fun DimSlider(
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    coroutineScope: CoroutineScope,
) {
    SettingsBaseWidget(
        icon = Icons.TwoTone.LightMode,
        title = appStringResource(R.string.settings_background_dim),
        descriptionColumnContent = {
            val dimSliderValue by animateFloatAsState(
                targetValue = state.backgroundDim,
                label = "Dim Slider Animation",
            )

            KeyPointSlider(
                value = dimSliderValue,
                onValueChange = { newValue ->
                    viewModel.dispatch(SettingsUiAction.SetBackgroundDim(newValue))
                },
                onValueChangeFinished = {
                    coroutineScope.launch(Dispatchers.IO) {
                        viewModel.dispatch(SettingsUiAction.SaveCardConfig)
                    }
                },
                valueRange = 0f..1f,
                keyPoints = listOf(0.25f, 0.5f, 0.75f),
            )
        },
    ) {
        Box(contentAlignment = Alignment.CenterEnd) {
            Text( // Some stupid way to solve measure problem
                text = "100%",
                style = MaterialTheme.typography.labelMediumEmphasized,
                modifier = Modifier.alpha(0f),
            )

            Text(
                text = "${(state.backgroundDim * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelMediumEmphasized,
            )
        }
    }
}

@Composable
private fun LanguageSetting(state: SettingsUiState, viewModel: SettingsViewModel) {
    val language = appStringResource(id = R.string.settings_language)
    val languageSystemDefault = appStringResource(R.string.language_system_default)

    // Compute display name based on current app locale
    val currentLanguageDisplay = remember(state.currentAppLocale) {
        val locale = state.currentAppLocale
        if (locale != null) {
            locale.getDisplayName(locale)
        } else {
            languageSystemDefault
        }
    }

    SettingsJumpPageWidget(
        icon = Icons.TwoTone.Translate,
        title = language,
        description = currentLanguageDisplay,
        onClick = {
            viewModel.dispatch(SettingsUiAction.SetLanguageDialogVisible(true))
        },
    )

    // Language Selection Dialog
    if (state.showLanguageDialog) {
        LanguageSelectionDialog(
            currentLocale = state.currentAppLocale?.let { locale ->
                if (locale.country.isEmpty()) locale.language else "${locale.language}_${locale.country}"
            } ?: "system",
            onLanguageSelected = { localeTag ->
                // Update local state immediately
                viewModel.dispatch(SettingsUiAction.SetLanguage(localeTag))
                // Apply locale change immediately for Android < 13
                viewModel.dispatch(SettingsUiAction.RestartActivity)
            },
            onDismiss = {
                viewModel.dispatch(SettingsUiAction.SetLanguageDialogVisible(false))
            },
        )
    }
}
