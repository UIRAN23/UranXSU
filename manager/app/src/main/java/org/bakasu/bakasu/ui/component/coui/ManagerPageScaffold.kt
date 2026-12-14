package org.bakasu.bakasu.ui.component.coui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import org.bakasu.bakasu.ui.component.AppTopAppBar
import org.bakasu.bakasu.ui.component.SwipeableSnackbarHost
import org.bakasu.bakasu.ui.util.LocalSnackbarHost

/**
 * Shared COUI-styled page scaffold that keeps BakaSU's blurred background & top bar pipeline.
 */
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
    scrollBehavior: TopAppBarScrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(),
    scrollable: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(vertical = 8.dp),
    content: @Composable (Modifier) -> Unit,
) {
    val scrollState = rememberScrollState()
    CompositionLocalProvider(LocalSnackbarHost provides snackbarHostState) {
        Scaffold(
            modifier = modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(),
            topBar = {
                AppTopAppBar(
                    title = { Text(title) },
                    subtitle = subtitle?.let { { Text(it) } },
                    navigationIcon = navigationIcon ?: {},
                    actions = actions,
                    scrollBehavior = scrollBehavior,
                    belowBar = belowBar,
                )
            },
            floatingActionButton = floatingActionButton,
            snackbarHost = {
                SwipeableSnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.navigationBarsPadding(),
                )
            },
        ) { innerPadding ->
            val baseModifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
                .let { if (scrollable) it.verticalScroll(scrollState) else it }
                .padding(contentPadding)
            Box(modifier = Modifier.fillMaxSize()) {
                content(baseModifier)
            }
        }
    }
}
