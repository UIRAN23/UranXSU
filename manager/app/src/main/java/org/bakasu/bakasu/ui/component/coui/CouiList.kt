package org.bakasu.bakasu.ui.component.coui

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Group
import com.itos.coui.layout.Item
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.rememberCouiTextStyle
import com.itos.coui.theme.CouiTheme
import org.bakasu.bakasu.ui.theme.ThemeConfig
import org.bakasu.bakasu.ui.theme.renderBackgroundBlur
import org.bakasu.bakasu.ui.util.LocalBackgroundBlurProvided
import org.koin.compose.koinInject

internal val LocalCouiListSurface = staticCompositionLocalOf { false }
internal val LocalCouiListIconScale = staticCompositionLocalOf { 1f }
private val CouiGroupEdgePadding = 2.dp
internal val LocalCouiItemEdges = staticCompositionLocalOf { CouiItemEdges() }

internal data class CouiItemEdges(val top: Dp = 0.dp, val bottom: Dp = 0.dp) {
    val contentPadding: PaddingValues
        get() = PaddingValues(
            start = CouiPageDefaults.rowPadding,
            top = CouiPageDefaults.contentPadding + top,
            end = CouiPageDefaults.rowPadding,
            bottom = CouiPageDefaults.contentPadding + bottom,
        )

    fun applyMinHeight(modifier: Modifier): Modifier = if (top == 0.dp && bottom == 0.dp) {
        modifier
    } else {
        modifier.defaultMinSize(minHeight = CouiPageDefaults.rowMinHeight + top + bottom)
    }
}

internal fun couiGroupItemEdges(first: Boolean, last: Boolean): CouiItemEdges = CouiItemEdges(
    top = if (first && !last) CouiGroupEdgePadding else 0.dp,
    bottom = if (last && !first) CouiGroupEdgePadding else 0.dp,
)

@Composable
internal fun CouiListGroup(
    modifier: Modifier = Modifier,
    title: String = "",
    footer: String = "",
    content: @Composable () -> Unit,
) {
    val themeConfig = koinInject<ThemeConfig>()
    val alreadyBlurred = LocalBackgroundBlurProvided.current
    val baseColors = CouiPageDefaults.themeColors(CouiTheme.isDark)
    val useExpBlur = themeConfig.isEnableBlurExp && !alreadyBlurred
    val groupColors = if (useExpBlur) {
        baseColors.copy(card = Color.Transparent)
    } else {
        baseColors
    }

    Group(
        modifier = modifier.layout { measurable, constraints ->
            val margin = CouiPageDefaults.horizontalMargin.roundToPx()
            val spacing = if (title.isEmpty()) CouiPageDefaults.groupSpacing else CouiPageDefaults.categoryTopSpacing
            val top = spacing.roundToPx()
            val group = measurable.measure(constraints.offset(horizontal = margin * 2, vertical = top))
            layout(group.width - margin * 2, group.height - top) {
                group.placeRelative(-margin, -top)
            }
        },
        title = title,
        footer = footer,
        colors = groupColors,
    ) {
        if (useExpBlur) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CouiPageDefaults.shape)
                    .renderBackgroundBlur(baseColors.card),
            ) {
                CompositionLocalProvider(
                    LocalCouiListSurface provides true,
                    LocalBackgroundBlurProvided provides true,
                    content = content,
                )
            }
        } else {
            CompositionLocalProvider(LocalCouiListSurface provides true, content = content)
        }
    }
}

@Composable
internal fun CouiListSurface(
    modifier: Modifier = Modifier,
    shape: Shape = CouiPageDefaults.shape,
    renderBackgroundBlur: Boolean = true,
    content: @Composable () -> Unit,
) {
    val themeConfig = koinInject<ThemeConfig>()
    val alreadyBlurred = LocalBackgroundBlurProvided.current
    val useExpBlur = renderBackgroundBlur && themeConfig.isEnableBlurExp && !alreadyBlurred
    val cardColor = CouiPageDefaults.themeColors(CouiTheme.isDark).card

    val surfaceModifier = modifier
        .fillMaxWidth()
        .clip(shape)
        .let {
            if (useExpBlur) {
                it.renderBackgroundBlur(cardColor)
            } else {
                it.background(cardColor)
            }
        }

    Column(surfaceModifier) {
        CompositionLocalProvider(
            LocalCouiListSurface provides true,
            LocalBackgroundBlurProvided provides (alreadyBlurred || useExpBlur),
            content = content,
        )
    }
}

@Composable
fun CouiCard(
    modifier: Modifier = Modifier,
    renderBackgroundBlur: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val themeConfig = koinInject<ThemeConfig>()
    val alreadyBlurred = LocalBackgroundBlurProvided.current
    val useExpBlur = renderBackgroundBlur && themeConfig.isEnableBlurExp && !alreadyBlurred
    val cardColor = CouiPageDefaults.themeColors(CouiTheme.isDark).card

    val surfaceModifier = modifier
        .fillMaxWidth()
        .clip(CouiPageDefaults.shape)
        .let {
            if (useExpBlur) {
                it.renderBackgroundBlur(cardColor)
            } else {
                it.background(cardColor)
            }
        }

    Column(surfaceModifier) {
        CompositionLocalProvider(
            LocalCouiListSurface provides true,
            LocalBackgroundBlurProvided provides (alreadyBlurred || useExpBlur),
        ) {
            content()
        }
    }
}

@Composable
internal fun CouiListItem(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    selected: Boolean? = null,
    checked: Boolean? = null,
    role: Role? = null,
    highlightSelected: Boolean = true,
    hoverLocked: Boolean = false,
    headlineContent: @Composable () -> Unit,
    overlineContent: @Composable (() -> Unit)? = null,
    supportingContent: @Composable (() -> Unit)? = null,
    leadingContent: @Composable (() -> Unit)? = null,
    trailingContent: @Composable (() -> Unit)? = null,
) {
    val colors = CouiPageDefaults.themeColors(CouiTheme.isDark)
    val edges = LocalCouiItemEdges.current
    val titleColor = if (enabled) colors.title else colors.disabled
    val summaryColor = if (enabled) colors.summary else colors.disabled
    val nativeClick = onLongClick == null && interactionSource == null && role == null && !hoverLocked
    val interaction = if (!nativeClick && (onClick != null || onLongClick != null)) {
        val source = interactionSource ?: remember { MutableInteractionSource() }
        Modifier
            .semantics {
                selected?.let { this.selected = it }
                checked?.let { toggleableState = ToggleableState(it) }
            }
            .couiButtonFeedback(
                interactionSource = source,
                enabled = enabled,
                list = true,
                hoverLocked = hoverLocked,
            )
            .combinedClickable(
                interactionSource = source,
                indication = null,
                enabled = enabled,
                role = role ?: Role.Button,
                onLongClick = onLongClick,
                onClick = onClick ?: {},
            )
    } else {
        Modifier
    }
    val highlighted = enabled && ((selected == true && highlightSelected) || (checked == true && role != Role.Switch))
    val row: @Composable (Modifier) -> Unit = { rowModifier ->
        Item(
            modifier = edges
                .applyMinHeight(
                    if (highlighted) rowModifier.background(colors.accent.copy(alpha = 0.12f)) else rowModifier,
                )
                .then(interaction),
            contentPadding = edges.contentPadding,
            iconSize = Dp.Unspecified,
            icon = leadingContent?.let {
                {
                    CompositionLocalProvider(LocalContentColor provides titleColor) {
                        val scale = LocalCouiListIconScale.current
                        if (scale == 1f) it() else Box(Modifier.scale(scale)) { it() }
                    }
                }
            },
            onClick = onClick.takeIf { nativeClick },
            enabled = enabled,
            summary = supportingContent?.let {
                { CouiListTextStyle(CouiTextKind.ItemSummary, summaryColor, it) }
            },
            trailing = {
                trailingContent?.let { CouiListTextStyle(CouiTextKind.ItemValue, summaryColor, it) }
            },
            title = {
                overlineContent?.let { CouiListTextStyle(CouiTextKind.ItemSummary, summaryColor, it) }
                CouiListTextStyle(CouiTextKind.ItemTitle, titleColor, headlineContent)
            },
        )
    }

    if (LocalCouiListSurface.current) {
        row(modifier)
    } else {
        CouiListSurface(modifier) { row(Modifier) }
    }
}

@Composable
private fun CouiListTextStyle(kind: CouiTextKind, color: Color, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalContentColor provides color) {
        ProvideTextStyle(rememberCouiTextStyle(kind), content)
    }
}
