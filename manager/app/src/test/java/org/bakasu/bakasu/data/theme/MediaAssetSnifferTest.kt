package org.bakasu.bakasu.data.theme

import org.bakasu.bakasu.domain.model.BackgroundMediaType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaAssetSnifferTest {
    @Test
    fun sniffBytes_detectsJpeg() {
        val bytes = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 0x00, 0x10)
        val result = MediaAssetSniffer.sniffBytes(bytes)
        assertNotNull(result)
        assertEquals(BackgroundMediaType.STATIC_IMAGE, result!!.mediaType)
        assertEquals("jpg", result.extension)
        assertEquals("image/jpeg", result.mimeType)
    }

    @Test
    fun sniffBytes_detectsPng() {
        val bytes = byteArrayOf(
            0x89.toByte(),
            0x50,
            0x4E,
            0x47,
            0x0D,
            0x0A,
            0x1A,
            0x0A,
            0x00,
            0x00,
            0x00,
            0x0D,
        )
        val result = MediaAssetSniffer.sniffBytes(bytes)
        assertNotNull(result)
        assertEquals(BackgroundMediaType.STATIC_IMAGE, result!!.mediaType)
        assertEquals("png", result.extension)
        assertEquals("image/png", result.mimeType)
    }

    @Test
    fun sniffBytes_detectsGif87aAndGif89a() {
        for (sig in listOf("GIF87a", "GIF89a")) {
            val bytes = (sig + "\u0001\u0000\u0001\u0000").toByteArray(Charsets.US_ASCII)
            val result = MediaAssetSniffer.sniffBytes(bytes)
            assertNotNull(result)
            assertEquals(BackgroundMediaType.ANIMATED_IMAGE, result!!.mediaType)
            assertEquals("gif", result.extension)
            assertEquals("image/gif", result.mimeType)
        }
    }

    @Test
    fun sniffBytes_detectsStaticWebP() {
        val bytes = buildRiffWebP(
            chunkFourCc = "VP8 ",
            payload = ByteArray(12),
        )
        val result = MediaAssetSniffer.sniffBytes(bytes)
        assertNotNull(result)
        assertEquals(BackgroundMediaType.STATIC_IMAGE, result!!.mediaType)
        assertEquals("webp", result.extension)
        assertEquals("image/webp", result.mimeType)
    }

    @Test
    fun sniffBytes_detectsStaticWebPWithVp8xWithoutAnimFlag() {
        val vp8xPayload = ByteArray(10).apply {
            this[0] = 0x10 // Alpha flag only, animation bit (0x02) cleared
        }
        val bytes = buildRiffWebP(chunkFourCc = "VP8X", payload = vp8xPayload)
        val result = MediaAssetSniffer.sniffBytes(bytes)
        assertNotNull(result)
        assertEquals(BackgroundMediaType.STATIC_IMAGE, result!!.mediaType)
        assertEquals("webp", result.extension)
    }

    @Test
    fun sniffBytes_detectsAnimatedWebPViaVp8xFlag() {
        val vp8xPayload = ByteArray(10).apply {
            this[0] = 0x12 // Alpha (0x10) + Animation (0x02)
        }
        val bytes = buildRiffWebP(chunkFourCc = "VP8X", payload = vp8xPayload)
        val result = MediaAssetSniffer.sniffBytes(bytes)
        assertNotNull(result)
        assertEquals(BackgroundMediaType.ANIMATED_IMAGE, result!!.mediaType)
        assertEquals("webp", result.extension)
        assertEquals("image/webp", result.mimeType)
    }

    @Test
    fun sniffBytes_detectsAnimatedWebPViaAnimChunk() {
        val vp8xNoAnim = ByteArray(10)
        val animChunkPayload = ByteArray(6)
        val bytes = buildMultiChunkRiffWebP(
            listOf(
                "VP8X" to vp8xNoAnim,
                "ANIM" to animChunkPayload,
            ),
        )
        val result = MediaAssetSniffer.sniffBytes(bytes)
        assertNotNull(result)
        assertEquals(BackgroundMediaType.ANIMATED_IMAGE, result!!.mediaType)
        assertEquals("webp", result.extension)
    }

    @Test
    fun sniffBytes_detectsMp4Ftyp() {
        for (brand in listOf("isom", "mp42", "avc1", "qt  ")) {
            val bytes = byteArrayOf(
                0x00,
                0x00,
                0x00,
                0x18,
                'f'.code.toByte(),
                't'.code.toByte(),
                'y'.code.toByte(),
                'p'.code.toByte(),
                brand[0].code.toByte(),
                brand[1].code.toByte(),
                brand[2].code.toByte(),
                brand[3].code.toByte(),
                0x00,
                0x00,
                0x02,
                0x00,
            )
            val result = MediaAssetSniffer.sniffBytes(bytes)
            assertNotNull("Expected MP4 match for brand $brand", result)
            assertEquals(BackgroundMediaType.VIDEO, result!!.mediaType)
            assertEquals("mp4", result.extension)
            assertEquals("video/mp4", result.mimeType)
        }
    }

    @Test
    fun sniffBytes_rejectsHeifAndAvifAsVideo() {
        for (brand in listOf("heic", "avif", "mif1")) {
            val bytes = byteArrayOf(
                0x00,
                0x00,
                0x00,
                0x18,
                'f'.code.toByte(),
                't'.code.toByte(),
                'y'.code.toByte(),
                'p'.code.toByte(),
                brand[0].code.toByte(),
                brand[1].code.toByte(),
                brand[2].code.toByte(),
                brand[3].code.toByte(),
            )
            assertNull("Should not misclassify $brand as video", MediaAssetSniffer.sniffBytes(bytes))
        }
    }

    @Test
    fun sniffBytes_detectsWebmEbml() {
        val bytes = byteArrayOf(
            0x1A,
            0x45,
            0xDF.toByte(),
            0xA3.toByte(),
            0x9F.toByte(),
            0x42,
            0x86.toByte(),
            0x81.toByte(),
        )
        val result = MediaAssetSniffer.sniffBytes(bytes)
        assertNotNull(result)
        assertEquals(BackgroundMediaType.VIDEO, result!!.mediaType)
        assertEquals("webm", result.extension)
        assertEquals("video/webm", result.mimeType)
    }

    @Test
    fun sniffBytes_rejectsUnknownAndEmptyInput() {
        assertNull(MediaAssetSniffer.sniffBytes(ByteArray(0)))
        assertNull(MediaAssetSniffer.sniffBytes(byteArrayOf(0x00, 0x01)))
        assertNull(MediaAssetSniffer.sniffBytes("PK\u0003\u0004zipfile".toByteArray(Charsets.US_ASCII)))
        assertNull(MediaAssetSniffer.sniffBytes("plain text file".toByteArray(Charsets.US_ASCII)))
    }

    @Test
    fun sizeLimits_enforcedStrictly() {
        assertFalse(MediaAssetSniffer.isWithinSizeLimit(BackgroundMediaType.STATIC_IMAGE, 0L))
        assertTrue(MediaAssetSniffer.isWithinSizeLimit(BackgroundMediaType.STATIC_IMAGE, 1L))
        assertTrue(
            MediaAssetSniffer.isWithinSizeLimit(
                BackgroundMediaType.STATIC_IMAGE,
                MediaAssetSniffer.MAX_IMAGE_BYTES,
            ),
        )
        assertFalse(
            MediaAssetSniffer.isWithinSizeLimit(
                BackgroundMediaType.STATIC_IMAGE,
                MediaAssetSniffer.MAX_IMAGE_BYTES + 1L,
            ),
        )

        assertTrue(
            MediaAssetSniffer.isWithinSizeLimit(
                BackgroundMediaType.ANIMATED_IMAGE,
                MediaAssetSniffer.MAX_IMAGE_BYTES,
            ),
        )
        assertFalse(
            MediaAssetSniffer.isWithinSizeLimit(
                BackgroundMediaType.ANIMATED_IMAGE,
                MediaAssetSniffer.MAX_IMAGE_BYTES + 1L,
            ),
        )

        assertFalse(MediaAssetSniffer.isWithinSizeLimit(BackgroundMediaType.VIDEO, 0L))
        assertTrue(
            MediaAssetSniffer.isWithinSizeLimit(
                BackgroundMediaType.VIDEO,
                MediaAssetSniffer.MAX_VIDEO_BYTES,
            ),
        )
        assertFalse(
            MediaAssetSniffer.isWithinSizeLimit(
                BackgroundMediaType.VIDEO,
                MediaAssetSniffer.MAX_VIDEO_BYTES + 1L,
            ),
        )
        assertFalse(MediaAssetSniffer.isWithinSizeLimit(BackgroundMediaType.NONE, 1024L))
    }

    @Test
    fun themeBundleEntryPaths_rejectZipSlipAndUnknownPaths() {
        assertTrue(ThemeBundleRepository.isAllowedEntryPath("manifest.json"))
        assertTrue(ThemeBundleRepository.isAllowedEntryPath("theme.json"))
        assertTrue(ThemeBundleRepository.isAllowedEntryPath("home.json"))
        assertTrue(ThemeBundleRepository.isAllowedEntryPath("strings.json"))
        assertTrue(ThemeBundleRepository.isAllowedEntryPath("assets/wallpaper.mp4"))
        assertTrue(ThemeBundleRepository.isAllowedEntryPath("assets/home_banner.gif"))
        assertTrue(ThemeBundleRepository.isAllowedEntryPath("assets/home_title.png"))

        assertFalse(ThemeBundleRepository.isAllowedEntryPath(""))
        assertFalse(ThemeBundleRepository.isAllowedEntryPath("/manifest.json"))
        assertFalse(ThemeBundleRepository.isAllowedEntryPath("../manifest.json"))
        assertFalse(ThemeBundleRepository.isAllowedEntryPath("assets/../manifest.json"))
        assertFalse(ThemeBundleRepository.isAllowedEntryPath("assets/sub/wallpaper.jpg"))
        assertFalse(ThemeBundleRepository.isAllowedEntryPath("assets\\wallpaper.jpg"))
        assertFalse(ThemeBundleRepository.isAllowedEntryPath("assets/wallpaper.jpg\u0000.png"))
        assertFalse(ThemeBundleRepository.isAllowedEntryPath("assets/"))
        assertFalse(ThemeBundleRepository.isAllowedEntryPath("evil.json"))
        assertFalse(ThemeBundleRepository.isAllowedEntryPath("assets/.."))
    }

    private fun buildRiffWebP(chunkFourCc: String, payload: ByteArray): ByteArray = buildMultiChunkRiffWebP(listOf(chunkFourCc to payload))

    private fun buildMultiChunkRiffWebP(chunks: List<Pair<String, ByteArray>>): ByteArray {
        val totalChunksSize = chunks.sumOf { (_, payload) -> 8 + payload.size + (payload.size and 1) }
        val riffSize = 4 + totalChunksSize
        val out = ByteArray(12 + totalChunksSize)
        "RIFF".toByteArray(Charsets.US_ASCII).copyInto(out, 0)
        writeUint32LE(out, 4, riffSize)
        "WEBP".toByteArray(Charsets.US_ASCII).copyInto(out, 8)
        var offset = 12
        for ((fourCc, payload) in chunks) {
            fourCc.toByteArray(Charsets.US_ASCII).copyInto(out, offset)
            writeUint32LE(out, offset + 4, payload.size)
            payload.copyInto(out, offset + 8)
            offset += 8 + payload.size + (payload.size and 1)
        }
        return out
    }

    private fun writeUint32LE(target: ByteArray, offset: Int, value: Int) {
        target[offset] = (value and 0xFF).toByte()
        target[offset + 1] = ((value ushr 8) and 0xFF).toByte()
        target[offset + 2] = ((value ushr 16) and 0xFF).toByte()
        target[offset + 3] = ((value ushr 24) and 0xFF).toByte()
    }
}
