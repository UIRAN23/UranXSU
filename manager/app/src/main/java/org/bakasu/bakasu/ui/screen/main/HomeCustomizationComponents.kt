package org.bakasu.bakasu.ui.screen.main

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.Extension
import androidx.compose.material.icons.twotone.Link
import androidx.compose.material.icons.twotone.Security
import androidx.compose.material.icons.twotone.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.itos.coui.theme.CouiTheme
import java.io.File
import kotlin.math.roundToInt
import org.bakasu.bakasu.R
import org.bakasu.bakasu.data.customization.CustomizationState
import org.bakasu.bakasu.data.customization.SupportLinksStyle
import org.bakasu.bakasu.domain.model.HomeSystemInfo
import org.bakasu.bakasu.domain.model.KernelStatus
import org.bakasu.bakasu.ui.component.coui.CouiCardFrame
import org.bakasu.bakasu.ui.component.media.LocalFileMediaImage
import org.bakasu.bakasu.ui.component.settings.SegmentedColumn
import org.bakasu.bakasu.ui.component.settings.SettingsBaseWidget
import org.bakasu.bakasu.ui.navigation.Navigator
import org.bakasu.bakasu.ui.navigation.Route
import org.bakasu.bakasu.ui.screen.LabelText

/**
 * Editable ColorOS-styled working status banner card with optional photo/GIF background and badge.
 */
@Composable
fun WorkingStatusHeroCard(
    systemStatus: KernelStatus,
    customization: CustomizationState,
    onClick: () -> Unit,
) {
    val defaultWorkingTitle = when {
        systemStatus.isSafeMode -> stringResource(R.string.safe_mode)
        else -> stringResource(R.string.home_working)
    }
    val resolvedTitle = customization.workCardTitle.ifBlank { defaultWorkingTitle }

    val defaultBadge = if (systemStatus.lkmMode == true) "LKM" else "Built-in"
    val resolvedBadge = customization.workCardBadge.ifBlank { defaultBadge }

    val bannerFile = customization.workCardBannerPath?.let(::File)?.takeIf { it.isFile }
    val primaryColor = CouiTheme.colorScheme.controlAccent

    val cardBg = if (customization.workCardGradientEnabled && bannerFile == null) {
        primaryColor.copy(alpha = if (CouiTheme.isDark) 0.24f else 0.14f)
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }

    CouiCardFrame(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        containerColor = cardBg,
    ) {
        if (bannerFile != null) {
            LocalFileMediaImage(
                file = bannerFile,
                modifier = Modifier.matchParentSize(),
                alpha = customization.workCardBannerOpacity,
                contentScale = ContentScale.Crop,
                revision = customization.mediaRevision,
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                primaryColor.copy(alpha = 0.28f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )
        } else if (customization.workCardGradientEnabled) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                primaryColor.copy(alpha = 0.18f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.TwoTone.TaskAlt,
                    contentDescription = null,
                    tint = primaryColor,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = resolvedTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.weight(1f),
                )
                LabelText(
                    label = resolvedBadge,
                    containerColor = primaryColor,
                    contentColor = CouiTheme.colorScheme.onAccent,
                )
            }

            if (systemStatus.ksuVersion != null) {
                val versionLine = if (systemStatus.isPrBuild) {
                    stringResource(
                        R.string.home_working_version,
                        "${systemStatus.ksuVersion} (${stringResource(R.string.pr_build)})",
                    )
                } else {
                    stringResource(R.string.home_working_version, systemStatus.ksuVersion)
                }
                Text(
                    text = buildString {
                        append(versionLine)
                        if (systemStatus.hookType.isNotBlank()) {
                            append(" • ")
                            append(systemStatus.hookType)
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * Compact 2-column stats grid rendered for GRID/STATS/FOCUS home layouts.
 */
@Composable
fun HomeQuickStatsRow(
    systemInfo: HomeSystemInfo,
    navigator: Navigator,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        CouiCardFrame(
            modifier = Modifier
                .weight(1f)
                .clickable { navigator.push(Route.Settings) },
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.TwoTone.Security,
                        contentDescription = null,
                        tint = CouiTheme.colorScheme.controlAccent,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.superuser),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = systemInfo.superuserCount.toString(),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
        CouiCardFrame(
            modifier = Modifier
                .weight(1f)
                .clickable { navigator.push(Route.Module) },
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.TwoTone.Extension,
                        contentDescription = null,
                        tint = CouiTheme.colorScheme.controlAccent,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.module),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = systemInfo.moduleCount.toString(),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}

@Composable
fun BoxScope.HomeStickerOverlay(customization: CustomizationState) {
    val stickerFile = customization.homeStickerPath?.let(::File)?.takeIf { it.isFile } ?: return
    val offsetX = (customization.homeStickerOffsetX * 80).roundToInt()
    val offsetY = (customization.homeStickerOffsetY * 120).roundToInt()
    Box(
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(end = 16.dp, bottom = 92.dp)
            .offset { IntOffset(offsetX, offsetY) }
            .size(customization.homeStickerSizeDp.dp)
            .clip(RoundedCornerShape(14.dp)),
    ) {
        LocalFileMediaImage(
            file = stickerFile,
            modifier = Modifier.matchParentSize(),
            alpha = customization.homeStickerAlpha,
            contentScale = ContentScale.Fit,
            revision = customization.mediaRevision,
        )
    }
}

@Composable
fun CustomSupportCard(
    customization: CustomizationState,
    showIcon: Boolean,
) {
    if (customization.supportLinksStyle != SupportLinksStyle.CUSTOM) return
    val uriHandler = LocalUriHandler.current
    val title = customization.supportCustomTitle
    val subtitle = customization.supportCustomSubtitle
    val url = customization.supportCustomUrl
    if (title.isBlank() || url.isBlank()) return

    SegmentedColumn(
        modifier = Modifier.fillMaxWidth(),
        title = title,
        contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp),
    ) {
        item {
            SettingsBaseWidget(
                icon = Icons.TwoTone.Link.takeIf { showIcon },
                iconPlaceholder = false,
                title = title,
                description = subtitle.ifBlank { url },
                onClick = { uriHandler.openUri(url) },
            )
        }
    }
}
