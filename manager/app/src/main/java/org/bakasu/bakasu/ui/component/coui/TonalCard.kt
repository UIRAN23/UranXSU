package org.bakasu.bakasu.ui.component.coui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.itos.coui.layout.Divider
import com.itos.coui.shape.CouiShape
import org.bakasu.bakasu.ui.theme.CardConfig
import org.bakasu.bakasu.ui.theme.ThemeConfig
import org.bakasu.bakasu.ui.theme.getCardElevation
import org.bakasu.bakasu.ui.theme.renderBackgroundBlur
import org.bakasu.bakasu.ui.util.LocalBackgroundBlurProvided
import org.koin.compose.koinInject

private val couiCardShape = CouiShape(18.dp)

@Composable
fun TonalCardDivider(color: Color = MaterialTheme.colorScheme.outlineVariant) {
    Divider(startIndent = 0.dp, endIndent = 0.dp, color = color)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TonalCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceBright,
    contentColor: Color = contentColorFor(containerColor),
    shape: Shape = couiCardShape,
    enabled: Boolean = true,
    renderBackgroundBlur: Boolean = true,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable () -> Unit,
) {
    val themeConfig = koinInject<ThemeConfig>()
    val cardConfig = koinInject<CardConfig>()
    val alreadyBlurred = LocalBackgroundBlurProvided.current
    val useExpBlur = renderBackgroundBlur && themeConfig.isEnableBlurExp && !alreadyBlurred

    val colors = CardDefaults.cardColors(
        containerColor = if (useExpBlur) Color.Transparent else containerColor.copy(alpha = cardConfig.cardAlpha),
        contentColor = contentColor,
        disabledContainerColor = if (useExpBlur) {
            Color.Transparent
        } else {
            containerColor.copy(alpha = cardConfig.cardAlpha * 0.38f)
        },
        disabledContentColor = contentColor.copy(alpha = 0.38f),
    )
    val elevation = getCardElevation()
    val blurModifier = if (useExpBlur) Modifier.clip(shape).renderBackgroundBlur(containerColor) else Modifier
    val currentContent by rememberUpdatedState(content)
    val slot = remember { movableContentOf { currentContent() } }

    CompositionLocalProvider(
        LocalBackgroundBlurProvided provides (alreadyBlurred || useExpBlur),
    ) {
        when {
            onLongClick != null -> Card(
                modifier = modifier
                    .then(blurModifier)
                    .clip(shape)
                    .combinedClickable(
                        enabled = enabled,
                        onClick = onClick ?: {},
                        onLongClick = onLongClick,
                        interactionSource = interactionSource,
                        indication = LocalIndication.current,
                    ),
                colors = colors,
                elevation = elevation,
                shape = shape,
            ) { slot() }

            onClick != null -> Card(
                onClick = onClick,
                modifier = modifier.then(blurModifier),
                enabled = enabled,
                colors = colors,
                elevation = elevation,
                shape = shape,
                interactionSource = interactionSource,
            ) { slot() }

            else -> Card(
                modifier = modifier.then(blurModifier),
                colors = colors,
                elevation = elevation,
                shape = shape,
            ) { slot() }
        }
    }
}
