package org.bakasu.bakasu.ui.component

import android.os.Environment
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.CheckCircle
import androidx.compose.material.icons.twotone.Error
import androidx.compose.material.icons.twotone.Refresh
import androidx.compose.material.icons.twotone.Save
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch
import org.bakasu.bakasu.R
import org.bakasu.bakasu.ui.component.coui.CouiSnackBarHost
import org.bakasu.bakasu.ui.component.coui.ExpressiveScaffold
import org.bakasu.bakasu.ui.component.coui.ManagerFloatingActionButton
import org.bakasu.bakasu.ui.component.coui.ManagerLargeTopAppBar
import org.bakasu.bakasu.ui.component.coui.ManagerTopBarButton
import org.bakasu.bakasu.ui.component.coui.ManagerTopBarScrollBehavior
import org.bakasu.bakasu.ui.component.coui.managerVerticalScroll
import org.bakasu.bakasu.ui.component.coui.rememberManagerTopBarScrollBehavior
import org.bakasu.bakasu.ui.component.settings.AppBackButton
import org.bakasu.bakasu.ui.theme.CardConfig
import org.bakasu.bakasu.ui.theme.monospaceFontFamily
import org.bakasu.bakasu.ui.util.LocalSnackbarHost
import org.bakasu.bakasu.ui.util.appStringResource
import org.bakasu.bakasu.ui.util.showReplacingSnackbar
import org.bakasu.bakasu.ui.viewmodel.FlashState
import org.bakasu.bakasu.ui.viewmodel.FlashingStatus
import org.koin.compose.koinInject

private val flashCardHorizontalPadding = 16.dp
private val flashCardSpacing = 8.dp

@Composable
fun FlashOutputScreen(
    state: FlashState,
    logFilePrefix: String,
    onBack: () -> Unit,
    onReboot: () -> Unit,
    logContent: String = state.output,
    headerContent: (@Composable () -> Unit)? = null,
) {
    val snackbarHost = LocalSnackbarHost.current
    val cardConfig: CardConfig = koinInject()
    val savedTemplate = appStringResource(R.string.log_saved)
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val scrollBehavior = rememberManagerTopBarScrollBehavior()
    val canGoBack = state.status != FlashingStatus.FLASHING
    val cardBackgroundEnabled = cardConfig.flashCardBackgroundEnabled
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val rebootLabel = appStringResource(R.string.reboot)

    ExpressiveScaffold(
        topBar = {
            FlashOutputTopBar(
                status = state.status,
                successTitleRes = state.successTitleRes,
                onBack = { if (canGoBack) onBack() },
                onSave = {
                    scope.launch {
                        val date = SimpleDateFormat("yyyy-MM-dd-HH-mm-ss", Locale.getDefault()).format(Date())
                        val file = File(
                            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                            "${logFilePrefix}_$date.log",
                        )
                        file.writeText(logContent)
                        snackbarHost.showReplacingSnackbar(savedTemplate.format(file.absolutePath))
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            if (state.showReboot) {
                ManagerFloatingActionButton(
                    modifier = Modifier.padding(bottom = navBarBottom),
                    onClick = onReboot,
                    expanded = true,
                    icon = { Icon(Icons.TwoTone.Refresh, contentDescription = rebootLabel) },
                    label = rebootLabel,
                )
            }
        },
        snackbarHost = {
            CouiSnackBarHost(
                hostState = snackbarHost,
                modifier = Modifier.padding(bottom = navBarBottom),
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        topBarScrollBehavior = scrollBehavior,
    ) { padding ->
        KeyEventBlocker { it.key == Key.VolumeDown || it.key == Key.VolumeUp }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .padding(top = padding.calculateTopPadding()),
        ) {
            headerContent?.invoke()
            Box(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .managerVerticalScroll(scrollState),
            ) {
                LaunchedEffect(state.output) { scrollState.animateScrollTo(scrollState.maxValue) }
                Column(Modifier.fillMaxWidth()) {
                    CatalogCard(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = flashCardHorizontalPadding),
                        backgroundEnabled = cardBackgroundEnabled,
                    ) {
                        Text(
                            state.output,
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = monospaceFontFamily(),
                        )
                    }
                    FlashCompletionCard(state, cardBackgroundEnabled)
                    Spacer(Modifier.height(navBarBottom + 88.dp))
                }
            }
        }
    }
}

@Composable
private fun FlashCompletionCard(state: FlashState, backgroundEnabled: Boolean) {
    if (state.status == FlashingStatus.FLASHING) return

    val succeeded = state.status == FlashingStatus.SUCCESS
    val titleRes = if (succeeded) {
        state.successTitleRes ?: state.status.resId
    } else {
        state.status.resId
    }
    val accent = if (succeeded) {
        MaterialTheme.colorScheme.tertiary
    } else {
        MaterialTheme.colorScheme.error
    }

    CatalogCard(
        Modifier
            .fillMaxWidth()
            .padding(
                start = flashCardHorizontalPadding,
                end = flashCardHorizontalPadding,
                top = flashCardSpacing,
            ),
        backgroundEnabled = backgroundEnabled,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = if (succeeded) Icons.TwoTone.CheckCircle else Icons.TwoTone.Error,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = appStringResource(titleRes),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = accent,
            )
        }
    }
}

@Composable
private fun FlashOutputTopBar(
    status: FlashingStatus,
    successTitleRes: Int?,
    onBack: () -> Unit,
    onSave: () -> Unit,
    scrollBehavior: ManagerTopBarScrollBehavior,
) {
    val color = when (status) {
        FlashingStatus.FLASHING -> MaterialTheme.colorScheme.primary
        FlashingStatus.SUCCESS -> MaterialTheme.colorScheme.tertiary
        FlashingStatus.FAILED -> MaterialTheme.colorScheme.error
    }
    val titleRes = if (status == FlashingStatus.SUCCESS) {
        successTitleRes ?: status.resId
    } else {
        status.resId
    }
    ManagerLargeTopAppBar(
        title = {
            Text(
                appStringResource(titleRes),
                color = color,
            )
        },
        navigationIcon = { AppBackButton(onClick = onBack) },
        actions = {
            ManagerTopBarButton(onClick = onSave) {
                Icon(Icons.TwoTone.Save, appStringResource(R.string.save_log))
            }
        },
        scrollBehavior = scrollBehavior,
    )
}
