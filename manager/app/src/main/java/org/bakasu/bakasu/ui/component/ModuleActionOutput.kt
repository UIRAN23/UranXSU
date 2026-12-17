package org.bakasu.bakasu.ui.component

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.Close
import androidx.compose.material.icons.twotone.Save
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import org.bakasu.bakasu.R
import org.bakasu.bakasu.ui.component.coui.CouiSnackBarHost
import org.bakasu.bakasu.ui.component.coui.ExpressiveScaffold
import org.bakasu.bakasu.ui.component.coui.ManagerFloatingActionButton
import org.bakasu.bakasu.ui.component.coui.ManagerLargeTopAppBar
import org.bakasu.bakasu.ui.component.coui.ManagerTopBarButton
import org.bakasu.bakasu.ui.component.coui.ManagerTopBarScrollBehavior
import org.bakasu.bakasu.ui.component.coui.rememberManagerOverscrollEffect
import org.bakasu.bakasu.ui.component.coui.rememberManagerTopBarScrollBehavior
import org.bakasu.bakasu.ui.component.coui.withoutTopPadding
import org.bakasu.bakasu.ui.component.settings.AppBackButton
import org.bakasu.bakasu.ui.theme.monospaceFontFamily
import org.bakasu.bakasu.ui.util.LocalSnackbarHost
import org.bakasu.bakasu.ui.util.appStringResource

@Composable
fun ModuleActionOutput(
    output: String,
    running: Boolean,
    title: String,
    onBack: () -> Unit,
    onSave: () -> Unit,
    result: String? = null,
    resultColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    val snackBarHost = LocalSnackbarHost.current
    val state = rememberLazyListState()
    val scrollBehavior = rememberManagerTopBarScrollBehavior()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    BackHandler(enabled = running) {}
    ExpressiveScaffold(
        topBar = {
            TopBar(
                isActionRunning = running,
                title = title,
                onBack = { if (!running) onBack() },
                onSave = onSave,
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            if (!running) {
                ManagerFloatingActionButton(
                    modifier = Modifier.padding(WindowInsets.navigationBars.asPaddingValues()),
                    onClick = onBack,
                    expanded = true,
                    icon = { Icon(Icons.TwoTone.Close, contentDescription = null) },
                    label = appStringResource(R.string.close),
                )
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        snackbarHost = { CouiSnackBarHost(hostState = snackBarHost) },
        topBarScrollBehavior = scrollBehavior,
    ) { innerPadding ->
        KeyEventBlocker {
            it.key == Key.VolumeDown || it.key == Key.VolumeUp
        }
        LaunchedEffect(output) {
            state.animateScrollToItem(1)
        }
        LazyColumn(
            state = state,
            modifier = Modifier
                .fillMaxSize(1f)
                .padding(innerPadding.withoutTopPadding())
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            overscrollEffect = rememberManagerOverscrollEffect(),
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding() + 12.dp,
                bottom = navBarBottom + 16.dp + if (!running) 64.dp else 0.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                CatalogCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    Text(
                        text = output,
                        fontSize = MaterialTheme.typography.bodySmall.fontSize,
                        fontFamily = monospaceFontFamily(),
                        lineHeight = MaterialTheme.typography.bodySmall.lineHeight,
                    )
                }
            }
            item {
                result?.let {
                    CatalogCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                it,
                                color = resultColor,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun TopBar(
    isActionRunning: Boolean,
    title: String,
    onBack: () -> Unit = {},
    onSave: () -> Unit = {},
    scrollBehavior: ManagerTopBarScrollBehavior,
) {
    ManagerLargeTopAppBar(
        title = title,
        scrollBehavior = scrollBehavior,
        navigationIcon = {
            AppBackButton(
                onClick = onBack,
            )
        },
        actions = {
            ManagerTopBarButton(
                onClick = onSave,
                enabled = !isActionRunning,
            ) {
                Icon(
                    imageVector = Icons.TwoTone.Save,
                    contentDescription = appStringResource(id = R.string.save_log),
                )
            }
        },
    )
}
