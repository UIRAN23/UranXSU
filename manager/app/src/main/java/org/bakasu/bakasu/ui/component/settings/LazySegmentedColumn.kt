package org.bakasu.bakasu.ui.component.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
inline fun <T> LazyListScope.lazySegmentColumn(
    items: List<T>,
    title: String? = null,
    noHorizontalPadding: Boolean = false,
    noinline key: ((index: Int, item: T) -> Any)? = null,
    crossinline contentType: (index: Int, item: T) -> Any? = { _, _ -> null },
    @Suppress("UNUSED_PARAMETER")
    itemSpacing: Dp = ListItemDefaults.SegmentedGap,
    crossinline itemContent: @Composable LazyItemScope.(index: Int, item: T) -> Unit,
) {
    if (title != null) {
        item {
            val colors = CouiPageDefaults.themeColors(CouiTheme.isDark)
            Text(
                text = title,
                style = rememberCouiTextStyle(CouiTextKind.GroupTitle),
                color = colors.summary,
                modifier = Modifier.padding(
                    top = 8.dp,
                    start = if (noHorizontalPadding) CouiPageDefaults.rowPadding else ScreenEdgePadding + CouiPageDefaults.rowPadding,
                    end = if (noHorizontalPadding) CouiPageDefaults.rowPadding else ScreenEdgePadding + CouiPageDefaults.rowPadding,
                    bottom = 8.dp,
                ),
            )
        }
    }

    items(
        count = items.size,
        key = if (key != null) { index: Int -> key(index, items[index]) } else null,
        contentType = { index: Int -> contentType(index, items[index]) },
    ) { index ->
        val item = items[index]
        val isFirst = index == 0
        val isLast = index == items.lastIndex
        val radius = CouiPageDefaults.shape.radius
        val shape = if (items.size == 1) {
            CouiPageDefaults.shape
        } else {
            RoundedCornerShape(
                topStart = if (isFirst) radius else 0.dp,
                topEnd = if (isFirst) radius else 0.dp,
                bottomStart = if (isLast) radius else 0.dp,
                bottomEnd = if (isLast) radius else 0.dp,
            )
        }
        val horizontalPadding = if (noHorizontalPadding) 0.dp else ScreenEdgePadding

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding),
        ) {
            CouiListSurface(
                shape = shape,
                isOnBackground = !noHorizontalPadding,
            ) {
                if (!isFirst) {
                    CouiDivider(startIndent = CouiPageDefaults.rowPadding)
                }
                CompositionLocalProvider(
                    LocalSegmentedItemShape provides shape,
                    LocalCouiItemEdges provides couiGroupItemEdges(first = isFirst, last = isLast),
                ) {
                    itemContent(index, item)
                }
            }
        }
    }
}
