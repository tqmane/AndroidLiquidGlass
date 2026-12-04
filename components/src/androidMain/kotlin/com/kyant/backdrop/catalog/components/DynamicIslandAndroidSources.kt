package com.kyant.backdrop.catalog.components

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.MediaMetadata
import android.media.projection.MediaProjection
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * [FlashlightSource] over the camera torch. Brightness uses torch strength levels on Android 13+ devices that
 * support them, and is on/off elsewhere. Android has no beam width, so it is kept as local UI state.
 */
class CameraTorchSource(context: Context, cameraId: String? = null) : FlashlightSource {
    private val manager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private val id: String? = cameraId ?: runCatching {
        manager.cameraIdList.firstOrNull {
            val c = manager.getCameraCharacteristics(it)
            c.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                c.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
        }
    }.getOrNull()
    private val maxLevel: Int = id?.takeIf { Build.VERSION.SDK_INT >= 33 }?.let { cid ->
        runCatching { manager.getCameraCharacteristics(cid).get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL) }.getOrNull()
    } ?: 1

    override val isAvailable: Boolean get() = id != null
    override val supportsBrightness: Boolean get() = maxLevel > 1
    override val supportsBeamWidth: Boolean get() = false
    override var brightness by mutableFloatStateOf(0f)
        private set
    override var beamWidth by mutableFloatStateOf(0.6f)
        private set

    override fun adjustBrightness(value: Float) {
        val id = id ?: return
        val v = value.coerceIn(0f, 1f)
        runCatching {
            if (v <= 0f) manager.setTorchMode(id, false)
            else if (maxLevel > 1 && Build.VERSION.SDK_INT >= 33) manager.turnOnTorchWithStrengthLevel(id, (v * maxLevel).roundToInt().coerceIn(1, maxLevel))
            else manager.setTorchMode(id, true)
        }.onSuccess { brightness = if (maxLevel > 1 || v <= 0f) v else 1f }
    }

    override fun adjustBeamWidth(value: Float) {
        beamWidth = value.coerceIn(0f, 1f)
    }

    internal val callback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId != id) return
            if (!enabled) brightness = 0f
            else if (brightness == 0f) brightness = if (maxLevel > 1 && Build.VERSION.SDK_INT >= 33) {
                runCatching { manager.getTorchStrengthLevel(cameraId).toFloat() / maxLevel }.getOrDefault(1f)
            } else 1f
        }

        override fun onTorchStrengthLevelChanged(cameraId: String, newStrengthLevel: Int) {
            if (cameraId == id && maxLevel > 1) brightness = newStrengthLevel.toFloat() / maxLevel
        }
    }

    internal fun register() = manager.registerTorchCallback(callback, Handler(Looper.getMainLooper()))
    internal fun unregister() = manager.unregisterTorchCallback(callback)
}

/** The camera torch as a [FlashlightSource]; follows changes made elsewhere (Quick Settings, other apps). */
@Composable
fun rememberCameraTorchSource(cameraId: String? = null): CameraTorchSource {
    val context = LocalContext.current
    val source = remember(context, cameraId) { CameraTorchSource(context.applicationContext, cameraId) }
    DisposableEffect(source) {
        source.register()
        onDispose { source.unregister() }
    }
    return source
}

/** [NowPlayingSource] over a platform [MediaController], with cover art and vibrant palette color extracted from metadata. */
class MediaControllerNowPlayingSource(val controller: MediaController) : NowPlayingSource {
    private var metadata by mutableStateOf(controller.metadata)
    private var playback by mutableStateOf(controller.playbackState)
    private var tick by mutableLongStateOf(0L)

    private val rawBitmap: Bitmap? by derivedStateOf {
        metadata?.let {
            it.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) ?: it.getBitmap(MediaMetadata.METADATA_KEY_ART)
                ?: it.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        }
    }

    override val title: String get() = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
    override val artist: String
        get() = metadata?.let { it.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: it.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST) }.orEmpty()
    override val artwork: ImageBitmap? by derivedStateOf { rawBitmap?.asImageBitmap() }
    override val accentColor: Color by derivedStateOf { extractVibrantIslandAccent(rawBitmap) }

    override val isPlaying: Boolean get() = playback?.state == PlaybackState.STATE_PLAYING
    override val durationMillis: Long get() = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
    override val positionMillis: Long
        get() {
            tick
            val p = playback ?: return 0L
            if (p.state != PlaybackState.STATE_PLAYING) return p.position
            val dt = SystemClock.elapsedRealtime() - p.lastPositionUpdateTime
            return (p.position + (dt * p.playbackSpeed).toLong()).coerceIn(0L, durationMillis.takeIf { it > 0 } ?: Long.MAX_VALUE)
        }

    override fun playPause() {
        if (isPlaying) controller.transportControls.pause() else controller.transportControls.play()
    }

    override fun skipToNext() = controller.transportControls.skipToNext()
    override fun skipToPrevious() = controller.transportControls.skipToPrevious()
    override fun seekTo(positionMillis: Long) = controller.transportControls.seekTo(positionMillis)

    internal val callback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) {
            this@MediaControllerNowPlayingSource.metadata = metadata
        }

        override fun onPlaybackStateChanged(state: PlaybackState?) {
            playback = state
        }
    }

    internal fun advance() {
        tick++
    }
}

private fun extractVibrantIslandAccent(bitmap: Bitmap?): Color {
    if (bitmap == null || bitmap.width <= 0 || bitmap.height <= 0 || bitmap.isRecycled) {
        return Color(0xFFFF375F)
    }
    var bestScore = -1f
    var bestR = 1f
    var bestG = 0.22f
    var bestB = 0.37f
    val steps = 6
    runCatching {
        for (iy in 0 until steps) {
            val y = ((iy + 0.5f) * bitmap.height / steps).toInt().coerceIn(0, bitmap.height - 1)
            for (ix in 0 until steps) {
                val x = ((ix + 0.5f) * bitmap.width / steps).toInt().coerceIn(0, bitmap.width - 1)
                val px = bitmap.getPixel(x, y)
                val r = ((px shr 16) and 0xFF) / 255f
                val g = ((px shr 8) and 0xFF) / 255f
                val b = (px and 0xFF) / 255f
                val hi = max(r, max(g, b))
                val lo = min(r, min(g, b))
                val sat = if (hi > 0.05f) (hi - lo) / hi else 0f
                val score = sat * (0.4f + 0.6f * hi)
                if (score > bestScore && hi > 0.18f) {
                    bestScore = score
                    // Lift dark album colors slightly so waveforms and keylines stay luminous over #000000 OLED.
                    val lift = if (hi < 0.65f) 0.65f / hi else 1f
                    bestR = (r * lift).coerceIn(0f, 1f)
                    bestG = (g * lift).coerceIn(0f, 1f)
                    bestB = (b * lift).coerceIn(0f, 1f)
                }
            }
        }
    }
    return if (bestScore < 0.08f) Color(0xFF8EA2FF) else Color(bestR, bestG, bestB, 1f)
}

/** Binds [controller] (your own session's, or one from [rememberActiveMediaController]); null when nothing plays. */
@Composable
fun rememberMediaControllerNowPlaying(controller: MediaController?): MediaControllerNowPlayingSource? {
    val source = remember(controller) { controller?.let(::MediaControllerNowPlayingSource) } ?: return null
    DisposableEffect(source) {
        source.controller.registerCallback(source.callback, Handler(Looper.getMainLooper()))
        onDispose { source.controller.unregisterCallback(source.callback) }
    }
    LaunchedEffect(source, source.isPlaying) {
        while (source.isPlaying) {
            delay(500)
            source.advance()
        }
    }
    return source
}

/**
 * The system's most recent active media session, like the iOS Now Playing island. Needs notification access for
 * [notificationListener] (your NotificationListenerService); returns null without it.
 */
@Composable
fun rememberActiveMediaController(notificationListener: ComponentName): MediaController? {
    val context = LocalContext.current
    var controller by remember { mutableStateOf<MediaController?>(null) }
    DisposableEffect(context, notificationListener) {
        val manager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
        val listener = MediaSessionManager.OnActiveSessionsChangedListener { controller = it?.firstOrNull() }
        val ok = runCatching {
            manager.addOnActiveSessionsChangedListener(listener, notificationListener, Handler(Looper.getMainLooper()))
            controller = manager.getActiveSessions(notificationListener).firstOrNull()
        }.isSuccess
        onDispose { if (ok) manager.removeOnActiveSessionsChangedListener(listener) }
    }
    return controller
}

/** [ScreenRecordingSource] over a [MediaProjection]: recording until the projection stops. */
class MediaProjectionRecordingSource(val projection: MediaProjection) : ScreenRecordingSource {
    override var isRecording by mutableStateOf(true)
        private set
    override var elapsedSeconds by mutableIntStateOf(0)
        internal set

    override fun stop() = projection.stop()

    internal val callback = object : MediaProjection.Callback() {
        override fun onStop() {
            isRecording = false
        }
    }
}

@Composable
fun rememberMediaProjectionRecording(projection: MediaProjection?): MediaProjectionRecordingSource? {
    val source = remember(projection) { projection?.let(::MediaProjectionRecordingSource) } ?: return null
    DisposableEffect(source) {
        source.projection.registerCallback(source.callback, Handler(Looper.getMainLooper()))
        onDispose { source.projection.unregisterCallback(source.callback) }
    }
    LaunchedEffect(source, source.isRecording) {
        while (source.isRecording) {
            delay(1000)
            source.elapsedSeconds++
        }
    }
    return source
}
