package org.bakasu.bakasu.ui.component.coui

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.shape.CouiShape
import com.itos.coui.theme.CouiTheme
import kotlinx.coroutines.launch
import org.bakasu.bakasu.ui.component.material.folkPressScale
import org.bakasu.bakasu.ui.theme.CardConfig
import org.bakasu.bakasu.ui.theme.LocalFolkWallpaperTokens
import org.bakasu.bakasu.ui.theme.ThemeConfig
import org.bakasu.bakasu.ui.theme.renderBackgroundBlur
import org.bakasu.bakasu.ui.util.LocalBackgroundBlurProvided
import org.koin.compose.koinInject

val CouiCardDefaultShape: Shape = CouiShape(18.dp)

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class)
@Composable
fun CouiCardFrame(
    modifier: Modifier = Modifier,
    shape: Shape = CouiPageDefaults.shape,
    containerColor: Color = Color.Unspecified,
    contentColor: Color = Color.Unspecified,
    renderBackgroundBlur: Boolean = true,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    bannerModel: Any? = null,
    bannerCacheKey: String? = null,
    bannerAlpha: Float = 0.25f,
    gradientAlpha: Float? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val themeConfig = koinInject<ThemeConfig>()
    val cardConfig = koinInject<CardConfig>()
    val colors = CouiPageDefaults.themeColors(CouiTheme.isDark)
    val alreadyBlurred = LocalBackgroundBlurProvided.current
    val tokens = LocalFolkWallpaperTokens.current

    val baseContainerColor = if (containerColor != Color.Unspecified) {
        containerColor
    } else {
        colors.card
    }
    val resolvedContainerColor = if (
        containerColor != Color.Unspecified &&
        tokens == null &&
        cardConfig.isCustomBackgroundEnabled &&
        baseContainerColor.alpha > 0.99f
    ) {
        baseContainerColor.copy(alpha = cardConfig.cardAlpha)
    } else {
        baseContainerColor
    }
    val resolvedContentColor = if (contentColor != Color.Unspecified) {
        contentColor
    } else if (containerColor == Color.Unspecified) {
        colors.title
    } else {
        contentColorFor(
            if (resolvedContainerColor == Color.Transparent) MaterialTheme.colorScheme.surface else resolvedContainerColor,
        )
    }

    val useExpBlur = renderBackgroundBlur && themeConfig.isEnableBlurExp && !alreadyBlurred
    val interactionSource = remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val bannerZoom = remember { Animatable(1f) }
    val context = LocalContext.current

    val interactiveModifier = if (onClick != null || onLongClick != null) {
        Modifier
            .folkPressScale(interactionSource)
            .clip(shape)
            .let { base ->
                if (useExpBlur) {
                    base.renderBackgroundBlur(resolvedContainerColor)
                } else {
                    base.background(resolvedContainerColor)
                }
            }
            .animateContentSize(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec())
            .couiButtonFeedback(interactionSource = interactionSource)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick?.invoke()
                },
                onLongClick = onLongClick?.let { handler ->
                    {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (bannerModel != null) {
                            scope.launch {
                                bannerZoom.animateTo(1.12f, animationSpec = tween(durationMillis = 160))
                                bannerZoom.animateTo(1f, animationSpec = tween(durationMillis = 320))
                            }
                        }
                        handler()
                    }
                },
            )
    } else {
        Modifier
            .clip(shape)
            .let { base ->
                if (useExpBlur) {
                    base.renderBackgroundBlur(resolvedContainerColor)
                } else {
                    base.background(resolvedContainerColor)
                }
            }
            .animateContentSize(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec())
    }

    Box(
        modifier = modifier.then(interactiveModifier),
    ) {
        if (bannerModel != null) {
            val model = remember(bannerModel, bannerCacheKey) {
                if (bannerCacheKey == null) {
                    bannerModel
                } else {
                    ImageRequest.Builder(context)
                        .data(bannerModel)
                        .memoryCacheKey(bannerCacheKey)
                        .build()
                }
            }
            val resolvedGradientAlpha = gradientAlpha ?: if (tokens != null) 0.5f else 0.78f
            val fadeColor = MaterialTheme.colorScheme.surface
            Box(Modifier.matchParentSize(), contentAlignment = Alignment.Center) {
                AsyncImage(
                    model = model,
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = bannerZoom.value
                            scaleY = bannerZoom.value
                        },
                    contentScale = ContentScale.Crop,
                    alpha = bannerAlpha,
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    fadeColor.copy(alpha = resolvedGradientAlpha * 0.65f),
                                    fadeColor.copy(alpha = resolvedGradientAlpha),
                                ),
                            ),
                        ),
                )
            }
        }
        CompositionLocalProvider(
            LocalBackgroundBlurProvided provides (alreadyBlurred || useExpBlur),
            LocalContentColor provides resolvedContentColor,
        ) {
            Box(content = content)
        }
    }
}
