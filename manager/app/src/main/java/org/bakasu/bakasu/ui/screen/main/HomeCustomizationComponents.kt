package org.bakasu.bakasu.ui.screen.main

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.twotone.Folder
import androidx.compose.material.icons.twotone.Link
import androidx.compose.material.icons.twotone.Security
import androidx.compose.material.icons.twotone.TaskAlt
import androidx.compose.material.icons.twotone.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.itos.coui.theme.CouiTheme
import java.io.File
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import org.bakasu.bakasu.R
import org.bakasu.bakasu.data.customization.CustomizationState
import org.bakasu.bakasu.data.customization.SupportLinksStyle
import org.bakasu.bakasu.domain.model.HomeSystemInfo
import org.bakasu.bakasu.domain.model.KernelStatus
import org.bakasu.bakasu.ui.component.LocalPagerState
import org.bakasu.bakasu.ui.component.coui.CouiCardFrame
import org.bakasu.bakasu.ui.component.coui.CouiSegmentedColumn
import org.bakasu.bakasu.ui.component.coui.CouiSegmentedListItem
import org.bakasu.bakasu.ui.component.media.LocalFileMediaImage
import org.bakasu.bakasu.ui.navigation.Navigator
import org.bakasu.bakasu.ui.navigation.Route
import org.bakasu.bakasu.ui.screen.BottomBarDestination
import org.bakasu.bakasu.ui.screen.LabelText
import org.bakasu.bakasu.ui.util.appStringResource

/**
 * Editable ColorOS-styled working status banner card with optional photo/GIF background and badge.
 */
@Composable
fun WorkingStatusHeroCard(
    systemStatus: KernelStatus,
    customization: CustomizationState,
    onClick: (() -> Unit)?,
) {
    val defaultWorkingTitle = when {
        systemStatus.isSafeMode -> appStringResource(R.string.safe_mode)
        else -> appStringResource(R.string.home_working)
    }
    val resolvedTitle = customization.workCardTitle.ifBlank { defaultWorkingTitle }

    val defaultBadge = if (systemStatus.lkmMode == true) {
        appStringResource(R.string.custom_strings_badge_lkm)
    } else {
        appStringResource(R.string.custom_strings_badge_builtin)
    }
    val resolvedBadge = customization.workCardBadge.ifBlank { defaultBadge }

    val bannerFile = customization.workCardBannerPath?.let(::File)?.takeIf { it.isFile }
    val primaryColor = CouiTheme.colorScheme.controlAccent

    val cardBg = if (customization.workCardGradientEnabled && bannerFile == null) {
        primaryColor.copy(alpha = if (CouiTheme.isDark) 0.24f else 0.14f)
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }

    CouiCardFrame(
        modifier = Modifier.fillMaxWidth(),
        containerColor = cardBg,
        onClick = onClick,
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
                    appStringResource(
                        R.string.home_working_version,
                        "${systemStatus.ksuVersion} (${appStringResource(R.string.pr_build)})",
                    )
                } else {
                    appStringResource(R.string.home_working_version, systemStatus.ksuVersion)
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
 * Compact 2-column stats grid rendered for GRID/STATS home layouts.
 */
@Composable
fun HomeQuickStatsRow(
    systemInfo: HomeSystemInfo,
    navigator: Navigator,
    modifier: Modifier = Modifier,
) {
    val pagerState = LocalPagerState.current
    val scope = rememberCoroutineScope()
    val suIndex = BottomBarDestination.entries.indexOf(BottomBarDestination.SuperUser)
    val modIndex = BottomBarDestination.entries.indexOf(BottomBarDestination.Module)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        HomeDashboardStatTile(
            icon = Icons.TwoTone.Security,
            label = appStringResource(R.string.superuser),
            value = systemInfo.superuserCount.toString(),
            modifier = Modifier.weight(1f),
            onClick = {
                if (pagerState != null && suIndex >= 0) {
                    scope.launch { pagerState.animateScrollToPage(suIndex) }
                } else {
                    navigator.push(Route.SuperUser)
                }
            },
        )
        HomeDashboardStatTile(
            icon = Icons.TwoTone.Extension,
            label = appStringResource(R.string.module),
            value = systemInfo.moduleCount.toString(),
            modifier = Modifier.weight(1f),
            onClick = {
                if (pagerState != null && modIndex >= 0) {
                    scope.launch { pagerState.animateScrollToPage(modIndex) }
                } else {
                    navigator.push(Route.Module)
                }
            },
        )
    }
}

/**
 * Rich FinaSU-inspired Dashboard layout section: 2x2 interactive tiles for Superuser, Modules,
 * SuSFS/SELinux, and NoMount/Zygisk.
 */
@Composable
fun HomeDashboardSection(
    systemStatus: KernelStatus,
    systemInfo: HomeSystemInfo,
    navigator: Navigator,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        HomeQuickStatsRow(
            systemInfo = systemInfo,
            navigator = navigator,
        )
        if (systemStatus.isRootAvailable) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val susfsLabel = if (systemInfo.susfsVersionSupported) {
                    appStringResource(R.string.home_susfs_version)
                } else {
                    appStringResource(R.string.home_selinux_status)
                }
                val susfsValue = if (systemInfo.susfsVersionSupported) {
                    systemInfo.susfsVersion.ifBlank { systemInfo.selinuxStatus }
                } else {
                    systemInfo.selinuxStatus
                }
                HomeDashboardStatTile(
                    icon = Icons.TwoTone.Tune,
                    label = susfsLabel,
                    value = susfsValue,
                    compactValue = true,
                    modifier = Modifier.weight(1f),
                    onClick = if (systemInfo.susfsVersionSupported) {
                        { navigator.push(Route.SuSFSConfig) }
                    } else {
                        null
                    },
                )
                HomeDashboardStatTile(
                    icon = Icons.TwoTone.Folder,
                    label = appStringResource(R.string.home_mount_backend),
                    value = systemInfo.mountModeText.ifBlank {
                        appStringResource(R.string.mount_mode_nomount_title)
                    },
                    compactValue = true,
                    modifier = Modifier.weight(1f),
                    onClick = { navigator.push(Route.Nomount) },
                )
            }
        }
    }
}

@Composable
private fun HomeDashboardStatTile(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    compactValue: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    CouiCardFrame(
        modifier = modifier,
        onClick = onClick,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = CouiTheme.colorScheme.controlAccent,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = value,
                style = if (compactValue) {
                    MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                } else {
                    MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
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

    CouiSegmentedColumn(
        modifier = Modifier.fillMaxWidth(),
        title = title,
    ) {
        item {
            CouiSegmentedListItem(
                leadingContent = if (showIcon) {
                    { Icon(Icons.TwoTone.Link, contentDescription = null) }
                } else {
                    null
                },
                headlineContent = { Text(title) },
                supportingContent = { Text(subtitle.ifBlank { url }) },
                onClick = { uriHandler.openUri(url) },
            )
        }
    }
}
