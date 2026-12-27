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
import kotlin.math.sin
import kotlin.random.Random

enum class FocusSoundscapeOption(
    val id: String,
    val chipLabel: String,
    val displayName: String,
    val isPro: Boolean,
) {
    OFF("off", "Off", "Off", isPro = false),
    BROWN_NOISE("brown_noise", "Brown Noise", "Brown Noise", isPro = false),
    SOFT_RAIN("soft_rain", "Soft Rain", "Soft Rain", isPro = true),
    GAMMA_40HZ("gamma_40hz", "40Hz Hum", "40Hz Gamma Hum", isPro = true),
}

/**
 * Procedural offline focus audio synthesizer backed by [AudioTrack.Builder] in MODE_STREAM.
 * Requires zero bundled audio assets and cleans up its AudioTrack safely when stopped.
 */
object FocusSoundscapeEngine {

    private const val SAMPLE_RATE = 44_100

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val trackLock = Any()

    @Volatile
    private var playJob: Job? = null

    @Volatile
    private var audioTrack: AudioTrack? = null

    private val _activeSoundscape = MutableStateFlow(FocusSoundscapeOption.OFF)
    val activeSoundscape: StateFlow<FocusSoundscapeOption> = _activeSoundscape.asStateFlow()

    fun play(option: FocusSoundscapeOption) {
        if (option == FocusSoundscapeOption.OFF) {
            stop()
            return
        }

        stopInternal(updateState = false)
        _activeSoundscape.value = option

        playJob = scope.launch {
            var localTrack: AudioTrack? = null
            runCatching {
                val minBufferBytes = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                ).coerceAtLeast(8192)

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
                    return@launch
                }

                localTrack = track
                synchronized(trackLock) {
                    if (!isActive) {
                        runCatching { track.release() }
                        return@launch
                    }
                    audioTrack = track
                    track.play()
                }

                val buffer = ShortArray(minBufferBytes / 2)
                var sampleIndex = 0L
                val fadeSamples = (SAMPLE_RATE * 0.35).toDouble()

                // Brown noise integrator state
                var lastBrown = 0.0

                // Rain filter & droplet modulation state
                var rainLow = 0.0
                var rainMid = 0.0
                var dropletEnvelope = 0.0
                var rainBand = 0.0

                while (isActive) {
                    when (option) {
                        FocusSoundscapeOption.OFF -> break

                        FocusSoundscapeOption.BROWN_NOISE -> {
                            for (i in buffer.indices) {
                                val fade = (sampleIndex / fadeSamples).coerceAtMost(1.0)
                                sampleIndex += 1
                                val white = Random.nextDouble(-1.0, 1.0)
                                lastBrown = (lastBrown + (0.014 * white)) / 1.014
                                val warm = (lastBrown * 3.8 * 0.46 * fade).coerceIn(-0.92, 0.92)
                                buffer[i] = (warm * Short.MAX_VALUE).toInt().toShort()
                            }
                        }

                        FocusSoundscapeOption.SOFT_RAIN -> {
                            for (i in buffer.indices) {
                                val fade = (sampleIndex / fadeSamples).coerceAtMost(1.0)
                                sampleIndex += 1
                                val white = Random.nextDouble(-1.0, 1.0)
                                // Warm ambient filtered sheet
                                rainLow = 0.996 * rainLow + 0.032 * white
                                rainMid = 0.965 * rainMid + 0.11 * white
                                val swell = 0.78 + 0.22 * sin((2.0 * PI * sampleIndex) / (SAMPLE_RATE * 6.5))

                                // Soft raindrop modulation bursts
                                if (Random.nextDouble() > 0.9992) {
                                    dropletEnvelope = (dropletEnvelope + Random.nextDouble(0.25, 0.65)).coerceAtMost(0.9)
                                } else {
                                    dropletEnvelope *= 0.9965
                                }
                                rainBand = 0.88 * rainBand + 0.12 * white
                                val rainSample = (((rainLow * 0.75 + rainMid * 0.35) * swell + rainBand * dropletEnvelope * 0.26) * 0.48 * fade)
                                    .coerceIn(-0.92, 0.92)
                                buffer[i] = (rainSample * Short.MAX_VALUE).toInt().toShort()
                            }
                        }

                        FocusSoundscapeOption.GAMMA_40HZ -> {
                            for (i in buffer.indices) {
                                val fade = (sampleIndex / fadeSamples).coerceAtMost(1.0)
                                val t = sampleIndex.toDouble() / SAMPLE_RATE.toDouble()
                                sampleIndex += 1
                                // 160 Hz + 200 Hz harmonic focus drone (natural 40 Hz beat modulation)
                                val tone160 = sin(2.0 * PI * 160.0 * t)
                                val tone200 = sin(2.0 * PI * 200.0 * t)
                                val breathingMod = 0.92 + 0.08 * sin(2.0 * PI * 0.15 * t)
                                val drone = (tone160 * 0.085 + tone200 * 0.075) * breathingMod * fade
                                buffer[i] = (drone.coerceIn(-0.9, 0.9) * Short.MAX_VALUE).toInt().toShort()
                            }
                        }
                    }

                    if (!isActive) break
                    val written = runCatching { track.write(buffer, 0, buffer.size) }.getOrDefault(-1)
                    if (written < 0) break
                }
            }

            // Ensure local track is released if job finishes/cancels
            synchronized(trackLock) {
                if (audioTrack === localTrack) {
                    audioTrack = null
                }
            }
            localTrack?.let { releaseTrackSafely(it) }
        }
    }

    fun stop() {
        stopInternal(updateState = true)
    }

    private fun stopInternal(updateState: Boolean) {
        playJob?.cancel()
        playJob = null
        if (updateState) {
            _activeSoundscape.value = FocusSoundscapeOption.OFF
        }
        val toRelease = synchronized(trackLock) {
            val current = audioTrack
            audioTrack = null
            current
        }
        toRelease?.let { releaseTrackSafely(it) }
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
