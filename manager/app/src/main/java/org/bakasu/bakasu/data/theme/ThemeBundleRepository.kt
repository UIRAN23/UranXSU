package org.bakasu.bakasu.data.theme

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.core.net.toUri
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.zip.CRC32
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.bakasu.bakasu.BuildConfig
import org.bakasu.bakasu.data.AppSettingsRepository
import org.bakasu.bakasu.domain.model.AssetChecksum
import org.bakasu.bakasu.domain.model.BackgroundMediaType
import org.bakasu.bakasu.domain.model.BackgroundScrimMode
import org.bakasu.bakasu.domain.model.PreparedThemeBundle
import org.bakasu.bakasu.domain.model.ThemeBundleHomePayload
import org.bakasu.bakasu.domain.model.ThemeBundleManifest
import org.bakasu.bakasu.domain.model.ThemeBundlePart
import org.bakasu.bakasu.domain.model.ThemeBundleThemePayload
import org.bakasu.bakasu.ui.theme.BackgroundManager
import org.bakasu.bakasu.ui.theme.BottomBarStyle
import org.bakasu.bakasu.ui.theme.CardConfig
import org.bakasu.bakasu.ui.theme.ThemeConfig

/**
 * Decoupled bridge for exporting/importing custom strings JSON & refreshing runtime theme state
 * without hard-coupling [ThemeBundleRepository] to custom strings repository internals.
 */
interface ThemeBundleIntegrationHooks {
    fun exportCustomStringsJson(): String? = null
    suspend fun importCustomStringsJson(jsonPayload: String) = Unit
    fun reloadCustomStrings() = Unit
    fun onThemeStateChanged() = Unit
}

data class ThemeBundleExportMetadata(
    val name: String,
    val author: String = "",
    val description: String = "",
    val includedParts: Set<ThemeBundlePart> = ThemeBundlePart.entries.toSet(),
)

class ThemeBundleRepository(
    context: Context,
    private val settings: AppSettingsRepository,
    private val themeRepository: ThemeRepository,
    private val themeConfig: ThemeConfig,
    private val cardConfig: CardConfig,
    private val backgroundManager: BackgroundManager,
    private val homeCustomizationRepository: HomeCustomizationRepository,
    private val sniffer: MediaAssetSniffer,
    private val hooks: ThemeBundleIntegrationHooks = object : ThemeBundleIntegrationHooks {},
) {
    private val appContext = context.applicationContext
    private val bundleMutex = Mutex()
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
        coerceInputValues = true
    }

    fun suggestedExportFileName(themeName: String): String {
        val cleaned = themeName
            .trim()
            .replace(Regex("[^A-Za-z0-9._-]+"), "_")
            .trim('_')
            .take(40)
            .ifEmpty { "Theme" }
        val dateStamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
        return "UranXSU_${cleaned}_$dateStamp.$BUNDLE_EXTENSION"
    }

    suspend fun exportToUri(
        destinationUri: Uri,
        metadata: ThemeBundleExportMetadata,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        bundleMutex.withLock {
            runCatching {
                val outputStream = appContext.contentResolver.openOutputStream(destinationUri, "wt")
                    ?: appContext.contentResolver.openOutputStream(destinationUri)
                    ?: throw IOException("Unable to open output stream for destination URI")
                outputStream.use { stream ->
                    writeBundleToStream(stream, metadata)
                }
            }.onFailure { error ->
                Log.e(TAG, "Failed to export .uxtheme bundle: ${error.message}", error)
            }
        }
    }

    suspend fun exportToDownloads(
        metadata: ThemeBundleExportMetadata,
    ): Result<Uri> = withContext(Dispatchers.IO) {
        bundleMutex.withLock {
            runCatching {
                val fileName = suggestedExportFileName(metadata.name)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                        put(MediaStore.MediaColumns.MIME_TYPE, BUNDLE_MIME_TYPE)
                        put(
                            MediaStore.MediaColumns.RELATIVE_PATH,
                            "${Environment.DIRECTORY_DOWNLOADS}/UranXSU/Themes",
                        )
                        put(MediaStore.MediaColumns.IS_PENDING, 1)
                    }
                    val resolver = appContext.contentResolver
                    val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                        ?: throw IOException("Failed to create MediaStore entry in Downloads")
                    try {
                        val stream = resolver.openOutputStream(uri)
                            ?: throw IOException("Unable to open MediaStore output stream")
                        stream.use { out ->
                            writeBundleToStream(out, metadata)
                        }
                        val done = ContentValues().apply {
                            put(MediaStore.MediaColumns.IS_PENDING, 0)
                        }
                        resolver.update(uri, done, null, null)
                        uri
                    } catch (t: Throwable) {
                        runCatching { resolver.delete(uri, null, null) }
                        throw t
                    }
                } else {
                    val outDir = File(appContext.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: appContext.filesDir, "Themes")
                    outDir.mkdirs()
                    val outFile = File(outDir, fileName)
                    val tempFile = File(outDir, ".$fileName.${UUID.randomUUID()}.tmp")
                    try {
                        FileOutputStream(tempFile).use { stream ->
                            writeBundleToStream(stream, metadata)
                        }
                        sniffer.atomicReplace(tempFile, outFile)
                        Uri.fromFile(outFile)
                    } catch (t: Throwable) {
                        tempFile.delete()
                        throw t
                    }
                }
            }.onFailure { error ->
                Log.e(TAG, "Failed to export .uxtheme to Downloads: ${error.message}", error)
            }
        }
    }

    suspend fun prepareImport(sourceUri: Uri): Result<PreparedThemeBundle> = withContext(Dispatchers.IO) {
        bundleMutex.withLock {
            val stagingDir = File(appContext.cacheDir, "$STAGING_DIR_PREFIX${UUID.randomUUID()}")
            try {
                stagingDir.mkdirs()
                val stagingCanonicalPrefix = stagingDir.canonicalPath + File.separator
                val extractedAssets = LinkedHashMap<String, File>()
                val seenEntries = HashSet<String>()
                var manifestJsonText: String? = null
                var themeJsonText: String? = null
                var homeJsonText: String? = null
                var stringsJsonText: String? = null
                var entryCount = 0
                var totalBytes = 0L

                val rawInput = appContext.contentResolver.openInputStream(sourceUri)
                    ?: throw IOException("Unable to open theme bundle URI")

                rawInput.use { stream ->
                    ZipInputStream(BufferedInputStream(stream)).use { zis ->
                        while (true) {
                            val entry = zis.nextEntry ?: break
                            try {
                                entryCount++
                                if (entryCount > MAX_ENTRIES) {
                                    throw IOException("Bundle exceeds maximum entry count ($MAX_ENTRIES)")
                                }
                                if (entry.isDirectory) {
                                    throw IOException("Unexpected directory entry in theme bundle: ${entry.name}")
                                }
                                val entryName = entry.name
                                if (!isAllowedEntryPath(entryName)) {
                                    throw IOException("Unsafe or disallowed entry path in bundle: $entryName")
                                }
                                if (!seenEntries.add(entryName)) {
                                    throw IOException("Duplicate entry in theme bundle: $entryName")
                                }

                                if (entryName.startsWith(ASSETS_PREFIX)) {
                                    val assetFile = File(stagingDir, entryName)
                                    val assetCanonical = assetFile.canonicalPath
                                    if (!assetCanonical.startsWith(stagingCanonicalPrefix)) {
                                        throw IOException("Zip-slip detected for entry: $entryName")
                                    }
                                    assetFile.parentFile?.mkdirs()
                                    val copied = copyBoundedZipEntryToFile(
                                        zis = zis,
                                        target = assetFile,
                                        maxEntryBytes = MAX_SINGLE_ASSET_BYTES,
                                        currentTotalBytes = totalBytes,
                                        maxTotalBytes = MAX_TOTAL_BYTES,
                                    )
                                    totalBytes += copied
                                    extractedAssets[entryName] = assetFile
                                } else {
                                    val jsonBytes = readBoundedZipEntryBytes(
                                        zis = zis,
                                        maxEntryBytes = MAX_JSON_BYTES,
                                        currentTotalBytes = totalBytes,
                                        maxTotalBytes = MAX_TOTAL_BYTES,
                                    )
                                    totalBytes += jsonBytes.size.toLong()
                                    val text = jsonBytes.toString(Charsets.UTF_8)
                                    when (entryName) {
                                        ENTRY_MANIFEST -> manifestJsonText = text
                                        ENTRY_THEME -> themeJsonText = text
                                        ENTRY_HOME -> homeJsonText = text
                                        ENTRY_STRINGS -> stringsJsonText = text
                                    }
                                }
                            } finally {
                                zis.closeEntry()
                            }
                        }
                    }
                }

                val rawManifest = manifestJsonText
                    ?: throw IOException("Bundle is missing $ENTRY_MANIFEST")
                val manifest = json.decodeFromString(ThemeBundleManifest.serializer(), rawManifest)
                if (manifest.schemaVersion !in 1..ThemeBundleManifest.CURRENT_SCHEMA_VERSION) {
                    throw IOException("Unsupported theme bundle schema version: ${manifest.schemaVersion}")
                }

                val warnings = mutableListOf<String>()
                if (manifest.appVersionCode > BuildConfig.VERSION_CODE && BuildConfig.VERSION_CODE > 0) {
                    warnings += "Bundle was created by a newer UranXSU version (${manifest.appVersionCode})"
                }

                // Verify every declared asset exists and matches SHA-256 + byte length, and no undeclared assets exist
                for ((declaredPath, expectedChecksum) in manifest.assets) {
                    if (!isAllowedAssetPath(declaredPath)) {
                        throw IOException("Disallowed asset path in manifest: $declaredPath")
                    }
                    val file = extractedAssets[declaredPath]
                        ?: throw IOException("Bundle is missing declared asset: $declaredPath")
                    val actualLength = file.length()
                    if (actualLength != expectedChecksum.bytes) {
                        throw IOException("Asset size mismatch for $declaredPath")
                    }
                    val actualSha256 = sha256Hex(file)
                    if (!actualSha256.equals(expectedChecksum.sha256, ignoreCase = true)) {
                        throw IOException("SHA-256 checksum mismatch for $declaredPath")
                    }
                }
                for (presentAssetPath in extractedAssets.keys) {
                    if (presentAssetPath !in manifest.assets) {
                        throw IOException("Undeclared asset found in bundle: $presentAssetPath")
                    }
                }

                // Validate media headers & decodability for every extracted asset
                val sniffedAssets = HashMap<String, SniffedMedia>(extractedAssets.size)
                for ((assetPath, file) in extractedAssets) {
                    val sniffed = sniffer.sniffFile(file)
                        ?: throw IOException("Unrecognized media format for $assetPath")
                    val validation = sniffer.validateDecodable(file, sniffed)
                    if (!validation.valid) {
                        throw IOException(
                            "Invalid media asset $assetPath: ${validation.failureReason ?: "decode failed"}",
                        )
                    }
                    sniffedAssets[assetPath] = sniffed
                }

                val themePayload = themeJsonText?.let {
                    json.decodeFromString(ThemeBundleThemePayload.serializer(), it)
                }
                val homePayload = homeJsonText?.let {
                    json.decodeFromString(ThemeBundleHomePayload.serializer(), it)
                }
                val validatedStringsJson = stringsJsonText?.also { raw ->
                    // Ensure strings.json is valid JSON object before staging
                    json.parseToJsonElement(raw).jsonObject
                }

                // Validate asset references inside themePayload & homePayload
                themePayload?.backgroundAssetPath?.let { bgPath ->
                    val sniffed = sniffedAssets[bgPath]
                        ?: throw IOException("Missing wallpaper asset referenced by theme.json: $bgPath")
                    if (sniffed.mediaType == BackgroundMediaType.VIDEO) {
                        warnings += "Includes a looping video wallpaper"
                    }
                }
                themePayload?.backgroundPosterAssetPath?.let { posterPath ->
                    val sniffed = sniffedAssets[posterPath]
                        ?: throw IOException("Missing wallpaper poster referenced by theme.json: $posterPath")
                    if (sniffed.mediaType == BackgroundMediaType.VIDEO) {
                        throw IOException("Wallpaper poster must be an image, not a video")
                    }
                }
                homePayload?.bannerAssetPath?.let { bannerPath ->
                    val sniffed = sniffedAssets[bannerPath]
                        ?: throw IOException("Missing banner image referenced by home.json: $bannerPath")
                    if (sniffed.mediaType == BackgroundMediaType.VIDEO) {
                        throw IOException("Home banner asset must be an image or GIF")
                    }
                }
                homePayload?.titleAssetPath?.let { titlePath ->
                    val sniffed = sniffedAssets[titlePath]
                        ?: throw IOException("Missing title image referenced by home.json: $titlePath")
                    if (sniffed.mediaType == BackgroundMediaType.VIDEO) {
                        throw IOException("Home title asset must be an image or GIF")
                    }
                }

                val declaredParts = manifest.parts.toSet()
                val allowPart: (ThemeBundlePart) -> Boolean = { part ->
                    declaredParts.isEmpty() || part in declaredParts
                }
                val availableParts = LinkedHashSet<ThemeBundlePart>()
                if (themePayload != null && allowPart(ThemeBundlePart.COLORS_AND_STYLE)) {
                    availableParts.add(ThemeBundlePart.COLORS_AND_STYLE)
                }
                if (themePayload != null && allowPart(ThemeBundlePart.WALLPAPER)) {
                    val hasWallpaperAsset = themePayload.backgroundAssetPath != null &&
                        themePayload.backgroundMediaType != BackgroundMediaType.NONE
                    if (hasWallpaperAsset || ThemeBundlePart.WALLPAPER in declaredParts) {
                        availableParts.add(ThemeBundlePart.WALLPAPER)
                    }
                }
                if (homePayload != null && allowPart(ThemeBundlePart.HOME_BANNER_AND_LAYOUT)) {
                    availableParts.add(ThemeBundlePart.HOME_BANNER_AND_LAYOUT)
                }
                if (validatedStringsJson != null && allowPart(ThemeBundlePart.CUSTOM_STRINGS)) {
                    availableParts.add(ThemeBundlePart.CUSTOM_STRINGS)
                }
                if (availableParts.isEmpty()) {
                    throw IOException("Theme bundle contains no importable parts")
                }

                val previewFile = resolvePreviewFile(
                    extractedAssets = extractedAssets,
                    sniffedAssets = sniffedAssets,
                    themePayload = themePayload,
                    homePayload = homePayload,
                )

                Result.success(
                    PreparedThemeBundle(
                        stagingDirPath = stagingDir.absolutePath,
                        manifest = manifest,
                        availableParts = availableParts,
                        previewImagePath = previewFile?.absolutePath,
                        warnings = warnings,
                        themePayload = themePayload,
                        homePayload = homePayload,
                        stringsJson = validatedStringsJson,
                    ),
                )
            } catch (e: Exception) {
                Log.e(TAG, "Failed to prepare .uxtheme import: ${e.message}", e)
                stagingDir.deleteRecursively()
                Result.failure(e)
            }
        }
    }

    fun discardPrepared(prepared: PreparedThemeBundle) {
        val stagingDir = File(prepared.stagingDirPath)
        val cachePrefix = runCatching { appContext.cacheDir.canonicalPath + File.separator }.getOrNull() ?: return
        val stagingCanonical = runCatching { stagingDir.canonicalPath }.getOrNull() ?: return
        if (stagingCanonical.startsWith(cachePrefix) && stagingDir.name.startsWith(STAGING_DIR_PREFIX)) {
            stagingDir.deleteRecursively()
        }
    }

    suspend fun applyImport(
        prepared: PreparedThemeBundle,
        selectedParts: Set<ThemeBundlePart>,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        bundleMutex.withLock {
            val effectiveParts = selectedParts.intersect(prepared.availableParts)
            if (effectiveParts.isEmpty()) {
                return@withLock Result.failure(IllegalArgumentException("No valid theme bundle parts selected"))
            }

            val stagingDir = File(prepared.stagingDirPath)
            val cachePrefix = appContext.cacheDir.canonicalPath + File.separator
            if (!stagingDir.isDirectory || !stagingDir.canonicalPath.startsWith(cachePrefix)) {
                return@withLock Result.failure(IOException("Prepared bundle staging directory is no longer available"))
            }

            val rollbackDir = File(appContext.cacheDir, "uxtheme-rollback-${UUID.randomUUID()}")
            val prefSnapshot = snapshotPreferences()
            val backgroundsDir = backgroundsDir()
            val bannersDir = homeCustomizationRepository.bannersDir()
            val legacyWallpaperFile = File(appContext.filesDir, LEGACY_WALLPAPER_FILE)

            try {
                rollbackDir.mkdirs()
                val backgroundsBackup = File(rollbackDir, BACKGROUNDS_DIR)
                val bannersBackup = File(rollbackDir, HomeCustomizationRepository.BANNERS_DIR)
                val legacyWallpaperBackup = File(rollbackDir, LEGACY_WALLPAPER_FILE)

                if (backgroundsDir.isDirectory) {
                    copyDirectoryContents(backgroundsDir, backgroundsBackup)
                }
                if (bannersDir.isDirectory) {
                    copyDirectoryContents(bannersDir, bannersBackup)
                }
                if (legacyWallpaperFile.isFile) {
                    sniffer.copyFileAtomic(legacyWallpaperFile, legacyWallpaperBackup)
                }

                if (ThemeBundlePart.COLORS_AND_STYLE in effectiveParts) {
                    val payload = prepared.themePayload
                        ?: throw IOException("Missing theme payload for COLORS_AND_STYLE")
                    applyColorsAndStyle(payload)
                }

                if (ThemeBundlePart.WALLPAPER in effectiveParts) {
                    val payload = prepared.themePayload
                        ?: throw IOException("Missing theme payload for WALLPAPER")
                    applyWallpaper(payload, stagingDir)
                }

                if (ThemeBundlePart.HOME_BANNER_AND_LAYOUT in effectiveParts) {
                    val homePayload = prepared.homePayload
                        ?: throw IOException("Missing home payload for HOME_BANNER_AND_LAYOUT")
                    val bannerFile = homePayload.bannerAssetPath?.let { path ->
                        if (!isAllowedAssetPath(path)) throw IOException("Disallowed banner path: $path")
                        File(stagingDir, path)
                    }
                    val titleFile = homePayload.titleAssetPath?.let { path ->
                        if (!isAllowedAssetPath(path)) throw IOException("Disallowed title path: $path")
                        File(stagingDir, path)
                    }
                    homeCustomizationRepository.importPayload(
                        payload = homePayload,
                        stagedBannerFile = bannerFile,
                        stagedTitleFile = titleFile,
                    )
                }

                if (ThemeBundlePart.CUSTOM_STRINGS in effectiveParts) {
                    val stringsPayload = prepared.stringsJson
                        ?: throw IOException("Missing strings payload for CUSTOM_STRINGS")
                    applyCustomStringsJson(stringsPayload)
                }

                reloadLiveStateAfterApply()
                discardPrepared(prepared)
                Result.success(Unit)
            } catch (error: Exception) {
                Log.e(TAG, "Theme bundle import failed, rolling back: ${error.message}", error)
                rollbackTransaction(
                    rollbackDir = rollbackDir,
                    prefSnapshot = prefSnapshot,
                    backgroundsDir = backgroundsDir,
                    bannersDir = bannersDir,
                    legacyWallpaperFile = legacyWallpaperFile,
                )
                Result.failure(error)
            } finally {
                rollbackDir.deleteRecursively()
            }
        }
    }

    private fun writeBundleToStream(
        outputStream: OutputStream,
        metadata: ThemeBundleExportMetadata,
    ) {
        val partsToInclude = metadata.includedParts
        val actualParts = mutableListOf<ThemeBundlePart>()
        val assetsToPack = LinkedHashMap<String, File>()
        val assetChecksums = LinkedHashMap<String, AssetChecksum>()

        var themePayload: ThemeBundleThemePayload? = null
        if (ThemeBundlePart.COLORS_AND_STYLE in partsToInclude || ThemeBundlePart.WALLPAPER in partsToInclude) {
            val baseTheme = buildThemePayload(includeWallpaper = ThemeBundlePart.WALLPAPER in partsToInclude)
            if (ThemeBundlePart.COLORS_AND_STYLE in partsToInclude) {
                actualParts += ThemeBundlePart.COLORS_AND_STYLE
            }
            if (ThemeBundlePart.WALLPAPER in partsToInclude) {
                val wallpaperFile = resolveCurrentWallpaperFile()
                val posterFile = resolveCurrentWallpaperPosterFile()
                if (wallpaperFile != null && wallpaperFile.isFile) {
                    val sniffed = sniffer.sniffFile(wallpaperFile)
                    if (sniffed != null) {
                        val assetPath = "assets/wallpaper.${sniffed.extension}"
                        assetsToPack[assetPath] = wallpaperFile
                        val posterAssetPath = if (
                            sniffed.mediaType == BackgroundMediaType.VIDEO &&
                            posterFile != null &&
                            posterFile.isFile
                        ) {
                            val pPath = "assets/wallpaper_poster.jpg"
                            assetsToPack[pPath] = posterFile
                            pPath
                        } else {
                            null
                        }
                        themePayload = baseTheme.copy(
                            backgroundMediaType = sniffed.mediaType,
                            backgroundAssetPath = assetPath,
                            backgroundPosterAssetPath = posterAssetPath,
                        )
                        actualParts += ThemeBundlePart.WALLPAPER
                    } else {
                        themePayload = baseTheme
                    }
                } else {
                    themePayload = baseTheme
                    actualParts += ThemeBundlePart.WALLPAPER
                }
            } else {
                themePayload = baseTheme.copy(
                    backgroundMediaType = BackgroundMediaType.NONE,
                    backgroundAssetPath = null,
                    backgroundPosterAssetPath = null,
                )
            }
        }

        var homePayload: ThemeBundleHomePayload? = null
        if (ThemeBundlePart.HOME_BANNER_AND_LAYOUT in partsToInclude) {
            val exported = homeCustomizationRepository.exportPayload()
            homeCustomizationRepository.resolveBannerImageFile()?.let { file ->
                val path = exported.bannerAssetPath ?: "assets/${file.name}"
                assetsToPack[path] = file
            }
            homeCustomizationRepository.resolveTitleImageFile()?.let { file ->
                val path = exported.titleAssetPath ?: "assets/${file.name}"
                assetsToPack[path] = file
            }
            homePayload = exported
            actualParts += ThemeBundlePart.HOME_BANNER_AND_LAYOUT
        }

        var stringsJson: String? = null
        if (ThemeBundlePart.CUSTOM_STRINGS in partsToInclude) {
            stringsJson = hooks.exportCustomStringsJson() ?: readFallbackStringsJson()
            if (!stringsJson.isNullOrBlank()) {
                actualParts += ThemeBundlePart.CUSTOM_STRINGS
            }
        }

        for ((assetPath, file) in assetsToPack) {
            assetChecksums[assetPath] = AssetChecksum(
                sha256 = sha256Hex(file),
                bytes = file.length(),
            )
        }

        val manifest = ThemeBundleManifest(
            schemaVersion = ThemeBundleManifest.CURRENT_SCHEMA_VERSION,
            name = metadata.name.trim().ifEmpty { "UranXSU Theme" },
            author = metadata.author.trim(),
            description = metadata.description.trim(),
            createdAtEpochMs = System.currentTimeMillis(),
            appVersionCode = BuildConfig.VERSION_CODE,
            parts = actualParts.distinct(),
            assets = assetChecksums,
        )

        ZipOutputStream(BufferedOutputStream(outputStream)).use { zos ->
            zos.setLevel(Deflater.DEFAULT_COMPRESSION)
            writeDeflatedEntry(
                zos = zos,
                entryName = ENTRY_MANIFEST,
                data = json.encodeToString(ThemeBundleManifest.serializer(), manifest).toByteArray(Charsets.UTF_8),
            )
            themePayload?.let { payload ->
                writeDeflatedEntry(
                    zos = zos,
                    entryName = ENTRY_THEME,
                    data = json.encodeToString(ThemeBundleThemePayload.serializer(), payload).toByteArray(Charsets.UTF_8),
                )
            }
            homePayload?.let { payload ->
                writeDeflatedEntry(
                    zos = zos,
                    entryName = ENTRY_HOME,
                    data = json.encodeToString(ThemeBundleHomePayload.serializer(), payload).toByteArray(Charsets.UTF_8),
                )
            }
            stringsJson?.takeIf { it.isNotBlank() }?.let { raw ->
                writeDeflatedEntry(
                    zos = zos,
                    entryName = ENTRY_STRINGS,
                    data = raw.toByteArray(Charsets.UTF_8),
                )
            }
            for ((assetPath, file) in assetsToPack) {
                writeStoredFileEntry(zos, assetPath, file)
            }
            zos.finish()
        }
    }

    private fun buildThemePayload(includeWallpaper: Boolean): ThemeBundleThemePayload {
        val mediaTypeName = settings.getString(KEY_BACKGROUND_MEDIA_TYPE, null)
        val storedMediaType = BackgroundMediaType.entries.find { it.name == mediaTypeName }
            ?: if (settings.getString(KEY_CUSTOM_BACKGROUND, null) != null) {
                BackgroundMediaType.STATIC_IMAGE
            } else {
                BackgroundMediaType.NONE
            }
        val scrimName = settings.getString(KEY_BACKGROUND_SCRIM_MODE, BackgroundScrimMode.SURFACE_TINT.name)
        val scrimMode = BackgroundScrimMode.entries.find { it.name == scrimName }
            ?: BackgroundScrimMode.SURFACE_TINT

        return ThemeBundleThemePayload(
            themeMode = settings.getString(KEY_THEME_MODE, "system") ?: "system",
            useDynamicColor = settings.getBoolean(KEY_USE_DYNAMIC_COLOR, true),
            seedColor = themeRepository.loadSeedColor(),
            hasSeedColor = settings.contains(KEY_THEME_SEED_COLOR),
            colorSpec = settings.getString(KEY_DYNAMIC_COLOR_SPEC, "SPEC_2021") ?: "SPEC_2021",
            paletteStyle = settings.getString(KEY_DYNAMIC_PALETTE_STYLE, "TonalSpot") ?: "TonalSpot",
            useBackgroundSeedColor = settings.getBoolean(KEY_USE_BACKGROUND_SEED_COLOR, false),
            backgroundMediaType = if (includeWallpaper) storedMediaType else BackgroundMediaType.NONE,
            backgroundDim = settings.getFloat(KEY_BACKGROUND_DIM, 0f).coerceIn(0f, 1f),
            backgroundDualDim = settings.getBoolean(KEY_BACKGROUND_DUAL_DIM, false),
            backgroundDayDim = settings.getFloat(KEY_BACKGROUND_DAY_DIM, 0f).coerceIn(0f, 1f),
            backgroundNightDim = settings.getFloat(KEY_BACKGROUND_NIGHT_DIM, 0.25f).coerceIn(0f, 1f),
            backgroundScrimMode = scrimMode,
            backgroundBlurDp = settings.getFloat(KEY_BACKGROUND_BLUR_DP, 0f).coerceIn(0f, 25f),
            cardAlpha = settings.getFloat(KEY_CARD_ALPHA, cardConfig.cardAlpha).coerceIn(0f, 1f),
            isCustomAlphaSet = settings.getBoolean(KEY_IS_CUSTOM_ALPHA_SET, cardConfig.isCustomAlphaSet),
            isEnableBlur = settings.getBoolean(KEY_ENABLE_BLUR, false),
            isEnableBlurExp = settings.getBoolean(KEY_ENABLE_BLUR_EXP, false),
            blurExpRadius = settings.getFloat(KEY_BLUR_EXP_RADIUS, 45f).coerceIn(15f, 60f),
            preferGlassTopAppBar = settings.getBoolean(KEY_GLASS_TOP_APP_BAR, false),
            topBarBlurRadius = settings.getInt(KEY_TOP_BAR_BLUR_RADIUS, 25).coerceIn(0, 60),
            isHighContrastMode = settings.getBoolean(KEY_HIGH_CONTRAST_MODE, false),
            bottomBarStyle = settings.getInt(KEY_BOTTOM_BAR_STYLE, 0),
            useBuiltinMonoFont = settings.getBoolean(KEY_USE_BUILTIN_MONO_FONT, false),
            isFlashCardBackgroundEnabled = settings.getBoolean(KEY_FLASH_CARD_BACKGROUND_ENABLED, true),
        )
    }

    private suspend fun applyColorsAndStyle(payload: ThemeBundleThemePayload) {
        val sanitizedMode = when (payload.themeMode) {
            "dark", "light", "system" -> payload.themeMode
            else -> "system"
        }
        settings.editBlocking { prefs ->
            prefs[stringPreferencesKey(KEY_THEME_MODE)] = sanitizedMode
            prefs[booleanPreferencesKey(KEY_USE_DYNAMIC_COLOR)] = payload.useDynamicColor
            if (payload.hasSeedColor) {
                prefs[intPreferencesKey(KEY_THEME_SEED_COLOR)] = payload.seedColor
            } else {
                prefs.remove(intPreferencesKey(KEY_THEME_SEED_COLOR))
            }
            prefs[stringPreferencesKey(KEY_DYNAMIC_COLOR_SPEC)] = payload.colorSpec
            prefs[stringPreferencesKey(KEY_DYNAMIC_PALETTE_STYLE)] = payload.paletteStyle
            prefs[booleanPreferencesKey(KEY_USE_BACKGROUND_SEED_COLOR)] = payload.useBackgroundSeedColor
            prefs[floatPreferencesKey(KEY_BACKGROUND_DIM)] = payload.backgroundDim.coerceIn(0f, 1f)
            prefs[booleanPreferencesKey(KEY_BACKGROUND_DUAL_DIM)] = payload.backgroundDualDim
            prefs[floatPreferencesKey(KEY_BACKGROUND_DAY_DIM)] = payload.backgroundDayDim.coerceIn(0f, 1f)
            prefs[floatPreferencesKey(KEY_BACKGROUND_NIGHT_DIM)] = payload.backgroundNightDim.coerceIn(0f, 1f)
            prefs[stringPreferencesKey(KEY_BACKGROUND_SCRIM_MODE)] = payload.backgroundScrimMode.name
            prefs[floatPreferencesKey(KEY_BACKGROUND_BLUR_DP)] = payload.backgroundBlurDp.coerceIn(0f, 25f)
            prefs[floatPreferencesKey(KEY_CARD_ALPHA)] = payload.cardAlpha.coerceIn(0f, 1f)
            prefs[booleanPreferencesKey(KEY_IS_CUSTOM_ALPHA_SET)] = payload.isCustomAlphaSet
            prefs[booleanPreferencesKey(KEY_ENABLE_BLUR)] = payload.isEnableBlur
            prefs[booleanPreferencesKey(KEY_ENABLE_BLUR_EXP)] = payload.isEnableBlurExp
            prefs[floatPreferencesKey(KEY_BLUR_EXP_RADIUS)] = payload.blurExpRadius.coerceIn(15f, 60f)
            prefs[booleanPreferencesKey(KEY_GLASS_TOP_APP_BAR)] = payload.preferGlassTopAppBar
            prefs[intPreferencesKey(KEY_TOP_BAR_BLUR_RADIUS)] = payload.topBarBlurRadius.coerceIn(0, 60)
            prefs[booleanPreferencesKey(KEY_HIGH_CONTRAST_MODE)] = payload.isHighContrastMode
            prefs[intPreferencesKey(KEY_BOTTOM_BAR_STYLE)] = payload.bottomBarStyle
            prefs[booleanPreferencesKey(KEY_USE_BUILTIN_MONO_FONT)] = payload.useBuiltinMonoFont
            prefs[booleanPreferencesKey(KEY_FLASH_CARD_BACKGROUND_ENABLED)] = payload.isFlashCardBackgroundEnabled
        }
        backgroundManager.clearBackgroundBlurCache(appContext)
    }

    private suspend fun applyWallpaper(
        payload: ThemeBundleThemePayload,
        stagingDir: File,
    ) {
        val bgDir = backgroundsDir().apply { mkdirs() }
        val legacyFile = File(appContext.filesDir, LEGACY_WALLPAPER_FILE)
        val nextRev = settings.getInt(KEY_BACKGROUND_REVISION, 0) + 1

        val assetPath = payload.backgroundAssetPath
        if (assetPath == null || payload.backgroundMediaType == BackgroundMediaType.NONE) {
            bgDir.listFiles()?.forEach { it.delete() }
            legacyFile.delete()
            backgroundManager.clearBackgroundBlurCache(appContext)
            settings.editBlocking { prefs ->
                prefs.remove(stringPreferencesKey(KEY_CUSTOM_BACKGROUND))
                prefs[booleanPreferencesKey(KEY_CUSTOM_BACKGROUND_ENABLED)] = false
                prefs[stringPreferencesKey(KEY_BACKGROUND_MEDIA_TYPE)] = BackgroundMediaType.NONE.name
                prefs[intPreferencesKey(KEY_BACKGROUND_REVISION)] = nextRev
            }
            return
        }

        if (!isAllowedAssetPath(assetPath)) {
            throw IOException("Disallowed wallpaper asset path: $assetPath")
        }
        val stagedFile = File(stagingDir, assetPath)
        val sniffed = sniffer.sniffFile(stagedFile)
            ?: throw IOException("Staged wallpaper is not a supported media format")
        val targetFile = File(bgDir, "wallpaper.${sniffed.extension}")
        sniffer.copyFileAtomic(stagedFile, targetFile, sniffer.maxBytesFor(sniffed.mediaType))
        bgDir.listFiles()?.forEach { file ->
            if (file.isFile && file.name.startsWith("wallpaper.") && file.name != targetFile.name) {
                file.delete()
            }
        }
        legacyFile.delete()

        val posterFile = File(bgDir, WALLPAPER_POSTER_FILE)
        if (sniffed.mediaType == BackgroundMediaType.VIDEO) {
            val stagedPoster = payload.backgroundPosterAssetPath?.let { posterPath ->
                if (!isAllowedAssetPath(posterPath)) throw IOException("Disallowed poster path: $posterPath")
                File(stagingDir, posterPath)
            }
            if (stagedPoster != null && stagedPoster.isFile) {
                sniffer.copyFileAtomic(stagedPoster, posterFile, MediaAssetSniffer.MAX_IMAGE_BYTES)
            } else {
                sniffer.extractVideoPoster(targetFile, posterFile)
            }
        } else {
            posterFile.delete()
        }

        backgroundManager.clearBackgroundBlurCache(appContext)
        settings.editBlocking { prefs ->
            prefs[stringPreferencesKey(KEY_CUSTOM_BACKGROUND)] = Uri.fromFile(targetFile).toString()
            prefs[booleanPreferencesKey(KEY_CUSTOM_BACKGROUND_ENABLED)] = true
            prefs[stringPreferencesKey(KEY_BACKGROUND_MEDIA_TYPE)] = sniffed.mediaType.name
            prefs[intPreferencesKey(KEY_BACKGROUND_REVISION)] = nextRev
        }
    }

    private suspend fun applyCustomStringsJson(rawJson: String) {
        val root = json.parseToJsonElement(rawJson).jsonObject
        val stringsElement = root["strings"] as? JsonObject
        val pluralsElement = root["plurals"] as? JsonObject
        settings.editBlocking { prefs ->
            val stringsKey = stringPreferencesKey(KEY_CUSTOM_STRINGS_V1)
            if (stringsElement != null && stringsElement.isNotEmpty()) {
                prefs[stringsKey] = stringsElement.toString()
            } else {
                prefs.remove(stringsKey)
            }
            val pluralsKey = stringPreferencesKey(KEY_CUSTOM_PLURALS_V1)
            if (pluralsElement != null && pluralsElement.isNotEmpty()) {
                prefs[pluralsKey] = pluralsElement.toString()
            } else {
                prefs.remove(pluralsKey)
            }
        }
        hooks.importCustomStringsJson(rawJson)
    }

    private fun readFallbackStringsJson(): String? {
        val stringsRaw = settings.getString(KEY_CUSTOM_STRINGS_V1, null)
        val pluralsRaw = settings.getString(KEY_CUSTOM_PLURALS_V1, null)
        if (stringsRaw.isNullOrBlank() && pluralsRaw.isNullOrBlank()) return null
        val sPart = stringsRaw?.takeIf { it.isNotBlank() } ?: "{}"
        val pPart = pluralsRaw?.takeIf { it.isNotBlank() } ?: "{}"
        return """{"schemaVersion":1,"strings":$sPart,"plurals":$pPart}"""
    }

    private suspend fun reloadLiveStateAfterApply() {
        withContext(Dispatchers.Main.immediate) {
            themeConfig.forceDarkMode = themeRepository.loadThemeMode()
            themeConfig.seedColor = themeRepository.loadSeedColor()
            themeConfig.useDynamicColor = themeRepository.loadDynamicColorState()
            themeConfig.dynamicColorSpec = themeRepository.loadDynamicColorSpec()
            themeConfig.dynamicPaletteStyle = themeRepository.loadDynamicPaletteStyle(themeConfig.dynamicColorSpec)
            themeConfig.isEnableBlur = settings.getBoolean(KEY_ENABLE_BLUR, false)
            themeConfig.bottomBarStyle = BottomBarStyle.fromOrdinal(settings.getInt(KEY_BOTTOM_BAR_STYLE, 0))
            themeConfig.useBuiltinMonoFont = settings.getBoolean(KEY_USE_BUILTIN_MONO_FONT, false)
            cardConfig.load()
            backgroundManager.loadCustomBackground()
            homeCustomizationRepository.reloadFromSettings()
            hooks.reloadCustomStrings()
            hooks.onThemeStateChanged()
        }
    }

    private suspend fun rollbackTransaction(
        rollbackDir: File,
        prefSnapshot: Map<String, SnapshotPrefValue?>,
        backgroundsDir: File,
        bannersDir: File,
        legacyWallpaperFile: File,
    ) {
        runCatching {
            val bgBackup = File(rollbackDir, BACKGROUNDS_DIR)
            if (backgroundsDir.exists()) backgroundsDir.deleteRecursively()
            if (bgBackup.isDirectory) {
                copyDirectoryContents(bgBackup, backgroundsDir)
            }
        }
        runCatching {
            val bannerBackup = File(rollbackDir, HomeCustomizationRepository.BANNERS_DIR)
            if (bannersDir.exists()) bannersDir.deleteRecursively()
            if (bannerBackup.isDirectory) {
                copyDirectoryContents(bannerBackup, bannersDir)
            }
        }
        runCatching {
            val legacyBackup = File(rollbackDir, LEGACY_WALLPAPER_FILE)
            if (legacyBackup.isFile) {
                sniffer.copyFileAtomic(legacyBackup, legacyWallpaperFile)
            } else {
                legacyWallpaperFile.delete()
            }
        }
        runCatching {
            restorePreferences(prefSnapshot)
        }
        runCatching {
            backgroundManager.clearBackgroundBlurCache(appContext)
            reloadLiveStateAfterApply()
        }
    }

    private fun snapshotPreferences(): Map<String, SnapshotPrefValue?> {
        val map = LinkedHashMap<String, SnapshotPrefValue?>(TRACKED_PREF_KEYS.size)
        for ((key, kind) in TRACKED_PREF_KEYS) {
            map[key] = if (!settings.contains(key)) {
                null
            } else {
                when (kind) {
                    PrefKind.BOOLEAN -> SnapshotPrefValue.BoolVal(settings.getBoolean(key, false))
                    PrefKind.INT -> SnapshotPrefValue.IntVal(settings.getInt(key, 0))
                    PrefKind.LONG -> SnapshotPrefValue.LongVal(settings.getLong(key, 0L))
                    PrefKind.FLOAT -> SnapshotPrefValue.FloatVal(settings.getFloat(key, 0f))
                    PrefKind.STRING -> settings.getString(key, null)?.let { SnapshotPrefValue.StringVal(it) }
                    PrefKind.STRING_SET -> SnapshotPrefValue.StringSetVal(settings.getStringSet(key, emptySet()))
                }
            }
        }
        return map
    }

    private suspend fun restorePreferences(snapshot: Map<String, SnapshotPrefValue?>) {
        settings.editBlocking { prefs ->
            for ((key, kind) in TRACKED_PREF_KEYS) {
                val value = snapshot[key]
                if (value == null) {
                    removeKeyByKind(prefs, key, kind)
                } else {
                    when (value) {
                        is SnapshotPrefValue.BoolVal -> prefs[booleanPreferencesKey(key)] = value.value
                        is SnapshotPrefValue.IntVal -> prefs[intPreferencesKey(key)] = value.value
                        is SnapshotPrefValue.LongVal -> prefs[longPreferencesKey(key)] = value.value
                        is SnapshotPrefValue.FloatVal -> prefs[floatPreferencesKey(key)] = value.value
                        is SnapshotPrefValue.StringVal -> prefs[stringPreferencesKey(key)] = value.value
                        is SnapshotPrefValue.StringSetVal -> prefs[stringSetPreferencesKey(key)] = value.value
                    }
                }
            }
        }
    }

    private fun removeKeyByKind(prefs: MutablePreferences, key: String, kind: PrefKind) {
        when (kind) {
            PrefKind.BOOLEAN -> prefs.remove(booleanPreferencesKey(key))
            PrefKind.INT -> prefs.remove(intPreferencesKey(key))
            PrefKind.LONG -> prefs.remove(longPreferencesKey(key))
            PrefKind.FLOAT -> prefs.remove(floatPreferencesKey(key))
            PrefKind.STRING -> prefs.remove(stringPreferencesKey(key))
            PrefKind.STRING_SET -> prefs.remove(stringSetPreferencesKey(key))
        }
    }

    private fun backgroundsDir(): File = File(appContext.filesDir, BACKGROUNDS_DIR)

    private fun resolveCurrentWallpaperFile(): File? {
        val uriString = settings.getString(KEY_CUSTOM_BACKGROUND, null)
        if (!uriString.isNullOrBlank()) {
            val parsed = runCatching { uriString.toUri() }.getOrNull()
            if (parsed != null && (parsed.scheme == "file" || parsed.scheme.isNullOrEmpty())) {
                val file = parsed.path?.let(::File)
                if (file != null && file.isFile) return file
            }
        }
        val bgDir = backgroundsDir()
        if (bgDir.isDirectory) {
            bgDir.listFiles()
                ?.firstOrNull { it.isFile && it.name.startsWith("wallpaper.") }
                ?.let { return it }
        }
        val legacy = File(appContext.filesDir, LEGACY_WALLPAPER_FILE)
        return legacy.takeIf { it.isFile }
    }

    private fun resolveCurrentWallpaperPosterFile(): File? {
        val poster = File(backgroundsDir(), WALLPAPER_POSTER_FILE)
        return poster.takeIf { it.isFile }
    }

    private fun resolvePreviewFile(
        extractedAssets: Map<String, File>,
        sniffedAssets: Map<String, SniffedMedia>,
        themePayload: ThemeBundleThemePayload?,
        homePayload: ThemeBundleHomePayload?,
    ): File? {
        val candidates = listOfNotNull(
            homePayload?.bannerAssetPath,
            themePayload?.backgroundPosterAssetPath,
            themePayload?.backgroundAssetPath,
            homePayload?.titleAssetPath,
        )
        for (path in candidates) {
            val sniffed = sniffedAssets[path] ?: continue
            if (sniffed.mediaType != BackgroundMediaType.VIDEO) {
                return extractedAssets[path]
            }
        }
        return null
    }

    private fun copyDirectoryContents(srcDir: File, dstDir: File) {
        dstDir.mkdirs()
        srcDir.listFiles()?.forEach { child ->
            if (child.isFile) {
                sniffer.copyFileAtomic(child, File(dstDir, child.name))
            }
        }
    }

    private fun writeDeflatedEntry(zos: ZipOutputStream, entryName: String, data: ByteArray) {
        val entry = ZipEntry(entryName).apply {
            method = ZipEntry.DEFLATED
        }
        zos.putNextEntry(entry)
        zos.write(data)
        zos.closeEntry()
    }

    private fun writeStoredFileEntry(zos: ZipOutputStream, entryName: String, file: File) {
        val crc = CRC32()
        var size = 0L
        val buffer = ByteArray(IO_BUFFER_BYTES)
        FileInputStream(file).use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                crc.update(buffer, 0, read)
                size += read
            }
        }
        val entry = ZipEntry(entryName).apply {
            method = ZipEntry.STORED
            this.size = size
            compressedSize = size
            this.crc = crc.value
        }
        zos.putNextEntry(entry)
        FileInputStream(file).use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                zos.write(buffer, 0, read)
            }
        }
        zos.closeEntry()
    }

    private fun readBoundedZipEntryBytes(
        zis: ZipInputStream,
        maxEntryBytes: Long,
        currentTotalBytes: Long,
        maxTotalBytes: Long,
    ): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(IO_BUFFER_BYTES)
        var entryTotal = 0L
        while (true) {
            val read = zis.read(buffer)
            if (read <= 0) break
            entryTotal += read
            if (entryTotal > maxEntryBytes) {
                throw IOException("JSON entry exceeds limit ($maxEntryBytes bytes)")
            }
            if (currentTotalBytes + entryTotal > maxTotalBytes) {
                throw IOException("Total extracted bundle size exceeds limit ($maxTotalBytes bytes)")
            }
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private fun copyBoundedZipEntryToFile(
        zis: ZipInputStream,
        target: File,
        maxEntryBytes: Long,
        currentTotalBytes: Long,
        maxTotalBytes: Long,
    ): Long {
        val buffer = ByteArray(IO_BUFFER_BYTES)
        var entryTotal = 0L
        FileOutputStream(target).use { output ->
            while (true) {
                val read = zis.read(buffer)
                if (read <= 0) break
                entryTotal += read
                if (entryTotal > maxEntryBytes) {
                    throw IOException("Asset entry exceeds limit ($maxEntryBytes bytes)")
                }
                if (currentTotalBytes + entryTotal > maxTotalBytes) {
                    throw IOException("Total extracted bundle size exceeds limit ($maxTotalBytes bytes)")
                }
                output.write(buffer, 0, read)
            }
            output.flush()
        }
        if (entryTotal <= 0L) {
            throw IOException("Empty asset entry in bundle: ${target.name}")
        }
        return entryTotal
    }

    private fun sha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(IO_BUFFER_BYTES)
        FileInputStream(file).use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString(separator = "") { b -> "%02x".format(Locale.US, b) }
    }

    private enum class PrefKind {
        BOOLEAN,
        INT,
        LONG,
        FLOAT,
        STRING,
        STRING_SET,
    }

    private sealed interface SnapshotPrefValue {
        data class BoolVal(val value: Boolean) : SnapshotPrefValue
        data class IntVal(val value: Int) : SnapshotPrefValue
        data class LongVal(val value: Long) : SnapshotPrefValue
        data class FloatVal(val value: Float) : SnapshotPrefValue
        data class StringVal(val value: String) : SnapshotPrefValue
        data class StringSetVal(val value: Set<String>) : SnapshotPrefValue
    }

    companion object {
        private const val TAG = "ThemeBundleRepository"
        private const val IO_BUFFER_BYTES = 16 * 1024
        private const val STAGING_DIR_PREFIX = "uxtheme-stage-"

        const val BUNDLE_EXTENSION = "uxtheme"
        const val BUNDLE_MIME_TYPE = "application/octet-stream"

        const val BACKGROUNDS_DIR = "backgrounds"
        const val WALLPAPER_POSTER_FILE = "wallpaper_poster.jpg"
        const val LEGACY_WALLPAPER_FILE = "custom_background.jpg"

        const val ENTRY_MANIFEST = "manifest.json"
        const val ENTRY_THEME = "theme.json"
        const val ENTRY_HOME = "home.json"
        const val ENTRY_STRINGS = "strings.json"
        const val ASSETS_PREFIX = "assets/"

        const val MAX_ENTRIES = 32
        const val MAX_JSON_BYTES: Long = 512L * 1024L
        const val MAX_SINGLE_ASSET_BYTES: Long = 64L * 1024L * 1024L
        const val MAX_TOTAL_BYTES: Long = 128L * 1024L * 1024L

        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_THEME_SEED_COLOR = "theme_seed_color"
        const val KEY_USE_DYNAMIC_COLOR = "use_dynamic_color"
        const val KEY_DYNAMIC_COLOR_SPEC = "dynamic_color_spec"
        const val KEY_DYNAMIC_PALETTE_STYLE = "dynamic_palette_style"
        const val KEY_USE_BACKGROUND_SEED_COLOR = "use_background_seed_color"
        const val KEY_CUSTOM_BACKGROUND = "custom_background"
        const val KEY_CUSTOM_BACKGROUND_ENABLED = "custom_background_enabled"
        const val KEY_BACKGROUND_MEDIA_TYPE = "background_media_type"
        const val KEY_BACKGROUND_REVISION = "background_revision"
        const val KEY_BACKGROUND_DIM = "background_dim"
        const val KEY_BACKGROUND_DUAL_DIM = "background_dual_dim"
        const val KEY_BACKGROUND_DAY_DIM = "background_day_dim"
        const val KEY_BACKGROUND_NIGHT_DIM = "background_night_dim"
        const val KEY_BACKGROUND_SCRIM_MODE = "background_scrim_mode"
        const val KEY_BACKGROUND_BLUR_DP = "background_blur_dp"
        const val KEY_CARD_ALPHA = "card_alpha"
        const val KEY_IS_CUSTOM_ALPHA_SET = "is_custom_alpha_set"
        const val KEY_ENABLE_BLUR = "enable_blur"
        const val KEY_ENABLE_BLUR_EXP = "enable_blur_exp"
        const val KEY_BLUR_EXP_RADIUS = "blur_exp_radius"
        const val KEY_GLASS_TOP_APP_BAR = "enable_new_top_bar"
        const val KEY_TOP_BAR_BLUR_RADIUS = "top_bar_blur_radius"
        const val KEY_HIGH_CONTRAST_MODE = "high_contrast_mode"
        const val KEY_BOTTOM_BAR_STYLE = "bottom_bar_style"
        const val KEY_USE_BUILTIN_MONO_FONT = "use_builtin_monospace_font"
        const val KEY_FLASH_CARD_BACKGROUND_ENABLED = "flash_card_background_enabled"
        const val KEY_CUSTOM_STRINGS_V1 = "custom_strings_v1"
        const val KEY_CUSTOM_PLURALS_V1 = "custom_plurals_v1"

        private val ALLOWED_ROOT_JSON = setOf(
            ENTRY_MANIFEST,
            ENTRY_THEME,
            ENTRY_HOME,
            ENTRY_STRINGS,
        )

        private val SAFE_ASSET_NAME_REGEX = Regex("^[A-Za-z0-9][A-Za-z0-9._-]{0,127}$")

        private val TRACKED_PREF_KEYS: List<Pair<String, PrefKind>> = listOf(
            KEY_THEME_MODE to PrefKind.STRING,
            KEY_THEME_SEED_COLOR to PrefKind.INT,
            KEY_USE_DYNAMIC_COLOR to PrefKind.BOOLEAN,
            KEY_DYNAMIC_COLOR_SPEC to PrefKind.STRING,
            KEY_DYNAMIC_PALETTE_STYLE to PrefKind.STRING,
            KEY_USE_BACKGROUND_SEED_COLOR to PrefKind.BOOLEAN,
            KEY_CUSTOM_BACKGROUND to PrefKind.STRING,
            KEY_CUSTOM_BACKGROUND_ENABLED to PrefKind.BOOLEAN,
            KEY_BACKGROUND_MEDIA_TYPE to PrefKind.STRING,
            KEY_BACKGROUND_REVISION to PrefKind.INT,
            KEY_BACKGROUND_DIM to PrefKind.FLOAT,
            KEY_BACKGROUND_DUAL_DIM to PrefKind.BOOLEAN,
            KEY_BACKGROUND_DAY_DIM to PrefKind.FLOAT,
            KEY_BACKGROUND_NIGHT_DIM to PrefKind.FLOAT,
            KEY_BACKGROUND_SCRIM_MODE to PrefKind.STRING,
            KEY_BACKGROUND_BLUR_DP to PrefKind.FLOAT,
            KEY_CARD_ALPHA to PrefKind.FLOAT,
            KEY_IS_CUSTOM_ALPHA_SET to PrefKind.BOOLEAN,
            KEY_ENABLE_BLUR to PrefKind.BOOLEAN,
            KEY_ENABLE_BLUR_EXP to PrefKind.BOOLEAN,
            KEY_BLUR_EXP_RADIUS to PrefKind.FLOAT,
            KEY_GLASS_TOP_APP_BAR to PrefKind.BOOLEAN,
            KEY_TOP_BAR_BLUR_RADIUS to PrefKind.INT,
            KEY_HIGH_CONTRAST_MODE to PrefKind.BOOLEAN,
            KEY_BOTTOM_BAR_STYLE to PrefKind.INT,
            KEY_USE_BUILTIN_MONO_FONT to PrefKind.BOOLEAN,
            KEY_FLASH_CARD_BACKGROUND_ENABLED to PrefKind.BOOLEAN,
            HomeCustomizationRepository.KEY_HOME_HEADER_JSON to PrefKind.STRING,
            HomeCustomizationRepository.KEY_HOME_BANNER_JSON to PrefKind.STRING,
            HomeCustomizationRepository.KEY_HOME_LAYOUT_JSON to PrefKind.STRING,
            KEY_CUSTOM_STRINGS_V1 to PrefKind.STRING,
            KEY_CUSTOM_PLURALS_V1 to PrefKind.STRING,
        )

        fun isAllowedEntryPath(name: String): Boolean {
            if (name.isEmpty()) return false
            if (name.indexOf('\u0000') >= 0) return false
            if (name.indexOf('\\') >= 0) return false
            if (name.startsWith('/') || name.endsWith('/')) return false
            if (name in ALLOWED_ROOT_JSON) return true
            return isAllowedAssetPath(name)
        }

        fun isAllowedAssetPath(name: String): Boolean {
            if (!name.startsWith(ASSETS_PREFIX)) return false
            if (name.indexOf('\u0000') >= 0 || name.indexOf('\\') >= 0) return false
            val fileName = name.substring(ASSETS_PREFIX.length)
            if (fileName.isEmpty() || fileName.indexOf('/') >= 0) return false
            if (fileName == "." || fileName == ".." || fileName.contains("..")) return false
            return SAFE_ASSET_NAME_REGEX.matches(fileName)
        }
    }
}
