package org.bakasu.bakasu.data.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.graphics.scale
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.UUID
import org.bakasu.bakasu.domain.model.BackgroundMediaType

data class SniffedMedia(
    val mediaType: BackgroundMediaType,
    val extension: String,
    val mimeType: String,
)

data class MediaValidationResult(
    val valid: Boolean,
    val width: Int = 0,
    val height: Int = 0,
    val durationMs: Long = 0L,
    val failureReason: String? = null,
)

data class StagedMediaAsset(
    val file: File,
    val sniffed: SniffedMedia,
    val bytes: Long,
    val validation: MediaValidationResult,
)

class MediaAssetSniffer {
    fun sniffBytes(header: ByteArray, length: Int = header.size): SniffedMedia? = Companion.sniffBytes(header, length)

    fun sniffStream(input: InputStream): SniffedMedia? {
        val buffer = ByteArray(SNIFF_HEADER_BYTES)
        var totalRead = 0
        while (totalRead < buffer.size) {
            val read = input.read(buffer, totalRead, buffer.size - totalRead)
            if (read <= 0) break
            totalRead += read
        }
        return Companion.sniffBytes(buffer, totalRead)
    }

    fun sniffFile(file: File): SniffedMedia? {
        if (!file.isFile || file.length() <= 0L) return null
        return runCatching {
            FileInputStream(file).use(::sniffStream)
        }.getOrNull()
    }

    fun sniffUri(context: Context, uri: Uri): SniffedMedia? = runCatching {
        context.contentResolver.openInputStream(uri)?.use(::sniffStream)
    }.getOrNull()

    fun isWithinSizeLimit(mediaType: BackgroundMediaType, bytes: Long): Boolean = Companion.isWithinSizeLimit(mediaType, bytes)

    fun maxBytesFor(mediaType: BackgroundMediaType): Long = Companion.maxBytesFor(mediaType)

    fun validateDecodable(file: File, sniffed: SniffedMedia): MediaValidationResult {
        if (!file.isFile) {
            return MediaValidationResult(valid = false, failureReason = "Asset file does not exist")
        }
        val length = file.length()
        if (!isWithinSizeLimit(sniffed.mediaType, length)) {
            val limitMb = maxBytesFor(sniffed.mediaType) / (1024L * 1024L)
            return MediaValidationResult(
                valid = false,
                failureReason = "Asset exceeds ${limitMb}MB size limit or is empty",
            )
        }
        return when (sniffed.mediaType) {
            BackgroundMediaType.STATIC_IMAGE,
            BackgroundMediaType.ANIMATED_IMAGE,
            -> validateImageFile(file)

            BackgroundMediaType.VIDEO -> validateVideoFile(file)

            BackgroundMediaType.NONE -> MediaValidationResult(
                valid = false,
                failureReason = "Unsupported media type",
            )
        }
    }

    fun inspectAndStageUri(
        context: Context,
        sourceUri: Uri,
        stagingDir: File,
        allowVideo: Boolean,
    ): Result<StagedMediaAsset> = runCatching {
        val sniffed = sniffUri(context, sourceUri)
            ?: throw IOException("Unsupported or unreadable media format")
        if (!allowVideo && sniffed.mediaType == BackgroundMediaType.VIDEO) {
            throw IOException("Video media is not supported for this target")
        }
        stagingDir.mkdirs()
        val tempFile = File(stagingDir, "stage_${UUID.randomUUID()}.${sniffed.extension}")
        try {
            val maxBytes = maxBytesFor(sniffed.mediaType)
            val copiedBytes = copyUriToFileAtomic(context, sourceUri, tempFile, maxBytes)
            val reSniffed = sniffFile(tempFile)
                ?: throw IOException("Staged media header could not be verified")
            if (!allowVideo && reSniffed.mediaType == BackgroundMediaType.VIDEO) {
                throw IOException("Video media is not supported for this target")
            }
            val validation = validateDecodable(tempFile, reSniffed)
            if (!validation.valid) {
                throw IOException(validation.failureReason ?: "Media file cannot be decoded")
            }
            StagedMediaAsset(
                file = tempFile,
                sniffed = reSniffed,
                bytes = copiedBytes,
                validation = validation,
            )
        } catch (t: Throwable) {
            tempFile.delete()
            throw t
        }
    }

    fun extractVideoPoster(
        videoFile: File,
        posterOutFile: File,
        maxDimension: Int = DEFAULT_POSTER_MAX_DIMENSION,
        jpegQuality: Int = DEFAULT_POSTER_QUALITY,
    ): Boolean {
        if (!videoFile.isFile || videoFile.length() <= 0L) return false
        val retriever = MediaMetadataRetriever()
        var frame: Bitmap? = null
        var scaled: Bitmap? = null
        val parent = posterOutFile.parentFile ?: return false
        parent.mkdirs()
        val tempFile = File(parent, "${posterOutFile.name}.${UUID.randomUUID()}.tmp")
        return try {
            retriever.setDataSource(videoFile.absolutePath)
            frame = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                runCatching {
                    retriever.getScaledFrameAtTime(
                        0L,
                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                        maxDimension,
                        maxDimension,
                    )
                }.getOrNull()
            } else {
                null
            } ?: retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.getFrameAtTime(-1L)

            val bitmap = frame ?: return false
            val targetBitmap = downscaleIfNeeded(bitmap, maxDimension).also {
                if (it !== bitmap) scaled = it
            }

            FileOutputStream(tempFile).use { out ->
                if (!targetBitmap.compress(Bitmap.CompressFormat.JPEG, jpegQuality.coerceIn(50, 100), out)) {
                    return false
                }
                out.flush()
            }
            atomicReplace(tempFile, posterOutFile)
            true
        } catch (e: Exception) {
            Log.w(TAG, "Failed to extract video poster: ${e.message}")
            tempFile.delete()
            false
        } finally {
            scaled?.recycle()
            frame?.recycle()
            runCatching { retriever.release() }
        }
    }

    fun copyUriToFileAtomic(
        context: Context,
        sourceUri: Uri,
        targetFile: File,
        maxBytes: Long,
    ): Long {
        val input = context.contentResolver.openInputStream(sourceUri)
            ?: throw IOException("Unable to open input stream for URI")
        return input.use { stream ->
            copyStreamToFileAtomic(stream, targetFile, maxBytes)
        }
    }

    fun copyFileAtomic(
        sourceFile: File,
        targetFile: File,
        maxBytes: Long = Long.MAX_VALUE,
    ): Long {
        if (!sourceFile.isFile) {
            throw IOException("Source file does not exist: ${sourceFile.name}")
        }
        val length = sourceFile.length()
        if (length <= 0L || length > maxBytes) {
            throw IOException("Source file size out of allowed bounds ($length bytes)")
        }
        return FileInputStream(sourceFile).use { stream ->
            copyStreamToFileAtomic(stream, targetFile, maxBytes)
        }
    }

    fun copyStreamToFileAtomic(
        input: InputStream,
        targetFile: File,
        maxBytes: Long,
    ): Long {
        val parent = targetFile.parentFile
            ?: throw IOException("Target file has no parent directory")
        parent.mkdirs()
        val tempFile = File(parent, ".${targetFile.name}.${UUID.randomUUID()}.tmp")
        return try {
            var total = 0L
            val buffer = ByteArray(IO_BUFFER_BYTES)
            FileOutputStream(tempFile).use { output ->
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    total += read
                    if (total > maxBytes) {
                        throw IOException("Asset exceeds maximum allowed size ($maxBytes bytes)")
                    }
                    output.write(buffer, 0, read)
                }
                output.flush()
            }
            if (total <= 0L) {
                throw IOException("Empty media stream")
            }
            atomicReplace(tempFile, targetFile)
            total
        } catch (t: Throwable) {
            tempFile.delete()
            throw t
        }
    }

    fun atomicReplace(stagedFile: File, targetFile: File) {
        val parent = targetFile.parentFile
        if (parent != null && !parent.exists()) {
            parent.mkdirs()
        }
        val src = stagedFile.toPath()
        val dst = targetFile.toPath()
        try {
            Files.move(
                src,
                dst,
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE,
            )
        } catch (_: Exception) {
            try {
                Files.move(src, dst, StandardCopyOption.REPLACE_EXISTING)
            } catch (_: Exception) {
                if (targetFile.exists() && !targetFile.delete()) {
                    throw IOException("Failed to replace existing file ${targetFile.name}")
                }
                if (!stagedFile.renameTo(targetFile)) {
                    throw IOException("Failed to move staged file into place: ${targetFile.name}")
                }
            }
        }
    }

    private fun validateImageFile(file: File): MediaValidationResult {
        val options = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        return runCatching {
            BitmapFactory.decodeFile(file.absolutePath, options)
            val width = options.outWidth
            val height = options.outHeight
            when {
                width <= 0 || height <= 0 -> MediaValidationResult(
                    valid = false,
                    failureReason = "Image could not be decoded",
                )

                width > MAX_IMAGE_DIMENSION || height > MAX_IMAGE_DIMENSION -> MediaValidationResult(
                    valid = false,
                    failureReason = "Image dimensions exceed ${MAX_IMAGE_DIMENSION}px safety limit",
                )

                else -> MediaValidationResult(valid = true, width = width, height = height)
            }
        }.getOrElse { error ->
            MediaValidationResult(valid = false, failureReason = error.message ?: "Image decode check failed")
        }
    }

    private fun validateVideoFile(file: File): MediaValidationResult {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            val hasVideo = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO)
            val width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            val height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            if (hasVideo != "yes" && (width <= 0 || height <= 0)) {
                MediaValidationResult(valid = false, failureReason = "File does not contain a decodable video track")
            } else {
                MediaValidationResult(valid = true, width = width, height = height, durationMs = durationMs)
            }
        } catch (e: Exception) {
            MediaValidationResult(valid = false, failureReason = e.message ?: "Video probe failed")
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun downscaleIfNeeded(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return bitmap
        val largest = maxOf(w, h)
        if (largest <= maxDimension) return bitmap
        val scale = maxDimension.toFloat() / largest.toFloat()
        val dstW = (w * scale).toInt().coerceAtLeast(1)
        val dstH = (h * scale).toInt().coerceAtLeast(1)
        return bitmap.scale(dstW, dstH)
    }

    companion object {
        private const val TAG = "MediaAssetSniffer"
        private const val IO_BUFFER_BYTES = 16 * 1024
        private const val SNIFF_HEADER_BYTES = 4096
        private const val MAX_IMAGE_DIMENSION = 16384
        private const val DEFAULT_POSTER_MAX_DIMENSION = 1080
        private const val DEFAULT_POSTER_QUALITY = 88

        const val MAX_IMAGE_BYTES: Long = 32L * 1024L * 1024L
        const val MAX_VIDEO_BYTES: Long = 50L * 1024L * 1024L

        private val STILL_IMAGE_FTYP_BRANDS = setOf(
            "heic",
            "heix",
            "hevc",
            "hevx",
            "heim",
            "heis",
            "mif1",
            "msf1",
            "avif",
        )

        fun maxBytesFor(mediaType: BackgroundMediaType): Long = when (mediaType) {
            BackgroundMediaType.STATIC_IMAGE,
            BackgroundMediaType.ANIMATED_IMAGE,
            -> MAX_IMAGE_BYTES

            BackgroundMediaType.VIDEO -> MAX_VIDEO_BYTES

            BackgroundMediaType.NONE -> 0L
        }

        fun isWithinSizeLimit(mediaType: BackgroundMediaType, bytes: Long): Boolean {
            val limit = maxBytesFor(mediaType)
            return limit > 0L && bytes in 1L..limit
        }

        fun sniffBytes(header: ByteArray, length: Int = header.size): SniffedMedia? {
            val len = length.coerceIn(0, header.size)
            if (len < 3) return null

            // GIF87a / GIF89a
            if (len >= 6 &&
                header[0] == 0x47.toByte() &&
                header[1] == 0x49.toByte() &&
                header[2] == 0x46.toByte() &&
                header[3] == 0x38.toByte() &&
                (header[4] == 0x37.toByte() || header[4] == 0x39.toByte()) &&
                header[5] == 0x61.toByte()
            ) {
                return SniffedMedia(
                    mediaType = BackgroundMediaType.ANIMATED_IMAGE,
                    extension = "gif",
                    mimeType = "image/gif",
                )
            }

            // PNG: 89 50 4E 47 0D 0A 1A 0A
            if (len >= 8 &&
                header[0] == 0x89.toByte() &&
                header[1] == 0x50.toByte() &&
                header[2] == 0x4E.toByte() &&
                header[3] == 0x47.toByte() &&
                header[4] == 0x0D.toByte() &&
                header[5] == 0x0A.toByte() &&
                header[6] == 0x1A.toByte() &&
                header[7] == 0x0A.toByte()
            ) {
                return SniffedMedia(
                    mediaType = BackgroundMediaType.STATIC_IMAGE,
                    extension = "png",
                    mimeType = "image/png",
                )
            }

            // JPEG: FF D8 FF
            if (header[0] == 0xFF.toByte() &&
                header[1] == 0xD8.toByte() &&
                header[2] == 0xFF.toByte()
            ) {
                return SniffedMedia(
                    mediaType = BackgroundMediaType.STATIC_IMAGE,
                    extension = "jpg",
                    mimeType = "image/jpeg",
                )
            }

            // WebP: RIFF....WEBP (static vs animated via VP8X animation flag 0x02 or ANIM chunk)
            if (len >= 12 &&
                matchesAscii(header, 0, "RIFF") &&
                matchesAscii(header, 8, "WEBP")
            ) {
                val animated = isAnimatedWebP(header, len)
                return SniffedMedia(
                    mediaType = if (animated) {
                        BackgroundMediaType.ANIMATED_IMAGE
                    } else {
                        BackgroundMediaType.STATIC_IMAGE
                    },
                    extension = "webp",
                    mimeType = "image/webp",
                )
            }

            // WebM / Matroska EBML header: 1A 45 DF A3
            if (len >= 4 &&
                header[0] == 0x1A.toByte() &&
                header[1] == 0x45.toByte() &&
                header[2] == 0xDF.toByte() &&
                header[3] == 0xA3.toByte()
            ) {
                return SniffedMedia(
                    mediaType = BackgroundMediaType.VIDEO,
                    extension = "webm",
                    mimeType = "video/webm",
                )
            }

            // MP4 / ISO BMFF: [4-byte box size] + "ftyp" + [4-byte major brand]
            if (len >= 12 && matchesAscii(header, 4, "ftyp")) {
                val boxSize = readUint32BE(header, 0)
                val brand = String(header, 8, 4, Charsets.US_ASCII)
                val validBoxSize = boxSize == 0L || boxSize == 1L || boxSize >= 12L
                val printableBrand = brand.all { it.code in 0x20..0x7E }
                if (validBoxSize && printableBrand && brand !in STILL_IMAGE_FTYP_BRANDS) {
                    return SniffedMedia(
                        mediaType = BackgroundMediaType.VIDEO,
                        extension = "mp4",
                        mimeType = "video/mp4",
                    )
                }
            }

            return null
        }

        private fun isAnimatedWebP(header: ByteArray, len: Int): Boolean {
            var offset = 12
            while (offset + 8 <= len) {
                if (matchesAscii(header, offset, "VP8X")) {
                    // VP8X payload starts at offset + 8; first byte has animation bit at 0x02
                    if (offset + 9 <= len && (header[offset + 8].toInt() and 0x02) != 0) {
                        return true
                    }
                } else if (matchesAscii(header, offset, "ANIM")) {
                    return true
                }
                val chunkSize = readUint32LE(header, offset + 4)
                val padded = chunkSize + (chunkSize and 1L)
                val next = offset.toLong() + 8L + padded
                if (next <= offset.toLong() || next > len.toLong()) {
                    break
                }
                offset = next.toInt()
            }
            return false
        }

        private fun matchesAscii(bytes: ByteArray, offset: Int, ascii: String): Boolean {
            if (offset < 0 || offset + ascii.length > bytes.size) return false
            for (i in ascii.indices) {
                if (bytes[offset + i].toInt() != ascii[i].code) return false
            }
            return true
        }

        private fun readUint32BE(bytes: ByteArray, offset: Int): Long = ((bytes[offset].toLong() and 0xFF) shl 24) or
            ((bytes[offset + 1].toLong() and 0xFF) shl 16) or
            ((bytes[offset + 2].toLong() and 0xFF) shl 8) or
            (bytes[offset + 3].toLong() and 0xFF)

        private fun readUint32LE(bytes: ByteArray, offset: Int): Long = (bytes[offset].toLong() and 0xFF) or
            ((bytes[offset + 1].toLong() and 0xFF) shl 8) or
            ((bytes[offset + 2].toLong() and 0xFF) shl 16) or
            ((bytes[offset + 3].toLong() and 0xFF) shl 24)
    }
}
