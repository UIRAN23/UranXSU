package org.bakasu.bakasu.ui.component.coui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.itos.coui.shape.CouiShape
import org.bakasu.bakasu.ui.theme.CardConfig
import org.bakasu.bakasu.ui.theme.ThemeConfig
import org.bakasu.bakasu.ui.theme.getCardElevation
import org.bakasu.bakasu.ui.theme.renderBackgroundBlur
import org.bakasu.bakasu.ui.util.LocalBackgroundBlurProvided
import org.koin.compose.koinInject

val CouiCardDefaultShape: Shape = CouiShape(18.dp)

/**
 * ColorOS-styled card container that preserves BakaSU's card transparency, elevation, and
 * experimental background blur (`isEnableBlurExp`).
 */
@Composable
fun CouiCardFrame(
    modifier: Modifier = Modifier,
    shape: Shape = CouiCardDefaultShape,
    containerColor: Color = MaterialTheme.colorScheme.surfaceBright,
    contentColor: Color = contentColorFor(containerColor),
    renderBackgroundBlur: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val themeConfig = koinInject<ThemeConfig>()
    val cardConfig = koinInject<CardConfig>()
    val alreadyBlurred = LocalBackgroundBlurProvided.current
    val useExpBlur = renderBackgroundBlur && themeConfig.isEnableBlurExp && !alreadyBlurred

    val cardModifier = if (useExpBlur) {
        modifier.clip(shape).renderBackgroundBlur(containerColor)
    } else {
        modifier.clip(shape)
    }

    Card(
        modifier = cardModifier,
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = if (useExpBlur) Color.Transparent else containerColor.copy(alpha = cardConfig.cardAlpha),
            contentColor = contentColor,
        ),
        elevation = getCardElevation(),
    ) {
        CompositionLocalProvider(
            LocalBackgroundBlurProvided provides (alreadyBlurred || useExpBlur),
        ) {
            Box(content = content)
        }
    }
}
