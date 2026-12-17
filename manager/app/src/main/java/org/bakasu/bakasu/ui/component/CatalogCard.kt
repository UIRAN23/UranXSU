package org.bakasu.bakasu.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.itos.coui.shape.CouiShape
import com.itos.coui.theme.CouiTheme
import org.bakasu.bakasu.R
import org.bakasu.bakasu.domain.model.ModuleReleaseAsset
import org.bakasu.bakasu.ui.component.coui.couiCardSurface
import org.bakasu.bakasu.ui.strings.appStringResource
import org.bakasu.bakasu.ui.viewmodel.formatFileSize

@Composable
fun CatalogCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    shape: Shape = CouiShape(16.dp),
    containerColor: Color? = null,
    backgroundEnabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .then(
                if (backgroundEnabled) {
                    Modifier.couiCardSurface(
                        shape = shape,
                        containerColor = containerColor,
                    )
                } else {
                    Modifier.clip(shape)
                },
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        CompositionLocalProvider(LocalContentColor provides CouiTheme.colorScheme.onSurface) {
            Column(Modifier.padding(contentPadding), content = content)
        }
    }
}

@Composable
fun CatalogCardHeading(title: String, leadingContent: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        leadingContent()
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun moduleAssetDetails(asset: ModuleReleaseAsset, format: Int = R.string.assert_support_content): String? {
    val size = asset.size?.let(::formatFileSize)
    return when {
        size != null && asset.downloadCount != null -> appStringResource(format, size, asset.downloadCount)
        size != null -> size
        asset.downloadCount != null -> appStringResource(R.string.repo_download_count, asset.downloadCount)
        else -> null
    }
}
