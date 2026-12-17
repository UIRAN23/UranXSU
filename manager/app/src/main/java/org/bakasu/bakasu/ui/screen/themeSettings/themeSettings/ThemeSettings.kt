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
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.Android
import androidx.compose.material.icons.twotone.Animation
import androidx.compose.material.icons.twotone.Badge
import androidx.compose.material.icons.twotone.BlurOn
import androidx.compose.material.icons.twotone.Brush
import androidx.compose.material.icons.twotone.Check
import androidx.compose.material.icons.twotone.ChevronRight
import androidx.compose.material.icons.twotone.ColorLens
import androidx.compose.material.icons.twotone.Contrast
import androidx.compose.material.icons.twotone.DarkMode
import androidx.compose.material.icons.twotone.DashboardCustomize
import androidx.compose.material.icons.twotone.DesignServices
import androidx.compose.material.icons.twotone.Dock
import androidx.compose.material.icons.twotone.Draw
import androidx.compose.material.icons.twotone.FileOpen
import androidx.compose.material.icons.twotone.FormatColorFill
import androidx.compose.material.icons.twotone.FormatSize
import androidx.compose.material.icons.twotone.Info
import androidx.compose.material.icons.twotone.LightMode
import androidx.compose.material.icons.twotone.Opacity
import androidx.compose.material.icons.twotone.Palette
import androidx.compose.material.icons.twotone.Pin
import androidx.compose.material.icons.twotone.PlayArrow
import androidx.compose.material.icons.twotone.Save
import androidx.compose.material.icons.twotone.Style
import androidx.compose.material.icons.twotone.SwapHoriz
import androidx.compose.material.icons.twotone.Swipe
import androidx.compose.material.icons.twotone.TextFields
import androidx.compose.material.icons.twotone.Translate
import androidx.compose.material.icons.twotone.Tune
import androidx.compose.material.icons.twotone.ViewCarousel
import androidx.compose.material.icons.twotone.Wallpaper
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.button.CouiButtonDefaults
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.dialog.Dialog as CouiDialog
import com.itos.coui.menu.rememberCouiWindowBackdrop
import com.itos.coui.textfield.UnderlinedTextField
import com.itos.coui.theme.CouiTheme
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamiccolor.ColorSpec
import com.yalantis.ucrop.UCrop
import java.io.File
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.bakasu.bakasu.R
import org.bakasu.bakasu.data.customization.CustomizationRepository
import org.bakasu.bakasu.data.customization.CustomizationState
import org.bakasu.bakasu.data.customization.LocalThemeMetadata
import org.bakasu.bakasu.data.customization.ThemePackageRepository
import org.bakasu.bakasu.domain.model.availablePaletteStyles
import org.bakasu.bakasu.ui.component.ConfirmResult
import org.bakasu.bakasu.ui.component.KeyPointSlider
import org.bakasu.bakasu.ui.component.coui.CouiSegmentedColumn
import org.bakasu.bakasu.ui.component.coui.CouiSegmentedColumnScope
import org.bakasu.bakasu.ui.component.coui.CouiSegmentedDropdownItem
import org.bakasu.bakasu.ui.component.coui.CouiSegmentedListItem
import org.bakasu.bakasu.ui.component.coui.CouiSegmentedRadioItem
import org.bakasu.bakasu.ui.component.coui.CouiSegmentedSwitchItem
import org.bakasu.bakasu.ui.component.coui.ExpressiveScaffold
import org.bakasu.bakasu.ui.component.coui.ManagerActionButton
import org.bakasu.bakasu.ui.component.coui.ManagerLargeTopAppBar
import org.bakasu.bakasu.ui.component.coui.rememberManagerOverscrollEffect
import org.bakasu.bakasu.ui.component.coui.rememberManagerTopBarScrollBehavior
import org.bakasu.bakasu.ui.component.rememberConfirmDialog
import org.bakasu.bakasu.ui.component.settings.AppBackButton
import org.bakasu.bakasu.ui.navigation.LocalNavigator
import org.bakasu.bakasu.ui.navigation.Route
import org.bakasu.bakasu.ui.screen.themeSettings.component.LanguageSelectionDialog
import org.bakasu.bakasu.ui.screen.themeSettings.component.ThemeSettingsDialogs
import org.bakasu.bakasu.ui.screen.themeSettings.crop.BackgroundCropActivity
import org.bakasu.bakasu.ui.theme.BackgroundManager
import org.bakasu.bakasu.ui.theme.BottomBarStyle
import org.bakasu.bakasu.ui.theme.ScreenEdgePadding
import org.bakasu.bakasu.ui.theme.ThemeConfig
import org.bakasu.bakasu.ui.theme.TopBarBlurRadiusRange
import org.bakasu.bakasu.ui.util.appString
import org.bakasu.bakasu.ui.util.appStringResource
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
    "LocalContextGetResourceValueCall",
    "LocalContextResourcesRead",
    "ObsoleteSdkInt",
)
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ThemeSettingsScreen(
    settingsViewModel: SettingsViewModel,
) {
    val scrollBehavior = rememberManagerTopBarScrollBehavior()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()

    val homeViewModel = koinViewModel<HomeViewModel>()
    val homeUiState by homeViewModel.uiState.collectAsStateWithLifecycle()

    val moduleViewModel = koinViewModel<ModuleViewModel>()
    val moduleUiState by moduleViewModel.uiState.collectAsStateWithLifecycle()

    val customizationRepo: CustomizationRepository = koinInject()
    val themePackageRepo: ThemePackageRepository = koinInject()
    val backgroundManager: BackgroundManager = koinInject()
    val customization by customizationRepo.state.collectAsStateWithLifecycle()

    var pendingBackgroundImageUri by remember { mutableStateOf<Uri?>(null) }
    var pendingExternalCropOutputUri by remember { mutableStateOf<Uri?>(null) }
    var showCropMethodDialog by remember { mutableStateOf(false) }
    var showExportThemeDialog by remember { mutableStateOf(false) }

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

    val pickImageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent(),
    ) { uri: Uri? ->
        uri?.let {
            val mime = context.contentResolver.getType(it)?.lowercase().orEmpty()
            if ("gif" in mime || "webp" in mime) {
                settingsViewModel.dispatch(SettingsUiAction.SetCustomBackground(it.toString()))
            } else {
                pendingBackgroundImageUri = it
                showCropMethodDialog = true
            }
        }
    }

    val pickVideoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent(),
    ) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        coroutineScope.launch {
            val ok = customizationRepo.saveBackgroundVideo(uri)
            Toast.makeText(
                context,
                context.appString(if (ok) R.string.theme_video_applied else R.string.customization_media_failed),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    val importThemeLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        coroutineScope.launch {
            themePackageRepo.importFromUri(uri).onSuccess { meta ->
                backgroundManager.loadCustomBackground()
                settingsViewModel.dispatch(SettingsUiAction.Initialize)
                Toast.makeText(
                    context,
                    context.appString(R.string.theme_import_success, meta.name),
                    Toast.LENGTH_SHORT,
                ).show()
            }.onFailure { err ->
                Toast.makeText(
                    context,
                    err.message ?: context.appString(R.string.theme_import_failed),
                    Toast.LENGTH_LONG,
                ).show()
            }
        }
    }

    if (showCropMethodDialog) {
        CropMethodCouiDialog(
            onDismiss = {
                showCropMethodDialog = false
                pendingBackgroundImageUri = null
            },
            onSelect = { index ->
                val src = pendingBackgroundImageUri
                showCropMethodDialog = false
                pendingBackgroundImageUri = null
                if (src != null) {
                    when (index) {
                        0 -> launchInAppCrop(src)
                        1 -> launchExternalCrop(src)
                    }
                }
            },
        )
    }

    ThemeSettingsDialogs(
        state = settingsState,
        viewModel = settingsViewModel,
    )

    val navigator = LocalNavigator.current
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    ExpressiveScaffold(
        topBar = {
            ManagerLargeTopAppBar(
                title = appStringResource(R.string.theme_settings),
                navigationIcon = {
                    AppBackButton(onClick = { navigator.pop() })
                },
                scrollBehavior = scrollBehavior,
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        topBarScrollBehavior = scrollBehavior,
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            overscrollEffect = rememberManagerOverscrollEffect(),
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding(),
                start = ScreenEdgePadding,
                end = ScreenEdgePadding,
                bottom = navBarBottom + 24.dp,
            ),
        ) {
            item(key = "appearance") {
                AppearanceSettings(
                    state = settingsState,
                    viewModel = settingsViewModel,
                    customization = customization,
                    customizationRepo = customizationRepo,
                    coroutineScope = coroutineScope,
                )
            }

            item(key = "background") {
                CustomBackgroundSection(
                    state = settingsState,
                    viewModel = settingsViewModel,
                    customization = customization,
                    customizationRepo = customizationRepo,
                    pickImageLauncher = pickImageLauncher,
                    pickVideoLauncher = pickVideoLauncher,
                    coroutineScope = coroutineScope,
                )
            }

            item(key = "theme_packages") {
                LocalThemePackagesSection(
                    onExportClick = { showExportThemeDialog = true },
                    onImportClick = { importThemeLauncher.launch(arrayOf("*/*")) },
                )
            }

            item(key = "predictive_back") {
                CouiSegmentedColumn(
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

            item(key = "pager_gestures") {
                CouiSegmentedColumn(
                    title = appStringResource(R.string.settings_pager_gesture_mode),
                ) {
                    item {
                        CouiSegmentedSwitchItem(
                            icon = Icons.TwoTone.Swipe,
                            title = appStringResource(R.string.settings_enable_swipe_dismiss),
                            summary = appStringResource(R.string.settings_enable_swipe_dismiss_summary),
                            checked = settingsState.enableSwipeDismiss,
                            onCheckedChange = { enabled ->
                                settingsViewModel.dispatch(
                                    SettingsUiAction.SetSwipeDismiss(enabled),
                                )
                            },
                        )
                    }
                    item {
                        CouiSegmentedDropdownItem(
                            icon = Icons.TwoTone.ViewCarousel,
                            title = appStringResource(R.string.settings_pager_gesture_mode),
                            items = listOf(
                                appStringResource(R.string.settings_pager_gesture_native),
                                appStringResource(R.string.settings_pager_gesture_cross_axis),
                                appStringResource(R.string.settings_pager_gesture_ios_like),
                            ),
                            selectedIndex = settingsState.pagerInterceptionMode.coerceIn(0, 2),
                            onItemSelected = { index ->
                                settingsViewModel.dispatch(
                                    SettingsUiAction.SetPagerInterceptionMode(index),
                                )
                            },
                        )
                    }
                }
            }

            item(key = "customization") {
                CustomizationSettings(
                    homeUiState = homeUiState,
                    homeViewModel = homeViewModel,
                    moduleUiState = moduleUiState,
                    moduleViewModel = moduleViewModel,
                    settingsUiState = settingsState,
                    settingsViewModel = settingsViewModel,
                    onOpenHomeCustomization = { navigator.push(Route.HomeCustomization) },
                    onOpenCustomStrings = { navigator.push(Route.CustomStrings) },
                )
            }
        }
    }

    if (showExportThemeDialog) {
        LocalThemeExportDialog(
            onDismiss = { showExportThemeDialog = false },
            onExport = { metadata ->
                showExportThemeDialog = false
                coroutineScope.launch {
                    themePackageRepo.exportThemeToDownloads(metadata).onSuccess {
                        Toast.makeText(
                            context,
                            context.appString(R.string.theme_export_success),
                            Toast.LENGTH_LONG,
                        ).show()
                    }.onFailure { err ->
                        Toast.makeText(
                            context,
                            err.message ?: context.appString(R.string.operation_failed),
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                }
            },
        )
    }
}

@Composable
private fun CropMethodCouiDialog(
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit,
) {
    var selected by remember { mutableStateOf(0) }
    val backdrop = rememberCouiWindowBackdrop()
    CouiDialog(
        visible = true,
        onDismissRequest = onDismiss,
        title = appStringResource(R.string.background_crop_method_title),
        confirmAction = CouiDialogAction(
            text = appStringResource(android.R.string.ok),
            onClick = { onSelect(selected) },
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
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            CouiSegmentedRadioItem(
                title = appStringResource(R.string.background_crop_method_in_app),
                selected = selected == 0,
                onClick = { selected = 0 },
            )
            CouiSegmentedRadioItem(
                title = appStringResource(R.string.background_crop_method_external),
                selected = selected == 1,
                onClick = { selected = 1 },
            )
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
    val outputDir = File(context.cacheDir, "background_crop").apply { mkdirs() }
    val outputFile = File(outputDir, "${prefix}_${System.currentTimeMillis()}.png")
    return FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        outputFile,
    )
}

@Composable
fun PredictiveBackAnimationWidget(
    settingsState: SettingsUiState,
    onSelect: (PredictiveBackAnimation) -> Unit,
) {
    CouiSegmentedDropdownItem(
        icon = Icons.TwoTone.Animation,
        title = appStringResource(R.string.predictive_back_animation),
        items = PredictiveBackAnimation.entries.map { appStringResource(it.resId) },
        selectedIndex = settingsState.predictiveBackAnimation.ordinal,
        onItemSelected = { index ->
            PredictiveBackAnimation.entries.getOrNull(index)?.let(onSelect)
        },
    )
}

@Composable
fun PredictiveBackAnimationDirectionWidget(
    settingsState: SettingsUiState,
    onSelect: (PredictiveBackExitDirection) -> Unit,
) {
    CouiSegmentedDropdownItem(
        icon = Icons.TwoTone.SwapHoriz,
        title = appStringResource(R.string.predictive_back_exit_direction),
        items = PredictiveBackExitDirection.entries.map { appStringResource(it.resId) },
        selectedIndex = settingsState.predictiveBackExitDirection.ordinal,
        onItemSelected = { index ->
            PredictiveBackExitDirection.entries.getOrNull(index)?.let(onSelect)
        },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AppearanceSettings(
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    customization: CustomizationState,
    customizationRepo: CustomizationRepository,
    coroutineScope: CoroutineScope,
) {
    val themeConfig: ThemeConfig = koinInject()
    val backgroundManager: BackgroundManager = koinInject()
    val configuration = LocalConfiguration.current
    val isPortrait = configuration.screenWidthDp < configuration.screenHeightDp
    val paletteStyles = state.dynamicColorSpec.availablePaletteStyles()

    CouiSegmentedColumn(title = appStringResource(R.string.appearance_settings)) {
        item {
            LanguageSetting(state, viewModel)
        }

        item {
            val modeItems = listOf(
                appStringResource(R.string.theme_mode_system),
                appStringResource(R.string.theme_mode_light),
                appStringResource(R.string.theme_mode_dark),
            )
            CouiSegmentedDropdownItem(
                icon = Icons.TwoTone.DarkMode,
                title = appStringResource(R.string.theme_mode),
                summary = appStringResource(R.string.theme_mode_summary),
                items = modeItems,
                selectedIndex = state.currentThemeMode,
                onItemSelected = { index ->
                    viewModel.dispatch(SettingsUiAction.SetThemeMode(index))
                },
            )
        }

        item(visible = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            CouiSegmentedSwitchItem(
                icon = Icons.TwoTone.ColorLens,
                title = appStringResource(R.string.dynamic_color_title),
                summary = appStringResource(R.string.dynamic_color_summary),
                checked = state.useDynamicColor,
                onCheckedChange = { enabled ->
                    viewModel.dispatch(SettingsUiAction.SetDynamicColor(enabled))
                },
            )
        }

        item(visible = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || !state.useDynamicColor) {
            ThemeColorSelection(viewModel)
        }

        item {
            CouiSegmentedDropdownItem(
                icon = Icons.TwoTone.Style,
                title = appStringResource(R.string.theme_palette_style),
                items = paletteStyles.map { it.displayName() },
                selectedIndex = paletteStyles.indexOf(state.dynamicPaletteStyle).coerceAtLeast(0),
                onItemSelected = { index ->
                    viewModel.dispatch(
                        SettingsUiAction.SetDynamicPaletteStyle(
                            paletteStyles.getOrElse(index) { PaletteStyle.TonalSpot },
                        ),
                    )
                },
            )
        }

        item {
            CouiSegmentedDropdownItem(
                icon = Icons.TwoTone.Tune,
                title = appStringResource(R.string.theme_color_spec),
                items = ColorSpec.SpecVersion.entries.map { it.displayName() },
                selectedIndex = ColorSpec.SpecVersion.entries.indexOf(state.dynamicColorSpec),
                onItemSelected = { index ->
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

        item {
            CouiSegmentedListItem(
                leadingContent = { Icon(Icons.TwoTone.DesignServices, contentDescription = null) },
                headlineContent = { Text(appStringResource(R.string.app_dpi_adjustment)) },
                supportingContent = {
                    Column(modifier = Modifier.padding(top = 6.dp)) {
                        Text(
                            text = "${appStringResource(R.string.current_dpi)}: ${state.currentDpi}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        DpiSliderControls(
                            state = state,
                            viewModel = viewModel,
                            coroutineScope = coroutineScope,
                        )
                    }
                },
            )
        }

        item(visible = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            CouiSegmentedSwitchItem(
                icon = Icons.TwoTone.BlurOn,
                title = appStringResource(R.string.settings_config_enable_blur),
                summary = appStringResource(R.string.settings_config_enable_blur_summary),
                checked = themeConfig.isEnableBlur,
                onCheckedChange = { isChecked ->
                    backgroundManager.saveEnableBlur(isChecked)
                    if (!isChecked) {
                        backgroundManager.saveEnableBlurExp(false)
                    }
                },
            )
        }

        // BakaSU experimental real-time blur under COUI surfaces: works both with & without custom wallpaper!
        item(visible = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && themeConfig.isEnableBlur) {
            CouiSegmentedSwitchItem(
                icon = Icons.TwoTone.Draw,
                title = appStringResource(R.string.settings_exp_draw_background_to_blur),
                summary = appStringResource(R.string.settings_exp_draw_background_to_blur_description),
                checked = themeConfig.isEnableBlurExp,
                onCheckedChange = { isChecked ->
                    backgroundManager.saveEnableBlurExp(isChecked)
                },
            )
        }

        item(visible = isPortrait) {
            CouiSegmentedSwitchItem(
                icon = Icons.TwoTone.Dock,
                title = appStringResource(R.string.enable_floating_bottom_bar),
                summary = appStringResource(R.string.enable_floating_bottom_bar_summary),
                checked = themeConfig.bottomBarStyle == BottomBarStyle.FLOATING,
                onCheckedChange = { enabled ->
                    val style = if (enabled) BottomBarStyle.FLOATING else BottomBarStyle.MATERIAL3_EXPRESSIVE
                    backgroundManager.saveBottomBarStyle(style)
                },
            )
        }

        item {
            CouiSegmentedSwitchItem(
                icon = Icons.TwoTone.Brush,
                title = appStringResource(R.string.settings_show_nav_labels),
                summary = appStringResource(R.string.settings_show_nav_labels_summary),
                checked = customization.showNavBarLabels,
                onCheckedChange = customizationRepo::setShowNavBarLabels,
            )
        }

        item {
            CouiSegmentedSwitchItem(
                icon = Icons.TwoTone.Wallpaper,
                title = appStringResource(R.string.settings_flash_card_background),
                summary = appStringResource(R.string.settings_flash_card_background_summary),
                enabled = !state.isCustomBackgroundEnabled,
                checked = state.isCustomBackgroundEnabled || state.isFlashCardBackgroundEnabled,
                onCheckedChange = { isChecked ->
                    viewModel.dispatch(SettingsUiAction.SetFlashCardBackground(isChecked))
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CustomBackgroundSection(
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    customization: CustomizationState,
    customizationRepo: CustomizationRepository,
    pickImageLauncher: ManagedActivityResultLauncher<String, Uri?>,
    pickVideoLauncher: ManagedActivityResultLauncher<String, Uri?>,
    coroutineScope: CoroutineScope,
) {
    val themeConfig: ThemeConfig = koinInject()
    val backgroundManager: BackgroundManager = koinInject()
    val hasMediaFiltersVisible = state.isCustomBackgroundEnabled || customization.backgroundVideoEnabled
    val showCardOpacityControls = hasMediaFiltersVisible || themeConfig.isEnableBlurExp

    CouiSegmentedColumn(title = appStringResource(R.string.settings_custom_background)) {
        item {
            CustomBackgroundSettings(
                state = state,
                viewModel = viewModel,
                pickImageLauncher = pickImageLauncher,
            )
        }

        if (showCardOpacityControls) {
            backgroundAdjustmentControls(
                state = state,
                viewModel = viewModel,
                coroutineScope = coroutineScope,
                themeConfig = themeConfig,
                backgroundManager = backgroundManager,
                hasMedia = hasMediaFiltersVisible,
            )
        }

        item {
            CouiSegmentedSwitchItem(
                icon = Icons.TwoTone.PlayArrow,
                title = appStringResource(R.string.theme_video_background),
                summary = appStringResource(R.string.theme_video_background_summary),
                checked = customization.backgroundVideoEnabled,
                onCheckedChange = { enabled ->
                    if (enabled) {
                        pickVideoLauncher.launch("video/*")
                    } else {
                        customizationRepo.clearBackgroundVideo()
                    }
                },
            )
        }

        item(visible = customization.backgroundVideoEnabled) {
            CouiSegmentedSwitchItem(
                icon = Icons.TwoTone.Tune,
                title = appStringResource(R.string.theme_video_mute),
                summary = appStringResource(R.string.theme_video_mute_summary),
                checked = customization.backgroundVideoMuted,
                onCheckedChange = customizationRepo::setBackgroundVideoMuted,
            )
        }

        item(visible = hasMediaFiltersVisible) {
            CouiSegmentedListItem(
                leadingContent = { Icon(Icons.TwoTone.BlurOn, contentDescription = null) },
                headlineContent = { Text(appStringResource(R.string.theme_bg_blur_radius)) },
                supportingContent = {
                    Slider(
                        value = customization.backgroundBlurRadius,
                        onValueChange = {
                            customizationRepo.setBackgroundFilters(blurRadius = it)
                        },
                        valueRange = 0f..35f,
                    )
                },
                trailingContent = {
                    Text(
                        text = "${customization.backgroundBlurRadius.roundToInt()} dp",
                        style = MaterialTheme.typography.labelMediumEmphasized,
                    )
                },
            )
        }

        item(visible = hasMediaFiltersVisible) {
            CouiSegmentedListItem(
                leadingContent = { Icon(Icons.TwoTone.Palette, contentDescription = null) },
                headlineContent = { Text(appStringResource(R.string.theme_bg_saturation)) },
                supportingContent = {
                    Slider(
                        value = customization.backgroundSaturation,
                        onValueChange = {
                            customizationRepo.setBackgroundFilters(saturation = it)
                        },
                        valueRange = 0f..2f,
                    )
                },
                trailingContent = {
                    Text(
                        text = "${(customization.backgroundSaturation * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelMediumEmphasized,
                    )
                },
            )
        }

        item(visible = hasMediaFiltersVisible) {
            CouiSegmentedListItem(
                leadingContent = { Icon(Icons.TwoTone.Contrast, contentDescription = null) },
                headlineContent = { Text(appStringResource(R.string.theme_bg_vignette)) },
                supportingContent = {
                    Slider(
                        value = customization.backgroundVignette,
                        onValueChange = {
                            customizationRepo.setBackgroundFilters(vignette = it)
                        },
                        valueRange = 0f..1f,
                    )
                },
                trailingContent = {
                    Text(
                        text = "${(customization.backgroundVignette * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelMediumEmphasized,
                    )
                },
            )
        }

        item(visible = hasMediaFiltersVisible) {
            CouiSegmentedSwitchItem(
                icon = Icons.TwoTone.Contrast,
                title = appStringResource(R.string.theme_bg_grayscale),
                summary = appStringResource(R.string.theme_bg_grayscale_summary),
                checked = customization.backgroundGrayscale,
                onCheckedChange = { enabled ->
                    customizationRepo.setBackgroundFilters(grayscale = enabled)
                },
            )
        }

        item(visible = state.isCustomBackgroundEnabled || themeConfig.isEnableBlurExp) {
            CouiSegmentedSwitchItem(
                icon = Icons.TwoTone.BlurOn,
                title = appStringResource(R.string.settings_enable_glass_top_app_bar),
                summary = appStringResource(R.string.settings_enable_glass_top_app_bar_warning),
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
            CouiSegmentedListItem(
                leadingContent = { Icon(Icons.TwoTone.BlurOn, contentDescription = null) },
                headlineContent = { Text(appStringResource(R.string.settings_top_bar_blur_radius)) },
                supportingContent = {
                    KeyPointSlider(
                        value = radiusSliderValue,
                        onValueChange = { backgroundManager.updateTopBarBlurRadius(it.roundToInt()) },
                        onValueChangeFinished = backgroundManager::saveTopBarBlurRadius,
                        valueRange = TopBarBlurRadiusRange.first.toFloat()..TopBarBlurRadiusRange.last.toFloat(),
                        keyPoints = listOf(15f, 30f, 45f),
                    )
                },
                trailingContent = {
                    Box(contentAlignment = Alignment.CenterEnd) {
                        Text(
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
                },
            )
        }
    }
}

@Composable
private fun LocalThemePackagesSection(
    onExportClick: () -> Unit,
    onImportClick: () -> Unit,
) {
    CouiSegmentedColumn(title = appStringResource(R.string.theme_packages_section)) {
        item {
            CouiSegmentedListItem(
                leadingContent = { Icon(Icons.TwoTone.Save, contentDescription = null) },
                headlineContent = { Text(appStringResource(R.string.theme_export_title)) },
                supportingContent = { Text(appStringResource(R.string.theme_export_summary)) },
                onClick = onExportClick,
            )
        }
        item {
            CouiSegmentedListItem(
                leadingContent = { Icon(Icons.TwoTone.FileOpen, contentDescription = null) },
                headlineContent = { Text(appStringResource(R.string.theme_import_title)) },
                supportingContent = { Text(appStringResource(R.string.theme_import_summary)) },
                trailingContent = {
                    Icon(
                        imageVector = Icons.TwoTone.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                },
                onClick = onImportClick,
            )
        }
    }
}

@Composable
private fun LocalThemeExportDialog(
    onDismiss: () -> Unit,
    onExport: (LocalThemeMetadata) -> Unit,
) {
    var name by remember { mutableStateOf("UranXSU Theme") }
    var author by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    val backdrop = rememberCouiWindowBackdrop()

    CouiDialog(
        visible = true,
        onDismissRequest = onDismiss,
        title = appStringResource(R.string.theme_export_title),
        confirmAction = CouiDialogAction(
            text = appStringResource(R.string.theme_export_action),
            onClick = {
                onExport(
                    LocalThemeMetadata(
                        name = name.trim().ifBlank { "UranXSU Theme" },
                        author = author.trim(),
                        description = description.trim(),
                    ),
                )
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
                .padding(
                    start = CouiDialogDefaults.contentPadding,
                    end = CouiDialogDefaults.contentPadding,
                    top = CouiDialogDefaults.titleBottom,
                    bottom = CouiDialogDefaults.messageBottom,
                ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            UnderlinedTextField(
                value = name,
                onValueChange = { name = it },
                title = appStringResource(R.string.theme_export_name),
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(top = 8.dp, bottom = 10.dp),
            )
            UnderlinedTextField(
                value = author,
                onValueChange = { author = it },
                title = appStringResource(R.string.theme_export_author),
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(top = 8.dp, bottom = 10.dp),
            )
            UnderlinedTextField(
                value = description,
                onValueChange = { description = it },
                title = appStringResource(R.string.theme_export_desc),
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(top = 8.dp, bottom = 10.dp),
            )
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
    onOpenHomeCustomization: () -> Unit,
    onOpenCustomStrings: () -> Unit,
) {
    CouiSegmentedColumn(title = appStringResource(R.string.custom_settings)) {
        item {
            CouiSegmentedListItem(
                leadingContent = { Icon(Icons.TwoTone.DashboardCustomize, contentDescription = null) },
                headlineContent = { Text(appStringResource(R.string.home_customization_title)) },
                supportingContent = { Text(appStringResource(R.string.home_customization_summary)) },
                trailingContent = {
                    Icon(
                        imageVector = Icons.TwoTone.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                },
                onClick = onOpenHomeCustomization,
            )
        }

        item {
            CouiSegmentedListItem(
                leadingContent = { Icon(Icons.TwoTone.TextFields, contentDescription = null) },
                headlineContent = { Text(appStringResource(R.string.custom_strings_title)) },
                supportingContent = { Text(appStringResource(R.string.custom_strings_summary)) },
                trailingContent = {
                    Icon(
                        imageVector = Icons.TwoTone.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                },
                onClick = onOpenCustomStrings,
            )
        }

        item {
            CouiSegmentedSwitchItem(
                icon = Icons.TwoTone.Android,
                title = appStringResource(R.string.icon_switch_title),
                summary = appStringResource(R.string.icon_switch_summary),
                checked = settingsUiState.useAltIcon,
                onCheckedChange = { enabled ->
                    settingsViewModel.dispatch(SettingsUiAction.SetAlternateIcon(enabled))
                },
            )
        }

        item {
            CouiSegmentedSwitchItem(
                icon = Icons.TwoTone.Info,
                title = appStringResource(R.string.show_more_module_info),
                summary = appStringResource(R.string.show_more_module_info_summary),
                checked = moduleUiState.showMoreModuleInfo,
                onCheckedChange = { enabled ->
                    moduleViewModel.dispatch(ModuleUiAction.SetShowMoreInfo(enabled))
                },
            )
        }

        item {
            CouiSegmentedSwitchItem(
                icon = Icons.TwoTone.FormatSize,
                title = appStringResource(R.string.settings_custom_monospace_font),
                summary = appStringResource(R.string.settings_custom_monospace_font_summary),
                checked = settingsUiState.useBuiltinMonoFont,
                onCheckedChange = { settingsViewModel.handleBuiltinMonospaceFontChange(it) },
            )
        }

        item {
            CouiSegmentedSwitchItem(
                icon = Icons.TwoTone.Brush,
                title = appStringResource(R.string.simple_mode),
                summary = appStringResource(R.string.simple_mode_summary),
                checked = homeUiState.isSimpleMode,
                onCheckedChange = { enabled ->
                    homeViewModel.dispatch(HomeUiAction.SetSimpleMode(enabled))
                },
            )
        }

        item {
            CouiSegmentedSwitchItem(
                icon = Icons.TwoTone.Pin,
                title = appStringResource(R.string.navigation_bar_badge),
                summary = appStringResource(R.string.navigation_bar_badge_summary),
                checked = homeUiState.showNavigationBarBadge,
                onCheckedChange = { enabled ->
                    homeViewModel.dispatch(HomeUiAction.SetNavigationBarBadge(enabled))
                },
            )
        }

        item {
            CouiSegmentedSwitchItem(
                icon = Icons.TwoTone.Badge,
                title = appStringResource(R.string.home_card_icons),
                summary = appStringResource(R.string.home_card_icons_summary),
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
    CouiSegmentedListItem(
        leadingContent = { Icon(Icons.TwoTone.Palette, contentDescription = null) },
        headlineContent = { Text(appStringResource(R.string.theme_color)) },
        supportingContent = { Text(themeConfig.seedColor.toSeedColorHex()) },
        trailingContent = {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color(themeConfig.seedColor)),
            )
        },
        onClick = {
            viewModel.dispatch(SettingsUiAction.SetThemeColorDialogVisible(true))
        },
    )
}

private fun Int.toSeedColorHex(): String = "#%06X".format(this and 0x00FFFFFF)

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

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        state.dpiPresets.forEach { (nameResource, dpi) ->
            val isSelected = state.tempDpi == dpi
            val scheme = CouiTheme.colorScheme
            ManagerActionButton(
                onClick = { viewModel.dispatch(SettingsUiAction.SetTempDpi(dpi)) },
                modifier = Modifier.weight(1f),
                style = if (isSelected) CouiButtonStyle.Primary else CouiButtonStyle.Secondary,
                colors = if (isSelected) {
                    CouiButtonDefaults.primaryColors(
                        surface = scheme.controlAccent,
                        content = scheme.onAccent,
                    )
                } else {
                    CouiButtonDefaults.secondaryColors(
                        surface = scheme.fillSecondary,
                        content = scheme.onSurface,
                    )
                },
                contentPadding = PaddingValues(vertical = 6.dp, horizontal = 4.dp),
            ) {
                Text(
                    text = appStringResource(nameResource),
                    style = MaterialTheme.typography.labelMedium,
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

    ManagerActionButton(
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
        style = CouiButtonStyle.Primary,
        colors = CouiButtonDefaults.primaryColors(
            surface = CouiTheme.colorScheme.controlAccent,
            content = CouiTheme.colorScheme.onAccent,
        ),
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

@Composable
private fun CustomBackgroundSettings(
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    pickImageLauncher: ManagedActivityResultLauncher<String, Uri?>,
) {
    CouiSegmentedSwitchItem(
        icon = Icons.TwoTone.Wallpaper,
        title = appStringResource(R.string.settings_custom_background),
        summary = appStringResource(R.string.settings_custom_background_summary),
        checked = state.isCustomBackgroundEnabled,
        onCheckedChange = { isChecked ->
            if (isChecked) {
                pickImageLauncher.launch("image/*")
            } else {
                viewModel.dispatch(SettingsUiAction.RemoveCustomBackground)
            }
        },
    )
}

private fun CouiSegmentedColumnScope.backgroundAdjustmentControls(
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    coroutineScope: CoroutineScope,
    themeConfig: ThemeConfig,
    backgroundManager: BackgroundManager,
    hasMedia: Boolean,
) {
    item {
        AlphaSlider(
            state = state,
            viewModel = viewModel,
            coroutineScope = coroutineScope,
        )
    }

    if (hasMedia) {
        item {
            DimSlider(
                state = state,
                viewModel = viewModel,
                coroutineScope = coroutineScope,
            )
        }
    }

    item(visible = state.isCustomBackgroundEnabled && state.useDynamicColor) {
        CouiSegmentedSwitchItem(
            icon = Icons.TwoTone.FormatColorFill,
            title = appStringResource(R.string.background_seed_color_title),
            summary = appStringResource(R.string.background_seed_color_summary),
            checked = themeConfig.isUseBackgroundSeedColor,
            onCheckedChange = { isChecked ->
                backgroundManager.saveUseBackgroundSeedColor(isChecked)
            },
        )
    }

    item {
        CouiSegmentedSwitchItem(
            icon = Icons.TwoTone.Contrast,
            title = appStringResource(R.string.settings_enable_high_contrast_mode),
            summary = appStringResource(R.string.settings_enable_high_contrast_mode_summary),
            checked = themeConfig.isHighContrastMode,
            onCheckedChange = { isChecked ->
                backgroundManager.saveEnableHighContrastMode(isChecked)
            },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AlphaSlider(
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    coroutineScope: CoroutineScope,
) {
    val alphaSliderValue by animateFloatAsState(
        targetValue = state.cardAlpha,
        label = "Alpha Slider Animation",
    )
    CouiSegmentedListItem(
        leadingContent = { Icon(Icons.TwoTone.Opacity, contentDescription = null) },
        headlineContent = { Text(appStringResource(R.string.settings_card_alpha)) },
        supportingContent = {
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
        trailingContent = {
            Box(contentAlignment = Alignment.CenterEnd) {
                Text(
                    text = "100%",
                    style = MaterialTheme.typography.labelMediumEmphasized,
                    modifier = Modifier.alpha(0f),
                )
                Text(
                    text = "${(state.cardAlpha * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelMediumEmphasized,
                )
            }
        },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DimSlider(
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    coroutineScope: CoroutineScope,
) {
    val dimSliderValue by animateFloatAsState(
        targetValue = state.backgroundDim,
        label = "Dim Slider Animation",
    )
    CouiSegmentedListItem(
        leadingContent = { Icon(Icons.TwoTone.LightMode, contentDescription = null) },
        headlineContent = { Text(appStringResource(R.string.settings_background_dim)) },
        supportingContent = {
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
        trailingContent = {
            Box(contentAlignment = Alignment.CenterEnd) {
                Text(
                    text = "100%",
                    style = MaterialTheme.typography.labelMediumEmphasized,
                    modifier = Modifier.alpha(0f),
                )
                Text(
                    text = "${(state.backgroundDim * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelMediumEmphasized,
                )
            }
        },
    )
}

@Composable
private fun LanguageSetting(state: SettingsUiState, viewModel: SettingsViewModel) {
    val language = appStringResource(R.string.settings_language)
    val languageSystemDefault = appStringResource(R.string.language_system_default)

    val currentLanguageDisplay = remember(state.currentAppLocale, languageSystemDefault) {
        val locale = state.currentAppLocale
        if (locale != null) {
            locale.getDisplayName(locale)
        } else {
            languageSystemDefault
        }
    }

    CouiSegmentedListItem(
        leadingContent = { Icon(Icons.TwoTone.Translate, contentDescription = null) },
        headlineContent = { Text(language) },
        supportingContent = { Text(currentLanguageDisplay) },
        trailingContent = {
            Icon(
                imageVector = Icons.TwoTone.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        },
        onClick = {
            viewModel.dispatch(SettingsUiAction.SetLanguageDialogVisible(true))
        },
    )

    if (state.showLanguageDialog) {
        LanguageSelectionDialog(
            currentLocale = state.currentAppLocale?.let { locale ->
                if (locale.country.isEmpty()) locale.language else "${locale.language}_${locale.country}"
            } ?: "system",
            onLanguageSelected = { localeTag ->
                viewModel.dispatch(SettingsUiAction.SetLanguage(localeTag))
                viewModel.dispatch(SettingsUiAction.RestartActivity)
            },
            onDismiss = {
                viewModel.dispatch(SettingsUiAction.SetLanguageDialogVisible(false))
            },
        )
    }
}
