package org.bakasu.bakasu.ui.component

import android.system.Os
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.AdminPanelSettings
import androidx.compose.material.icons.twotone.Block
import androidx.compose.material.icons.twotone.Extension
import androidx.compose.material.icons.twotone.TaskAlt
import androidx.compose.material.icons.twotone.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.text.CouiTextKind
import com.itos.coui.theme.CouiTheme
import org.bakasu.bakasu.R
import org.bakasu.bakasu.domain.model.HomeBannerConfig
import org.bakasu.bakasu.domain.model.HomeDashboardState
import org.bakasu.bakasu.domain.model.HomeStatusAlignment
import org.bakasu.bakasu.domain.model.HomeStatusBannerStyle
import org.bakasu.bakasu.ui.component.coui.ManagerActionButton
import org.bakasu.bakasu.ui.component.coui.StatusTagCoui
import org.bakasu.bakasu.ui.component.coui.couiCardSurface
import org.bakasu.bakasu.ui.component.coui.rememberCouiTextStyle
import org.bakasu.bakasu.ui.strings.appStringResource

@Immutable
data class HomeStatusBannerData(
    val isWorking: Boolean,
    val isSafeMode: Boolean = false,
    val isGkiSupported: Boolean = true,
    val isLkmMode: Boolean = false,
    val isLateLoadMode: Boolean = false,
    val isSELinuxPermissive: Boolean = false,
    val architecture: String = "aarch64",
    val superuserCount: Int = 0,
    val moduleCount: Int = 0,
)

fun HomeDashboardState.toStatusBannerData(): HomeStatusBannerData = HomeStatusBannerData(
    isWorking = systemStatus.ksuVersion != null,
    isSafeMode = systemStatus.isSafeMode,
    isGkiSupported = systemStatus.kernelVersion.isGKI(),
    isLkmMode = systemStatus.lkmMode == true,
    isLateLoadMode = systemStatus.isLateLoadMode,
    isSELinuxPermissive = systemStatus.isSELinuxPermissive,
    architecture = runCatching { Os.uname().machine }.getOrDefault("aarch64"),
    superuserCount = systemInfo.superuserCount,
    moduleCount = systemInfo.moduleCount,
)

/**
 * Pure COUI 17 Home status banner supporting all 4 [HomeStatusBannerStyle] modes:
 * `CLASSIC`, `HERO_BANNER`, `GRID_SPLIT`, and `IMMERSIVE_PILL`.
 *
 * Integrates seamlessly with [BannerPhotoSurface] (static/GIF + 16x16 luminance contrast) and
 * [couiCardSurface] (`isEnableBlurExp` custom wallpaper blur behind cards).
 */
@Composable
fun HomeStatusBanner(
    data: HomeStatusBannerData,
    config: HomeBannerConfig,
    modifier: Modifier = Modifier,
    isOnBackground: Boolean = true,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    onClickJailbreak: (() -> Unit)? = null,
    onClickSuperuser: (() -> Unit)? = null,
    onClickModules: (() -> Unit)? = null,
) {
    val sanitized = remember(config) { config.sanitized() }
    val resolvedVisuals = resolveStatusVisuals(data, sanitized)

    when (sanitized.style) {
        HomeStatusBannerStyle.CLASSIC -> ClassicStatusBanner(
            visuals = resolvedVisuals,
            config = sanitized,
            isOnBackground = isOnBackground,
            onClick = onClick,
            onLongClick = onLongClick,
            onClickJailbreak = onClickJailbreak,
            modifier = modifier,
        )

        HomeStatusBannerStyle.HERO_BANNER -> HeroStatusBanner(
            visuals = resolvedVisuals,
            config = sanitized,
            isOnBackground = isOnBackground,
            onClick = onClick,
            onLongClick = onLongClick,
            onClickJailbreak = onClickJailbreak,
            modifier = modifier,
        )

        HomeStatusBannerStyle.GRID_SPLIT -> GridSplitStatusBanner(
            data = data,
            visuals = resolvedVisuals,
            config = sanitized,
            isOnBackground = isOnBackground,
            onClick = onClick,
            onLongClick = onLongClick,
            onClickJailbreak = onClickJailbreak,
            onClickSuperuser = onClickSuperuser,
            onClickModules = onClickModules,
            modifier = modifier,
        )

        HomeStatusBannerStyle.IMMERSIVE_PILL -> ImmersivePillStatusBanner(
            visuals = resolvedVisuals,
            config = sanitized,
            isOnBackground = isOnBackground,
            onClick = onClick,
            onLongClick = onLongClick,
            onClickJailbreak = onClickJailbreak,
            modifier = modifier,
        )
    }
}

/**
 * Standalone COUI 17 Quick Stats row for `HomeCardId.QUICK_STATS`.
 */
@Composable
fun HomeQuickStatsRow(
    superuserCount: Int,
    moduleCount: Int,
    modifier: Modifier = Modifier,
    isOnBackground: Boolean = true,
    onClickSuperuser: (() -> Unit)? = null,
    onClickModules: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        QuickStatTile(
            icon = Icons.TwoTone.AdminPanelSettings,
            label = appStringResource(R.string.superuser),
            value = superuserCount.toString(),
            isOnBackground = isOnBackground,
            onClick = onClickSuperuser,
            modifier = Modifier.weight(1f),
        )
        QuickStatTile(
            icon = Icons.TwoTone.Extension,
            label = appStringResource(R.string.module),
            value = moduleCount.toString(),
            isOnBackground = isOnBackground,
            onClick = onClickModules,
            modifier = Modifier.weight(1f),
        )
    }
}

@Immutable
private data class ResolvedStatusVisuals(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val modeBadges: List<String>,
    val containerColor: Color,
    val defaultContentColor: Color,
    val defaultSecondaryColor: Color,
    val showJailbreakAction: Boolean,
    val isError: Boolean,
)

@Composable
private fun resolveStatusVisuals(
    data: HomeStatusBannerData,
    config: HomeBannerConfig,
): ResolvedStatusVisuals {
    val defaultTitle: String
    val defaultSubtitle: String
    val icon: ImageVector
    val containerColor: Color
    val defaultContentColor: Color
    val defaultSecondaryColor: Color
    val isError: Boolean

    when {
        data.isWorking -> {
            icon = Icons.TwoTone.TaskAlt
            defaultTitle = if (data.isSafeMode) {
                appStringResource(R.string.safe_mode)
            } else {
                appStringResource(R.string.home_working)
            }
            defaultSubtitle = appStringResource(
                R.string.home_short_info,
                data.superuserCount,
                data.moduleCount,
            )
            containerColor = MaterialTheme.colorScheme.primaryContainer
            defaultContentColor = MaterialTheme.colorScheme.onPrimaryContainer
            defaultSecondaryColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
            isError = false
        }

        data.isGkiSupported -> {
            icon = Icons.TwoTone.Warning
            defaultTitle = appStringResource(R.string.home_not_installed)
            defaultSubtitle = appStringResource(R.string.home_click_to_install)
            containerColor = MaterialTheme.colorScheme.errorContainer
            defaultContentColor = MaterialTheme.colorScheme.onErrorContainer
            defaultSecondaryColor = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.80f)
            isError = true
        }

        else -> {
            icon = Icons.TwoTone.Block
            defaultTitle = appStringResource(R.string.home_unsupported)
            defaultSubtitle = appStringResource(R.string.home_unsupported_reason)
            containerColor = MaterialTheme.colorScheme.errorContainer
            defaultContentColor = MaterialTheme.colorScheme.onErrorContainer
            defaultSecondaryColor = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.80f)
            isError = true
        }
    }

    val badges = if (data.isWorking && !config.hideModeBadges) {
        buildList {
            add(if (data.isLkmMode) "LKM" else "Built-in")
            if (data.isLateLoadMode) {
                add(appStringResource(R.string.jailbreak_mode))
            }
            if (data.architecture.isNotBlank() && data.architecture != "aarch64") {
                add(data.architecture)
            }
        }
    } else {
        emptyList()
    }

    return ResolvedStatusVisuals(
        icon = icon,
        title = config.customTitle.trim().ifEmpty { defaultTitle },
        subtitle = config.customSubtitle.trim().ifEmpty { defaultSubtitle },
        modeBadges = badges,
        containerColor = containerColor,
        defaultContentColor = defaultContentColor,
        defaultSecondaryColor = defaultSecondaryColor,
        showJailbreakAction = !data.isWorking && data.isGkiSupported && data.isSELinuxPermissive,
        isError = isError,
    )
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun ClassicStatusBanner(
    visuals: ResolvedStatusVisuals,
    config: HomeBannerConfig,
    isOnBackground: Boolean,
    onClick: (() -> Unit)?,
    onLongClick: (() -> Unit)?,
    onClickJailbreak: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val cardModifier = modifier
        .fillMaxWidth()
        .then(
            if (config.hasActiveBannerImage) {
                Modifier.defaultMinSize(minHeight = config.heightDp.dp.coerceAtMost(160.dp))
            } else {
                Modifier.defaultMinSize(minHeight = 76.dp)
            },
        )
        .couiCardSurface(
            shape = CouiPageDefaults.shape,
            containerColor = visuals.containerColor,
            isOnBackground = isOnBackground,
        )
        .bannerInteractiveModifier(onClick = onClick, onLongClick = onLongClick)

    BannerPhotoSurface(
        imageUri = config.bannerImageUri,
        revision = config.bannerImageRevision,
        enabled = config.bannerImageEnabled,
        opacity = config.opacity,
        dualOpacity = config.dualOpacity,
        dayOpacity = config.dayOpacity,
        nightOpacity = config.nightOpacity,
        dim = config.dim,
        modifier = cardModifier,
    ) { photoState ->
        val primaryColor = if (photoState.ready) photoState.foregroundColor else visuals.defaultContentColor
        val secondaryColor = if (photoState.ready) photoState.secondaryForegroundColor else visuals.defaultSecondaryColor
        val badgeBg = resolveBadgeBackground(photoState, visuals.isError)
        val badgeFg = resolveBadgeForeground(photoState, visuals.isError)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.CenterStart)
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (!config.hideIcon) {
                Icon(
                    imageVector = visuals.icon,
                    contentDescription = null,
                    tint = primaryColor,
                    modifier = Modifier.size(22.dp),
                )
            }
            if (!config.hideText || visuals.modeBadges.isNotEmpty()) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (!config.hideText) {
                            Text(
                                text = visuals.title,
                                style = rememberCouiTextStyle(CouiTextKind.ItemTitle).copy(
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = primaryColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                        }
                        if (visuals.modeBadges.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                visuals.modeBadges.forEach { badge ->
                                    StatusTagCoui(
                                        label = badge,
                                        backgroundColor = badgeBg,
                                        contentColor = badgeFg,
                                    )
                                }
                            }
                        }
                    }
                    if (!config.hideText && visuals.subtitle.isNotBlank()) {
                        Text(
                            text = visuals.subtitle,
                            style = rememberCouiTextStyle(CouiTextKind.ItemSummary),
                            color = secondaryColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            if (visuals.showJailbreakAction && onClickJailbreak != null) {
                ManagerActionButton(
                    onClick = onClickJailbreak,
                    style = CouiButtonStyle.Primary,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = appStringResource(R.string.home_jailbreak),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun HeroStatusBanner(
    visuals: ResolvedStatusVisuals,
    config: HomeBannerConfig,
    isOnBackground: Boolean,
    onClick: (() -> Unit)?,
    onLongClick: (() -> Unit)?,
    onClickJailbreak: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val cardModifier = modifier
        .fillMaxWidth()
        .height(config.heightDp.dp)
        .couiCardSurface(
            shape = CouiPageDefaults.shape,
            containerColor = visuals.containerColor,
            isOnBackground = isOnBackground,
        )
        .bannerInteractiveModifier(onClick = onClick, onLongClick = onLongClick)

    BannerPhotoSurface(
        imageUri = config.bannerImageUri,
        revision = config.bannerImageRevision,
        enabled = config.bannerImageEnabled,
        opacity = config.opacity,
        dualOpacity = config.dualOpacity,
        dayOpacity = config.dayOpacity,
        nightOpacity = config.nightOpacity,
        dim = config.dim,
        modifier = cardModifier,
    ) { photoState ->
        val primaryColor = if (photoState.ready) photoState.foregroundColor else visuals.defaultContentColor
        val secondaryColor = if (photoState.ready) photoState.secondaryForegroundColor else visuals.defaultSecondaryColor
        val badgeBg = resolveBadgeBackground(photoState, visuals.isError)
        val badgeFg = resolveBadgeForeground(photoState, visuals.isError)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!config.hideIcon) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(primaryColor.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = visuals.icon,
                            contentDescription = null,
                            tint = primaryColor,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                } else {
                    Spacer(Modifier.size(1.dp))
                }

                if (visuals.modeBadges.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        visuals.modeBadges.forEach { badge ->
                            StatusTagCoui(
                                label = badge,
                                backgroundColor = badgeBg,
                                contentColor = badgeFg,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (!config.hideText) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = visuals.title,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                            ),
                            color = primaryColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (visuals.subtitle.isNotBlank()) {
                            Text(
                                text = visuals.subtitle,
                                style = rememberCouiTextStyle(CouiTextKind.ItemSummary),
                                color = secondaryColor,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                if (visuals.showJailbreakAction && onClickJailbreak != null) {
                    ManagerActionButton(
                        onClick = onClickJailbreak,
                        style = CouiButtonStyle.Primary,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = appStringResource(R.string.home_jailbreak),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun GridSplitStatusBanner(
    data: HomeStatusBannerData,
    visuals: ResolvedStatusVisuals,
    config: HomeBannerConfig,
    isOnBackground: Boolean,
    onClick: (() -> Unit)?,
    onLongClick: (() -> Unit)?,
    onClickJailbreak: (() -> Unit)?,
    onClickSuperuser: (() -> Unit)?,
    onClickModules: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val targetHeight = config.heightDp.dp.coerceAtLeast(136.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val leftModifier = Modifier
            .weight(1.25f)
            .defaultMinSize(minHeight = targetHeight)
            .fillMaxHeight()
            .couiCardSurface(
                shape = CouiPageDefaults.shape,
                containerColor = visuals.containerColor,
                isOnBackground = isOnBackground,
            )
            .bannerInteractiveModifier(onClick = onClick, onLongClick = onLongClick)

        BannerPhotoSurface(
            imageUri = config.bannerImageUri,
            revision = config.bannerImageRevision,
            enabled = config.bannerImageEnabled,
            opacity = config.opacity,
            dualOpacity = config.dualOpacity,
            dayOpacity = config.dayOpacity,
            nightOpacity = config.nightOpacity,
            dim = config.dim,
            modifier = leftModifier,
        ) { photoState ->
            val primaryColor = if (photoState.ready) photoState.foregroundColor else visuals.defaultContentColor
            val secondaryColor = if (photoState.ready) photoState.secondaryForegroundColor else visuals.defaultSecondaryColor
            val badgeBg = resolveBadgeBackground(photoState, visuals.isError)
            val badgeFg = resolveBadgeForeground(photoState, visuals.isError)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                if (!config.hideIcon) {
                    Icon(
                        imageVector = visuals.icon,
                        contentDescription = null,
                        tint = primaryColor,
                        modifier = Modifier.size(24.dp),
                    )
                } else {
                    Spacer(Modifier.size(1.dp))
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (!config.hideText) {
                        Text(
                            text = visuals.title,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                            ),
                            color = primaryColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (config.customSubtitle.isNotBlank()) {
                            Text(
                                text = config.customSubtitle.trim(),
                                style = rememberCouiTextStyle(CouiTextKind.ItemSummary),
                                color = secondaryColor,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (visuals.modeBadges.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            visuals.modeBadges.forEach { badge ->
                                StatusTagCoui(
                                    label = badge,
                                    backgroundColor = badgeBg,
                                    contentColor = badgeFg,
                                )
                            }
                        }
                    }
                    if (visuals.showJailbreakAction && onClickJailbreak != null) {
                        ManagerActionButton(
                            onClick = onClickJailbreak,
                            style = CouiButtonStyle.Primary,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = appStringResource(R.string.home_jailbreak),
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(0.95f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            QuickStatTile(
                icon = Icons.TwoTone.AdminPanelSettings,
                label = appStringResource(R.string.superuser),
                value = data.superuserCount.toString(),
                isOnBackground = isOnBackground,
                onClick = onClickSuperuser,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
            QuickStatTile(
                icon = Icons.TwoTone.Extension,
                label = appStringResource(R.string.module),
                value = data.moduleCount.toString(),
                isOnBackground = isOnBackground,
                onClick = onClickModules,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun ImmersivePillStatusBanner(
    visuals: ResolvedStatusVisuals,
    config: HomeBannerConfig,
    isOnBackground: Boolean,
    onClick: (() -> Unit)?,
    onLongClick: (() -> Unit)?,
    onClickJailbreak: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val pillAlignment = when (config.pillAlignment) {
        HomeStatusAlignment.START -> Alignment.BottomStart
        HomeStatusAlignment.END -> Alignment.BottomEnd
    }
    val widthFraction = config.bannerWidthFraction.coerceIn(
        HomeBannerConfig.MIN_BANNER_WIDTH_FRACTION,
        1f,
    )
    val scale = config.pillScale.coerceIn(
        HomeBannerConfig.MIN_PILL_SCALE,
        HomeBannerConfig.MAX_PILL_SCALE,
    )

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        val cardModifier = Modifier
            .fillMaxWidth(widthFraction)
            .height(config.heightDp.dp)
            .couiCardSurface(
                shape = CouiPageDefaults.shape,
                containerColor = visuals.containerColor,
                isOnBackground = isOnBackground,
            )
            .bannerInteractiveModifier(onClick = onClick, onLongClick = onLongClick)

        BannerPhotoSurface(
            imageUri = config.bannerImageUri,
            revision = config.bannerImageRevision,
            enabled = config.bannerImageEnabled,
            opacity = config.opacity,
            dualOpacity = config.dualOpacity,
            dayOpacity = config.dayOpacity,
            nightOpacity = config.nightOpacity,
            dim = config.dim,
            modifier = cardModifier,
        ) { photoState ->
            val pillSurface = if (photoState.ready) {
                if (photoState.isDarkPhoto) {
                    Color.Black.copy(alpha = 0.44f)
                } else {
                    Color.White.copy(alpha = 0.72f)
                }
            } else {
                CouiTheme.colorScheme.surface.copy(alpha = 0.86f)
            }
            val pillFg = if (photoState.ready) {
                photoState.foregroundColor
            } else {
                CouiTheme.colorScheme.onSurface
            }
            val pillSecondary = if (photoState.ready) {
                photoState.secondaryForegroundColor
            } else {
                CouiTheme.colorScheme.onSurfaceVariant
            }
            val badgeBg = resolveBadgeBackground(photoState, visuals.isError)
            val badgeFg = resolveBadgeForeground(photoState, visuals.isError)

            if (visuals.showJailbreakAction && onClickJailbreak != null) {
                ManagerActionButton(
                    onClick = onClickJailbreak,
                    style = CouiButtonStyle.Primary,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp),
                ) {
                    Text(
                        text = appStringResource(R.string.home_jailbreak),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }

            if (!config.hideIcon || !config.hideText || visuals.modeBadges.isNotEmpty()) {
                val hPad = (14f * scale).dp
                val vPad = (10f * scale).dp
                val iconSize = (18f * scale).dp
                val titleSize = (15f * scale).sp
                val subtitleSize = (12f * scale).sp

                Row(
                    modifier = Modifier
                        .align(pillAlignment)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(pillSurface)
                        .padding(horizontal = hPad, vertical = vPad),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy((8f * scale).dp),
                ) {
                    if (!config.hideIcon) {
                        Icon(
                            imageVector = visuals.icon,
                            contentDescription = null,
                            tint = pillFg,
                            modifier = Modifier.size(iconSize),
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        if (!config.hideText) {
                            Text(
                                text = visuals.title,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = titleSize,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = pillFg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (visuals.subtitle.isNotBlank()) {
                                Text(
                                    text = visuals.subtitle,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = subtitleSize,
                                    ),
                                    color = pillSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (visuals.modeBadges.isNotEmpty()) {
                            Spacer(Modifier.height(2.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                visuals.modeBadges.forEach { badge ->
                                    StatusTagCoui(
                                        label = badge,
                                        backgroundColor = badgeBg,
                                        contentColor = badgeFg,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QuickStatTile(
    icon: ImageVector,
    label: String,
    value: String,
    isOnBackground: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = CouiPageDefaults.themeColors(CouiTheme.isDark)
    val tileModifier = modifier
        .couiCardSurface(
            shape = CouiPageDefaults.shape,
            isOnBackground = isOnBackground,
        )
        .bannerInteractiveModifier(onClick = onClick, onLongClick = null)

    Row(
        modifier = tileModifier.padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = CouiTheme.colorScheme.accentOnSurface,
            modifier = Modifier.size(20.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                ),
                color = colors.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = label,
                style = rememberCouiTextStyle(CouiTextKind.ItemSummary),
                color = colors.summary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun resolveBadgeBackground(photoState: BannerPhotoState, isError: Boolean): Color = when {
    photoState.ready && photoState.isDarkPhoto -> Color.White.copy(alpha = 0.22f)
    photoState.ready -> Color(0xFF141218).copy(alpha = 0.14f)
    isError -> MaterialTheme.colorScheme.error
    else -> MaterialTheme.colorScheme.primary
}

@Composable
private fun resolveBadgeForeground(photoState: BannerPhotoState, isError: Boolean): Color = when {
    photoState.ready -> photoState.foregroundColor
    isError -> MaterialTheme.colorScheme.onError
    else -> MaterialTheme.colorScheme.onPrimary
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Modifier.bannerInteractiveModifier(
    onClick: (() -> Unit)?,
    onLongClick: (() -> Unit)?,
): Modifier {
    if (onClick == null && onLongClick == null) return this
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    return this
        .couiButtonFeedback(
            interactionSource = interactionSource,
            enabled = true,
            list = false,
        )
        .combinedClickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = {
                if (onClick != null) {
                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                    onClick()
                }
            },
            onLongClick = onLongClick?.let { callback ->
                {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    callback()
                }
            },
        )
}
