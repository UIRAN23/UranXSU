package org.bakasu.bakasu.ui.component

import android.content.Context
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.util.Log
import android.view.Surface
import android.view.TextureView
import android.view.ViewGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import coil.request.ImageRequest
import java.io.File

private const val VIDEO_WALLPAPER_TAG = "VideoWallpaperLayer"

/**
 * Offline local video wallpaper renderer built on native [TextureView] + [MediaPlayer].
 *
 * Guarantees:
 * - Always muted (`setVolume(0f, 0f)`) with zero AudioFocus requests (never pauses background music).
 * - Seamless looping with `CENTER_CROP` transform updated on both texture and video size changes.
 * - Renders [posterFile] underneath until `MEDIA_INFO_VIDEO_RENDERING_START` and keeps poster as a
 *   permanent fallback if video playback fails.
 * - Pauses on `ON_PAUSE`, resumes on `ON_RESUME`, and releases all native resources on dispose.
 */
@Composable
fun VideoWallpaperLayer(
    videoUri: Uri,
    modifier: Modifier = Modifier,
    posterFile: File? = null,
    revision: Int = 0,
    blurRadiusDp: Float = 0f,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val blurModifier = if (blurRadiusDp > 0f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(blurRadiusDp.dp)
    } else {
        Modifier
    }

    Box(modifier = modifier.then(blurModifier)) {
        if (posterFile != null && posterFile.isFile) {
            val posterRequest = remember(posterFile.absolutePath, revision) {
                val cacheKey = "${posterFile.absolutePath}#rev=$revision"
                ImageRequest.Builder(context)
                    .data(posterFile)
                    .memoryCacheKey(cacheKey)
                    .diskCacheKey(cacheKey)
                    .crossfade(false)
                    .build()
            }
            AsyncImage(
                model = posterRequest,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }

        key(videoUri, revision) {
            var isFirstFrameRendered by remember { mutableStateOf(false) }
            var videoFailed by remember { mutableStateOf(false) }

            val controller = remember(context, videoUri, revision) {
                VideoWallpaperController(
                    appContext = context.applicationContext,
                    videoUri = videoUri,
                    onFirstFrameRendered = { isFirstFrameRendered = true },
                    onPlaybackError = {
                        isFirstFrameRendered = false
                        videoFailed = true
                    },
                )
            }

            DisposableEffect(lifecycleOwner, controller) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_RESUME -> controller.onResume()
                        Lifecycle.Event.ON_PAUSE -> controller.onPause()
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                    controller.onResume()
                }
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                    controller.release()
                }
            }

            if (!videoFailed) {
                AndroidView(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = if (isFirstFrameRendered) 1f else 0f
                        },
                    factory = { viewContext ->
                        TextureView(viewContext).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            )
                            isOpaque = false
                            controller.attachTextureView(this)
                        }
                    },
                )
            }
        }
    }
}

private class VideoWallpaperController(
    private val appContext: Context,
    private val videoUri: Uri,
    private val onFirstFrameRendered: () -> Unit,
    private val onPlaybackError: () -> Unit,
) : TextureView.SurfaceTextureListener {
    private var textureView: TextureView? = null
    private var mediaPlayer: MediaPlayer? = null
    private var surface: Surface? = null
    private var isPrepared = false
    private var isResumed = false
    private var isReleased = false
    private var firstFrameNotified = false
    private var viewWidth = 0
    private var viewHeight = 0
    private var videoWidth = 0
    private var videoHeight = 0

    fun attachTextureView(view: TextureView) {
        textureView = view
        view.surfaceTextureListener = this
        val existingTexture = view.surfaceTexture
        if (view.isAvailable && existingTexture != null) {
            onSurfaceTextureAvailable(existingTexture, view.width, view.height)
        }
    }

    fun onResume() {
        isResumed = true
        if (isReleased) return
        val mp = mediaPlayer ?: return
        if (isPrepared) {
            runCatching {
                mp.setVolume(0f, 0f)
                if (!mp.isPlaying) {
                    mp.start()
                }
            }.onFailure {
                handleError("Resume failed", it)
            }
        }
    }

    fun onPause() {
        isResumed = false
        val mp = mediaPlayer ?: return
        if (isPrepared) {
            runCatching {
                if (mp.isPlaying) {
                    mp.pause()
                }
            }
        }
    }

    fun release() {
        isReleased = true
        textureView?.surfaceTextureListener = null
        textureView = null
        releasePlayerAndSurface()
    }

    override fun onSurfaceTextureAvailable(surfaceTexture: SurfaceTexture, width: Int, height: Int) {
        if (isReleased) return
        viewWidth = width
        viewHeight = height
        startPlayback(surfaceTexture)
    }

    override fun onSurfaceTextureSizeChanged(surfaceTexture: SurfaceTexture, width: Int, height: Int) {
        viewWidth = width
        viewHeight = height
        updateCenterCropTransform()
    }

    override fun onSurfaceTextureDestroyed(surfaceTexture: SurfaceTexture): Boolean {
        releasePlayerAndSurface()
        return true
    }

    override fun onSurfaceTextureUpdated(surfaceTexture: SurfaceTexture) {
        if (isPrepared && !isReleased && !firstFrameNotified) {
            firstFrameNotified = true
            onFirstFrameRendered()
        }
    }

    private fun startPlayback(surfaceTexture: SurfaceTexture) {
        releasePlayerAndSurface()
        val renderSurface = Surface(surfaceTexture)
        surface = renderSurface

        val player = MediaPlayer()
        mediaPlayer = player
        try {
            player.setSurface(renderSurface)
            player.isLooping = true
            player.setVolume(0f, 0f)

            val filePath = if (videoUri.scheme == "file" || videoUri.scheme.isNullOrEmpty()) {
                videoUri.path
            } else {
                null
            }
            if (!filePath.isNullOrBlank()) {
                player.setDataSource(filePath)
            } else {
                player.setDataSource(appContext, videoUri)
            }

            player.setOnVideoSizeChangedListener { _, width, height ->
                videoWidth = width
                videoHeight = height
                updateCenterCropTransform()
            }
            player.setOnInfoListener { _, what, _ ->
                if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START && !isReleased && !firstFrameNotified) {
                    firstFrameNotified = true
                    onFirstFrameRendered()
                }
                false
            }
            player.setOnCompletionListener { mp ->
                if (!isReleased && isResumed && isPrepared) {
                    runCatching {
                        mp.seekTo(0)
                        mp.setVolume(0f, 0f)
                        mp.start()
                    }
                }
            }
            player.setOnErrorListener { _, what, extra ->
                handleError("MediaPlayer error what=$what extra=$extra", null)
                true
            }
            player.setOnPreparedListener { mp ->
                if (isReleased) {
                    releasePlayerAndSurface()
                    return@setOnPreparedListener
                }
                isPrepared = true
                videoWidth = mp.videoWidth
                videoHeight = mp.videoHeight
                mp.isLooping = true
                mp.setVolume(0f, 0f)
                updateCenterCropTransform()
                if (isResumed) {
                    runCatching { mp.start() }.onFailure { handleError("Start failed", it) }
                }
            }
            player.prepareAsync()
        } catch (e: Exception) {
            handleError("Prepare failed", e)
        }
    }

    private fun updateCenterCropTransform() {
        val view = textureView ?: return
        val vw = viewWidth
        val vh = viewHeight
        val vidW = videoWidth
        val vidH = videoHeight
        if (vw <= 0 || vh <= 0 || vidW <= 0 || vidH <= 0) return

        val viewRatio = vw.toFloat() / vh.toFloat()
        val videoRatio = vidW.toFloat() / vidH.toFloat()
        val scaleX: Float
        val scaleY: Float
        if (videoRatio > viewRatio) {
            scaleX = videoRatio / viewRatio
            scaleY = 1f
        } else {
            scaleX = 1f
            scaleY = viewRatio / videoRatio
        }
        val matrix = Matrix().apply {
            setScale(scaleX, scaleY, vw / 2f, vh / 2f)
        }
        view.setTransform(matrix)
    }

    private fun handleError(reason: String, error: Throwable?) {
        Log.w(VIDEO_WALLPAPER_TAG, "$reason: ${error?.message.orEmpty()}")
        releasePlayerAndSurface()
        if (!isReleased) {
            onPlaybackError()
        }
    }

    private fun releasePlayerAndSurface() {
        isPrepared = false
        firstFrameNotified = false
        mediaPlayer?.let { mp ->
            runCatching { mp.setOnPreparedListener(null) }
            runCatching { mp.setOnErrorListener(null) }
            runCatching { mp.setOnInfoListener(null) }
            runCatching { mp.setOnVideoSizeChangedListener(null) }
            runCatching { mp.setOnCompletionListener(null) }
            runCatching { mp.setSurface(null) }
            runCatching {
                if (mp.isPlaying) mp.stop()
            }
            runCatching { mp.release() }
        }
        mediaPlayer = null
        surface?.let { s ->
            runCatching { s.release() }
        }
        surface = null
    }
}
