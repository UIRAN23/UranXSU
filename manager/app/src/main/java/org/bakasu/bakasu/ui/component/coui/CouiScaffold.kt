package org.bakasu.bakasu.ui.component.coui

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FabPosition
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.itos.coui.backdrop.couiBackdrop
import com.itos.coui.backdrop.rememberCouiBackdrop
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.theme.CouiTheme
import org.bakasu.bakasu.ui.theme.CardConfig
import org.bakasu.bakasu.ui.theme.ThemeConfig
import org.bakasu.bakasu.ui.theme.coui.LocalCouiBodyBackdrop
import org.bakasu.bakasu.ui.theme.coui.LocalCouiWallpaperBackdrop
import org.koin.compose.koinInject

fun PaddingValues.withoutTopPadding(): PaddingValues = object : PaddingValues by this {
    override fun calculateTopPadding() = 0.dp
}

@Composable
fun ExpressiveCouiScaffold(
    modifier: Modifier = Modifier,
    topBar: (@Composable () -> Unit)? = null,
    bottomBar: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    floatingActionButtonPosition: FabPosition = FabPosition.End,
    containerColor: Color = Color.Unspecified,
    contentColor: Color = Color.Unspecified,
    contentWindowInsets: WindowInsets = ScaffoldDefaults.contentWindowInsets,
    topBarScrollBehavior: ManagerTopBarScrollBehavior? = null,
    content: @Composable (PaddingValues) -> Unit,
) {
    val cardConfig: CardConfig = koinInject()
    val themeConfig: ThemeConfig = koinInject()
    val customBgActive = cardConfig.isCustomBackgroundEnabled && themeConfig.customBackgroundUri != null
    val resolvedContainer = when {
        containerColor != Color.Unspecified -> containerColor
        customBgActive -> Color.Transparent
        else -> CouiTheme.colorScheme.background
    }
    val resolvedContentColor = when {
        contentColor != Color.Unspecified -> contentColor
        customBgActive -> MaterialTheme.colorScheme.onSurface
        else -> contentColorFor(resolvedContainer)
    }

    val backdrop = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        rememberCouiBackdrop(parent = LocalCouiWallpaperBackdrop.current)
    } else {
        null
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            if (topBar != null) {
                CompositionLocalProvider(LocalCouiBodyBackdrop provides backdrop, content = topBar)
            }
        },
        bottomBar = {
            CompositionLocalProvider(LocalCouiBodyBackdrop provides backdrop, content = bottomBar)
        },
        snackbarHost = snackbarHost,
        floatingActionButton = {
            CompositionLocalProvider(
                LocalCouiBodyBackdrop provides backdrop,
                content = floatingActionButton,
            )
        },
        floatingActionButtonPosition = floatingActionButtonPosition,
        containerColor = resolvedContainer,
        contentColor = resolvedContentColor,
        contentWindowInsets = contentWindowInsets,
    ) { padding ->
        val density = LocalDensity.current
        val contentPadding = remember(topBarScrollBehavior, padding, density) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && topBarScrollBehavior != null) {
                topBarScrollBehavior.contentPadding(padding, density)
            } else {
                padding
            }
        }
        val bodyBackdropModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && backdrop != null) {
            Modifier.couiBackdrop(backdrop)
        } else {
            Modifier
        }
        Box(
            Modifier
                .fillMaxSize()
                .then(bodyBackdropModifier)
                .then(if (!customBgActive && resolvedContainer != Color.Transparent) Modifier.background(resolvedContainer) else Modifier)
                .then(if (topBarScrollBehavior != null) Modifier.consumeWindowInsets(padding) else Modifier),
        ) {
            CompositionLocalProvider(LocalCouiBodyBackdrop provides backdrop) {
                content(contentPadding)
            }
        }
    }
}

@Composable
fun CouiPageScaffold(
    title: String,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    compact: Boolean = false,
    lazyContent: (@Composable (Modifier, PaddingValues) -> Unit)? = null,
    content: @Composable (Modifier) -> Unit = {},
) {
    val scrollState = rememberScrollState()
    val scrollBehavior = rememberManagerTopBarScrollBehavior()
    val topSpacing = CouiPageDefaults.groupSpacing - LargeTopBarContentSpacing
    val insets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)

    ExpressiveCouiScaffold(
        topBar = {
            if (compact) {
                ManagerTopAppBar(
                    title = title,
                    navigationIcon = navigationIcon,
                    actions = actions,
                    windowInsets = insets,
                )
            } else {
                ManagerLargeTopAppBar(
                    title = title,
                    navigationIcon = navigationIcon,
                    actions = actions,
                    windowInsets = insets,
                    scrollBehavior = scrollBehavior,
                )
            }
        },
        snackbarHost = snackbarHost,
        floatingActionButton = floatingActionButton,
        contentWindowInsets = insets,
        topBarScrollBehavior = if (compact) null else scrollBehavior,
    ) { padding ->
        val page = if (compact) {
            Modifier.fillMaxSize()
        } else {
            Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection)
        }
        if (lazyContent != null) {
            val listPadding = if (compact) {
                padding
            } else {
                remember(padding, topSpacing) {
                    object : PaddingValues by padding {
                        override fun calculateTopPadding() = padding.calculateTopPadding() + topSpacing
                    }
                }
            }
            lazyContent(page, listPadding)
        } else {
            val contentModifier = if (compact) {
                page.padding(padding)
            } else {
                page.managerVerticalScroll(
                    scrollState,
                    Modifier.padding(padding).padding(top = topSpacing),
                )
            }
            content(contentModifier)
        }
    }
}
