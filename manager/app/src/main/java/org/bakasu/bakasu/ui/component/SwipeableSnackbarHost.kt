package org.bakasu.bakasu.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.text.CouiTextKind
import com.itos.coui.theme.CouiTheme
import org.bakasu.bakasu.ui.component.coui.rememberCouiTextStyle
import org.bakasu.bakasu.ui.util.LocalSnackbarHost

@Composable
fun SwipeableSnackbarHost(
    modifier: Modifier = Modifier,
    hostState: SnackbarHostState = LocalSnackbarHost.current,
    snackbar: @Composable (SnackbarData) -> Unit = { data ->
        val colors = CouiTheme.colorScheme
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .widthIn(max = 480.dp)
                .clip(CouiPageDefaults.shape)
                .background(colors.onSurface)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = data.visuals.message,
                style = rememberCouiTextStyle(CouiTextKind.ItemSummary),
                color = colors.surface,
                modifier = Modifier.weight(1f),
            )
            data.visuals.actionLabel?.let { label ->
                Text(
                    text = label,
                    style = rememberCouiTextStyle(CouiTextKind.ItemSummary),
                    color = colors.controlAccent,
                    modifier = Modifier.clickable { data.performAction() },
                )
            }
        }
    },
) {
    val state = rememberSwipeToDismissBoxState()

    SwipeToDismissBox(
        state = state,
        backgroundContent = {},
        onDismiss = {
            hostState.currentSnackbarData?.dismiss()
        },
    ) {
        SnackbarHost(
            modifier = modifier,
            hostState = hostState,
            snackbar = snackbar,
        )
    }

    LaunchedEffect(hostState.currentSnackbarData) {
        if (hostState.currentSnackbarData == null) return@LaunchedEffect

        state.snapTo(SwipeToDismissBoxValue.Settled)
    }
}
