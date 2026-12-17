package org.bakasu.bakasu.ui.component.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Divider as CouiDivider
import com.itos.coui.text.CouiTextKind
import com.itos.coui.theme.CouiTheme
import org.bakasu.bakasu.ui.component.coui.CouiListSurface
import org.bakasu.bakasu.ui.component.coui.LocalCouiItemEdges
import org.bakasu.bakasu.ui.component.coui.couiGroupItemEdges
import org.bakasu.bakasu.ui.component.coui.rememberCouiTextStyle
import org.bakasu.bakasu.ui.theme.ScreenEdgePadding

private const val PADDING_VERTICAL = 8

@DslMarker
annotation class SegmentedColumnDsl

@Immutable
data class SegmentedItemData(
    val key: Any?,
    val visible: Boolean,
    val customTopPadding: Dp? = null,
    val forceFlatTop: Boolean = false,
    val forceFlatBottom: Boolean = false,
    val content: @Composable (Shape) -> Unit,
)

@SegmentedColumnDsl
class SegmentedColumnScope {
    val items = mutableListOf<SegmentedItemData>()
    private var isInsideExpandableBody: Boolean = false
    private var parentVisibilityMask: Boolean = true

    fun item(
        key: Any? = null,
        visible: Boolean = true,
        topPadding: Dp? = null,
        forceFlatTop: Boolean = false,
        forceFlatBottom: Boolean = false,
        content: @Composable (Shape) -> Unit,
    ) {
        val resolvedForceFlatTop = forceFlatTop || isInsideExpandableBody
        val resolvedForceFlatBottom = forceFlatBottom || isInsideExpandableBody
        val resolvedVisible = visible && parentVisibilityMask

        items.add(
            SegmentedItemData(
                key = key ?: items.size,
                visible = resolvedVisible,
                customTopPadding = topPadding,
                forceFlatTop = resolvedForceFlatTop,
                forceFlatBottom = resolvedForceFlatBottom,
                content = content,
            ),
        )
    }

    fun expandableItem(
        animatedVisibility: Boolean = true,
        expanded: Boolean,
        topPadding: Dp? = null,
        topContent: @Composable (Shape) -> Unit,
        bottomContent: (SegmentedColumnScope.() -> Unit),
    ) {
        val previousInsideBody = isInsideExpandableBody
        val previousVisibilityMask = parentVisibilityMask

        item(
            visible = animatedVisibility,
            topPadding = topPadding,
            forceFlatBottom = expanded,
            content = topContent,
        )

        isInsideExpandableBody = true
        parentVisibilityMask = previousVisibilityMask && animatedVisibility && expanded

        val headerIndex = items.lastIndex
        bottomContent()

        if (!previousInsideBody) {
            val lastVisibleIndex = items.indexOfLast { it.visible }
            if (lastVisibleIndex >= headerIndex) {
                items[lastVisibleIndex] = items[lastVisibleIndex].copy(forceFlatBottom = false)
            }
        }

        isInsideExpandableBody = previousInsideBody
        parentVisibilityMask = previousVisibilityMask
    }
}

/**
 * Native COUI 17 grouped container that renders all visible items inside one continuous
 * COUI card (`CouiPageDefaults.shape`) separated by `CouiDivider`, with BakaSU's experimental
 * custom background blur (`isEnableBlurExp`) cleanly integrated behind the group surface.
 */
@Composable
fun SegmentedColumn(
    modifier: Modifier = Modifier,
    title: String = "",
    footer: String = "",
    contentPadding: PaddingValues = PaddingValues(
        horizontal = ScreenEdgePadding,
        vertical = PADDING_VERTICAL.dp,
    ),
    content: SegmentedColumnScope.() -> Unit,
) {
    val scope = SegmentedColumnScope().apply(content)
    val allItems = scope.items
    if (allItems.isEmpty()) return

    val firstVisibleIndex = allItems.indexOfFirst { it.visible }
    val lastVisibleIndex = allItems.indexOfLast { it.visible }
    if (firstVisibleIndex < 0) return

    val colors = CouiPageDefaults.themeColors(CouiTheme.isDark)
    val focusManager = LocalFocusManager.current

    Column(modifier = modifier.fillMaxWidth().padding(contentPadding)) {
        if (title.isNotEmpty()) {
            Text(
                text = title,
                style = rememberCouiTextStyle(CouiTextKind.GroupTitle),
                color = colors.summary,
                modifier = Modifier.padding(
                    start = CouiPageDefaults.rowPadding,
                    end = CouiPageDefaults.rowPadding,
                    top = 4.dp,
                    bottom = 8.dp,
                ),
            )
        }

        CouiListSurface(shape = CouiPageDefaults.shape) {
            allItems.forEachIndexed { index, itemData ->
                key(itemData.key ?: index) {
                    var hasFocus by remember { mutableStateOf(false) }

                    LaunchedEffect(itemData.visible) {
                        if (!itemData.visible && hasFocus) {
                            focusManager.clearFocus()
                        }
                    }

                    AnimatedVisibility(
                        visible = itemData.visible,
                        enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
                        exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut(),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            if (index > firstVisibleIndex) {
                                CouiDivider(startIndent = CouiPageDefaults.rowPadding)
                            }
                            val edges = couiGroupItemEdges(
                                first = index == firstVisibleIndex,
                                last = index == lastVisibleIndex,
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { hasFocus = it.hasFocus },
                            ) {
                                CompositionLocalProvider(
                                    LocalSegmentedItemShape provides RectangleShape,
                                    LocalCouiItemEdges provides edges,
                                ) {
                                    itemData.content(RectangleShape)
                                }
                            }
                        }
                    }
                }
            }
        }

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
