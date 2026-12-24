package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * Procedural synthesizer for engine hum, deep multi-layer explosions, RPG whoosh,
 * C4 beep, detonator click, grenade bounce, coins, and UI clicks.
 */
class SoundEngine {
    private val sampleRate = 22050
    private val executor = Executors.newCachedThreadPool()

    @Volatile var enabled: Boolean = true
    @Volatile private var engineActive = false
    @Volatile private var targetEngineFreq = 58f
    @Volatile private var targetEngineVol = 0f

    private var engineThread: Thread? = null
    @Volatile private var released = false

    private val smashLowSamples: ShortArray = buildSmashBuffer(0.2f, 0.55f)
    private val smashBigSamples: ShortArray = buildExplosionBuffer(1.25f)
    private val nukeBoomSamples: ShortArray = buildNukeBoomBuffer(2.4f)
    private val whistleSamples: ShortArray = buildWhistleBuffer(1.15f)
    private val slamSamples: ShortArray = buildExplosionBuffer(0.75f)
    private val rpgLaunchSamples: ShortArray = buildRpgBuffer()
    private val beepSamples: ShortArray = buildBeepBuffer(1850.0, 0.065f)
    private val detClickSamples: ShortArray = buildBeepBuffer(980.0, 0.045f)
    private val bounceSamples: ShortArray = buildBeepBuffer(320.0, 0.04f)
    private val coinSamples: ShortArray = buildCoinBuffer()
    private val clickSamples: ShortArray = buildClickBuffer()

    fun startEngineLoop() {
        if (engineThread != null) return
        released = false
        engineThread = Thread({
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(1024)
            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(createMonoAudioFormat(sampleRate))
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Exception) {
                return@Thread
            }

            val chunk = ShortArray(512)
            var phase = 0.0
            var smoothedFreq = 58f
            var smoothedVol = 0f
            var lastSample = 0f

            try {
                track.play()
                while (!released) {
                    val active = enabled && engineActive
                    val desiredVol = if (active) targetEngineVol else 0f
                    val desiredFreq = targetEngineFreq
                    for (i in chunk.indices) {
                        smoothedFreq += (desiredFreq - smoothedFreq) * 0.004f
                        smoothedVol += (desiredVol - smoothedVol) * 0.006f
                        if (smoothedVol < 0.001f) {
                            chunk[i] = 0
                        } else {
                            phase += smoothedFreq / sampleRate
                            if (phase >= 1.0) phase -= 1.0
                            val rawSaw = (phase * 2.0 - 1.0).toFloat()
                            lastSample += (rawSaw - lastSample) * 0.14f
                            val sub = sin(phase * 2.0 * PI).toFloat() * 0.4f
                            val out = ((lastSample * 0.7f + sub * 0.3f) * smoothedVol * 32767f)
                                .toInt().coerceIn(-32767, 32767)
                            chunk[i] = out.toShort()
                        }
                    }
                    track.write(chunk, 0, chunk.size)
                }
            } catch (_: Exception) {
            } finally {
                try {
                    track.stop()
                    track.release()
                } catch (_: Exception) {
                }
            }
        }, "CitySmashEngineAudio").apply {
            isDaemon = true
            start()
        }
    }

    fun updateEngine(speedRatio: Float, isPlaying: Boolean, isNitro: Boolean) {
        engineActive = isPlaying
        if (!isPlaying) {
            targetEngineVol = 0f
            return
        }
        val clamped = speedRatio.coerceIn(0f, 1.4f)
        targetEngineFreq = 50f + clamped * 96f + if (isNitro) 36f else 0f
        targetEngineVol = 0.055f + clamped * 0.055f
    }

    fun playExplosion(power: Float = 1f) {
        if (!enabled || released) return
        playOneShot(smashBigSamples, (0.62f + power * 0.25f).coerceIn(0.45f, 1.0f))
    }

    fun playNukeExplosion() {
        if (!enabled || released) return
        playOneShot(nukeBoomSamples, 1.0f)
    }

    fun playFallingWhistle() {
        if (!enabled || released) return
        playOneShot(whistleSamples, 0.55f)
    }

    fun playSlam() {
        if (!enabled || released) return
        playOneShot(slamSamples, 0.95f)
    }

    fun playSmash(intensity: Float) {
        if (!enabled || released) return
        val buf = if (intensity >= 0.95f) smashBigSamples else smashLowSamples
        playOneShot(buf, (0.35f + intensity * 0.32f).coerceAtMost(0.92f))
    }

    fun playRpgLaunch() {
        if (!enabled || released) return
        playOneShot(rpgLaunchSamples, 0.65f)
    }

    fun playBeep() {
        if (!enabled || released) return
        playOneShot(beepSamples, 0.28f)
    }

    fun playDetonatorClick() {
        if (!enabled || released) return
        playOneShot(detClickSamples, 0.42f)
    }

    fun playBounce() {
        if (!enabled || released) return
        playOneShot(bounceSamples, 0.24f)
    }

    fun playCoin() {
        if (!enabled || released) return
        playOneShot(coinSamples, 0.38f)
    }

    fun playClick() {
        if (!enabled || released) return
        playOneShot(clickSamples, 0.28f)
    }

    fun release() {
        released = true
        engineThread = null
    }

    private fun playOneShot(samples: ShortArray, volume: Float) {
        executor.execute {
            if (released) return@execute
            try {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(createMonoAudioFormat(sampleRate))
                    .setBufferSizeInBytes(samples.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(samples, 0, samples.size)
                track.setVolume(volume)
                track.play()
                Thread.sleep((samples.size * 1000L / sampleRate) + 45L)
                track.stop()
                track.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun createMonoAudioFormat(rate: Int): AudioFormat =
        AudioFormat.Builder()
            .setSampleRate(rate)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()

    /** Deep realistic 3-layer explosion: sub-bass punch, roaring filtered noise rumble, debris crackle. */
    private fun buildExplosionBuffer(durSec: Float): ShortArray {
        val len = (sampleRate * durSec).toInt()
        val arr = ShortArray(len)
        var lpLow = 0f
        var lpMid = 0f
        val rnd = Random(991)
        for (i in 0 until len) {
            val t = i.toFloat() / len
            // Sub-bass shock punch
            val punchEnv = exp(-t * 9.5f)
            val subFreq = 115.0 * exp(-t * 4.5f).toDouble() + 28.0
            val sub = sin(i * 2.0 * PI * subFreq / sampleRate).toFloat() * punchEnv * 0.9f

            // Main roar
            val roarEnv = if (t < 0.03f) t / 0.03f else (1f - t).pow(1.45f)
            val noise = rnd.nextFloat() * 2f - 1f
            lpLow += (noise - lpLow) * (0.09f - t * 0.055f).coerceAtLeast(0.02f)
            lpMid += (noise - lpMid) * (0.42f - t * 0.28f).coerceAtLeast(0.06f)

            // Crisp debris crackle in the tail
            val crackle = if (t > 0.08f && rnd.nextFloat() > 0.992f) noise * (1f - t) * 0.85f else 0f

            val mixed = sub * 0.52f + (lpLow * 0.9f + lpMid * 0.35f) * roarEnv * 0.72f + crackle
            arr[i] = (mixed.coerceIn(-1f, 1f) * 32000f).toInt().toShort()
        }
        return arr
    }

    /** Colossal nuclear detonation boom with sustained sub-bass shockwave rumble. */
    private fun buildNukeBoomBuffer(durSec: Float): ShortArray {
        val len = (sampleRate * durSec).toInt()
        val arr = ShortArray(len)
        var lpLow = 0f
        var lpMid = 0f
        val rnd = Random(2049)
        for (i in 0 until len) {
            val t = i.toFloat() / len
            val crackEnv = if (t < 0.015f) t / 0.015f else exp(-t * 3.8f)
            val subFreq = 92.0 * exp(-t * 2.2f).toDouble() + 22.0
            val sub = sin(i * 2.0 * PI * subFreq / sampleRate).toFloat() * crackEnv
            val roarEnv = if (t < 0.04f) t / 0.04f else (1f - t).pow(1.1f)
            val noise = rnd.nextFloat() * 2f - 1f
            lpLow += (noise - lpLow) * (0.06f - t * 0.035f).coerceAtLeast(0.014f)
            lpMid += (noise - lpMid) * (0.34f - t * 0.24f).coerceAtLeast(0.04f)
            val mixed = sub * 0.62f + (lpLow * 1.15f + lpMid * 0.38f) * roarEnv * 0.85f
            arr[i] = (mixed.coerceIn(-1f, 1f) * 32500f).toInt().toShort()
        }
        return arr
    }

    /** Descending aerial bomb whistling sound before impact. */
    private fun buildWhistleBuffer(durSec: Float): ShortArray {
        val len = (sampleRate * durSec).toInt()
        val arr = ShortArray(len)
        var phase = 0.0
        for (i in 0 until len) {
            val t = i.toFloat() / len
            val freq = 1480.0 * (1.0 - t * 0.78) + 180.0
            phase += freq / sampleRate
            val env = if (t < 0.1f) t / 0.1f else if (t > 0.9f) (1f - t) / 0.1f else 1f
            val tone = sin(phase * 2.0 * PI).toFloat() * 0.7f + sin(phase * 4.0 * PI).toFloat() * 0.18f
            arr[i] = (tone * env * 21000f).toInt().coerceIn(-32767, 32767).toShort()
        }
        return arr
    }

    private fun buildRpgBuffer(): ShortArray {
        val len = (sampleRate * 0.42f).toInt()
        val arr = ShortArray(len)
        var lp = 0f
        val rnd = Random(313)
        for (i in 0 until len) {
            val t = i.toFloat() / len
            val env = if (t < 0.08f) t / 0.08f else (1f - t).pow(1.3f)
            val noise = rnd.nextFloat() * 2f - 1f
            lp += (noise - lp) * (0.55f - t * 0.32f)
            val thump = sin(i * 2.0 * PI * (180.0 - t * 110.0) / sampleRate).toFloat() * exp(-t * 14f)
            val mixed = (lp * 0.65f + thump * 0.55f) * env
            arr[i] = (mixed.coerceIn(-1f, 1f) * 28000f).toInt().toShort()
        }
        return arr
    }

    private fun buildBeepBuffer(freq: Double, durSec: Float): ShortArray {
        val len = (sampleRate * durSec).toInt()
        val arr = ShortArray(len)
        for (i in 0 until len) {
            val t = i.toFloat() / len
            val env = if (t < 0.1f) t / 0.1f else 1f - ((t - 0.1f) / 0.9f)
            arr[i] = (sin(i * 2.0 * PI * freq / sampleRate) * env * 19000.0)
                .toInt().coerceIn(-32767, 32767).toShort()
        }
        return arr
    }

    private fun buildSmashBuffer(durSec: Float, power: Float): ShortArray {
        val len = (sampleRate * durSec).toInt()
        val arr = ShortArray(len)
        var lp = 0f
        val rnd = Random(len)
        for (i in 0 until len) {
            val t = i.toFloat() / len
            val env = (1f - t).pow(1.65f)
            val noise = rnd.nextFloat() * 2f - 1f
            val alpha = 0.32f - t * 0.22f
            lp += (noise - lp) * alpha
            val boom = sin(i * 2.0 * PI * (95.0 - t * 55.0) / sampleRate).toFloat() * 0.45f
            arr[i] = ((lp * 0.85f + boom * power * 0.4f) * env * 28000f)
                .toInt().coerceIn(-32767, 32767).toShort()
        }
        return arr
    }

    private fun buildCoinBuffer(): ShortArray {
        val len = (sampleRate * 0.18f).toInt()
        val arr = ShortArray(len)
        for (i in 0 until len) {
            val t = i.toFloat() / len
            val freq = if (t < 0.35f) 880.0 else 1318.5
            val env = (1f - t).pow(1.1f)
            arr[i] = (sin(i * 2.0 * PI * freq / sampleRate) * env * 18000.0)
                .toInt().coerceIn(-32767, 32767).toShort()
        }
        return arr
    }

    private fun buildClickBuffer(): ShortArray {
        val len = (sampleRate * 0.045f).toInt()
        val arr = ShortArray(len)
        for (i in 0 until len) {
            val t = i.toFloat() / len
            val env = 1f - t
            arr[i] = (sin(i * 2.0 * PI * 580.0 / sampleRate) * env * 14000.0)
                .toInt().coerceIn(-32767, 32767).toShort()
        }
        return arr
    }
}
