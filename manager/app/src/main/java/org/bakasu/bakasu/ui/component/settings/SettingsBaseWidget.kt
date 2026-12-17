package org.bakasu.bakasu.ui.component.settings

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.text.CouiTextKind
import com.itos.coui.theme.CouiTheme
import org.bakasu.bakasu.ui.component.coui.LocalCouiItemEdges
import org.bakasu.bakasu.ui.component.coui.LocalCouiListSurface
import org.bakasu.bakasu.ui.component.coui.couiCardSurface
import org.bakasu.bakasu.ui.component.coui.rememberCouiTextStyle
import org.bakasu.bakasu.ui.theme.CardConfig
import org.bakasu.bakasu.ui.theme.ThemeConfig
import org.bakasu.bakasu.ui.util.LocalBackgroundBlurProvided
import org.koin.compose.koinInject

val LocalSegmentedItemShape = compositionLocalOf<Shape> { CouiPageDefaults.shape }

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SettingsBaseWidget(
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconColor: Color? = null,
    iconPlaceholder: Boolean = true,
    iconSize: Dp = 24.dp,
    title: String?,
    titleStyle: TextStyle = rememberCouiTextStyle(CouiTextKind.ItemTitle),
    description: String? = null,
    descriptionColor: Color? = null,
    descriptionStyle: TextStyle = rememberCouiTextStyle(CouiTextKind.ItemSummary),
    enabled: Boolean = true,
    isError: Boolean = false,
    selected: Boolean = false,
    isOnBackground: Boolean = true,
    fillMaxWidth: Boolean = true,
    onClick: ((Offset) -> Unit)? = null,
    onLongClick: ((Offset) -> Unit)? = null,
    clickHaptic: HapticFeedbackType? = HapticFeedbackType.ContextClick,
    leadingContent: (@Composable () -> Unit)? = null,
    foreContent: (@Composable RowScope.() -> Unit)? = null,
    descriptionColumnContent: (@Composable ColumnScope.() -> Unit)? = null,
    containerColor: Color? = null,
    contentPadding: PaddingValues? = null,
    contentColor: Color? = null,
    trailingContent: (@Composable BoxScope.(interactionSource: MutableInteractionSource) -> Unit)? = null,
) {
    val themeConfig: ThemeConfig = koinInject()
    val cardConfig: CardConfig = koinInject()
    val hapticFeedback = LocalHapticFeedback.current
    val couiColors = CouiPageDefaults.themeColors(CouiTheme.isDark)
    val edges = LocalCouiItemEdges.current
    val insideCouiSurface = LocalCouiListSurface.current
    val blurProvided = LocalBackgroundBlurProvided.current
    val baseShape = LocalSegmentedItemShape.current
    val interactionSource = remember { MutableInteractionSource() }
    val alpha = if (enabled) 1f else 0.38f

    val baseContentColor = contentColor
        ?: if (containerColor != null) {
            MaterialTheme.colorScheme.contentColorFor(containerColor)
        } else {
            couiColors.title
        }

    val resolvedIconColor = iconColor ?: baseContentColor
    val finalDescriptionColor = when {
        isError -> MaterialTheme.colorScheme.error
        descriptionColor != null -> descriptionColor
        else -> couiColors.summary
    }

    val resolvedPadding = contentPadding ?: edges.contentPadding

    val baseModifier = (if (fillMaxWidth) modifier.fillMaxWidth() else modifier)
        .defaultMinSize(minHeight = CouiPageDefaults.rowMinHeight + edges.top + edges.bottom)

    val surfaceBgModifier = when {
        !insideCouiSurface -> baseModifier.couiCardSurface(
            shape = baseShape,
            containerColor = containerColor,
            isOnBackground = isOnBackground,
        )

        containerColor != null -> {
            val tint = if (isOnBackground && (cardConfig.isCustomBackgroundEnabled || themeConfig.isEnableBlurExp)) {
                containerColor.copy(alpha = cardConfig.cardAlpha)
            } else {
                containerColor
            }
            if (isOnBackground && themeConfig.isEnableBlurExp && !blurProvided) {
                baseModifier.couiCardSurface(shape = baseShape, containerColor = containerColor, isOnBackground = true)
            } else {
                baseModifier.background(tint)
            }
        }

        selected -> baseModifier.background(couiColors.accent.copy(alpha = 0.12f))

        else -> baseModifier
    }

    var touchPoint by remember { mutableStateOf(Offset.Zero) }
    val clickable = onClick != null || onLongClick != null
    val interactiveModifier = if (clickable) {
        surfaceBgModifier
            .couiButtonFeedback(
                interactionSource = interactionSource,
                enabled = enabled,
                list = true,
            )
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        touchPoint = awaitFirstDown(requireUnconsumed = false).position
                    }
                }
            }
            .combinedClickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    clickHaptic?.let(hapticFeedback::performHapticFeedback)
                    onClick?.invoke(touchPoint)
                },
                onLongClick = onLongClick?.let { callback ->
                    {
                        clickHaptic?.let(hapticFeedback::performHapticFeedback)
                        callback(touchPoint)
                    }
                },
            )
    } else {
        surfaceBgModifier.then(if (!enabled) Modifier.semantics { disabled() } else Modifier)
    }

    val finalLeadingContent: (@Composable () -> Unit)? =
        if (leadingContent == null && icon == null) {
            null
        } else {
            {
                leadingContent?.invoke()
                if (icon != null || (iconPlaceholder && leadingContent == null)) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .alpha(alpha),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (icon != null) {
                            Icon(
                                imageVector = icon,
                                modifier = Modifier.size(iconSize),
                                contentDescription = null,
                                tint = resolvedIconColor,
                            )
                        } else {
                            Spacer(modifier = Modifier.size(24.dp))
                        }
                    }
                }
            }
        }

    val supportingContent: (@Composable () -> Unit) = {
        Column {
            description?.let { text ->
                Text(
                    text = text,
                    style = descriptionStyle,
                    modifier = Modifier.alpha(alpha),
                )
            }
            descriptionColumnContent?.invoke(this)
        }
    }

    val trailing: (@Composable () -> Unit)? = trailingContent?.let {
        {
            Box(
                modifier = Modifier.alpha(alpha),
                contentAlignment = Alignment.Center,
            ) {
                CompositionLocalProvider(LocalContentColor provides couiColors.summary) {
                    ProvideTextStyle(rememberCouiTextStyle(CouiTextKind.ItemValue)) {
                        it(interactionSource)
                    }
                }
            }
        }
    }

    val headline: @Composable () -> Unit = {
        Box(modifier = Modifier.alpha(alpha)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                title?.let {
                    Text(
                        text = it,
                        style = titleStyle,
                    )
                }
                foreContent?.invoke(this)
            }
        }
    }

    val hasContent = title != null ||
        description != null ||
        descriptionColumnContent != null ||
        foreContent != null

    CompositionLocalProvider(LocalContentColor provides baseContentColor) {
        Layout(
            content = {
                finalLeadingContent?.let { content ->
                    Box { content() }
                }
                if (hasContent) {
                    Box {
                        Column {
                            headline()
                            CompositionLocalProvider(LocalContentColor provides finalDescriptionColor) {
                                supportingContent()
                            }
                        }
                    }
                }
                trailing?.invoke()
            },
            modifier = interactiveModifier.padding(resolvedPadding),
        ) { measurables, constraints ->
            var index = 0
            val leading = if (finalLeadingContent != null) measurables[index++] else null
            val content = if (hasContent) measurables[index++] else null
            val trailingMeasurable = if (trailing != null) measurables[index] else null
            val spacing = 12.dp.roundToPx()
            val slotConstraints = constraints.copy(minWidth = 0, minHeight = 0)
            val leadingPlaceable = leading?.measure(slotConstraints)
            val trailingPlaceable = trailingMeasurable?.measure(slotConstraints)
            val occupiedWidth = (leadingPlaceable?.width ?: 0) + (trailingPlaceable?.width ?: 0)
            val gapCount = (if (leadingPlaceable != null) 1 else 0) +
                (if (trailingPlaceable != null) 1 else 0)
            val contentMaxWidth =
                (constraints.maxWidth - occupiedWidth - spacing * gapCount).coerceAtLeast(0)
            val contentPlaceable = content?.measure(
                slotConstraints.copy(minWidth = contentMaxWidth, maxWidth = contentMaxWidth),
            )
            val width = constraints.maxWidth
            val height = maxOf(
                leadingPlaceable?.height ?: 0,
                contentPlaceable?.height ?: 0,
                trailingPlaceable?.height ?: 0,
            ).coerceIn(constraints.minHeight, constraints.maxHeight)
            layout(width, height) {
                var x = 0
                leadingPlaceable?.placeRelative(x, (height - leadingPlaceable.height) / 2)
                if (leadingPlaceable != null) x += leadingPlaceable.width + spacing
                contentPlaceable?.placeRelative(x, (height - contentPlaceable.height) / 2)
                if (trailingPlaceable != null) {
                    trailingPlaceable.placeRelative(
                        width - trailingPlaceable.width,
                        (height - trailingPlaceable.height) / 2,
                    )
                }
            }
        }
    }
}
