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
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Item
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.rememberCouiTextStyle as couiTextStyle
import com.itos.coui.theme.CouiPresets
import com.itos.coui.theme.CouiTheme
import org.bakasu.bakasu.ui.theme.CardConfig
import org.bakasu.bakasu.ui.theme.ThemeConfig
import org.bakasu.bakasu.ui.theme.renderBackgroundBlur
import org.bakasu.bakasu.ui.util.LocalBackgroundBlurProvided
import org.koin.compose.koinInject

val LocalCouiListSurface = staticCompositionLocalOf { false }
val LocalCouiListIconScale = staticCompositionLocalOf { 1f }
private val CouiGroupEdgePadding = 2.dp
val LocalCouiItemEdges = staticCompositionLocalOf { CouiItemEdges() }

data class CouiItemEdges(val top: Dp = 0.dp, val bottom: Dp = 0.dp) {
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

fun couiGroupItemEdges(first: Boolean, last: Boolean): CouiItemEdges = CouiItemEdges(
    top = if (first && !last) CouiGroupEdgePadding else 0.dp,
    bottom = if (last && !first) CouiGroupEdgePadding else 0.dp,
)

/** COUI's typography metrics overlaid with the app's active font family / high-contrast shadows. */
@Composable
fun rememberCouiTextStyle(kind: CouiTextKind): TextStyle {
    val style = couiTextStyle(kind)
    val base = MaterialTheme.typography.bodyLarge
    return style.copy(
        fontFamily = base.fontFamily ?: style.fontFamily,
        shadow = base.shadow ?: style.shadow,
    )
}

/**
 * Shared COUI surface modifier that cleanly wires BakaSU's experimental custom background blur
 * (`isEnableBlurExp`) underneath COUI cards without opaque fills covering the blurred layer.
 */
@Composable
fun Modifier.couiCardSurface(
    shape: Shape = CouiPageDefaults.shape,
    containerColor: Color? = null,
    isOnBackground: Boolean = true,
): Modifier {
    val themeConfig: ThemeConfig = koinInject()
    val cardConfig: CardConfig = koinInject()
    val blurAlreadyProvided = LocalBackgroundBlurProvided.current
    val opaquePresetCard = if (CouiTheme.isDark) CouiPresets.Dark.card else CouiPresets.Light.card
    val customBgActive = cardConfig.isCustomBackgroundEnabled && themeConfig.customBackgroundUri != null

    return if (isOnBackground && themeConfig.isEnableBlurExp && !blurAlreadyProvided) {
        this
            .clip(shape)
            .renderBackgroundBlur(tintColor = containerColor ?: opaquePresetCard)
    } else {
        val fill = when {
            containerColor != null && isOnBackground && customBgActive -> containerColor.copy(alpha = cardConfig.cardAlpha)
            containerColor != null -> containerColor
            else -> CouiPageDefaults.themeColors(CouiTheme.isDark).card
        }
        this
            .clip(shape)
            .background(fill)
    }
}

@Composable
fun CouiListSurface(
    modifier: Modifier = Modifier,
    shape: Shape = CouiPageDefaults.shape,
    containerColor: Color? = null,
    isOnBackground: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val themeConfig: ThemeConfig = koinInject()
    val blurProvided = LocalBackgroundBlurProvided.current || (isOnBackground && themeConfig.isEnableBlurExp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .couiCardSurface(
                shape = shape,
                containerColor = containerColor,
                isOnBackground = isOnBackground,
            ),
    ) {
        CompositionLocalProvider(
            LocalCouiListSurface provides true,
            LocalBackgroundBlurProvided provides blurProvided,
        ) {
            content()
        }
    }
}

@Composable
fun CouiCard(
    modifier: Modifier = Modifier,
    shape: Shape = CouiPageDefaults.shape,
    containerColor: Color? = null,
    isOnBackground: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    CouiListSurface(
        modifier = modifier,
        shape = shape,
        containerColor = containerColor,
        isOnBackground = isOnBackground,
        content = content,
    )
}

@Composable
fun CouiListGroup(
    modifier: Modifier = Modifier,
    title: String = "",
    footer: String = "",
    isOnBackground: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = CouiPageDefaults.themeColors(CouiTheme.isDark)
    Column(modifier = modifier.fillMaxWidth()) {
        if (title.isNotEmpty()) {
            Text(
                text = title,
                style = rememberCouiTextStyle(CouiTextKind.GroupTitle),
                color = colors.summary,
                modifier = Modifier.padding(
                    start = CouiPageDefaults.rowPadding,
                    end = CouiPageDefaults.rowPadding,
                    top = 6.dp,
                    bottom = 8.dp,
                ),
            )
        }
        CouiListSurface(isOnBackground = isOnBackground, content = content)
        if (footer.isNotEmpty()) {
            Text(
                text = footer,
                style = rememberCouiTextStyle(CouiTextKind.ItemSummary),
                color = colors.summary,
                modifier = Modifier.padding(
                    start = CouiPageDefaults.rowPadding,
                    end = CouiPageDefaults.rowPadding,
                    top = 8.dp,
                ),
            )
        }
    }
}

@Composable
fun CouiListItem(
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
            modifier = edges.applyMinHeight(
                if (highlighted) rowModifier.background(colors.accent.copy(alpha = 0.12f)) else rowModifier,
            ).then(interaction),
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
private fun CouiListTextStyle(
    kind: CouiTextKind,
    color: Color,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalContentColor provides color) {
        ProvideTextStyle(rememberCouiTextStyle(kind), content)
    }
}
