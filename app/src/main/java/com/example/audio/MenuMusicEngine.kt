package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Procedural looping 124 BPM stadium ice-hockey synth anthem for Menu & Position Select.
 * Runs 100% offline with zero external audio assets or permissions.
 */
class MenuMusicEngine {

    private val sampleRate = 22050
    private val bpm = 124.0
    private val beatsPerBar = 4
    private val totalBars = 8
    private val totalBeats = beatsPerBar * totalBars
    private val secondsPerBeat = 60.0 / bpm
    private val loopDurationSec = totalBeats * secondsPerBeat

    @Volatile
    private var isPlaying = false

    @Volatile
    private var isEnabled = true

    @Volatile
    private var currentVolume = 0.42f

    @Volatile
    private var activeTrack: AudioTrack? = null

    private var workerThread: Thread? = null

    private val loopBuffer: ShortArray by lazy { synthesizeAnthemLoop() }

    fun setEnabled(enabled: Boolean) {
        isEnabled = enabled
        if (!enabled) {
            stop()
        }
    }

    fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        currentVolume = clamped
        try {
            activeTrack?.setVolume(clamped)
        } catch (_: Throwable) {
        }
    }

    fun start(volume: Float = currentVolume) {
        currentVolume = volume.coerceIn(0f, 1f)
        try {
            activeTrack?.setVolume(currentVolume)
        } catch (_: Throwable) {
        }
        if (!isEnabled || currentVolume <= 0.001f || isPlaying) return
        isPlaying = true

        workerThread = Thread({
            var track: AudioTrack? = null
            try {
                val bufferBytes = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(4096)

                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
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
                    .setBufferSizeInBytes(bufferBytes)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                val pcm = loopBuffer
                activeTrack = track
                track.setVolume(currentVolume)
                track.play()

                val chunkSize = 2048
                var offset = 0
                while (isPlaying && isEnabled) {
                    val remaining = pcm.size - offset
                    val toWrite = minOf(chunkSize, remaining)
                    track.setVolume(currentVolume)
                    track.write(pcm, offset, toWrite)
                    offset += toWrite
                    if (offset >= pcm.size) {
                        offset = 0
                    }
                }
            } catch (_: Throwable) {
                // Safe shutdown on hardware/lifecycle interruption
            } finally {
                activeTrack = null
                try {
                    track?.pause()
                    track?.flush()
                    track?.stop()
                    track?.release()
                } catch (_: Throwable) {
                }
                isPlaying = false
            }
        }, "GlacierMenuMusic").apply {
            isDaemon = true
            start()
        }
    }

    fun stop() {
        isPlaying = false
        workerThread?.interrupt()
        workerThread = null
    }

    fun release() {
        stop()
    }

    private fun synthesizeAnthemLoop(): ShortArray {
        val totalSamples = (sampleRate * loopDurationSec).toInt()
        val out = ShortArray(totalSamples)
        val rng = Random(2026)

        // Driving minor stadium progression: Dm -> Bb -> F -> C (repeat 2x across 8 bars)
        val bassRoots = doubleArrayOf(73.42, 73.42, 58.27, 58.27, 87.31, 87.31, 65.41, 65.41)
        val arpChords = arrayOf(
            doubleArrayOf(293.66, 349.23, 440.00, 587.33), // Dm
            doubleArrayOf(293.66, 349.23, 440.00, 587.33),
            doubleArrayOf(233.08, 293.66, 349.23, 466.16), // Bb
            doubleArrayOf(233.08, 293.66, 349.23, 466.16),
            doubleArrayOf(261.63, 349.23, 440.00, 523.25), // F
            doubleArrayOf(261.63, 349.23, 440.00, 523.25),
            doubleArrayOf(261.63, 329.63, 392.00, 523.25), // C
            doubleArrayOf(261.63, 329.63, 392.00, 523.25)
        )

        // Heroic anthem lead notes (beatOffset, durationBeats, freqHz)
        val leadMelody = listOf(
            Triple(0.0, 1.5, 587.33),  // D5
            Triple(1.5, 0.5, 523.25),  // C5
            Triple(2.0, 1.0, 440.00),  // A4
            Triple(3.0, 1.0, 523.25),  // C5
            Triple(4.0, 2.0, 587.33),  // D5
            Triple(6.0, 1.0, 698.46),  // F5
            Triple(7.0, 1.0, 659.25),  // E5
            Triple(8.0, 1.5, 466.16),  // Bb4
            Triple(9.5, 0.5, 523.25),  // C5
            Triple(10.0, 1.5, 587.33), // D5
            Triple(11.5, 0.5, 523.25), // C5
            Triple(12.0, 2.0, 440.00), // A4
            Triple(14.0, 2.0, 392.00), // G4

            // Second 4-bar energetic lift
            Triple(16.0, 1.0, 587.33), // D5
            Triple(17.0, 1.0, 698.46), // F5
            Triple(18.0, 1.5, 880.00), // A5
            Triple(19.5, 0.5, 783.99), // G5
            Triple(20.0, 1.5, 698.46), // F5
            Triple(21.5, 0.5, 659.25), // E5
            Triple(22.0, 2.0, 587.33), // D5
            Triple(24.0, 1.5, 698.46), // F5
            Triple(25.5, 0.5, 659.25), // E5
            Triple(26.0, 1.5, 587.33), // D5
            Triple(27.5, 0.5, 523.25), // C5
            Triple(28.0, 2.0, 659.25), // E5
            Triple(30.0, 1.0, 587.33), // D5
            Triple(31.0, 1.0, 523.25)  // C5
        )

        var kickPhase = 0.0
        var bassPhase = 0.0
        var leadIndex = 0

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / sampleRate
            val beatPos = t / secondsPerBeat
            val barIdx = (beatPos / beatsPerBar).toInt().coerceIn(0, totalBars - 1)
            val beatInBar = beatPos - barIdx * beatsPerBar
            val beatFrac = beatPos - floor(beatPos)
            val sixteenthPos = beatPos * 4.0
            val sixteenthIdx = floor(sixteenthPos).toInt()
            val sixteenthFrac = sixteenthPos - floor(sixteenthPos)

            // 1. Punchy 4-on-the-floor Arena Kick Drum
            val kickTime = beatFrac * secondsPerBeat
            val kickFreq = 52.0 + 135.0 * exp(-kickTime * 28.0)
            kickPhase += 2.0 * PI * kickFreq / sampleRate
            val kick = sin(kickPhase) * exp(-kickTime * 10.5) * 0.52

            // 2. Crisp Stadium Clap/Snare on beats 2 & 4
            var snare = 0.0
            val snareBeat = beatInBar
            if ((snareBeat >= 1.0 && snareBeat < 1.35) || (snareBeat >= 3.0 && snareBeat < 3.35)) {
                val st = (if (snareBeat >= 3.0) snareBeat - 3.0 else snareBeat - 1.0) * secondsPerBeat
                val noise = rng.nextDouble() * 2.0 - 1.0
                snare = (noise * 0.72 + sin(2.0 * PI * 195.0 * st) * 0.28) * exp(-st * 24.0) * 0.26
            }

            // 3. Driving Offbeat Hi-Hat Shimmer
            val offBeat = (beatPos + 0.5) - floor(beatPos + 0.5)
            val ht = offBeat * secondsPerBeat
            val hihat = (rng.nextDouble() * 2.0 - 1.0) * exp(-ht * 58.0) * 0.095

            // 4. Side-chained Synth Bassline (pumps with kick!)
            val root = bassRoots[barIdx]
            val sideChain = (1.0 - exp(-beatFrac * 8.0)).coerceIn(0.25, 1.0)
            val bassOct = if (sixteenthIdx % 4 == 2) 2.0 else 1.0
            bassPhase += 2.0 * PI * (root * bassOct) / sampleRate
            val rawBass = sin(bassPhase) + 0.45 * sin(2.0 * bassPhase) + 0.18 * sin(3.0 * bassPhase)
            val bass = tanh(rawBass * 1.15) * sideChain * 0.24

            // 5. Shimmering Icy Synth Arpeggio (16th notes)
            val chord = arpChords[barIdx]
            val arpFreq = chord[sixteenthIdx % chord.size]
            val arpTime = sixteenthFrac * (secondsPerBeat * 0.25)
            val arpEnv = (arpTime / 0.008).coerceIn(0.0, 1.0) * exp(-arpTime * 11.0)
            val arp = (sin(2.0 * PI * arpFreq * t) + 0.35 * sin(4.0 * PI * arpFreq * t)) * arpEnv * 0.11

            // 6. Soaring Stadium Brass Lead Melody (starts cleanly from bar 1)
            while (leadIndex < leadMelody.size && beatPos >= leadMelody[leadIndex].first + leadMelody[leadIndex].second) {
                leadIndex++
            }
            var lead = 0.0
            if (leadIndex < leadMelody.size) {
                val (startBeat, durBeats, f) = leadMelody[leadIndex]
                if (beatPos >= startBeat) {
                    val lt = (beatPos - startBeat) * secondsPerBeat
                    val totalLen = durBeats * secondsPerBeat
                    val attack = (lt / 0.032).coerceIn(0.0, 1.0)
                    val release = if (lt > totalLen - 0.08) ((totalLen - lt) / 0.08).coerceIn(0.0, 1.0) else 1.0
                    val vib = 1.0 + 0.003 * sin(2.0 * PI * 5.6 * lt)
                    val s1 = sin(2.0 * PI * f * vib * t)
                    val s2 = sin(2.0 * PI * f * 1.004 * vib * t)
                    val s3 = sin(4.0 * PI * f * t) * 0.35
                    lead = tanh((s1 + s2 + s3) * 0.55) * attack * release * 0.20
                }
            }

            // Warm subtle atmospheric ice pad
            val padFreq = chord[0] * 0.5
            val pad = (sin(2.0 * PI * padFreq * t) + sin(2.0 * PI * (chord[2] * 0.5) * t)) * 0.06

            val mix = tanh((kick + snare + hihat + bass + arp + lead + pad) * 1.08)
            out[i] = (mix.coerceIn(-1.0, 1.0) * Short.MAX_VALUE * 0.88).toInt().toShort()
        }
        return out
    }
}
