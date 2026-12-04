package com.kyant.backdrop.catalog.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap

/**
 * State behind the island's flashlight control. Implement it over any torch (the Android camera torch via
 * `rememberCameraTorchSource`, a remote device, a fake) or use [MutableFlashlightSource].
 */
@Stable
interface FlashlightSource {
    val isAvailable: Boolean

    /** 0 is off, 1 is the brightest level. */
    val brightness: Float

    /** 0 is the narrowest beam, 1 the widest. */
    val beamWidth: Float
    val supportsBrightness: Boolean
    val supportsBeamWidth: Boolean
    fun adjustBrightness(value: Float)
    fun adjustBeamWidth(value: Float)
}

val FlashlightSource.isOn: Boolean get() = brightness > 0f

class MutableFlashlightSource(
    brightness: Float = 0.7f,
    beamWidth: Float = 0.6f,
    override val isAvailable: Boolean = true,
    override val supportsBrightness: Boolean = true,
    override val supportsBeamWidth: Boolean = true,
) : FlashlightSource {
    override var brightness by mutableFloatStateOf(brightness)
        private set
    override var beamWidth by mutableFloatStateOf(beamWidth)
        private set

    override fun adjustBrightness(value: Float) {
        brightness = value.coerceIn(0f, 1f)
    }

    override fun adjustBeamWidth(value: Float) {
        beamWidth = value.coerceIn(0f, 1f)
    }
}

@Composable
fun rememberFlashlightSource(brightness: Float = 0.7f, beamWidth: Float = 0.6f): MutableFlashlightSource =
    remember { MutableFlashlightSource(brightness, beamWidth) }

/**
 * What is playing, for the Now Playing island. Android apps can bind a `MediaController`
 * (`rememberMediaControllerNowPlaying`), which also brings the track's cover art.
 */
@Stable
interface NowPlayingSource {
    val title: String
    val artist: String
    val artwork: ImageBitmap?
    val isPlaying: Boolean
    val positionMillis: Long
    val durationMillis: Long
    fun playPause()
    fun skipToNext()
    fun skipToPrevious()
    fun seekTo(positionMillis: Long) {}
}

class MutableNowPlayingSource(
    title: String = "",
    artist: String = "",
    artwork: ImageBitmap? = null,
    isPlaying: Boolean = false,
    durationMillis: Long = 0L,
    private val onNext: () -> Unit = {},
    private val onPrevious: () -> Unit = {},
) : NowPlayingSource {
    override var title by mutableStateOf(title)
    override var artist by mutableStateOf(artist)
    override var artwork by mutableStateOf(artwork)
    override var isPlaying by mutableStateOf(isPlaying)
    override var positionMillis by mutableLongStateOf(0L)
    override var durationMillis by mutableLongStateOf(durationMillis)
    override fun playPause() {
        isPlaying = !isPlaying
    }

    override fun skipToNext() = onNext()
    override fun skipToPrevious() = onPrevious()
    override fun seekTo(positionMillis: Long) {
        this.positionMillis = positionMillis.coerceIn(0L, durationMillis)
    }
}

/** A screen recording in progress. Android apps can bind a `MediaProjection` (`rememberMediaProjectionRecording`). */
@Stable
interface ScreenRecordingSource {
    val isRecording: Boolean
    val elapsedSeconds: Int
    fun stop()
}

class MutableScreenRecordingSource(isRecording: Boolean = false, private val onStop: () -> Unit = {}) : ScreenRecordingSource {
    override var isRecording by mutableStateOf(isRecording)
    override var elapsedSeconds by mutableIntStateOf(0)
    override fun stop() {
        isRecording = false
        onStop()
    }
}

enum class CallState { Incoming, Active, Ended }

/** A phone or VoIP call. Bind it to Telecom's `Call` (InCallService), a VoIP SDK, or your own state. */
@Stable
interface CallSource {
    val callerName: String
    val callerDetail: String
    val callerPhoto: ImageBitmap?
    val state: CallState
    val elapsedSeconds: Int
    val isMuted: Boolean
    fun answer()
    fun decline()
    fun end()
    fun updateMuted(muted: Boolean)
}

class MutableCallSource(
    callerName: String = "",
    callerDetail: String = "mobile",
    callerPhoto: ImageBitmap? = null,
    state: CallState = CallState.Incoming,
    private val onEnd: () -> Unit = {},
) : CallSource {
    override var callerName by mutableStateOf(callerName)
    override var callerDetail by mutableStateOf(callerDetail)
    override var callerPhoto by mutableStateOf(callerPhoto)
    override var state by mutableStateOf(state)
    override var elapsedSeconds by mutableIntStateOf(0)
    override var isMuted by mutableStateOf(false)
    override fun answer() {
        state = CallState.Active
        elapsedSeconds = 0
    }

    override fun decline() = end()
    override fun end() {
        state = CallState.Ended
        onEnd()
    }

    override fun updateMuted(muted: Boolean) {
        isMuted = muted
    }
}
