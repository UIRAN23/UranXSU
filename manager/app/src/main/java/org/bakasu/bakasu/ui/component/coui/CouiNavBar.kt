package org.bakasu.bakasu.ui.component.coui

import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import com.itos.coui.backdrop.CouiBackdrop
import com.itos.coui.effect.CouiFloatingRenderer
import com.itos.coui.effect.CouiFloatingSurface
import com.itos.coui.effect.LocalCouiContourGlowEnabled
import com.itos.coui.effect.SpotlightPreset
import com.itos.coui.effect.couiFloatingSurface
import com.itos.coui.effect.couiNavigationFeedback
import com.itos.coui.effect.rememberCouiSpotlight
import com.itos.coui.motion.couiPressMotion
import com.itos.coui.motion.couiTouchMotion
import com.itos.coui.motion.rememberCouiPressMotion
import com.itos.coui.motion.rememberCouiTouchMotion
import com.itos.coui.navigation.CouiNavigationBarDefaults
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.shape.CouiShape
import com.itos.coui.theme.CouiPresets
import com.itos.coui.theme.CouiTheme
import org.bakasu.bakasu.ui.screen.BottomBarDestination
import org.bakasu.bakasu.ui.strings.appStringResource
import org.bakasu.bakasu.ui.theme.CardConfig
import org.bakasu.bakasu.ui.theme.ThemeConfig
import org.bakasu.bakasu.ui.theme.renderBackgroundBlur
import org.koin.compose.koinInject

val CouiFloatingBarReservedHeight: Dp = 96.dp

private val BarHeight = 52.dp
private val ItemHeight = 52.dp
private val ItemSpacing = 8.dp
private val BarHorizontalPadding = 8.dp
private val BarHorizontalMargin = 16.dp

@Composable
fun CouiFloatingBar(
    destinations: List<BottomBarDestination>,
    selectedIndex: Int,
    superuserCount: Int,
    moduleCount: Int,
    showBadge: Boolean,
    onSelect: (Int) -> Unit,
    backdrop: CouiBackdrop?,
    modifier: Modifier = Modifier,
) {
    if (destinations.isEmpty()) return
    val themeConfig: ThemeConfig = koinInject()
    val cardConfig: CardConfig = koinInject()
    val haptic = LocalHapticFeedback.current
    val customBgActive = cardConfig.isCustomBackgroundEnabled && themeConfig.customBackgroundUri != null
    val wallpaperOpacity = if (customBgActive) {
        (0.16f + 0.82f * cardConfig.cardAlpha).coerceIn(0.18f, 1f)
    } else {
        null
    }

    val renderer = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            runCatching { CouiFloatingRenderer.standalone() }
                .onFailure { Log.w("CouiFloatingBar", "Unable to initialize navigation renderer", it) }
                .getOrNull()
        } else {
            null
        }
    }
    val handleSelect: (Int) -> Unit = { index ->
        if (index in destinations.indices && index != selectedIndex) {
            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
            onSelect(index)
        }
    }

    if (
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
        backdrop != null &&
        renderer != null &&
        themeConfig.isEnableBlur
    ) {
        CouiFloatingCapsule(
            destinations = destinations,
            selectedIndex = selectedIndex,
            superuserCount = superuserCount,
            moduleCount = moduleCount,
            showBadge = showBadge,
            onSelect = handleSelect,
            backdrop = backdrop,
            renderer = renderer,
            wallpaperOpacity = wallpaperOpacity,
            modifier = modifier,
        )
    } else {
        CouiStaticCapsule(
            destinations = destinations,
            selectedIndex = selectedIndex,
            superuserCount = superuserCount,
            moduleCount = moduleCount,
            showBadge = showBadge,
            onSelect = handleSelect,
            modifier = modifier,
        )
    }
}

@RequiresApi(34)
@Composable
private fun CouiFloatingCapsule(
    destinations: List<BottomBarDestination>,
    selectedIndex: Int,
    superuserCount: Int,
    moduleCount: Int,
    showBadge: Boolean,
    onSelect: (Int) -> Unit,
    backdrop: CouiBackdrop,
    renderer: CouiFloatingRenderer,
    wallpaperOpacity: Float?,
    modifier: Modifier = Modifier,
) {
    val dark = CouiTheme.isDark
    val density = LocalDensity.current
    val style = CouiNavigationBarDefaults.transparentActionStyle(dark)
    val base = style.material
    val opacity = wallpaperOpacity ?: 1f
    val material = base.copy(
        index = 1,
        extension = with(density) { 4.dp.roundToPx() },
        firstColor = base.firstColor.copy(alpha = base.firstColor.alpha * opacity),
        secondColor = base.secondColor.copy(alpha = base.secondColor.alpha * opacity),
    )
    val contour = LocalCouiContourGlowEnabled.current
    val shadow = style.shadow.copy(
        color = if (contour) Color(0x2D000000) else style.shadow.color,
        layout = Rect(0f, 0f, 0f, with(density) { 4.9.dp.toPx() }),
        sdf = with(density) { 10.4.dp.toPx() },
        smoothCorner = true,
    )
    val layer = rememberGraphicsLayer()
    val motion = rememberCouiTouchMotion(expanded = true)
    val press = rememberCouiPressMotion()
    val (spotlightInput, drawSpotlight) = rememberCouiSpotlight(
        interactive = true,
        preset = SpotlightPreset.OpaqueSmall2,
        dark = dark,
        color = material.lightColor,
    )
    var bounds by remember { mutableStateOf(IntSize.Zero) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(
                WindowInsets.tappableElement.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
            )
            .padding(
                start = BarHorizontalMargin,
                end = BarHorizontalMargin,
                top = 12.dp,
                bottom = if (WindowInsets.tappableElement.getBottom(density) > 0) 14.dp else 20.dp,
            ),
        contentAlignment = Alignment.Center,
    ) {
        val width = (
            ItemHeight * destinations.size +
                ItemSpacing * (destinations.size - 1) +
                BarHorizontalPadding * 2
            ).coerceAtMost(maxWidth)
        Box(
            modifier = Modifier
                .width(width)
                .height(BarHeight)
                .onSizeChanged { bounds = it }
                .couiFloatingSurface(
                    backdrop = backdrop,
                    renderer = renderer,
                    material = material,
                    shadow = shadow,
                    shape = CouiCapsuleShape,
                    contentLayer = layer,
                    contourGlowEnabled = contour,
                    foregroundComposition = false,
                    beforeContent = null,
                ) {
                    CouiFloatingSurface(
                        bounds = Rect(
                            offset = Offset(motion.translationX.value, motion.translationY.value),
                            size = bounds.toSize(),
                        ),
                        scaleX = motion.scaleX.value + press.scale.value - 1f,
                        scaleY = motion.scaleY.value + press.scale.value - 1f,
                    )
                },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationX = motion.translationX.value
                        translationY = motion.translationY.value
                        scaleX = motion.scaleX.value + press.scale.value - 1f
                        scaleY = motion.scaleY.value + press.scale.value - 1f
                    }
                    .couiTouchMotion(motion, expanded = true)
                    .couiPressMotion(press)
                    .then(spotlightInput)
                    .drawWithContent { layer.record { this@drawWithContent.drawContent() } }
                    .clip(CouiCapsuleShape)
                    .drawBehind { drawSpotlight?.invoke(this) },
            ) {
                CouiNavRow(
                    destinations = destinations,
                    selectedIndex = selectedIndex,
                    superuserCount = superuserCount,
                    moduleCount = moduleCount,
                    showBadge = showBadge,
                    onSelect = onSelect,
                )
            }
        }
    }
}

@Composable
private fun CouiStaticCapsule(
    destinations: List<BottomBarDestination>,
    selectedIndex: Int,
    superuserCount: Int,
    moduleCount: Int,
    showBadge: Boolean,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val themeConfig: ThemeConfig = koinInject()
    val cardConfig: CardConfig = koinInject()
    val preset = if (CouiTheme.isDark) CouiPresets.Dark else CouiPresets.Light
    val customBgActive = cardConfig.isCustomBackgroundEnabled && themeConfig.customBackgroundUri != null

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(
                WindowInsets.tappableElement.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
            )
            .padding(
                start = BarHorizontalMargin,
                end = BarHorizontalMargin,
                top = 12.dp,
                bottom = if (WindowInsets.tappableElement.getBottom(density) > 0) 14.dp else 20.dp,
            ),
        contentAlignment = Alignment.Center,
    ) {
        val width = (
            ItemHeight * destinations.size +
                ItemSpacing * (destinations.size - 1) +
                BarHorizontalPadding * 2
            ).coerceAtMost(maxWidth)
        if (themeConfig.isEnableBlurExp) {
            Box(
                modifier = Modifier
                    .width(width)
                    .height(BarHeight)
                    .clip(CouiCapsuleShape)
                    .renderBackgroundBlur(preset.card),
            ) {
                CouiNavRow(
                    destinations = destinations,
                    selectedIndex = selectedIndex,
                    superuserCount = superuserCount,
                    moduleCount = moduleCount,
                    showBadge = showBadge,
                    onSelect = onSelect,
                )
            }
        } else {
            val fill = if (customBgActive) {
                preset.card.copy(alpha = (0.16f + 0.82f * cardConfig.cardAlpha).coerceIn(0.2f, 0.96f))
            } else {
                preset.card
            }
            Surface(
                modifier = Modifier
                    .width(width)
                    .height(BarHeight),
                shape = CouiCapsuleShape,
                color = fill,
                shadowElevation = 8.dp,
            ) {
                CouiNavRow(
                    destinations = destinations,
                    selectedIndex = selectedIndex,
                    superuserCount = superuserCount,
                    moduleCount = moduleCount,
                    showBadge = showBadge,
                    onSelect = onSelect,
                )
            }
        }
    }
}

@Composable
private fun CouiNavRow(
    destinations: List<BottomBarDestination>,
    selectedIndex: Int,
    superuserCount: Int,
    moduleCount: Int,
    showBadge: Boolean,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dark = CouiTheme.isDark
    val selectedColor = CouiTheme.colorScheme.accentOnSurface
    val unselectedColor = (if (dark) Color.White else Color.Black).copy(alpha = 0.68f)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    var preview by remember { mutableIntStateOf(-1) }
    val latestSelected by rememberUpdatedState(selectedIndex)
    val latestSelect by rememberUpdatedState(onSelect)
    var rowCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(BarHeight)
            .selectableGroup()
            .onGloballyPositioned { rowCoordinates = it }
            .pointerInput(destinations.size, rtl) {
                fun indexAt(x: Float): Int {
                    val width = rowCoordinates?.size?.width?.toFloat()?.takeIf { it > 0f } ?: size.width.toFloat()
                    val index = (x * destinations.size / width).toInt().coerceIn(destinations.indices)
                    return if (rtl) destinations.lastIndex - index else index
                }
                detectHorizontalDragGestures(
                    onDragStart = { offset -> preview = indexAt(offset.x) },
                    onDragEnd = {
                        val target = preview
                        preview = -1
                        if (target in destinations.indices && target != latestSelected) {
                            latestSelect(target)
                        }
                    },
                    onDragCancel = { preview = -1 },
                    onHorizontalDrag = { change, _ -> preview = indexAt(change.position.x) },
                )
            }
            .padding(horizontal = BarHorizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(ItemSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        destinations.forEachIndexed { index, destination ->
            val selected = index == selectedIndex
            val active = index == (if (preview >= 0) preview else selectedIndex)
            val tint = if (active) selectedColor else unselectedColor
            val interactionSource = remember { MutableInteractionSource() }
            val badgeCount = when (destination) {
                BottomBarDestination.SuperUser -> superuserCount
                BottomBarDestination.Module -> moduleCount
                else -> 0
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .height(ItemHeight)
                    .selectable(
                        selected = selected,
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Tab,
                        onClick = { onSelect(index) },
                    )
                    .couiNavigationFeedback(dark, interactionSource)
                    .padding(horizontal = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (active) destination.iconSelected else destination.iconNotSelected,
                        contentDescription = appStringResource(destination.label),
                        tint = tint,
                        modifier = Modifier.size(22.dp),
                    )
                    CouiNavBadge(
                        count = badgeCount,
                        visible = showBadge && badgeCount > 0,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 8.dp, y = (-4).dp),
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = appStringResource(destination.label),
                    color = tint,
                    fontSize = 10.sp,
                    lineHeight = 12.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun CouiNavigationRail(
    destinations: List<BottomBarDestination>,
    selectedIndex: Int,
    superuserCount: Int,
    moduleCount: Int,
    showBadge: Boolean,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dark = CouiTheme.isDark
    val selectedColor = CouiTheme.colorScheme.accentOnSurface
    val unselectedColor = (if (dark) Color.White else Color.Black).copy(alpha = 0.68f)
    val railShape = remember { CouiShape(26.dp, cornerWeight = 2f) }
    val haptic = LocalHapticFeedback.current

    Box(
        modifier = modifier
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical))
            .padding(start = 12.dp, end = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .width(68.dp)
                .couiCardSurface(shape = railShape)
                .selectableGroup()
                .padding(vertical = 8.dp, horizontal = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            destinations.forEachIndexed { index, destination ->
                val selected = index == selectedIndex
                val tint = if (selected) selectedColor else unselectedColor
                val interactionSource = remember { MutableInteractionSource() }
                val badgeCount = when (destination) {
                    BottomBarDestination.SuperUser -> superuserCount
                    BottomBarDestination.Module -> moduleCount
                    else -> 0
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(CouiCapsuleShape)
                        .selectable(
                            selected = selected,
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.Tab,
                            onClick = {
                                if (index != selectedIndex) {
                                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                    onSelect(index)
                                }
                            },
                        )
                        .couiNavigationFeedback(dark, interactionSource)
                        .padding(horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (selected) destination.iconSelected else destination.iconNotSelected,
                            contentDescription = appStringResource(destination.label),
                            tint = tint,
                            modifier = Modifier.size(22.dp),
                        )
                        CouiNavBadge(
                            count = badgeCount,
                            visible = showBadge && badgeCount > 0,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 8.dp, y = (-4).dp),
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = appStringResource(destination.label),
                        color = tint,
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun CouiNavBadge(
    count: Int,
    visible: Boolean,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 16.dp, minHeight = 16.dp)
                .clip(CircleShape)
                .background(CouiTheme.colorScheme.accent)
                .padding(horizontal = 4.dp, vertical = 1.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 10.sp),
                color = CouiTheme.colorScheme.onAccent,
                maxLines = 1,
            )
        }
    }
}
