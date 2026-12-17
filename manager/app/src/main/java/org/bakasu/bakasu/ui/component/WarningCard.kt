package org.bakasu.bakasu.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.Close
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.itos.coui.layout.CouiPageDefaults
import org.bakasu.bakasu.ui.component.coui.CouiCardFrame
import org.bakasu.bakasu.ui.util.appStringResource

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WarningCard(
    modifier: Modifier = Modifier,
    renderBackground: Boolean = true,
    shape: Shape = CouiPageDefaults.shape,
    message: String,
    color: Color? = null,
    onClick: (() -> Unit)? = null,
    onClose: (() -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    content: (@Composable () -> Unit) = {},
) {
    WarningCardInner(
        modifier = modifier,
        renderBackground = renderBackground,
        shape = shape,
        content = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMediumEmphasized,
                modifier = Modifier.wrapContentHeight(Alignment.CenterVertically),
            )
        },
        color = color,
        end = content,
        onClick = onClick,
        onClose = onClose,
        icon = icon,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WarningCard(
    modifier: Modifier = Modifier,
    renderBackground: Boolean = true,
    shape: Shape = CouiPageDefaults.shape,
    message: AnnotatedString,
    color: Color? = null,
    onClick: (() -> Unit)? = null,
    onClose: (() -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    content: (@Composable () -> Unit) = {},
) {
    WarningCardInner(
        modifier = modifier,
        renderBackground = renderBackground,
        shape = shape,
        content = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMediumEmphasized,
                modifier = Modifier.wrapContentHeight(Alignment.CenterVertically),
            )
        },
        color = color,
        end = content,
        onClick = onClick,
        onClose = onClose,
        icon = icon,
    )
}

@Composable
private fun WarningCardInner(
    modifier: Modifier = Modifier,
    renderBackground: Boolean = true,
    shape: Shape = CouiPageDefaults.shape,
    end: (@Composable () -> Unit),
    color: Color? = null,
    onClick: (() -> Unit)? = null,
    onClose: (() -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    content: (@Composable () -> Unit),
) {
    val containerColor = color ?: MaterialTheme.colorScheme.errorContainer
    val contentColor = if (color == null) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        contentColorFor(color)
    }

    CouiCardFrame(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        containerColor = containerColor,
        contentColor = contentColor,
        renderBackgroundBlur = renderBackground,
        onClick = onClick,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (icon != null) {
                    icon()
                    Spacer(Modifier.width(12.dp))
                }
                androidx.compose.foundation.layout.Box(modifier = Modifier.weight(1f)) {
                    content()
                }
                if (onClose != null) {
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.TwoTone.Close,
                        contentDescription = appStringResource(android.R.string.cancel),
                        modifier = Modifier
                            .clickable { onClose() }
                            .size(18.dp),
                    )
                }
                end()
            }
        }
    }
}

@Preview
@Composable
private fun WarningCardPreview() {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        WarningCard(message = "Warning message")
        WarningCard(message = "Warning message", onClose = {})
        WarningCard(
            message = "Warning message ",
            color = MaterialTheme.colorScheme.inverseSurface,
            icon = {},
        )
    }
}
