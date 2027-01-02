package com.example.ui.utils

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

enum class AmbientSoundType(val labelTr: String) {
    OFF("Kapalı"),
    RAIN("Yağmur"),
    FIREPLACE("Şömine"),
    LIBRARY("Kütüphane"),
    NIGHT_WIND("Gece Rüzgarı"),
}

/**
 * Fully offline procedural ambient soundscape engine using Android AudioTrack.
 * Wrapped in safe runCatching blocks so unit tests / devices without audio hardware never crash.
 */
class AmbientSoundEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var playJob: Job? = null
    private var activeType: AmbientSoundType = AmbientSoundType.OFF

    @Volatile
    private var volume: Float = 0.55f

    fun setVolume(newVolume: Float) {
        volume = newVolume.coerceIn(0f, 1f)
    }

    fun selectSound(type: AmbientSoundType) {
        if (activeType == type && playJob?.isActive == true) return
        stop()
        activeType = type
        if (type == AmbientSoundType.OFF) return

        playJob = scope.launch {
            runCatching {
                val sampleRate = 22050
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                ).coerceAtLeast(4096)

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                try {
                    track.play()
                    val buffer = ShortArray(2048)
                    val rng = Random(System.nanoTime())
                    var b0 = 0.0
                    var b1 = 0.0
                    var b2 = 0.0
                    var lowPass = 0.0
                    var lfoPhase = 0.0
                    var crackleDecay = 0.0
                    var dropDecay = 0.0

                    while (isActive) {
                        val gain = volume * 0.45
                        for (i in buffer.indices) {
                            val white = rng.nextDouble(-1.0, 1.0)
                            val sample = when (type) {
                                AmbientSoundType.RAIN -> {
                                    // Soft pink-ish rain bed + delicate droplet envelopes
                                    b0 = 0.997 * b0 + white * 0.029
                                    b1 = 0.985 * b1 + white * 0.032
                                    b2 = 0.950 * b2 + white * 0.048
                                    val pink = (b0 + b1 + b2 + white * 0.14) * 0.38
                                    if (rng.nextDouble() < 0.00055) dropDecay = 0.32
                                    dropDecay *= 0.992
                                    pink + white * dropDecay * 0.4
                                }
                                AmbientSoundType.FIREPLACE -> {
                                    // Warm brown hearth rumble + intermittent gentle crackles
                                    lowPass = lowPass * 0.985 + white * 0.055
                                    if (rng.nextDouble() < 0.0009) crackleDecay = rng.nextDouble(0.28, 0.72)
                                    crackleDecay *= 0.965
                                    val crackle = if (crackleDecay > 0.02) white * crackleDecay * 0.55 else 0.0
                                    lowPass * 2.1 + crackle
                                }
                                AmbientSoundType.LIBRARY -> {
                                    // Quiet warm room tone with subtle soothing air circulation
                                    lowPass = lowPass * 0.992 + white * 0.024
                                    b1 = b1 * 0.96 + white * 0.015
                                    lfoPhase += 0.00018
                                    val breath = 0.85 + 0.15 * sin(lfoPhase * 2.0 * PI)
                                    (lowPass * 1.9 + b1 * 0.4) * breath
                                }
                                AmbientSoundType.NIGHT_WIND -> {
                                    // Slowly swelling low-passed night breeze
                                    lfoPhase += 0.00014
                                    val swell = 0.45 + 0.55 * (0.5 + 0.5 * sin(lfoPhase * 2.0 * PI))
                                    val alpha = 0.94 + 0.045 * (1.0 - swell)
                                    lowPass = lowPass * alpha + white * (1.0 - alpha) * 1.6
                                    lowPass * (0.65 + 0.7 * swell)
                                }
                                AmbientSoundType.OFF -> 0.0
                            }
                            val scaled = (sample * gain * Short.MAX_VALUE)
                                .toInt()
                                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                            buffer[i] = scaled.toShort()
                        }
                        val written = track.write(buffer, 0, buffer.size)
                        if (written < 0) break
                    }
                } finally {
                    runCatching { track.stop() }
                    runCatching { track.release() }
                }
            }
        }
    }

    fun stop() {
        playJob?.cancel()
        playJob = null
        activeType = AmbientSoundType.OFF
    }

    fun release() {
        stop()
        scope.cancel()
    }
}
