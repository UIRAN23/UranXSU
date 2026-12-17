package org.bakasu.bakasu.ui.component

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.scale
import androidx.core.net.toUri
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.itos.coui.theme.CouiTheme
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.bakasu.bakasu.domain.model.HomeHeaderConfig

private val BannerDarkForeground = Color(0xFF141218)
private const val LUMINANCE_SAMPLE_SIZE = 16
private const val LUMINANCE_DARK_THRESHOLD = 0.52f

@Immutable
data class BannerPhotoState(
    val ready: Boolean = false,
    val isDarkPhoto: Boolean = true,
    val foregroundColor: Color = Color.Unspecified,
    val secondaryForegroundColor: Color = Color.Unspecified,
    val sampledLuminance: Float? = null,
)

/**
 * Renders a static or animated (GIF/WebP) banner image via Coil with:
 * - revision-keyed cache busting
 * - day/night opacity resolution
 * - 16x16 sampled luminance adaptive foreground contrast (white on dark, `#141218` on light),
 *   strictly gated on decode readiness so overlaid text never becomes unreadable while loading or on failure
 * - adaptive scrim overlay for legibility
 */
@Composable
fun BannerPhotoSurface(
    imageUri: String?,
    revision: Int,
    enabled: Boolean,
    opacity: Float,
    dualOpacity: Boolean = false,
    dayOpacity: Float = 1f,
    nightOpacity: Float = 0.85f,
    dim: Float = 0.25f,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.(BannerPhotoState) -> Unit,
) {
    val context = LocalContext.current
    val isDarkTheme = CouiTheme.isDark
    val effectiveOpacity = remember(opacity, dualOpacity, dayOpacity, nightOpacity, isDarkTheme) {
        val raw = if (dualOpacity) {
            if (isDarkTheme) nightOpacity else dayOpacity
        } else {
            opacity
        }
        raw.coerceIn(0f, 1f)
    }
    val clampedDim = dim.coerceIn(0f, 1f)
    val shouldLoad = enabled && !imageUri.isNullOrBlank() && effectiveOpacity > 0.01f

    var rawLuminance by remember(imageUri, revision, shouldLoad) { mutableStateOf<Float?>(null) }

    LaunchedEffect(imageUri, revision, shouldLoad) {
        rawLuminance = if (shouldLoad && imageUri != null) {
            withContext(Dispatchers.IO) {
                sampleMeanLuminance16x16(context, imageUri)
            }
        } else {
            null
        }
    }

    val modelData = remember(imageUri) { resolveCoilModelData(imageUri) }
    val request = remember(context, modelData, imageUri, revision, shouldLoad) {
        if (!shouldLoad || modelData == null) {
            null
        } else {
            val cacheKey = "${imageUri.orEmpty()}#rev=$revision"
            ImageRequest.Builder(context)
                .data(modelData)
                .memoryCacheKey(cacheKey)
                .diskCacheKey(cacheKey)
                .crossfade(true)
                .build()
        }
    }

    val painter = if (request != null) {
        rememberAsyncImagePainter(model = request)
    } else {
        null
    }

    val painterReady = painter?.state is AsyncImagePainter.State.Success
    val sampled = rawLuminance
    val photoState = remember(painterReady, sampled, effectiveOpacity, clampedDim, isDarkTheme) {
        if (!painterReady || sampled == null) {
            BannerPhotoState(ready = false)
        } else {
            val surfaceLuminance = if (isDarkTheme) 0.10f else 0.94f
            val scrimmedPhotoLum = sampled * (1f - clampedDim)
            val effectiveLum = scrimmedPhotoLum * effectiveOpacity + surfaceLuminance * (1f - effectiveOpacity)
            val isDark = effectiveLum < LUMINANCE_DARK_THRESHOLD
            BannerPhotoState(
                ready = true,
                isDarkPhoto = isDark,
                foregroundColor = if (isDark) Color.White else BannerDarkForeground,
                secondaryForegroundColor = if (isDark) {
                    Color.White.copy(alpha = 0.82f)
                } else {
                    BannerDarkForeground.copy(alpha = 0.74f)
                },
                sampledLuminance = effectiveLum,
            )
        }
    }

    Box(modifier = modifier) {
        if (painter != null) {
            Image(
                painter = painter,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = effectiveOpacity,
                modifier = Modifier.matchParentSize(),
            )
            if (photoState.ready) {
                val scrimAlpha = clampedDim * effectiveOpacity
                if (scrimAlpha > 0f) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(Color.Black.copy(alpha = scrimAlpha)),
                    )
                }
                val edgeScrimColor = if (photoState.isDarkPhoto) Color.Black else Color.White
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    edgeScrimColor.copy(alpha = 0.04f * effectiveOpacity),
                                    edgeScrimColor.copy(alpha = 0.18f * effectiveOpacity),
                                ),
                            ),
                        ),
                )
            }
        }
        content(photoState)
    }
}

/**
 * Renders the Home top bar title either as a custom image/GIF (with day/night opacity,
 * optional dark dim scrim, height, and horizontal offset) or falls back cleanly to [fallbackTitle].
 */
@Composable
fun HomeTitleImageHeader(
    header: HomeHeaderConfig,
    fallbackTitle: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isDarkTheme = CouiTheme.isDark
    val effectiveOpacity = header.effectiveOpacity(isDarkTheme)
    val shouldLoad = header.hasActiveTitleImage && effectiveOpacity > 0.01f

    if (!shouldLoad) {
        Text(
            text = fallbackTitle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier,
        )
        return
    }

    val modelData = remember(header.titleImageUri) { resolveCoilModelData(header.titleImageUri) }
    val request = remember(context, modelData, header.titleImageUri, header.titleImageRevision) {
        if (modelData == null) {
            null
        } else {
            val cacheKey = "${header.titleImageUri.orEmpty()}#rev=${header.titleImageRevision}"
            ImageRequest.Builder(context)
                .data(modelData)
                .memoryCacheKey(cacheKey)
                .diskCacheKey(cacheKey)
                .crossfade(false)
                .build()
        }
    }
    val painter = request?.let { rememberAsyncImagePainter(model = it) }
    val isFailed = painter == null || painter.state is AsyncImagePainter.State.Error

    if (isFailed) {
        Text(
            text = fallbackTitle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier,
        )
        return
    }

    val clampedHeight = header.titleHeightDp
        .coerceIn(HomeHeaderConfig.MIN_TITLE_HEIGHT_DP, HomeHeaderConfig.MAX_TITLE_HEIGHT_DP)
        .dp
    val offsetFraction = header.titleOffsetX.coerceIn(-1f, 1f)
    val clampedDim = header.titleDim.coerceIn(0f, 1f)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(clampedHeight),
        contentAlignment = Alignment.CenterStart,
    ) {
        val horizontalShift = (maxWidth * 0.28f) * offsetFraction
        Box(
            modifier = Modifier
                .offset(x = horizontalShift)
                .height(clampedHeight),
            contentAlignment = Alignment.CenterStart,
        ) {
            Image(
                painter = painter,
                contentDescription = fallbackTitle,
                contentScale = ContentScale.Fit,
                alpha = effectiveOpacity,
                modifier = Modifier.height(clampedHeight),
            )
            if (clampedDim > 0f) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(Color.Black.copy(alpha = clampedDim * effectiveOpacity)),
                )
            }
        }
    }
}

private fun resolveCoilModelData(uriString: String?): Any? {
    if (uriString.isNullOrBlank()) return null
    val parsed = runCatching { uriString.toUri() }.getOrNull() ?: return uriString
    if (parsed.scheme == "file" || parsed.scheme.isNullOrEmpty()) {
        val path = parsed.path
        if (!path.isNullOrBlank()) {
            return File(path)
        }
    }
    return parsed
}

private fun sampleMeanLuminance16x16(context: Context, uriString: String): Float? = runCatching {
    val decoded = decodeSampledSoftwareBitmap(context, uriString) ?: return@runCatching null
    val tiny = if (decoded.width == LUMINANCE_SAMPLE_SIZE && decoded.height == LUMINANCE_SAMPLE_SIZE) {
        decoded
    } else {
        decoded.scale(LUMINANCE_SAMPLE_SIZE, LUMINANCE_SAMPLE_SIZE, filter = true)
    }
    try {
        val count = tiny.width * tiny.height
        if (count <= 0) return@runCatching null
        val pixels = IntArray(count)
        tiny.getPixels(pixels, 0, tiny.width, 0, 0, tiny.width, tiny.height)
        var weightedLumSum = 0.0
        var weightSum = 0.0
        for (pixel in pixels) {
            val alpha = AndroidColor.alpha(pixel) / 255.0
            if (alpha <= 0.02) continue
            val r = AndroidColor.red(pixel) / 255.0
            val g = AndroidColor.green(pixel) / 255.0
            val b = AndroidColor.blue(pixel) / 255.0
            val lum = 0.2126 * r + 0.7152 * g + 0.0722 * b
            weightedLumSum += lum * alpha
            weightSum += alpha
        }
        if (weightSum <= 0.0) 0.5f else (weightedLumSum / weightSum).toFloat().coerceIn(0f, 1f)
    } finally {
        if (tiny !== decoded) tiny.recycle()
        decoded.recycle()
    }
}.getOrNull()

private fun decodeSampledSoftwareBitmap(context: Context, uriString: String): Bitmap? {
    val parsed: Uri = runCatching { uriString.toUri() }.getOrNull() ?: return null
    val isFile = parsed.scheme == "file" || parsed.scheme.isNullOrEmpty()
    val filePath = if (isFile) parsed.path else null

    val bounds = BitmapFactory.Options().apply {
        inJustDecodeBounds = true
    }
    if (!filePath.isNullOrBlank()) {
        BitmapFactory.decodeFile(filePath, bounds)
    } else {
        context.contentResolver.openInputStream(parsed)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
    }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    var sampleSize = 1
    while ((bounds.outWidth / (sampleSize * 2)) >= LUMINANCE_SAMPLE_SIZE * 2 &&
        (bounds.outHeight / (sampleSize * 2)) >= LUMINANCE_SAMPLE_SIZE * 2
    ) {
        sampleSize *= 2
    }

    val decodeOpts = BitmapFactory.Options().apply {
        inSampleSize = sampleSize
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    return if (!filePath.isNullOrBlank()) {
        BitmapFactory.decodeFile(filePath, decodeOpts)
    } else {
        context.contentResolver.openInputStream(parsed)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        }
    }
}
