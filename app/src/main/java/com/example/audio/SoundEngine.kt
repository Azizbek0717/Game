package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Procedural real-time synthesized sound engine for Glacier Fury.
 * Zero external audio assets or permissions required.
 */
class SoundEngine {

    private val sampleRate = 22050
    private val executor = Executors.newFixedThreadPool(4)

    @Volatile
    var enabled: Boolean = true

    private val hitSoft by lazy { synthMalletHit(freq = 280.0, dur = 0.085, gain = 0.72, bright = false) }
    private val hitHard by lazy { synthMalletHit(freq = 390.0, dur = 0.125, gain = 0.92, bright = true) }
    private val superShot by lazy { synthSuperShot() }
    private val wallThud by lazy { synthWallBounce() }
    private val goalHorn by lazy { synthGoalHorn() }
    private val saveChime by lazy { synthSaveChime() }
    private val tickNormal by lazy { synthBeep(freq = 640.0, dur = 0.09, gain = 0.45) }
    private val tickGo by lazy { synthBeep(freq = 980.0, dur = 0.22, gain = 0.58) }
    private val victoryFanfare by lazy { synthVictoryFanfare() }
    private val uiClick by lazy { synthBeep(freq = 760.0, dur = 0.035, gain = 0.24) }

    fun playMalletHit(intensity: Float, isSuperShot: Boolean) {
        if (!enabled) return
        if (isSuperShot) {
            playAsync(superShot, volume = 1.0f)
        } else if (intensity > 0.55f) {
            playAsync(hitHard, volume = (0.55f + intensity * 0.45f).coerceIn(0.4f, 1f))
        } else {
            playAsync(hitSoft, volume = (0.35f + intensity * 0.55f).coerceIn(0.25f, 0.9f))
        }
    }

    fun playWallBounce(intensity: Float) {
        if (!enabled) return
        val vol = (0.2f + intensity * 0.55f).coerceIn(0.18f, 0.78f)
        playAsync(wallThud, volume = vol)
    }

    fun playGoalHorn() {
        if (!enabled) return
        playAsync(goalHorn, volume = 0.95f)
    }

    fun playSave() {
        if (!enabled) return
        playAsync(saveChime, volume = 0.65f)
    }

    fun playCountdown(isGo: Boolean) {
        if (!enabled) return
        playAsync(if (isGo) tickGo else tickNormal, volume = if (isGo) 0.7f else 0.5f)
    }

    fun playVictory() {
        if (!enabled) return
        playAsync(victoryFanfare, volume = 0.85f)
    }

    fun playClick() {
        if (!enabled) return
        playAsync(uiClick, volume = 0.4f)
    }

    fun release() {
        executor.shutdownNow()
    }

    private fun playAsync(pcm: ShortArray, volume: Float) {
        if (!enabled) return
        try {
            executor.execute {
                try {
                    val byteSize = pcm.size * 2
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
                        .setBufferSizeInBytes(byteSize)
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .build()
                    track.write(pcm, 0, pcm.size)
                    track.setVolume(volume.coerceIn(0f, 1f))
                    track.play()
                    val durationMs = (pcm.size * 1000L) / sampleRate
                    Thread.sleep(durationMs + 40L)
                    track.stop()
                    track.release()
                } catch (_: Throwable) {
                    // Ignore audio hardware interruptions safely
                }
            }
        } catch (_: Throwable) {
            // Executor already shut down
        }
    }

    private fun synthMalletHit(freq: Double, dur: Double, gain: Double, bright: Boolean): ShortArray {
        val count = (sampleRate * dur).toInt()
        val rng = Random(42)
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val env = exp(-t * (if (bright) 28.0 else 36.0))
            val clickEnv = exp(-t * 140.0)
            val body = sin(2.0 * PI * (freq * (1.0 - t * 2.2)) * t)
            val overtone = sin(2.0 * PI * (freq * 2.42) * t) * (if (bright) 0.45 else 0.25)
            val noise = (rng.nextDouble() * 2.0 - 1.0) * clickEnv * 0.55
            val s = (body + overtone) * env * gain + noise * gain
            (s.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun synthSuperShot(): ShortArray {
        val dur = 0.34
        val count = (sampleRate * dur).toInt()
        val rng = Random(99)
        var phase = 0.0
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val norm = t / dur
            val freq = 140.0 + 460.0 * exp(-t * 8.0)
            phase += 2.0 * PI * freq / sampleRate
            val punch = sin(phase) * exp(-t * 9.0) * 0.85
            val crack = sin(2.0 * PI * 860.0 * t) * exp(-t * 32.0) * 0.45
            val whooshEnv = sin(PI * norm).coerceAtLeast(0.0) * (1.0 - norm * 0.55)
            val whoosh = (rng.nextDouble() * 2.0 - 1.0) * whooshEnv * 0.42
            val s = tanh((punch + crack + whoosh) * 1.35)
            (s.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun synthWallBounce(): ShortArray {
        val dur = 0.095
        val count = (sampleRate * dur).toInt()
        val rng = Random(17)
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 38.0)
            val thump = sin(2.0 * PI * (125.0 - t * 280.0).coerceAtLeast(50.0) * t) * 0.8
            val glass = sin(2.0 * PI * 520.0 * t) * exp(-t * 95.0) * 0.28
            val noise = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 110.0) * 0.25
            val s = (thump + glass) * env + noise
            (s.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun synthGoalHorn(): ShortArray {
        val dur = 1.15
        val count = (sampleRate * dur).toInt()
        val rng = Random(7)
        // Rich brassy hockey stadium horn chord (D#3, G3, A#3 slight detune)
        val freqs = doubleArrayOf(155.56, 156.4, 196.0, 233.08, 311.13)
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val attack = (t / 0.045).coerceIn(0.0, 1.0)
            val release = if (t > 0.78) (1.0 - (t - 0.78) / 0.37).coerceIn(0.0, 1.0) else 1.0
            val hornEnv = attack * release
            var horn = 0.0
            for (f in freqs) {
                val base = sin(2.0 * PI * f * t)
                val harm2 = sin(4.0 * PI * f * t) * 0.45
                val harm3 = sin(6.0 * PI * f * t) * 0.28
                horn += (base + harm2 + harm3)
            }
            horn = tanh((horn / freqs.size) * 2.1) * hornEnv * 0.72
            // Crowd roar texture behind the horn
            val crowdEnv = (t / 0.14).coerceIn(0.0, 1.0) * (1.0 - (t / dur) * 0.45)
            val crowd = (rng.nextDouble() * 2.0 - 1.0) * crowdEnv * 0.18
            val s = horn + crowd
            (s.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun synthSaveChime(): ShortArray {
        val dur = 0.22
        val count = (sampleRate * dur).toInt()
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 14.0)
            val s = (sin(2.0 * PI * 740.0 * t) * 0.5 + sin(2.0 * PI * 1110.0 * t) * 0.35) * env
            (s.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun synthBeep(freq: Double, dur: Double, gain: Double): ShortArray {
        val count = (sampleRate * dur).toInt()
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val attack = (t / 0.008).coerceIn(0.0, 1.0)
            val decay = exp(-t * (1.0 / dur) * 2.5)
            val s = (sin(2.0 * PI * freq * t) + sin(4.0 * PI * freq * t) * 0.22) * attack * decay * gain
            (s.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun synthVictoryFanfare(): ShortArray {
        val dur = 1.05
        val count = (sampleRate * dur).toInt()
        val notes = listOf(
            Triple(523.25, 0.00, 0.22), // C5
            Triple(659.25, 0.14, 0.22), // E5
            Triple(783.99, 0.28, 0.22), // G5
            Triple(1046.5, 0.44, 0.60)  // C6
        )
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            var sum = 0.0
            for ((f, start, len) in notes) {
                if (t >= start && t < start + len) {
                    val lt = t - start
                    val env = (lt / 0.015).coerceIn(0.0, 1.0) * exp(-lt * (if (len > 0.4) 3.4 else 6.0))
                    sum += (sin(2.0 * PI * f * lt) + sin(4.0 * PI * f * lt) * 0.3) * env * 0.48
                }
            }
            (tanh(sum * 1.15).coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
    }
}
