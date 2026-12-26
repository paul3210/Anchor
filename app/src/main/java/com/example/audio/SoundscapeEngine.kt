package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

enum class SoundscapeTrack(
    val id: String,
    val title: String,
    val subtitle: String,
) {
    BROWN_NOISE("brown", "Brown Noise", "Deep low-pass rumble for prefrontal calm"),
    PINK_NOISE("pink", "Pink Noise", "Balanced acoustic blanket to mask chatter"),
    RAIN("rain", "Rain", "Soft modulated rainfall texture"),
}

/**
 * Generates soothing Brown Noise, Pink Noise, and Rain ambient audio natively via AudioTrack.
 * Requires zero external MP3 assets or network calls.
 */
class SoundscapeEngine {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var playJob: Job? = null
    private var audioTrack: AudioTrack? = null

    @Volatile
    var currentTrack: SoundscapeTrack? = null
        private set

    fun play(track: SoundscapeTrack) {
        stop()
        currentTrack = track
        playJob = scope.launch {
            runCatching {
                val sampleRate = 22_050
                val minBufBytes = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                ).coerceAtLeast(4096)

                val trackOut = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setBufferSizeInBytes(minBufBytes * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                audioTrack = trackOut
                trackOut.play()

                val buffer = ShortArray(minBufBytes / 2)
                var lastBrown = 0.0
                // Paul Kellet pink-noise filter state
                var b0 = 0.0
                var b1 = 0.0
                var b2 = 0.0
                var b3 = 0.0
                var b4 = 0.0
                var b5 = 0.0
                var b6 = 0.0
                var phase = 0L

                while (isActive) {
                    when (track) {
                        SoundscapeTrack.BROWN_NOISE -> {
                            for (i in buffer.indices) {
                                val white = Random.nextDouble(-1.0, 1.0)
                                lastBrown = (lastBrown + (0.028 * white)) / 1.028
                                val sample = (lastBrown * 3.1 * 0.48).coerceIn(-0.95, 0.95)
                                buffer[i] = (sample * Short.MAX_VALUE).toInt().toShort()
                            }
                        }

                        SoundscapeTrack.PINK_NOISE -> {
                            for (i in buffer.indices) {
                                val white = Random.nextDouble(-1.0, 1.0)
                                b0 = 0.99886 * b0 + white * 0.0555179
                                b1 = 0.99332 * b1 + white * 0.0750759
                                b2 = 0.96900 * b2 + white * 0.1538520
                                b3 = 0.86650 * b3 + white * 0.3104856
                                b4 = 0.55000 * b4 + white * 0.5329522
                                b5 = -0.7616 * b5 - white * 0.0168980
                                val pink = (b0 + b1 + b2 + b3 + b4 + b5 + b6 + white * 0.5362) * 0.06
                                b6 = white * 0.115926
                                buffer[i] = (pink.coerceIn(-0.9, 0.9) * Short.MAX_VALUE).toInt().toShort()
                            }
                        }

                        SoundscapeTrack.RAIN -> {
                            for (i in buffer.indices) {
                                phase += 1
                                val white = Random.nextDouble(-1.0, 1.0)
                                // Smooth pink base + gentle slow swell + sparse soft droplet hiss
                                b0 = 0.997 * b0 + white * 0.06
                                b1 = 0.965 * b1 + white * 0.18
                                val swell = 0.72 + 0.28 * sin((2.0 * PI * phase) / (sampleRate * 5.2))
                                val droplet = if (Random.nextDouble() > 0.9985) white * 0.42 else 0.0
                                val rain = ((b0 + b1) * 0.22 * swell + droplet).coerceIn(-0.92, 0.92)
                                buffer[i] = (rain * Short.MAX_VALUE).toInt().toShort()
                            }
                        }
                    }
                    trackOut.write(buffer, 0, buffer.size)
                }
            }
        }
    }

    fun stop() {
        playJob?.cancel()
        playJob = null
        currentTrack = null
        runCatching {
            audioTrack?.apply {
                if (playState == AudioTrack.PLAYSTATE_PLAYING) pause()
                flush()
                stop()
                release()
            }
        }
        audioTrack = null
    }
}
