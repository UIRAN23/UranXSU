package org.bakasu.bakasu.ui.component.media

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.SurfaceTexture
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import android.view.View
import android.widget.ImageView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val ANIMATED_EXTENSIONS = setOf("gif", "webp")

fun isAnimatedMediaFile(file: File): Boolean = file.extension.lowercase() in ANIMATED_EXTENSIONS

/**
 * Renders animated GIF/WebP files with the platform decoder and optional blur/dim/color filters.
 */
@Composable
fun AnimatedFileImage(
    file: File,
    modifier: Modifier = Modifier,
    blurRadiusPx: Float = 0f,
    contentDescription: String? = null,
    scaleType: ImageView.ScaleType = ImageView.ScaleType.CENTER_CROP,
    revision: String = "${file.lastModified()}_${file.length()}",
    dim: Float = 0f,
    saturation: Float = 1f,
    grayscale: Boolean = false,
    alpha: Float = 1f,
) {
    val drawable by produceState<Drawable?>(initialValue = null, file.path, revision) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                ImageDecoder.decodeDrawable(ImageDecoder.createSource(file))
            }.getOrNull()
        }
    }

    val current = drawable ?: return
    DisposableEffect(current) {
        val animated = current as? AnimatedImageDrawable
        animated?.start()
        onDispose { animated?.stop() }
    }

    AndroidView(
        modifier = modifier.alpha(alpha),
        factory = { ctx ->
            ImageView(ctx).apply {
                this.scaleType = scaleType
                this.contentDescription = contentDescription
                adjustViewBounds = true
            }
        },
        update = { view ->
            view.scaleType = scaleType
            view.contentDescription = contentDescription
            view.setImageDrawable(current)
            val cm = ColorMatrix().apply {
                setSaturation(if (grayscale) 0f else saturation)
                if (dim > 0f) {
                    val scale = (1f - dim).coerceIn(0f, 1f)
                    postConcat(
                        ColorMatrix().apply {
                            setScale(scale, scale, scale, 1f)
                        },
                    )
                }
            }
            view.colorFilter = ColorMatrixColorFilter(cm)
            view.setRenderEffect(
                if (blurRadiusPx > 0f) {
                    RenderEffect.createBlurEffect(blurRadiusPx, blurRadiusPx, Shader.TileMode.CLAMP)
                } else {
                    null
                },
            )
        },
        onReset = { view -> view.setImageDrawable(null) },
    )
}

/**
 * Renders either an animated GIF/WebP or a static file image using platform decoding.
 */
@Composable
fun LocalFileMediaImage(
    file: File,
    modifier: Modifier = Modifier,
    blurRadiusDp: Float = 0f,
    dim: Float = 0f,
    saturation: Float = 1f,
    grayscale: Boolean = false,
    vignette: Float = 0f,
    alpha: Float = 1f,
    contentScale: ContentScale = ContentScale.Crop,
    revision: Int = 0,
) {
    val blurPx = with(LocalDensity.current) { blurRadiusDp.dp.toPx() }
    if (isAnimatedMediaFile(file)) {
        Box(modifier = modifier) {
            AnimatedFileImage(
                file = file,
                modifier = Modifier.fillMaxSize(),
                blurRadiusPx = blurPx,
                scaleType = when (contentScale) {
                    ContentScale.Fit -> ImageView.ScaleType.FIT_CENTER
                    else -> ImageView.ScaleType.CENTER_CROP
                },
                revision = "${file.path}_${file.lastModified()}_$revision",
                dim = dim,
                saturation = saturation,
                grayscale = grayscale,
                alpha = alpha,
            )
            if (vignette > 0f) {
                VignetteOverlay(strength = vignette)
            }
        }
        return
    }

    val bitmap by produceState<androidx.compose.ui.graphics.ImageBitmap?>(
        initialValue = null,
        file.path,
        file.lastModified(),
        revision,
    ) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                android.graphics.BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
            }.getOrNull()
        }
    }

    val colorFilter = remember(saturation, grayscale) {
        if (!grayscale && saturation == 1f) {
            null
        } else {
            ColorFilter.colorMatrix(
                androidx.compose.ui.graphics.ColorMatrix().apply {
                    setToSaturation(if (grayscale) 0f else saturation)
                },
            )
        }
    }

    bitmap?.let { bmp ->
        Box(modifier = modifier) {
            Image(
                bitmap = bmp,
                contentDescription = null,
                contentScale = contentScale,
                colorFilter = colorFilter,
                modifier = Modifier
                    .fillMaxSize()
                    .let { if (blurRadiusDp > 0f) it.blur(blurRadiusDp.dp) else it }
                    .alpha(alpha),
            )
            if (dim > 0f) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = dim.coerceIn(0f, 1f))),
                )
            }
            if (vignette > 0f) {
                VignetteOverlay(strength = vignette)
            }
        }
    }
}

@Composable
fun VignetteOverlay(
    strength: Float,
    modifier: Modifier = Modifier,
) {
    val alpha = strength.coerceIn(0f, 1f)
    if (alpha <= 0f) return
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.Black.copy(alpha = alpha * 0.85f),
                    ),
                ),
            ),
    )
}

/**
 * Looping lifecycle-aware video background layer backed by TextureView so Compose Backdrop
 * layers (COUI TopBar, Floating Capsule, Dialogs) can sample and blur the video frames live.
 */
@Composable
fun VideoBackgroundLayer(
    file: File,
    dim: Float,
    muted: Boolean,
    revision: Int = 0,
    blurRadiusDp: Float = 0f,
    saturation: Float = 1f,
    grayscale: Boolean = false,
    scrimColor: Color = Color.Black,
    modifier: Modifier = Modifier,
) {
    val owner = LocalLifecycleOwner.current
    key(file.path, file.lastModified(), revision) {
        val playerHolder = remember { arrayOfNulls<MediaPlayer>(1) }
        val surfaceHolder = remember { arrayOfNulls<Surface>(1) }
        val videoSize = remember { intArrayOf(0, 0) }
        val volume = if (muted) 0f else 1f

        fun applyCenterCropMatrix(view: TextureView) {
            val vw = videoSize[0]
            val vh = videoSize[1]
            val width = view.width
            val height = view.height
            if (vw <= 0 || vh <= 0 || width <= 0 || height <= 0) return
            val scaleX: Float
            val scaleY: Float
            if (vw.toFloat() / vh > width.toFloat() / height) {
                scaleX = (vw.toFloat() / vh) / (width.toFloat() / height)
                scaleY = 1f
            } else {
                scaleX = 1f
                scaleY = (width.toFloat() / height) / (vw.toFloat() / vh)
            }
            val matrix = Matrix().apply {
                setScale(scaleX, scaleY, width / 2f, height / 2f)
            }
            view.setTransform(matrix)
        }

        DisposableEffect(owner) {
            val observer = LifecycleEventObserver { _, event ->
                val player = playerHolder[0] ?: return@LifecycleEventObserver
                when (event) {
                    Lifecycle.Event.ON_START -> runCatching { if (!player.isPlaying) player.start() }
                    Lifecycle.Event.ON_STOP -> runCatching { if (player.isPlaying) player.pause() }
                    else -> Unit
                }
            }
            owner.lifecycle.addObserver(observer)
            onDispose {
                owner.lifecycle.removeObserver(observer)
                runCatching { playerHolder[0]?.stop() }
                runCatching { playerHolder[0]?.release() }
                playerHolder[0] = null
                runCatching { surfaceHolder[0]?.release() }
                surfaceHolder[0] = null
            }
        }

        Box(modifier.fillMaxSize()) {
            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .let { if (blurRadiusDp > 0f) it.blur(blurRadiusDp.dp) else it },
                factory = { context ->
                    TextureView(context).apply {
                        isOpaque = false
                        surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                            override fun onSurfaceTextureAvailable(
                                surfaceTexture: SurfaceTexture,
                                width: Int,
                                height: Int,
                            ) {
                                val surface = Surface(surfaceTexture)
                                surfaceHolder[0] = surface
                                val player = MediaPlayer()
                                playerHolder[0] = player
                                runCatching {
                                    player.setDataSource(context, Uri.fromFile(file))
                                    player.setSurface(surface)
                                    player.isLooping = true
                                    player.setVolume(volume, volume)
                                    player.setOnVideoSizeChangedListener { _, w, h ->
                                        videoSize[0] = w
                                        videoSize[1] = h
                                        post { applyCenterCropMatrix(this@apply) }
                                    }
                                    player.setOnPreparedListener { mp ->
                                        mp.isLooping = true
                                        mp.setVolume(volume, volume)
                                        if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                                            mp.start()
                                        }
                                    }
                                    player.setOnErrorListener { _, _, _ -> true }
                                    player.prepareAsync()
                                }
                            }

                            override fun onSurfaceTextureSizeChanged(
                                surface: SurfaceTexture,
                                width: Int,
                                height: Int,
                            ) {
                                applyCenterCropMatrix(this@apply)
                            }

                            override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                                runCatching { playerHolder[0]?.stop() }
                                runCatching { playerHolder[0]?.release() }
                                playerHolder[0] = null
                                runCatching { surfaceHolder[0]?.release() }
                                surfaceHolder[0] = null
                                return true
                            }

                            override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
                        }
                    }
                },
                update = { view ->
                    runCatching { playerHolder[0]?.setVolume(volume, volume) }
                    if (grayscale || saturation != 1f) {
                        val paint = Paint().apply {
                            colorFilter = ColorMatrixColorFilter(
                                ColorMatrix().apply {
                                    setSaturation(if (grayscale) 0f else saturation)
                                },
                            )
                        }
                        view.setLayerType(View.LAYER_TYPE_HARDWARE, paint)
                    } else {
                        view.setLayerType(View.LAYER_TYPE_NONE, null)
                    }
                    applyCenterCropMatrix(view)
                },
                onRelease = { view ->
                    view.surfaceTextureListener = null
                    runCatching { playerHolder[0]?.stop() }
                    runCatching { playerHolder[0]?.release() }
                    playerHolder[0] = null
                    runCatching { surfaceHolder[0]?.release() }
                    surfaceHolder[0] = null
                },
            )
            if (dim > 0f) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(scrimColor.copy(alpha = dim.coerceIn(0f, 1f))),
                )
            }
        }
    }
}
