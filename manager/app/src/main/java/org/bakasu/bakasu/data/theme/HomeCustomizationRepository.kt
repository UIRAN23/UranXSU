package org.bakasu.bakasu.data.theme

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.core.net.toUri
import androidx.datastore.preferences.core.stringPreferencesKey
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import org.bakasu.bakasu.data.AppSettingsRepository
import org.bakasu.bakasu.domain.model.HomeBannerConfig
import org.bakasu.bakasu.domain.model.HomeCardId
import org.bakasu.bakasu.domain.model.HomeCustomizationState
import org.bakasu.bakasu.domain.model.HomeHeaderConfig
import org.bakasu.bakasu.domain.model.HomeInfoRowId
import org.bakasu.bakasu.domain.model.HomeLayoutConfig
import org.bakasu.bakasu.domain.model.ThemeBundleHomePayload

class HomeCustomizationRepository(
    context: Context,
    private val settings: AppSettingsRepository,
    private val sniffer: MediaAssetSniffer,
) {
    private val appContext = context.applicationContext
    private val ioMutex = Mutex()
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        coerceInputValues = true
    }

    private val mutableState = MutableStateFlow(HomeCustomizationState())
    val state: StateFlow<HomeCustomizationState> = mutableState.asStateFlow()

    fun preload() {
        reloadFromSettings()
    }

    fun reloadFromSettings() {
        val header = decodeHeader(settings.getString(KEY_HOME_HEADER_JSON, null))
        val banner = decodeBanner(settings.getString(KEY_HOME_BANNER_JSON, null))
        val layout = decodeLayout(settings.getString(KEY_HOME_LAYOUT_JSON, null))
        mutableState.value = HomeCustomizationState(
            header = reconcileHeaderFile(header),
            banner = reconcileBannerFile(banner),
            layout = layout.normalized(),
        ).normalized()
    }

    fun bannersDir(): File = File(appContext.filesDir, BANNERS_DIR)

    fun resolveBannerImageFile(): File? = resolveLocalFile(mutableState.value.banner.bannerImageUri)

    fun resolveTitleImageFile(): File? = resolveLocalFile(mutableState.value.header.titleImageUri)

    fun updateHeader(transform: (HomeHeaderConfig) -> HomeHeaderConfig) {
        val updated = transform(mutableState.value.header).sanitized()
        mutableState.value = mutableState.value.copy(header = updated)
        settings.putString(KEY_HOME_HEADER_JSON, json.encodeToString(HomeHeaderConfig.serializer(), updated))
    }

    fun updateBanner(transform: (HomeBannerConfig) -> HomeBannerConfig) {
        val updated = transform(mutableState.value.banner).sanitized()
        mutableState.value = mutableState.value.copy(banner = updated)
        settings.putString(KEY_HOME_BANNER_JSON, json.encodeToString(HomeBannerConfig.serializer(), updated))
    }

    fun updateLayout(transform: (HomeLayoutConfig) -> HomeLayoutConfig) {
        val updated = transform(mutableState.value.layout).normalized()
        mutableState.value = mutableState.value.copy(layout = updated)
        settings.putString(KEY_HOME_LAYOUT_JSON, json.encodeToString(HomeLayoutConfig.serializer(), updated))
    }

    fun moveCard(cardId: HomeCardId, delta: Int) {
        if (delta == 0) return
        updateLayout { current ->
            val list = current.normalized().cardOrder.toMutableList()
            val index = list.indexOf(cardId)
            if (index < 0) return@updateLayout current
            val targetIndex = (index + delta).coerceIn(0, list.lastIndex)
            if (targetIndex == index) return@updateLayout current
            val moved = list.removeAt(index)
            list.add(targetIndex, moved)
            current.copy(cardOrder = list)
        }
    }

    fun setCardVisible(cardId: HomeCardId, visible: Boolean) {
        if (cardId == HomeCardId.STATUS_BANNER) return
        updateLayout { current ->
            val updatedHidden = if (visible) {
                current.hiddenCards - cardId
            } else {
                current.hiddenCards + cardId
            }
            current.copy(hiddenCards = updatedHidden)
        }
    }

    fun setInfoRowVisible(rowId: HomeInfoRowId, visible: Boolean) {
        updateLayout { current ->
            val updatedHidden = if (visible) {
                current.hiddenInfoRows - rowId
            } else {
                current.hiddenInfoRows + rowId
            }
            current.copy(hiddenInfoRows = updatedHidden)
        }
    }

    suspend fun saveBannerImageFromUri(uri: Uri): Result<HomeBannerConfig> = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            val stagingDir = File(appContext.cacheDir, "banner-stage-${UUID.randomUUID()}")
            try {
                val staged = sniffer.inspectAndStageUri(
                    context = appContext,
                    sourceUri = uri,
                    stagingDir = stagingDir,
                    allowVideo = false,
                ).getOrThrow()

                val dir = bannersDir().apply { mkdirs() }
                val targetFile = File(dir, "$BANNER_FILE_PREFIX.${staged.sniffed.extension}")
                sniffer.atomicReplace(staged.file, targetFile)
                cleanupSiblingFiles(dir, BANNER_FILE_PREFIX, keepName = targetFile.name)

                val current = mutableState.value.banner
                val updated = current.copy(
                    bannerImageUri = Uri.fromFile(targetFile).toString(),
                    bannerImageRevision = current.bannerImageRevision + 1,
                    bannerImageEnabled = true,
                ).sanitized()
                persistBannerBlocking(updated)
                mutableState.value = mutableState.value.copy(banner = updated)
                Result.success(updated)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to save banner image: ${e.message}", e)
                Result.failure(e)
            } finally {
                stagingDir.deleteRecursively()
            }
        }
    }

    suspend fun clearBannerImage() = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            cleanupSiblingFiles(bannersDir(), BANNER_FILE_PREFIX, keepName = null)
            val current = mutableState.value.banner
            val updated = current.copy(
                bannerImageUri = null,
                bannerImageRevision = current.bannerImageRevision + 1,
                bannerImageEnabled = false,
            ).sanitized()
            persistBannerBlocking(updated)
            mutableState.value = mutableState.value.copy(banner = updated)
        }
    }

    suspend fun saveTitleImageFromUri(uri: Uri): Result<HomeHeaderConfig> = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            val stagingDir = File(appContext.cacheDir, "title-stage-${UUID.randomUUID()}")
            try {
                val staged = sniffer.inspectAndStageUri(
                    context = appContext,
                    sourceUri = uri,
                    stagingDir = stagingDir,
                    allowVideo = false,
                ).getOrThrow()

                val dir = bannersDir().apply { mkdirs() }
                val targetFile = File(dir, "$TITLE_FILE_PREFIX.${staged.sniffed.extension}")
                sniffer.atomicReplace(staged.file, targetFile)
                cleanupSiblingFiles(dir, TITLE_FILE_PREFIX, keepName = targetFile.name)

                val current = mutableState.value.header
                val updated = current.copy(
                    useTitleImage = true,
                    titleImageUri = Uri.fromFile(targetFile).toString(),
                    titleImageRevision = current.titleImageRevision + 1,
                ).sanitized()
                persistHeaderBlocking(updated)
                mutableState.value = mutableState.value.copy(header = updated)
                Result.success(updated)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to save title image: ${e.message}", e)
                Result.failure(e)
            } finally {
                stagingDir.deleteRecursively()
            }
        }
    }

    suspend fun clearTitleImage() = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            cleanupSiblingFiles(bannersDir(), TITLE_FILE_PREFIX, keepName = null)
            val current = mutableState.value.header
            val updated = current.copy(
                useTitleImage = false,
                titleImageUri = null,
                titleImageRevision = current.titleImageRevision + 1,
            ).sanitized()
            persistHeaderBlocking(updated)
            mutableState.value = mutableState.value.copy(header = updated)
        }
    }

    fun exportPayload(): ThemeBundleHomePayload {
        val current = mutableState.value.normalized()
        val bannerFile = resolveLocalFile(current.banner.bannerImageUri)
        val titleFile = resolveLocalFile(current.header.titleImageUri)
        return ThemeBundleHomePayload(
            header = current.header.copy(
                titleImageUri = null,
                titleImageRevision = 0,
            ),
            banner = current.banner.copy(
                bannerImageUri = null,
                bannerImageRevision = 0,
            ),
            layout = current.layout.normalized(),
            bannerAssetPath = bannerFile?.let { "assets/${it.name}" },
            titleAssetPath = titleFile?.let { "assets/${it.name}" },
        )
    }

    suspend fun importPayload(
        payload: ThemeBundleHomePayload,
        stagedBannerFile: File?,
        stagedTitleFile: File?,
    ) = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            val dir = bannersDir().apply { mkdirs() }
            val nextBannerRev = mutableState.value.banner.bannerImageRevision + 1
            val nextTitleRev = mutableState.value.header.titleImageRevision + 1

            val installedBannerUri = if (stagedBannerFile != null && stagedBannerFile.isFile) {
                val sniffed = sniffer.sniffFile(stagedBannerFile)
                    ?: throw IOException("Invalid banner image asset")
                if (sniffed.mediaType == org.bakasu.bakasu.domain.model.BackgroundMediaType.VIDEO) {
                    throw IOException("Banner asset cannot be a video")
                }
                val target = File(dir, "$BANNER_FILE_PREFIX.${sniffed.extension}")
                sniffer.copyFileAtomic(stagedBannerFile, target, MediaAssetSniffer.MAX_IMAGE_BYTES)
                cleanupSiblingFiles(dir, BANNER_FILE_PREFIX, keepName = target.name)
                Uri.fromFile(target).toString()
            } else {
                cleanupSiblingFiles(dir, BANNER_FILE_PREFIX, keepName = null)
                null
            }

            val installedTitleUri = if (stagedTitleFile != null && stagedTitleFile.isFile) {
                val sniffed = sniffer.sniffFile(stagedTitleFile)
                    ?: throw IOException("Invalid title image asset")
                if (sniffed.mediaType == org.bakasu.bakasu.domain.model.BackgroundMediaType.VIDEO) {
                    throw IOException("Title asset cannot be a video")
                }
                val target = File(dir, "$TITLE_FILE_PREFIX.${sniffed.extension}")
                sniffer.copyFileAtomic(stagedTitleFile, target, MediaAssetSniffer.MAX_IMAGE_BYTES)
                cleanupSiblingFiles(dir, TITLE_FILE_PREFIX, keepName = target.name)
                Uri.fromFile(target).toString()
            } else {
                cleanupSiblingFiles(dir, TITLE_FILE_PREFIX, keepName = null)
                null
            }

            val newHeader = payload.header.copy(
                titleImageUri = installedTitleUri,
                titleImageRevision = nextTitleRev,
                useTitleImage = payload.header.useTitleImage && installedTitleUri != null,
            ).sanitized()

            val newBanner = payload.banner.copy(
                bannerImageUri = installedBannerUri,
                bannerImageRevision = nextBannerRev,
                bannerImageEnabled = payload.banner.bannerImageEnabled && installedBannerUri != null,
            ).sanitized()

            val newLayout = payload.layout.normalized()

            settings.editBlocking { prefs ->
                prefs[stringPreferencesKey(KEY_HOME_HEADER_JSON)] =
                    json.encodeToString(HomeHeaderConfig.serializer(), newHeader)
                prefs[stringPreferencesKey(KEY_HOME_BANNER_JSON)] =
                    json.encodeToString(HomeBannerConfig.serializer(), newBanner)
                prefs[stringPreferencesKey(KEY_HOME_LAYOUT_JSON)] =
                    json.encodeToString(HomeLayoutConfig.serializer(), newLayout)
            }

            mutableState.value = HomeCustomizationState(
                header = newHeader,
                banner = newBanner,
                layout = newLayout,
            ).normalized()
        }
    }

    suspend fun resetAll() = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            val dir = bannersDir()
            if (dir.exists()) {
                dir.deleteRecursively()
            }
            val nextHeaderRev = mutableState.value.header.titleImageRevision + 1
            val nextBannerRev = mutableState.value.banner.bannerImageRevision + 1
            settings.editBlocking { prefs ->
                prefs.remove(stringPreferencesKey(KEY_HOME_HEADER_JSON))
                prefs.remove(stringPreferencesKey(KEY_HOME_BANNER_JSON))
                prefs.remove(stringPreferencesKey(KEY_HOME_LAYOUT_JSON))
            }
            mutableState.value = HomeCustomizationState(
                header = HomeHeaderConfig(titleImageRevision = nextHeaderRev),
                banner = HomeBannerConfig(bannerImageRevision = nextBannerRev),
                layout = HomeLayoutConfig(),
            ).normalized()
        }
    }

    private suspend fun persistHeaderBlocking(header: HomeHeaderConfig) {
        val encoded = json.encodeToString(HomeHeaderConfig.serializer(), header)
        settings.editBlocking { prefs ->
            prefs[stringPreferencesKey(KEY_HOME_HEADER_JSON)] = encoded
        }
    }

    private suspend fun persistBannerBlocking(banner: HomeBannerConfig) {
        val encoded = json.encodeToString(HomeBannerConfig.serializer(), banner)
        settings.editBlocking { prefs ->
            prefs[stringPreferencesKey(KEY_HOME_BANNER_JSON)] = encoded
        }
    }

    private fun decodeHeader(raw: String?): HomeHeaderConfig {
        if (raw.isNullOrBlank()) return HomeHeaderConfig()
        return runCatching {
            json.decodeFromString(HomeHeaderConfig.serializer(), raw)
        }.getOrElse { error ->
            Log.w(TAG, "Failed to parse home header config: ${error.message}")
            HomeHeaderConfig()
        }
    }

    private fun decodeBanner(raw: String?): HomeBannerConfig {
        if (raw.isNullOrBlank()) return HomeBannerConfig()
        return runCatching {
            json.decodeFromString(HomeBannerConfig.serializer(), raw)
        }.getOrElse { error ->
            Log.w(TAG, "Failed to parse home banner config: ${error.message}")
            HomeBannerConfig()
        }
    }

    private fun decodeLayout(raw: String?): HomeLayoutConfig {
        if (raw.isNullOrBlank()) return HomeLayoutConfig()
        return runCatching {
            json.decodeFromString(HomeLayoutConfig.serializer(), raw)
        }.getOrElse { error ->
            Log.w(TAG, "Failed to parse home layout config: ${error.message}")
            HomeLayoutConfig()
        }
    }

    private fun reconcileHeaderFile(header: HomeHeaderConfig): HomeHeaderConfig {
        if (header.titleImageUri.isNullOrBlank()) {
            return header.copy(useTitleImage = false)
        }
        val file = resolveLocalFile(header.titleImageUri)
        return if (file != null && file.isFile) {
            header
        } else {
            header.copy(useTitleImage = false, titleImageUri = null)
        }
    }

    private fun reconcileBannerFile(banner: HomeBannerConfig): HomeBannerConfig {
        if (banner.bannerImageUri.isNullOrBlank()) {
            return banner.copy(bannerImageEnabled = false)
        }
        val file = resolveLocalFile(banner.bannerImageUri)
        return if (file != null && file.isFile) {
            banner
        } else {
            banner.copy(bannerImageEnabled = false, bannerImageUri = null)
        }
    }

    private fun resolveLocalFile(uriString: String?): File? {
        if (uriString.isNullOrBlank()) return null
        val parsed = runCatching { uriString.toUri() }.getOrNull() ?: return null
        if (parsed.scheme == "file" || parsed.scheme.isNullOrEmpty()) {
            val path = parsed.path ?: return null
            val file = File(path)
            if (file.isFile) return file
        }
        return null
    }

    private fun cleanupSiblingFiles(dir: File, prefix: String, keepName: String?) {
        if (!dir.isDirectory) return
        dir.listFiles()?.forEach { file ->
            if (file.isFile && file.name.startsWith("$prefix.") && file.name != keepName) {
                file.delete()
            }
        }
    }

    companion object {
        private const val TAG = "HomeCustomizationRepo"
        const val BANNERS_DIR = "banners"
        const val BANNER_FILE_PREFIX = "home_banner"
        const val TITLE_FILE_PREFIX = "home_title"

        const val KEY_HOME_HEADER_JSON = "home_header_json"
        const val KEY_HOME_BANNER_JSON = "home_banner_json"
        const val KEY_HOME_LAYOUT_JSON = "home_layout_json"
    }
}
