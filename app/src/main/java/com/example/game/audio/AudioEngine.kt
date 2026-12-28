package com.example.game.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight procedural PCM synthesizer using AudioTrack.
 * Plays crisp offline SFX & cabin/ocean soundscapes with zero external audio asset dependencies.
 */
class AudioEngine {
    private val sampleRate = 22050
    private val executor = Executors.newFixedThreadPool(3)

    @Volatile
    var isMuted: Boolean = false

    @Volatile
    private var lastStepTime = 0L

    fun playWoodChop() = playSound(0.16f) { t, _ ->
        val env = exp(-t * 28f)
        val thud = sin(2.0 * PI * (120.0 - t * 240.0) * t) * 0.65
        val crack = (Random.nextFloat() * 2f - 1f) * 0.55 * exp(-t * 42f)
        ((thud + crack) * env * 0.8f).toFloat()
    }

    fun playRockHit() = playSound(0.18f) { t, _ ->
        val env = exp(-t * 22f)
        val clink = sin(2.0 * PI * 980.0 * t) * 0.35 + sin(2.0 * PI * 1650.0 * t) * 0.25
        val crunch = (Random.nextFloat() * 2f - 1f) * 0.45 * exp(-t * 36f)
        ((clink + crunch) * env * 0.7f).toFloat()
    }

    fun playSwing() = playSound(0.14f) { t, dur ->
        val env = sin(PI * (t / dur)).toFloat()
        val noise = (Random.nextFloat() * 2f - 1f) * 0.22f
        val whoosh = sin(2.0 * PI * (240.0 + t * 400.0) * t).toFloat() * 0.08f
        (noise + whoosh) * env
    }

    fun playJump() = playSound(0.15f) { t, dur ->
        val env = (1f - t / dur)
        val pitch = 180.0 + (t / dur) * 240.0
        (sin(2.0 * PI * pitch * t) * env * 0.28).toFloat()
    }

    fun playStep(inWater: Boolean) {
        val now = System.currentTimeMillis()
        if (now - lastStepTime < 310L) return
        lastStepTime = now
        if (inWater) {
            playSound(0.16f) { t, _ ->
                val env = exp(-t * 16f)
                ((Random.nextFloat() * 2f - 1f) * env * 0.22f)
            }
        } else {
            playSound(0.08f) { t, _ ->
                val env = exp(-t * 42f)
                val tap = sin(2.0 * PI * 88.0 * t) * 0.3 + (Random.nextFloat() * 2f - 1f) * 0.15
                (tap * env * 0.4f).toFloat()
            }
        }
    }

    fun playSplash() = playSound(0.28f) { t, _ ->
        val env = exp(-t * 9f)
        val noise = (Random.nextFloat() * 2f - 1f) * 0.55f
        val bubble = sin(2.0 * PI * (340.0 + sin(t * 40.0) * 180.0) * t) * 0.18
        ((noise + bubble) * env * 0.6f).toFloat()
    }

    fun playPickup() = playSound(0.18f) { t, dur ->
        val env = (1f - t / dur)
        val freq = if (t < dur * 0.45f) 560.0 else 840.0
        (sin(2.0 * PI * freq * t) * env * 0.25).toFloat()
    }

    fun playEatDrink(isDrink: Boolean) = playSound(0.26f) { t, _ ->
        val env = exp(-t * 8f)
        val base = if (isDrink) 380.0 + sin(t * 32.0) * 140.0 else 220.0 + sin(t * 25.0) * 60.0
        val noise = (Random.nextFloat() * 2f - 1f) * 0.15
        ((sin(2.0 * PI * base * t) * 0.3 + noise) * env).toFloat()
    }

    fun playBuild() = playSound(0.32f) { t, _ ->
        val pulse1 = exp(-t * 20f) * sin(2.0 * PI * 140.0 * t)
        val pulse2 = if (t > 0.12f) exp(-(t - 0.12f) * 20f) * sin(2.0 * PI * 210.0 * (t - 0.12f)) else 0.0
        val chime = if (t > 0.16f) exp(-(t - 0.16f) * 9f) * sin(2.0 * PI * 523.0 * (t - 0.16f)) * 0.35 else 0.0
        ((pulse1 * 0.5 + pulse2 * 0.5 + chime) * 0.65).toFloat()
    }

    fun playHurt() = playSound(0.24f) { t, _ ->
        val env = exp(-t * 14f)
        val tone = sin(2.0 * PI * (180.0 - t * 320.0) * t) * 0.55
        val rasp = (Random.nextFloat() * 2f - 1f) * 0.35
        ((tone + rasp) * env * 0.7f).toFloat()
    }

    fun playAlarmBeep() = playSound(0.32f) { t, _ ->
        val on = if (t < 0.15f) 1f else 0.65f
        val env = exp(-t * 4f) * on
        (sin(2.0 * PI * 880.0 * t) * 0.25 + sin(2.0 * PI * 660.0 * t) * 0.15).toFloat() * env
    }

    fun playCrashImpact() = playSound(0.95f) { t, _ ->
        val env = exp(-t * 2.8f)
        val boom = sin(2.0 * PI * (62.0 - t * 35.0) * t) * 0.75
        val debris = (Random.nextFloat() * 2f - 1f) * 0.72 * exp(-t * 2.0f)
        val screech = sin(2.0 * PI * (420.0 - t * 180.0) * t) * 0.16 * exp(-t * 4.5f)
        ((boom + debris + screech) * env * 0.85f).coerceIn(-0.98, 0.98).toFloat()
    }

    fun playPlaneHumPulse(failing: Boolean) = playSound(0.55f) { t, dur ->
        val env = sin(PI * (t / dur)).toFloat() * 0.20f
        val baseFreq = if (failing) 92.0 + sin(t * 26.0) * 18.0 else 72.0
        val hum = sin(2.0 * PI * baseFreq * t) * 0.55 + sin(2.0 * PI * baseFreq * 2.0 * t) * 0.25
        val air = (Random.nextFloat() * 2f - 1f) * (if (failing) 0.45 else 0.20)
        ((hum + air) * env).toFloat()
    }

    fun playVictoryChord() = playSound(0.75f) { t, _ ->
        val env = exp(-t * 2.2f)
        val c = sin(2.0 * PI * 523.25 * t) * 0.3
        val e = sin(2.0 * PI * 659.25 * t) * 0.25
        val g = sin(2.0 * PI * 783.99 * t) * 0.25
        ((c + e + g) * env * 0.65).toFloat()
    }

    private fun playSound(durationSec: Float, generator: (t: Float, dur: Float) -> Float) {
        if (isMuted) return
        executor.execute {
            if (isMuted) return@execute
            try {
                val numSamples = (sampleRate * durationSec).toInt().coerceAtLeast(128)
                val pcm = ShortArray(numSamples)
                for (i in 0 until numSamples) {
                    val t = i.toFloat() / sampleRate
                    val v = generator(t, durationSec).coerceIn(-1f, 1f)
                    pcm[i] = (v * Short.MAX_VALUE).toInt().toShort()
                }
                val bufferBytes = pcm.size * 2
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
                    .setBufferSizeInBytes(bufferBytes)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                Thread.sleep((durationSec * 1000f).toLong() + 40L)
                track.stop()
                track.release()
            } catch (_: Throwable) {
                // Swallow audio errors gracefully on devices without audio sink
            }
        }
    }

    fun release() {
        executor.shutdownNow()
    }
}
