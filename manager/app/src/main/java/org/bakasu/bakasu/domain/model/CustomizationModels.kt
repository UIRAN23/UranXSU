package org.bakasu.bakasu.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class BackgroundMediaType {
    NONE,
    STATIC_IMAGE,
    ANIMATED_IMAGE,
    VIDEO,
}

@Serializable
enum class BackgroundScrimMode {
    SURFACE_TINT,
    BLACK_SCRIM,
}

@Serializable
enum class HomeStatusBannerStyle {
    CLASSIC,
    HERO_BANNER,
    GRID_SPLIT,
    IMMERSIVE_PILL,
}

@Serializable
enum class HomeStatusAlignment {
    START,
    END,
}

@Serializable
data class HomeHeaderConfig(
    val useTitleImage: Boolean = false,
    val titleImageUri: String? = null,
    val titleImageRevision: Int = 0,
    val titleDayOpacity: Float = 1f,
    val titleNightOpacity: Float = 1f,
    val titleDim: Float = 0f,
    val titleOffsetX: Float = 0f,
    val titleHeightDp: Int = DEFAULT_TITLE_HEIGHT_DP,
) {
    val hasActiveTitleImage: Boolean
        get() = useTitleImage && !titleImageUri.isNullOrBlank()

    fun effectiveOpacity(isDark: Boolean): Float = (if (isDark) titleNightOpacity else titleDayOpacity).coerceIn(0f, 1f)

    fun sanitized(): HomeHeaderConfig = copy(
        titleImageRevision = titleImageRevision.coerceAtLeast(0),
        titleDayOpacity = titleDayOpacity.coerceIn(0f, 1f),
        titleNightOpacity = titleNightOpacity.coerceIn(0f, 1f),
        titleDim = titleDim.coerceIn(0f, 1f),
        titleOffsetX = titleOffsetX.coerceIn(-1f, 1f),
        titleHeightDp = titleHeightDp.coerceIn(MIN_TITLE_HEIGHT_DP, MAX_TITLE_HEIGHT_DP),
    )

    companion object {
        const val MIN_TITLE_HEIGHT_DP = 28
        const val MAX_TITLE_HEIGHT_DP = 48
        const val DEFAULT_TITLE_HEIGHT_DP = 36
    }
}

@Serializable
data class HomeBannerConfig(
    val style: HomeStatusBannerStyle = HomeStatusBannerStyle.CLASSIC,
    val bannerImageUri: String? = null,
    val bannerImageRevision: Int = 0,
    val bannerImageEnabled: Boolean = false,
    val heightDp: Int = DEFAULT_BANNER_HEIGHT_DP,
    val opacity: Float = 1f,
    val dualOpacity: Boolean = false,
    val dayOpacity: Float = 1f,
    val nightOpacity: Float = 0.85f,
    val dim: Float = DEFAULT_BANNER_DIM,
    val customTitle: String = "",
    val customSubtitle: String = "",
    val hideIcon: Boolean = false,
    val hideText: Boolean = false,
    val hideModeBadges: Boolean = false,
    val pillAlignment: HomeStatusAlignment = HomeStatusAlignment.START,
    val pillScale: Float = 1f,
    val bannerWidthFraction: Float = 1f,
) {
    val hasActiveBannerImage: Boolean
        get() = bannerImageEnabled && !bannerImageUri.isNullOrBlank()

    fun effectiveOpacity(isDark: Boolean): Float {
        val raw = if (dualOpacity) {
            if (isDark) nightOpacity else dayOpacity
        } else {
            opacity
        }
        return raw.coerceIn(0f, 1f)
    }

    fun sanitized(): HomeBannerConfig = copy(
        bannerImageRevision = bannerImageRevision.coerceAtLeast(0),
        heightDp = heightDp.coerceIn(MIN_BANNER_HEIGHT_DP, MAX_BANNER_HEIGHT_DP),
        opacity = opacity.coerceIn(0f, 1f),
        dayOpacity = dayOpacity.coerceIn(0f, 1f),
        nightOpacity = nightOpacity.coerceIn(0f, 1f),
        dim = dim.coerceIn(0f, 1f),
        pillScale = pillScale.coerceIn(MIN_PILL_SCALE, MAX_PILL_SCALE),
        bannerWidthFraction = bannerWidthFraction.coerceIn(MIN_BANNER_WIDTH_FRACTION, 1f),
    )

    companion object {
        const val MIN_BANNER_HEIGHT_DP = 100
        const val MAX_BANNER_HEIGHT_DP = 220
        const val DEFAULT_BANNER_HEIGHT_DP = 148
        const val DEFAULT_BANNER_DIM = 0.25f
        const val MIN_PILL_SCALE = 0.75f
        const val MAX_PILL_SCALE = 1.35f
        const val MIN_BANNER_WIDTH_FRACTION = 0.5f
    }
}

@Serializable
enum class HomeCardId {
    STATUS_BANNER,
    QUICK_STATS,
    VERSION_INFO,
    SYSTEM_STATUS,
    SUPPORT_DONATE,
    LEARN_MORE,
}

@Serializable
enum class HomeInfoRowId {
    DEVICE_MODEL,
    KERNEL_RELEASE,
    ANDROID_VERSION,
    KSU_VERSION,
    MANAGER_VERSION,
    SUSFS_VERSION,
    SELINUX,
    SECCOMP,
    MANAGERS_LIST,
    HOOK_TYPE,
    ZYGISK,
    META_MODULE,
    NOMOUNT,
    FOLKZYGISK,
}

@Serializable
data class HomeLayoutConfig(
    val cardOrder: List<HomeCardId> = defaultCardOrder,
    val hiddenCards: Set<HomeCardId> = setOf(HomeCardId.QUICK_STATS),
    val hiddenInfoRows: Set<HomeInfoRowId> = emptySet(),
) {
    fun isCardVisible(card: HomeCardId): Boolean = card == HomeCardId.STATUS_BANNER || card !in hiddenCards

    fun isInfoRowVisible(row: HomeInfoRowId): Boolean = row !in hiddenInfoRows

    fun normalized(): HomeLayoutConfig {
        val seen = LinkedHashSet<HomeCardId>(HomeCardId.entries.size)
        cardOrder.forEach { seen.add(it) }
        defaultCardOrder.forEach { seen.add(it) }
        return copy(
            cardOrder = seen.toList(),
            hiddenCards = hiddenCards - HomeCardId.STATUS_BANNER,
        )
    }

    companion object {
        val defaultCardOrder: List<HomeCardId> = listOf(
            HomeCardId.STATUS_BANNER,
            HomeCardId.QUICK_STATS,
            HomeCardId.VERSION_INFO,
            HomeCardId.SYSTEM_STATUS,
            HomeCardId.SUPPORT_DONATE,
            HomeCardId.LEARN_MORE,
        )
    }
}

@Serializable
data class HomeCustomizationState(
    val header: HomeHeaderConfig = HomeHeaderConfig(),
    val banner: HomeBannerConfig = HomeBannerConfig(),
    val layout: HomeLayoutConfig = HomeLayoutConfig(),
) {
    fun normalized(): HomeCustomizationState = copy(
        header = header.sanitized(),
        banner = banner.sanitized(),
        layout = layout.normalized(),
    )
}

@Serializable
enum class ThemeBundlePart {
    COLORS_AND_STYLE,
    WALLPAPER,
    HOME_BANNER_AND_LAYOUT,
    CUSTOM_STRINGS,
}

@Serializable
data class AssetChecksum(
    val sha256: String,
    val bytes: Long,
)

@Serializable
data class ThemeBundleManifest(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val name: String = "",
    val author: String = "",
    val description: String = "",
    val createdAtEpochMs: Long = 0L,
    val appVersionCode: Int = 0,
    val parts: List<ThemeBundlePart> = emptyList(),
    val assets: Map<String, AssetChecksum> = emptyMap(),
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

@Serializable
data class ThemeBundleThemePayload(
    val themeMode: String = "system",
    val useDynamicColor: Boolean = true,
    val seedColor: Int = 0,
    val hasSeedColor: Boolean = false,
    val colorSpec: String = "SPEC_2021",
    val paletteStyle: String = "TonalSpot",
    val useBackgroundSeedColor: Boolean = false,
    val backgroundMediaType: BackgroundMediaType = BackgroundMediaType.NONE,
    val backgroundAssetPath: String? = null,
    val backgroundPosterAssetPath: String? = null,
    val backgroundDim: Float = 0f,
    val backgroundDualDim: Boolean = false,
    val backgroundDayDim: Float = 0f,
    val backgroundNightDim: Float = 0.25f,
    val backgroundScrimMode: BackgroundScrimMode = BackgroundScrimMode.SURFACE_TINT,
    val backgroundBlurDp: Float = 0f,
    val cardAlpha: Float = 1f,
    val isCustomAlphaSet: Boolean = false,
    val isEnableBlur: Boolean = false,
    val isEnableBlurExp: Boolean = false,
    val blurExpRadius: Float = 45f,
    val preferGlassTopAppBar: Boolean = false,
    val topBarBlurRadius: Int = 25,
    val isHighContrastMode: Boolean = false,
    val bottomBarStyle: Int = 0,
    val useBuiltinMonoFont: Boolean = false,
    val isFlashCardBackgroundEnabled: Boolean = true,
)

@Serializable
data class ThemeBundleHomePayload(
    val header: HomeHeaderConfig = HomeHeaderConfig(),
    val banner: HomeBannerConfig = HomeBannerConfig(),
    val layout: HomeLayoutConfig = HomeLayoutConfig(),
    val bannerAssetPath: String? = null,
    val titleAssetPath: String? = null,
)

@Serializable
data class PreparedThemeBundle(
    val stagingDirPath: String,
    val manifest: ThemeBundleManifest,
    val availableParts: Set<ThemeBundlePart>,
    val previewImagePath: String? = null,
    val warnings: List<String> = emptyList(),
    val themePayload: ThemeBundleThemePayload? = null,
    val homePayload: ThemeBundleHomePayload? = null,
    val stringsJson: String? = null,
)
