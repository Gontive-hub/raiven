package com.example.engine3d

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class GameAudio {
    @Volatile
    var isMuted: Boolean = false

    private val executor = Executors.newSingleThreadExecutor()
    private val sampleRate = 22050

    fun playSlash() = playToneSequence(floatArrayOf(540f, 310f, 190f), floatArrayOf(0.035f, 0.045f, 0.05f), 0.22f)
    fun playArrow() = playToneSequence(floatArrayOf(920f, 640f), floatArrayOf(0.03f, 0.04f), 0.16f)
    fun playMagic() = playToneSequence(floatArrayOf(660f, 880f, 1180f), floatArrayOf(0.04f, 0.05f, 0.07f), 0.18f)
    fun playHit() = playToneSequence(floatArrayOf(210f, 110f), floatArrayOf(0.03f, 0.05f), 0.25f)
    fun playHeal() = playToneSequence(floatArrayOf(523f, 659f, 784f, 1046f), floatArrayOf(0.06f, 0.06f, 0.07f, 0.11f), 0.18f)
    fun playGold() = playToneSequence(floatArrayOf(987f, 1318f), floatArrayOf(0.05f, 0.09f), 0.16f)
    fun playLevelUp() = playToneSequence(
        floatArrayOf(523f, 659f, 784f, 1046f, 1318f),
        floatArrayOf(0.08f, 0.08f, 0.08f, 0.12f, 0.22f),
        0.24f
    )
    fun playEnhanceSuccess() = playToneSequence(
        floatArrayOf(659f, 880f, 1175f, 1568f),
        floatArrayOf(0.06f, 0.07f, 0.08f, 0.18f),
        0.22f
    )

    private fun playToneSequence(freqs: FloatArray, durations: FloatArray, volume: Float) {
        if (isMuted) return
        executor.execute {
            try {
                val totalSamples = durations.sumOf { (it * sampleRate).toInt() }.coerceAtLeast(1)
                val samples = ShortArray(totalSamples)
                var offset = 0
                for (i in freqs.indices) {
                    val count = (durations[i] * sampleRate).toInt()
                    val freq = freqs[i]
                    for (s in 0 until count) {
                        if (offset >= totalSamples) break
                        val t = s.toFloat() / sampleRate
                        val env = exp(-t * 10.0).toFloat() * (1f - (s.toFloat() / count) * 0.35f)
                        val wave = sin(2.0 * PI * freq * t).toFloat()
                        samples[offset++] = (wave * env * volume * Short.MAX_VALUE).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                    }
                }
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(samples.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(samples, 0, samples.size)
                track.play()
                Thread.sleep((totalSamples * 1000L / sampleRate) + 30L)
                track.release()
            } catch (_: Exception) {
                // Ignore audio hardware issues on headless environments
            }
        }
    }

    fun release() {
        executor.shutdownNow()
    }
}
