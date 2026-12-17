package org.bakasu.bakasu.ui

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.paint
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.itos.coui.backdrop.couiBackdrop
import com.itos.coui.backdrop.rememberCouiBackdrop
import com.itos.coui.theme.CouiTheme
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.bakasu.bakasu.R
import org.bakasu.bakasu.data.theme.ThemeBundleRepository
import org.bakasu.bakasu.domain.model.BackgroundMediaType
import org.bakasu.bakasu.domain.model.BackgroundScrimMode
import org.bakasu.bakasu.domain.model.CatalogModule
import org.bakasu.bakasu.domain.model.ModuleReleaseAsset
import org.bakasu.bakasu.domain.usecase.ExtractModuleIdUseCase
import org.bakasu.bakasu.ui.activity.PermissionRequestInterface
import org.bakasu.bakasu.ui.animation.predictiveback.installerNavTransition
import org.bakasu.bakasu.ui.component.LocalRepositoryModuleInstall
import org.bakasu.bakasu.ui.component.VideoWallpaperLayer
import org.bakasu.bakasu.ui.navigation.IntentDispatcher
import org.bakasu.bakasu.ui.navigation.LocalNavigator
import org.bakasu.bakasu.ui.navigation.Navigator
import org.bakasu.bakasu.ui.navigation.Route
import org.bakasu.bakasu.ui.overscroll.StretchOverscrollCompensationScope
import org.bakasu.bakasu.ui.overscroll.rememberCustomOverscrollFactory
import org.bakasu.bakasu.ui.screen.AppProfileScreen
import org.bakasu.bakasu.ui.screen.AppProfileTemplateScreen
import org.bakasu.bakasu.ui.screen.DynamicManagerScreen
import org.bakasu.bakasu.ui.screen.ExecuteModuleActionScreen
import org.bakasu.bakasu.ui.screen.FlashIt
import org.bakasu.bakasu.ui.screen.FlashScreen
import org.bakasu.bakasu.ui.screen.InstallScreen
import org.bakasu.bakasu.ui.screen.ScriptRunScreen
import org.bakasu.bakasu.ui.screen.SulogScreen
import org.bakasu.bakasu.ui.screen.TemplateEditorScreen
import org.bakasu.bakasu.ui.screen.UmountManagerScreen
import org.bakasu.bakasu.ui.screen.about.AboutScreen
import org.bakasu.bakasu.ui.screen.about.OpenSourceLicenseScreen
import org.bakasu.bakasu.ui.screen.folkzygisk.FolkZygiskScreen
import org.bakasu.bakasu.ui.screen.kernelFlash.KernelFlashScreen
import org.bakasu.bakasu.ui.screen.main.MainScreen
import org.bakasu.bakasu.ui.screen.moduleRepo.AddRepositoryScreen
import org.bakasu.bakasu.ui.screen.moduleRepo.ModuleRepoScreen
import org.bakasu.bakasu.ui.screen.moduleRepo.OnlineModuleDetailScreen
import org.bakasu.bakasu.ui.screen.nomount.NomountExclusionsScreen
import org.bakasu.bakasu.ui.screen.nomount.NomountScreen
import org.bakasu.bakasu.ui.screen.susfs.SuSFSConfigScreen
import org.bakasu.bakasu.ui.screen.themeSettings.ThemeSettingsScreen
import org.bakasu.bakasu.ui.screen.themeSettings.home.HomeCustomizationScreen
import org.bakasu.bakasu.ui.screen.themeSettings.strings.CustomStringsScreen
import org.bakasu.bakasu.ui.strings.appString
import org.bakasu.bakasu.ui.theme.BackgroundRenderState
import org.bakasu.bakasu.ui.theme.LocalBackgroundRenderState
import org.bakasu.bakasu.ui.theme.ThemeConfig
import org.bakasu.bakasu.ui.theme.coui.LocalCouiBodyBackdrop
import org.bakasu.bakasu.ui.theme.coui.LocalCouiWallpaperBackdrop
import org.bakasu.bakasu.ui.util.LocalBackgroundBlurAnchor
import org.bakasu.bakasu.ui.util.LocalNavigationRailPresentState
import org.bakasu.bakasu.ui.util.LocalPermissionRequestInterface
import org.bakasu.bakasu.ui.util.LocalPortraitState
import org.bakasu.bakasu.ui.util.LocalSnackbarHost
import org.bakasu.bakasu.ui.util.LocalStretchOverscrollCompensationScope
import org.bakasu.bakasu.ui.util.LocalTopBarHeightState
import org.bakasu.bakasu.ui.util.rememberDeviceCornerRadius
import org.bakasu.bakasu.ui.viewmodel.PredictiveBackAnimation
import org.bakasu.bakasu.ui.viewmodel.SettingsViewModel
import org.koin.compose.koinInject
import top.yukonga.miuix.kmp.nav.core.LocalNavTransitionScope
import top.yukonga.miuix.kmp.nav.core.NavCornerClipMode
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.rememberNavBackStack
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection

@Composable
fun NavContainer(
    settingsViewModel: SettingsViewModel,
    intentChannel: Channel<Intent>,
) {
    val themeConfig: ThemeConfig = koinInject()
    val backgroundRenderState = LocalBackgroundRenderState.current
    val extractModuleId = koinInject<ExtractModuleIdUseCase>()
    val activity = LocalActivity.current as MainActivity
    val context = LocalContext.current

    val settings by settingsViewModel.uiState.collectAsStateWithLifecycle()
    val systemDensity = LocalDensity.current
    val density = remember(systemDensity, settings.dpi) {
        if (settings.dpi <= 0f) {
            systemDensity
        } else {
            val targetDensity = settings.dpi / 160f
            Density(density = targetDensity, fontScale = systemDensity.fontScale)
        }
    }

    val backStack = rememberNavBackStack<Route>(Route.Main)
    val navigator = remember(backStack) { Navigator(backStack) }
    val installRepositoryModule: (Uri, CatalogModule, ModuleReleaseAsset, () -> Boolean) -> Unit = { uri, module, asset, canInstall ->
        activity.lifecycleScope.launch(Dispatchers.IO) {
            if (!canInstall()) return@launch
            val moduleId = if (module.isScript) module.moduleId else runCatching { extractModuleId(uri.toString()) }.getOrNull()
            withContext(Dispatchers.Main) {
                if (!canInstall()) return@withContext
                if (module.isScript && asset.expected != null) {
                    navigator.push(Route.ScriptRun(uri.toString(), module.moduleId, asset.expected.size, asset.expected.sha256, displayName = module.moduleName))
                } else if (!moduleId.isNullOrBlank() && !module.isScript) {
                    navigator.push(Route.Flash.modules(listOf(uri.toString())))
                } else {
                    Toast.makeText(context, context.appString(R.string.repo_error_module_archive), Toast.LENGTH_LONG).show()
                }
            }
        }
    }
    val onBack = remember(navigator) {
        {
            when (val top = navigator.current()) {
                is Route.TemplateEditor -> {
                    if (!top.readOnly) {
                        navigator.setResult("template_edit", true)
                    } else {
                        navigator.pop()
                    }
                }

                else -> navigator.pop()
            }
        }
    }
    val useBlur = themeConfig.isEnableBlur

    lateinit var permissionRequestHandler: ManagedActivityResultLauncher<Array<String>, Map<String, @JvmSuppressWildcards Boolean>>

    val permissionRequestInterface = remember(activity, context) {
        object : PermissionRequestInterface {
            private val mutex = Mutex()
            private var currentCallback: ((Map<String, @JvmSuppressWildcards Boolean>) -> Unit)? =
                null

            override fun requestPermission(
                permission: String,
                callback: (Boolean) -> Unit,
                requestDescription: String,
            ) {
                if (activity.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED) {
                    callback(true)
                    return
                }

                activity.lifecycleScope.launch {
                    mutex.withLock {
                        suspendCancellableCoroutine { continuation ->
                            currentCallback = { result ->
                                callback(result.any { it.value })
                                continuation.resume(Unit) { _, _, _ -> }
                            }

                            if (requestDescription.isNotBlank() && ActivityCompat.shouldShowRequestPermissionRationale(
                                    activity,
                                    permission,
                                )
                            ) {
                                Toast.makeText(
                                    context,
                                    requestDescription,
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }

                            permissionRequestHandler.launch(arrayOf(permission))
                        }
                    }
                }
            }

            override fun requestPermissions(
                permissions: Array<String>,
                callback: (Map<String, @JvmSuppressWildcards Boolean>) -> Unit,
                requestDescription: Map<String, String>,
            ) {
                val permissionsToRequest = permissions.filter {
                    activity.checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED
                }.toTypedArray()

                if (permissionsToRequest.isEmpty()) {
                    callback(permissions.associateWith { true })
                    return
                }

                activity.lifecycleScope.launch {
                    mutex.withLock {
                        suspendCancellableCoroutine { continuation ->
                            currentCallback = { result ->
                                val finalResult = permissions.associateWith { perm ->
                                    result[perm] ?: true
                                }
                                callback(finalResult)
                                continuation.resume(Unit) { _, _, _ -> }
                            }

                            permissionsToRequest.forEach { perm ->
                                if (ActivityCompat.shouldShowRequestPermissionRationale(
                                        activity,
                                        perm,
                                    )
                                ) {
                                    val msg = requestDescription[perm]
                                    if (!msg.isNullOrBlank()) {
                                        Toast.makeText(
                                            activity,
                                            msg,
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    }
                                }
                            }

                            permissionRequestHandler.launch(permissionsToRequest)
                        }
                    }
                }
            }

            fun onPermissionRequestCallback(result: Map<String, @JvmSuppressWildcards Boolean>) = currentCallback?.invoke(result)
        }
    }

    permissionRequestHandler = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
        onResult = permissionRequestInterface::onPermissionRequestCallback,
    )

    val uriHandler = LocalUriHandler.current

    CompositionLocalProvider(
        LocalUriHandler provides object : UriHandler {
            override fun openUri(uri: String) {
                try {
                    uriHandler.openUri(uri)
                } catch (_: IllegalArgumentException) {
                    Toast.makeText(context, context.appString(R.string.external_link_open_failed), Toast.LENGTH_SHORT).show()
                }
            }
        },
        LocalPermissionRequestInterface provides permissionRequestInterface,
        LocalNavigator provides navigator,
        LocalRepositoryModuleInstall provides installRepositoryModule,
        LocalDensity provides density,
    ) {
        IntentDispatcher(intentChannel)
        val navCornerRadius = rememberDeviceCornerRadius(defaultRadius = 0.dp)
        val roundAllCorners =
            settings.predictiveBackAnimation == PredictiveBackAnimation.AOSP ||
                settings.predictiveBackAnimation == PredictiveBackAnimation.Scale ||
                settings.predictiveBackAnimation == PredictiveBackAnimation.KernelSUClassic
        val backdropColor = MaterialTheme.colorScheme.surfaceContainer
        val effects = remember(navCornerRadius, roundAllCorners, backdropColor) {
            NavDisplayEffects(
                enableCornerClip = true,
                cornerClipRadius = if (roundAllCorners && navCornerRadius <= 0.dp) 32.dp else navCornerRadius,
                cornerClipMode = if (roundAllCorners) NavCornerClipMode.All else NavCornerClipMode.Leading,
                dimAmount = 0.5f,
                backdropColor = backdropColor,
                blockInputDuringTransition = false,
            )
        }
        val transition = remember(
            settings.predictiveBackAnimation,
            settings.predictiveBackExitDirection,
        ) {
            installerNavTransition(
                animation = settings.predictiveBackAnimation,
                exitDirection = settings.predictiveBackExitDirection,
            )
        }
        val swipeBackDirection = if (settings.enableSwipeDismiss) {
            when (LocalLayoutDirection.current) {
                LayoutDirection.Rtl -> NavSwipeDirection.RightToLeft
                LayoutDirection.Ltr -> NavSwipeDirection.LeftToRight
            }
        } else {
            NavSwipeDirection.None
        }
        val interceptPredictiveBack =
            settings.predictiveBackAnimation == PredictiveBackAnimation.None && backStack.size > 1

        NavDisplay(
            backStack = backStack,
            onBack = onBack,
            transition = transition,
            effects = effects,
        ) {
            entry<Route.About>(swipeDismiss = swipeBackDirection) {
                ManagerNavEntry(
                    interceptPredictiveBack = interceptPredictiveBack,
                    onBack = onBack,
                    themeConfig = themeConfig,
                    backgroundRenderState = backgroundRenderState,
                    useBlur = useBlur,
                ) {
                    AboutScreen()
                }
            }
            entry<Route.OpenSourceLicense>(swipeDismiss = swipeBackDirection) {
                ManagerNavEntry(
                    interceptPredictiveBack = interceptPredictiveBack,
                    onBack = onBack,
                    themeConfig = themeConfig,
                    backgroundRenderState = backgroundRenderState,
                    useBlur = useBlur,
                ) {
                    OpenSourceLicenseScreen()
                }
            }
            entry<Route.Sulog>(swipeDismiss = swipeBackDirection) {
                ManagerNavEntry(
                    interceptPredictiveBack = interceptPredictiveBack,
                    onBack = onBack,
                    themeConfig = themeConfig,
                    backgroundRenderState = backgroundRenderState,
                    useBlur = useBlur,
                ) {
                    SulogScreen()
                }
            }
            entry<Route.Main>(swipeDismiss = NavSwipeDirection.None) {
                ManagerNavEntry(
                    interceptPredictiveBack = interceptPredictiveBack,
                    onBack = onBack,
                    themeConfig = themeConfig,
                    backgroundRenderState = backgroundRenderState,
                    useBlur = useBlur,
                ) {
                    MainScreen(pagerInterceptionMode = settings.pagerInterceptionMode)
                }
            }
            entry<Route.AppProfileTemplate>(swipeDismiss = swipeBackDirection) {
                ManagerNavEntry(
                    interceptPredictiveBack = interceptPredictiveBack,
                    onBack = onBack,
                    themeConfig = themeConfig,
                    backgroundRenderState = backgroundRenderState,
                    useBlur = useBlur,
                ) {
                    AppProfileTemplateScreen()
                }
            }
            entry<Route.TemplateEditor>(swipeDismiss = NavSwipeDirection.None) { key ->
                ManagerNavEntry(
                    interceptPredictiveBack = interceptPredictiveBack,
                    onBack = onBack,
                    themeConfig = themeConfig,
                    backgroundRenderState = backgroundRenderState,
                    useBlur = useBlur,
                ) {
                    TemplateEditorScreen(
                        templateId = key.templateId,
                        readOnly = key.readOnly,
                        isCreation = key.isCreation,
                    )
                }
            }
            entry<Route.AppProfile>(swipeDismiss = swipeBackDirection) { key ->
                ManagerNavEntry(
                    interceptPredictiveBack = interceptPredictiveBack,
                    onBack = onBack,
                    themeConfig = themeConfig,
                    backgroundRenderState = backgroundRenderState,
                    useBlur = useBlur,
                ) {
                    AppProfileScreen(key.uid, key.packageName)
                }
            }
            entry<Route.ModuleRepo>(swipeDismiss = swipeBackDirection) {
                ManagerNavEntry(
                    interceptPredictiveBack = interceptPredictiveBack,
                    onBack = onBack,
                    themeConfig = themeConfig,
                    backgroundRenderState = backgroundRenderState,
                    useBlur = useBlur,
                ) {
                    ModuleRepoScreen()
                }
            }
            entry<Route.ModuleRepoDetail>(swipeDismiss = swipeBackDirection) { key ->
                ManagerNavEntry(
                    interceptPredictiveBack = interceptPredictiveBack,
                    onBack = onBack,
                    themeConfig = themeConfig,
                    backgroundRenderState = backgroundRenderState,
                    useBlur = useBlur,
                ) {
                    OnlineModuleDetailScreen(key.moduleId, key.repositoryUrl)
                }
            }
            entry<Route.RepositoryModules>(swipeDismiss = swipeBackDirection) { key ->
                ManagerNavEntry(
                    interceptPredictiveBack = interceptPredictiveBack,
                    onBack = onBack,
                    themeConfig = themeConfig,
                    backgroundRenderState = backgroundRenderState,
                    useBlur = useBlur,
                ) { ModuleRepoScreen(key.repositoryUrl) }
            }
            entry<Route.AddRepository>(swipeDismiss = swipeBackDirection) {
                ManagerNavEntry(
                    interceptPredictiveBack = interceptPredictiveBack,
                    onBack = onBack,
                    themeConfig = themeConfig,
                    backgroundRenderState = backgroundRenderState,
                    useBlur = useBlur,
                ) { AddRepositoryScreen() }
            }
            entry<Route.Install>(swipeDismiss = NavSwipeDirection.None) { key ->
                ManagerNavEntry(
                    interceptPredictiveBack = interceptPredictiveBack,
                    onBack = onBack,
                    themeConfig = themeConfig,
                    backgroundRenderState = backgroundRenderState,
                    useBlur = useBlur,
                ) {
                    InstallScreen(key.preselectedKernelUri)
                }
            }
            entry<Route.Flash>(swipeDismiss = swipeBackDirection) { key ->
                ManagerNavEntry(
                    interceptPredictiveBack = interceptPredictiveBack,
                    onBack = onBack,
                    themeConfig = themeConfig,
                    backgroundRenderState = backgroundRenderState,
                    useBlur = useBlur,
                ) {
                    FlashScreen(key.toFlashIt())
                }
            }
            entry<Route.ScriptRun>(swipeDismiss = NavSwipeDirection.None) { key ->
                ManagerNavEntry(
                    interceptPredictiveBack = interceptPredictiveBack,
                    onBack = onBack,
                    themeConfig = themeConfig,
                    backgroundRenderState = backgroundRenderState,
                    useBlur = useBlur,
                ) {
                    ScriptRunScreen(key)
                }
            }
            entry<Route.ExecuteModuleAction>(swipeDismiss = swipeBackDirection) { key ->
                ManagerNavEntry(
                    interceptPredictiveBack = interceptPredictiveBack,
                    onBack = onBack,
                    themeConfig = themeConfig,
                    backgroundRenderState = backgroundRenderState,
                    useBlur = useBlur,
                ) {
                    ExecuteModuleActionScreen(key.moduleId, key.fromShortcut)
                }
            }
            entry<Route.Home>(swipeDismiss = NavSwipeDirection.None) {
                ManagerNavEntry(
                    interceptPredictiveBack = interceptPredictiveBack,
                    onBack = onBack,
                    themeConfig = themeConfig,
                    backgroundRenderState = backgroundRenderState,
                    useBlur = useBlur,
                ) {
                    MainScreen(pagerInterceptionMode = settings.pagerInterceptionMode)
                }
            }
            entry<Route.SuperUser>(swipeDismiss = NavSwipeDirection.None) {
                ManagerNavEntry(
                    interceptPredictiveBack = interceptPredictiveBack,
                    onBack = onBack,
                    themeConfig = themeConfig,
                    backgroundRenderState = backgroundRenderState,
                    useBlur = useBlur,
                ) {
                    MainScreen(pagerInterceptionMode = settings.pagerInterceptionMode)
                }
            }
            entry<Route.Module>(swipeDismiss = NavSwipeDirection.None) {
                ManagerNavEntry(
                    interceptPredictiveBack = interceptPredictiveBack,
                    onBack = onBack,
                    themeConfig = themeConfig,
                    backgroundRenderState = backgroundRenderState,
                    useBlur = useBlur,
                ) {
                    MainScreen(pagerInterceptionMode = settings.pagerInterceptionMode)
                }
            }
            entry<Route.Settings>(swipeDismiss = NavSwipeDirection.None) {
                ManagerNavEntry(
                    interceptPredictiveBack = interceptPredictiveBack,
                    onBack = onBack,
                    themeConfig = themeConfig,
                    backgroundRenderState = backgroundRenderState,
                    useBlur = useBlur,
                ) {
                    MainScreen(pagerInterceptionMode = settings.pagerInterceptionMode)
                }
            }
            entry<Route.ThemeSettings>(swipeDismiss = swipeBackDirection) {
                ManagerNavEntry(
                    interceptPredictiveBack = interceptPredictiveBack,
                    onBack = onBack,
                    themeConfig = themeConfig,
                    backgroundRenderState = backgroundRenderState,
                    useBlur = useBlur,
                ) {
                    ThemeSettingsScreen(settingsViewModel = settingsViewModel)
                }
            }
            entry<Route.HomeCustomization>(swipeDismiss = swipeBackDirection) {
                ManagerNavEntry(
                    interceptPredictiveBack = interceptPredictiveBack,
                    onBack = onBack,
                    themeConfig = themeConfig,
                    backgroundRenderState = backgroundRenderState,
                    useBlur = useBlur,
                ) {
                    HomeCustomizationScreen()
                }
            }
            entry<Route.CustomStrings>(swipeDismiss = swipeBackDirection) {
                ManagerNavEntry(
                    interceptPredictiveBack = interceptPredictiveBack,
                    onBack = onBack,
                    themeConfig = themeConfig,
                    backgroundRenderState = backgroundRenderState,
                    useBlur = useBlur,
                ) {
                    CustomStringsScreen()
                }
            }
            entry<Route.SuSFSConfig>(swipeDismiss = swipeBackDirection) {
                ManagerNavEntry(
                    interceptPredictiveBack = interceptPredictiveBack,
                    onBack = onBack,
                    themeConfig = themeConfig,
                    backgroundRenderState = backgroundRenderState,
                    useBlur = useBlur,
                ) {
                    SuSFSConfigScreen()
                }
            }
            entry<Route.UmountManager>(swipeDismiss = swipeBackDirection) {
                ManagerNavEntry(
                    interceptPredictiveBack = interceptPredictiveBack,
                    onBack = onBack,
                    themeConfig = themeConfig,
                    backgroundRenderState = backgroundRenderState,
                    useBlur = useBlur,
                ) {
                    UmountManagerScreen()
                }
            }
            entry<Route.DynamicManager>(swipeDismiss = swipeBackDirection) {
                ManagerNavEntry(
                    interceptPredictiveBack = interceptPredictiveBack,
                    onBack = onBack,
                    themeConfig = themeConfig,
                    backgroundRenderState = backgroundRenderState,
                    useBlur = useBlur,
                ) {
                    DynamicManagerScreen()
                }
            }
            entry<Route.Nomount>(swipeDismiss = swipeBackDirection) {
                ManagerNavEntry(
                    interceptPredictiveBack = interceptPredictiveBack,
                    onBack = onBack,
                    themeConfig = themeConfig,
                    backgroundRenderState = backgroundRenderState,
                    useBlur = useBlur,
                ) {
                    NomountScreen()
                }
            }
            entry<Route.NomountExclusions>(swipeDismiss = swipeBackDirection) {
                ManagerNavEntry(
                    interceptPredictiveBack = interceptPredictiveBack,
                    onBack = onBack,
                    themeConfig = themeConfig,
                    backgroundRenderState = backgroundRenderState,
                    useBlur = useBlur,
                ) {
                    NomountExclusionsScreen()
                }
            }
            entry<Route.FolkZygisk>(swipeDismiss = swipeBackDirection) {
                ManagerNavEntry(
                    interceptPredictiveBack = interceptPredictiveBack,
                    onBack = onBack,
                    themeConfig = themeConfig,
                    backgroundRenderState = backgroundRenderState,
                    useBlur = useBlur,
                ) {
                    FolkZygiskScreen()
                }
            }
            entry<Route.KernelFlash>(swipeDismiss = NavSwipeDirection.None) { key ->
                ManagerNavEntry(
                    interceptPredictiveBack = interceptPredictiveBack,
                    onBack = onBack,
                    themeConfig = themeConfig,
                    backgroundRenderState = backgroundRenderState,
                    useBlur = useBlur,
                ) {
                    KernelFlashScreen(key.kernelUri, key.selectedSlot, key.skipKsud)
                }
            }
        }
    }
}

@Composable
private fun ManagerNavEntry(
    interceptPredictiveBack: Boolean,
    onBack: () -> Unit,
    themeConfig: ThemeConfig,
    backgroundRenderState: BackgroundRenderState,
    useBlur: Boolean,
    content: @Composable () -> Unit,
) {
    val transitionRunning = LocalNavTransitionScope.current.isRunning
    val navigationEventState = rememberNavigationEventState(NavigationEventInfo.None)
    NavigationBackHandler(
        state = navigationEventState,
        isBackEnabled = interceptPredictiveBack,
        onBackCompleted = onBack,
    )
    val snackBarHostState = remember { androidx.compose.material3.SnackbarHostState() }
    var backgroundBlurAnchorCoordinates by remember {
        mutableStateOf<LayoutCoordinates?>(null)
    }

    val context = LocalContext.current
    val customBackgroundUri = themeConfig.customBackgroundUri
    val backgroundMediaType = themeConfig.backgroundMediaType
    val hasActiveWallpaper = when (backgroundMediaType) {
        BackgroundMediaType.VIDEO -> customBackgroundUri != null
        BackgroundMediaType.ANIMATED_IMAGE, BackgroundMediaType.STATIC_IMAGE -> backgroundRenderState.imagePainter != null
        BackgroundMediaType.NONE -> backgroundRenderState.imagePainter != null
    }

    LaunchedEffect(hasActiveWallpaper) {
        if (!hasActiveWallpaper) {
            backgroundBlurAnchorCoordinates = null
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { transitionRunning }
            .pointerInput(transitionRunning) {
                if (transitionRunning) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            event.changes.forEach { it.consume() }
                        }
                    }
                }
            }
            .then(
                if (!hasActiveWallpaper) {
                    Modifier.background(CouiTheme.colorScheme.background)
                } else {
                    Modifier
                },
            ),
    ) {
        val isPortrait = maxWidth < maxHeight || (maxHeight / maxWidth > 1.4f)
        val overscrollScope = remember { StretchOverscrollCompensationScope() }
        val surfaceContainer = MaterialTheme.colorScheme.surfaceContainer
        val navigationRailPresentState = remember { mutableStateOf(false) }
        val topBarHeightState = remember { mutableIntStateOf(0) }
        val wallpaperBackdrop = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            rememberCouiBackdrop()
        } else {
            null
        }
        val bodyBackdrop = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            rememberCouiBackdrop(parent = wallpaperBackdrop)
        } else {
            null
        }

        CompositionLocalProvider(
            LocalOverscrollFactory provides rememberCustomOverscrollFactory(overscrollScope),
            LocalStretchOverscrollCompensationScope provides overscrollScope,
            LocalPortraitState provides isPortrait,
            LocalCouiWallpaperBackdrop provides wallpaperBackdrop,
            LocalCouiBodyBackdrop provides bodyBackdrop,
            LocalSnackbarHost provides snackBarHostState,
            LocalBackgroundBlurAnchor provides backgroundBlurAnchorCoordinates,
            LocalTopBarHeightState provides topBarHeightState,
            LocalNavigationRailPresentState provides navigationRailPresentState,
        ) {
            if (hasActiveWallpaper) {
                val effectiveDim = themeConfig.effectiveBackgroundDim(CouiTheme.isDark)
                val scrimColor = when (themeConfig.backgroundScrimMode) {
                    BackgroundScrimMode.SURFACE_TINT -> surfaceContainer.copy(alpha = effectiveDim)
                    BackgroundScrimMode.BLACK_SCRIM -> Color.Black.copy(alpha = effectiveDim)
                }
                val wallpaperBlurModifier = if (
                    themeConfig.backgroundBlurDp > 0f &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                ) {
                    Modifier.blur(themeConfig.backgroundBlurDp.dp)
                } else {
                    Modifier
                }
                val backdropBoxModifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && wallpaperBackdrop != null) {
                            Modifier.couiBackdrop(wallpaperBackdrop)
                        } else {
                            Modifier
                        },
                    )
                    .onGloballyPositioned { coordinates ->
                        backgroundBlurAnchorCoordinates = coordinates.takeIf {
                            it.isAttached
                        }
                    }

                when (backgroundMediaType) {
                    BackgroundMediaType.VIDEO -> {
                        val videoUri = customBackgroundUri
                        if (videoUri != null) {
                            val posterFile = remember(context, themeConfig.backgroundRevision) {
                                File(
                                    File(context.filesDir, ThemeBundleRepository.BACKGROUNDS_DIR),
                                    ThemeBundleRepository.WALLPAPER_POSTER_FILE,
                                ).takeIf { it.isFile }
                            }
                            Box(modifier = backdropBoxModifier) {
                                VideoWallpaperLayer(
                                    videoUri = videoUri,
                                    posterFile = posterFile,
                                    revision = themeConfig.backgroundRevision,
                                    blurRadiusDp = themeConfig.backgroundBlurDp,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                if (effectiveDim > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(scrimColor),
                                    )
                                }
                            }
                        }
                    }

                    BackgroundMediaType.ANIMATED_IMAGE -> {
                        backgroundRenderState.imagePainter?.let { animatedPainter ->
                            Box(modifier = backdropBoxModifier) {
                                Image(
                                    painter = animatedPainter,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .then(wallpaperBlurModifier),
                                )
                                if (effectiveDim > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(scrimColor),
                                    )
                                }
                            }
                        }
                    }

                    BackgroundMediaType.STATIC_IMAGE,
                    BackgroundMediaType.NONE,
                    -> {
                        backgroundRenderState.imagePainter?.let { painter ->
                            val backgroundBitmap = backgroundRenderState.imageBitmap
                            val backgroundPainter = remember(backgroundBitmap, painter) {
                                backgroundBitmap?.let { BitmapPainter(it) } ?: painter
                            }
                            Box(
                                modifier = backdropBoxModifier
                                    .then(wallpaperBlurModifier)
                                    .paint(
                                        painter = backgroundPainter,
                                        contentScale = ContentScale.Crop,
                                    )
                                    .drawWithContent {
                                        drawContent()
                                        if (effectiveDim > 0f) {
                                            drawRect(color = scrimColor)
                                        }
                                    },
                            )
                        }
                    }
                }
            }
            Box(modifier = Modifier.fillMaxSize()) {
                content()
            }
        }
    }
    BackHandler(enabled = transitionRunning) { }
}

private fun Route.Flash.toFlashIt(): FlashIt = when (flashType) {
    Route.Flash.TYPE_BOOT -> FlashIt.FlashBoot(
        boot = bootUri,
        lkmUri = lkmUri,
        kmi = kmi,
        ota = ota,
        partition = partition,
        allowShell = allowShell,
        enableAdb = enableAdb,
        forceBackup = forceBackup,
    )

    Route.Flash.TYPE_MODULE -> FlashIt.FlashModule(uris.firstOrNull().orEmpty())

    Route.Flash.TYPE_MODULES -> FlashIt.FlashModules(uris, currentIndex)

    Route.Flash.TYPE_MODULE_UPDATE -> FlashIt.FlashModuleUpdate(uris.firstOrNull().orEmpty())

    Route.Flash.TYPE_RESTORE -> FlashIt.FlashRestore

    Route.Flash.TYPE_UNINSTALL -> FlashIt.FlashUninstall

    else -> FlashIt.FlashModule(uris.firstOrNull().orEmpty())
}
