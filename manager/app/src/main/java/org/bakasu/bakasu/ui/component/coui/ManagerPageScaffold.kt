package org.bakasu.bakasu.ui.component.coui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.rememberCouiTextStyle
import com.itos.coui.theme.CouiTheme
import org.bakasu.bakasu.ui.theme.LocalFolkWallpaperTokens
import org.bakasu.bakasu.ui.util.LocalSnackbarHost

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManagerPageScaffold(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    navigationIcon: (@Composable () -> Unit)? = onBack?.let { { TopBarBackButton(onClick = it) } },
    actions: @Composable RowScope.() -> Unit = {},
    belowBar: (@Composable () -> Unit)? = null,
    floatingActionButton: @Composable () -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    @Suppress("UNUSED_PARAMETER")
    scrollBehavior: TopAppBarScrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(),
    scrollable: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(vertical = 8.dp),
    compact: Boolean = false,
    content: @Composable (Modifier) -> Unit,
) {
    val scrollState = rememberScrollState()
    val couiScrollBehavior = rememberManagerTopBarScrollBehavior()
    val topSpacing = CouiPageDefaults.groupSpacing - LargeTopBarContentSpacing
    val insets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
    val containerColor = if (LocalFolkWallpaperTokens.current != null) {
        Color.Transparent
    } else {
        CouiTheme.colorScheme.background
    }
    val movableContent = remember(content) {
        movableContentOf<Modifier> { baseModifier -> content(baseModifier) }
    }

    CompositionLocalProvider(LocalSnackbarHost provides snackbarHostState) {
        if (compact || belowBar != null || subtitle != null) {
            ExpressiveScaffold(
                modifier = modifier.fillMaxSize(),
                containerColor = containerColor,
                contentWindowInsets = insets,
                topBar = {
                    if (belowBar != null || subtitle != null) {
                        val backdrop = checkNotNull(LocalManagerCouiBodyBackdrop.current)
                        ManagerCouiCompactHeader(
                            backdrop = backdrop,
                            title = {
                                Column {
                                    ManagerCompactTitle(title)
                                    if (!subtitle.isNullOrBlank()) {
                                        Text(
                                            text = subtitle,
                                            style = rememberCouiTextStyle(CouiTextKind.ItemSummary),
                                            color = CouiTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            },
                            navigationIcon = { navigationIcon?.invoke() },
                            actions = actions,
                            windowInsets = insets,
                            belowTitle = { belowBar?.invoke() },
                        )
                    } else {
                        ManagerTopAppBar(
                            title = title,
                            navigationIcon = { navigationIcon?.invoke() },
                            actions = actions,
                            windowInsets = insets,
                        )
                    }
                },
                floatingActionButton = floatingActionButton,
                snackbarHost = { CouiSnackBarHost(hostState = snackbarHostState) },
            ) { padding ->
                val baseModifier = Modifier
                    .fillMaxSize()
                    .let { if (scrollable) it.managerVerticalScroll(scrollState, Modifier.padding(padding)) else it.padding(padding) }
                    .padding(contentPadding)
                Box(modifier = Modifier.fillMaxSize()) {
                    movableContent(baseModifier)
                }
            }
            return@CompositionLocalProvider
        }

        ExpressiveScaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = containerColor,
            contentWindowInsets = insets,
            topBarScrollBehavior = couiScrollBehavior,
            topBar = {
                ManagerLargeTopAppBar(
                    title = title,
                    navigationIcon = { navigationIcon?.invoke() },
                    actions = actions,
                    windowInsets = insets,
                    scrollBehavior = couiScrollBehavior,
                )
            },
            floatingActionButton = floatingActionButton,
            snackbarHost = { CouiSnackBarHost(hostState = snackbarHostState) },
        ) { padding ->
            val page = Modifier
                .fillMaxSize()
                .nestedScroll(couiScrollBehavior.nestedScrollConnection)
            val baseModifier = if (scrollable) {
                page.managerVerticalScroll(scrollState, Modifier.padding(padding).padding(top = topSpacing))
                    .padding(contentPadding)
            } else {
                page
                    .padding(padding)
                    .padding(top = topSpacing)
                    .padding(contentPadding)
            }
            Box(modifier = Modifier.fillMaxSize()) {
                movableContent(baseModifier)
            }
        }
    }
}
