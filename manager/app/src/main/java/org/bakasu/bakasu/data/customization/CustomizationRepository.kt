package org.bakasu.bakasu.data.customization

import android.app.Application
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.compose.runtime.Immutable
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import org.bakasu.bakasu.data.AppSettingsRepository
import org.json.JSONArray
import org.json.JSONObject

object HomeLayoutStyle {
    const val CIRCLE = "circle"
    const val GRID = "kernelsu"
    const val FOCUS = "focus"
    const val STATS = "stats"
    const val DASHBOARD = "dashboard"
    const val DEFAULT = CIRCLE

    val supported = listOf(CIRCLE, DASHBOARD, GRID, FOCUS, STATS)

    fun normalize(raw: String?): String = when (raw) {
        CIRCLE, DASHBOARD, GRID, FOCUS, STATS -> raw
        else -> DEFAULT
    }
}

object ModuleButtonStyle {
    const val FULL = "full"
    const val ICON_ONLY = "icon_only"

    fun normalize(raw: String?): String = if (raw == ICON_ONLY) ICON_ONLY else FULL
}

object SupportLinksStyle {
    const val DEFAULT = "default"
    const val HIDDEN = "hidden"
    const val CUSTOM = "custom"

    fun normalize(raw: String?): String = when (raw) {
        HIDDEN, CUSTOM -> raw
        else -> DEFAULT
    }
}

@Immutable
data class CustomModuleInfo(
    val name: String = "",
    val version: String = "",
    val author: String = "",
    val description: String = "",
) {
    fun hasAny(): Boolean = name.isNotBlank() || version.isNotBlank() || author.isNotBlank() || description.isNotBlank()

    fun toJson(): String = JSONObject().apply {
        put("name", name)
        put("version", version)
        put("author", author)
        put("description", description)
    }.toString()

    companion object {
        val Empty = CustomModuleInfo()

        fun fromJson(text: String): CustomModuleInfo = runCatching {
            val json = JSONObject(text)
            CustomModuleInfo(
                name = json.optString("name"),
                version = json.optString("version"),
                author = json.optString("author"),
                description = json.optString("description"),
            )
        }.getOrDefault(Empty)
    }
}

@Immutable
data class CustomizationState(
    // Home customization
    val homeLayoutStyle: String = HomeLayoutStyle.DEFAULT,
    val workCardTitle: String = "",
    val workCardBadge: String = "",
    val workCardBannerPath: String? = null,
    val workCardBannerOpacity: Float = 0.42f,
    val workCardGradientEnabled: Boolean = true,
    val homeTitleText: String = "",
    val homeTitleImagePath: String? = null,
    val homeStickerPath: String? = null,
    val homeStickerSizeDp: Float = 96f,
    val homeStickerOffsetX: Float = 0f,
    val homeStickerOffsetY: Float = 0f,
    val homeStickerAlpha: Float = 0.92f,
    val showHomeKernelInfo: Boolean = true,
    val showHomeMountInfo: Boolean = true,
    val showHomeZygiskInfo: Boolean = true,
    val showHomeSusfsInfo: Boolean = true,
    val showHomeManagersInfo: Boolean = true,
    val showHomeSeccompInfo: Boolean = true,
    val showHomeSelinuxInfo: Boolean = true,
    val showHomeUpdateBanner: Boolean = true,
    val supportLinksStyle: String = SupportLinksStyle.DEFAULT,
    val supportCustomTitle: String = "",
    val supportCustomSubtitle: String = "",
    val supportCustomUrl: String = "",
    // Module banners & layout
    val moduleBannersEnabled: Boolean = true,
    val moduleBannerOpacity: Float = 0.45f,
    val moduleButtonStyle: String = ModuleButtonStyle.FULL,
    val moduleDescriptionMaxLines: Int = 4,
    val moduleCustomOrder: List<String> = emptyList(),
    val moduleCustomInfoMap: Map<String, CustomModuleInfo> = emptyMap(),
    val mediaRevision: Int = 0,
    // Wallpaper filters & video/GIF media
    val backgroundVideoPath: String? = null,
    val backgroundVideoEnabled: Boolean = false,
    val backgroundVideoMuted: Boolean = true,
    val backgroundBlurRadius: Float = 0f,
    val backgroundSaturation: Float = 1f,
    val backgroundVignette: Float = 0f,
    val backgroundGrayscale: Boolean = false,
    // Navigation bar customization
    val showNavBarLabels: Boolean = true,
)

class CustomizationRepository(
    private val application: Application,
    private val settings: AppSettingsRepository,
) {
    private val homeMediaDir: File
        get() = File(application.filesDir, "home_media").apply { mkdirs() }

    private val moduleBannerDir: File
        get() = File(application.filesDir, "module_banners").apply { mkdirs() }

    private val moduleInfoDir: File
        get() = File(application.filesDir, "module_custom_info").apply { mkdirs() }

    private val mutableState = MutableStateFlow(readState())
    val state: StateFlow<CustomizationState> = mutableState.asStateFlow()

    fun reload() {
        mutableState.value = readState()
    }

    fun setHomeLayoutStyle(style: String) {
        val norm = HomeLayoutStyle.normalize(style)
        settings.putString(KEY_HOME_LAYOUT, norm)
        mutableState.update { it.copy(homeLayoutStyle = norm) }
    }

    fun setWorkCardText(title: String, badge: String) {
        settings.putString(KEY_WORK_TITLE, title)
        settings.putString(KEY_WORK_BADGE, badge)
        mutableState.update { it.copy(workCardTitle = title, workCardBadge = badge) }
    }

    fun setWorkCardBannerOpacity(opacity: Float) {
        val v = opacity.coerceIn(0f, 1f)
        settings.putFloat(KEY_WORK_BANNER_OPACITY, v)
        mutableState.update { it.copy(workCardBannerOpacity = v) }
    }

    fun setWorkCardGradientEnabled(enabled: Boolean) {
        settings.putBoolean(KEY_WORK_GRADIENT, enabled)
        mutableState.update { it.copy(workCardGradientEnabled = enabled) }
    }

    suspend fun saveWorkCardBanner(uri: Uri): Boolean = saveHomeMedia(
        uri = uri,
        stem = "work_banner",
        prefKey = KEY_WORK_BANNER_PATH,
    ) { path, rev ->
        mutableState.update { it.copy(workCardBannerPath = path, mediaRevision = rev) }
    }

    fun clearWorkCardBanner() = clearHomeMedia(
        stem = "work_banner",
        prefKey = KEY_WORK_BANNER_PATH,
    ) { rev ->
        mutableState.update { it.copy(workCardBannerPath = null, mediaRevision = rev) }
    }

    fun setHomeTitleText(title: String) {
        settings.putString(KEY_HOME_TITLE_TEXT, title)
        mutableState.update { it.copy(homeTitleText = title) }
    }

    suspend fun saveHomeTitleImage(uri: Uri): Boolean = saveHomeMedia(
        uri = uri,
        stem = "title_image",
        prefKey = KEY_HOME_TITLE_IMAGE_PATH,
    ) { path, rev ->
        mutableState.update { it.copy(homeTitleImagePath = path, mediaRevision = rev) }
    }

    fun clearHomeTitleImage() = clearHomeMedia(
        stem = "title_image",
        prefKey = KEY_HOME_TITLE_IMAGE_PATH,
    ) { rev ->
        mutableState.update { it.copy(homeTitleImagePath = null, mediaRevision = rev) }
    }

    suspend fun saveHomeSticker(uri: Uri): Boolean = saveHomeMedia(
        uri = uri,
        stem = "home_sticker",
        prefKey = KEY_HOME_STICKER_PATH,
    ) { path, rev ->
        mutableState.update { it.copy(homeStickerPath = path, mediaRevision = rev) }
    }

    fun clearHomeSticker() = clearHomeMedia(
        stem = "home_sticker",
        prefKey = KEY_HOME_STICKER_PATH,
    ) { rev ->
        mutableState.update { it.copy(homeStickerPath = null, mediaRevision = rev) }
    }

    fun setHomeStickerTransform(sizeDp: Float, offsetX: Float, offsetY: Float, alpha: Float) {
        val s = sizeDp.coerceIn(40f, 200f)
        val x = offsetX.coerceIn(-1f, 1f)
        val y = offsetY.coerceIn(-1f, 1f)
        val a = alpha.coerceIn(0.15f, 1f)
        settings.putFloat(KEY_STICKER_SIZE, s)
        settings.putFloat(KEY_STICKER_X, x)
        settings.putFloat(KEY_STICKER_Y, y)
        settings.putFloat(KEY_STICKER_ALPHA, a)
        mutableState.update {
            it.copy(homeStickerSizeDp = s, homeStickerOffsetX = x, homeStickerOffsetY = y, homeStickerAlpha = a)
        }
    }

    fun setHomeInfoVisibility(
        kernel: Boolean = mutableState.value.showHomeKernelInfo,
        mount: Boolean = mutableState.value.showHomeMountInfo,
        zygisk: Boolean = mutableState.value.showHomeZygiskInfo,
        susfs: Boolean = mutableState.value.showHomeSusfsInfo,
        managers: Boolean = mutableState.value.showHomeManagersInfo,
        seccomp: Boolean = mutableState.value.showHomeSeccompInfo,
        selinux: Boolean = mutableState.value.showHomeSelinuxInfo,
        updateBanner: Boolean = mutableState.value.showHomeUpdateBanner,
    ) {
        settings.putBoolean(KEY_SHOW_KERNEL, kernel)
        settings.putBoolean(KEY_SHOW_MOUNT, mount)
        settings.putBoolean(KEY_SHOW_ZYGISK, zygisk)
        settings.putBoolean(KEY_SHOW_SUSFS, susfs)
        settings.putBoolean(KEY_SHOW_MANAGERS, managers)
        settings.putBoolean(KEY_SHOW_SECCOMP, seccomp)
        settings.putBoolean(KEY_SHOW_SELINUX, selinux)
        settings.putBoolean(KEY_SHOW_UPDATE_BANNER, updateBanner)
        mutableState.update {
            it.copy(
                showHomeKernelInfo = kernel,
                showHomeMountInfo = mount,
                showHomeZygiskInfo = zygisk,
                showHomeSusfsInfo = susfs,
                showHomeManagersInfo = managers,
                showHomeSeccompInfo = seccomp,
                showHomeSelinuxInfo = selinux,
                showHomeUpdateBanner = updateBanner,
            )
        }
    }

    fun setSupportLinks(style: String, title: String, subtitle: String, url: String) {
        val norm = SupportLinksStyle.normalize(style)
        settings.putString(KEY_SUPPORT_STYLE, norm)
        settings.putString(KEY_SUPPORT_TITLE, title)
        settings.putString(KEY_SUPPORT_SUBTITLE, subtitle)
        settings.putString(KEY_SUPPORT_URL, url)
        mutableState.update {
            it.copy(
                supportLinksStyle = norm,
                supportCustomTitle = title,
                supportCustomSubtitle = subtitle,
                supportCustomUrl = url,
            )
        }
    }

    fun setModuleBannersEnabled(enabled: Boolean) {
        settings.putBoolean(KEY_MODULE_BANNERS_ENABLED, enabled)
        mutableState.update { it.copy(moduleBannersEnabled = enabled) }
    }

    fun setModuleBannerOpacity(opacity: Float) {
        val v = opacity.coerceIn(0f, 1f)
        settings.putFloat(KEY_MODULE_BANNER_OPACITY, v)
        mutableState.update { it.copy(moduleBannerOpacity = v) }
    }

    fun setModuleButtonStyle(style: String) {
        val norm = ModuleButtonStyle.normalize(style)
        settings.putString(KEY_MODULE_BUTTON_STYLE, norm)
        mutableState.update { it.copy(moduleButtonStyle = norm) }
    }

    fun setModuleDescriptionMaxLines(lines: Int) {
        val clamped = lines.coerceIn(1, 12)
        settings.putInt(KEY_MODULE_DESC_MAX_LINES, clamped)
        mutableState.update { it.copy(moduleDescriptionMaxLines = clamped) }
    }

    fun setModuleCustomOrder(order: List<String>) {
        val deduped = order.distinct()
        settings.putString(KEY_MODULE_ORDER, JSONArray(deduped).toString())
        mutableState.update { it.copy(moduleCustomOrder = deduped) }
    }

    fun resolveModuleBannerFile(moduleId: String): File? {
        val key = sanitizeModuleKey(moduleId)
        val exact = moduleBannerDir.listFiles()?.firstOrNull { file ->
            file.isFile && (file.name == key || file.name.substringBeforeLast('.') == key)
        }
        return exact?.takeIf { it.length() > 0L }
    }

    suspend fun saveModuleBanner(moduleId: String, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        val ext = guessExtension(uri, fallback = "jpg")
        val key = sanitizeModuleKey(moduleId)
        moduleBannerDir.listFiles()?.forEach {
            if (it.name == key || it.name.substringBeforeLast('.') == key) it.delete()
        }
        val dst = File(moduleBannerDir, "$key.$ext")
        val ok = runCatching {
            application.contentResolver.openInputStream(uri)?.use { input ->
                dst.outputStream().use { output -> input.copyTo(output) }
            } != null && dst.length() > 0L
        }.getOrDefault(false)
        if (!ok) {
            dst.delete()
            return@withContext false
        }
        mutableState.update { it.copy(mediaRevision = it.mediaRevision + 1) }
        true
    }

    fun clearModuleBanner(moduleId: String) {
        val key = sanitizeModuleKey(moduleId)
        moduleBannerDir.listFiles()?.forEach {
            if (it.name == key || it.name.substringBeforeLast('.') == key) it.delete()
        }
        mutableState.update { it.copy(mediaRevision = it.mediaRevision + 1) }
    }

    fun saveModuleCustomInfo(moduleId: String, info: CustomModuleInfo) {
        val file = File(moduleInfoDir, "${sanitizeModuleKey(moduleId)}.json")
        if (!info.hasAny()) {
            file.delete()
        } else {
            file.writeText(info.toJson())
        }
        mutableState.update { it.copy(moduleCustomInfoMap = loadAllCustomModuleInfo()) }
    }

    suspend fun saveBackgroundVideo(uri: Uri): Boolean = saveHomeMedia(
        uri = uri,
        stem = "bg_video",
        prefKey = KEY_BG_VIDEO_PATH,
        fallbackExt = "mp4",
    ) { path, rev ->
        settings.putBoolean(KEY_BG_VIDEO_ENABLED, true)
        mutableState.update {
            it.copy(
                backgroundVideoPath = path,
                backgroundVideoEnabled = true,
                mediaRevision = rev,
            )
        }
    }

    fun clearBackgroundVideo() = clearHomeMedia(
        stem = "bg_video",
        prefKey = KEY_BG_VIDEO_PATH,
    ) { rev ->
        settings.putBoolean(KEY_BG_VIDEO_ENABLED, false)
        mutableState.update {
            it.copy(
                backgroundVideoPath = null,
                backgroundVideoEnabled = false,
                mediaRevision = rev,
            )
        }
    }

    fun setBackgroundVideoMuted(muted: Boolean) {
        settings.putBoolean(KEY_BG_VIDEO_MUTED, muted)
        mutableState.update { it.copy(backgroundVideoMuted = muted) }
    }

    fun setBackgroundFilters(
        blurRadius: Float = mutableState.value.backgroundBlurRadius,
        saturation: Float = mutableState.value.backgroundSaturation,
        vignette: Float = mutableState.value.backgroundVignette,
        grayscale: Boolean = mutableState.value.backgroundGrayscale,
    ) {
        val blur = blurRadius.coerceIn(0f, 35f)
        val sat = saturation.coerceIn(0f, 2f)
        val vig = vignette.coerceIn(0f, 1f)
        settings.putFloat(KEY_BG_BLUR_RADIUS, blur)
        settings.putFloat(KEY_BG_SATURATION, sat)
        settings.putFloat(KEY_BG_VIGNETTE, vig)
        settings.putBoolean(KEY_BG_GRAYSCALE, grayscale)
        mutableState.update {
            it.copy(
                backgroundBlurRadius = blur,
                backgroundSaturation = sat,
                backgroundVignette = vig,
                backgroundGrayscale = grayscale,
            )
        }
    }

    fun setShowNavBarLabels(show: Boolean) {
        settings.putBoolean(KEY_SHOW_NAV_LABELS, show)
        mutableState.update { it.copy(showNavBarLabels = show) }
    }

    fun collectAllCustomFiles(): Map<String, File> {
        val map = linkedMapOf<String, File>()
        listOfNotNull(
            mutableState.value.workCardBannerPath?.let { File(it) }?.takeIf { it.isFile }?.let { "work_banner.${it.extension.ifBlank { "jpg" }}" to it },
            mutableState.value.homeTitleImagePath?.let { File(it) }?.takeIf { it.isFile }?.let { "title_image.${it.extension.ifBlank { "png" }}" to it },
            mutableState.value.homeStickerPath?.let { File(it) }?.takeIf { it.isFile }?.let { "home_sticker.${it.extension.ifBlank { "png" }}" to it },
            mutableState.value.backgroundVideoPath?.let { File(it) }?.takeIf { it.isFile }?.let { "bg_video.${it.extension.ifBlank { "mp4" }}" to it },
        ).forEach { (name, file) -> map[name] = file }
        moduleBannerDir.listFiles()?.filter { it.isFile && it.length() > 0L }?.forEach { file ->
            map["module_banner__${file.name}"] = file
        }
        return map
    }

    fun replaceCustomFilesFromImport(files: Map<String, File>) {
        fun copyIntoHome(entryName: String, stem: String, prefKey: String): String? {
            val src = files[entryName] ?: return null
            homeMediaDir.listFiles()?.forEach { if (it.nameWithoutExtension == stem) it.delete() }
            val ext = src.extension.ifBlank { "png" }
            val dst = File(homeMediaDir, "$stem.$ext")
            src.copyTo(dst, overwrite = true)
            settings.putString(prefKey, dst.absolutePath)
            return dst.absolutePath
        }
        files.entries.firstOrNull { it.key.startsWith("work_banner.") }?.let {
            copyIntoHome(it.key, "work_banner", KEY_WORK_BANNER_PATH)
        }
        files.entries.firstOrNull { it.key.startsWith("title_image.") }?.let {
            copyIntoHome(it.key, "title_image", KEY_HOME_TITLE_IMAGE_PATH)
        }
        files.entries.firstOrNull { it.key.startsWith("home_sticker.") }?.let {
            copyIntoHome(it.key, "home_sticker", KEY_HOME_STICKER_PATH)
        }
        files.entries.firstOrNull { it.key.startsWith("bg_video.") }?.let {
            copyIntoHome(it.key, "bg_video", KEY_BG_VIDEO_PATH)
            settings.putBoolean(KEY_BG_VIDEO_ENABLED, true)
        }
        files.entries.filter { it.key.startsWith("module_banner__") }.forEach { (name, src) ->
            val targetName = name.removePrefix("module_banner__").substringAfterLast('/')
            if (targetName.isNotBlank() && ".." !in targetName) {
                src.copyTo(File(moduleBannerDir, targetName), overwrite = true)
            }
        }
        reload()
        mutableState.update { it.copy(mediaRevision = it.mediaRevision + 1) }
    }

    private suspend fun saveHomeMedia(
        uri: Uri,
        stem: String,
        prefKey: String,
        fallbackExt: String = "png",
        onSaved: (String, Int) -> Unit,
    ): Boolean = withContext(Dispatchers.IO) {
        val ext = guessExtension(uri, fallback = fallbackExt)
        homeMediaDir.listFiles()?.forEach { if (it.nameWithoutExtension == stem) it.delete() }
        val dst = File(homeMediaDir, "$stem.$ext")
        val ok = runCatching {
            application.contentResolver.openInputStream(uri)?.use { input ->
                dst.outputStream().use { output -> input.copyTo(output) }
            } != null && dst.length() > 0L
        }.getOrDefault(false)
        if (!ok) {
            dst.delete()
            return@withContext false
        }
        settings.putString(prefKey, dst.absolutePath)
        val nextRev = mutableState.value.mediaRevision + 1
        onSaved(dst.absolutePath, nextRev)
        true
    }

    private fun clearHomeMedia(
        stem: String,
        prefKey: String,
        onCleared: (Int) -> Unit,
    ) {
        homeMediaDir.listFiles()?.forEach { if (it.nameWithoutExtension == stem) it.delete() }
        settings.remove(prefKey)
        onCleared(mutableState.value.mediaRevision + 1)
    }

    private fun guessExtension(uri: Uri, fallback: String): String {
        val mime = application.contentResolver.getType(uri)
        val fromMime = mime?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }
        val fromPath = uri.lastPathSegment?.substringAfterLast('.', "")?.lowercase()?.takeIf {
            it.length in 2..5 && it.all(Char::isLetterOrDigit)
        }
        return (fromMime ?: fromPath ?: fallback).lowercase()
    }

    private fun loadAllCustomModuleInfo(): Map<String, CustomModuleInfo> {
        val files = moduleInfoDir.listFiles() ?: return emptyMap()
        return buildMap {
            files.forEach { file ->
                if (file.isFile && file.name.endsWith(".json")) {
                    val info = CustomModuleInfo.fromJson(file.readText())
                    if (info.hasAny()) {
                        put(file.name.removeSuffix(".json"), info)
                    }
                }
            }
        }
    }

    private fun readOrder(): List<String> = runCatching {
        val raw = settings.getString(KEY_MODULE_ORDER, null) ?: return emptyList()
        val array = JSONArray(raw)
        List(array.length()) { array.optString(it) }.filter { it.isNotBlank() }
    }.getOrDefault(emptyList())

    private fun readState() = CustomizationState(
        homeLayoutStyle = HomeLayoutStyle.normalize(settings.getString(KEY_HOME_LAYOUT, HomeLayoutStyle.DEFAULT)),
        workCardTitle = settings.getString(KEY_WORK_TITLE, "").orEmpty(),
        workCardBadge = settings.getString(KEY_WORK_BADGE, "").orEmpty(),
        workCardBannerPath = settings.getString(KEY_WORK_BANNER_PATH, null)?.takeIf { File(it).isFile },
        workCardBannerOpacity = settings.getFloat(KEY_WORK_BANNER_OPACITY, 0.42f).coerceIn(0f, 1f),
        workCardGradientEnabled = settings.getBoolean(KEY_WORK_GRADIENT, true),
        homeTitleText = settings.getString(KEY_HOME_TITLE_TEXT, "").orEmpty(),
        homeTitleImagePath = settings.getString(KEY_HOME_TITLE_IMAGE_PATH, null)?.takeIf { File(it).isFile },
        homeStickerPath = settings.getString(KEY_HOME_STICKER_PATH, null)?.takeIf { File(it).isFile },
        homeStickerSizeDp = settings.getFloat(KEY_STICKER_SIZE, 96f).coerceIn(40f, 200f),
        homeStickerOffsetX = settings.getFloat(KEY_STICKER_X, 0f).coerceIn(-1f, 1f),
        homeStickerOffsetY = settings.getFloat(KEY_STICKER_Y, 0f).coerceIn(-1f, 1f),
        homeStickerAlpha = settings.getFloat(KEY_STICKER_ALPHA, 0.92f).coerceIn(0.15f, 1f),
        showHomeKernelInfo = settings.getBoolean(KEY_SHOW_KERNEL, true),
        showHomeMountInfo = settings.getBoolean(KEY_SHOW_MOUNT, true),
        showHomeZygiskInfo = settings.getBoolean(KEY_SHOW_ZYGISK, true),
        showHomeSusfsInfo = settings.getBoolean(KEY_SHOW_SUSFS, true),
        showHomeManagersInfo = settings.getBoolean(KEY_SHOW_MANAGERS, true),
        showHomeSeccompInfo = settings.getBoolean(KEY_SHOW_SECCOMP, true),
        showHomeSelinuxInfo = settings.getBoolean(KEY_SHOW_SELINUX, true),
        showHomeUpdateBanner = settings.getBoolean(KEY_SHOW_UPDATE_BANNER, true),
        supportLinksStyle = SupportLinksStyle.normalize(settings.getString(KEY_SUPPORT_STYLE, SupportLinksStyle.DEFAULT)),
        supportCustomTitle = settings.getString(KEY_SUPPORT_TITLE, "").orEmpty(),
        supportCustomSubtitle = settings.getString(KEY_SUPPORT_SUBTITLE, "").orEmpty(),
        supportCustomUrl = settings.getString(KEY_SUPPORT_URL, "").orEmpty(),
        moduleBannersEnabled = settings.getBoolean(KEY_MODULE_BANNERS_ENABLED, true),
        moduleBannerOpacity = settings.getFloat(KEY_MODULE_BANNER_OPACITY, 0.45f).coerceIn(0f, 1f),
        moduleButtonStyle = ModuleButtonStyle.normalize(settings.getString(KEY_MODULE_BUTTON_STYLE, ModuleButtonStyle.FULL)),
        moduleDescriptionMaxLines = settings.getInt(KEY_MODULE_DESC_MAX_LINES, 4).coerceIn(1, 12),
        moduleCustomOrder = readOrder(),
        moduleCustomInfoMap = loadAllCustomModuleInfo(),
        backgroundVideoPath = settings.getString(KEY_BG_VIDEO_PATH, null)?.takeIf { File(it).isFile },
        backgroundVideoEnabled = settings.getBoolean(KEY_BG_VIDEO_ENABLED, false),
        backgroundVideoMuted = settings.getBoolean(KEY_BG_VIDEO_MUTED, true),
        backgroundBlurRadius = settings.getFloat(KEY_BG_BLUR_RADIUS, 0f).coerceIn(0f, 35f),
        backgroundSaturation = settings.getFloat(KEY_BG_SATURATION, 1f).coerceIn(0f, 2f),
        backgroundVignette = settings.getFloat(KEY_BG_VIGNETTE, 0f).coerceIn(0f, 1f),
        backgroundGrayscale = settings.getBoolean(KEY_BG_GRAYSCALE, false),
        showNavBarLabels = settings.getBoolean(KEY_SHOW_NAV_LABELS, true),
    )

    companion object {
        fun sanitizeModuleKey(id: String): String = id.replace(Regex("[^a-zA-Z0-9._-]"), "_")

        private const val KEY_HOME_LAYOUT = "home_layout_style"
        private const val KEY_WORK_TITLE = "work_card_title"
        private const val KEY_WORK_BADGE = "work_card_badge"
        private const val KEY_WORK_BANNER_PATH = "work_card_banner_path"
        private const val KEY_WORK_BANNER_OPACITY = "work_card_banner_opacity"
        private const val KEY_WORK_GRADIENT = "work_card_gradient"
        private const val KEY_HOME_TITLE_TEXT = "home_title_text"
        private const val KEY_HOME_TITLE_IMAGE_PATH = "home_title_image_path"
        private const val KEY_HOME_STICKER_PATH = "home_sticker_path"
        private const val KEY_STICKER_SIZE = "home_sticker_size_dp"
        private const val KEY_STICKER_X = "home_sticker_offset_x"
        private const val KEY_STICKER_Y = "home_sticker_offset_y"
        private const val KEY_STICKER_ALPHA = "home_sticker_alpha"
        private const val KEY_SHOW_KERNEL = "show_home_kernel_info"
        private const val KEY_SHOW_MOUNT = "show_home_mount_info"
        private const val KEY_SHOW_ZYGISK = "show_home_zygisk_info"
        private const val KEY_SHOW_SUSFS = "show_home_susfs_info"
        private const val KEY_SHOW_MANAGERS = "show_home_managers_info"
        private const val KEY_SHOW_SECCOMP = "show_home_seccomp_info"
        private const val KEY_SHOW_SELINUX = "show_home_selinux_info"
        private const val KEY_SHOW_UPDATE_BANNER = "show_home_update_banner"
        private const val KEY_SUPPORT_STYLE = "support_links_style"
        private const val KEY_SUPPORT_TITLE = "support_custom_title"
        private const val KEY_SUPPORT_SUBTITLE = "support_custom_subtitle"
        private const val KEY_SUPPORT_URL = "support_custom_url"
        private const val KEY_MODULE_BANNERS_ENABLED = "module_banners_enabled"
        private const val KEY_MODULE_BANNER_OPACITY = "module_banner_opacity"
        private const val KEY_MODULE_BUTTON_STYLE = "module_button_style"
        private const val KEY_MODULE_DESC_MAX_LINES = "module_desc_max_lines"
        private const val KEY_MODULE_ORDER = "module_custom_order"
        private const val KEY_BG_VIDEO_PATH = "bg_video_path"
        private const val KEY_BG_VIDEO_ENABLED = "bg_video_enabled"
        private const val KEY_BG_VIDEO_MUTED = "bg_video_muted"
        private const val KEY_BG_BLUR_RADIUS = "bg_blur_radius"
        private const val KEY_BG_SATURATION = "bg_saturation"
        private const val KEY_BG_VIGNETTE = "bg_vignette"
        private const val KEY_BG_GRAYSCALE = "bg_grayscale"
        private const val KEY_SHOW_NAV_LABELS = "show_nav_bar_labels"
    }
}
