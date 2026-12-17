package org.bakasu.bakasu.data.customization

import android.app.Application
import android.content.ContentValues
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.core.net.toUri
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.Cipher
import javax.crypto.CipherInputStream
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.bakasu.bakasu.data.AppSettingsRepository
import org.bakasu.bakasu.data.theme.ThemeRepository
import org.bakasu.bakasu.ui.theme.BackgroundManager
import org.bakasu.bakasu.ui.theme.CardConfig
import org.bakasu.bakasu.ui.theme.ThemeConfig
import org.json.JSONObject

data class LocalThemeMetadata(
    val name: String = "UranXSU Theme",
    val author: String = "",
    val description: String = "",
)

/**
 * Offline `.uxtheme` (ZIP) and `.fpt` (AES-encrypted ZIP) theme packager.
 * No online store endpoints are used.
 */
class ThemePackageRepository(
    private val application: Application,
    private val settings: AppSettingsRepository,
    private val themeRepository: ThemeRepository,
    private val themeConfig: ThemeConfig,
    private val cardConfig: CardConfig,
    private val backgroundManager: BackgroundManager,
    private val customizationRepository: CustomizationRepository,
    private val customStringsRepository: CustomStringsRepository,
) {
    suspend fun exportThemeToDownloads(metadata: LocalThemeMetadata): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val safeName = metadata.name.replace(Regex("[^a-zA-Z0-9._\\- ]"), "_").ifBlank { "uranxsu_theme" }
            val displayName = "$safeName.uxtheme"
            val resolver = application.contentResolver
            val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, displayName)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/UranXSU/Themes")
                put(MediaStore.Downloads.MIME_TYPE, "application/octet-stream")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(collection, values) ?: error("Cannot create theme export")
            try {
                exportToUri(uri, metadata).getOrThrow()
            } catch (e: Exception) {
                resolver.delete(uri, null, null)
                throw e
            }
            resolver.update(
                uri,
                ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) },
                null,
                null,
            )
            uri
        }
    }

    suspend fun exportToUri(target: Uri, metadata: LocalThemeMetadata): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cust = customizationRepository.state.value
            val json = JSONObject().apply {
                put("format", "uranxsu_theme_v1")
                put("name", metadata.name)
                put("author", metadata.author)
                put("description", metadata.description)
                put(
                    "themeMode",
                    when (themeConfig.forceDarkMode) {
                        true -> 2
                        false -> 1
                        null -> 0
                    },
                )
                put("seedColor", themeConfig.seedColor)
                put("useDynamicColor", themeConfig.useDynamicColor)
                put("useBackgroundSeedColor", themeConfig.isUseBackgroundSeedColor)
                put("cardAlpha", cardConfig.cardAlpha.toDouble())
                put("backgroundDim", themeConfig.backgroundDim.toDouble())
                put("enableBlur", settings.getBoolean("enable_blur", false))
                put("enableBlurExp", settings.getBoolean("enable_blur_exp", false))
                put("highContrastMode", themeConfig.isHighContrastMode)
                put("homeLayoutStyle", cust.homeLayoutStyle)
                put("workCardTitle", cust.workCardTitle)
                put("workCardBadge", cust.workCardBadge)
                put("workCardBannerOpacity", cust.workCardBannerOpacity.toDouble())
                put("workCardGradientEnabled", cust.workCardGradientEnabled)
                put("homeTitleText", cust.homeTitleText)
                put("homeStickerSizeDp", cust.homeStickerSizeDp.toDouble())
                put("homeStickerOffsetX", cust.homeStickerOffsetX.toDouble())
                put("homeStickerOffsetY", cust.homeStickerOffsetY.toDouble())
                put("homeStickerAlpha", cust.homeStickerAlpha.toDouble())
                put("moduleBannersEnabled", cust.moduleBannersEnabled)
                put("moduleBannerOpacity", cust.moduleBannerOpacity.toDouble())
                put("moduleButtonStyle", cust.moduleButtonStyle)
                put("moduleDescriptionMaxLines", cust.moduleDescriptionMaxLines)
                put("backgroundBlurRadius", cust.backgroundBlurRadius.toDouble())
                put("backgroundSaturation", cust.backgroundSaturation.toDouble())
                put("backgroundVignette", cust.backgroundVignette.toDouble())
                put("backgroundGrayscale", cust.backgroundGrayscale)
                put("showNavBarLabels", cust.showNavBarLabels)
                val customStrings = customStringsRepository.overrides.value
                if (customStrings.isNotEmpty()) {
                    put("customStrings", JSONObject(customStrings))
                }
            }

            val entries = linkedMapOf<String, File>()
            val customBg = settings.getString("custom_background", null)?.toUri()?.path?.let(::File)
            if (customBg != null && customBg.isFile && customBg.length() > 0L) {
                entries["background.${customBg.extension.ifBlank { "jpg" }}"] = customBg
            }
            entries.putAll(customizationRepository.collectAllCustomFiles())

            val output = application.contentResolver.openOutputStream(target) ?: error("Cannot open output stream")
            output.use { out ->
                ZipOutputStream(BufferedOutputStream(out)).use { zip ->
                    zip.putNextEntry(ZipEntry("theme.json"))
                    zip.write(json.toString(2).toByteArray(Charsets.UTF_8))
                    zip.closeEntry()
                    entries.forEach { (name, file) ->
                        zip.putNextEntry(ZipEntry(name))
                        file.inputStream().use { it.copyTo(zip) }
                        zip.closeEntry()
                    }
                }
            }
        }
    }

    suspend fun importFromUri(uri: Uri): Result<LocalThemeMetadata> = withContext(Dispatchers.IO) {
        val staging = File(application.cacheDir, "uxtheme-${UUID.randomUUID()}")
        try {
            runCatching {
                val rawStream = application.contentResolver.openInputStream(uri)
                    ?: error("Cannot read theme file")
                val header = ByteArray(4)
                val buffered = BufferedInputStream(rawStream)
                buffered.mark(8)
                val readCount = buffered.read(header)
                buffered.reset()

                val isPlainZip = readCount >= 4 &&
                    header[0] == 0x50.toByte() &&
                    header[1] == 0x4B.toByte() &&
                    header[2] == 0x03.toByte() &&
                    header[3] == 0x04.toByte()

                val (json, files) = buffered.use { input ->
                    if (isPlainZip) {
                        readZipEntries(input, staging)
                    } else {
                        readEncryptedFptEntries(input, staging)
                    }
                }

                applyImportedTheme(json, files)
                LocalThemeMetadata(
                    name = json.optString("name", "Imported Theme"),
                    author = json.optString("author", ""),
                    description = json.optString("description", ""),
                )
            }
        } finally {
            staging.deleteRecursively()
        }
    }

    private suspend fun applyImportedTheme(json: JSONObject, files: Map<String, File>) {
        if (json.has("themeMode")) {
            val mode = json.optInt("themeMode", 0)
            val forceDark = when (mode) {
                2 -> true
                1 -> false
                else -> null
            }
            themeRepository.saveThemeMode(forceDark)
            themeConfig.forceDarkMode = forceDark
        }
        if (json.has("seedColor")) {
            val seed = json.optInt("seedColor", themeConfig.seedColor)
            themeRepository.saveSeedColor(seed)
            themeConfig.seedColor = seed
        }
        if (json.has("useDynamicColor")) {
            val dyn = json.optBoolean("useDynamicColor", true)
            themeRepository.saveDynamicColorState(dyn)
            themeConfig.useDynamicColor = dyn
        }
        if (json.has("useBackgroundSeedColor")) {
            backgroundManager.saveUseBackgroundSeedColor(json.optBoolean("useBackgroundSeedColor", false))
        }
        if (json.has("cardAlpha")) {
            val alpha = json.optDouble("cardAlpha", 1.0).toFloat().coerceIn(0f, 1f)
            cardConfig.updateAlpha(alpha, isCustom = true)
            settings.putFloat("card_alpha", alpha)
            settings.putBoolean("is_custom_alpha_set", true)
        }
        if (json.has("backgroundDim")) {
            backgroundManager.saveBackgroundDim(json.optDouble("backgroundDim", 0.0).toFloat().coerceIn(0f, 1f))
        }
        if (json.has("enableBlur")) {
            backgroundManager.saveEnableBlur(json.optBoolean("enableBlur", false))
        }
        if (json.has("enableBlurExp")) {
            backgroundManager.saveEnableBlurExp(json.optBoolean("enableBlurExp", false))
        }
        if (json.has("highContrastMode")) {
            backgroundManager.saveEnableHighContrastMode(json.optBoolean("highContrastMode", false))
        }

        val bgFile = files.entries.firstOrNull {
            it.key.substringBefore('.') in setOf("background", "background_home", "background_kernel")
        }?.value
        if (bgFile != null && bgFile.isFile) {
            backgroundManager.saveAndApplyCustomBackground(application, Uri.fromFile(bgFile))
        }

        customizationRepository.setHomeLayoutStyle(json.optString("homeLayoutStyle", HomeLayoutStyle.DEFAULT))
        customizationRepository.setWorkCardText(
            title = json.optString("workCardTitle", ""),
            badge = json.optString("workCardBadge", ""),
        )
        if (json.has("workCardBannerOpacity")) {
            customizationRepository.setWorkCardBannerOpacity(json.optDouble("workCardBannerOpacity", 0.42).toFloat())
        }
        if (json.has("workCardGradientEnabled")) {
            customizationRepository.setWorkCardGradientEnabled(json.optBoolean("workCardGradientEnabled", true))
        }
        customizationRepository.setHomeTitleText(json.optString("homeTitleText", ""))
        customizationRepository.setHomeStickerTransform(
            sizeDp = json.optDouble("homeStickerSizeDp", 96.0).toFloat(),
            offsetX = json.optDouble("homeStickerOffsetX", 0.0).toFloat(),
            offsetY = json.optDouble("homeStickerOffsetY", 0.0).toFloat(),
            alpha = json.optDouble("homeStickerAlpha", 0.92).toFloat(),
        )
        if (json.has("moduleBannersEnabled")) {
            customizationRepository.setModuleBannersEnabled(json.optBoolean("moduleBannersEnabled", true))
        }
        if (json.has("moduleBannerOpacity")) {
            customizationRepository.setModuleBannerOpacity(json.optDouble("moduleBannerOpacity", 0.45).toFloat())
        }
        if (json.has("moduleButtonStyle")) {
            customizationRepository.setModuleButtonStyle(json.optString("moduleButtonStyle", ModuleButtonStyle.FULL))
        }
        if (json.has("moduleDescriptionMaxLines")) {
            customizationRepository.setModuleDescriptionMaxLines(json.optInt("moduleDescriptionMaxLines", 4))
        }
        customizationRepository.setBackgroundFilters(
            blurRadius = json.optDouble("backgroundBlurRadius", 0.0).toFloat(),
            saturation = json.optDouble("backgroundSaturation", 1.0).toFloat(),
            vignette = json.optDouble("backgroundVignette", 0.0).toFloat(),
            grayscale = json.optBoolean("backgroundGrayscale", false),
        )
        if (json.has("showNavBarLabels")) {
            customizationRepository.setShowNavBarLabels(json.optBoolean("showNavBarLabels", true))
        }
        customizationRepository.replaceCustomFilesFromImport(files)
        json.optJSONObject("customStrings")?.let { customStringsObj ->
            customStringsRepository.importJson(customStringsObj.toString(), replaceExisting = true)
        }
    }

    private fun readZipEntries(input: InputStream, dir: File): Pair<JSONObject, Map<String, File>> {
        check(dir.mkdirs() || dir.isDirectory)
        val entries = linkedMapOf<String, File>()
        var total = 0L
        ZipInputStream(BufferedInputStream(input)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                val name = entry.name
                require(
                    !entry.isDirectory &&
                        name.isNotBlank() &&
                        '/' !in name &&
                        '\\' !in name &&
                        '\u0000' !in name &&
                        name !in setOf(".", ".."),
                ) { "Unsafe archive entry: $name" }
                require(name !in entries && entries.size < MAX_ENTRIES) { "Too many or duplicate entries" }
                val dst = File(dir, name)
                val limit = MAX_TOTAL - total
                require(limit > 0L) { "Theme archive exceeds size budget" }
                var written = 0L
                val buf = ByteArray(8192)
                dst.outputStream().use { out ->
                    while (true) {
                        val n = zip.read(buf)
                        if (n < 0) break
                        written += n
                        require(written <= limit) { "Theme archive exceeds size budget" }
                        out.write(buf, 0, n)
                    }
                }
                total += written
                if (written > 0L) entries[name] = dst else dst.delete()
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        val configFile = entries.remove("theme.json") ?: error("theme.json missing from theme archive")
        return JSONObject(configFile.readText(Charsets.UTF_8)) to entries
    }

    private fun readEncryptedFptEntries(input: InputStream, dir: File): Pair<JSONObject, Map<String, File>> {
        val iv = ByteArray(16)
        var off = 0
        while (off < 16) {
            val r = input.read(iv, off, 16 - off)
            if (r < 0) error("Incomplete encrypted theme header")
            off += r
        }
        val key = SecretKeySpec(
            MessageDigest.getInstance("SHA-256")
                .digest("FolkPatchThemeSecretKey2025".toByteArray(Charsets.UTF_8)),
            "AES",
        )
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.DECRYPT_MODE, key, IvParameterSpec(iv))
        val plain = CipherInputStream(input, cipher)
        return readZipEntries(plain, dir)
    }

    private companion object {
        const val MAX_ENTRIES = 128
        const val MAX_TOTAL = 256L * 1024L * 1024L
    }
}
