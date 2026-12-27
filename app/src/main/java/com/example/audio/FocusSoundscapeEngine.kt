package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

enum class FocusSoundscapeOption(
    val id: String,
    val chipLabel: String,
    val displayName: String,
    val liveBadgeLabel: String,
    val isPro: Boolean,
) {
    OFF("off", "Off", "Off", "Off-grid", isPro = false),
    BROWN_NOISE("brown_noise", "Brown", "Brown Noise", "Brown · Live", isPro = false),
    SOFT_RAIN("soft_rain", "Rain", "Soft Rain", "Rain · Live", isPro = true),
    GAMMA_40HZ("gamma_40hz", "40Hz", "40Hz Gamma Hum", "40Hz · Live", isPro = true),
}

/**
 * Procedural offline focus audio synthesizer backed by [AudioTrack.Builder] in MODE_STREAM.
 * Uses smooth 600ms cosine fade-in / fade-out ramps on start, switch, and stop to avoid clicks/pops,
 * and supports independent ambient soundscape volume.
 */
object FocusSoundscapeEngine {

    private const val SAMPLE_RATE = 44_100
    private const val FADE_DURATION_SECONDS = 0.6
    private val FADE_SAMPLES = (SAMPLE_RATE * FADE_DURATION_SECONDS).toInt()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val trackLock = Any()

    @Volatile
    private var playJob: Job? = null

    @Volatile
    private var audioTrack: AudioTrack? = null

    @Volatile
    private var fadeOutRequested = false

    @Volatile
    private var targetVolume = 0.7f

    private val _activeSoundscape = MutableStateFlow(FocusSoundscapeOption.OFF)
    val activeSoundscape: StateFlow<FocusSoundscapeOption> = _activeSoundscape.asStateFlow()

    private val _volume = MutableStateFlow(0.7f)
    val volume: StateFlow<Float> = _volume.asStateFlow()

    fun setVolume(value: Float) {
        val clamped = value.coerceIn(0f, 1f)
        targetVolume = clamped
        _volume.value = clamped
    }

    fun play(option: FocusSoundscapeOption) {
        if (option == FocusSoundscapeOption.OFF) {
            stop()
            return
        }

        val previousJob = playJob
        fadeOutRequested = true
        _activeSoundscape.value = option

        playJob = scope.launch {
            if (previousJob != null && previousJob.isActive) {
                runCatching { previousJob.join() }
            }
            if (!isActive || _activeSoundscape.value != option) return@launch

            fadeOutRequested = false
            streamSoundscape(option)
        }
    }

    fun stop() {
        _activeSoundscape.value = FocusSoundscapeOption.OFF
        val currentJob = playJob
        if (currentJob == null || !currentJob.isActive) {
            stopImmediateInternal()
            return
        }
        // Trigger smooth 600ms fade-out inside the active streaming coroutine
        fadeOutRequested = true
    }

    fun stopImmediate() {
        _activeSoundscape.value = FocusSoundscapeOption.OFF
        stopImmediateInternal()
    }

    private fun stopImmediateInternal() {
        fadeOutRequested = true
        playJob?.cancel()
        playJob = null
        val toRelease = synchronized(trackLock) {
            val current = audioTrack
            audioTrack = null
            current
        }
        toRelease?.let { releaseTrackSafely(it) }
    }

    private suspend fun kotlinx.coroutines.CoroutineScope.streamSoundscape(
        option: FocusSoundscapeOption,
    ) {
        var localTrack: AudioTrack? = null
        runCatching {
            val minBufferBytes = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(4096)

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setBufferSizeInBytes(minBufferBytes * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            if (track.state != AudioTrack.STATE_INITIALIZED) {
                runCatching { track.release() }
                if (_activeSoundscape.value == option) {
                    _activeSoundscape.value = FocusSoundscapeOption.OFF
                }
                return
            }

            localTrack = track
            synchronized(trackLock) {
                if (!isActive || fadeOutRequested) {
                    runCatching { track.release() }
                    return
                }
                audioTrack = track
                track.play()
            }

            // Write smaller chunks (~23ms = 1024 samples) so 600ms fade-in/fade-out responds swiftly
            val buffer = ShortArray(1024)
            var sampleIndex = 0L
            var fadeOutElapsedSamples = 0
            var smoothedGain = targetVolume.toDouble()

            // Brown noise integrator state
            var lastBrown = 0.0

            // Rain filter & droplet modulation state
            var rainLow = 0.0
            var rainMid = 0.0
            var dropletEnvelope = 0.0
            var rainBand = 0.0

            while (isActive) {
                val isFadingOut = fadeOutRequested
                for (i in buffer.indices) {
                    val fadeInGain = if (sampleIndex < FADE_SAMPLES) {
                        val t = sampleIndex.toDouble() / FADE_SAMPLES.toDouble()
                        0.5 * (1.0 - cos(PI * t))
                    } else {
                        1.0
                    }

                    val fadeOutGain = if (isFadingOut) {
                        val t = (fadeOutElapsedSamples.toDouble() / FADE_SAMPLES.toDouble()).coerceIn(0.0, 1.0)
                        fadeOutElapsedSamples += 1
                        0.5 * (1.0 + cos(PI * t))
                    } else {
                        1.0
                    }

                    // Smooth real-time volume slider transitions
                    smoothedGain += (targetVolume.toDouble() - smoothedGain) * 0.002
                    val masterGain = fadeInGain * fadeOutGain * smoothedGain

                    val rawSample = when (option) {
                        FocusSoundscapeOption.OFF -> 0.0

                        FocusSoundscapeOption.BROWN_NOISE -> {
                            val white = Random.nextDouble(-1.0, 1.0)
                            lastBrown = (lastBrown + (0.014 * white)) / 1.014
                            lastBrown * 3.8 * 0.48
                        }

                        FocusSoundscapeOption.SOFT_RAIN -> {
                            val white = Random.nextDouble(-1.0, 1.0)
                            rainLow = 0.996 * rainLow + 0.032 * white
                            rainMid = 0.965 * rainMid + 0.11 * white
                            val swell = 0.78 + 0.22 * sin((2.0 * PI * sampleIndex) / (SAMPLE_RATE * 6.5))

                            if (Random.nextDouble() > 0.9992) {
                                dropletEnvelope = (dropletEnvelope + Random.nextDouble(0.25, 0.65)).coerceAtMost(0.9)
                            } else {
                                dropletEnvelope *= 0.9965
                            }
                            rainBand = 0.88 * rainBand + 0.12 * white
                            ((rainLow * 0.75 + rainMid * 0.35) * swell + rainBand * dropletEnvelope * 0.26) * 0.50
                        }

                        FocusSoundscapeOption.GAMMA_40HZ -> {
                            val t = sampleIndex.toDouble() / SAMPLE_RATE.toDouble()
                            val tone160 = sin(2.0 * PI * 160.0 * t)
                            val tone200 = sin(2.0 * PI * 200.0 * t)
                            val breathingMod = 0.92 + 0.08 * sin(2.0 * PI * 0.15 * t)
                            (tone160 * 0.095 + tone200 * 0.085) * breathingMod
                        }
                    }

                    sampleIndex += 1
                    val scaled = (rawSample * masterGain).coerceIn(-0.92, 0.92)
                    buffer[i] = (scaled * Short.MAX_VALUE).toInt().toShort()
                }

                if (!isActive) break
                val written = runCatching { track.write(buffer, 0, buffer.size) }.getOrDefault(-1)
                if (written < 0) break

                if (isFadingOut && fadeOutElapsedSamples >= FADE_SAMPLES) {
                    break
                }
            }
        }

        synchronized(trackLock) {
            if (audioTrack === localTrack) {
                audioTrack = null
            }
        }
        localTrack?.let { releaseTrackSafely(it) }
    }

    private fun releaseTrackSafely(track: AudioTrack) {
        runCatching {
            if (track.state == AudioTrack.STATE_INITIALIZED) {
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.pause()
                }
                track.flush()
                track.stop()
            }
            track.release()
        }
    }
}
